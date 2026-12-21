package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.CoachAssignmentTargetType
import com.example.model.EnrollmentRequestStatus
import com.example.model.NotificationSection
import com.example.model.UserRole

@Entity(
  tableName = "coach_assignment_history",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.RESTRICT,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["centerId", "targetType", "targetId"]),
      Index(value = ["previousCoachId"]),
      Index(value = ["newCoachId"]),
    ],
)
data class CoachAssignmentHistoryEntity(
  @PrimaryKey val historyId: String,
  val centerId: String,
  val targetType: CoachAssignmentTargetType,
  val targetId: String,
  val previousCoachId: String?,
  val newCoachId: String?,
  val reason: String,
  val performedBy: String,
  val createdAtEpochMs: Long,
)

@Entity(
  tableName = "course_enrollment_requests",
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
      ForeignKey(
        entity = CourseEntity::class,
        parentColumns = ["courseId"],
        childColumns = ["courseId"],
        onDelete = ForeignKey.RESTRICT,
      ),
      ForeignKey(
        entity = TrainingGroupEntity::class,
        parentColumns = ["groupId"],
        childColumns = ["groupId"],
        onDelete = ForeignKey.SET_NULL,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["centerId", "status"]),
      Index(value = ["centerId", "studentId"]),
      Index(value = ["centerId", "courseId"]),
      Index(value = ["groupId"]),
    ],
)
data class CourseEnrollmentRequestEntity(
  @PrimaryKey val requestId: String,
  val centerId: String,
  val studentId: String,
  val courseId: String,
  val groupId: String?,
  val status: EnrollmentRequestStatus,
  val studentNote: String,
  val adminNote: String,
  val rejectionReason: String?,
  val submittedAtEpochMs: Long,
  val reviewedAtEpochMs: Long?,
  val reviewedBy: String?,
  val resultingEnrollmentId: String?,
  val resultingSubscriptionId: String?,
  val updatedAtEpochMs: Long,
)

@Entity(
  tableName = "enrollment_request_audit_logs",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.RESTRICT,
      ),
      ForeignKey(
        entity = CourseEnrollmentRequestEntity::class,
        parentColumns = ["requestId"],
        childColumns = ["requestId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["requestId"]),
      Index(value = ["centerId", "studentId"]),
    ],
)
data class EnrollmentRequestAuditEntity(
  @PrimaryKey val auditId: String,
  val centerId: String,
  val requestId: String,
  val studentId: String,
  val courseId: String,
  val oldStatus: EnrollmentRequestStatus?,
  val newStatus: EnrollmentRequestStatus,
  val note: String,
  val performedBy: String,
  val createdAtEpochMs: Long,
)

@Entity(
  tableName = "section_notifications",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["centerId", "section", "recipientRole"]),
      Index(value = ["recipientEntityId"]),
      Index(value = ["relatedRequestId"]),
    ],
)
data class SectionNotificationEntity(
  @PrimaryKey val notificationId: String,
  val centerId: String,
  val section: NotificationSection,
  val recipientRole: UserRole,
  val recipientEntityId: String?,
  val relatedRequestId: String?,
  val titleAr: String,
  val titleTr: String,
  val bodyAr: String,
  val bodyTr: String,
  val isRead: Boolean,
  val createdAtEpochMs: Long,
)
