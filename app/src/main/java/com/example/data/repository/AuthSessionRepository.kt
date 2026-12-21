package com.example.data.repository

import com.example.data.SampleAcademyData
import com.example.data.local.CoachDao
import com.example.data.local.CoreAcademyDao
import com.example.data.local.UserEntity
import com.example.data.local.toDomain
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.preferences.AppSettingsState
import com.example.domain.PasswordSecurity
import com.example.domain.RegistrationValidator
import com.example.model.Academy
import com.example.model.AppLanguage
import com.example.model.CoachAccountStatus
import com.example.model.ThemePreference
import com.example.model.User
import com.example.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

enum class AuthFailureReason {
  INVALID_PHONE,
  EMPTY_USERNAME,
  INVALID_PASSWORD_FORMAT,
  PASSWORD_MISMATCH,
  SAME_AS_OLD_PASSWORD,
  INVALID_NATIONAL_ID,
  INVALID_CREDENTIALS,
  USERNAME_ALREADY_EXISTS,
  USER_NOT_FOUND,
  ACCOUNT_SUSPENDED,
  ACCOUNT_ARCHIVED,
  ACCOUNT_INACTIVE,
}

class AuthException(val reason: AuthFailureReason) : IllegalArgumentException(reason.name)

interface AuthSessionRepository {
  val settingsFlow: Flow<AppSettingsState>
  val cloudSyncStatus: StateFlow<CloudSyncStatus>

  fun observeUser(centerId: String, userId: String): Flow<User?>

  suspend fun resolveActiveUser(centerId: String, userId: String, role: UserRole): User?

  suspend fun hasManagerPasswordConfigured(centerId: String): Boolean

  suspend fun configureManagerAccount(
    centerId: String,
    username: String,
    rawPassword: String,
    confirmPassword: String,
  ): Result<User>

  suspend fun completeOnboarding(
    academy: Academy,
    managerUsername: String,
    managerPassword: String,
    confirmManagerPassword: String,
  ): Result<User>

  suspend fun login(
    centerId: String,
    role: UserRole,
    identifier: String,
    rawPassword: String,
  ): Result<User>

  suspend fun loginAuto(
    centerId: String,
    identifier: String,
    rawPassword: String,
  ): Result<User> = Result.failure(AuthException(AuthFailureReason.INVALID_CREDENTIALS))

  suspend fun changePasswordForUser(
    centerId: String,
    userId: String,
    newPassword: String,
    confirmPassword: String,
  ): Result<User>

  suspend fun resolveActualCenterId(preferredCenterId: String): String

  suspend fun syncActiveCenterIdIfNeeded(): String

  suspend fun currentSettings(): AppSettingsState

  suspend fun logout()

  suspend fun openSetupWizard()

  suspend fun setLanguage(language: AppLanguage)

  suspend fun setThemePreference(preference: ThemePreference)

  suspend fun setSelectedScheduleDay(dayIndex: Int)

  suspend fun setTimeDisplayFormat(format: com.example.model.TimeDisplayFormat)
}

