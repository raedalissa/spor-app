package com.example.model

import java.util.UUID

fun generateOpaqueId(prefix: String): String =
  "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(12)}"

enum class AppLanguage(val code: String, val displayLabel: String) {
  AR("AR", "العربية"),
  TR("TR", "Türkçe"),
}

enum class UserRole {
  MANAGER,
  COACH,
  STUDENT,
}

data class AcademyPermissions(
  val canManageStudents: Boolean,
  val canAddOrEditStudents: Boolean,
  val canRenewSubscriptions: Boolean,
  val canManageCourses: Boolean,
  val canManageCoaches: Boolean = false,
  val canManageEnrollmentRequests: Boolean = false,
  val canEditCourseSettings: Boolean = canManageCourses,
  val canViewFinance: Boolean,
  val canManageFinance: Boolean,
  val canCollectPayments: Boolean = canManageFinance,
  val canEditOrVoidTransactions: Boolean = canManageFinance,
  val canFreezeOrSuspendSubscriptions: Boolean = canRenewSubscriptions,
  val canViewReports: Boolean,
  val canManageAcademySettings: Boolean,
  val canResetDemoData: Boolean,
  val canSendMessages: Boolean,
  val canRecordAttendance: Boolean,
  val canManageCommunityContent: Boolean = false,
) {
  companion object {
    fun forRole(role: UserRole): AcademyPermissions =
      when (role) {
        UserRole.MANAGER ->
          AcademyPermissions(
            canManageStudents = true,
            canAddOrEditStudents = true,
            canRenewSubscriptions = true,
            canManageCourses = true,
            canManageCoaches = true,
            canManageEnrollmentRequests = true,
            canEditCourseSettings = true,
            canViewFinance = true,
            canManageFinance = true,
            canCollectPayments = true,
            canEditOrVoidTransactions = true,
            canFreezeOrSuspendSubscriptions = true,
            canViewReports = true,
            canManageAcademySettings = true,
            canResetDemoData = true,
            canSendMessages = true,
            canRecordAttendance = true,
            canManageCommunityContent = true,
          )
        UserRole.COACH ->
          AcademyPermissions(
            canManageStudents = true,
            canAddOrEditStudents = false,
            canRenewSubscriptions = false,
            canManageCourses = false,
            canManageCoaches = false,
            canManageEnrollmentRequests = false,
            canEditCourseSettings = false,
            canViewFinance = false,
            canManageFinance = false,
            canCollectPayments = false,
            canEditOrVoidTransactions = false,
            canFreezeOrSuspendSubscriptions = false,
            canViewReports = false,
            canManageAcademySettings = false,
            canResetDemoData = false,
            canSendMessages = false,
            canRecordAttendance = true,
            canManageCommunityContent = false,
          )
        UserRole.STUDENT ->
          AcademyPermissions(
            canManageStudents = false,
            canAddOrEditStudents = false,
            canRenewSubscriptions = false,
            canManageCourses = false,
            canManageCoaches = false,
            canManageEnrollmentRequests = false,
            canEditCourseSettings = false,
            canViewFinance = false,
            canManageFinance = false,
            canCollectPayments = false,
            canEditOrVoidTransactions = false,
            canFreezeOrSuspendSubscriptions = false,
            canViewReports = false,
            canManageAcademySettings = false,
            canResetDemoData = false,
            canSendMessages = false,
            canRecordAttendance = false,
            canManageCommunityContent = false,
          )
      }
  }
}

enum class ThemePreference {
  BLACK_GOLD,
  SYSTEM,
  LIGHT,
  DARK,
}

enum class ManagerDestination {
  DASHBOARD,
  DAILY_SUMMARY,
  STUDENTS,
  COACHES,
  COACH_FINANCE,
  COURSES,
  ENROLLMENT_REQUESTS,
  SCHEDULE,
  ATTENDANCE,
  FINANCE,
  MESSAGES,
  ACHIEVEMENTS,
  STORIES,
  REPORTS,
  SETTINGS,
  ABOUT,
}

enum class CoachDestination {
  DASHBOARD,
  COURSES,
  SCHEDULE,
  STUDENTS,
  ATTENDANCE,
  STORIES,
  ACHIEVEMENTS,
  MESSAGES,
  PROFILE,
}

enum class StudentTab {
  HOME,
  ATTENDANCE,
  SCHEDULE,
  DISCOVER_COURSES,
  MY_REQUESTS,
  STORIES,
  MESSAGES,
  ACHIEVEMENTS,
  PROFILE,
}

