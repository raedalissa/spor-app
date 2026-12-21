package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.AttendanceStatus
import com.example.model.CoachAccountStatus
import com.example.model.CourseDiscipline
import com.example.model.CourseStatus
import com.example.model.EnrollmentStatus
import com.example.model.GuardianRelation
import com.example.model.LogoPreset
import com.example.model.PaymentMethod
import com.example.model.RenewalType
import com.example.model.StudentGender
import com.example.model.SubscriptionStatus
import com.example.model.TransactionStatus
import com.example.model.TransactionType
import com.example.model.UserRole

@Entity(tableName = "academies")
data class AcademyEntity(
  @PrimaryKey val centerId: String,
  val nameAr: String,
  val nameTr: String,
  val taglineAr: String,
  val taglineTr: String,
  val cityAr: String,
  val cityTr: String,
  val phone: String,
  val currencySymbol: String,
  val logoPreset: LogoPreset,
  val customLogoUri: String?,
)

@Entity(
  tableName = "users",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices = [Index(value = ["centerId"]), Index(value = ["centerId", "username"], unique = true)],
)
data class UserEntity(
  @PrimaryKey val userId: String,
  val centerId: String,
  val role: UserRole,
  val displayNameAr: String,
  val displayNameTr: String,
  val username: String?,
  val passwordHash: String,
  val passwordSalt: String,
  val mustChangePassword: Boolean,
  val email: String,
  val linkedEntityId: String,
)

@Entity(
  tableName = "managers",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = UserEntity::class,
        parentColumns = ["userId"],
        childColumns = ["userId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices = [Index(value = ["centerId"]), Index(value = ["userId"])],
)
data class ManagerEntity(
  @PrimaryKey val managerId: String,
  val userId: String,
  val centerId: String,
  val nameAr: String,
  val nameTr: String,
  val phone: String,
  val titleAr: String,
  val titleTr: String,
)

@Entity(
  tableName = "coaches",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices = [Index(value = ["centerId"])],
)
data class CoachEntity(
  @PrimaryKey val coachId: String,
  val centerId: String,
  val userId: String?,
  val nameAr: String,
  val nameTr: String,
  val specialty: CourseDiscipline,
  val phone: String,
  val photoUri: String? = null,
  val email: String? = null,
  val nationalId: String? = null,
  val notes: String = "",
  val status: CoachAccountStatus = CoachAccountStatus.ACTIVE,
  val createdAtEpochMs: Long = 0L,
  val updatedAtEpochMs: Long = 0L,
)

@Entity(
  tableName = "students",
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
      Index(value = ["userId"]),
      Index(value = ["centerId", "nationalId"], unique = true),
    ],
)
data class StudentEntity(
  @PrimaryKey val studentId: String,
  val centerId: String,
  val userId: String?,
  val nameAr: String,
  val nameTr: String,
  val fatherName: String,
  val motherName: String,
  val birthDateIso: String,
  val gender: StudentGender,
  val nationalId: String?,
  val nationality: String,
  val photoUri: String?,
  val phone: String,
  val secondaryPhone: String?,
  val email: String?,
  val country: String,
  val city: String,
  val district: String,
  val streetAddress: String,
  val guardianName: String?,
  val guardianRelation: GuardianRelation?,
  val guardianPhone: String?,
  val emergencyContactName: String,
  val emergencyContactPhone: String,
  val guardianConsentConfirmed: Boolean,
  val age: Int,
  val beltOrLevelAr: String,
  val beltOrLevelTr: String,
  val primaryCoachId: String?,
  val trainingStartDateIso: String,
  val priorSportsExperience: String,
  val athleticGoalsNotes: String,
  val attendanceRate: Int,
  val isActive: Boolean,
)

@Entity(
  tableName = "courses",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = CoachEntity::class,
        parentColumns = ["coachId"],
        childColumns = ["coachId"],
        onDelete = ForeignKey.RESTRICT,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["coachId"]),
      Index(value = ["specializationId"]),
      Index(value = ["ageCategoryId"]),
    ],
)
data class CourseEntity(
  @PrimaryKey val courseId: String,
  val centerId: String,
  val titleAr: String,
  val titleTr: String,
  val discipline: CourseDiscipline,
  val coachId: String?,
  val levelAr: String,
  val levelTr: String,
  val scheduleSummaryAr: String,
  val scheduleSummaryTr: String,
  val capacity: Int,
  val monthlyPrice: Int,
  val descriptionAr: String = "",
  val descriptionTr: String = "",
  val imageUri: String? = null,
  val durationMonths: Int = 1,
  val ageGroupAr: String = "",
  val ageGroupTr: String = "",
  val specializationId: String? = null,
  val ageCategoryId: String? = null,
  @androidx.room.ColumnInfo(defaultValue = "") val startDateIso: String = "",
  @androidx.room.ColumnInfo(defaultValue = "") val endDateIso: String = "",
  val status: CourseStatus = CourseStatus.ACTIVE,
  val isPublishedForEnrollment: Boolean = true,
  val allowWaitlist: Boolean = true,
  val updatedAtEpochMs: Long = 0L,
)