class LocalSessionAuthRepository(
  private val coreDao: CoreAcademyDao,
  private val academyRepository: AcademyRepository,
  private val preferencesRepository: AppPreferencesRepository,
  private val cloudSyncGateway: CloudSyncGateway,
  private val coachDao: CoachDao? = null,
) : AuthSessionRepository {

  override val settingsFlow: Flow<AppSettingsState> = preferencesRepository.settingsFlow
  override val cloudSyncStatus: StateFlow<CloudSyncStatus> = cloudSyncGateway.syncStatus

  override fun observeUser(centerId: String, userId: String): Flow<User?> {
    if (userId.isBlank()) return flowOf(null)
    return coreDao.observeUser(centerId, userId).map { it?.toDomain() }
  }

  override suspend fun resolveActiveUser(centerId: String, userId: String, role: UserRole): User? {
    if (userId.isBlank()) return null
    val direct = coreDao.getUser(centerId, userId)?.toDomain()
    return direct?.takeIf { it.role == role }
  }

  override suspend fun resolveActualCenterId(preferredCenterId: String): String {
    val academies = coreDao.getAllAcademies()
    if (academies.isEmpty()) return preferredCenterId.ifBlank { SampleAcademyData.DEFAULT_CENTER_ID }
    if (preferredCenterId.isNotBlank() && academies.any { it.centerId == preferredCenterId }) {
      return preferredCenterId
    }
    return academies.first().centerId
  }

  override suspend fun syncActiveCenterIdIfNeeded(): String {
    val settings = preferencesRepository.settingsFlow.first()
    val actual = resolveActualCenterId(settings.activeCenterId)
    if (actual != settings.activeCenterId) {
      preferencesRepository.setActiveCenterId(actual)
    }
    return actual
  }

  override suspend fun hasManagerPasswordConfigured(centerId: String): Boolean {
    val effectiveCenterId = resolveActualCenterId(centerId)
    return coreDao.getUsersByRole(effectiveCenterId, UserRole.MANAGER.name).any {
      !it.username.isNullOrBlank() && it.passwordHash.isNotBlank() && it.passwordSalt.isNotBlank()
    }
  }

  override suspend fun configureManagerAccount(
    centerId: String,
    username: String,
    rawPassword: String,
    confirmPassword: String,
  ): Result<User> {
    val trimmedUsername = username.trim()
    if (trimmedUsername.length < 3 || trimmedUsername.any { it.isWhitespace() }) {
      return Result.failure(AuthException(AuthFailureReason.EMPTY_USERNAME))
    }
    if (!PasswordSecurity.isValidPassword(rawPassword)) {
      return Result.failure(AuthException(AuthFailureReason.INVALID_PASSWORD_FORMAT))
    }
    if (rawPassword != confirmPassword) {
      return Result.failure(AuthException(AuthFailureReason.PASSWORD_MISMATCH))
    }

    val effectiveCenterId = resolveActualCenterId(centerId)
    val existingManager = coreDao.getFirstUserByRole(effectiveCenterId, UserRole.MANAGER.name)
    val excludeLink = existingManager?.linkedEntityId ?: "mgr_001"
    if (coreDao.existsUsername(effectiveCenterId, trimmedUsername, excludeLinkedEntityId = excludeLink)) {
      return Result.failure(AuthException(AuthFailureReason.USERNAME_ALREADY_EXISTS))
    }

    val salt = PasswordSecurity.generateSaltBase64()
    val hash = PasswordSecurity.hashPassword(rawPassword, salt)
    val managerEntity =
      UserEntity(
        userId = existingManager?.userId ?: SampleAcademyData.DEFAULT_MANAGER_USER_ID,
        centerId = effectiveCenterId,
        role = UserRole.MANAGER,
        displayNameAr = existingManager?.displayNameAr ?: "مدير الأكاديمية",
        displayNameTr = existingManager?.displayNameTr ?: "Akademi Yöneticisi",
        username = trimmedUsername,
        passwordHash = hash,
        passwordSalt = salt,
        mustChangePassword = false,
        email = existingManager?.email ?: "manager@akademim.local",
        linkedEntityId = existingManager?.linkedEntityId ?: "mgr_001",
      )
    coreDao.upsertUser(managerEntity)
    return Result.success(managerEntity.toDomain())
  }

  override suspend fun completeOnboarding(
    academy: Academy,
    managerUsername: String,
    managerPassword: String,
    confirmManagerPassword: String,
  ): Result<User> {
    if (!RegistrationValidator.isValidPhone(academy.phone)) {
      return Result.failure(AuthException(AuthFailureReason.INVALID_PHONE))
    }
    val effectiveCenterId =
      academy.centerId.takeIf { it.isNotBlank() } ?: resolveActualCenterId(SampleAcademyData.DEFAULT_CENTER_ID)
    val normalizedAcademy = academy.copy(centerId = effectiveCenterId)
    val mgrResult =
      configureManagerAccount(
        centerId = effectiveCenterId,
        username = managerUsername,
        rawPassword = managerPassword,
        confirmPassword = confirmManagerPassword,
      )
    if (mgrResult.isFailure) return mgrResult

    val profileResult = academyRepository.updateAcademyProfile(normalizedAcademy)
    if (profileResult.isFailure) {
      return Result.failure(AuthException(AuthFailureReason.INVALID_PHONE))
    }

    preferencesRepository.setCustomLogoInternalPath(normalizedAcademy.customLogoUri)
    preferencesRepository.setSetupComplete(true)
    preferencesRepository.setActiveSession(
      centerId = effectiveCenterId,
      userId = "",
      role = UserRole.MANAGER,
      isLoggedIn = false,
    )
    return mgrResult
  }

  override suspend fun login(
    centerId: String,
    role: UserRole,
    identifier: String,
    rawPassword: String,
  ): Result<User> {
    val trimmedId = identifier.trim()
    if (role == UserRole.STUDENT) {
      if (!RegistrationValidator.isValidNationalId(identifier)) {
        return Result.failure(AuthException(AuthFailureReason.INVALID_NATIONAL_ID))
      }
    } else {
      if (trimmedId.isBlank()) {
        return Result.failure(AuthException(AuthFailureReason.EMPTY_USERNAME))
      }
    }

    if (rawPassword.isEmpty()) {
      return Result.failure(AuthException(AuthFailureReason.INVALID_CREDENTIALS))
    }

    val effectiveCenterId = resolveActualCenterId(centerId)
    val entity =
      coreDao.getUserByUsernameAndRole(
        centerId = effectiveCenterId,
        role = role.name,
        username = trimmedId,
      )
    val resolvedEntity =
      entity ?: return Result.failure(AuthException(AuthFailureReason.INVALID_CREDENTIALS))

    val verified =
      resolvedEntity.passwordHash.isNotBlank() &&
        resolvedEntity.passwordSalt.isNotBlank() &&
        PasswordSecurity.verifyPassword(
          rawPassword = rawPassword,
          saltBase64 = resolvedEntity.passwordSalt,
          expectedHashBase64 = resolvedEntity.passwordHash,
        )

    if (!verified) {
      return Result.failure(AuthException(AuthFailureReason.INVALID_CREDENTIALS))
    }

    val actualCenterId = resolvedEntity.centerId
    if (resolvedEntity.role == UserRole.COACH) {
      val coachRecord =
        coachDao?.getCoachById(actualCenterId, resolvedEntity.linkedEntityId)
          ?: coreDao.getCoach(actualCenterId, resolvedEntity.linkedEntityId)
          ?: coachDao?.getCoachByUserId(actualCenterId, resolvedEntity.userId)
      if (coachRecord == null || coachRecord.centerId != actualCenterId) {
        return Result.failure(AuthException(AuthFailureReason.INVALID_CREDENTIALS))
      }
      when (coachRecord.status) {
        CoachAccountStatus.SUSPENDED ->
          return Result.failure(AuthException(AuthFailureReason.ACCOUNT_SUSPENDED))
        CoachAccountStatus.ARCHIVED ->
          return Result.failure(AuthException(AuthFailureReason.ACCOUNT_ARCHIVED))
        CoachAccountStatus.ACTIVE -> Unit
      }
    }

    preferencesRepository.setActiveSession(
      centerId = actualCenterId,
      userId = resolvedEntity.userId,
      role = resolvedEntity.role,
      isLoggedIn = true,
    )
    if (resolvedEntity.role == UserRole.MANAGER) {
      academyRepository.ensureSeeded(actualCenterId)
    }
    return Result.success(resolvedEntity.toDomain())
  }

  override suspend fun loginAuto(
    centerId: String,
    identifier: String,
    rawPassword: String,
  ): Result<User> {
    val trimmedId = identifier.trim()
    if (trimmedId.isBlank() || rawPassword.isEmpty()) {
      return Result.failure(AuthException(AuthFailureReason.INVALID_CREDENTIALS))
    }

    val effectiveCenterId = resolveActualCenterId(centerId)
    val isDigitsOnly = trimmedId.all { it in '0'..'9' }

    val candidateUsers = mutableListOf<UserEntity>()
    if (isDigitsOnly) {
      // 1) Search nationalId within centerId across roles that have nationalId in Room v13
      coreDao.getStudentByNationalId(effectiveCenterId, trimmedId)?.let { student ->
        val studentUser =
          student.userId?.takeIf { it.isNotBlank() }?.let { coreDao.getUser(effectiveCenterId, it) }
            ?: coreDao.getUserByLinkedEntityId(effectiveCenterId, student.studentId)
        if (
          studentUser != null &&
          studentUser.centerId == effectiveCenterId &&
          studentUser.role == UserRole.STUDENT
        ) {
          candidateUsers += studentUser
        }
      }
      coachDao?.getCoachByNationalId(effectiveCenterId, trimmedId)?.let { coach ->
        val coachUser =
          coach.userId?.takeIf { it.isNotBlank() }?.let { coreDao.getUser(effectiveCenterId, it) }
            ?: coreDao.getUserByLinkedEntityId(effectiveCenterId, coach.coachId)
        if (
          coachUser != null &&
          coachUser.centerId == effectiveCenterId &&
          coachUser.role == UserRole.COACH &&
          candidateUsers.none { it.userId == coachUser.userId }
        ) {
          candidateUsers += coachUser
        }
      }
      // 2) If not found by nationalId, search username for COACH and MANAGER only
      if (candidateUsers.isEmpty()) {
        coreDao.getStaffUserByUsername(effectiveCenterId, trimmedId)?.let { staff ->
          if (staff.centerId == effectiveCenterId && staff.role != UserRole.STUDENT) {
            candidateUsers += staff
          }
        }
      }
    } else {
      // Contains letters/symbols: search username for COACH and MANAGER only (students strictly blocked)
      coreDao.getStaffUserByUsername(effectiveCenterId, trimmedId)?.let { staff ->
        if (staff.centerId == effectiveCenterId && staff.role != UserRole.STUDENT) {
          candidateUsers += staff
        }
      }
    }

    if (candidateUsers.isEmpty()) {
      return Result.failure(AuthException(AuthFailureReason.INVALID_CREDENTIALS))
    }

    val resolvedEntity =
      candidateUsers.firstOrNull { user ->
        user.passwordHash.isNotBlank() &&
          user.passwordSalt.isNotBlank() &&
          PasswordSecurity.verifyPassword(
            rawPassword = rawPassword,
            saltBase64 = user.passwordSalt,
            expectedHashBase64 = user.passwordHash,
          )
      } ?: return Result.failure(AuthException(AuthFailureReason.INVALID_CREDENTIALS))

    val actualCenterId = resolvedEntity.centerId
    if (actualCenterId != effectiveCenterId) {
      return Result.failure(AuthException(AuthFailureReason.INVALID_CREDENTIALS))
    }

    when (resolvedEntity.role) {
      UserRole.COACH -> {
        val coachRecord =
          coachDao?.getCoachById(actualCenterId, resolvedEntity.linkedEntityId)
            ?: coreDao.getCoach(actualCenterId, resolvedEntity.linkedEntityId)
            ?: coachDao?.getCoachByUserId(actualCenterId, resolvedEntity.userId)
        if (
          coachRecord == null ||
          coachRecord.centerId != actualCenterId ||
          coachRecord.status != CoachAccountStatus.ACTIVE
        ) {
          return Result.failure(AuthException(AuthFailureReason.INVALID_CREDENTIALS))
        }
      }
      UserRole.STUDENT -> {
        val studentRecord = coreDao.getStudent(actualCenterId, resolvedEntity.linkedEntityId)
        if (
          studentRecord == null ||
          studentRecord.centerId != actualCenterId ||
          !studentRecord.isActive
        ) {
          return Result.failure(AuthException(AuthFailureReason.INVALID_CREDENTIALS))
        }
      }
      UserRole.MANAGER -> Unit
    }

    preferencesRepository.setActiveSession(
      centerId = actualCenterId,
      userId = resolvedEntity.userId,
      role = resolvedEntity.role,
      isLoggedIn = true,
    )
    if (resolvedEntity.role == UserRole.MANAGER) {
      academyRepository.ensureSeeded(actualCenterId)
    }
    return Result.success(resolvedEntity.toDomain())
  }

  override suspend fun changePasswordForUser(
    centerId: String,
    userId: String,
    newPassword: String,
    confirmPassword: String,
  ): Result<User> {
    if (!PasswordSecurity.isValidPassword(newPassword)) {
      return Result.failure(AuthException(AuthFailureReason.INVALID_PASSWORD_FORMAT))
    }
    if (newPassword != confirmPassword) {
      return Result.failure(AuthException(AuthFailureReason.PASSWORD_MISMATCH))
    }
    val entity =
      coreDao.getUser(centerId, userId)
        ?: return Result.failure(AuthException(AuthFailureReason.USER_NOT_FOUND))

    val sameAsCurrent =
      entity.passwordHash.isNotBlank() &&
        entity.passwordSalt.isNotBlank() &&
        PasswordSecurity.verifyPassword(
          rawPassword = newPassword,
          saltBase64 = entity.passwordSalt,
          expectedHashBase64 = entity.passwordHash,
        )
    if (sameAsCurrent) {
      return Result.failure(AuthException(AuthFailureReason.SAME_AS_OLD_PASSWORD))
    }

    val newSalt = PasswordSecurity.generateSaltBase64()
    val newHash = PasswordSecurity.hashPassword(newPassword, newSalt)
    coreDao.updateUserCredentials(
      centerId = centerId,
      userId = userId,
      username = entity.username.orEmpty(),
      passwordHash = newHash,
      passwordSalt = newSalt,
      mustChangePassword = false,
    )
    return Result.success(
      entity.copy(
        passwordHash = newHash,
        passwordSalt = newSalt,
        mustChangePassword = false,
      ).toDomain(),
    )
  }

  override suspend fun logout() {
    preferencesRepository.logout()
  }

  override suspend fun openSetupWizard() {
    preferencesRepository.logout()
    preferencesRepository.setSetupComplete(false)
  }

  override suspend fun setLanguage(language: AppLanguage) {
    preferencesRepository.setLanguage(language)
  }

  override suspend fun setThemePreference(preference: ThemePreference) {
    preferencesRepository.setThemePreference(preference)
  }

  override suspend fun setSelectedScheduleDay(dayIndex: Int) {
    preferencesRepository.setSelectedScheduleDay(dayIndex)
  }

  override suspend fun setTimeDisplayFormat(format: com.example.model.TimeDisplayFormat) {
    preferencesRepository.setTimeDisplayFormat(format)
  }

  override suspend fun currentSettings(): AppSettingsState = preferencesRepository.settingsFlow.first()
}