enum class CoachAccountStatus {
  ACTIVE,
  SUSPENDED,
  ARCHIVED,
}

enum class CourseStatus {
  ACTIVE,
  PAUSED,
  ARCHIVED,
}

enum class EnrollmentRequestStatus {
  PENDING,
  APPROVED,
  REJECTED,
  WAITLISTED,
  CANCELLED,
}

enum class CoachAssignmentTargetType {
  COURSE,
  GROUP,
  SESSION,
  STUDENT,
}

enum class NotificationSection {
  ENROLLMENT_REQUESTS,
  DIRECT_MESSAGES,
}

enum class AttendanceStatus {
  PRESENT,
  LATE,
  ABSENT,
  PENDING,
}

enum class SubscriptionStatus {
  ACTIVE,
  EXPIRING_SOON,
  EXPIRED,
  FROZEN,
  SUSPENDED,
}

enum class TransactionStatus {
  RECEIVED,
  ON_ACCOUNT,
  VOIDED,
}

enum class RenewalType {
  PAID,
  PARTIAL,
  ON_ACCOUNT,
  FREE,
}

enum class ReceivableReferenceType {
  COURSE,
  GENERAL,
}

object LedgerCategoryKeys {
  const val GENERAL_DEBT_AR = "ذمم عامة / متجر"
  const val GENERAL_DEBT_TR = "Genel Alacaklar / Mağaza"
  const val LEGACY_DEBT_AR = "مديونية قديمة / سابقة"
  const val LEGACY_DEBT_TR = "Eski / Geçmiş Borç"
  const val COURSE_DEBT_AR = "ذمم مدينة"
  const val COURSE_DEBT_TR = "Alacaklar"
  const val SUBSCRIPTION_INCOME_AR = "اشتراكات الطلاب"
  const val SUBSCRIPTION_INCOME_TR = "Üyelik Geliri"
  const val GENERAL_INCOME_AR = "مبيعات المتجر / إيراد عام"
  const val GENERAL_INCOME_TR = "Mağaza / Genel Gelir"
}

enum class StudentGender {
  MALE,
  FEMALE,
}

enum class GuardianRelation {
  FATHER,
  MOTHER,
  SIBLING,
  RELATIVE,
  LEGAL_GUARDIAN,
}

enum class SubscriptionDuration(val months: Int) {
  ONE_MONTH(1),
  THREE_MONTHS(3),
  SIX_MONTHS(6),
  TWELVE_MONTHS(12),
}

enum class PaymentMethod {
  CASH,
  BANK_TRANSFER,
  CARD,
}

enum class EnrollmentStatus {
  ACTIVE,
  PAUSED,
  COMPLETED,
}

enum class TransactionType {
  INCOME,
  EXPENSE,
}

enum class CourseDiscipline {
  KICKBOXING,
  BOXING,
  KIDS,
  CONDITIONING,
}

enum class LogoPreset(val key: String) {
  EMBLEM_CREST("crest"),
  BOXING_SHIELD("shield"),
  SLATE_RING("ring"),
  GOLD_GLOVE("glove"),
}

data class BilingualText(val ar: String, val tr: String) {
  fun get(language: AppLanguage): String = if (language == AppLanguage.AR) ar else tr
}

// --- Core Normalized Multi-Tenant Domain Models ---

data class Academy(
  val centerId: String,
  val nameAr: String,
  val nameTr: String,
  val taglineAr: String,
  val taglineTr: String,
  val cityAr: String,
  val cityTr: String,
  val phone: String,
  val currencySymbol: String,
  val logoPreset: LogoPreset = LogoPreset.EMBLEM_CREST,
  val customLogoUri: String? = null,
) {
  fun displayName(language: AppLanguage): String =
    if (language == AppLanguage.AR) nameAr.ifBlank { nameTr } else nameTr.ifBlank { nameAr }

  fun displayTagline(language: AppLanguage): String =
    if (language == AppLanguage.AR) taglineAr.ifBlank { taglineTr } else taglineTr.ifBlank { taglineAr }

  fun displayCity(language: AppLanguage): String =
    if (language == AppLanguage.AR) cityAr.ifBlank { cityTr } else cityTr.ifBlank { cityAr }
}

typealias AcademyProfile = Academy

