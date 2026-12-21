package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AcademyDatabase
import com.example.data.local.CatalogAndScheduleDao
import com.example.data.local.CoachDao
import com.example.data.local.CoachEntity
import com.example.data.local.CoreAcademyDao
import com.example.data.local.UserEntity
import com.example.data.local.toDomain
import com.example.domain.CoachDeleteOutcome
import com.example.domain.CoachErrorCode
import com.example.domain.CoachOperationException
import com.example.domain.PasswordSecurity
import com.example.model.BilingualText
import com.example.model.Coach
import com.example.model.CoachAccountStatus
import com.example.model.CoachAssignmentHistory
import com.example.model.CourseDiscipline
import com.example.model.SessionActor
import com.example.model.UserRole
import com.example.model.generateOpaqueId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

interface CoachRepository {
  fun observeCoaches(centerId: String): Flow<List<Coach>>

  fun observeAssignmentHistory(centerId: String): Flow<List<CoachAssignmentHistory>>

  suspend fun createCoach(
    actor: SessionActor,
    centerId: String,
    name: BilingualText,
    username: String,
    rawPassword: String,
    specialty: CourseDiscipline,
    phone: String = "",
    photoUri: String? = null,
    email: String? = null,
    nationalId: String? = null,
    notes: String = "",
    mustChangePassword: Boolean = true,
    status: CoachAccountStatus = CoachAccountStatus.ACTIVE,
    specializationIds: List<String> = emptyList(),
    inlineSpecializationNames: List<String> = emptyList(),
  ): Result<Coach>

  suspend fun updateCoach(
    actor: SessionActor,
    centerId: String,
    coachId: String,
    name: BilingualText,
    username: String,
    specialty: CourseDiscipline,
    phone: String = "",
    photoUri: String? = null,
    email: String? = null,
    nationalId: String? = null,
    notes: String = "",
    newPassword: String? = null,
    forcePasswordChangeOnReset: Boolean = true,
    specializationIds: List<String> = emptyList(),
    inlineSpecializationNames: List<String> = emptyList(),
    clearPhoto: Boolean = false,
  ): Result<Coach>

  suspend fun updateCoachPhoto(
    actor: SessionActor,
    centerId: String,
    coachId: String,
    photoUri: String?,
  ): Result<Coach>

  suspend fun setCoachStatus(
    actor: SessionActor,
    centerId: String,
    coachId: String,
    status: CoachAccountStatus,
  ): Result<Coach>

  suspend fun resetCoachPassword(
    actor: SessionActor,
    centerId: String,
    coachId: String,
    newPassword: String,
    forceChange: Boolean = true,
  ): Result<Coach>

  suspend fun deleteCoachSafe(
    actor: SessionActor,
    centerId: String,
    coachId: String,
  ): Result<CoachDeleteOutcome>
}

