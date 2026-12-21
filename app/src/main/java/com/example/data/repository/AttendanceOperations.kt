package com.example.data.repository

import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import com.example.data.local.AcademyAttendanceEntity
import com.example.data.local.AcademyDatabase
import com.example.data.local.AttendanceAuditLogEntity
import com.example.data.local.AttendanceDao
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.AttendanceSettingsEntity
import com.example.data.local.CoreAcademyDao
import com.example.data.local.OperationsDao
import com.example.data.local.QrTokenEntity
import com.example.data.local.StudentNoteAuditLogEntity
import com.example.data.local.StudentNoteEntity
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.preferences.QrPosterStorage
import com.example.domain.AttendanceTimeRules
import com.example.domain.QrTokenCodec
import com.example.domain.RegistrationDateCalculator
import com.example.model.AcademyAttendanceLog
import com.example.model.AcademyQrPair
import com.example.model.AttendanceErrorCode
import com.example.model.AttendanceOperationException
import com.example.model.AttendanceRecord
import com.example.model.AttendanceSettings
import com.example.model.AttendanceStatus
import com.example.model.BilingualText
import com.example.model.CourseQrTokenBlueprint
import com.example.model.EnrollmentStatus
import com.example.model.GeneralAttendanceStatus
import com.example.model.QrTokenStatus
import com.example.model.QrTokenType
import com.example.model.StudentNote
import com.example.model.SubscriptionStatus
import com.example.model.generateOpaqueId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class InMemoryQrPosterStorage : QrPosterStorage {
  private val posters = MutableStateFlow<Map<Pair<String, QrTokenType>, String>>(emptyMap())

  override suspend fun saveQrPosterPayload(
    centerId: String,
    type: QrTokenType,
    payload: String,
  ) {
    posters.update { current -> current + ((centerId to type) to payload) }
  }

  override suspend fun getQrPosterPayload(centerId: String, type: QrTokenType): String? =
    posters.value[centerId to type]

  override fun observeQrPosterPair(centerId: String): Flow<Pair<String?, String?>> =
    posters.map { map ->
      map[centerId to QrTokenType.ACADEMY_CHECK_IN] to
        map[centerId to QrTokenType.ACADEMY_CHECK_OUT]
    }
}

