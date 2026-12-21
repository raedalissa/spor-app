package com.example.model

enum class CoachDocumentType {
  CERTIFICATE,
  ID_CARD,
  CONTRACT,
  CV_FILE,
  OTHER,
}

enum class ProfileEditRequestStatus {
  PENDING,
  APPROVED,
  REJECTED,
}

enum class CoachPdfReportType {
  CV,
  FINANCIAL,
  STUDENTS_LIST,
  ACTIVITY,
}

enum class CoachReportPeriodMode {
  MONTHLY,
  DATE_RANGE,
  YEARLY,
  ALL_TIME,
}

enum class ProfileErrorCode {
  PERMISSION_DENIED,
  CROSS_CENTER_DENIED,
  COACH_NOT_FOUND,
  STUDENT_NOT_FOUND,
  DOCUMENT_NOT_FOUND,
  REQUEST_NOT_FOUND,
  EMPTY_INPUT,
  INVALID_RATING,
  INVALID_PHONE,
  INVALID_REQUEST_STATE,
  REASON_REQUIRED,
  INVALID_DOCUMENT_PATH,
}

class ProfileOperationException(val code: ProfileErrorCode) : IllegalStateException(code.name)

data class SessionActor(
  val userId: String,
  val role: UserRole,
  val centerId: String,
  val linkedEntityId: String?,
  val displayName: String = "",
)

data class CoachProfileDetails(
  val coachId: String,
  val centerId: String,
  val joinDateIso: String = "",
  val bio: String = "",
  val qualifications: String = "",
  val certifications: String = "",
  val completedCourses: String = "",
  val experience: String = "",
  val achievements: String = "",
  val skills: String = "",
  val adminNotes: String = "",
  val allowCoachViewFinance: Boolean = true,
  val updatedBy: String = "",
  val updatedAtEpochMs: Long = 0L,
)

data class CoachDocument(
  val documentId: String,
  val centerId: String,
  val coachId: String,
  val title: String,
  val docType: CoachDocumentType = CoachDocumentType.CERTIFICATE,
  val relativePath: String,
  val mimeType: String = "image/jpeg",
  val issueDateIso: String = "",
  val notes: String = "",
  val uploadedByUserId: String = "",
  val createdAtEpochMs: Long = System.currentTimeMillis(),
)

data class CoachEvaluation(
  val evaluationId: String,
  val centerId: String,
  val coachId: String,
  val evaluatorUserId: String,
  val evaluatorName: String,
  val rating: Int,
  val summary: String,
  val strengths: String = "",
  val improvements: String = "",
  val evaluationDateIso: String,
  val createdAtEpochMs: Long = System.currentTimeMillis(),
)

data class CoachProfileAuditLog(
  val auditId: String,
  val centerId: String,
  val coachId: String,
  val actionType: String,
  val sectionName: String,
  val oldValue: String,
  val newValue: String,
  val reason: String,
  val performedByUserId: String,
  val performedByName: String,
  val performedByRole: String,
  val createdAtEpochMs: Long = System.currentTimeMillis(),
)

data class StudentProfileEditRequest(
  val requestId: String,
  val centerId: String,
  val studentId: String,
  val submittedByUserId: String,
  val requestedPhone: String,
  val requestedSecondaryPhone: String = "",
  val requestedEmail: String = "",
  val requestedCountry: String = "",
  val requestedCity: String = "",
  val requestedDistrict: String = "",
  val requestedStreetAddress: String = "",
  val requestedEmergencyName: String = "",
  val requestedEmergencyPhone: String = "",
  val requestedNotes: String = "",
  val status: ProfileEditRequestStatus = ProfileEditRequestStatus.PENDING,
  val reviewNote: String = "",
  val reviewedByUserId: String? = null,
  val reviewedByName: String? = null,
  val submittedAtEpochMs: Long = System.currentTimeMillis(),
  val reviewedAtEpochMs: Long? = null,
)

/**
 * Isolated own-finance read projection exposed strictly to the authenticated Coach
 * ONLY when Manager permits (`allowCoachViewFinance == true`) for that Coach.
 * Keeps `CenterSnapshot.coachAgreements` empty for RBAC compliance while giving
 * the Coach read-only visibility into their own permitted financial details.
 */
data class CoachOwnFinanceSummary(
  val coachId: String,
  val allowCoachViewFinance: Boolean,
  val agreements: List<CoachFinancialAgreement> = emptyList(),
  val accruals: List<CoachAccrual> = emptyList(),
  val adjustments: List<CoachFinancialAdjustment> = emptyList(),
  val payouts: List<CoachPayout> = emptyList(),
  val rewards: List<CoachRewardOrGift> = emptyList(),
  val summary: CoachFinanceSummary = CoachFinanceSummary(coachId = coachId),
)
