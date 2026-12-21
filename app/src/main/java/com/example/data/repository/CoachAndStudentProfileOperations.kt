package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AcademyDatabase
import com.example.data.local.AttendanceDao
import com.example.data.local.CoachDao
import com.example.data.local.CoachDocumentEntity
import com.example.data.local.CoachEvaluationEntity
import com.example.data.local.CoachProfileAuditLogEntity
import com.example.data.local.CoachProfileDao
import com.example.data.local.CoachProfileEntity
import com.example.data.local.CoreAcademyDao
import com.example.data.local.ProfileDocumentStorage
import com.example.data.local.StudentEditRequestEntity
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.domain.RegistrationDateCalculator
import com.example.domain.RegistrationValidator
import com.example.model.CoachDocument
import com.example.model.CoachDocumentType
import com.example.model.CoachEvaluation
import com.example.model.CoachProfileAuditLog
import com.example.model.CoachProfileDetails
import com.example.model.ProfileEditRequestStatus
import com.example.model.ProfileErrorCode
import com.example.model.ProfileOperationException
import com.example.model.SessionActor
import com.example.model.StudentNote
import com.example.model.StudentProfileEditRequest
import com.example.model.UserRole
import com.example.model.generateOpaqueId
import java.io.File

internal class CoachAndStudentProfileOperations(
  private val database: AcademyDatabase,
  private val coreDao: CoreAcademyDao,
  private val coachDao: CoachDao,
  private val attendanceDao: AttendanceDao,
  private val profileDao: CoachProfileDao,
  private val wallClockMs: () -> Long = { System.currentTimeMillis() },
  private val appFilesDir: File? = null,
) {

  suspend fun getCoachProfileAuthorized(
    actor: SessionActor,
    centerId: String,
    coachId: String,
  ): Result<CoachProfileDetails> = runCatching {
    if (actor.centerId != centerId) {
      throw ProfileOperationException(ProfileErrorCode.CROSS_CENTER_DENIED)
    }
    when (actor.role) {
      UserRole.MANAGER -> Unit
      UserRole.COACH -> {
        if (actor.linkedEntityId != coachId) {
          throw ProfileOperationException(ProfileErrorCode.PERMISSION_DENIED)
        }
      }
      UserRole.STUDENT -> throw ProfileOperationException(ProfileErrorCode.PERMISSION_DENIED)
    }
    val coach =
      coachDao.getCoachById(centerId, coachId)
        ?: throw ProfileOperationException(ProfileErrorCode.COACH_NOT_FOUND)
    val details =
      profileDao.getCoachProfile(centerId, coachId)?.toDomain()
        ?: CoachProfileDetails(
          coachId = coach.coachId,
          centerId = coach.centerId,
          joinDateIso = RegistrationDateCalculator.formatCoachJoinDateOrEmpty(null, coach.createdAtEpochMs),
        )
    if (actor.role == UserRole.COACH) {
      details.copy(adminNotes = "")
    } else {
      details
    }
  }

  suspend fun saveCoachProfileDetails(
    actor: SessionActor,
    details: CoachProfileDetails,
    reason: String = "",
  ): Result<CoachProfileDetails> = runCatching {
    if (actor.centerId != details.centerId) {
      throw ProfileOperationException(ProfileErrorCode.CROSS_CENTER_DENIED)
    }
    if (actor.role != UserRole.MANAGER) {
      throw ProfileOperationException(ProfileErrorCode.PERMISSION_DENIED)
    }
    val coach =
      coachDao.getCoachById(details.centerId, details.coachId)
        ?: throw ProfileOperationException(ProfileErrorCode.COACH_NOT_FOUND)

    val now = wallClockMs()
    val actorLabel = actor.displayName.ifBlank { actor.userId.ifBlank { "manager" } }
    val normalized =
      details.copy(
        joinDateIso =
          RegistrationDateCalculator.formatCoachJoinDateOrEmpty(
            details.joinDateIso,
            coach.createdAtEpochMs,
          ),
        bio = details.bio.trim(),
        qualifications = details.qualifications.trim(),
        certifications = details.certifications.trim(),
        completedCourses = details.completedCourses.trim(),
        experience = details.experience.trim(),
        achievements = details.achievements.trim(),
        skills = details.skills.trim(),
        adminNotes = details.adminNotes.trim(),
        updatedBy = actorLabel,
        updatedAtEpochMs = now,
      )

    database.withTransaction {
      val prev = profileDao.getCoachProfile(details.centerId, details.coachId)?.toDomain()
      profileDao.upsertCoachProfile(normalized.toEntity())

      val changedFields = mutableListOf<Triple<String, String, String>>()
      fun recordDiff(section: String, oldVal: String, newVal: String) {
        if (oldVal.trim() != newVal.trim()) {
          changedFields += Triple(section, oldVal.trim(), newVal.trim())
        }
      }
      recordDiff("joinDateIso", prev?.joinDateIso.orEmpty(), normalized.joinDateIso)
      recordDiff("bio", prev?.bio.orEmpty(), normalized.bio)
      recordDiff("qualifications", prev?.qualifications.orEmpty(), normalized.qualifications)
      recordDiff("certifications", prev?.certifications.orEmpty(), normalized.certifications)
      recordDiff("completedCourses", prev?.completedCourses.orEmpty(), normalized.completedCourses)
      recordDiff("experience", prev?.experience.orEmpty(), normalized.experience)
      recordDiff("achievements", prev?.achievements.orEmpty(), normalized.achievements)
      recordDiff("skills", prev?.skills.orEmpty(), normalized.skills)
      recordDiff("adminNotes", prev?.adminNotes.orEmpty(), normalized.adminNotes)
      if ((prev?.allowCoachViewFinance ?: true) != normalized.allowCoachViewFinance) {
        changedFields +=
          Triple(
            "allowCoachViewFinance",
            (prev?.allowCoachViewFinance ?: true).toString(),
            normalized.allowCoachViewFinance.toString(),
          )
      }

      if (changedFields.isNotEmpty()) {
        changedFields.forEach { (section, oldVal, newVal) ->
          profileDao.insertCoachAuditLog(
            CoachProfileAuditLogEntity(
              auditId = generateOpaqueId("cpal"),
              centerId = details.centerId,
              coachId = details.coachId,
              actionType =
                if (section == "allowCoachViewFinance") "FINANCE_VISIBILITY_CHANGED"
                else "PROFILE_UPDATE",
              sectionName = section,
              oldValue = oldVal.take(180),
              newValue = newVal.take(180),
              reason = reason.trim().ifBlank { "تحديث ملف المدرب" },
              performedByUserId = actor.userId,
              performedByName = actorLabel,
              performedByRole = actor.role.name,
              createdAtEpochMs = now,
            ),
          )
        }
      }
    }
    normalized
  }

  suspend fun addCoachDocument(
    actor: SessionActor,
    centerId: String,
    coachId: String,
    title: String,
    docType: CoachDocumentType,
    relativePath: String,
    mimeType: String,
    issueDateIso: String = "",
    notes: String = "",
  ): Result<CoachDocument> = runCatching {
    if (actor.centerId != centerId) {
      throw ProfileOperationException(ProfileErrorCode.CROSS_CENTER_DENIED)
    }
    if (actor.role != UserRole.MANAGER) {
      throw ProfileOperationException(ProfileErrorCode.PERMISSION_DENIED)
    }
    val cleanTitle = title.trim()
    val cleanPath = relativePath.trim()
    if (cleanTitle.isEmpty() || cleanPath.isEmpty()) {
      throw ProfileOperationException(ProfileErrorCode.EMPTY_INPUT)
    }
    if (!ProfileDocumentStorage.isManagedDocumentPathForCenter(cleanPath, centerId)) {
      throw ProfileOperationException(ProfileErrorCode.INVALID_DOCUMENT_PATH)
    }
    coachDao.getCoachById(centerId, coachId)
      ?: throw ProfileOperationException(ProfileErrorCode.COACH_NOT_FOUND)

    val now = wallClockMs()
    val actorLabel = actor.displayName.ifBlank { actor.userId.ifBlank { "manager" } }
    val entity =
      CoachDocumentEntity(
        documentId = generateOpaqueId("cdoc"),
        centerId = centerId,
        coachId = coachId,
        title = cleanTitle,
        docType = docType,
        relativePath = cleanPath,
        mimeType = mimeType.ifBlank { "image/jpeg" },
        issueDateIso = issueDateIso.trim(),
        notes = notes.trim(),
        uploadedByUserId = actor.userId,
        createdAtEpochMs = now,
      )
    database.withTransaction {
      profileDao.upsertCoachDocument(entity)
      profileDao.insertCoachAuditLog(
        CoachProfileAuditLogEntity(
          auditId = generateOpaqueId("cpal"),
          centerId = centerId,
          coachId = coachId,
          actionType = "DOCUMENT_ADDED",
          sectionName = docType.name,
          oldValue = "",
          newValue = cleanTitle,
          reason = notes.trim().ifBlank { cleanTitle },
          performedByUserId = actor.userId,
          performedByName = actorLabel,
          performedByRole = actor.role.name,
          createdAtEpochMs = now,
        ),
      )
    }
    entity.toDomain()
  }

  suspend fun deleteCoachDocument(
    actor: SessionActor,
    centerId: String,
    documentId: String,
    reason: String = "",
  ): Result<Unit> = runCatching {
    if (actor.centerId != centerId) {
      throw ProfileOperationException(ProfileErrorCode.CROSS_CENTER_DENIED)
    }
    if (actor.role != UserRole.MANAGER) {
      throw ProfileOperationException(ProfileErrorCode.PERMISSION_DENIED)
    }
    val existing =
      profileDao.getDocumentById(centerId, documentId)
        ?: throw ProfileOperationException(ProfileErrorCode.DOCUMENT_NOT_FOUND)
    val now = wallClockMs()
    val actorLabel = actor.displayName.ifBlank { actor.userId.ifBlank { "manager" } }
    database.withTransaction {
      profileDao.deleteCoachDocument(centerId, documentId)
      profileDao.insertCoachAuditLog(
        CoachProfileAuditLogEntity(
          auditId = generateOpaqueId("cpal"),
          centerId = centerId,
          coachId = existing.coachId,
          actionType = "DOCUMENT_REMOVED",
          sectionName = existing.docType.name,
          oldValue = existing.title,
          newValue = "",
          reason = reason.trim().ifBlank { "حذف مستند مدرب" },
          performedByUserId = actor.userId,
          performedByName = actorLabel,
          performedByRole = actor.role.name,
          createdAtEpochMs = now,
        ),
      )
    }
    if (appFilesDir != null) {
      ProfileDocumentStorage.deleteDocumentFile(appFilesDir, centerId, existing.relativePath)
    }
  }

  suspend fun addCoachEvaluation(
    actor: SessionActor,
    centerId: String,
    coachId: String,
    rating: Int,
    summary: String,
    strengths: String = "",
    improvements: String = "",
    evaluationDateIso: String = RegistrationDateCalculator.todayIso(),
  ): Result<CoachEvaluation> = runCatching {
    if (actor.centerId != centerId) {
      throw ProfileOperationException(ProfileErrorCode.CROSS_CENTER_DENIED)
    }
    if (actor.role != UserRole.MANAGER) {
      throw ProfileOperationException(ProfileErrorCode.PERMISSION_DENIED)
    }
    if (rating !in 1..5) {
      throw ProfileOperationException(ProfileErrorCode.INVALID_RATING)
    }
    val cleanSummary = summary.trim()
    if (cleanSummary.isEmpty()) {
      throw ProfileOperationException(ProfileErrorCode.EMPTY_INPUT)
    }
    coachDao.getCoachById(centerId, coachId)
      ?: throw ProfileOperationException(ProfileErrorCode.COACH_NOT_FOUND)

    val now = wallClockMs()
    val actorLabel = actor.displayName.ifBlank { actor.userId.ifBlank { "manager" } }
    val entity =
      CoachEvaluationEntity(
        evaluationId = generateOpaqueId("ceval"),
        centerId = centerId,
        coachId = coachId,
        evaluatorUserId = actor.userId,
        evaluatorName = actorLabel,
        rating = rating,
        summary = cleanSummary,
        strengths = strengths.trim(),
        improvements = improvements.trim(),
        evaluationDateIso = evaluationDateIso.trim().ifBlank { RegistrationDateCalculator.todayIso() },
        createdAtEpochMs = now,
      )
    database.withTransaction {
      profileDao.insertCoachEvaluation(entity)
      profileDao.insertCoachAuditLog(
        CoachProfileAuditLogEntity(
          auditId = generateOpaqueId("cpal"),
          centerId = centerId,
          coachId = coachId,
          actionType = "EVALUATION_ADDED",
          sectionName = "evaluation",
          oldValue = "",
          newValue = "$rating/5 — ${cleanSummary.take(120)}",
          reason = cleanSummary.take(180),
          performedByUserId = actor.userId,
          performedByName = actorLabel,
          performedByRole = actor.role.name,
          createdAtEpochMs = now,
        ),
      )
    }
    entity.toDomain()
  }

  suspend fun updateStudentNoteVisibility(
    actor: SessionActor,
    centerId: String,
    noteId: String,
    visibleToStudent: Boolean,
  ): Result<StudentNote> = runCatching {
    if (actor.centerId != centerId) {
      throw ProfileOperationException(ProfileErrorCode.CROSS_CENTER_DENIED)
    }
    if (actor.role != UserRole.MANAGER) {
      throw ProfileOperationException(ProfileErrorCode.PERMISSION_DENIED)
    }
    val existing =
      attendanceDao.getStudentNoteById(centerId, noteId)
        ?: throw ProfileOperationException(ProfileErrorCode.REQUEST_NOT_FOUND)
    val actorLabel = actor.displayName.ifBlank { actor.userId.ifBlank { "manager" } }
    val updated =
      existing.copy(
        visibleToStudent = visibleToStudent,
        updatedAtEpochMs = wallClockMs(),
        updatedByName = actorLabel,
        updatedByRole = actor.role.name,
      )
    attendanceDao.upsertStudentNote(updated)
    updated.toDomain()
  }

  suspend fun submitStudentProfileEditRequest(
    actor: SessionActor,
    request: StudentProfileEditRequest,
  ): Result<StudentProfileEditRequest> = runCatching {
    if (actor.centerId != request.centerId) {
      throw ProfileOperationException(ProfileErrorCode.CROSS_CENTER_DENIED)
    }
    when (actor.role) {
      UserRole.STUDENT -> {
        if (actor.linkedEntityId != request.studentId) {
          throw ProfileOperationException(ProfileErrorCode.PERMISSION_DENIED)
        }
      }
      UserRole.MANAGER -> Unit
      UserRole.COACH -> throw ProfileOperationException(ProfileErrorCode.PERMISSION_DENIED)
    }
    coreDao.getStudent(request.centerId, request.studentId)
      ?: throw ProfileOperationException(ProfileErrorCode.STUDENT_NOT_FOUND)

    val cleanPhone = request.requestedPhone.trim()
    val cleanSecPhone = request.requestedSecondaryPhone.trim()
    val cleanEmergencyPhone = request.requestedEmergencyPhone.trim()
    if (!RegistrationValidator.isValidPhone(cleanPhone)) {
      throw ProfileOperationException(ProfileErrorCode.INVALID_PHONE)
    }
    if (cleanSecPhone.isNotEmpty() && !RegistrationValidator.isValidPhone(cleanSecPhone)) {
      throw ProfileOperationException(ProfileErrorCode.INVALID_PHONE)
    }
    if (cleanEmergencyPhone.isNotEmpty() && !RegistrationValidator.isValidPhone(cleanEmergencyPhone)) {
      throw ProfileOperationException(ProfileErrorCode.INVALID_PHONE)
    }

    val now = wallClockMs()
    val requestedId = request.requestId.trim()
    val safeRequestId =
      if (requestedId.isBlank()) {
        generateOpaqueId("sreq")
      } else {
        val existing = profileDao.findEditRequestByIdGlobal(requestedId)
        if (existing != null) {
          throw ProfileOperationException(
            if (existing.centerId != request.centerId) {
              ProfileErrorCode.CROSS_CENTER_DENIED
            } else if (existing.studentId != request.studentId) {
              ProfileErrorCode.PERMISSION_DENIED
            } else {
              ProfileErrorCode.INVALID_REQUEST_STATE
            },
          )
        }
        requestedId
      }
    val entity =
      StudentEditRequestEntity(
        requestId = safeRequestId,
        centerId = request.centerId,
        studentId = request.studentId,
        submittedByUserId = actor.userId,
        requestedPhone = cleanPhone,
        requestedSecondaryPhone = cleanSecPhone,
        requestedEmail = request.requestedEmail.trim(),
        requestedCountry = request.requestedCountry.trim(),
        requestedCity = request.requestedCity.trim(),
        requestedDistrict = request.requestedDistrict.trim(),
        requestedStreetAddress = request.requestedStreetAddress.trim(),
        requestedEmergencyName = request.requestedEmergencyName.trim(),
        requestedEmergencyPhone = cleanEmergencyPhone,
        requestedNotes = request.requestedNotes.trim(),
        status = ProfileEditRequestStatus.PENDING,
        reviewNote = "",
        reviewedByUserId = null,
        reviewedByName = null,
        submittedAtEpochMs = now,
        reviewedAtEpochMs = null,
      )
    profileDao.insertStudentEditRequest(entity)
    entity.toDomain()
  }

  suspend fun reviewStudentProfileEditRequest(
    actor: SessionActor,
    centerId: String,
    requestId: String,
    approve: Boolean,
    reviewNote: String = "",
  ): Result<StudentProfileEditRequest> = runCatching {
    if (actor.centerId != centerId) {
      throw ProfileOperationException(ProfileErrorCode.CROSS_CENTER_DENIED)
    }
    if (actor.role != UserRole.MANAGER) {
      throw ProfileOperationException(ProfileErrorCode.PERMISSION_DENIED)
    }
    val req =
      profileDao.getEditRequestById(centerId, requestId)
        ?: throw ProfileOperationException(ProfileErrorCode.REQUEST_NOT_FOUND)
    if (req.status != ProfileEditRequestStatus.PENDING) {
      throw ProfileOperationException(ProfileErrorCode.INVALID_REQUEST_STATE)
    }
    val now = wallClockMs()
    val actorLabel = actor.displayName.ifBlank { actor.userId.ifBlank { "manager" } }
    val updatedReq =
      req.copy(
        status =
          if (approve) ProfileEditRequestStatus.APPROVED
          else ProfileEditRequestStatus.REJECTED,
        reviewNote = reviewNote.trim(),
        reviewedByUserId = actor.userId,
        reviewedByName = actorLabel,
        reviewedAtEpochMs = now,
      )

    database.withTransaction {
      if (approve) {
        val student =
          coreDao.getStudent(centerId, req.studentId)
            ?: throw ProfileOperationException(ProfileErrorCode.STUDENT_NOT_FOUND)
        val updatedStudent =
          student.copy(
            phone = req.requestedPhone.ifBlank { student.phone },
            secondaryPhone = req.requestedSecondaryPhone.ifBlank { null },
            email = req.requestedEmail.ifBlank { student.email },
            country = req.requestedCountry.ifBlank { student.country },
            city = req.requestedCity.ifBlank { student.city },
            district = req.requestedDistrict.ifBlank { student.district },
            streetAddress = req.requestedStreetAddress.ifBlank { student.streetAddress },
            emergencyContactName =
              req.requestedEmergencyName.ifBlank { student.emergencyContactName },
            emergencyContactPhone =
              req.requestedEmergencyPhone.ifBlank { student.emergencyContactPhone },
          )
        coreDao.updateStudent(updatedStudent)
        student.userId?.let { uid ->
          val user = coreDao.getUser(centerId, uid)
          if (user != null && req.requestedEmail.isNotBlank()) {
            coreDao.syncStudentUserProfile(
              centerId = centerId,
              userId = uid,
              username = user.username,
              displayNameAr = user.displayNameAr,
              displayNameTr = user.displayNameTr,
              email = req.requestedEmail,
            )
          }
        }
      }
      profileDao.upsertStudentEditRequest(updatedReq)
    }
    updatedReq.toDomain()
  }
}
