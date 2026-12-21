package com.example.data.local

import androidx.room.TypeConverter
import com.example.model.AttendanceStatus
import com.example.model.CoachAccountStatus
import com.example.model.CoachAssignmentTargetType
import com.example.model.CourseDiscipline
import com.example.model.CourseStatus
import com.example.model.EnrollmentRequestStatus
import com.example.model.EnrollmentStatus
import com.example.model.GeneralAttendanceStatus
import com.example.model.GuardianRelation
import com.example.model.LogoPreset
import com.example.model.NotificationSection
import com.example.model.PaymentMethod
import com.example.model.QrTokenStatus
import com.example.model.QrTokenType
import com.example.model.RenewalType
import com.example.model.StudentGender
import com.example.model.SubscriptionStatus
import com.example.model.TransactionStatus
import com.example.model.TransactionType
import com.example.model.UserRole

class RoomConverters {
  @TypeConverter fun fromUserRole(value: UserRole): String = value.name

  @TypeConverter fun toUserRole(value: String): UserRole = UserRole.valueOf(value)

  @TypeConverter fun fromCourseDiscipline(value: CourseDiscipline): String = value.name

  @TypeConverter
  fun toCourseDiscipline(value: String): CourseDiscipline = CourseDiscipline.valueOf(value)

  @TypeConverter fun fromEnrollmentStatus(value: EnrollmentStatus): String = value.name

  @TypeConverter
  fun toEnrollmentStatus(value: String): EnrollmentStatus = EnrollmentStatus.valueOf(value)

  @TypeConverter fun fromSubscriptionStatus(value: SubscriptionStatus): String = value.name

  @TypeConverter
  fun toSubscriptionStatus(value: String): SubscriptionStatus =
    runCatching { SubscriptionStatus.valueOf(value) }.getOrDefault(SubscriptionStatus.ACTIVE)

  @TypeConverter fun fromTransactionStatus(value: TransactionStatus): String = value.name

  @TypeConverter
  fun toTransactionStatus(value: String): TransactionStatus =
    runCatching { TransactionStatus.valueOf(value) }.getOrDefault(TransactionStatus.RECEIVED)

  @TypeConverter fun fromRenewalType(value: RenewalType): String = value.name

  @TypeConverter
  fun toRenewalType(value: String): RenewalType =
    runCatching { RenewalType.valueOf(value) }.getOrDefault(RenewalType.PAID)

  @TypeConverter fun fromAttendanceStatus(value: AttendanceStatus): String = value.name

  @TypeConverter
  fun toAttendanceStatus(value: String): AttendanceStatus = AttendanceStatus.valueOf(value)

  @TypeConverter fun fromTransactionType(value: TransactionType): String = value.name

  @TypeConverter
  fun toTransactionType(value: String): TransactionType = TransactionType.valueOf(value)

  @TypeConverter fun fromLogoPreset(value: LogoPreset): String = value.name

  @TypeConverter fun toLogoPreset(value: String): LogoPreset = LogoPreset.valueOf(value)

  @TypeConverter fun fromStudentGender(value: StudentGender): String = value.name

  @TypeConverter fun toStudentGender(value: String): StudentGender = StudentGender.valueOf(value)

  @TypeConverter fun fromGuardianRelation(value: GuardianRelation?): String? = value?.name

  @TypeConverter
  fun toGuardianRelation(value: String?): GuardianRelation? =
    value?.let { GuardianRelation.valueOf(it) }

  @TypeConverter fun fromPaymentMethod(value: PaymentMethod?): String? = value?.name

  @TypeConverter
  fun toPaymentMethod(value: String?): PaymentMethod? = value?.let { PaymentMethod.valueOf(it) }

  @TypeConverter fun fromQrTokenType(value: QrTokenType): String = value.name

  @TypeConverter
  fun toQrTokenType(value: String): QrTokenType =
    runCatching { QrTokenType.valueOf(value) }.getOrDefault(QrTokenType.ACADEMY_CHECK_IN)

  @TypeConverter fun fromQrTokenStatus(value: QrTokenStatus): String = value.name

  @TypeConverter
  fun toQrTokenStatus(value: String): QrTokenStatus =
    runCatching { QrTokenStatus.valueOf(value) }.getOrDefault(QrTokenStatus.REVOKED)

  @TypeConverter fun fromGeneralAttendanceStatus(value: GeneralAttendanceStatus): String = value.name

  @TypeConverter
  fun toGeneralAttendanceStatus(value: String): GeneralAttendanceStatus =
    runCatching { GeneralAttendanceStatus.valueOf(value) }.getOrDefault(GeneralAttendanceStatus.COMPLETED)

