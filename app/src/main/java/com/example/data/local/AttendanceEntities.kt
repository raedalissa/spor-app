package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.GeneralAttendanceStatus
import com.example.model.QrTokenStatus
import com.example.model.QrTokenType

@Entity(
  tableName = "qr_tokens",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.RESTRICT,
      ),
      ForeignKey(
        entity = CourseEntity::class,
        parentColumns = ["courseId"],
        childColumns = ["courseId"],
        onDelete = ForeignKey.SET_NULL,
      ),
      ForeignKey(
        entity = ScheduleSessionEntity::class,
        parentColumns = ["sessionId"],
        childColumns = ["sessionId"],
        onDelete = ForeignKey.SET_NULL,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["courseId"]),
      Index(value = ["sessionId"]),
      Index(value = ["centerId", "tokenHash"], unique = true),
      Index(value = ["centerId", "tokenType", "status"]),
    ],
)
data class QrTokenEntity(
  @PrimaryKey val tokenId: String,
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

@Entity(
  tableName = "academy_attendance_logs",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.RESTRICT,
      ),
      ForeignKey(
        entity = StudentEntity::class,
        parentColumns = ["studentId"],
        childColumns = ["studentId"],
        onDelete = ForeignKey.RESTRICT,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["centerId", "dateIso"]),
      Index(value = ["centerId", "studentId"]),
      Index(value = ["studentId"]),
      Index(value = ["openLockKey"], unique = true),
    ],
)
data class AcademyAttendanceEntity(
  @PrimaryKey val attendanceId: String,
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
  val studentNameSnapshotAr: String,
  val studentNameSnapshotTr: String,
  val courseNameSnapshotAr: String? = null,
  val courseNameSnapshotTr: String? = null,
  val checkInTokenId: String? = null,
  val checkOutTokenId: String? = null,
  val openLockKey: String? = null,
  val updatedAtEpochMs: Long? = null,
  val updatedBy: String? = null,
  val correctionReason: String? = null,
)

@Entity(
  tableName = "attendance_audit_logs",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.RESTRICT,
      ),
      ForeignKey(
        entity = StudentEntity::class,
        parentColumns = ["studentId"],
        childColumns = ["studentId"],
        onDelete = ForeignKey.RESTRICT,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["attendanceId"]),
      Index(value = ["studentId"]),
    ],
)
data class AttendanceAuditLogEntity(
  @PrimaryKey val auditId: String,
  val centerId: String,
  val attendanceId: String,
  val studentId: String,
  val scope: String,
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
  val createdAtEpochMs: Long,
)

@Entity(
  tableName = "attendance_settings",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
)
data class AttendanceSettingsEntity(
  @PrimaryKey val centerId: String,
  val courseAttendanceEnabled: Boolean = true,
  val courseQrEnabled: Boolean = true,
  val coachCanRecordCourseAttendance: Boolean = true,
  val coachCanEditCourseAttendance: Boolean = false,
  val lateGraceMinutes: Int = 10,
  val updatedBy: String = "",
  val updatedAtEpochMs: Long = 0L,
)

@Entity(
  tableName = "student_notes",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.RESTRICT,
      ),
      ForeignKey(
        entity = StudentEntity::class,
        parentColumns = ["studentId"],
        childColumns = ["studentId"],
        onDelete = ForeignKey.RESTRICT,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["centerId", "studentId"]),
      Index(value = ["studentId"]),
    ],
)
data class StudentNoteEntity(
  @PrimaryKey val noteId: String,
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
  @androidx.room.ColumnInfo(defaultValue = "0") val visibleToStudent: Boolean = false,
)

@Entity(
  tableName = "student_note_audit_logs",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.RESTRICT,
      ),
      ForeignKey(
        entity = StudentNoteEntity::class,
        parentColumns = ["noteId"],
        childColumns = ["noteId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["noteId"]),
      Index(value = ["centerId", "studentId"]),
    ],
)
data class StudentNoteAuditLogEntity(
  @PrimaryKey val auditId: String,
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