class AttendanceOperations(
  private val database: AcademyDatabase,
  private val coreDao: CoreAcademyDao,
  private val opsDao: OperationsDao,
  private val attendanceDao: AttendanceDao,
  private val posterStorage: QrPosterStorage,
) {
  private val tokenMutex = Mutex()
  private val attendanceMutex = Mutex()

  suspend fun ensureAcademyQrTokens(
    centerId: String,
    issuedBy: String = "system",
    nowEpochMs: Long = System.currentTimeMillis(),
  ): AcademyQrPair =
    tokenMutex.withLock {
      val checkIn = ensureSingleAcademyToken(centerId, QrTokenType.ACADEMY_CHECK_IN, issuedBy, nowEpochMs)
      val checkOut = ensureSingleAcademyToken(centerId, QrTokenType.ACADEMY_CHECK_OUT, issuedBy, nowEpochMs)
      AcademyQrPair(
        centerId = centerId,
        checkInTokenId = checkIn.first.tokenId,
        checkInPayload = checkIn.second,
        checkInIssuedAtEpochMs = checkIn.first.issuedAtEpochMs,
        checkOutTokenId = checkOut.first.tokenId,
        checkOutPayload = checkOut.second,
        checkOutIssuedAtEpochMs = checkOut.first.issuedAtEpochMs,
      )
    }

  private suspend fun ensureSingleAcademyToken(
    centerId: String,
    type: QrTokenType,
    issuedBy: String,
    nowEpochMs: Long,
  ): Pair<QrTokenEntity, String> {
    val active = attendanceDao.getActiveTokenByType(centerId, type)
    val storedPayload = posterStorage.getQrPosterPayload(centerId, type)
    if (active != null && storedPayload != null) {
      val parsed = QrTokenCodec.parsePayload(storedPayload)
      if (
        parsed != null &&
          parsed.centerId == centerId &&
          parsed.tokenType == type &&
          QrTokenCodec.hashToken(centerId, type, parsed.rawSecretCode) == active.tokenHash
      ) {
        return active to storedPayload
      }
    }
    return issueFreshAcademyTokenLocked(centerId, type, issuedBy, nowEpochMs)
  }

  suspend fun regenerateAcademyQrToken(
    centerId: String,
    type: QrTokenType,
    performedBy: String,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): Result<AcademyQrPair> = runCatching {
    if (type != QrTokenType.ACADEMY_CHECK_IN && type != QrTokenType.ACADEMY_CHECK_OUT) {
      throw AttendanceOperationException(AttendanceErrorCode.WRONG_OPERATION)
    }
    tokenMutex.withLock {
      issueFreshAcademyTokenLocked(centerId, type, performedBy, nowEpochMs)
      val checkIn = ensureSingleAcademyToken(centerId, QrTokenType.ACADEMY_CHECK_IN, performedBy, nowEpochMs)
      val checkOut = ensureSingleAcademyToken(centerId, QrTokenType.ACADEMY_CHECK_OUT, performedBy, nowEpochMs)
      AcademyQrPair(
        centerId = centerId,
        checkInTokenId = checkIn.first.tokenId,
        checkInPayload = checkIn.second,
        checkInIssuedAtEpochMs = checkIn.first.issuedAtEpochMs,
        checkOutTokenId = checkOut.first.tokenId,
        checkOutPayload = checkOut.second,
        checkOutIssuedAtEpochMs = checkOut.first.issuedAtEpochMs,
      )
    }
  }

  private suspend fun issueFreshAcademyTokenLocked(
    centerId: String,
    type: QrTokenType,
    issuedBy: String,
    nowEpochMs: Long,
  ): Pair<QrTokenEntity, String> {
    val rawCode = QrTokenCodec.generateRawSecretCode()
    val payload = QrTokenCodec.formatPayload(centerId = centerId, tokenType = type, rawSecretCode = rawCode)
    val tokenHash = QrTokenCodec.hashToken(centerId = centerId, tokenType = type, rawSecretCode = rawCode)
    val entity =
      QrTokenEntity(
        tokenId = generateOpaqueId("qrt"),
        centerId = centerId,
        tokenType = type,
        tokenHash = tokenHash,
        status = QrTokenStatus.ACTIVE,
        courseId = null,
        sessionId = null,
        issuedAtEpochMs = nowEpochMs,
        revokedAtEpochMs = null,
        issuedBy = issuedBy,
      )
    database.withTransaction {
      attendanceDao.revokeActiveTokensByType(
        centerId = centerId,
        tokenType = type,
        revokedAtEpochMs = nowEpochMs,
      )
      attendanceDao.insertQrToken(entity)
    }
    posterStorage.saveQrPosterPayload(centerId, type, payload)
    return entity to payload
  }

  /**
   * Structural readiness for future Course/Session QR attendance:
   * creates a center- & course-/session-scoped QR token strictly separated from Academy gate Check-In/Out.
   */
  suspend fun prepareCourseQrToken(
    centerId: String,
    courseId: String,
    sessionId: String? = null,
    performedBy: String = "manager",
    nowEpochMs: Long = System.currentTimeMillis(),
  ): Result<CourseQrTokenBlueprint> = runCatching {
    val course =
      coreDao.getCourse(centerId, courseId)
        ?: throw AttendanceOperationException(AttendanceErrorCode.INVALID_TRANSITION)
    if (sessionId != null) {
      val session =
        attendanceDao.getScheduleSessionById(centerId, sessionId)
          ?: throw AttendanceOperationException(AttendanceErrorCode.SESSION_SCHEDULE_REQUIRED)
      if (session.courseId != course.courseId) {
        throw AttendanceOperationException(AttendanceErrorCode.SESSION_SCHEDULE_REQUIRED)
      }
    }
    val tokenType =
      if (sessionId == null) QrTokenType.COURSE_ATTENDANCE else QrTokenType.SESSION_ATTENDANCE
    val rawCode = QrTokenCodec.generateRawSecretCode()
    val payload =
      QrTokenCodec.formatPayload(
        centerId = centerId,
        tokenType = tokenType,
        rawSecretCode = rawCode,
        courseId = courseId,
        sessionId = sessionId,
      )
    val tokenHash =
      QrTokenCodec.hashToken(
        centerId = centerId,
        tokenType = tokenType,
        rawSecretCode = rawCode,
        courseId = courseId,
        sessionId = sessionId,
      )
    val entity =
      QrTokenEntity(
        tokenId = generateOpaqueId("qrct"),
        centerId = centerId,
        tokenType = tokenType,
        tokenHash = tokenHash,
        status = QrTokenStatus.ACTIVE,
        courseId = courseId,
        sessionId = sessionId,
        issuedAtEpochMs = nowEpochMs,
        revokedAtEpochMs = null,
        issuedBy = performedBy,
      )
    database.withTransaction {
      attendanceDao.revokeActiveCourseTokens(
        centerId = centerId,
        tokenType = tokenType,
        courseId = courseId,
        sessionId = sessionId,
        revokedAtEpochMs = nowEpochMs,
      )
      attendanceDao.insertQrToken(entity)
    }
    CourseQrTokenBlueprint(
      tokenId = entity.tokenId,
      centerId = centerId,
      courseId = courseId,
      sessionId = sessionId,
      tokenType = tokenType,
      payload = payload,
      issuedAtEpochMs = nowEpochMs,
    )
  }

  suspend fun checkInWithQr(
    centerId: String,
    studentId: String,
    rawQrInput: String,
    nowEpochMs: Long = System.currentTimeMillis(),
    referenceDateIso: String = RegistrationDateCalculator.epochMsToIso(nowEpochMs),
  ): Result<AcademyAttendanceLog> = runCatching {
    val validatedToken =
      validateAcademyGateQr(
        expectedCenterId = centerId,
        expectedType = QrTokenType.ACADEMY_CHECK_IN,
        rawQrInput = rawQrInput,
      )

    attendanceMutex.withLock {
      try {
        database.withTransaction {
          val freshToken =
            attendanceDao.findTokenByHash(validatedToken.tokenHash)
              ?: throw AttendanceOperationException(AttendanceErrorCode.TOKEN_NOT_FOUND)
          if (freshToken.status != QrTokenStatus.ACTIVE) {
            throw AttendanceOperationException(AttendanceErrorCode.TOKEN_REVOKED)
          }

          val student =
            coreDao.getStudent(centerId, studentId)
              ?: throw AttendanceOperationException(AttendanceErrorCode.STUDENT_NOT_FOUND)
          if (!student.isActive) {
            throw AttendanceOperationException(AttendanceErrorCode.STUDENT_INACTIVE)
          }

          val allSubscriptions =
            opsDao.getAllSubscriptionsForCenter(centerId).filter { it.studentId == studentId }
          val evaluatedStatuses =
            allSubscriptions.map { sub ->
              val effectiveStatus =
                when {
                  sub.status == SubscriptionStatus.FROZEN -> SubscriptionStatus.FROZEN
                  sub.status == SubscriptionStatus.SUSPENDED -> SubscriptionStatus.SUSPENDED
                  sub.endDateIso.isNotBlank() -> {
                    val days =
                      RegistrationDateCalculator.calculateDaysBetweenSigned(
                        referenceDateIso,
                        sub.endDateIso,
                      )
                    when {
                      days <= 0 -> SubscriptionStatus.EXPIRED
                      days <= 5 -> SubscriptionStatus.EXPIRING_SOON
                      else -> SubscriptionStatus.ACTIVE
                    }
                  }
                  else -> {
                    when {
                      sub.daysRemaining <= 0 -> SubscriptionStatus.EXPIRED
                      sub.daysRemaining <= 5 -> SubscriptionStatus.EXPIRING_SOON
                      else -> SubscriptionStatus.ACTIVE
                    }
                  }
                }
              sub to effectiveStatus
            }

          val eligibleSub =
            evaluatedStatuses
              .firstOrNull { (_, status) ->
                status == SubscriptionStatus.ACTIVE || status == SubscriptionStatus.EXPIRING_SOON
              }
              ?.first

          if (eligibleSub == null) {
            when {
              evaluatedStatuses.any { it.second == SubscriptionStatus.FROZEN } ->
                throw AttendanceOperationException(AttendanceErrorCode.SUBSCRIPTION_FROZEN)
              evaluatedStatuses.any { it.second == SubscriptionStatus.SUSPENDED } ->
                throw AttendanceOperationException(AttendanceErrorCode.SUBSCRIPTION_SUSPENDED)
              else ->
                throw AttendanceOperationException(AttendanceErrorCode.NO_ELIGIBLE_SUBSCRIPTION)
            }
          }

          val existingOpen = attendanceDao.getOpenAttendanceForStudent(centerId, studentId)
          if (existingOpen != null) {
            throw AttendanceOperationException(AttendanceErrorCode.ALREADY_CHECKED_IN_OPEN)
          }

          val checkInTime = QrTokenCodec.formatEpochToTimeHhMmSs(nowEpochMs)
          val entity =
            AcademyAttendanceEntity(
              attendanceId = generateOpaqueId("attg"),
              centerId = centerId,
              studentId = studentId,
              enrollmentId = eligibleSub.enrollmentId.takeIf { it.isNotBlank() },
              courseId = null,
              sessionId = null,
              dateIso = referenceDateIso,
              checkInTime = checkInTime,
              checkInEpochMs = nowEpochMs,
              checkOutTime = null,
              checkOutEpochMs = null,
              status = GeneralAttendanceStatus.OPEN,
              studentNameSnapshotAr = student.nameAr,
              studentNameSnapshotTr = student.nameTr,
              courseNameSnapshotAr = null,
              courseNameSnapshotTr = null,
              checkInTokenId = freshToken.tokenId,
              checkOutTokenId = null,
              openLockKey = "$centerId:$studentId",
              updatedAtEpochMs = null,
              updatedBy = null,
              correctionReason = null,
            )
          attendanceDao.insertAttendanceLog(entity)
          entity.toDomain()
        }
      } catch (e: SQLiteConstraintException) {
        throw AttendanceOperationException(AttendanceErrorCode.ALREADY_CHECKED_IN_OPEN)
      }
    }
  }

  suspend fun checkOutWithQr(
    centerId: String,
    studentId: String,
    rawQrInput: String,
    nowEpochMs: Long = System.currentTimeMillis(),
    referenceDateIso: String = RegistrationDateCalculator.epochMsToIso(nowEpochMs),
  ): Result<AcademyAttendanceLog> = runCatching {
    val validatedToken =
      validateAcademyGateQr(
        expectedCenterId = centerId,
        expectedType = QrTokenType.ACADEMY_CHECK_OUT,
        rawQrInput = rawQrInput,
      )

    attendanceMutex.withLock {
      database.withTransaction {
        val freshToken =
          attendanceDao.findTokenByHash(validatedToken.tokenHash)
            ?: throw AttendanceOperationException(AttendanceErrorCode.TOKEN_NOT_FOUND)
        if (freshToken.status != QrTokenStatus.ACTIVE) {
          throw AttendanceOperationException(AttendanceErrorCode.TOKEN_REVOKED)
        }

        coreDao.getStudent(centerId, studentId)
          ?: throw AttendanceOperationException(AttendanceErrorCode.STUDENT_NOT_FOUND)

        val openRecord = attendanceDao.getOpenAttendanceForStudent(centerId, studentId)
        if (openRecord == null) {
          val todayRecords =
            attendanceDao.getAttendanceForStudentOnDate(centerId, studentId, referenceDateIso)
          if (todayRecords.any { it.status == GeneralAttendanceStatus.COMPLETED }) {
            throw AttendanceOperationException(AttendanceErrorCode.ALREADY_CHECKED_OUT)
          }
          throw AttendanceOperationException(AttendanceErrorCode.NO_OPEN_CHECK_IN)
        }

        val checkOutTime = QrTokenCodec.formatEpochToTimeHhMmSs(nowEpochMs)
        val rowsUpdated =
          attendanceDao.closeOpenAttendanceLog(
            attendanceId = openRecord.attendanceId,
            centerId = centerId,
            checkOutTime = checkOutTime,
            checkOutEpochMs = nowEpochMs,
            checkOutTokenId = freshToken.tokenId,
          )
        if (rowsUpdated != 1) {
          throw AttendanceOperationException(AttendanceErrorCode.NO_OPEN_CHECK_IN)
        }
        attendanceDao.getAttendanceById(centerId, openRecord.attendanceId)?.toDomain()
          ?: openRecord
            .copy(
              checkOutTime = checkOutTime,
              checkOutEpochMs = nowEpochMs,
              status = GeneralAttendanceStatus.COMPLETED,
              openLockKey = null,
              checkOutTokenId = freshToken.tokenId,
            )
            .toDomain()
      }
    }
  }

  private suspend fun validateAcademyGateQr(
    expectedCenterId: String,
    expectedType: QrTokenType,
    rawQrInput: String,
  ): QrTokenEntity {
    val parsed =
      QrTokenCodec.parsePayload(rawQrInput)
        ?: throw AttendanceOperationException(AttendanceErrorCode.INVALID_QR_FORMAT)
    if (parsed.centerId != expectedCenterId) {
      throw AttendanceOperationException(AttendanceErrorCode.WRONG_CENTER)
    }
    if (parsed.tokenType != expectedType) {
      throw AttendanceOperationException(AttendanceErrorCode.WRONG_OPERATION)
    }
    val hash =
      QrTokenCodec.hashToken(
        centerId = parsed.centerId,
        tokenType = parsed.tokenType,
        rawSecretCode = parsed.rawSecretCode,
        courseId = parsed.courseId,
        sessionId = parsed.sessionId,
      )
    val token =
      attendanceDao.findTokenByHash(hash)
        ?: throw AttendanceOperationException(AttendanceErrorCode.TOKEN_NOT_FOUND)
    if (token.centerId != expectedCenterId) {
      throw AttendanceOperationException(AttendanceErrorCode.WRONG_CENTER)
    }
    if (token.tokenType != expectedType) {
      throw AttendanceOperationException(AttendanceErrorCode.WRONG_OPERATION)
    }
    if (token.status != QrTokenStatus.ACTIVE) {
      throw AttendanceOperationException(AttendanceErrorCode.TOKEN_REVOKED)
    }
    return token
  }

  suspend fun correctGeneralAttendance(
    centerId: String,
    attendanceId: String,
    newStatus: GeneralAttendanceStatus,
    newCheckInTime: String,
    newCheckOutTime: String?,
    reason: String,
    performedBy: String,
    canCorrect: Boolean,
    performedByRole: String = "MANAGER",
    nowEpochMs: Long = System.currentTimeMillis(),
  ): Result<AcademyAttendanceLog> = runCatching {
    if (!canCorrect) {
      throw AttendanceOperationException(AttendanceErrorCode.PERMISSION_DENIED)
    }
    val trimmedReason = reason.trim()
    if (trimmedReason.isEmpty()) {
      throw AttendanceOperationException(AttendanceErrorCode.REASON_REQUIRED)
    }
    val normalizedCheckIn = newCheckInTime.trim()
    if (!QrTokenCodec.isValidTimeHhMmOrHhMmSs(normalizedCheckIn)) {
      throw AttendanceOperationException(AttendanceErrorCode.INVALID_TIME_FORMAT)
    }
    val normalizedCheckOut =
      if (newStatus == GeneralAttendanceStatus.OPEN) {
        null
      } else {
        val candidate = newCheckOutTime?.trim().orEmpty()
        if (!QrTokenCodec.isValidTimeHhMmOrHhMmSs(candidate)) {
          throw AttendanceOperationException(AttendanceErrorCode.INVALID_TIME_FORMAT)
        }
        candidate
      }

    attendanceMutex.withLock {
      database.withTransaction {
        val existing =
          attendanceDao.getAttendanceById(centerId, attendanceId)
            ?: throw AttendanceOperationException(AttendanceErrorCode.RECORD_NOT_FOUND)
        if (newStatus == GeneralAttendanceStatus.OPEN) {
          val otherOpen = attendanceDao.getOpenAttendanceForStudent(centerId, existing.studentId)
          if (otherOpen != null && otherOpen.attendanceId != existing.attendanceId) {
            throw AttendanceOperationException(AttendanceErrorCode.ALREADY_CHECKED_IN_OPEN)
          }
        }
        val updated =
          existing.copy(
            status = newStatus,
            checkInTime = normalizedCheckIn,
            checkOutTime = normalizedCheckOut,
            checkOutEpochMs =
              if (newStatus == GeneralAttendanceStatus.OPEN) null
              else (existing.checkOutEpochMs ?: nowEpochMs),
            openLockKey =
              if (newStatus == GeneralAttendanceStatus.OPEN) "$centerId:${existing.studentId}"
              else null,
            updatedAtEpochMs = nowEpochMs,
            updatedBy = performedBy,
            correctionReason = trimmedReason,
          )
        attendanceDao.upsertAttendanceLog(updated)
        attendanceDao.insertAttendanceAuditLog(
          AttendanceAuditLogEntity(
            auditId = generateOpaqueId("aaud"),
            centerId = centerId,
            attendanceId = existing.attendanceId,
            studentId = existing.studentId,
            scope = "GENERAL",
            actionType = "MANUAL_CORRECTION",
            oldStatus = existing.status.name,
            newStatus = newStatus.name,
            oldCheckInTime = existing.checkInTime,
            newCheckInTime = normalizedCheckIn,
            oldCheckOutTime = existing.checkOutTime,
            newCheckOutTime = normalizedCheckOut,
            reason = trimmedReason,
            performedBy = performedBy,
            performedByRole = performedByRole,
            originalTime = QrTokenCodec.formatTimeWithSecondsDisplay(existing.checkInTime, existing.checkInEpochMs),
            createdAtEpochMs = nowEpochMs,
          ),
        )
        updated.toDomain()
      }
    }
  }

  suspend fun correctCourseAttendance(
    centerId: String,
    recordId: String,
    newStatus: AttendanceStatus,
    newCheckInTime: String,
    reason: String,
    performedBy: String,
    canConfirm: Boolean,
    performedByRole: String = "MANAGER",
    gracePeriodElapsed: Boolean = true,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): Result<AttendanceRecord> = runCatching {
    if (!canConfirm) {
      throw AttendanceOperationException(AttendanceErrorCode.PERMISSION_DENIED)
    }
    val trimmedReason = reason.trim()
    if (trimmedReason.isEmpty()) {
      throw AttendanceOperationException(AttendanceErrorCode.REASON_REQUIRED)
    }

    database.withTransaction {
      val existing =
        attendanceDao.getCourseAttendanceById(centerId, recordId)
          ?: throw AttendanceOperationException(AttendanceErrorCode.RECORD_NOT_FOUND)
      if (newStatus == AttendanceStatus.LATE) {
        val session =
          attendanceDao.getScheduleSessionById(centerId, existing.sessionId)
            ?: throw AttendanceOperationException(AttendanceErrorCode.SESSION_SCHEDULE_REQUIRED)
        if (session.timeRange.isBlank()) {
          throw AttendanceOperationException(AttendanceErrorCode.SESSION_SCHEDULE_REQUIRED)
        }
      }
      if (newStatus == AttendanceStatus.ABSENT && !gracePeriodElapsed) {
        throw AttendanceOperationException(AttendanceErrorCode.GRACE_PERIOD_NOT_ELAPSED)
      }
      val resolvedTime =
        when (newStatus) {
          AttendanceStatus.ABSENT, AttendanceStatus.PENDING -> "--:--:--"
          AttendanceStatus.PRESENT, AttendanceStatus.LATE -> {
            val trimmed = newCheckInTime.trim()
            if (!QrTokenCodec.isValidTimeHhMmOrHhMmSs(trimmed)) {
              throw AttendanceOperationException(AttendanceErrorCode.INVALID_TIME_FORMAT)
            }
            trimmed
          }
        }
      val updated =
        existing.copy(
          status = newStatus,
          checkInTime = resolvedTime,
          originalRecordedAtEpochMs = existing.originalRecordedAtEpochMs ?: existing.recordedAtEpochMs,
          updatedAtEpochMs = nowEpochMs,
          updatedBy = performedBy,
          correctionReason = trimmedReason,
        )
      opsDao.upsertAttendanceRecord(updated)
      attendanceDao.insertAttendanceAuditLog(
        AttendanceAuditLogEntity(
          auditId = generateOpaqueId("aaud"),
          centerId = centerId,
          attendanceId = existing.recordId,
          studentId = existing.studentId,
          scope = "COURSE",
          actionType = "MANUAL_CORRECTION",
          oldStatus = existing.status.name,
          newStatus = newStatus.name,
          oldCheckInTime = existing.checkInTime,
          newCheckInTime = resolvedTime,
          oldCheckOutTime = existing.checkOutTime,
          newCheckOutTime = existing.checkOutTime,
          reason = trimmedReason,
          performedBy = performedBy,
          performedByRole = performedByRole,
          originalTime =
            QrTokenCodec.formatTimeWithSecondsDisplay(
              existing.checkInTime,
              existing.originalRecordedAtEpochMs ?: existing.recordedAtEpochMs,
            ),
          createdAtEpochMs = nowEpochMs,
        ),
      )
      updated.toDomain()
    }
  }

  suspend fun getAttendanceSettings(centerId: String): AttendanceSettings =
    attendanceDao.getAttendanceSettings(centerId)?.toDomain()
      ?: AttendanceSettings(centerId = centerId)

  suspend fun saveAttendanceSettings(
    settings: AttendanceSettings,
    canManage: Boolean,
    performedBy: String,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): Result<AttendanceSettings> = runCatching {
    if (!canManage) {
      throw AttendanceOperationException(AttendanceErrorCode.PERMISSION_DENIED)
    }
    val sanitized =
      settings.copy(
        lateGraceMinutes = settings.lateGraceMinutes.coerceIn(0, 120),
        updatedBy = performedBy,
        updatedAtEpochMs = nowEpochMs,
      )
    attendanceDao.upsertAttendanceSettings(sanitized.toEntity())
    sanitized
  }

  /**
   * Records Course QR attendance (NO course check-out).
   * Enforces: settings enabled, valid active token in same centerId, active student,
   * active OPEN academy gate check-in, course enrollment, eligible subscription,
   * grace-period evaluation (PRESENT vs LATE), and DB-level dedupeKey uniqueness.
   */
  suspend fun recordCourseAttendanceWithQr(
    centerId: String,
    studentId: String,
    rawQrInput: String,
    nowEpochMs: Long = System.currentTimeMillis(),
    referenceDateIso: String = RegistrationDateCalculator.epochMsToIso(nowEpochMs),
  ): Result<AttendanceRecord> = runCatching {
    val parsed =
      QrTokenCodec.parsePayload(rawQrInput)
        ?: throw AttendanceOperationException(AttendanceErrorCode.INVALID_QR_FORMAT)
    if (parsed.centerId != centerId) {
      throw AttendanceOperationException(AttendanceErrorCode.WRONG_CENTER)
    }
    if (
      parsed.tokenType != QrTokenType.COURSE_ATTENDANCE &&
        parsed.tokenType != QrTokenType.SESSION_ATTENDANCE
    ) {
      throw AttendanceOperationException(AttendanceErrorCode.WRONG_OPERATION)
    }
    val hash =
      QrTokenCodec.hashToken(
        centerId = parsed.centerId,
        tokenType = parsed.tokenType,
        rawSecretCode = parsed.rawSecretCode,
        courseId = parsed.courseId,
        sessionId = parsed.sessionId,
      )

    attendanceMutex.withLock {
      try {
        database.withTransaction {
          val settings =
            attendanceDao.getAttendanceSettings(centerId)?.toDomain()
              ?: AttendanceSettings(centerId = centerId)
          if (!settings.courseAttendanceEnabled) {
            throw AttendanceOperationException(AttendanceErrorCode.COURSE_ATTENDANCE_DISABLED)
          }
          if (!settings.courseQrEnabled) {
            throw AttendanceOperationException(AttendanceErrorCode.COURSE_QR_DISABLED)
          }

          val token =
            attendanceDao.findTokenByHash(hash)
              ?: throw AttendanceOperationException(AttendanceErrorCode.TOKEN_NOT_FOUND)
          if (token.centerId != centerId) {
            throw AttendanceOperationException(AttendanceErrorCode.WRONG_CENTER)
          }
          if (token.status != QrTokenStatus.ACTIVE) {
            throw AttendanceOperationException(AttendanceErrorCode.TOKEN_REVOKED)
          }
          val courseId =
            token.courseId?.takeIf { it.isNotBlank() }
              ?: throw AttendanceOperationException(AttendanceErrorCode.INVALID_QR_FORMAT)
          val course =
            coreDao.getCourse(centerId, courseId)
              ?: throw AttendanceOperationException(AttendanceErrorCode.INVALID_QR_FORMAT)

          val student =
            coreDao.getStudent(centerId, studentId)
              ?: throw AttendanceOperationException(AttendanceErrorCode.STUDENT_NOT_FOUND)
          if (!student.isActive) {
            throw AttendanceOperationException(AttendanceErrorCode.STUDENT_INACTIVE)
          }

          // Must have an active academy gate check-in
          attendanceDao.getOpenAttendanceForStudent(centerId, studentId)
            ?: throw AttendanceOperationException(AttendanceErrorCode.NO_ACTIVE_ACADEMY_CHECK_IN)

          // Must be actively enrolled in this course in this center
          val enrollment =
            opsDao.getEnrollmentForStudentAndCourse(centerId, studentId, courseId)
              ?.takeIf { it.status == EnrollmentStatus.ACTIVE }
              ?: throw AttendanceOperationException(AttendanceErrorCode.NOT_ENROLLED_IN_COURSE)

          // Must have an eligible (ACTIVE / EXPIRING_SOON) subscription
          val subscriptions =
            opsDao.getAllSubscriptionsForCenter(centerId).filter { it.studentId == studentId }
          val hasEligibleSub =
            subscriptions.any { sub ->
              val effectiveStatus =
                when {
                  sub.status == SubscriptionStatus.FROZEN -> SubscriptionStatus.FROZEN
                  sub.status == SubscriptionStatus.SUSPENDED -> SubscriptionStatus.SUSPENDED
                  sub.endDateIso.isNotBlank() -> {
                    val days =
                      RegistrationDateCalculator.calculateDaysBetweenSigned(
                        referenceDateIso,
                        sub.endDateIso,
                      )
                    when {
                      days <= 0 -> SubscriptionStatus.EXPIRED
                      days <= 5 -> SubscriptionStatus.EXPIRING_SOON
                      else -> SubscriptionStatus.ACTIVE
                    }
                  }
                  else -> {
                    when {
                      sub.daysRemaining <= 0 -> SubscriptionStatus.EXPIRED
                      sub.daysRemaining <= 5 -> SubscriptionStatus.EXPIRING_SOON
                      else -> SubscriptionStatus.ACTIVE
                    }
                  }
                }
              effectiveStatus == SubscriptionStatus.ACTIVE ||
                effectiveStatus == SubscriptionStatus.EXPIRING_SOON
            }
          if (!hasEligibleSub) {
            when {
              subscriptions.any { it.status == SubscriptionStatus.FROZEN } ->
                throw AttendanceOperationException(AttendanceErrorCode.SUBSCRIPTION_FROZEN)
              subscriptions.any { it.status == SubscriptionStatus.SUSPENDED } ->
                throw AttendanceOperationException(AttendanceErrorCode.SUBSCRIPTION_SUSPENDED)
              else ->
                throw AttendanceOperationException(AttendanceErrorCode.NO_ELIGIBLE_SUBSCRIPTION)
            }
          }

          val dedupeKey = "$centerId:$studentId:$courseId:$referenceDateIso"
          val existingByDedupe = attendanceDao.getCourseAttendanceByDedupeKey(centerId, dedupeKey)
          val existingByDate =
            attendanceDao.getCourseAttendanceForStudentDate(
              centerId = centerId,
              studentId = studentId,
              courseId = courseId,
              dateIso = referenceDateIso,
            )
          if (existingByDedupe != null || existingByDate != null) {
            throw AttendanceOperationException(AttendanceErrorCode.DUPLICATE_COURSE_ATTENDANCE)
          }

          val sessionId = token.sessionId ?: ""
          val session =
            if (sessionId.isNotBlank()) attendanceDao.getScheduleSessionById(centerId, sessionId)
            else null
          val parsedRange =
            AttendanceTimeRules.parseTimeRangeMinutes(
              session?.timeRange ?: course.scheduleSummaryAr,
            )
          val status =
            AttendanceTimeRules.evaluateScanStatus(
              scanEpochMs = nowEpochMs,
              scheduledStartMinute = parsedRange?.first,
              lateGraceMinutes = settings.lateGraceMinutes,
            )
          val timeHhMmSs = QrTokenCodec.formatEpochToTimeHhMmSs(nowEpochMs)
          val entity =
            AttendanceRecordEntity(
              recordId = generateOpaqueId("attc"),
              centerId = centerId,
              studentId = studentId,
              courseId = courseId,
              sessionId = sessionId.ifBlank {
                opsDao.getFirstSessionForCourse(centerId, courseId)
                  ?.sessionId
                  .orEmpty()
              },
              dateIso = referenceDateIso,
              status = status,
              checkInTime = timeHhMmSs,
              checkOutTime = null, // No course check-out
              studentNameSnapshotAr = student.nameAr,
              studentNameSnapshotTr = student.nameTr,
              courseTitleSnapshotAr = course.titleAr,
              courseTitleSnapshotTr = course.titleTr,
              recordedAtEpochMs = nowEpochMs,
              groupId = enrollment.groupId,
              enrollmentId = enrollment.enrollmentId,
              qrTokenId = token.tokenId,
              recordedByUserId = studentId,
              recordedByRole = "STUDENT_QR",
              originalRecordedAtEpochMs = nowEpochMs,
              dedupeKey = dedupeKey,
            )
          attendanceDao.insertCourseAttendanceRecord(entity)
          entity.toDomain()
        }
      } catch (e: SQLiteConstraintException) {
        throw AttendanceOperationException(AttendanceErrorCode.DUPLICATE_COURSE_ATTENDANCE)
      }
    }
  }

  suspend fun addStudentNote(
    centerId: String,
    studentId: String,
    title: String,
    details: String,
    authorUserId: String,
    authorName: String,
    authorRole: String,
    canWrite: Boolean,
    visibleToStudent: Boolean = false,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): Result<StudentNote> = runCatching {
    if (!canWrite) {
      throw AttendanceOperationException(AttendanceErrorCode.PERMISSION_DENIED)
    }
    val trimmedTitle = title.trim()
    val trimmedDetails = details.trim()
    if (trimmedTitle.isEmpty() || trimmedDetails.isEmpty()) {
      throw AttendanceOperationException(AttendanceErrorCode.REASON_REQUIRED)
    }
    coreDao.getStudent(centerId, studentId)
      ?: throw AttendanceOperationException(AttendanceErrorCode.STUDENT_NOT_FOUND)
    val entity =
      StudentNoteEntity(
        noteId = generateOpaqueId("snote"),
        centerId = centerId,
        studentId = studentId,
        title = trimmedTitle,
        details = trimmedDetails,
        authorUserId = authorUserId,
        authorName = authorName,
        authorRole = authorRole,
        createdAtEpochMs = nowEpochMs,
        visibleToStudent = visibleToStudent,
      )
    attendanceDao.upsertStudentNote(entity)
    entity.toDomain()
  }

  suspend fun editStudentNote(
    centerId: String,
    noteId: String,
    newTitle: String,
    newDetails: String,
    reason: String,
    editedByUserId: String,
    editedByName: String,
    editedByRole: String,
    canEdit: Boolean,
    visibleToStudent: Boolean? = null,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): Result<StudentNote> = runCatching {
    if (!canEdit) {
      throw AttendanceOperationException(AttendanceErrorCode.PERMISSION_DENIED)
    }
    val trimmedTitle = newTitle.trim()
    val trimmedDetails = newDetails.trim()
    val trimmedReason = reason.trim()
    if (trimmedTitle.isEmpty() || trimmedDetails.isEmpty() || trimmedReason.isEmpty()) {
      throw AttendanceOperationException(AttendanceErrorCode.REASON_REQUIRED)
    }
    database.withTransaction {
      val existing =
        attendanceDao.getStudentNoteById(centerId, noteId)
          ?: throw AttendanceOperationException(AttendanceErrorCode.RECORD_NOT_FOUND)
      if (editedByRole == "COACH" && existing.authorUserId != editedByUserId) {
        throw AttendanceOperationException(AttendanceErrorCode.PERMISSION_DENIED)
      }
      val updated =
        existing.copy(
          title = trimmedTitle,
          details = trimmedDetails,
          updatedAtEpochMs = nowEpochMs,
          updatedByName = editedByName,
          updatedByRole = editedByRole,
          visibleToStudent = visibleToStudent ?: existing.visibleToStudent,
        )
      attendanceDao.upsertStudentNote(updated)
      attendanceDao.insertStudentNoteAuditLog(
        StudentNoteAuditLogEntity(
          auditId = generateOpaqueId("sna"),
          centerId = centerId,
          noteId = existing.noteId,
          studentId = existing.studentId,
          oldTitle = existing.title,
          newTitle = trimmedTitle,
          oldDetails = existing.details,
          newDetails = trimmedDetails,
          reason = trimmedReason,
          editedByUserId = editedByUserId,
          editedByName = editedByName,
          editedByRole = editedByRole,
          editedAtEpochMs = nowEpochMs,
        ),
      )
      updated.toDomain()
    }
  }
}