  @TypeConverter fun fromCoachAccountStatus(value: CoachAccountStatus): String = value.name

  @TypeConverter
  fun toCoachAccountStatus(value: String): CoachAccountStatus =
    runCatching { CoachAccountStatus.valueOf(value) }.getOrDefault(CoachAccountStatus.ACTIVE)

  @TypeConverter fun fromCourseStatus(value: CourseStatus): String = value.name

  @TypeConverter
  fun toCourseStatus(value: String): CourseStatus =
    runCatching { CourseStatus.valueOf(value) }.getOrDefault(CourseStatus.ACTIVE)

  @TypeConverter fun fromEnrollmentRequestStatus(value: EnrollmentRequestStatus): String = value.name

  @TypeConverter
  fun toEnrollmentRequestStatus(value: String): EnrollmentRequestStatus =
    runCatching { EnrollmentRequestStatus.valueOf(value) }.getOrDefault(EnrollmentRequestStatus.PENDING)

  @TypeConverter
  fun fromCoachAssignmentTargetType(value: CoachAssignmentTargetType): String = value.name

  @TypeConverter
  fun toCoachAssignmentTargetType(value: String): CoachAssignmentTargetType =
    runCatching { CoachAssignmentTargetType.valueOf(value) }.getOrDefault(CoachAssignmentTargetType.COURSE)

  @TypeConverter fun fromNotificationSection(value: NotificationSection): String = value.name

  @TypeConverter
  fun toNotificationSection(value: String): NotificationSection =
    runCatching { NotificationSection.valueOf(value) }.getOrDefault(NotificationSection.ENROLLMENT_REQUESTS)

  @TypeConverter
  fun fromSpecializationStatus(value: com.example.model.SpecializationStatus): String = value.name

  @TypeConverter
  fun toSpecializationStatus(value: String): com.example.model.SpecializationStatus =
    runCatching { com.example.model.SpecializationStatus.valueOf(value) }
      .getOrDefault(com.example.model.SpecializationStatus.ACTIVE)

  @TypeConverter
  fun fromAgeCategoryStatus(value: com.example.model.AgeCategoryStatus): String = value.name

  @TypeConverter
  fun toAgeCategoryStatus(value: String): com.example.model.AgeCategoryStatus =
    runCatching { com.example.model.AgeCategoryStatus.valueOf(value) }
      .getOrDefault(com.example.model.AgeCategoryStatus.ACTIVE)

  @TypeConverter
  fun fromActualClassSessionStatus(value: com.example.model.ActualClassSessionStatus): String =
    value.name

  @TypeConverter
  fun toActualClassSessionStatus(value: String): com.example.model.ActualClassSessionStatus =
    runCatching { com.example.model.ActualClassSessionStatus.valueOf(value) }
      .getOrDefault(com.example.model.ActualClassSessionStatus.SCHEDULED)

  @TypeConverter
  fun fromCoachPaymentType(value: com.example.model.CoachPaymentType): String = value.name

  @TypeConverter
  fun toCoachPaymentType(value: String): com.example.model.CoachPaymentType =
    runCatching { com.example.model.CoachPaymentType.valueOf(value) }
      .getOrDefault(com.example.model.CoachPaymentType.MONTHLY_FIXED)

  @TypeConverter
  fun fromCoachAccrualStatus(value: com.example.model.CoachAccrualStatus): String = value.name

  @TypeConverter
  fun toCoachAccrualStatus(value: String): com.example.model.CoachAccrualStatus =
    runCatching { com.example.model.CoachAccrualStatus.valueOf(value) }
      .getOrDefault(com.example.model.CoachAccrualStatus.DRAFT)

  @TypeConverter
  fun fromCoachAccrualSourceType(value: com.example.model.CoachAccrualSourceType): String =
    value.name

  @TypeConverter
  fun toCoachAccrualSourceType(value: String): com.example.model.CoachAccrualSourceType =
    runCatching { com.example.model.CoachAccrualSourceType.valueOf(value) }
      .getOrDefault(com.example.model.CoachAccrualSourceType.FIXED)

  @TypeConverter
  fun fromCoachRewardType(value: com.example.model.CoachRewardType): String = value.name

  @TypeConverter
  fun toCoachRewardType(value: String): com.example.model.CoachRewardType =
    runCatching { com.example.model.CoachRewardType.valueOf(value) }
      .getOrDefault(com.example.model.CoachRewardType.FINANCIAL_INCENTIVE)

  @TypeConverter
  fun fromRewardDeliveryStatus(value: com.example.model.RewardDeliveryStatus): String = value.name