data class User(
  val userId: String,
  val centerId: String,
  val role: UserRole,
  val displayName: BilingualText,
  val username: String? = null,
  val mustChangePassword: Boolean = false,
  val email: String = "",
  val linkedEntityId: String = "",
)

data class Manager(
  val managerId: String,
  val userId: String,
  val centerId: String,
  val name: BilingualText,
  val phone: String,
  val title: BilingualText,
)

data class Coach(
  val coachId: String,
  val centerId: String,
  val userId: String? = null,
  val name: BilingualText,
  val specialty: CourseDiscipline,
  val phone: String,
  val username: String? = null,
  val photoUri: String? = null,
  val email: String? = null,
  val nationalId: String? = null,
  val notes: String = "",
  val status: CoachAccountStatus = CoachAccountStatus.ACTIVE,
  val mustChangePassword: Boolean = false,
  val specializationIds: List<String> = emptyList(),
  val specializations: List<Specialization> = emptyList(),
  val createdAtEpochMs: Long = 0L,
  val updatedAtEpochMs: Long = 0L,
)

data class Student(
  val studentId: String,
  val centerId: String,
  val userId: String? = null,
  val name: BilingualText,
  val fatherName: String = "",
  val motherName: String = "",
  val birthDateIso: String = "",
  val gender: StudentGender = StudentGender.MALE,
  val nationalId: String? = null,
  val nationality: String = "",
  val photoUri: String? = null,
  val phone: String,
  val secondaryPhone: String? = null,
  val email: String? = null,
  val country: String = "",
  val city: String = "",
  val district: String = "",
  val streetAddress: String = "",
  val guardianName: String? = null,
  val guardianRelation: GuardianRelation? = null,
  val guardianPhone: String? = null,
  val emergencyContactName: String = "",
  val emergencyContactPhone: String = "",
  val guardianConsentConfirmed: Boolean = false,
  val age: Int,
  val beltOrLevel: BilingualText,
  val primaryCoachId: String? = null,
  val trainingStartDateIso: String = "",
  val priorSportsExperience: String = "",
  val athleticGoalsNotes: String = "",
  val attendanceRate: Int,
  val isActive: Boolean = true,
)

data class Course(
  val courseId: String,
  val centerId: String,
  val title: BilingualText,
  val discipline: CourseDiscipline,
  val coachId: String,
  val level: BilingualText,
  val scheduleSummary: BilingualText,
  val capacity: Int,
  val monthlyPrice: Int,
  val description: BilingualText = BilingualText("", ""),
  val imageUri: String? = null,
  val durationMonths: Int = 1,
  val ageGroup: BilingualText = BilingualText("جميع الأعمار", "Tüm Yaşlar"),
  val specializationId: String? = null,
  val ageCategoryId: String? = null,
  val startDateIso: String = "",
  val endDateIso: String = "",
  val specialization: Specialization? = null,
  val ageCategory: AgeCategory? = null,
  val status: CourseStatus = CourseStatus.ACTIVE,
  val isPublishedForEnrollment: Boolean = true,
  val allowWaitlist: Boolean = true,
  val updatedAtEpochMs: Long = 0L,
)

data class TrainingGroup(
  val groupId: String,
  val centerId: String,
  val courseId: String,
  val coachId: String,
  val name: BilingualText,
  val scheduleSummary: BilingualText,
  val capacity: Int,
)

data class Enrollment(
  val enrollmentId: String,
  val centerId: String,
  val studentId: String,
  val courseId: String,
  val groupId: String,
  val status: EnrollmentStatus = EnrollmentStatus.ACTIVE,
  val enrolledAtEpochMs: Long = System.currentTimeMillis(),
)

data class ScheduleSession(
  val sessionId: String,
  val centerId: String,
  val courseId: String,
  val groupId: String,
  val coachId: String,
  val dayIndex: Int, // 0 = Mon .. 6 = Sun
  val timeRange: String,
  val hall: BilingualText,
)

/**
 * Historical Attendance Record:
 * Uses immutable snapshot fields (studentNameSnapshot, courseTitleSnapshot) so later edits
 * to a student's name or course never alter past attendance history.
 */