class LocalCoachRepository(
  private val database: AcademyDatabase,
  private val coreDao: CoreAcademyDao = database.coreDao(),
  private val coachDao: CoachDao = database.coachDao(),
  private val catDao: CatalogAndScheduleDao = database.catalogAndScheduleDao(),
) : CoachRepository {

  private val specOps =
    SpecializationAndScheduleOperations(
      database = database,
      coreDao = coreDao,
      opsDao = database.operationsDao(),
      coachDao = coachDao,
      catDao = catDao,
    )

  override fun observeCoaches(centerId: String): Flow<List<Coach>> =
    combine(
      coachDao.observeCoaches(centerId),
      coreDao.observeUsers(centerId),
      catDao.observeSpecializations(centerId),
      catDao.observeCoachSpecializations(centerId),
    ) { coaches, users, specs, links ->
      val userById = users.associateBy { it.userId }
      val specById = specs.associate { it.specializationId to it.toDomain() }
      val specIdsByCoach = links.groupBy({ it.coachId }, { it.specializationId })
      coaches.map { entity ->
        val linkedUser = entity.userId?.let { userById[it] }?.toDomain()
        val ids = specIdsByCoach[entity.coachId].orEmpty()
        entity.toDomain(linkedUser).copy(
          specializationIds = ids,
          specializations = ids.mapNotNull { specById[it] },
        )
      }
    }

  override fun observeAssignmentHistory(centerId: String): Flow<List<CoachAssignmentHistory>> =
    coachDao.observeAssignmentHistory(centerId).map { list -> list.map { it.toDomain() } }

  private fun requireManagerForCenter(actor: SessionActor, centerId: String) {
    if (actor.centerId != centerId) {
      throw CoachOperationException(CoachErrorCode.CROSS_CENTER_DENIED)
    }
    if (actor.role != UserRole.MANAGER || actor.userId.isBlank()) {
      throw CoachOperationException(CoachErrorCode.PERMISSION_DENIED)
    }
  }

  override suspend fun createCoach(
    actor: SessionActor,
    centerId: String,
    name: BilingualText,
    username: String,
    rawPassword: String,
    specialty: CourseDiscipline,
    phone: String,
    photoUri: String?,
    email: String?,
    nationalId: String?,
    notes: String,
    mustChangePassword: Boolean,
    status: CoachAccountStatus,
    specializationIds: List<String>,
    inlineSpecializationNames: List<String>,
  ): Result<Coach> =
    runCatching {
      requireManagerForCenter(actor, centerId)
      val resolvedName = normalizeBilingualName(name)
      val trimmedUsername = username.trim()
      if (trimmedUsername.length < 3 || trimmedUsername.any { it.isWhitespace() }) {
        throw CoachOperationException(CoachErrorCode.EMPTY_USERNAME)
      }
      if (!PasswordSecurity.isValidPassword(rawPassword)) {
        throw CoachOperationException(CoachErrorCode.INVALID_PASSWORD)
      }
      val trimmedPhone = phone.trim()
      if (trimmedPhone.isNotEmpty() && !isValidOptionalPhone(trimmedPhone)) {
        throw CoachOperationException(CoachErrorCode.INVALID_PHONE)
      }

      val coachId = generateOpaqueId("cch")
      val userId = generateOpaqueId("usr")
      val now = System.currentTimeMillis()
      val salt = PasswordSecurity.generateSaltBase64()
      val hash = PasswordSecurity.hashPassword(rawPassword, salt)

      database.withTransaction {
        if (coreDao.existsUsername(centerId, trimmedUsername)) {
          throw CoachOperationException(CoachErrorCode.USERNAME_TAKEN)
        }
        val userEntity =
          UserEntity(
            userId = userId,
            centerId = centerId,
            role = UserRole.COACH,
            displayNameAr = resolvedName.ar,
            displayNameTr = resolvedName.tr,
            username = trimmedUsername,
            passwordHash = hash,
            passwordSalt = salt,
            mustChangePassword = mustChangePassword,
            email = email?.trim().orEmpty(),
            linkedEntityId = coachId,
          )
        val coachEntity =
          CoachEntity(
            coachId = coachId,
            centerId = centerId,
            userId = userId,
            nameAr = resolvedName.ar,
            nameTr = resolvedName.tr,
            specialty = specialty,
            phone = trimmedPhone,
            photoUri = photoUri?.takeIf { it.isNotBlank() },
            email = email?.trim()?.ifBlank { null },
            nationalId = nationalId?.trim()?.ifBlank { null },
            notes = notes.trim(),
            status = status,
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
          )
        coreDao.upsertUser(userEntity)
        coreDao.insertCoach(coachEntity)
        val syncedSpecIds =
          specOps.syncCoachSpecializationsInTx(
            centerId = centerId,
            coachId = coachId,
            specializationIds = specializationIds,
            inlineSpecializationNames = inlineSpecializationNames,
            fallbackDiscipline = specialty,
          )
        val syncedSpecs = syncedSpecIds.mapNotNull { id -> catDao.getSpecialization(centerId, id)?.toDomain() }
        coachEntity.toDomain(userEntity.toDomain()).copy(
          specializationIds = syncedSpecIds,
          specializations = syncedSpecs,
        )
      }
    }

  override suspend fun updateCoach(
    actor: SessionActor,
    centerId: String,
    coachId: String,
    name: BilingualText,
    username: String,
    specialty: CourseDiscipline,
    phone: String,
    photoUri: String?,
    email: String?,
    nationalId: String?,
    notes: String,
    newPassword: String?,
    forcePasswordChangeOnReset: Boolean,
    specializationIds: List<String>,
    inlineSpecializationNames: List<String>,
    clearPhoto: Boolean,
  ): Result<Coach> =
    runCatching {
      requireManagerForCenter(actor, centerId)
      val resolvedName = normalizeBilingualName(name)
      val trimmedUsername = username.trim()
      val trimmedPhone = phone.trim()
      if (trimmedPhone.isNotEmpty() && !isValidOptionalPhone(trimmedPhone)) {
        throw CoachOperationException(CoachErrorCode.INVALID_PHONE)
      }
      val trimmedPassword = newPassword?.trim().orEmpty()
      if (trimmedPassword.isNotEmpty() && !PasswordSecurity.isValidPassword(trimmedPassword)) {
        throw CoachOperationException(CoachErrorCode.INVALID_PASSWORD)
      }

      database.withTransaction {
        val existing =
          coachDao.getCoachById(centerId, coachId)
            ?: throw CoachOperationException(CoachErrorCode.COACH_NOT_FOUND)
        if (existing.centerId != centerId) {
          throw CoachOperationException(CoachErrorCode.CROSS_CENTER_DENIED)
        }

        val now = System.currentTimeMillis()
        var resolvedUserId = existing.userId
        var resultingUser: UserEntity? = resolvedUserId?.let { coreDao.getUser(centerId, it) }

        if (trimmedUsername.isNotEmpty() || trimmedPassword.isNotEmpty() || resultingUser != null) {
          if (trimmedUsername.length < 3 || trimmedUsername.any { it.isWhitespace() }) {
            throw CoachOperationException(CoachErrorCode.EMPTY_USERNAME)
          }
          if (coreDao.existsUsername(centerId, trimmedUsername, excludeLinkedEntityId = coachId)) {
            throw CoachOperationException(CoachErrorCode.USERNAME_TAKEN)
          }

          if (resultingUser == null) {
            if (!PasswordSecurity.isValidPassword(trimmedPassword)) {
              throw CoachOperationException(CoachErrorCode.INVALID_PASSWORD)
            }
            val newUserId = generateOpaqueId("usr")
            val salt = PasswordSecurity.generateSaltBase64()
            val hash = PasswordSecurity.hashPassword(trimmedPassword, salt)
            val createdUser =
              UserEntity(
                userId = newUserId,
                centerId = centerId,
                role = UserRole.COACH,
                displayNameAr = resolvedName.ar,
                displayNameTr = resolvedName.tr,
                username = trimmedUsername,
                passwordHash = hash,
                passwordSalt = salt,
                mustChangePassword = forcePasswordChangeOnReset,
                email = email?.trim().orEmpty(),
                linkedEntityId = coachId,
              )
            coreDao.upsertUser(createdUser)
            resolvedUserId = newUserId
            resultingUser = createdUser
          } else {
            coreDao.syncUserProfile(
              centerId = centerId,
              userId = resultingUser.userId,
              username = trimmedUsername,
              displayNameAr = resolvedName.ar,
              displayNameTr = resolvedName.tr,
              email = email?.trim().orEmpty(),
            )
            resultingUser =
              if (trimmedPassword.isNotEmpty()) {
                val salt = PasswordSecurity.generateSaltBase64()
                val hash = PasswordSecurity.hashPassword(trimmedPassword, salt)
                coreDao.updateUserCredentials(
                  centerId = centerId,
                  userId = resultingUser.userId,
                  username = trimmedUsername,
                  passwordHash = hash,
                  passwordSalt = salt,
                  mustChangePassword = forcePasswordChangeOnReset,
                )
                resultingUser.copy(
                  username = trimmedUsername,
                  displayNameAr = resolvedName.ar,
                  displayNameTr = resolvedName.tr,
                  email = email?.trim().orEmpty(),
                  passwordHash = hash,
                  passwordSalt = salt,
                  mustChangePassword = forcePasswordChangeOnReset,
                )
              } else {
                resultingUser.copy(
                  username = trimmedUsername,
                  displayNameAr = resolvedName.ar,
                  displayNameTr = resolvedName.tr,
                  email = email?.trim().orEmpty(),
                )
              }
          }
        }

        val updatedCoach =
          existing.copy(
            userId = resolvedUserId,
            nameAr = resolvedName.ar,
            nameTr = resolvedName.tr,
            specialty = specialty,
            phone = trimmedPhone,
            photoUri =
              when {
                clearPhoto -> null
                !photoUri.isNullOrBlank() -> photoUri.trim()
                else -> existing.photoUri?.takeIf { it.isNotBlank() }
              },
            email = email?.trim()?.ifBlank { null },
            nationalId = nationalId?.trim()?.ifBlank { null },
            notes = notes.trim(),
            updatedAtEpochMs = now,
          )
        coreDao.updateCoach(updatedCoach)
        val hasExplicitSpecs = specializationIds.isNotEmpty() || inlineSpecializationNames.isNotEmpty()
        val syncedSpecIds =
          if (hasExplicitSpecs) {
            specOps.syncCoachSpecializationsInTx(
              centerId = centerId,
              coachId = coachId,
              specializationIds = specializationIds,
              inlineSpecializationNames = inlineSpecializationNames,
              fallbackDiscipline = specialty,
            )
          } else {
            val existingLinks = catDao.getLinksForCoach(centerId, coachId).map { it.specializationId }
            if (existingLinks.isNotEmpty()) existingLinks
            else {
              specOps.syncCoachSpecializationsInTx(
                centerId = centerId,
                coachId = coachId,
                specializationIds = emptyList(),
                inlineSpecializationNames = emptyList(),
                fallbackDiscipline = specialty,
              )
            }
          }
        val syncedSpecs = syncedSpecIds.mapNotNull { id -> catDao.getSpecialization(centerId, id)?.toDomain() }
        updatedCoach.toDomain(resultingUser?.toDomain()).copy(
          specializationIds = syncedSpecIds,
          specializations = syncedSpecs,
        )
      }
    }

  override suspend fun updateCoachPhoto(
    actor: SessionActor,
    centerId: String,
    coachId: String,
    photoUri: String?,
  ): Result<Coach> =
    runCatching {
      requireManagerForCenter(actor, centerId)
      database.withTransaction {
        val existing =
          coachDao.getCoachById(centerId, coachId)
            ?: throw CoachOperationException(CoachErrorCode.COACH_NOT_FOUND)
        val now = System.currentTimeMillis()
        val sanitized = photoUri?.takeIf { it.isNotBlank() }
        coachDao.updateCoachPhoto(centerId, coachId, sanitized, now)
        val user = existing.userId?.let { coreDao.getUser(centerId, it)?.toDomain() }
        existing.copy(photoUri = sanitized, updatedAtEpochMs = now).toDomain(user)
      }
    }

  override suspend fun setCoachStatus(
    actor: SessionActor,
    centerId: String,
    coachId: String,
    status: CoachAccountStatus,
  ): Result<Coach> =
    runCatching {
      requireManagerForCenter(actor, centerId)
      database.withTransaction {
        val existing =
          coachDao.getCoachById(centerId, coachId)
            ?: throw CoachOperationException(CoachErrorCode.COACH_NOT_FOUND)
        val now = System.currentTimeMillis()
        coachDao.updateCoachStatus(centerId, coachId, status, now)
        val user = existing.userId?.let { coreDao.getUser(centerId, it)?.toDomain() }
        existing.copy(status = status, updatedAtEpochMs = now).toDomain(user)
      }
    }

  override suspend fun resetCoachPassword(
    actor: SessionActor,
    centerId: String,
    coachId: String,
    newPassword: String,
    forceChange: Boolean,
  ): Result<Coach> =
    runCatching {
      requireManagerForCenter(actor, centerId)
      if (!PasswordSecurity.isValidPassword(newPassword)) {
        throw CoachOperationException(CoachErrorCode.INVALID_PASSWORD)
      }
      database.withTransaction {
        val existing =
          coachDao.getCoachById(centerId, coachId)
            ?: throw CoachOperationException(CoachErrorCode.COACH_NOT_FOUND)
        val userId =
          existing.userId
            ?: throw CoachOperationException(CoachErrorCode.EMPTY_USERNAME)
        val user =
          coreDao.getUser(centerId, userId)
            ?: throw CoachOperationException(CoachErrorCode.EMPTY_USERNAME)
        val salt = PasswordSecurity.generateSaltBase64()
        val hash = PasswordSecurity.hashPassword(newPassword, salt)
        coreDao.updateUserCredentials(
          centerId = centerId,
          userId = userId,
          username = user.username.orEmpty(),
          passwordHash = hash,
          passwordSalt = salt,
          mustChangePassword = forceChange,
        )
        val updatedUser = user.copy(passwordHash = hash, passwordSalt = salt, mustChangePassword = forceChange)
        existing.toDomain(updatedUser.toDomain())
      }
    }

  override suspend fun deleteCoachSafe(
    actor: SessionActor,
    centerId: String,
    coachId: String,
  ): Result<CoachDeleteOutcome> =
    runCatching {
      requireManagerForCenter(actor, centerId)
      database.withTransaction {
        val existing =
          coachDao.getCoachById(centerId, coachId)
            ?: throw CoachOperationException(CoachErrorCode.COACH_NOT_FOUND)
        val totalLinks =
          coachDao.countCoursesForCoach(centerId, coachId) +
            coachDao.countGroupsForCoach(centerId, coachId) +
            coachDao.countSessionsForCoach(centerId, coachId) +
            coachDao.countStudentsForCoach(centerId, coachId) +
            coachDao.countAssignmentHistoryForCoach(centerId, coachId)

        if (totalLinks > 0) {
          coachDao.updateCoachStatus(
            centerId = centerId,
            coachId = coachId,
            status = CoachAccountStatus.ARCHIVED,
            updatedAt = System.currentTimeMillis(),
          )
          CoachDeleteOutcome.ARCHIVED_DUE_TO_LINKS
        } else {
          existing.userId?.let { uid -> coreDao.deleteUserById(centerId, uid) }
          coachDao.deleteCoachById(centerId, coachId)
          CoachDeleteOutcome.DELETED
        }
      }
    }

  private fun normalizeBilingualName(name: BilingualText): BilingualText {
    val ar = name.ar.trim()
    val tr = name.tr.trim()
    val resolvedAr = ar.ifBlank { tr }
    val resolvedTr = tr.ifBlank { ar }
    if (resolvedAr.isBlank()) {
      throw CoachOperationException(CoachErrorCode.EMPTY_NAME)
    }
    return BilingualText(resolvedAr, resolvedTr)
  }

  private fun isValidOptionalPhone(raw: String): Boolean {
    val digits = raw.filter { it.isDigit() }
    return digits.length in 7..15
  }
}