@Entity(
  tableName = "training_groups",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = CourseEntity::class,
        parentColumns = ["courseId"],
        childColumns = ["courseId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = CoachEntity::class,
        parentColumns = ["coachId"],
        childColumns = ["coachId"],
        onDelete = ForeignKey.RESTRICT,
      ),
    ],
  indices = [Index(value = ["centerId"]), Index(value = ["courseId"]), Index(value = ["coachId"])],
)
data class TrainingGroupEntity(
  @PrimaryKey val groupId: String,
  val centerId: String,
  val courseId: String,
  val coachId: String,
  val nameAr: String,
  val nameTr: String,
  val scheduleSummaryAr: String,
  val scheduleSummaryTr: String,
  val capacity: Int,
)

@Entity(
  tableName = "enrollments",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = StudentEntity::class,
        parentColumns = ["studentId"],
        childColumns = ["studentId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = CourseEntity::class,
        parentColumns = ["courseId"],
        childColumns = ["courseId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = TrainingGroupEntity::class,
        parentColumns = ["groupId"],
        childColumns = ["groupId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["studentId"]),
      Index(value = ["courseId"]),
      Index(value = ["groupId"]),
    ],
)
data class EnrollmentEntity(
  @PrimaryKey val enrollmentId: String,
  val centerId: String,
  val studentId: String,
  val courseId: String,
  val groupId: String,
  val status: EnrollmentStatus,
  val enrolledAtEpochMs: Long,
)

@Entity(
  tableName = "schedule_sessions",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = CourseEntity::class,
        parentColumns = ["courseId"],
        childColumns = ["courseId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = TrainingGroupEntity::class,
        parentColumns = ["groupId"],
        childColumns = ["groupId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = CoachEntity::class,
        parentColumns = ["coachId"],
        childColumns = ["coachId"],
        onDelete = ForeignKey.RESTRICT,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["courseId"]),
      Index(value = ["groupId"]),
      Index(value = ["coachId"]),
    ],
)
data class ScheduleSessionEntity(
  @PrimaryKey val sessionId: String,
  val centerId: String,
  val courseId: String,
  val groupId: String,
  val coachId: String,
  val dayIndex: Int,
  val timeRange: String,
  val hallAr: String,
  val hallTr: String,
)

@Entity(
  tableName = "attendance_records",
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
        entity = ScheduleSessionEntity::class,
        parentColumns = ["sessionId"],
        childColumns = ["sessionId"],
        onDelete = ForeignKey.RESTRICT,
      ),
    ],
  indices =
    [
      Index(value = ["centerId", "dateIso"]),
      Index(value = ["studentId"]),
      Index(value = ["courseId"]),
      Index(value = ["sessionId"]),
      Index(value = ["dedupeKey"], unique = true),
    ],
)
data class AttendanceRecordEntity(
  @PrimaryKey val recordId: String,
  val centerId: String,
  val studentId: String,
  val courseId: String,
  val sessionId: String,
  val dateIso: String,
  val status: AttendanceStatus,
  val checkInTime: String,
  val checkOutTime: String?,
  val studentNameSnapshotAr: String,
  val studentNameSnapshotTr: String,
  val courseTitleSnapshotAr: String,
  val courseTitleSnapshotTr: String,
  val recordedAtEpochMs: Long,
  val groupId: String? = null,
  val enrollmentId: String? = null,
  val qrTokenId: String? = null,
  val recordedByUserId: String? = null,
  val recordedByRole: String? = null,
  val originalRecordedAtEpochMs: Long? = null,
  val updatedAtEpochMs: Long? = null,
  val updatedBy: String? = null,
  val correctionReason: String? = null,
  val dedupeKey: String? = null,
)