  @TypeConverter
  fun toRewardDeliveryStatus(value: String): com.example.model.RewardDeliveryStatus =
    runCatching { com.example.model.RewardDeliveryStatus.valueOf(value) }
      .getOrDefault(com.example.model.RewardDeliveryStatus.PENDING)

  @TypeConverter
  fun fromMessageTargetType(value: com.example.model.MessageTargetType): String = value.name

  @TypeConverter
  fun toMessageTargetType(value: String): com.example.model.MessageTargetType =
    runCatching { com.example.model.MessageTargetType.valueOf(value) }
      .getOrDefault(com.example.model.MessageTargetType.ALL_USERS)

  @TypeConverter
  fun fromMessageRecipientType(value: com.example.model.MessageRecipientType): String = value.name

  @TypeConverter
  fun toMessageRecipientType(value: String): com.example.model.MessageRecipientType =
    runCatching { com.example.model.MessageRecipientType.valueOf(value) }
      .getOrDefault(com.example.model.MessageRecipientType.STUDENT)

  @TypeConverter
  fun fromMessageStatus(value: com.example.model.MessageStatus): String = value.name

  @TypeConverter
  fun toMessageStatus(value: String): com.example.model.MessageStatus =
    runCatching { com.example.model.MessageStatus.valueOf(value) }
      .getOrDefault(com.example.model.MessageStatus.ACTIVE)

  @TypeConverter
  fun fromMessageAuditAction(value: com.example.model.MessageAuditAction): String = value.name

  @TypeConverter
  fun toMessageAuditAction(value: String): com.example.model.MessageAuditAction =
    runCatching { com.example.model.MessageAuditAction.valueOf(value) }
      .getOrDefault(com.example.model.MessageAuditAction.CREATE)

  @TypeConverter
  fun fromStoryPublishStatus(value: com.example.model.StoryPublishStatus): String = value.name

  @TypeConverter
  fun toStoryPublishStatus(value: String): com.example.model.StoryPublishStatus =
    runCatching { com.example.model.StoryPublishStatus.valueOf(value) }
      .getOrDefault(com.example.model.StoryPublishStatus.ACTIVE)

  @TypeConverter
  fun fromStoryPublishMode(value: com.example.model.StoryPublishMode): String = value.name

  @TypeConverter
  fun toStoryPublishMode(value: String): com.example.model.StoryPublishMode =
    runCatching { com.example.model.StoryPublishMode.valueOf(value) }
      .getOrDefault(com.example.model.StoryPublishMode.VIEW_ONLY)

  @TypeConverter
  fun fromAchievementPublishStatus(value: com.example.model.AchievementPublishStatus): String =
    value.name

  @TypeConverter
  fun toAchievementPublishStatus(value: String): com.example.model.AchievementPublishStatus =
    runCatching { com.example.model.AchievementPublishStatus.valueOf(value) }
      .getOrDefault(com.example.model.AchievementPublishStatus.PUBLISHED)

  @TypeConverter
  fun fromConversationStatus(value: com.example.model.ConversationStatus): String = value.name

  @TypeConverter
  fun toConversationStatus(value: String): com.example.model.ConversationStatus =
    runCatching { com.example.model.ConversationStatus.valueOf(value) }
      .getOrDefault(com.example.model.ConversationStatus.NEW)

  @TypeConverter
  fun fromDirectMessageAuditAction(value: com.example.model.DirectMessageAuditAction): String =
    value.name

  @TypeConverter
  fun toDirectMessageAuditAction(value: String): com.example.model.DirectMessageAuditAction =
    runCatching { com.example.model.DirectMessageAuditAction.valueOf(value) }
      .getOrDefault(com.example.model.DirectMessageAuditAction.EDIT)

  @TypeConverter
  fun fromCoachDocumentType(value: com.example.model.CoachDocumentType): String = value.name

  @TypeConverter
  fun toCoachDocumentType(value: String): com.example.model.CoachDocumentType =
    runCatching { com.example.model.CoachDocumentType.valueOf(value) }
      .getOrDefault(com.example.model.CoachDocumentType.CERTIFICATE)

  @TypeConverter
  fun fromProfileEditRequestStatus(value: com.example.model.ProfileEditRequestStatus): String =
    value.name

  @TypeConverter
  fun toProfileEditRequestStatus(value: String): com.example.model.ProfileEditRequestStatus =
    runCatching { com.example.model.ProfileEditRequestStatus.valueOf(value) }
      .getOrDefault(com.example.model.ProfileEditRequestStatus.PENDING)
}
