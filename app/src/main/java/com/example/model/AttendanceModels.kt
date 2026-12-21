package com.example.model

enum class QrTokenType {
  ACADEMY_CHECK_IN,
  ACADEMY_CHECK_OUT,
  COURSE_ATTENDANCE,
  SESSION_ATTENDANCE,
}

enum class QrTokenStatus {
  ACTIVE,
  REVOKED,
}

enum class GeneralAttendanceStatus {
  OPEN,
  COMPLETED,
}

enum class AttendanceErrorCode {
  INVALID_QR_FORMAT,
  WRONG_CENTER,
  WRONG_OPERATION,
  TOKEN_REVOKED,
  TOKEN_NOT_FOUND,
  STUDENT_NOT_FOUND,
  STUDENT_INACTIVE,
  NO_ELIGIBLE_SUBSCRIPTION,
  SUBSCRIPTION_FROZEN,
  SUBSCRIPTION_SUSPENDED,
  ALREADY_CHECKED_IN_OPEN,
  NO_OPEN_CHECK_IN,
  ALREADY_CHECKED_OUT,
  REASON_REQUIRED,
  RECORD_NOT_FOUND,
  INVALID_TIME_FORMAT,
  INVALID_TRANSITION,
  SESSION_SCHEDULE_REQUIRED,
  GRACE_PERIOD_NOT_ELAPSED,
  PERMISSION_DENIED,
  COURSE_ATTENDANCE_DISABLED,
  COURSE_QR_DISABLED,
  NO_ACTIVE_ACADEMY_CHECK_IN,
  NOT_ENROLLED_IN_COURSE,
  DUPLICATE_COURSE_ATTENDANCE,
}

class AttendanceOperationException(
  val code: AttendanceErrorCode,
) : IllegalStateException(code.name)

data class QrTokenRecord(
  val tokenId: String,
  val centerId: String,
  val tokenType: QrTokenType,
  val tokenHash: String,
  val status: QrTokenStatus,
  val courseId: String? = null,
  val sessionId: String? = null,
  val issuedAtEpochMs: Long,
  val revokedAtEpochMs: Long? = null,
  val issuedBy: String,
)

data class AcademyQrPair(
  val centerId: String,
  val checkInTokenId: String,
  val checkInPayload: String,
  val checkInIssuedAtEpochMs: Long,
  val checkOutTokenId: String,
  val checkOutPayload: String,
  val checkOutIssuedAtEpochMs: Long,
)

data class CourseQrTokenBlueprint(
  val tokenId: String,
  val centerId: String,
  val courseId: String,
  val sessionId: String? = null,
  val tokenType: QrTokenType,
  val payload: String,
  val issuedAtEpochMs: Long,
)

data class AcademyAttendanceLog(
  val attendanceId: String,
  val centerId: String,
  val studentId: String,
  val enrollmentId: String? = null,
  val courseId: String? = null,
  val sessionId: String? = null,
  val dateIso: String,
  val checkInTime: String,
  val checkInEpochMs: Long,
  val checkOutTime: String? = null,
  val checkOutEpochMs: Long? = null,
  val status: GeneralAttendanceStatus,
  val studentNameSnapshot: BilingualText,
  val courseNameSnapshot: BilingualText? = null,
  val checkInTokenId: String? = null,
  val checkOutTokenId: String? = null,
  val updatedAtEpochMs: Long? = null,
  val updatedBy: String? = null,
  val correctionReason: String? = null,
)

data class AttendanceAuditLog(
  val auditId: String,
  val centerId: String,
  val attendanceId: String,
  val studentId: String,
  val scope: String, // "GENERAL" or "COURSE"
  val actionType: String,
  val oldStatus: String,
  val newStatus: String,
  val oldCheckInTime: String,
  val newCheckInTime: String,
  val oldCheckOutTime: String? = null,
  val newCheckOutTime: String? = null,
  val reason: String,
  val performedBy: String,
  val performedByRole: String = "MANAGER",
  val originalTime: String = "",
  val createdAtEpochMs: Long = System.currentTimeMillis(),
)

data class AttendanceDashboardMetrics(
  val totalPresentToday: Int = 0,
  val currentlyInsideCount: Int = 0,
  val completedTodayCount: Int = 0,
  val lateSessionsCount: Int = 0,
  val confirmedAbsentCount: Int = 0,
  val pendingCount: Int = 0,
  val openRecordsCount: Int = 0,
)

data class AttendanceSettings(
  val centerId: String,
  val courseAttendanceEnabled: Boolean = true,
  val courseQrEnabled: Boolean = true,
  val coachCanRecordCourseAttendance: Boolean = true,
  val coachCanEditCourseAttendance: Boolean = false,
  val lateGraceMinutes: Int = 10,
  val updatedBy: String = "",
  val updatedAtEpochMs: Long = 0L,
)

data class StudentNote(
  val noteId: String,
  val centerId: String,
  val studentId: String,
  val title: String,
  val details: String,
  val authorUserId: String,
  val authorName: String,
  val authorRole: String,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long? = null,
  val updatedByName: String? = null,
  val updatedByRole: String? = null,
  val visibleToStudent: Boolean = false,
)

data class StudentNoteAuditLog(
  val auditId: String,
  val centerId: String,
  val noteId: String,
  val studentId: String,
  val oldTitle: String,
  val newTitle: String,
  val oldDetails: String,
  val newDetails: String,
  val reason: String,
  val editedByUserId: String,
  val editedByName: String,
  val editedByRole: String,
  val editedAtEpochMs: Long,
)

sealed interface SmartQrScanResult {
  data class AcademyCheckIn(val log: AcademyAttendanceLog) : SmartQrScanResult
  data class AcademyCheckOut(val log: AcademyAttendanceLog) : SmartQrScanResult
  data class CourseAttendance(val record: AttendanceRecord) : SmartQrScanResult
}