@Entity(
  tableName = "subscriptions",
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
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["studentId"]),
      Index(value = ["courseId"]),
      Index(value = ["centerId", "enrollmentId"], unique = true),
    ],
)
data class SubscriptionEntity(
  @PrimaryKey val subscriptionId: String,
  val centerId: String,
  val studentId: String,
  val courseId: String,
  val enrollmentId: String,
  val planTitleAr: String,
  val planTitleTr: String,
  val durationMonths: Int,
  val amount: Int,
  val paidAmount: Int,
  val remainingAmount: Int,
  val currencySymbol: String,
  val paymentMethod: PaymentMethod,
  val notes: String,
  val startDateIso: String,
  val endDateIso: String,
  val startDateEpochMs: Long,
  val endDateEpochMs: Long,
  val daysRemaining: Int,
  val status: SubscriptionStatus,
  val studentNameSnapshotAr: String,
  val studentNameSnapshotTr: String,
  val freezeStartDateIso: String? = null,
  val freezeEndDateIso: String? = null,
  val freezeReason: String = "",
  val suspendedAtIso: String? = null,
  val suspendReason: String = "",
  val legacyPaidOffset: Int = 0,
  val createdAtEpochMs: Long = startDateEpochMs,
)

@Entity(
  tableName = "financial_transactions",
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
        onDelete = ForeignKey.SET_NULL,
      ),
      ForeignKey(
        entity = SubscriptionEntity::class,
        parentColumns = ["subscriptionId"],
        childColumns = ["subscriptionId"],
        onDelete = ForeignKey.SET_NULL,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["studentId"]),
      Index(value = ["subscriptionId"]),
      Index(value = ["centerId", "status"]),
      Index(value = ["courseId"]),
    ],
)
data class FinancialTransactionEntity(
  @PrimaryKey val transactionId: String,
  val centerId: String,
  val studentId: String?,
  val subscriptionId: String?,
  val courseId: String? = null,
  val enrollmentId: String? = null,
  val titleAr: String,
  val titleTr: String,
  val categoryAr: String,
  val categoryTr: String,
  val type: TransactionType,
  val status: TransactionStatus = TransactionStatus.RECEIVED,
  val amount: Int,
  val currencySymbol: String,
  val paymentMethod: PaymentMethod?,
  val notes: String,
  val dateLabelAr: String,
  val dateLabelTr: String,
  val receivedDateIso: String = "",
  val occurredAtEpochMs: Long,
  val receivedAtEpochMs: Long? = occurredAtEpochMs,
  val studentNameSnapshotAr: String?,
  val studentNameSnapshotTr: String?,
  val sourceTransactionId: String? = null,
  val voidReason: String? = null,
  val voidedAtEpochMs: Long? = null,
  val voidedBy: String? = null,
  val updatedAtEpochMs: Long? = null,
  val updatedBy: String? = null,
)

@Entity(
  tableName = "subscription_renewals",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.RESTRICT,
      ),
      ForeignKey(
        entity = SubscriptionEntity::class,
        parentColumns = ["subscriptionId"],
        childColumns = ["subscriptionId"],
        onDelete = ForeignKey.CASCADE,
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
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["subscriptionId"]),
      Index(value = ["studentId"]),
      Index(value = ["courseId"]),
    ],
)
data class SubscriptionRenewalEntity(
  @PrimaryKey val renewalId: String,
  val centerId: String,
  val subscriptionId: String,
  val studentId: String,
  val courseId: String,
  val enrollmentId: String,
  val renewalType: RenewalType,
  val durationMonths: Int,
  val amount: Int,
  val paidAmount: Int,
  val startDateIso: String,
  val endDateIso: String,
  val paymentMethod: PaymentMethod?,
  val reasonOrNotes: String,
  val performedBy: String,
  val createdAtEpochMs: Long,
)

@Entity(
  tableName = "transaction_audit_logs",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.RESTRICT,
      ),
      ForeignKey(
        entity = FinancialTransactionEntity::class,
        parentColumns = ["transactionId"],
        childColumns = ["transactionId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["transactionId"]),
      Index(value = ["subscriptionId"]),
    ],
)
data class TransactionAuditLogEntity(
  @PrimaryKey val auditId: String,
  val centerId: String,
  val transactionId: String,
  val subscriptionId: String?,
  val actionType: String,
  val oldAmount: Int?,
  val newAmount: Int?,
  val oldDateIso: String?,
  val newDateIso: String?,
  val oldMethod: PaymentMethod?,
  val newMethod: PaymentMethod?,
  val oldStatus: TransactionStatus?,
  val newStatus: TransactionStatus?,
  val reason: String,
  val performedBy: String,
  val createdAtEpochMs: Long,
)