data class AttendanceRecord(
  val recordId: String,
  val centerId: String,
  val studentId: String,
  val courseId: String,
  val sessionId: String,
  val dateIso: String,
  val status: AttendanceStatus,
  val checkInTime: String,
  val checkOutTime: String? = null,
  val studentNameSnapshot: BilingualText,
  val courseTitleSnapshot: BilingualText,
  val recordedAtEpochMs: Long = System.currentTimeMillis(),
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

data class Subscription(
  val subscriptionId: String,
  val centerId: String,
  val studentId: String,
  val courseId: String,
  val enrollmentId: String = "",
  val planTitle: BilingualText,
  val durationMonths: Int = 1,
  val amount: Int,
  val paidAmount: Int = amount,
  val remainingAmount: Int = (amount - paidAmount).coerceAtLeast(0),
  val currencySymbol: String = "₺",
  val paymentMethod: PaymentMethod = PaymentMethod.CASH,
  val notes: String = "",
  val startDateIso: String = "",
  val endDateIso: String = "",
  val startDateEpochMs: Long,
  val endDateEpochMs: Long,
  val daysRemaining: Int,
  val status: SubscriptionStatus,
  val studentNameSnapshot: BilingualText,
  val freezeStartDateIso: String? = null,
  val freezeEndDateIso: String? = null,
  val freezeReason: String = "",
  val suspendedAtIso: String? = null,
  val suspendReason: String = "",
  val legacyPaidOffset: Int = 0,
  val createdAtEpochMs: Long = startDateEpochMs,
)

data class FinancialTransaction(
  val transactionId: String,
  val centerId: String,
  val studentId: String? = null,
  val subscriptionId: String? = null,
  val courseId: String? = null,
  val enrollmentId: String? = null,
  val title: BilingualText,
  val category: BilingualText,
  val type: TransactionType,
  val status: TransactionStatus = TransactionStatus.RECEIVED,
  val amount: Int,
  val dateLabel: BilingualText,
  val receivedDateIso: String = "",
  val occurredAtEpochMs: Long = System.currentTimeMillis(),
  val receivedAtEpochMs: Long? = occurredAtEpochMs,
  val studentNameSnapshot: BilingualText? = null,
  val currencySymbol: String = "₺",
  val paymentMethod: PaymentMethod? = null,
  val notes: String = "",
  val sourceTransactionId: String? = null,
  val voidReason: String? = null,
  val voidedAtEpochMs: Long? = null,
  val voidedBy: String? = null,
  val updatedAtEpochMs: Long? = null,
  val updatedBy: String? = null,
)

data class SubscriptionRenewal(
  val renewalId: String,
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
  val createdAtEpochMs: Long = System.currentTimeMillis(),
)

data class TransactionAuditLog(
  val auditId: String,
  val centerId: String,
  val transactionId: String,
  val subscriptionId: String?,
  val actionType: String, // "EDIT" or "VOID"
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
  val createdAtEpochMs: Long = System.currentTimeMillis(),
)

data class FinancialSummary(
  val actualIncome: Int = 0,
  val actualExpenses: Int = 0,
  val netCashBalance: Int = 0,
  val outstandingReceivables: Int = 0,
  val courseIncome: Int = 0,
  val generalIncome: Int = 0,
  val courseReceivables: Int = 0,
  val generalReceivables: Int = 0,
)

data class RenewalSubmission(
  val subscriptionId: String,
  val courseId: String? = null,
  val referenceType: ReceivableReferenceType = ReceivableReferenceType.COURSE,
  val renewalType: RenewalType,
  val durationMonths: Int,
  val totalAmount: Int,
  val paidNowAmount: Int = if (renewalType == RenewalType.PAID) totalAmount else 0,
  val allowOverpayment: Boolean = false,
  val startDateIso: String,
  val paymentMethod: PaymentMethod?,
  val reasonOrNotes: String,
  val itemDescription: String = "",
  val legacyDebtAmount: Int = 0,
  val legacyDebtReason: String = "",
  val legacyDebtDateIso: String = "",
)

data class StandaloneReceivableSummary(
  val transaction: FinancialTransaction,
  val collectedAmount: Int,
  val remainingAmount: Int,
)

fun FinancialTransaction.isLegacyDebtEntry(): Boolean =
  category.ar == LedgerCategoryKeys.LEGACY_DEBT_AR ||
    category.tr == LedgerCategoryKeys.LEGACY_DEBT_TR

fun FinancialTransaction.isGeneralOrStoreEntry(): Boolean =
  courseId.isNullOrBlank() &&
    (category.ar == LedgerCategoryKeys.GENERAL_DEBT_AR ||
      category.tr == LedgerCategoryKeys.GENERAL_DEBT_TR ||
      category.ar == LedgerCategoryKeys.GENERAL_INCOME_AR ||
      category.tr == LedgerCategoryKeys.GENERAL_INCOME_TR ||
      isLegacyDebtEntry())

fun FinancialTransaction.isStandaloneReceivable(): Boolean =
  subscriptionId.isNullOrBlank() &&
    type == TransactionType.INCOME &&
    status == TransactionStatus.ON_ACCOUNT

fun computeStandaloneReceivables(
  transactions: List<FinancialTransaction>,
  studentId: String? = null,
): List<StandaloneReceivableSummary> {
  val collectedBySourceId =
    transactions
      .filter {
        it.type == TransactionType.INCOME &&
          it.status == TransactionStatus.RECEIVED &&
          !it.sourceTransactionId.isNullOrBlank()
      }
      .groupBy { it.sourceTransactionId!! }
      .mapValues { (_, list) -> list.sumOf { it.amount } }
  return transactions
    .filter { tx ->
      tx.isStandaloneReceivable() && (studentId == null || tx.studentId == studentId)
    }
    .map { tx ->
      val collected = collectedBySourceId[tx.transactionId] ?: 0
      val remaining = (tx.amount - collected).coerceAtLeast(0)
      StandaloneReceivableSummary(
        transaction = tx,
        collectedAmount = collected,
        remainingAmount = remaining,
      )
    }
    .sortedByDescending { it.transaction.occurredAtEpochMs }
}

data class StudentRegistrationRequest(
  val studentId: String = generateOpaqueId("stu"),
  val centerId: String,
  // Step 1
  val fullName: String,
  val fatherName: String,
  val motherName: String,
  val birthDateIso: String,
  val gender: StudentGender,
  val nationalId: String,
  val nationality: String,
  val photoUri: String? = null,
  // Step 2
  val primaryPhone: String,
  val secondaryPhone: String = "",
  val email: String = "",
  val country: String,
  val city: String,
  val district: String,
  val streetAddress: String,
  val guardianName: String = "",
  val guardianRelation: GuardianRelation? = null,
  val guardianPhone: String = "",
  val emergencyContactName: String,
  val emergencyContactPhone: String,
  val guardianConsentConfirmed: Boolean = false,
  // Step 3
  val courseId: String,
  val groupId: String,
  val beltOrLevel: String,
  val coachId: String,
  val trainingStartDateIso: String,
  val priorSportsExperience: String = "",
  val athleticGoalsNotes: String = "",
  // Step 4
  val temporaryPassword: String,
  val mustChangePassword: Boolean = true,
  // Step 5
  val subscriptionDuration: SubscriptionDuration,
  val subscriptionStartDateIso: String,
  val subscriptionPrice: Int,
  val paidAmount: Int,
  val currencySymbol: String,
  val paymentMethod: PaymentMethod,
  val subscriptionNotes: String = "",
)

data class StudentRegistrationResult(
  val studentId: String,
  val userId: String,
  val fullName: String,
  val username: String,
  val temporaryPassword: String,
  val computedAge: Int,
  val subscriptionId: String,
  val subscriptionEndDateIso: String,
  val subscriptionPrice: Int,
  val paidAmount: Int,
  val remainingAmount: Int,
  val currencySymbol: String,
  val transactionId: String?,
)

// --- Relational UI Read Projections (Computed from Normalized Entities) ---

data class StudentListItem(
  val student: Student,
  val primaryCourse: Course?,
  val primaryGroup: TrainingGroup? = null,
  val primaryCoach: Coach? = null,
  val primaryEnrollment: Enrollment?,
  val latestSubscription: Subscription?,
  val accountUser: User? = null,
  val enrollments: List<Enrollment> = listOfNotNull(primaryEnrollment),
  val subscriptions: List<Subscription> = listOfNotNull(latestSubscription),
  val courses: List<Course> = listOfNotNull(primaryCourse),
  val groups: List<TrainingGroup> = listOfNotNull(primaryGroup),
) {
  val id: String get() = student.studentId
  val name: BilingualText get() = student.name
  val phone: String get() = student.phone
  val age: Int get() = student.age
  val beltOrLevel: BilingualText get() = student.beltOrLevel
  val attendanceRate: Int get() = student.attendanceRate
  val discipline: CourseDiscipline get() = primaryCourse?.discipline ?: CourseDiscipline.KICKBOXING
  val enrolledCourseTitle: BilingualText
    get() = primaryCourse?.title ?: BilingualText("غير مسجل", "Kayıtsız")
  val subscriptionStatus: SubscriptionStatus
    get() = latestSubscription?.status ?: SubscriptionStatus.EXPIRED
  val daysRemaining: Int get() = latestSubscription?.daysRemaining ?: 0
  val monthlyFee: Int
    get() =
      if (subscriptions.isNotEmpty()) subscriptions.sumOf { it.amount }
      else latestSubscription?.amount ?: (primaryCourse?.monthlyPrice ?: 0)
  val paidAmount: Int
    get() =
      if (subscriptions.isNotEmpty()) subscriptions.sumOf { it.paidAmount }
      else latestSubscription?.paidAmount ?: 0
  val remainingAmount: Int
    get() =
      if (subscriptions.isNotEmpty()) subscriptions.sumOf { it.remainingAmount }
      else latestSubscription?.remainingAmount ?: 0
  val totalRemainingAmount: Int get() = remainingAmount
}

data class CourseListItem(
  val course: Course,
  val coach: Coach?,
  val activeEnrolledCount: Int,
) {
  val id: String get() = course.courseId
  val title: BilingualText get() = course.title
  val discipline: CourseDiscipline get() = course.discipline
  val coachName: BilingualText
    get() = coach?.name ?: BilingualText("طاقم التدريب", "Antrenör Kadrosu")
  val level: BilingualText get() = course.level
  val scheduleSummary: BilingualText get() = course.scheduleSummary
  val capacity: Int get() = course.capacity
  val monthlyPrice: Int get() = course.monthlyPrice
}

data class ScheduleSessionItem(
  val session: ScheduleSession,
  val course: Course?,
  val coach: Coach?,
  val enrolledCount: Int,
  val isActiveStudentEnrolled: Boolean,
) {
  val id: String get() = session.sessionId
  val dayIndex: Int get() = session.dayIndex
  val timeRange: String get() = session.timeRange
  val courseTitle: BilingualText
    get() = course?.title ?: BilingualText("حصة تدريبية", "Antrenman")
  val coachName: BilingualText
    get() = coach?.name ?: BilingualText("طاقم التدريب", "Antrenör Kadrosu")
  val hall: BilingualText get() = session.hall
  val spotsLabel: String get() = "$enrolledCount/${course?.capacity ?: 25}"
}

// --- Supporting Community & Analytics Models ---

data class AcademyMessage(
  val id: String,
  val centerId: String,
  val sender: BilingualText,
  val roleLabel: BilingualText,
  val subject: BilingualText,
  val preview: BilingualText,
  val timeLabel: BilingualText,
  val isAnnouncement: Boolean = false,
  val unread: Boolean = false,
  val senderUserId: String = "",
  val senderRole: UserRole = UserRole.MANAGER,
  val targetType: MessageTargetType = MessageTargetType.ALL_USERS,
  val groupId: String? = null,
  val courseId: String? = null,
  val recipientCount: Int = 0,
  val readCount: Int = 0,
  val status: MessageStatus = MessageStatus.ACTIVE,
  val createdAtEpochMs: Long = 0L,
  val updatedAtEpochMs: Long? = null,
  val deletedAtEpochMs: Long? = null,
  val recipients: List<MessageRecipientRecord> = emptyList(),
  val auditLogs: List<MessageAuditLog> = emptyList(),
  val currentUserIsRead: Boolean = !unread,
  val currentUserReadAtEpochMs: Long? = null,
) {
  val unreadCount: Int get() = (recipientCount - readCount).coerceAtLeast(0)
}

const val STORY_TTL_24H_MS: Long = 24L * 60L * 60L * 1000L

enum class StoryPublishStatus {
  ACTIVE,
  PUBLISHED,
  PENDING_APPROVAL,
  ARCHIVED;

  val isPublishedOrActive: Boolean
    get() = this == ACTIVE || this == PUBLISHED
}

enum class StoryPublishMode {
  DIRECT_PUBLISH,
  REQUIRES_APPROVAL,
  VIEW_ONLY,
}

data class StoryPublishingSettings(
  val centerId: String = "",
  val coachMode: StoryPublishMode = StoryPublishMode.VIEW_ONLY,
  val studentMode: StoryPublishMode = StoryPublishMode.VIEW_ONLY,
  val updatedByUserId: String = "",
  val updatedAtEpochMs: Long = 0L,
) {
  fun modeFor(role: UserRole): StoryPublishMode =
    when (role) {
      UserRole.MANAGER -> StoryPublishMode.DIRECT_PUBLISH
      UserRole.COACH -> coachMode
      UserRole.STUDENT -> studentMode
    }
}

const val STORY_DISPLAY_DURATION_MS = 15_000L
const val STORY_HOLD_PAUSE_THRESHOLD_MS = 300L

data class StoryViewerTimerState(
  val activeStoryId: String? = null,
  val orderedStoryIds: List<String> = emptyList(),
  val remainingMs: Long = STORY_DISPLAY_DURATION_MS,
  val isRunning: Boolean = false,
  val isPausedByHold: Boolean = false,
  val isPausedByLifecycle: Boolean = false,
  val isPausedByCaption: Boolean = false,
  val isCaptionExpanded: Boolean = false,
  val durationMs: Long = STORY_DISPLAY_DURATION_MS,
) {
  val progress: Float
    get() =
      if (durationMs <= 0L) 1f
      else ((durationMs - remainingMs).coerceIn(0L, durationMs).toFloat() / durationMs.toFloat())
}

data class StoryViewerInfo(
  val viewerUserId: String,
  val displayName: BilingualText,
  val role: UserRole?,
  val photoUri: String? = null,
  val viewedAtEpochMs: Long,
  val isDeletedUser: Boolean = false,
) {
  val initials: String
    get() =
      displayName.ar.trim().firstOrNull()?.toString()
        ?: displayName.tr.trim().firstOrNull()?.toString()
        ?: "?"
}

fun canViewStoryInsights(
  story: AcademyStory,
  requesterUserId: String,
  canManageContent: Boolean,
): Boolean =
  story.centerId.isNotBlank() &&
    (canManageContent || (requesterUserId.isNotBlank() && story.createdByUserId == requesterUserId))

fun canDeleteStory(
  story: AcademyStory,
  requesterUserId: String,
  canManageContent: Boolean,
): Boolean =
  story.centerId.isNotBlank() &&
    (canManageContent || (requesterUserId.isNotBlank() && story.createdByUserId == requesterUserId))

enum class AchievementPublishStatus {
  PUBLISHED,
  HIDDEN,
  ARCHIVED,
}

enum class ContentErrorCode {
  PERMISSION_DENIED,
  NOT_FOUND,
  CENTER_MISMATCH,
  EMPTY_TITLE,
  EMPTY_BODY,
  INVALID_DATE_FORMAT,
  INVALID_DATE_RANGE,
  STUDENT_NOT_FOUND,
}

class ContentOperationException(val code: ContentErrorCode) : IllegalStateException(code.name)

data class Achievement(
  val id: String,
  val centerId: String,
  val studentId: String? = null,
  val title: BilingualText,
  val recipient: BilingualText,
  val description: BilingualText,
  val dateLabel: BilingualText,
  val discipline: CourseDiscipline,
  val isStudentEarned: Boolean = false,
  val publishStatus: AchievementPublishStatus = AchievementPublishStatus.PUBLISHED,
  val publishedDateIso: String = "",
  val imageUri: String? = null,
  val createdByUserId: String = "",
  val createdAtEpochMs: Long = 0L,
  val updatedAtEpochMs: Long? = null,
  val archivedAtEpochMs: Long? = null,
) {
  val isPubliclyVisible: Boolean
    get() = publishStatus == AchievementPublishStatus.PUBLISHED
}

data class AcademyStory(
  val id: String,
  val centerId: String,
  val title: BilingualText,
  val subtitle: BilingualText,
  val body: BilingualText,
  val tag: BilingualText,
  val dateLabel: BilingualText,
  val useGymHeroImage: Boolean = false,
  val imageUri: String? = null,
  val status: StoryPublishStatus = StoryPublishStatus.ACTIVE,
  val publishedDateIso: String = "",
  val expiresAtDateIso: String = "",
  val expiresAtEpochMs: Long = 0L,
  val achievementId: String? = null,
  val authorRole: UserRole = UserRole.MANAGER,
  val authorDisplayName: String = "",
  val createdByUserId: String = "",
  val createdAtEpochMs: Long = 0L,
  val updatedAtEpochMs: Long? = null,
  val archivedAtEpochMs: Long? = null,
) {
  fun isExpiredAt(nowEpochMs: Long): Boolean =
    expiresAtEpochMs > 0L && nowEpochMs >= expiresAtEpochMs

  fun isExpiredOn(
    referenceDateIso: String,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): Boolean =
    if (expiresAtEpochMs > 0L) {
      nowEpochMs >= expiresAtEpochMs
    } else {
      expiresAtDateIso.isNotBlank() && expiresAtDateIso < referenceDateIso
    }

  fun remainingMillis(nowEpochMs: Long = System.currentTimeMillis()): Long =
    if (expiresAtEpochMs > 0L) (expiresAtEpochMs - nowEpochMs).coerceAtLeast(0L) else 0L

  fun isPubliclyVisible(
    referenceDateIso: String,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): Boolean =
    status.isPublishedOrActive && !isExpiredOn(referenceDateIso, nowEpochMs)
}

data class SaveStoryRequest(
  val centerId: String,
  val existingStoryId: String? = null,
  val titleAr: String,
  val titleTr: String = "",
  val subtitleAr: String = "",
  val subtitleTr: String = "",
  val bodyAr: String,
  val bodyTr: String = "",
  val tagAr: String = "",
  val tagTr: String = "",
  val useGymHeroImage: Boolean = true,
  val imageUri: String? = null,
  val publishedDateIso: String = "",
  val expiresAtDateIso: String = "",
  val expiresAtEpochMs: Long = 0L,
  val achievementId: String? = null,
  val authorRole: UserRole = UserRole.MANAGER,
  val authorDisplayName: String = "",
  val actorUserId: String = "",
)

data class SaveAchievementRequest(
  val centerId: String,
  val existingAchievementId: String? = null,
  val studentId: String? = null,
  val titleAr: String,
  val titleTr: String = "",
  val recipientAr: String = "",
  val recipientTr: String = "",
  val descriptionAr: String,
  val descriptionTr: String = "",
  val discipline: CourseDiscipline = CourseDiscipline.KICKBOXING,
  val publishedDateIso: String = "",
  val publishStatus: AchievementPublishStatus = AchievementPublishStatus.PUBLISHED,
  val isStudentEarned: Boolean = false,
  val imageUri: String? = null,
  val clearImage: Boolean = false,
  val actorUserId: String = "",
)

data class MonthlyFinancePoint(
  val month: BilingualText,
  val income: Int,
  val expense: Int,
)

data class CoachAssignmentHistory(
  val historyId: String,
  val centerId: String,
  val targetType: CoachAssignmentTargetType,
  val targetId: String,
  val previousCoachId: String?,
  val newCoachId: String?,
  val reason: String,
  val performedBy: String,
  val createdAtEpochMs: Long = System.currentTimeMillis(),
)

data class CourseEnrollmentRequest(
  val requestId: String,
  val centerId: String,
  val studentId: String,
  val courseId: String,
  val groupId: String?,
  val status: EnrollmentRequestStatus = EnrollmentRequestStatus.PENDING,
  val studentNote: String = "",
  val adminNote: String = "",
  val rejectionReason: String? = null,
  val submittedAtEpochMs: Long = System.currentTimeMillis(),
  val reviewedAtEpochMs: Long? = null,
  val reviewedBy: String? = null,
  val resultingEnrollmentId: String? = null,
  val resultingSubscriptionId: String? = null,
  val updatedAtEpochMs: Long = submittedAtEpochMs,
)

data class CourseEnrollmentRequestItem(
  val request: CourseEnrollmentRequest,
  val student: Student?,
  val course: Course?,
  val group: TrainingGroup?,
  val coach: Coach?,
  val existingSubscription: Subscription? = null,
  val groupEnrolledCount: Int = 0,
  val groupCapacity: Int = course?.capacity ?: 0,
) {
  val isGroupFull: Boolean
    get() = groupCapacity > 0 && groupEnrolledCount >= groupCapacity
}

data class EnrollmentRequestAudit(
  val auditId: String,
  val centerId: String,
  val requestId: String,
  val studentId: String,
  val courseId: String,
  val oldStatus: EnrollmentRequestStatus?,
  val newStatus: EnrollmentRequestStatus,
  val note: String,
  val performedBy: String,
  val createdAtEpochMs: Long = System.currentTimeMillis(),
)

data class SectionNotification(
  val notificationId: String,
  val centerId: String,
  val section: NotificationSection = NotificationSection.ENROLLMENT_REQUESTS,
  val recipientRole: UserRole,
  val recipientEntityId: String? = null,
  val relatedRequestId: String? = null,
  val title: BilingualText,
  val body: BilingualText,
  val isRead: Boolean = false,
  val createdAtEpochMs: Long = System.currentTimeMillis(),
)