@Entity(
  tableName = "academy_messages",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices = [Index(value = ["centerId"]), Index(value = ["centerId", "status"])],
)
data class AcademyMessageEntity(
  @PrimaryKey val id: String,
  val centerId: String,
  val senderAr: String,
  val senderTr: String,
  val roleLabelAr: String,
  val roleLabelTr: String,
  val subjectAr: String,
  val subjectTr: String,
  val previewAr: String,
  val previewTr: String,
  val timeLabelAr: String,
  val timeLabelTr: String,
  val isAnnouncement: Boolean,
  val unread: Boolean,
  val createdAtEpochMs: Long,
  @androidx.room.ColumnInfo(defaultValue = "") val senderUserId: String = "",
  @androidx.room.ColumnInfo(defaultValue = "MANAGER")
  val senderRole: UserRole = UserRole.MANAGER,
  @androidx.room.ColumnInfo(defaultValue = "ALL_USERS")
  val targetType: com.example.model.MessageTargetType = com.example.model.MessageTargetType.ALL_USERS,
  val groupId: String? = null,
  val courseId: String? = null,
  @androidx.room.ColumnInfo(defaultValue = "0") val recipientCount: Int = 0,
  @androidx.room.ColumnInfo(defaultValue = "ACTIVE")
  val status: com.example.model.MessageStatus = com.example.model.MessageStatus.ACTIVE,
  val updatedAtEpochMs: Long? = null,
  val deletedAtEpochMs: Long? = null,
)

@Entity(
  tableName = "achievements",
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
      Index(value = ["studentId"]),
      Index(value = ["centerId", "publishStatus"]),
    ],
)
data class AchievementEntity(
  @PrimaryKey val id: String,
  val centerId: String,
  val studentId: String?,
  val titleAr: String,
  val titleTr: String,
  val recipientAr: String,
  val recipientTr: String,
  val descriptionAr: String,
  val descriptionTr: String,
  val dateLabelAr: String,
  val dateLabelTr: String,
  val discipline: CourseDiscipline,
  val isStudentEarned: Boolean,
  val publishStatus: com.example.model.AchievementPublishStatus =
    com.example.model.AchievementPublishStatus.PUBLISHED,
  val publishedDateIso: String = "",
  val imageUri: String? = null,
  val createdByUserId: String = "",
  val createdAtEpochMs: Long = 0L,
  val updatedAtEpochMs: Long? = null,
  val archivedAtEpochMs: Long? = null,
)

@Entity(
  tableName = "academy_stories",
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
      Index(value = ["centerId", "status"]),
      Index(value = ["centerId", "achievementId"]),
      Index(value = ["centerId", "expiresAtEpochMs"]),
    ],
)
data class AcademyStoryEntity(
  @PrimaryKey val id: String,
  val centerId: String,
  val titleAr: String,
  val titleTr: String,
  val subtitleAr: String,
  val subtitleTr: String,
  val bodyAr: String,
  val bodyTr: String,
  val tagAr: String,
  val tagTr: String,
  val dateLabelAr: String,
  val dateLabelTr: String,
  val useGymHeroImage: Boolean,
  val imageUri: String? = null,
  val status: com.example.model.StoryPublishStatus =
    com.example.model.StoryPublishStatus.ACTIVE,
  val publishedDateIso: String = "",
  val expiresAtDateIso: String = "",
  val expiresAtEpochMs: Long = 0L,
  val achievementId: String? = null,
  val authorRole: String = "MANAGER",
  val authorDisplayName: String = "",
  val createdByUserId: String = "",
  val createdAtEpochMs: Long = 0L,
  val updatedAtEpochMs: Long? = null,
  val archivedAtEpochMs: Long? = null,
)

@Entity(
  tableName = "story_publishing_settings",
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
data class StoryPublishingSettingsEntity(
  @PrimaryKey val centerId: String,
  val coachMode: com.example.model.StoryPublishMode =
    com.example.model.StoryPublishMode.VIEW_ONLY,
  val studentMode: com.example.model.StoryPublishMode =
    com.example.model.StoryPublishMode.VIEW_ONLY,
  val updatedByUserId: String = "",
  val updatedAtEpochMs: Long = 0L,
)

@Entity(
  tableName = "story_views",
  primaryKeys = ["centerId", "storyId", "viewerUserId"],
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = AcademyStoryEntity::class,
        parentColumns = ["id"],
        childColumns = ["storyId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices = [Index(value = ["centerId"]), Index(value = ["storyId"])],
)
data class StoryViewEntity(
  val centerId: String,
  val storyId: String,
  val viewerUserId: String,
  val viewedAtEpochMs: Long,
)
