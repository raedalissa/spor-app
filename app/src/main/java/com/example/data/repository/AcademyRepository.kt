package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.CoachEntity
import com.example.data.local.CourseEntity
import com.example.data.local.EnrollmentEntity
import com.example.data.local.FinancialTransactionEntity
import com.example.data.local.ScheduleSessionEntity
import com.example.data.local.SubscriptionEntity
import com.example.data.local.TrainingGroupEntity
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.preferences.QrPosterStorage
import com.example.domain.PasswordSecurity
import com.example.domain.RegistrationDateCalculator
import com.example.domain.RegistrationValidationError
import com.example.domain.RegistrationValidator
import com.example.model.Academy
import com.example.model.AcademyAttendanceLog
import com.example.model.AcademyMessage
import com.example.model.AcademyQrPair
import com.example.model.AcademyStory
import com.example.model.AcademyWeekdayOrder
import com.example.model.Achievement
import com.example.model.AchievementPublishStatus
import com.example.model.ActualClassSession
import com.example.model.AgeCategory
import com.example.model.AttendanceAuditLog
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.BilingualText
import com.example.model.Coach
import com.example.model.CoachAccrual
import com.example.model.CoachAssignmentHistory
import com.example.model.CoachAssignmentTargetType
import com.example.model.CoachDocument
import com.example.model.CoachDocumentType
import com.example.model.CoachEvaluation
import com.example.model.CoachFinanceSummary
import com.example.model.CoachFinancialAdjustment
import com.example.model.CoachFinancialAgreement
import com.example.model.CoachOwnFinanceSummary
import com.example.model.CoachAgreementEditMode
import com.example.model.CoachPaymentType
import com.example.model.CoachPayout
import com.example.model.CoachProfileAuditLog
import com.example.model.CoachProfileDetails
import com.example.model.CoachRewardOrGift
import com.example.model.CoachRewardType
import com.example.model.CoachSpecializationLink
import com.example.model.Course
import com.example.model.CourseDiscipline
import com.example.model.CourseEnrollmentRequest
import com.example.model.CourseEnrollmentRequestItem
import com.example.model.CourseListItem
import com.example.model.CourseQrTokenBlueprint
import com.example.model.CourseStatus
import com.example.model.Enrollment
import com.example.model.EnrollmentRequestAudit
import com.example.model.EnrollmentStatus
import com.example.model.FinancialSummary
import com.example.model.FinancialTransaction
import com.example.model.GeneralAttendanceStatus
import com.example.model.MessageAuditLog
import com.example.model.MessageRecipientRecord
import com.example.model.MessageRecipientType
import com.example.model.ConversationStatus
import com.example.model.DeleteDirectMessageRequest
import com.example.model.DirectConversation
import com.example.model.DirectMessage
import com.example.model.DirectMessageAuditLog
import com.example.model.EditDirectMessageRequest
import com.example.model.SendConversationReplyRequest
import com.example.model.SessionActor
import com.example.model.StartConversationRequest
import com.example.model.UserActivityRecord
import com.example.model.SaveAchievementRequest
import com.example.model.SaveStoryRequest
import com.example.model.MessageStatus
import com.example.model.MonthlyFinancePoint
import com.example.model.NotificationSection
import com.example.model.PaymentMethod
import com.example.model.QrTokenRecord
import com.example.model.QrTokenType
import com.example.model.ReceivableReferenceType
import com.example.model.RenewalType
import com.example.model.computeStandaloneReceivables
import com.example.model.ScheduleChangeLog
import com.example.model.ScheduleSessionItem
import com.example.model.SectionNotification
import com.example.model.SendMessageRequest
import com.example.model.Specialization
import com.example.model.StoryPublishMode
import com.example.model.StoryPublishingSettings
import com.example.model.AttendanceSettings
import com.example.model.Student
import kotlinx.coroutines.flow.map
import com.example.model.StudentListItem
import com.example.model.StudentNote
import com.example.model.StudentNoteAuditLog
import com.example.model.StudentProfileEditRequest
import com.example.model.StudentRegistrationRequest
import com.example.model.StudentRegistrationResult
import com.example.model.Subscription
import com.example.model.SubscriptionDuration
import com.example.model.SubscriptionRenewal
import com.example.model.SubscriptionStatus
import com.example.model.TimeFormatUtils
import com.example.model.TrainingGroup
import com.example.model.TransactionAuditLog
import com.example.model.TransactionStatus
import com.example.model.TransactionType
import com.example.model.User
import com.example.model.UserRole
import com.example.model.WeeklyScheduleSlot
import com.example.model.WeeklyScheduleSlotDraft
import com.example.model.generateOpaqueId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class StudentRegistrationValidationException(
  val errors: List<RegistrationValidationError>,
) : IllegalArgumentException("Student registration validation failed: ${errors.joinToString()}")

data class CenterSnapshot(
  val profile: Academy = SampleAcademyData.defaultProfile,
  val users: List<User> = emptyList(),
  val coaches: List<Coach> = emptyList(),
  val groups: List<TrainingGroup> = emptyList(),
  val enrollments: List<Enrollment> = emptyList(),
  val subscriptions: List<Subscription> = emptyList(),
  val renewals: List<SubscriptionRenewal> = emptyList(),
  val auditLogs: List<TransactionAuditLog> = emptyList(),
  val students: List<StudentListItem> = emptyList(),
  val courses: List<CourseListItem> = emptyList(),
  val discoverableCourses: List<CourseListItem> = emptyList(),
  val discoverableGroups: List<TrainingGroup> = emptyList(),
  val discoverableCoaches: List<Coach> = emptyList(),
  val schedule: List<ScheduleSessionItem> = emptyList(),
  val attendance: List<AttendanceRecord> = emptyList(),
  val academyAttendanceLogs: List<AcademyAttendanceLog> = emptyList(),
  val attendanceAuditLogs: List<AttendanceAuditLog> = emptyList(),
  val attendanceSettings: AttendanceSettings = AttendanceSettings(centerId = ""),
  val studentNotes: List<StudentNote> = emptyList(),
  val studentNoteAuditLogs: List<StudentNoteAuditLog> = emptyList(),
  val qrTokens: List<QrTokenRecord> = emptyList(),
  val academyQrPair: AcademyQrPair? = null,
  val transactions: List<FinancialTransaction> = emptyList(),
  val financialSummary: FinancialSummary = FinancialSummary(),
  val monthlyFinance: List<MonthlyFinancePoint> = SampleAcademyData.monthlyFinance,
  val messages: List<AcademyMessage> = emptyList(),
  val achievements: List<Achievement> = emptyList(),
  val stories: List<AcademyStory> = emptyList(),
  val storyPublishingSettings: StoryPublishingSettings = StoryPublishingSettings(),
  val storyViewCounts: Map<String, Int> = emptyMap(),
  val coachAssignmentHistory: List<CoachAssignmentHistory> = emptyList(),
  val enrollmentRequests: List<CourseEnrollmentRequestItem> = emptyList(),
  val enrollmentRequestAudits: List<EnrollmentRequestAudit> = emptyList(),
  val sectionNotifications: List<SectionNotification> = emptyList(),
  val specializations: List<Specialization> = emptyList(),
  val coachSpecializationLinks: List<CoachSpecializationLink> = emptyList(),
  val ageCategories: List<AgeCategory> = emptyList(),
  val weeklyScheduleSlots: List<WeeklyScheduleSlot> = emptyList(),
  val scheduleChangeLogs: List<ScheduleChangeLog> = emptyList(),
  val actualClassSessions: List<ActualClassSession> = emptyList(),
  val coachAgreements: List<CoachFinancialAgreement> = emptyList(),
  val coachAccruals: List<CoachAccrual> = emptyList(),
  val coachAdjustments: List<CoachFinancialAdjustment> = emptyList(),
  val coachPayouts: List<CoachPayout> = emptyList(),
  val coachRewards: List<CoachRewardOrGift> = emptyList(),
  val directConversations: List<DirectConversation> = emptyList(),
  val coachProfiles: List<CoachProfileDetails> = emptyList(),
  val coachDocuments: List<CoachDocument> = emptyList(),
  val coachEvaluations: List<CoachEvaluation> = emptyList(),
  val coachProfileAuditLogs: List<CoachProfileAuditLog> = emptyList(),
  val studentEditRequests: List<StudentProfileEditRequest> = emptyList(),
  val coachOwnFinance: CoachOwnFinanceSummary? = null,
)

interface AcademyRepository {
  suspend fun ensureSeeded(targetCenterId: String? = null)

  fun observeCenterSnapshot(
    centerId: String,
    activeStudentId: String,
    todayIso: String = SampleAcademyData.DEFAULT_TODAY_ISO,
    restrictToStudentId: String? = null,
    restrictToCoachId: String? = null,
    unauthenticated: Boolean = false,
  ): Flow<CenterSnapshot>

  suspend fun updateAcademyProfile(academy: Academy): Result<Unit>

  suspend fun isNationalIdTaken(
    centerId: String,
    nationalId: String,
    excludeStudentId: String = "",
  ): Boolean

  suspend fun registerStudent(
    request: StudentRegistrationRequest,
    referenceDateIso: String = RegistrationDateCalculator.todayIso(),
  ): Result<StudentRegistrationResult>

  suspend fun updateMemberComplete(
    actor: SessionActor,
    student: Student,
    courseId: String? = null,
    groupId: String? = null,
    newPassword: String? = null,
    mustChangePassword: Boolean? = null,
    clearPhoto: Boolean = false,
  ): Result<Unit>

  suspend fun updateFullStudent(
    actor: SessionActor,
    student: Student,
  ): Result<Unit>

  suspend fun addStudent(
    actor: SessionActor,
    centerId: String,
    nameText: String,
    age: Int,
    phone: String,
    courseId: String,
    discipline: CourseDiscipline,
  )

  suspend fun updateStudentProfile(
    actor: SessionActor,
    centerId: String,
    studentId: String,
    name: BilingualText,
    phone: String,
    age: Int,
    beltOrLevel: BilingualText,
  ): Result<Unit>

  suspend fun addCourse(
    centerId: String,
    titleText: String,
    coachText: String,
    discipline: CourseDiscipline,
    monthlyPrice: Int,
  )

  suspend fun saveCourseFull(
    centerId: String,
    existingCourseId: String? = null,
    title: BilingualText,
    discipline: CourseDiscipline,
    coachId: String?,
    level: BilingualText,
    scheduleSummary: BilingualText,
    capacity: Int,
    monthlyPrice: Int,
    description: BilingualText = BilingualText("", ""),
    imageUri: String? = null,
    durationMonths: Int = 1,
    ageGroup: BilingualText = BilingualText("جميع الأعمار", "Tüm Yaşlar"),
    status: CourseStatus = CourseStatus.ACTIVE,
    isPublishedForEnrollment: Boolean = true,
    allowWaitlist: Boolean = true,
    primaryGroupName: BilingualText? = null,
    primarySessionDayIndex: Int = 0,
    primarySessionTimeRange: String = "18:00 - 19:00",
    primarySessionHall: BilingualText = BilingualText("القاعة الرئيسية", "Ana Salon"),
    reasonForCoachChange: String = "",
    performedBy: String = "manager",
    canManageCourses: Boolean = true,
    specializationId: String? = null,
    inlineSpecializationName: String? = null,
    ageCategoryId: String? = null,
    inlineAgeCategoryName: String? = null,
    startDateIso: String = "",
    endDateIso: String = "",
    weeklySlotDrafts: List<WeeklyScheduleSlotDraft>? = null,
    requireQualifiedCoach: Boolean = false,
    clearImage: Boolean = false,
  ): Result<Course>

  suspend fun setCourseStatus(
    centerId: String,
    courseId: String,
    status: CourseStatus,
    isPublishedForEnrollment: Boolean,
    canManageCourses: Boolean = true,
  ): Result<Course>

  suspend fun assignCoachToTarget(
    centerId: String,
    targetType: CoachAssignmentTargetType,
    targetId: String,
    newCoachId: String,
    reason: String = "",
    performedBy: String = "manager",
    canManage: Boolean = true,
  ): Result<Unit>

  suspend fun submitEnrollmentRequest(
    centerId: String,
    studentId: String,
    courseId: String,
    groupId: String? = null,
    studentNote: String = "",
  ): Result<CourseEnrollmentRequest>

  suspend fun approveEnrollmentRequest(
    centerId: String,
    requestId: String,
    groupIdOverride: String? = null,
    adminNote: String = "",
    performedBy: String = "manager",
    canManage: Boolean = true,
    referenceDateIso: String = RegistrationDateCalculator.todayIso(),
  ): Result<CourseEnrollmentRequest>

  suspend fun rejectEnrollmentRequest(
    centerId: String,
    requestId: String,
    rejectionReason: String,
    adminNote: String = "",
    performedBy: String = "manager",
    canManage: Boolean = true,
  ): Result<CourseEnrollmentRequest>

  suspend fun waitlistEnrollmentRequest(
    centerId: String,
    requestId: String,
    adminNote: String = "",
    performedBy: String = "manager",
    canManage: Boolean = true,
  ): Result<CourseEnrollmentRequest>

  suspend fun cancelEnrollmentRequest(
    centerId: String,
    requestId: String,
    actingStudentId: String? = null,
    canManage: Boolean = false,
    reason: String = "",
    performedBy: String = "student",
  ): Result<CourseEnrollmentRequest>

  suspend fun markSectionNotificationRead(centerId: String, notificationId: String)

  suspend fun markAllSectionNotificationsRead(
    centerId: String,
    role: UserRole,
    recipientEntityId: String?,
  )

  suspend fun renewStudentSubscription(centerId: String, studentId: String)

  suspend fun updateAttendanceStatus(
    centerId: String,
    studentId: String,
    status: AttendanceStatus,
    dateIso: String = SampleAcademyData.DEFAULT_TODAY_ISO,
  )

  suspend fun markAllPresent(
    centerId: String,
    dateIso: String = SampleAcademyData.DEFAULT_TODAY_ISO,
  )

  suspend fun addTransaction(
    centerId: String,
    titleText: String,
    amount: Int,
    type: TransactionType,
    studentId: String? = null,
  )

  suspend fun enrollStudentInAdditionalCourse(
    centerId: String,
    studentId: String,
    courseId: String,
    groupId: String,
    durationMonths: Int,
    customPrice: Int,
    paidNow: Int,
    paymentMethod: PaymentMethod,
    startDateIso: String = RegistrationDateCalculator.todayIso(),
    notes: String = "",
    performedBy: String = "manager",
    referenceDateIso: String = RegistrationDateCalculator.todayIso(),
  ): Result<Subscription>

  suspend fun renewSubscriptionComplete(
    centerId: String,
    subscriptionId: String,
    renewalType: RenewalType,
    durationMonths: Int,
    customAmount: Int,
    startDateIso: String,
    paymentMethod: PaymentMethod?,
    reasonOrNotes: String,
    performedBy: String = "manager",
    referenceDateIso: String = RegistrationDateCalculator.todayIso(),
    paidNowAmount: Int? = null,
    allowOverpayment: Boolean = false,
  ): Result<Subscription>

  suspend fun recordStudentDebtOrCharge(
    centerId: String,
    studentId: String,
    referenceType: ReceivableReferenceType,
    courseId: String?,
    description: String,
    totalAmount: Int,
    paidNowAmount: Int = 0,
    allowOverpayment: Boolean = false,
    paymentMethod: PaymentMethod? = null,
    dateIso: String = RegistrationDateCalculator.todayIso(),
    reasonOrNotes: String = "",
    isLegacyDebt: Boolean = false,
    performedBy: String = "manager",
  ): Result<FinancialTransaction>

  suspend fun collectStandaloneDebtPayment(
    centerId: String,
    sourceTransactionId: String,
    amount: Int,
    paymentMethod: PaymentMethod,
    receiptDateIso: String = RegistrationDateCalculator.todayIso(),
    notes: String = "",
    performedBy: String = "manager",
  ): Result<FinancialTransaction>

  suspend fun collectSubscriptionPayment(
    centerId: String,
    subscriptionId: String,
    amount: Int,
    paymentMethod: PaymentMethod,
    receiptDateIso: String = RegistrationDateCalculator.todayIso(),
    notes: String = "",
    sourceTransactionId: String? = null,
    performedBy: String = "manager",
  ): Result<FinancialTransaction>

  suspend fun editFinancialTransaction(
    centerId: String,
    transactionId: String,
    newAmount: Int,
    newDateIso: String,
    newMethod: PaymentMethod?,
    newNotes: String,
    reason: String,
    performedBy: String = "manager",
  ): Result<FinancialTransaction>

  suspend fun voidFinancialTransaction(
    centerId: String,
    transactionId: String,
    reason: String,
    performedBy: String = "manager",
  ): Result<FinancialTransaction>

  suspend fun freezeSubscription(
    centerId: String,
    subscriptionId: String,
    startDateIso: String,
    endDateIso: String,
    reason: String,
    performedBy: String = "manager",
  ): Result<Subscription>

  suspend fun reactivateSubscription(
    centerId: String,
    subscriptionId: String,
    referenceDateIso: String = RegistrationDateCalculator.todayIso(),
    performedBy: String = "manager",
  ): Result<Subscription>

  suspend fun suspendSubscription(
    centerId: String,
    subscriptionId: String,
    reason: String,
    performedBy: String = "manager",
    referenceDateIso: String = RegistrationDateCalculator.todayIso(),
  ): Result<Subscription>

  suspend fun sendMessage(
    centerId: String,
    recipientText: String,
    bodyText: String,
  )

  suspend fun sendStructuredMessage(
    request: SendMessageRequest,
    actorDisplayNameAr: String = "إدارة الأكاديمية",
    actorDisplayNameTr: String = "Akademi Yönetimi",
    canSendMessages: Boolean = true,
  ): Result<AcademyMessage>

  suspend fun editMessage(
    centerId: String,
    messageId: String,
    newTitle: String,
    newBody: String,
    reason: String = "",
    performedBy: String = "manager",
    canSendMessages: Boolean = true,
  ): Result<AcademyMessage>

  suspend fun deleteMessage(
    centerId: String,
    messageId: String,
    reason: String = "",
    performedBy: String = "manager",
    canSendMessages: Boolean = true,
  ): Result<Unit>

  suspend fun markMessageAsRead(
    centerId: String,
    messageId: String,
    recipientType: MessageRecipientType,
    recipientId: String,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): Result<Boolean>

  fun observeDirectConversations(
    centerId: String,
    role: UserRole,
    entityId: String,
  ): Flow<List<DirectConversation>>

  fun observeDirectMessages(
    centerId: String,
    conversationId: String,
  ): Flow<List<DirectMessage>>

  suspend fun getConversationWithMessages(
    centerId: String,
    conversationId: String,
    role: UserRole,
    entityId: String,
  ): Result<DirectConversation>

  suspend fun startConversation(
    request: StartConversationRequest,
  ): Result<DirectConversation>

  suspend fun openOrCreateParticipantConversation(
    centerId: String,
    participantRole: UserRole,
    participantEntityId: String,
    actorRole: UserRole,
    actorUserId: String,
    canSendMessages: Boolean = true,
  ): Result<DirectConversation>

  suspend fun sendConversationReply(
    request: SendConversationReplyRequest,
  ): Result<DirectMessage>

  suspend fun updateConversationStatus(
    centerId: String,
    conversationId: String,
    newStatus: ConversationStatus,
    actorRole: UserRole,
    actorId: String,
  ): Result<DirectConversation>

  suspend fun markConversationAsRead(
    centerId: String,
    conversationId: String,
    readerRole: UserRole,
    readerEntityId: String,
  ): Result<Unit>

  suspend fun editDirectMessage(
    request: EditDirectMessageRequest,
  ): Result<DirectMessage>

  suspend fun softDeleteDirectMessage(
    request: DeleteDirectMessageRequest,
  ): Result<DirectMessage>

  suspend fun getDirectMessageAuditLogs(
    centerId: String,
    messageId: String,
    actorRole: UserRole,
  ): Result<List<DirectMessageAuditLog>>

  suspend fun recordUserActivity(
    centerId: String,
    userId: String,
    userRole: UserRole,
    timestampEpochMs: Long = System.currentTimeMillis(),
  )

  fun observeUserActivityByCenter(centerId: String): Flow<List<UserActivityRecord>>

  suspend fun saveStory(
    request: SaveStoryRequest,
    canManageContent: Boolean = true,
  ): Result<AcademyStory>

  suspend fun approveStory(
    centerId: String,
    storyId: String,
    canManageContent: Boolean = true,
  ): Result<AcademyStory>

  fun observeActiveStoriesAt(centerId: String, nowEpochMs: Long): Flow<List<AcademyStory>>

  fun isStoryValidAt(
    story: AcademyStory,
    nowEpochMs: Long = System.currentTimeMillis(),
    referenceDateIso: String = RegistrationDateCalculator.todayIso(),
  ): Boolean = story.isPubliclyVisible(referenceDateIso = referenceDateIso, nowEpochMs = nowEpochMs)

  fun observeStoryPublishingSettings(centerId: String): Flow<StoryPublishingSettings>

  suspend fun getStoryPublishingSettings(centerId: String): StoryPublishingSettings

  suspend fun updateStoryPublishingSettings(
    centerId: String,
    coachMode: StoryPublishMode,
    studentMode: StoryPublishMode,
    actorUserId: String,
    canManageContent: Boolean = true,
  ): Result<StoryPublishingSettings>

  fun observeViewedStoryIds(centerId: String, viewerUserId: String): Flow<Set<String>>

  fun observeStoryViewCounts(centerId: String): Flow<Map<String, Int>>

  suspend fun markStoryViewed(
    centerId: String,
    storyId: String,
    viewerUserId: String,
  ): Result<Unit>

  suspend fun getStoryViewCount(
    centerId: String,
    storyId: String,
    requesterUserId: String,
    canManageContent: Boolean,
  ): Result<Int>

  suspend fun getStoryViewers(
    centerId: String,
    storyId: String,
    requesterUserId: String,
    canManageContent: Boolean,
  ): Result<List<com.example.model.StoryViewerInfo>>

  suspend fun archiveStory(
    centerId: String,
    storyId: String,
    canManageContent: Boolean = true,
  ): Result<AcademyStory>

  suspend fun restoreStory(
    centerId: String,
    storyId: String,
    newExpiresAtDateIso: String? = null,
    referenceDateIso: String = RegistrationDateCalculator.todayIso(),
    canManageContent: Boolean = true,
  ): Result<AcademyStory>

  suspend fun deleteStory(
    centerId: String,
    storyId: String,
    canManageContent: Boolean = true,
    requesterUserId: String = "",
  ): Result<Unit>

  suspend fun saveAchievement(
    request: SaveAchievementRequest,
    canManageContent: Boolean = true,
  ): Result<Achievement>

  suspend fun setAchievementPublishStatus(
    centerId: String,
    achievementId: String,
    newStatus: AchievementPublishStatus,
    canManageContent: Boolean = true,
  ): Result<Achievement>

  suspend fun deleteAchievement(
    centerId: String,
    achievementId: String,
    canManageContent: Boolean = true,
  ): Result<Unit>

  suspend fun getOrEnsureAcademyQrPair(centerId: String): AcademyQrPair

  suspend fun regenerateAcademyQrToken(
    centerId: String,
    type: QrTokenType,
    performedBy: String = "manager",
  ): Result<AcademyQrPair>

  suspend fun prepareCourseQrToken(
    centerId: String,
    courseId: String,
    sessionId: String? = null,
    performedBy: String = "manager",
  ): Result<CourseQrTokenBlueprint>

  suspend fun checkInStudentWithQr(
    centerId: String,
    studentId: String,
    rawQrInput: String,
    nowEpochMs: Long = System.currentTimeMillis(),
    referenceDateIso: String = RegistrationDateCalculator.epochMsToIso(nowEpochMs),
  ): Result<AcademyAttendanceLog>

  suspend fun checkOutStudentWithQr(
    centerId: String,
    studentId: String,
    rawQrInput: String,
    nowEpochMs: Long = System.currentTimeMillis(),
    referenceDateIso: String = RegistrationDateCalculator.epochMsToIso(nowEpochMs),
  ): Result<AcademyAttendanceLog>

  suspend fun correctGeneralAttendance(
    centerId: String,
    attendanceId: String,
    newStatus: GeneralAttendanceStatus,
    newCheckInTime: String,
    newCheckOutTime: String?,
    reason: String,
    performedBy: String = "manager",
    canCorrect: Boolean = true,
    performedByRole: String = "MANAGER",
  ): Result<AcademyAttendanceLog>

  suspend fun correctCourseAttendance(
    centerId: String,
    recordId: String,
    newStatus: AttendanceStatus,
    newCheckInTime: String,
    reason: String,
    performedBy: String = "manager",
    canConfirm: Boolean = true,
    performedByRole: String = "MANAGER",
    gracePeriodElapsed: Boolean = true,
  ): Result<AttendanceRecord>

  suspend fun saveAttendanceSettings(
    settings: AttendanceSettings,
    canManage: Boolean,
    performedBy: String,
  ): Result<AttendanceSettings>

  suspend fun recordCourseAttendanceWithQr(
    centerId: String,
    studentId: String,
    rawQrInput: String,
  ): Result<AttendanceRecord>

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
  ): Result<StudentNote>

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
  ): Result<StudentNote>

  suspend fun getCoachProfileAuthorized(
    actor: SessionActor,
    centerId: String,
    coachId: String,
  ): Result<CoachProfileDetails>

  suspend fun saveCoachProfileDetails(
    actor: SessionActor,
    details: CoachProfileDetails,
    reason: String = "",
  ): Result<CoachProfileDetails>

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
  ): Result<CoachDocument>

  suspend fun deleteCoachDocument(
    actor: SessionActor,
    centerId: String,
    documentId: String,
    reason: String = "",
  ): Result<Unit>

  suspend fun addCoachEvaluation(
    actor: SessionActor,
    centerId: String,
    coachId: String,
    rating: Int,
    summary: String,
    strengths: String = "",
    improvements: String = "",
    evaluationDateIso: String = RegistrationDateCalculator.todayIso(),
  ): Result<CoachEvaluation>

  suspend fun updateStudentNoteVisibility(
    actor: SessionActor,
    centerId: String,
    noteId: String,
    visibleToStudent: Boolean,
  ): Result<StudentNote>

  suspend fun submitStudentProfileEditRequest(
    actor: SessionActor,
    request: StudentProfileEditRequest,
  ): Result<StudentProfileEditRequest>

  suspend fun reviewStudentProfileEditRequest(
    actor: SessionActor,
    centerId: String,
    requestId: String,
    approve: Boolean,
    reviewNote: String = "",
  ): Result<StudentProfileEditRequest>

  // Dynamic Specializations, Independent Age Categories, Weekly Schedule Slots & Actual Sessions
  suspend fun saveSpecialization(
    centerId: String,
    existingId: String? = null,
    name: BilingualText,
    legacyDiscipline: CourseDiscipline? = null,
    canManage: Boolean = true,
  ): Result<Specialization>

  suspend fun setSpecializationArchived(
    centerId: String,
    specializationId: String,
    archived: Boolean,
    canManage: Boolean = true,
  ): Result<Specialization>

  suspend fun saveAgeCategory(
    centerId: String,
    existingId: String? = null,
    name: BilingualText,
    minAge: Int? = null,
    maxAge: Int? = null,
    canManage: Boolean = true,
  ): Result<AgeCategory>

  suspend fun setAgeCategoryArchived(
    centerId: String,
    ageCategoryId: String,
    archived: Boolean,
    canManage: Boolean = true,
  ): Result<AgeCategory>

  suspend fun saveWeeklyScheduleSlot(
    centerId: String,
    courseId: String,
    existingSlotId: String? = null,
    groupId: String? = null,
    coachIdOverride: String? = null,
    dayIndex: Int,
    startMinuteOfDay: Int,
    endMinuteOfDay: Int,
    hall: BilingualText = BilingualText("القاعة الرئيسية", "Ana Salon"),
    reason: String = "",
    performedBy: String = "manager",
    canManage: Boolean = true,
  ): Result<WeeklyScheduleSlot>

  suspend fun deleteWeeklyScheduleSlot(
    centerId: String,
    slotId: String,
    reason: String = "",
    performedBy: String = "manager",
    canManage: Boolean = true,
  ): Result<Unit>

  suspend fun recordOrExecuteActualClassSession(
    centerId: String,
    courseId: String,
    groupId: String? = null,
    slotId: String? = null,
    coachIdOverride: String? = null,
    sessionDateIso: String,
    startMinuteOfDay: Int,
    endMinuteOfDay: Int,
    hall: BilingualText = BilingualText("القاعة الرئيسية", "Ana Salon"),
    markExecuted: Boolean = true,
    approvedForPay: Boolean = true,
    notes: String = "",
    performedBy: String = "manager",
    canManage: Boolean = true,
  ): Result<ActualClassSession>

  suspend fun markActualSessionExecuted(
    centerId: String,
    actualSessionId: String,
    approvedForPay: Boolean = true,
    notes: String = "",
    performedBy: String = "manager",
    canManage: Boolean = true,
  ): Result<ActualClassSession>

  suspend fun overrideSingleOccurrence(
    centerId: String,
    actualSessionId: String? = null,
    slotId: String? = null,
    originalDateIso: String? = null,
    newDateIso: String,
    newStartMinuteOfDay: Int,
    newEndMinuteOfDay: Int,
    newCoachId: String? = null,
    hall: BilingualText? = null,
    reason: String,
    performedBy: String = "manager",
    canManage: Boolean = true,
  ): Result<ActualClassSession>

  suspend fun cancelSingleOccurrence(
    centerId: String,
    actualSessionId: String? = null,
    slotId: String? = null,
    sessionDateIso: String? = null,
    reason: String,
    performedBy: String = "manager",
    canManage: Boolean = true,
  ): Result<ActualClassSession>

  // Coach Finance, Agreements, Accruals, Payouts, Rewards & Gifts
  suspend fun saveCoachAgreement(
    centerId: String,
    existingAgreementId: String? = null,
    coachId: String,
    paymentType: CoachPaymentType,
    monthlyFixedAmount: Int,
    percentageBps: Int,
    perSessionAmount: Int,
    eligibleCourseIds: List<String> = emptyList(),
    startDateIso: String,
    endDateIso: String = "",
    notes: String = "",
    canManageFinance: Boolean = true,
    editMode: CoachAgreementEditMode = CoachAgreementEditMode.KEEP_OLD_START_NEW_PERIOD,
    confirmRecalculate: Boolean = false,
    recalculatePeriodKey: String? = null,
  ): Result<CoachFinancialAgreement>

  suspend fun calculateCoachAccruals(
    centerId: String,
    periodKey: String,
    periodStartIso: String,
    periodEndIso: String,
    coachIdFilter: String? = null,
    canManageFinance: Boolean = true,
  ): Result<List<CoachAccrual>>

  suspend fun approveCoachAccrual(
    centerId: String,
    accrualId: String,
    canManageFinance: Boolean = true,
  ): Result<CoachAccrual>

  suspend fun lockCoachAccrual(
    centerId: String,
    accrualId: String,
    performedBy: String = "manager",
    canManageFinance: Boolean = true,
  ): Result<CoachAccrual>

  suspend fun addPostLockAdjustment(
    centerId: String,
    accrualId: String,
    deltaAmount: Int,
    reason: String,
    performedBy: String = "manager",
    canManageFinance: Boolean = true,
  ): Result<CoachAccrual>

  suspend fun recordCoachPayout(
    centerId: String,
    accrualId: String,
    amount: Int,
    paymentMethod: PaymentMethod = PaymentMethod.CASH,
    payoutDateIso: String,
    idempotencyKey: String = generateOpaqueId("ikey"),
    notes: String = "",
    performedBy: String = "manager",
    canManageFinance: Boolean = true,
  ): Result<CoachPayout>

  suspend fun saveCoachRewardOrGift(
    centerId: String,
    coachId: String,
    rewardType: CoachRewardType,
    title: String,
    description: String = "",
    estimatedValue: Int? = null,
    awardDateIso: String,
    reason: String = "",
    notes: String = "",
    markDeliveredNow: Boolean = false,
    recordedBy: String = "manager",
    canManageFinance: Boolean = true,
  ): Result<CoachRewardOrGift>

  suspend fun markCoachRewardDelivered(
    centerId: String,
    rewardId: String,
    deliveredDateIso: String = RegistrationDateCalculator.todayIso(),
    performedBy: String = "manager",
    canManageFinance: Boolean = true,
  ): Result<CoachRewardOrGift>

  suspend fun cancelAndDeleteCoachReward(
    centerId: String,
    rewardId: String,
    reason: String = "",
    canManageFinance: Boolean = true,
  ): Result<Unit>

  suspend fun resetDefaultCenter(actor: SessionActor)
}

private data class CoreRelationalBase(
  val profile: Academy,
  val users: List<User>,
  val coaches: List<Coach>,
  val students: List<Student>,
  val courses: List<Course>,
)

private data class CoreRelationalData(
  val profile: Academy,
  val users: List<User>,
  val coaches: List<Coach>,
  val students: List<Student>,
  val courses: List<Course>,
  val groups: List<TrainingGroup>,
)

private data class OperationsRelationalBase(
  val enrollments: List<Enrollment>,
  val scheduleSessions: List<com.example.model.ScheduleSession>,
  val attendance: List<AttendanceRecord>,
  val subscriptions: List<Subscription>,
  val transactions: List<FinancialTransaction>,
)

private data class OperationsRelationalData(
  val enrollments: List<Enrollment>,
  val scheduleSessions: List<com.example.model.ScheduleSession>,
  val attendance: List<AttendanceRecord>,
  val subscriptions: List<Subscription>,
  val transactions: List<FinancialTransaction>,
  val renewals: List<SubscriptionRenewal>,
  val auditLogs: List<TransactionAuditLog>,
)

private data class CommunityData(
  val messages: List<AcademyMessage>,
  val recipients: List<MessageRecipientRecord>,
  val auditLogs: List<MessageAuditLog>,
  val achievements: List<Achievement>,
  val stories: List<AcademyStory>,
  val directConversations: List<DirectConversation> = emptyList(),
  val storyPublishingSettings: StoryPublishingSettings = StoryPublishingSettings(),
  val storyViewCounts: Map<String, Int> = emptyMap(),
)

private data class AttendanceHubData(
  val generalLogs: List<AcademyAttendanceLog>,
  val auditLogs: List<AttendanceAuditLog>,
  val qrTokens: List<QrTokenRecord>,
  val qrPosterPair: Pair<String?, String?>,
  val settings: AttendanceSettings = AttendanceSettings(centerId = ""),
  val studentNotes: List<StudentNote> = emptyList(),
  val studentNoteAuditLogs: List<StudentNoteAuditLog> = emptyList(),
)

private data class EnrollmentHubData(
  val assignmentHistory: List<CoachAssignmentHistory>,
  val requests: List<CourseEnrollmentRequest>,
  val requestAudits: List<EnrollmentRequestAudit>,
  val notifications: List<SectionNotification>,
)

private data class CatalogScheduleData(
  val specializations: List<Specialization>,
  val coachSpecLinks: List<CoachSpecializationLink>,
  val ageCategories: List<AgeCategory>,
  val weeklySlots: List<WeeklyScheduleSlot>,
  val scheduleChangeLogs: List<ScheduleChangeLog>,
  val actualClassSessions: List<ActualClassSession>,
)

private data class CoachFinanceData(
  val agreements: List<CoachFinancialAgreement>,
  val accruals: List<CoachAccrual>,
  val adjustments: List<CoachFinancialAdjustment>,
  val payouts: List<CoachPayout>,
  val rewards: List<CoachRewardOrGift>,
)

private data class ProfileHubData(
  val profiles: List<CoachProfileDetails>,
  val documents: List<CoachDocument>,
  val evaluations: List<CoachEvaluation>,
  val auditLogs: List<CoachProfileAuditLog>,
  val editRequests: List<StudentProfileEditRequest>,
)

class OfflineFirstAcademyRepository(
  private val database: AcademyDatabase,
  private val qrPosterStorage: QrPosterStorage = InMemoryQrPosterStorage(),
  private val wallClockMs: () -> Long = { System.currentTimeMillis() },
  private val appFilesDir: java.io.File? = null,
) : AcademyRepository {

  private val coreDao = database.coreDao()
  private val opsDao = database.operationsDao()
  private val commDao = database.communityDao()
  private val attendanceDao = database.attendanceDao()
  private val coachDao = database.coachDao()
  private val requestDao = database.courseEnrollmentDao()
  private val catDao = database.catalogAndScheduleDao()
  private val cfDao = database.coachFinanceDao()
  private val messagingDao = database.messagingDao()
  private val coachProfileDao = database.coachProfileDao()
  private val ledgerOps = SubscriptionLedgerOperations(database, coreDao, opsDao)
  private val attendanceOps =
    AttendanceOperations(database, coreDao, opsDao, attendanceDao, qrPosterStorage)
  private val specSchedOps =
    SpecializationAndScheduleOperations(database, coreDao, opsDao, coachDao, catDao)
  private val coachFinanceOps =
    CoachFinanceOperations(database, coreDao, opsDao, coachDao, catDao, cfDao)
  private val courseCoachOps =
    CourseAndCoachOperations(database, coreDao, opsDao, coachDao, catDao, specSchedOps, coachFinanceOps)
  private val enrollmentRequestOps =
    EnrollmentRequestOperations(database, coreDao, opsDao, requestDao)
  private val messagingOps =
    MessagingOperations(database, coreDao, opsDao, commDao, messagingDao)
  private val contentOps =
    CommunityContentOperations(database, coreDao, commDao, wallClockMs, appFilesDir)
  private val profileOps =
    CoachAndStudentProfileOperations(
      database = database,
      coreDao = coreDao,
      coachDao = coachDao,
      attendanceDao = attendanceDao,
      profileDao = coachProfileDao,
      wallClockMs = wallClockMs,
      appFilesDir = appFilesDir,
    )

  override fun isStoryValidAt(
    story: AcademyStory,
    nowEpochMs: Long,
    referenceDateIso: String,
  ): Boolean = contentOps.isStoryCurrentlyValid(story, nowEpochMs, referenceDateIso)

  override suspend fun ensureSeeded(targetCenterId: String?) {
    database.ensureSeededIfEmpty()
    val academies = coreDao.getAllAcademies()
    val targetCenterIds =
      when {
        !targetCenterId.isNullOrBlank() && academies.any { it.centerId == targetCenterId } ->
          listOf(targetCenterId)
        academies.isNotEmpty() ->
          academies.map { it.centerId }
        else ->
          listOf(SampleAcademyData.DEFAULT_CENTER_ID)
      }
    targetCenterIds.forEach { cid ->
      attendanceOps.ensureAcademyQrTokens(cid)
      if (catDao.getSpecializations(cid).isEmpty()) {
        catDao.upsertSpecializations(SampleAcademyData.defaultSpecializations(cid).map { it.toEntity() })
      }
      if (catDao.getAgeCategories(cid).isEmpty()) {
        catDao.upsertAgeCategories(SampleAcademyData.defaultAgeCategories(cid).map { it.toEntity() })
      }
      val existingCoaches = coachDao.getCoaches(cid)
      val specs = catDao.getSpecializations(cid)
      existingCoaches.forEach { c ->
        if (catDao.getLinksForCoach(cid, c.coachId).isEmpty()) {
          val matching = specs.firstOrNull { it.legacyDiscipline == c.specialty }
          if (matching != null) {
            catDao.upsertCoachSpecializations(
              listOf(
                com.example.data.local.CoachSpecializationEntity(
                  centerId = cid,
                  coachId = c.coachId,
                  specializationId = matching.specializationId,
                  createdAtEpochMs = System.currentTimeMillis(),
                ),
              ),
            )
          }
        }
      }
    }
  }

  private fun requireManagerActor(
    actor: SessionActor,
    targetCenterId: String,
  ): Result<Unit> {
    if (actor.userId.isBlank() || actor.role != UserRole.MANAGER) {
      return Result.failure(
        com.example.model.ProfileOperationException(
          com.example.model.ProfileErrorCode.PERMISSION_DENIED,
        ),
      )
    }
    if (actor.centerId.isBlank() || actor.centerId != targetCenterId) {
      return Result.failure(
        com.example.model.ProfileOperationException(
          com.example.model.ProfileErrorCode.CROSS_CENTER_DENIED,
        ),
      )
    }
    return Result.success(Unit)
  }

  private fun redactCoachForStudent(coach: Coach): Coach =
    coach.copy(
      phone = "",
      email = null,
      nationalId = null,
      notes = "",
    )

  override fun observeCenterSnapshot(
    centerId: String,
    activeStudentId: String,
    todayIso: String,
    restrictToStudentId: String?,
    restrictToCoachId: String?,
    unauthenticated: Boolean,
  ): Flow<CenterSnapshot> {
    if (unauthenticated) {
      return coreDao.observeAcademy(centerId).map { academy ->
        CenterSnapshot(
          profile = academy?.toDomain() ?: SampleAcademyData.defaultProfile,
        )
      }
    }
    val coreFlow =
      combine(
        combine(
          coreDao.observeAcademy(centerId),
          coreDao.observeUsers(centerId),
          coreDao.observeCoaches(centerId),
          coreDao.observeStudents(centerId),
          coreDao.observeCourses(centerId),
        ) { academy, users, coaches, students, courses ->
          val domainUsers = users.map { it.toDomain() }
          val userById = domainUsers.associateBy { it.userId }
          CoreRelationalBase(
            profile = academy?.toDomain() ?: SampleAcademyData.defaultProfile,
            users = domainUsers,
            coaches = coaches.map { it.toDomain(it.userId?.let { uid -> userById[uid] }) },
            students = students.map { it.toDomain() },
            courses = courses.map { it.toDomain() },
          )
        },
        coreDao.observeTrainingGroups(centerId),
      ) { base, groups ->
        CoreRelationalData(
          profile = base.profile,
          users = base.users,
          coaches = base.coaches,
          students = base.students,
          courses = base.courses,
          groups = groups.map { it.toDomain() },
        )
      }

    val opsFlow =
      combine(
        combine(
          opsDao.observeEnrollments(centerId),
          opsDao.observeScheduleSessions(centerId),
          opsDao.observeAttendanceForDate(centerId, todayIso),
          opsDao.observeSubscriptions(centerId),
          opsDao.observeTransactions(centerId),
        ) { enrollments, sessions, attendance, subscriptions, transactions ->
          OperationsRelationalBase(
            enrollments = enrollments.map { it.toDomain() },
            scheduleSessions = sessions.map { it.toDomain() },
            attendance = attendance.map { it.toDomain() },
            subscriptions = subscriptions.map { it.toDomain() },
            transactions = transactions.map { it.toDomain() },
          )
        },
        opsDao.observeRenewals(centerId),
        opsDao.observeAuditLogs(centerId),
      ) { base, renewals, auditLogs ->
        OperationsRelationalData(
          enrollments = base.enrollments,
          scheduleSessions = base.scheduleSessions,
          attendance = base.attendance,
          subscriptions = base.subscriptions,
          transactions = base.transactions,
          renewals = renewals.map { it.toDomain() },
          auditLogs = auditLogs.map { it.toDomain() },
        )
      }

    val commFlow =
      combine(
        commDao.observeMessages(centerId),
        messagingDao.observeRecipientsByCenter(centerId),
        messagingDao.observeAuditLogsByCenter(centerId),
        commDao.observeAchievements(centerId),
        commDao.observeStories(centerId),
      ) { messages, recipients, msgAudits, achievements, stories ->
        CommunityData(
          messages = messages.map { it.toDomain() },
          recipients = recipients.map { it.toDomain() },
          auditLogs = msgAudits.map { it.toDomain() },
          achievements = achievements.map { it.toDomain() },
          stories = stories.map { it.toDomain() },
        )
      }.combine(messagingDao.observeDirectConversations(centerId)) { commBase, directConvs ->
        commBase.copy(directConversations = directConvs.map { it.toDomain() })
      }.combine(commDao.observeStoryPublishingSettings(centerId)) { commBase, settingsEntity ->
        commBase.copy(
          storyPublishingSettings =
            settingsEntity?.toDomain() ?: StoryPublishingSettings(centerId = centerId),
        )
      }.combine(commDao.observeStoryViewCounts(centerId)) { commBase, countRows ->
        commBase.copy(
          storyViewCounts = countRows.associate { it.storyId to it.viewCount },
        )
      }

    val attendanceHubFlow =
      combine(
        attendanceDao.observeAcademyAttendanceLogs(centerId),
        attendanceDao.observeAttendanceAuditLogs(centerId),
        attendanceDao.observeQrTokens(centerId),
        qrPosterStorage.observeQrPosterPair(centerId),
      ) { generalLogs, auditLogs, qrTokens, qrPosterPair ->
        AttendanceHubData(
          generalLogs = generalLogs.map { it.toDomain() },
          auditLogs = auditLogs.map { it.toDomain() },
          qrTokens = qrTokens.map { it.toDomain() },
          qrPosterPair = qrPosterPair,
          settings = AttendanceSettings(centerId = centerId),
        )
      }.combine(attendanceDao.observeAttendanceSettings(centerId)) { hub, settingsEntity ->
        hub.copy(settings = settingsEntity?.toDomain() ?: AttendanceSettings(centerId = centerId))
      }.combine(attendanceDao.observeAllStudentNotes(centerId)) { hub, noteEntities ->
        hub.copy(studentNotes = noteEntities.map { it.toDomain() })
      }.combine(attendanceDao.observeAllStudentNoteAuditLogs(centerId)) { hub, noteAudits ->
        hub.copy(studentNoteAuditLogs = noteAudits.map { it.toDomain() })
      }

    val enrollmentHubFlow =
      combine(
        coachDao.observeAssignmentHistory(centerId),
        requestDao.observeRequestsByCenter(centerId),
        requestDao.observeRequestAudits(centerId),
        requestDao.observeSectionNotifications(centerId, NotificationSection.ENROLLMENT_REQUESTS),
      ) { history, reqs, audits, notifications ->
        EnrollmentHubData(
          assignmentHistory = history.map { it.toDomain() },
          requests = reqs.map { it.toDomain() },
          requestAudits = audits.map { it.toDomain() },
          notifications = notifications.map { it.toDomain() },
        )
      }

    val catalogScheduleFlow =
      combine(
        combine(
          catDao.observeSpecializations(centerId),
          catDao.observeCoachSpecializations(centerId),
          catDao.observeAgeCategories(centerId),
          catDao.observeWeeklyScheduleSlots(centerId),
          catDao.observeScheduleChangeLogs(centerId),
        ) { specs, links, ageCats, weeklySlots, logs ->
          CatalogScheduleData(
            specializations = specs.map { it.toDomain() },
            coachSpecLinks = links.map { it.toDomain() },
            ageCategories = ageCats.map { it.toDomain() },
            weeklySlots =
              weeklySlots.map { it.toDomain() }.sortedWith(
                compareBy({ AcademyWeekdayOrder.sortRank(it.dayIndex) }, { it.startMinuteOfDay }),
              ),
            scheduleChangeLogs = logs.map { it.toDomain() },
            actualClassSessions = emptyList(),
          )
        },
        catDao.observeActualClassSessions(centerId),
      ) { base, actualSessions ->
        base.copy(actualClassSessions = actualSessions.map { it.toDomain() })
      }

    val coachFinanceFlow =
      combine(
        cfDao.observeAgreements(centerId),
        cfDao.observeAccruals(centerId),
        cfDao.observeAdjustments(centerId),
        cfDao.observePayouts(centerId),
        cfDao.observeRewards(centerId),
      ) { agreements, accruals, adjustments, payouts, rewards ->
        CoachFinanceData(
          agreements = agreements.map { it.toDomain() },
          accruals = accruals.map { it.toDomain() },
          adjustments = adjustments.map { it.toDomain() },
          payouts = payouts.map { it.toDomain() },
          rewards = rewards.map { it.toDomain() },
        )
      }

    val profileHubFlow =
      combine(
        coachProfileDao.observeCoachProfiles(centerId),
        coachProfileDao.observeCoachDocuments(centerId),
        coachProfileDao.observeCoachEvaluations(centerId),
        coachProfileDao.observeCoachAuditLogs(centerId),
        coachProfileDao.observeStudentEditRequests(centerId),
      ) { profiles, docs, evals, audits, editReqs ->
        ProfileHubData(
          profiles = profiles.map { it.toDomain() },
          documents = docs.map { it.toDomain() },
          evaluations = evals.map { it.toDomain() },
          auditLogs = audits.map { it.toDomain() },
          editRequests = editReqs.map { it.toDomain() },
        )
      }

    val secondaryHubFlow =
      combine(attendanceHubFlow, enrollmentHubFlow, catalogScheduleFlow, coachFinanceFlow, profileHubFlow) {
        attHub,
        enrHub,
        catSched,
        cfData,
        profHub ->
        listOf(attHub, enrHub, catSched, cfData, profHub)
      }

    return combine(coreFlow, opsFlow, commFlow, secondaryHubFlow) {
      coreRaw,
      ops,
      comm,
      secList ->
      val attHub = secList[0] as AttendanceHubData
      val enrHub = secList[1] as EnrollmentHubData
      val catSched = secList[2] as CatalogScheduleData
      val cfData = secList[3] as CoachFinanceData
      val profHub = secList[4] as ProfileHubData

      val specById = catSched.specializations.associateBy { it.specializationId }
      val ageCatById = catSched.ageCategories.associateBy { it.ageCategoryId }
      val specIdsByCoach = catSched.coachSpecLinks.groupBy({ it.coachId }, { it.specializationId })
      val core =
        coreRaw.copy(
          coaches =
            coreRaw.coaches.map { c ->
              val ids = specIdsByCoach[c.coachId].orEmpty()
              c.copy(
                specializationIds = ids,
                specializations = ids.mapNotNull { specById[it] },
              )
            },
          courses =
            coreRaw.courses.map { course ->
              course.copy(
                specialization = course.specializationId?.let { specById[it] },
                ageCategory = course.ageCategoryId?.let { ageCatById[it] },
              )
            },
        )
      val scopedStudentId = restrictToStudentId?.takeIf { it.isNotBlank() }
      val scopedCoachId =
        if (scopedStudentId == null) restrictToCoachId?.takeIf { it.isNotBlank() } else null

      val effectiveRefIso =
        if (todayIso != SampleAcademyData.DEFAULT_TODAY_ISO) todayIso
        else RegistrationDateCalculator.todayIso()

      val resolvedSubscriptions =
        ops.subscriptions.map { sub ->
          if (
            sub.status == SubscriptionStatus.FROZEN ||
              sub.status == SubscriptionStatus.SUSPENDED
          ) {
            sub
          } else if (sub.endDateIso.isNotBlank()) {
            val signedDays =
              RegistrationDateCalculator.calculateDaysBetweenSigned(effectiveRefIso, sub.endDateIso)
            val computedDays =
              when {
                signedDays <= 0 -> 0
                sub.startDateIso == effectiveRefIso && sub.daysRemaining in 6 until signedDays ->
                  sub.daysRemaining
                else -> signedDays
              }
            val computedStatus =
              when {
                computedDays <= 0 -> SubscriptionStatus.EXPIRED
                computedDays <= 5 -> SubscriptionStatus.EXPIRING_SOON
                else -> SubscriptionStatus.ACTIVE
              }
            sub.copy(daysRemaining = computedDays, status = computedStatus)
          } else {
            val resolvedDays = sub.daysRemaining.coerceAtLeast(0)
            val resolvedStatus =
              when {
                resolvedDays <= 0 -> SubscriptionStatus.EXPIRED
                resolvedDays <= 5 -> SubscriptionStatus.EXPIRING_SOON
                else -> SubscriptionStatus.ACTIVE
              }
            sub.copy(daysRemaining = resolvedDays, status = resolvedStatus)
          }
        }

      // Compute coach assignment scope when logged in as COACH
      val coachOwnedCourseIds: Set<String> =
        if (scopedCoachId == null) {
          emptySet()
        } else {
          (core.courses.filter { it.coachId == scopedCoachId }.map { it.courseId } +
              core.groups.filter { it.coachId == scopedCoachId }.map { it.courseId } +
              ops.scheduleSessions.filter { it.coachId == scopedCoachId }.map { it.courseId })
            .toSet()
        }
      val coachOwnedGroupIds: Set<String> =
        if (scopedCoachId == null) {
          emptySet()
        } else {
          (core.groups
                .filter { it.coachId == scopedCoachId || it.courseId in coachOwnedCourseIds }
                .map { it.groupId } +
              ops.scheduleSessions
                .filter { it.coachId == scopedCoachId }
                .map { it.groupId })
            .toSet()
        }
      val coachVisibleEnrollments =
        if (scopedCoachId == null) emptyList()
        else {
          ops.enrollments.filter {
            it.courseId in coachOwnedCourseIds || it.groupId in coachOwnedGroupIds
          }
        }
      val coachOwnedStudentIds: Set<String> =
        if (scopedCoachId == null) {
          emptySet()
        } else {
          (coachVisibleEnrollments.map { it.studentId } +
              core.students.filter { it.primaryCoachId == scopedCoachId }.map { it.studentId })
            .toSet()
        }

      val visibleEnrollments =
        when {
          scopedStudentId != null -> ops.enrollments.filter { it.studentId == scopedStudentId }
          scopedCoachId != null -> coachVisibleEnrollments
          else -> ops.enrollments
        }

      // Strict repository-level financial stripping for COACH role
      val visibleSubscriptions =
        when {
          scopedStudentId != null -> resolvedSubscriptions.filter { it.studentId == scopedStudentId }
          scopedCoachId != null -> emptyList()
          else -> resolvedSubscriptions
        }

      val visibleSubscriptionIds = visibleSubscriptions.map { it.subscriptionId }.toSet()

      val visibleRenewals =
        when {
          scopedStudentId != null -> ops.renewals.filter { it.studentId == scopedStudentId }
          scopedCoachId != null -> emptyList()
          else -> ops.renewals
        }

      val visibleAuditLogs =
        when {
          scopedStudentId != null ->
            ops.auditLogs.filter { it.subscriptionId in visibleSubscriptionIds }
          scopedCoachId != null -> emptyList()
          else -> ops.auditLogs
        }

      val visibleStudentsRaw =
        when {
          scopedStudentId != null -> core.students.filter { it.studentId == scopedStudentId }
          scopedCoachId != null ->
            core.students
              .filter { it.studentId in coachOwnedStudentIds }
              .map { stu ->
                // Strip sensitive identity/address PII from coach view at Repository boundary
                stu.copy(
                  nationalId = null,
                  motherName = "",
                  streetAddress = "",
                  guardianPhone = null,
                )
              }
          else -> core.students
        }

      val visibleUsers =
        when {
          scopedStudentId != null -> core.users.filter { it.linkedEntityId == scopedStudentId }
          scopedCoachId != null -> core.users.filter { it.linkedEntityId == scopedCoachId }
          else -> core.users
        }

      val scopedCourseIds =
        when {
          scopedStudentId != null ->
            (visibleEnrollments.map { it.courseId } + visibleSubscriptions.map { it.courseId })
              .toSet()
          scopedCoachId != null -> coachOwnedCourseIds
          else -> core.courses.map { it.courseId }.toSet()
        }
      val scopedGroupIds =
        when {
          scopedStudentId != null -> visibleEnrollments.map { it.groupId }.toSet()
          scopedCoachId != null -> coachOwnedGroupIds
          else -> core.groups.map { it.groupId }.toSet()
        }

      val visibleCourses =
        if (scopedStudentId == null && scopedCoachId == null) core.courses
        else core.courses.filter { it.courseId in scopedCourseIds }

      val visibleGroups =
        if (scopedStudentId == null && scopedCoachId == null) core.groups
        else core.groups.filter { it.groupId in scopedGroupIds }

      val visibleCoaches =
        when {
          scopedStudentId != null -> {
            val allowedCoachIds =
              (visibleStudentsRaw.mapNotNull { it.primaryCoachId } +
                  visibleCourses.map { it.coachId } +
                  visibleGroups.map { it.coachId })
                .toSet()
            core.coaches
              .filter { it.coachId in allowedCoachIds }
              .map { redactCoachForStudent(it) }
          }
          scopedCoachId != null -> core.coaches.filter { it.coachId == scopedCoachId }
          else -> core.coaches
        }

      val courseById = visibleCourses.associateBy { it.courseId }
      val groupById = visibleGroups.associateBy { it.groupId }
      val coachById = visibleCoaches.associateBy { it.coachId }
      val userById = visibleUsers.associateBy { it.userId }

      val activeEnrollments = visibleEnrollments.filter { it.status == EnrollmentStatus.ACTIVE }
      val allActiveEnrollments = ops.enrollments.filter { it.status == EnrollmentStatus.ACTIVE }
      val enrolledCountByCourse = allActiveEnrollments.groupingBy { it.courseId }.eachCount()
      val enrolledCountByGroup = allActiveEnrollments.groupingBy { it.groupId }.eachCount()
      val activeStudentCourseIds =
        if (scopedStudentId == null) {
          activeEnrollments.filter { it.studentId == activeStudentId }.map { it.courseId }.toSet()
        } else {
          scopedCourseIds
        }

      val studentItems =
        visibleStudentsRaw.map { student ->
          val stuEnrollments =
            visibleEnrollments
              .filter { it.studentId == student.studentId }
              .sortedByDescending { it.enrolledAtEpochMs }
          val stuSubscriptions =
            visibleSubscriptions
              .filter { it.studentId == student.studentId }
              .sortedByDescending { it.endDateEpochMs }
          val stuCourses =
            (stuEnrollments.mapNotNull { courseById[it.courseId] } +
                stuSubscriptions.mapNotNull { courseById[it.courseId] })
              .distinctBy { it.courseId }
          val stuGroups =
            stuEnrollments.mapNotNull { groupById[it.groupId] }.distinctBy { it.groupId }
          val primaryEnrollment =
            stuEnrollments.firstOrNull { it.status == EnrollmentStatus.ACTIVE }
              ?: stuEnrollments.firstOrNull()
          val latestSub = stuSubscriptions.firstOrNull()
          val primaryCourse =
            courseById[primaryEnrollment?.courseId] ?: courseById[latestSub?.courseId]
          val primaryGroup = groupById[primaryEnrollment?.groupId]
          val primaryCoach =
            coachById[student.primaryCoachId]
              ?: coachById[primaryGroup?.coachId]
              ?: coachById[primaryCourse?.coachId]
          StudentListItem(
            student = student,
            primaryCourse = primaryCourse,
            primaryGroup = primaryGroup,
            primaryCoach = primaryCoach,
            primaryEnrollment = primaryEnrollment,
            latestSubscription = latestSub,
            accountUser = if (scopedCoachId == null) student.userId?.let { userById[it] } else null,
            enrollments = stuEnrollments,
            subscriptions = stuSubscriptions,
            courses = stuCourses,
            groups = stuGroups,
          )
        }

      val allCoachesById = core.coaches.associateBy { it.coachId }
      val allCoursesById = core.courses.associateBy { it.courseId }
      val allGroupsById = core.groups.associateBy { it.groupId }
      val allStudentsById = core.students.associateBy { it.studentId }

      val courseItems =
        visibleCourses.map { course ->
          val rawCoach = allCoachesById[course.coachId]
          CourseListItem(
            course = course,
            coach =
              if (scopedStudentId != null) rawCoach?.let { redactCoachForStudent(it) }
              else rawCoach,
            activeEnrolledCount = enrolledCountByCourse[course.courseId] ?: 0,
          )
        }

      // Public Student Catalog: ACTIVE & published courses only, zero student PII / financial leaks
      val discoverableCoursesList =
        if (scopedCoachId != null) {
          emptyList()
        } else {
          core.courses
            .filter { it.status == CourseStatus.ACTIVE && it.isPublishedForEnrollment }
            .map { course ->
              CourseListItem(
                course = course,
                coach =
                  allCoachesById[course.coachId]?.let { c ->
                    Coach(
                      coachId = c.coachId,
                      centerId = c.centerId,
                      name = c.name,
                      specialty = c.specialty,
                      phone = "",
                      photoUri = c.photoUri,
                      status = c.status,
                    )
                  },
                activeEnrolledCount = enrolledCountByCourse[course.courseId] ?: 0,
              )
            }
        }
      val discoverableCourseIds = discoverableCoursesList.map { it.id }.toSet()
      val discoverableGroupsList =
        if (scopedCoachId != null) emptyList()
        else core.groups.filter { it.courseId in discoverableCourseIds }
      val discoverableCoachesList =
        discoverableCoursesList.mapNotNull { it.coach }.distinctBy { it.coachId }

      val visibleScheduleSessions =
        when {
          scopedStudentId != null ->
            ops.scheduleSessions.filter { session ->
              session.groupId in scopedGroupIds ||
                (scopedGroupIds.isEmpty() && session.courseId in scopedCourseIds)
            }
          scopedCoachId != null ->
            ops.scheduleSessions.filter { session ->
              session.coachId == scopedCoachId || session.courseId in coachOwnedCourseIds
            }
          else -> ops.scheduleSessions
        }

      val scheduleItems =
        visibleScheduleSessions.map { session ->
          val rawCoach = allCoachesById[session.coachId]
          ScheduleSessionItem(
            session = session,
            course = courseById[session.courseId],
            coach =
              if (scopedStudentId != null) rawCoach?.let { redactCoachForStudent(it) }
              else rawCoach,
            enrolledCount = enrolledCountByCourse[session.courseId] ?: 0,
            isActiveStudentEnrolled = session.courseId in activeStudentCourseIds,
          )
        }

      val visibleAttendance =
        when {
          scopedStudentId != null -> ops.attendance.filter { it.studentId == scopedStudentId }
          scopedCoachId != null ->
            ops.attendance.filter { it.courseId in coachOwnedCourseIds }
          else -> ops.attendance
        }

      val visibleTransactions =
        when {
          scopedStudentId != null -> ops.transactions.filter { it.studentId == scopedStudentId }
          scopedCoachId != null -> emptyList()
          else -> ops.transactions
        }

      val computedFinancialSummary =
        if (scopedCoachId != null) {
          FinancialSummary()
        } else {
          val receivedIncomeTxs =
            visibleTransactions
              .filter { it.type == TransactionType.INCOME && it.status == TransactionStatus.RECEIVED }
          val actualIncome = receivedIncomeTxs.sumOf { it.amount }
          val courseIncome =
            receivedIncomeTxs.filter { !it.courseId.isNullOrBlank() }.sumOf { it.amount }
          val generalIncome =
            receivedIncomeTxs.filter { it.courseId.isNullOrBlank() }.sumOf { it.amount }
          val actualExpenses =
            visibleTransactions
              .filter { it.type == TransactionType.EXPENSE && it.status != TransactionStatus.VOIDED }
              .sumOf { it.amount }
          val standaloneReceivables = computeStandaloneReceivables(visibleTransactions)
          val courseReceivables =
            visibleSubscriptions.sumOf { it.remainingAmount.coerceAtLeast(0) } +
              standaloneReceivables
                .filter { !it.transaction.courseId.isNullOrBlank() }
                .sumOf { it.remainingAmount }
          val generalReceivables =
            standaloneReceivables
              .filter { it.transaction.courseId.isNullOrBlank() }
              .sumOf { it.remainingAmount }
          val outstandingReceivables = courseReceivables + generalReceivables
          FinancialSummary(
            actualIncome = actualIncome,
            actualExpenses = actualExpenses,
            netCashBalance = actualIncome - actualExpenses,
            outstandingReceivables = outstandingReceivables,
            courseIncome = courseIncome,
            generalIncome = generalIncome,
            courseReceivables = courseReceivables,
            generalReceivables = generalReceivables,
          )
        }

      val computedMonthlyFinance =
        if (scopedCoachId != null) emptyList() else buildMonthlyCashflow(visibleTransactions)

      val isManagerViewSnapshot = scopedStudentId == null && scopedCoachId == null
      val visibleAchievements =
        if (isManagerViewSnapshot) comm.achievements
        else comm.achievements.filter { it.isPubliclyVisible }

      val visibleStories =
        if (isManagerViewSnapshot) comm.stories
        else comm.stories.filter { it.isPubliclyVisible(effectiveRefIso) }

      val recipientsByMessageId = comm.recipients.groupBy { it.messageId }
      val auditLogsByMessageId = comm.auditLogs.groupBy { it.messageId }

      val visibleMessages =
        when {
          scopedStudentId != null -> {
            comm.messages.mapNotNull { msg ->
              if (msg.status == MessageStatus.DELETED) return@mapNotNull null
              val recs = recipientsByMessageId[msg.id].orEmpty()
              val myRec =
                recs.firstOrNull {
                  it.recipientType == MessageRecipientType.STUDENT &&
                    it.recipientId == scopedStudentId
                }
              val isLegacyGlobalAnnouncement = msg.isAnnouncement && msg.recipientCount == 0
              if (myRec == null && !isLegacyGlobalAnnouncement) return@mapNotNull null
              val isReadForUser = myRec?.isRead ?: false
              msg.copy(
                unread = !isReadForUser,
                currentUserIsRead = isReadForUser,
                currentUserReadAtEpochMs = myRec?.readAtEpochMs,
                recipients = emptyList(),
                auditLogs = emptyList(),
              )
            }
          }
          scopedCoachId != null -> {
            comm.messages.mapNotNull { msg ->
              if (msg.status == MessageStatus.DELETED) return@mapNotNull null
              val recs = recipientsByMessageId[msg.id].orEmpty()
              val myRec =
                recs.firstOrNull {
                  it.recipientType == MessageRecipientType.COACH &&
                    it.recipientId == scopedCoachId
                }
              val isLegacyGlobalAnnouncement = msg.isAnnouncement && msg.recipientCount == 0
              if (myRec == null && !isLegacyGlobalAnnouncement) return@mapNotNull null
              val isReadForUser = myRec?.isRead ?: false
              msg.copy(
                unread = !isReadForUser,
                currentUserIsRead = isReadForUser,
                currentUserReadAtEpochMs = myRec?.readAtEpochMs,
                recipients = emptyList(),
                auditLogs = emptyList(),
              )
            }
          }
          else -> {
            comm.messages.map { msg ->
              val recs = recipientsByMessageId[msg.id].orEmpty()
              val logs = auditLogsByMessageId[msg.id].orEmpty()
              val totalCount = maxOf(msg.recipientCount, recs.size)
              val readCnt = recs.count { it.isRead }
              msg.copy(
                recipientCount = totalCount,
                readCount = readCnt,
                unread = if (totalCount > 0) readCnt < totalCount else msg.unread,
                recipients = recs,
                auditLogs = logs,
                currentUserIsRead = true,
              )
            }
          }
        }

      val visibleGeneralLogs =
        when {
          scopedStudentId != null -> attHub.generalLogs.filter { it.studentId == scopedStudentId }
          scopedCoachId != null ->
            attHub.generalLogs.filter { it.studentId in coachOwnedStudentIds }
          else -> attHub.generalLogs
        }

      val visibleAttendanceAuditLogs =
        if (scopedStudentId == null && scopedCoachId == null) attHub.auditLogs
        else if (scopedStudentId != null) attHub.auditLogs.filter { it.studentId == scopedStudentId }
        else emptyList()

      val visibleQrTokens =
        if (scopedStudentId == null && scopedCoachId == null) attHub.qrTokens
        else emptyList()

      val resolvedQrPair =
        if (scopedStudentId == null && scopedCoachId == null) {
          val activeIn =
            attHub.qrTokens.firstOrNull {
              it.tokenType == QrTokenType.ACADEMY_CHECK_IN &&
                it.status == com.example.model.QrTokenStatus.ACTIVE
            }
          val activeOut =
            attHub.qrTokens.firstOrNull {
              it.tokenType == QrTokenType.ACADEMY_CHECK_OUT &&
                it.status == com.example.model.QrTokenStatus.ACTIVE
            }
          val inPayload = attHub.qrPosterPair.first
          val outPayload = attHub.qrPosterPair.second
          if (activeIn != null && activeOut != null && inPayload != null && outPayload != null) {
            AcademyQrPair(
              centerId = centerId,
              checkInTokenId = activeIn.tokenId,
              checkInPayload = inPayload,
              checkInIssuedAtEpochMs = activeIn.issuedAtEpochMs,
              checkOutTokenId = activeOut.tokenId,
              checkOutPayload = outPayload,
              checkOutIssuedAtEpochMs = activeOut.issuedAtEpochMs,
            )
          } else {
            null
          }
        } else {
          null
        }

      val subsById = resolvedSubscriptions.associateBy { it.subscriptionId }
      val visibleRequestsRaw =
        when {
          scopedCoachId != null -> emptyList()
          scopedStudentId != null -> enrHub.requests.filter { it.studentId == scopedStudentId }
          else -> enrHub.requests
        }
      val requestItems =
        visibleRequestsRaw.map { req ->
          val course = allCoursesById[req.courseId]
          val group = req.groupId?.let { allGroupsById[it] }
          val coach =
            course?.coachId?.let { cid ->
              allCoachesById[cid]?.let { c ->
                if (scopedStudentId != null) {
                  Coach(
                    coachId = c.coachId,
                    centerId = c.centerId,
                    name = c.name,
                    specialty = c.specialty,
                    phone = "",
                    photoUri = c.photoUri,
                    status = c.status,
                  )
                } else {
                  c
                }
              }
            }
          val stu =
            if (scopedStudentId != null) visibleStudentsRaw.firstOrNull()
            else allStudentsById[req.studentId]
          val sub = req.resultingSubscriptionId?.let { subsById[it] }
          val groupEnrolled =
            if (group != null) (enrolledCountByGroup[group.groupId] ?: 0)
            else (enrolledCountByCourse[req.courseId] ?: 0)
          val groupCap = group?.capacity?.takeIf { it > 0 } ?: (course?.capacity ?: 0)
          CourseEnrollmentRequestItem(
            request = req,
            student = stu,
            course = course,
            group = group,
            coach = coach,
            existingSubscription = sub,
            groupEnrolledCount = groupEnrolled,
            groupCapacity = groupCap,
          )
        }

      val visibleRequestAudits =
        when {
          scopedCoachId != null -> emptyList()
          scopedStudentId != null ->
            enrHub.requestAudits.filter { it.studentId == scopedStudentId }
          else -> enrHub.requestAudits
        }

      val visibleNotifications =
        when {
          scopedCoachId != null -> emptyList()
          scopedStudentId != null ->
            enrHub.notifications.filter {
              it.recipientRole == UserRole.STUDENT && it.recipientEntityId == scopedStudentId
            }
          else -> enrHub.notifications.filter { it.recipientRole == UserRole.MANAGER }
        }

      val visibleWeeklySlots =
        when {
          scopedStudentId != null ->
            catSched.weeklySlots.filter { slot ->
              slot.groupId in scopedGroupIds ||
                (scopedGroupIds.isEmpty() && slot.courseId in scopedCourseIds)
            }
          scopedCoachId != null ->
            catSched.weeklySlots.filter { slot ->
              slot.coachId == scopedCoachId || slot.courseId in coachOwnedCourseIds
            }
          else -> catSched.weeklySlots
        }

      val visibleActualSessions =
        when {
          scopedStudentId != null ->
            catSched.actualClassSessions.filter { ses ->
              ses.groupId in scopedGroupIds ||
                (scopedGroupIds.isEmpty() && ses.courseId in scopedCourseIds)
            }
          scopedCoachId != null ->
            catSched.actualClassSessions.filter { ses ->
              ses.coachId == scopedCoachId || ses.courseId in coachOwnedCourseIds
            }
          else -> catSched.actualClassSessions
        }

      val isManagerView = scopedStudentId == null && scopedCoachId == null

      val scopedStudentNotes =
        when {
          scopedStudentId != null ->
            attHub.studentNotes.filter { it.studentId == scopedStudentId && it.visibleToStudent }
          scopedCoachId != null -> {
            val coachStudentIds = studentItems.map { it.id }.toSet()
            attHub.studentNotes.filter { it.studentId in coachStudentIds }
          }
          else -> attHub.studentNotes
        }
      val scopedNoteIds = scopedStudentNotes.map { it.noteId }.toSet()
      val scopedStudentNoteAudits =
        when {
          scopedStudentId != null ->
            attHub.studentNoteAuditLogs.filter {
              it.studentId == scopedStudentId && it.noteId in scopedNoteIds
            }
          scopedCoachId != null -> {
            val coachStudentIds = studentItems.map { it.id }.toSet()
            attHub.studentNoteAuditLogs.filter { it.studentId in coachStudentIds }
          }
          else -> attHub.studentNoteAuditLogs
        }

      val resolvedCoachOwnFinance =
        if (scopedCoachId != null) {
          val ownProfile = profHub.profiles.firstOrNull { it.coachId == scopedCoachId }
          val allowViewFinance = ownProfile?.allowCoachViewFinance ?: true
          if (!allowViewFinance) {
            CoachOwnFinanceSummary(
              coachId = scopedCoachId,
              allowCoachViewFinance = false,
            )
          } else {
            val myAgreements = cfData.agreements.filter { it.coachId == scopedCoachId }
            val myAccruals = cfData.accruals.filter { it.coachId == scopedCoachId }
            val myAdjustments = cfData.adjustments.filter { it.coachId == scopedCoachId }
            val myPayouts = cfData.payouts.filter { it.coachId == scopedCoachId }
            val myRewards = cfData.rewards.filter { it.coachId == scopedCoachId }
            val (monthStart, curTodayIso) =
              com.example.domain.ScheduledSessionExecutionResolver.currentMonthRange()
            val executedCount =
              com.example.domain.ScheduledSessionExecutionResolver.countEffectiveExecutedSessionsForCoach(
                centerId = centerId,
                coachId = scopedCoachId,
                startDateIso = monthStart,
                endDateIso = curTodayIso,
                weeklySlots = visibleWeeklySlots,
                actualSessions = visibleActualSessions,
              )
            CoachOwnFinanceSummary(
              coachId = scopedCoachId,
              allowCoachViewFinance = true,
              agreements = myAgreements,
              accruals = myAccruals,
              adjustments = myAdjustments,
              payouts = myPayouts,
              rewards = myRewards,
              summary =
                CoachFinanceSummary(
                  coachId = scopedCoachId,
                  totalGrossEarned = myAccruals.sumOf { it.grossAmount },
                  totalAdjustments = myAccruals.sumOf { it.adjustedNetAmount },
                  totalNetPayable = myAccruals.sumOf { it.netPayableAmount },
                  totalPaidOut = maxOf(myAccruals.sumOf { it.paidAmount }, myPayouts.sumOf { it.amount }),
                  totalUnpaidPayables = myAccruals.sumOf { it.remainingAmount },
                  executedSessionsCount = executedCount,
                  cashRewardsCount = myRewards.count { it.rewardType.isCashAffecting },
                  honoraryOrGiftsCount = myRewards.count { !it.rewardType.isCashAffecting },
                ),
            )
          }
        } else {
          null
        }

      CenterSnapshot(
        profile = core.profile,
        users = visibleUsers,
        coaches = visibleCoaches,
        groups = visibleGroups,
        enrollments = visibleEnrollments,
        subscriptions = visibleSubscriptions,
        renewals = visibleRenewals,
        auditLogs = visibleAuditLogs,
        students = studentItems,
        courses = courseItems,
        discoverableCourses = discoverableCoursesList,
        discoverableGroups = discoverableGroupsList,
        discoverableCoaches = discoverableCoachesList,
        schedule = scheduleItems,
        attendance = visibleAttendance,
        academyAttendanceLogs = visibleGeneralLogs,
        attendanceAuditLogs = visibleAttendanceAuditLogs,
        attendanceSettings = attHub.settings,
        studentNotes = scopedStudentNotes,
        studentNoteAuditLogs = scopedStudentNoteAudits,
        qrTokens = visibleQrTokens,
        academyQrPair = resolvedQrPair,
        transactions = visibleTransactions,
        financialSummary = computedFinancialSummary,
        monthlyFinance = computedMonthlyFinance,
        messages = visibleMessages,
        achievements = visibleAchievements,
        stories = visibleStories,
        storyPublishingSettings = comm.storyPublishingSettings,
        storyViewCounts = comm.storyViewCounts,
        coachAssignmentHistory =
          when {
            isManagerView -> enrHub.assignmentHistory
            scopedCoachId != null ->
              enrHub.assignmentHistory.filter {
                it.newCoachId == scopedCoachId || it.previousCoachId == scopedCoachId
              }
            else -> emptyList()
          },
        enrollmentRequests = requestItems,
        enrollmentRequestAudits = visibleRequestAudits,
        sectionNotifications = visibleNotifications,
        specializations = catSched.specializations,
        coachSpecializationLinks =
          when {
            isManagerView -> catSched.coachSpecLinks
            scopedCoachId != null -> catSched.coachSpecLinks.filter { it.coachId == scopedCoachId }
            else -> emptyList()
          },
        ageCategories = catSched.ageCategories,
        weeklyScheduleSlots = visibleWeeklySlots,
        scheduleChangeLogs = if (isManagerView) catSched.scheduleChangeLogs else emptyList(),
        actualClassSessions = visibleActualSessions,
        // Strict RBAC financial isolation: zero coach finance leaks in shared lists to STUDENT or COACH views
        coachAgreements = if (isManagerView) cfData.agreements else emptyList(),
        coachAccruals = if (isManagerView) cfData.accruals else emptyList(),
        coachAdjustments = if (isManagerView) cfData.adjustments else emptyList(),
        coachPayouts = if (isManagerView) cfData.payouts else emptyList(),
        coachRewards = if (isManagerView) cfData.rewards else emptyList(),
        directConversations =
          when {
            scopedStudentId != null ->
              comm.directConversations.filter {
                it.creatorRole == UserRole.STUDENT && it.creatorEntityId == scopedStudentId
              }
            scopedCoachId != null ->
              comm.directConversations.filter {
                it.creatorRole == UserRole.COACH && it.creatorEntityId == scopedCoachId
              }
            else -> comm.directConversations
          },
        coachProfiles =
          when {
            isManagerView -> profHub.profiles
            scopedCoachId != null ->
              profHub.profiles
                .filter { it.coachId == scopedCoachId }
                .map { it.copy(adminNotes = "") }
            else -> emptyList()
          },
        coachDocuments =
          when {
            isManagerView -> profHub.documents
            scopedCoachId != null -> profHub.documents.filter { it.coachId == scopedCoachId }
            else -> emptyList()
          },
        coachEvaluations =
          when {
            isManagerView -> profHub.evaluations
            scopedCoachId != null -> profHub.evaluations.filter { it.coachId == scopedCoachId }
            else -> emptyList()
          },
        coachProfileAuditLogs = if (isManagerView) profHub.auditLogs else emptyList(),
        studentEditRequests =
          when {
            isManagerView -> profHub.editRequests
            scopedStudentId != null -> profHub.editRequests.filter { it.studentId == scopedStudentId }
            else -> emptyList()
          },
        coachOwnFinance = resolvedCoachOwnFinance,
      )
    }
  }

  private fun buildMonthlyCashflow(
    transactions: List<FinancialTransaction>,
  ): List<MonthlyFinancePoint> {
    val buckets = sortedMapOf<String, Pair<Int, Int>>()
    transactions.forEach { tx ->
      if (tx.status == TransactionStatus.VOIDED) return@forEach
      val isIncomeReceived =
        tx.type == TransactionType.INCOME && tx.status == TransactionStatus.RECEIVED
      val isExpenseActive = tx.type == TransactionType.EXPENSE
      if (!isIncomeReceived && !isExpenseActive) return@forEach

      val effectiveDateIso =
        tx.receivedDateIso.ifBlank {
          RegistrationDateCalculator.epochMsToIso(tx.receivedAtEpochMs ?: tx.occurredAtEpochMs)
        }
      val ym = RegistrationDateCalculator.yearMonthFromIso(effectiveDateIso)
      if (ym.isBlank()) return@forEach

      val prev = buckets[ym] ?: (0 to 0)
      buckets[ym] =
        if (isIncomeReceived) {
          (prev.first + tx.amount) to prev.second
        } else {
          prev.first to (prev.second + tx.amount)
        }
    }
    if (buckets.isEmpty()) return SampleAcademyData.monthlyFinance
    return buckets.entries.toList().takeLast(6).map { (ym, totals) ->
      MonthlyFinancePoint(
        month = RegistrationDateCalculator.monthLabel(ym),
        income = totals.first,
        expense = totals.second,
      )
    }
  }

  override suspend fun updateAcademyProfile(academy: Academy): Result<Unit> {
    if (!RegistrationValidator.isValidPhone(academy.phone)) {
      return Result.failure(
        StudentRegistrationValidationException(listOf(RegistrationValidationError.MissingPrimaryPhone)),
      )
    }
    return runCatching { coreDao.upsertAcademy(academy.toEntity()) }
  }

  override suspend fun isNationalIdTaken(
    centerId: String,
    nationalId: String,
    excludeStudentId: String,
  ): Boolean {
    val trimmed = nationalId.trim()
    if (trimmed.isEmpty()) return false
    return coreDao.existsStudentWithNationalId(centerId, trimmed, excludeStudentId) ||
      coreDao.existsUsername(centerId, trimmed, excludeLinkedEntityId = excludeStudentId)
  }

  override suspend fun registerStudent(
    request: StudentRegistrationRequest,
    referenceDateIso: String,
  ): Result<StudentRegistrationResult> {
    val duplicateNationalId =
      if (RegistrationValidator.isValidNationalId(request.nationalId)) {
        isNationalIdTaken(request.centerId, request.nationalId)
      } else {
        false
      }
    val courseEntity = coreDao.getCourse(request.centerId, request.courseId)
    val groupEntity = coreDao.getTrainingGroup(request.centerId, request.groupId)
    val coachEntity = coreDao.getCoach(request.centerId, request.coachId)

    val validGroupBelongsToCourse =
      courseEntity != null &&
        groupEntity != null &&
        groupEntity.centerId == request.centerId &&
        groupEntity.courseId == courseEntity.courseId

    val errors =
      RegistrationValidator.validateAll(
        request = request,
        isNationalIdDuplicate = duplicateNationalId,
        validGroupBelongsToCourse = validGroupBelongsToCourse,
        referenceDateIso = referenceDateIso,
      ).toMutableList()

    if (coachEntity == null || coachEntity.centerId != request.centerId) {
      if (RegistrationValidationError.MissingCoach !in errors) {
        errors += RegistrationValidationError.MissingCoach
      }
    }

    if (errors.isNotEmpty()) {
      return Result.failure(StudentRegistrationValidationException(errors))
    }

    val computedAge =
      RegistrationDateCalculator.calculateAge(request.birthDateIso, referenceDateIso)
        ?: return Result.failure(
          StudentRegistrationValidationException(listOf(RegistrationValidationError.InvalidBirthDate)),
        )
    val endDateIso =
      RegistrationDateCalculator.calculateSubscriptionEndDate(
        request.subscriptionStartDateIso,
        request.subscriptionDuration,
      )
        ?: return Result.failure(
          StudentRegistrationValidationException(
            listOf(RegistrationValidationError.InvalidSubscriptionStartDate),
          ),
        )

    val normalizedNationalId = request.nationalId
    val course = courseEntity!!.toDomain()
    val fullName = request.fullName.trim()
    val nameBilingual = BilingualText(fullName, fullName)
    val levelTrimmed = request.beltOrLevel.trim()
    val levelBilingual = BilingualText(levelTrimmed, levelTrimmed)

    val studentId = request.studentId.ifBlank { generateOpaqueId("stu") }
    val userId = generateOpaqueId("usr")
    val enrollmentId = generateOpaqueId("enr")
    val subscriptionId = generateOpaqueId("sub")

    // Hash temporary password with random salt; plaintext password is NEVER persisted.
    val salt = PasswordSecurity.generateSaltBase64()
    val passwordHash = PasswordSecurity.hashPassword(request.temporaryPassword, salt)

    val startEpochMs = RegistrationDateCalculator.isoToEpochMs(request.subscriptionStartDateIso)
    val endEpochMs = RegistrationDateCalculator.isoToEpochMs(endDateIso)
    val daysRemaining =
      RegistrationDateCalculator.calculateDaysBetween(referenceDateIso, endDateIso)
    val remainingAmount = (request.subscriptionPrice - request.paidAmount).coerceAtLeast(0)
    val subStatus =
      when {
        daysRemaining <= 0 -> SubscriptionStatus.EXPIRED
        daysRemaining <= 5 -> SubscriptionStatus.EXPIRING_SOON
        else -> SubscriptionStatus.ACTIVE
      }

    val userEntity =
      com.example.data.local.UserEntity(
        userId = userId,
        centerId = request.centerId,
        role = UserRole.STUDENT,
        displayNameAr = nameBilingual.ar,
        displayNameTr = nameBilingual.tr,
        username = normalizedNationalId,
        passwordHash = passwordHash,
        passwordSalt = salt,
        mustChangePassword = request.mustChangePassword,
        email = request.email.trim(),
        linkedEntityId = studentId,
      )

    val student =
      Student(
        studentId = studentId,
        centerId = request.centerId,
        userId = userId,
        name = nameBilingual,
        fatherName = request.fatherName.trim(),
        motherName = request.motherName.trim(),
        birthDateIso = request.birthDateIso.trim(),
        gender = request.gender,
        nationalId = normalizedNationalId,
        nationality = request.nationality.trim(),
        photoUri = request.photoUri?.takeIf { it.isNotBlank() },
        phone = request.primaryPhone.trim(),
        secondaryPhone = request.secondaryPhone.trim().ifBlank { null },
        email = request.email.trim().ifBlank { null },
        country = request.country.trim(),
        city = request.city.trim(),
        district = request.district.trim(),
        streetAddress = request.streetAddress.trim(),
        guardianName = request.guardianName.trim().ifBlank { null },
        guardianRelation = request.guardianRelation,
        guardianPhone = request.guardianPhone.trim().ifBlank { null },
        emergencyContactName = request.emergencyContactName.trim(),
        emergencyContactPhone = request.emergencyContactPhone.trim(),
        guardianConsentConfirmed = request.guardianConsentConfirmed,
        age = computedAge,
        beltOrLevel = levelBilingual,
        primaryCoachId = request.coachId,
        trainingStartDateIso = request.trainingStartDateIso.trim(),
        priorSportsExperience = request.priorSportsExperience.trim(),
        athleticGoalsNotes = request.athleticGoalsNotes.trim(),
        attendanceRate = 100,
        isActive = true,
      )

    val enrollment =
      Enrollment(
        enrollmentId = enrollmentId,
        centerId = request.centerId,
        studentId = studentId,
        courseId = course.courseId,
        groupId = groupEntity!!.groupId,
        status = EnrollmentStatus.ACTIVE,
        enrolledAtEpochMs = RegistrationDateCalculator.isoToEpochMs(request.trainingStartDateIso),
      )

    val durationMonths = request.subscriptionDuration.months
    val subscription =
      Subscription(
        subscriptionId = subscriptionId,
        centerId = request.centerId,
        studentId = studentId,
        courseId = course.courseId,
        enrollmentId = enrollmentId,
        planTitle =
          BilingualText(
            "اشتراك $durationMonths شهر - ${course.title.ar}",
            "$durationMonths Aylık Üyelik - ${course.title.tr}",
          ),
        durationMonths = durationMonths,
        amount = request.subscriptionPrice,
        paidAmount = request.paidAmount,
        remainingAmount = remainingAmount,
        currencySymbol = request.currencySymbol,
        paymentMethod = request.paymentMethod,
        notes = request.subscriptionNotes.trim(),
        startDateIso = request.subscriptionStartDateIso.trim(),
        endDateIso = endDateIso,
        startDateEpochMs = startEpochMs,
        endDateEpochMs = endEpochMs,
        daysRemaining = daysRemaining,
        status = subStatus,
        studentNameSnapshot = nameBilingual,
        legacyPaidOffset = 0,
        createdAtEpochMs = System.currentTimeMillis(),
      )

    // Only create a FinancialTransaction when an actual payment (> 0) was collected.
    val transactionId = if (request.paidAmount > 0) generateOpaqueId("fin") else null
    val incomeTx =
      transactionId?.let { txId ->
        FinancialTransaction(
          transactionId = txId,
          centerId = request.centerId,
          studentId = studentId,
          subscriptionId = subscriptionId,
          courseId = course.courseId,
          enrollmentId = enrollmentId,
          title = BilingualText("دفعة اشتراك - $fullName", "Üyelik Ödemesi - $fullName"),
          category = BilingualText("اشتراكات الطلاب", "Üyelik Geliri"),
          type = TransactionType.INCOME,
          status = TransactionStatus.RECEIVED,
          amount = request.paidAmount,
          currencySymbol = request.currencySymbol,
          paymentMethod = request.paymentMethod,
          notes = request.subscriptionNotes.trim(),
          dateLabel = BilingualText(request.subscriptionStartDateIso, request.subscriptionStartDateIso),
          receivedDateIso = request.subscriptionStartDateIso.trim(),
          occurredAtEpochMs = System.currentTimeMillis(),
          receivedAtEpochMs = System.currentTimeMillis(),
          studentNameSnapshot = nameBilingual,
        )
      }

    return runCatching {
      opsDao.registerStudentCompleteTransaction(
        coreDao = coreDao,
        user = userEntity,
        student = student.toEntity(),
        enrollment = enrollment.toEntity(),
        subscription = subscription.toEntity(),
        incomeTransaction = incomeTx?.toEntity(),
        initialAttendance = null,
      )
      StudentRegistrationResult(
        studentId = studentId,
        userId = userId,
        fullName = fullName,
        username = normalizedNationalId,
        temporaryPassword = request.temporaryPassword,
        computedAge = computedAge,
        subscriptionId = subscriptionId,
        subscriptionEndDateIso = endDateIso,
        subscriptionPrice = request.subscriptionPrice,
        paidAmount = request.paidAmount,
        remainingAmount = remainingAmount,
        currencySymbol = request.currencySymbol,
        transactionId = transactionId,
      )
    }
  }

  override suspend fun updateFullStudent(
    actor: SessionActor,
    student: Student,
  ): Result<Unit> =
    updateMemberComplete(actor = actor, student = student)

  override suspend fun updateMemberComplete(
    actor: SessionActor,
    student: Student,
    courseId: String?,
    groupId: String?,
    newPassword: String?,
    mustChangePassword: Boolean?,
    clearPhoto: Boolean,
  ): Result<Unit> {
    requireManagerActor(actor, student.centerId).onFailure { return Result.failure(it) }
    val existing =
      coreDao.getStudent(student.centerId, student.studentId)
        ?: return Result.failure(IllegalArgumentException("Student not found in center"))

    val natId = student.nationalId.orEmpty().trim()
    val birthIso = student.birthDateIso.trim()
    val computedAge =
      if (birthIso.isNotBlank()) {
        RegistrationDateCalculator.calculateAge(birthIso)
          ?: return Result.failure(
            StudentRegistrationValidationException(listOf(RegistrationValidationError.InvalidBirthDate)),
          )
      } else {
        student.age
      }

    val normalizedStudent =
      student.copy(
        studentId = existing.studentId,
        centerId = existing.centerId,
        userId = existing.userId,
        name = BilingualText(student.name.ar.trim(), student.name.tr.trim()),
        fatherName = student.fatherName.trim(),
        motherName = student.motherName.trim(),
        birthDateIso = birthIso,
        nationalId = natId,
        nationality = student.nationality.trim(),
        photoUri =
          when {
            clearPhoto -> null
            !student.photoUri.isNullOrBlank() -> student.photoUri.trim()
            else -> existing.photoUri?.takeIf { it.isNotBlank() }
          },
        phone = student.phone.trim(),
        secondaryPhone = student.secondaryPhone?.trim()?.ifBlank { null },
        email = student.email?.trim()?.ifBlank { null },
        country = student.country.trim(),
        city = student.city.trim(),
        district = student.district.trim(),
        streetAddress = student.streetAddress.trim(),
        guardianName = student.guardianName?.trim()?.ifBlank { null },
        guardianPhone = student.guardianPhone?.trim()?.ifBlank { null },
        emergencyContactName = student.emergencyContactName.trim(),
        emergencyContactPhone = student.emergencyContactPhone.trim(),
        age = computedAge,
        beltOrLevel = BilingualText(student.beltOrLevel.ar.trim(), student.beltOrLevel.tr.trim()),
        priorSportsExperience = student.priorSportsExperience.trim(),
        athleticGoalsNotes = student.athleticGoalsNotes.trim(),
        attendanceRate = existing.attendanceRate,
        isActive = existing.isActive,
      )

    val isDup =
      if (RegistrationValidator.isValidNationalId(natId)) {
        isNationalIdTaken(existing.centerId, natId, excludeStudentId = existing.studentId)
      } else {
        false
      }
    val requirePersonal =
      existing.fatherName.isNotBlank() ||
        existing.motherName.isNotBlank() ||
        existing.birthDateIso.isNotBlank() ||
        existing.nationality.isNotBlank()
    val errors =
      RegistrationValidator.validateEditedStudent(
        student = normalizedStudent,
        isNationalIdDuplicate = isDup,
        requireAllPersonalFields = requirePersonal,
      ).toMutableList()

    val trimmedNewPassword = newPassword?.trim().orEmpty()
    if (trimmedNewPassword.isNotEmpty() && !PasswordSecurity.isValidPassword(trimmedNewPassword)) {
      errors += RegistrationValidationError.InvalidNewPassword
    }

    val targetCourseId = courseId?.trim().orEmpty()
    val targetGroupId = groupId?.trim().orEmpty()
    val shouldUpdateEnrollment = courseId != null || groupId != null
    if (shouldUpdateEnrollment) {
      val courseEntity =
        if (targetCourseId.isNotEmpty()) coreDao.getCourse(existing.centerId, targetCourseId) else null
      val groupEntity =
        if (targetGroupId.isNotEmpty()) coreDao.getTrainingGroup(existing.centerId, targetGroupId)
        else null
      val validGroup =
        courseEntity != null &&
          groupEntity != null &&
          groupEntity.centerId == existing.centerId &&
          groupEntity.courseId == courseEntity.courseId
      if (!validGroup) {
        errors += RegistrationValidationError.InvalidGroupForCourse
      }
    }

    if (errors.isNotEmpty()) {
      return Result.failure(StudentRegistrationValidationException(errors))
    }

    return runCatching {
      database.withTransaction {
        val updatedRows = coreDao.updateStudent(normalizedStudent.toEntity())
        // Sync linked login profile (username = nationalId, displayName, email) and optional password/flag
        // while preserving historical attendance, subscription, and financial snapshots.
        existing.userId?.let { uid ->
          val existingUser = coreDao.getUser(existing.centerId, uid)
          if (existingUser != null) {
            coreDao.syncStudentUserProfile(
              centerId = existing.centerId,
              userId = uid,
              username = natId,
              displayNameAr = normalizedStudent.name.ar,
              displayNameTr = normalizedStudent.name.tr,
              email = normalizedStudent.email.orEmpty(),
            )
            if (trimmedNewPassword.isNotEmpty()) {
              val salt = PasswordSecurity.generateSaltBase64()
              val hash = PasswordSecurity.hashPassword(trimmedNewPassword, salt)
              coreDao.updateUserCredentials(
                centerId = existing.centerId,
                userId = uid,
                username = natId,
                passwordHash = hash,
                passwordSalt = salt,
                mustChangePassword = mustChangePassword ?: existingUser.mustChangePassword,
              )
            } else if (mustChangePassword != null && mustChangePassword != existingUser.mustChangePassword) {
              coreDao.updateUserMustChangePassword(
                centerId = existing.centerId,
                userId = uid,
                mustChangePassword = mustChangePassword,
              )
            }
          }
        }
        if (shouldUpdateEnrollment && targetCourseId.isNotEmpty() && targetGroupId.isNotEmpty()) {
          val latestEnrollment =
            opsDao.getLatestEnrollmentForStudent(existing.centerId, existing.studentId)
          if (latestEnrollment != null) {
            if (latestEnrollment.courseId != targetCourseId || latestEnrollment.groupId != targetGroupId) {
              opsDao.upsertEnrollment(
                latestEnrollment.copy(
                  courseId = targetCourseId,
                  groupId = targetGroupId,
                  status = EnrollmentStatus.ACTIVE,
                ),
              )
            }
          } else {
            opsDao.upsertEnrollment(
              EnrollmentEntity(
                enrollmentId = generateOpaqueId("enr"),
                centerId = existing.centerId,
                studentId = existing.studentId,
                courseId = targetCourseId,
                groupId = targetGroupId,
                status = EnrollmentStatus.ACTIVE,
                enrolledAtEpochMs = System.currentTimeMillis(),
              ),
            )
          }
        }
        updatedRows
      }
      Unit
    }
  }

  override suspend fun addStudent(
    actor: SessionActor,
    centerId: String,
    nameText: String,
    age: Int,
    phone: String,
    courseId: String,
    discipline: CourseDiscipline,
  ) {
    requireManagerActor(actor, centerId).getOrThrow()
    if (nameText.isBlank()) return
    val trimmedName = nameText.trim()
    val nameBilingual = BilingualText(trimmedName, trimmedName)
    val now = System.currentTimeMillis()
    val dayMs = 86_400_000L

    val targetCourse =
      coreDao.getCourse(centerId, courseId)?.toDomain()
        ?: coreDao.getCourses(centerId).map { it.toDomain() }.firstOrNull { it.discipline == discipline }
        ?: coreDao.getCourses(centerId).map { it.toDomain() }.firstOrNull()
        ?: return

    val group =
      coreDao.getPrimaryGroupForCourse(centerId, targetCourse.courseId)
        ?: TrainingGroupEntity(
          groupId = generateOpaqueId("grp"),
          centerId = centerId,
          courseId = targetCourse.courseId,
          coachId = targetCourse.coachId,
          nameAr = "${targetCourse.title.ar} - مجموعة A",
          nameTr = "${targetCourse.title.tr} - Grup A",
          scheduleSummaryAr = targetCourse.scheduleSummary.ar,
          scheduleSummaryTr = targetCourse.scheduleSummary.tr,
          capacity = targetCourse.capacity,
        ).also { coreDao.upsertTrainingGroup(it) }

    val primarySession = opsDao.getFirstSessionForCourse(centerId, targetCourse.courseId)
    val newStudentId = generateOpaqueId("stu")
    val newEnrollmentId = generateOpaqueId("enr")
    val newSubscriptionId = generateOpaqueId("sub")

    val resolvedPhone = phone.ifBlank { "05300000000" }
    if (!RegistrationValidator.isValidPhone(resolvedPhone)) return
    val student =
      Student(
        studentId = newStudentId,
        centerId = centerId,
        userId = null,
        name = nameBilingual,
        phone = resolvedPhone,
        age = age.coerceIn(6, 70),
        beltOrLevel = BilingualText("مبتدئ", "Başlangıç"),
        attendanceRate = 100,
        isActive = true,
      )

    val enrollment =
      EnrollmentEntity(
        enrollmentId = newEnrollmentId,
        centerId = centerId,
        studentId = newStudentId,
        courseId = targetCourse.courseId,
        groupId = group.groupId,
        status = EnrollmentStatus.ACTIVE,
        enrolledAtEpochMs = now,
      )

    val todayIso = RegistrationDateCalculator.todayIso()
    val endIso = RegistrationDateCalculator.calculateSubscriptionEndDate(todayIso, SubscriptionDuration.ONE_MONTH) ?: todayIso
    val currency = coreDao.getAcademy(centerId)?.currencySymbol ?: "₺"

    val subscription =
      SubscriptionEntity(
        subscriptionId = newSubscriptionId,
        centerId = centerId,
        studentId = newStudentId,
        courseId = targetCourse.courseId,
        enrollmentId = newEnrollmentId,
        planTitleAr = "اشتراك شهري - ${targetCourse.title.ar}",
        planTitleTr = "Aylık Üyelik - ${targetCourse.title.tr}",
        durationMonths = 1,
        amount = targetCourse.monthlyPrice,
        paidAmount = targetCourse.monthlyPrice,
        remainingAmount = 0,
        currencySymbol = currency,
        paymentMethod = PaymentMethod.CASH,
        notes = "",
        startDateIso = todayIso,
        endDateIso = endIso,
        startDateEpochMs = now,
        endDateEpochMs = now + 30 * dayMs,
        daysRemaining = 30,
        status = SubscriptionStatus.ACTIVE,
        studentNameSnapshotAr = nameBilingual.ar,
        studentNameSnapshotTr = nameBilingual.tr,
        legacyPaidOffset = 0,
        createdAtEpochMs = now,
      )

    val incomeTx =
      FinancialTransactionEntity(
        transactionId = generateOpaqueId("fin"),
        centerId = centerId,
        studentId = newStudentId,
        subscriptionId = newSubscriptionId,
        courseId = targetCourse.courseId,
        enrollmentId = newEnrollmentId,
        titleAr = "اشتراك شهري - ${nameBilingual.ar}",
        titleTr = "Aylık Üyelik - ${nameBilingual.tr}",
        categoryAr = "اشتراكات الطلاب",
        categoryTr = "Üyelik Geliri",
        type = TransactionType.INCOME,
        status = TransactionStatus.RECEIVED,
        amount = targetCourse.monthlyPrice,
        currencySymbol = currency,
        paymentMethod = PaymentMethod.CASH,
        notes = "",
        dateLabelAr = todayIso,
        dateLabelTr = todayIso,
        receivedDateIso = todayIso,
        occurredAtEpochMs = now,
        receivedAtEpochMs = now,
        studentNameSnapshotAr = nameBilingual.ar,
        studentNameSnapshotTr = nameBilingual.tr,
      )

    val initialAttendance =
      primarySession?.let { ses ->
        AttendanceRecordEntity(
          recordId = generateOpaqueId("att"),
          centerId = centerId,
          studentId = newStudentId,
          courseId = targetCourse.courseId,
          sessionId = ses.sessionId,
          dateIso = SampleAcademyData.DEFAULT_TODAY_ISO,
          status = AttendanceStatus.PRESENT,
          checkInTime = "18:50",
          checkOutTime = null,
          studentNameSnapshotAr = nameBilingual.ar,
          studentNameSnapshotTr = nameBilingual.tr,
          courseTitleSnapshotAr = targetCourse.title.ar,
          courseTitleSnapshotTr = targetCourse.title.tr,
          recordedAtEpochMs = now,
        )
      }

    opsDao.enrollNewStudentTransaction(
      coreDao = coreDao,
      student = student.toEntity(),
      enrollment = enrollment,
      subscription = subscription,
      incomeTransaction = incomeTx,
      initialAttendance = initialAttendance,
    )
  }

  override suspend fun updateStudentProfile(
    actor: SessionActor,
    centerId: String,
    studentId: String,
    name: BilingualText,
    phone: String,
    age: Int,
    beltOrLevel: BilingualText,
  ): Result<Unit> {
    requireManagerActor(actor, centerId).onFailure { return Result.failure(it) }
    if (!RegistrationValidator.isValidPhone(phone)) {
      return Result.failure(
        StudentRegistrationValidationException(listOf(RegistrationValidationError.MissingPrimaryPhone)),
      )
    }
    return runCatching {
      coreDao.updateStudentProfile(
        centerId = centerId,
        studentId = studentId,
        nameAr = name.ar,
        nameTr = name.tr,
        phone = phone,
        age = age.coerceIn(6, 70),
        beltAr = beltOrLevel.ar,
        beltTr = beltOrLevel.tr,
      )
    }
  }

  override suspend fun addCourse(
    centerId: String,
    titleText: String,
    coachText: String,
    discipline: CourseDiscipline,
    monthlyPrice: Int,
  ) {
    if (titleText.isBlank()) return
    val trimmedTitle = titleText.trim()
    val coachInput = coachText.trim()
    val existingCoaches = coreDao.getCoaches(centerId)
    val resolvedCoach =
      if (coachInput.isNotBlank()) {
        existingCoaches.firstOrNull {
          it.nameAr.equals(coachInput, ignoreCase = true) ||
            it.nameTr.equals(coachInput, ignoreCase = true)
        }
          ?: CoachEntity(
            coachId = generateOpaqueId("cch"),
            centerId = centerId,
            userId = null,
            nameAr = coachInput,
            nameTr = coachInput,
            specialty = discipline,
            phone = "05320000000",
          ).also { coreDao.upsertCoach(it) }
      } else {
        existingCoaches.firstOrNull { it.specialty == discipline }
          ?: existingCoaches.firstOrNull()
          ?: CoachEntity(
            coachId = generateOpaqueId("cch"),
            centerId = centerId,
            userId = null,
            nameAr = "كابتن الأكاديمية",
            nameTr = "Akademi Antrenörü",
            specialty = discipline,
            phone = "05320000000",
          ).also { coreDao.upsertCoach(it) }
      }

    val newCourseId = generateOpaqueId("crs")
    val newGroupId = generateOpaqueId("grp")
    val newSessionId = generateOpaqueId("ses")
    val price = monthlyPrice.coerceAtLeast(500)

    coreDao.upsertCourse(
      CourseEntity(
        courseId = newCourseId,
        centerId = centerId,
        titleAr = trimmedTitle,
        titleTr = trimmedTitle,
        discipline = discipline,
        coachId = resolvedCoach.coachId,
        levelAr = "جميع المستويات",
        levelTr = "Tüm Seviyeler",
        scheduleSummaryAr = "إثنين • أربعاء | 18:00",
        scheduleSummaryTr = "Pzt • Çar | 18:00",
        capacity = 20,
        monthlyPrice = price,
      ),
    )

    coreDao.upsertTrainingGroup(
      TrainingGroupEntity(
        groupId = newGroupId,
        centerId = centerId,
        courseId = newCourseId,
        coachId = resolvedCoach.coachId,
        nameAr = "$trimmedTitle - A",
        nameTr = "$trimmedTitle - A",
        scheduleSummaryAr = "إثنين • أربعاء | 18:00",
        scheduleSummaryTr = "Pzt • Çar | 18:00",
        capacity = 20,
      ),
    )

    opsDao.upsertScheduleSession(
      ScheduleSessionEntity(
        sessionId = newSessionId,
        centerId = centerId,
        courseId = newCourseId,
        groupId = newGroupId,
        coachId = resolvedCoach.coachId,
        dayIndex = 0,
        timeRange = "18:00 - 19:00",
        hallAr = "القاعة الرئيسية",
        hallTr = "Ana Salon",
      ),
    )
  }

  override suspend fun renewStudentSubscription(centerId: String, studentId: String) {
    val sub = opsDao.getLatestSubscriptionForStudent(centerId, studentId) ?: return
    val student = coreDao.getStudent(centerId, studentId) ?: return
    val now = System.currentTimeMillis()
    val dayMs = 86_400_000L
    val newDays = sub.daysRemaining.coerceAtLeast(0) + 30
    val baseEnd = maxOf(sub.endDateEpochMs, now)
    val newEnd = baseEnd + 30 * dayMs
    val todayIso = RegistrationDateCalculator.todayIso()
    val newEndDateIso =
      if (sub.endDateIso.isNotBlank()) {
        val anchorIso =
          if (RegistrationDateCalculator.calculateDaysBetweenSigned(todayIso, sub.endDateIso) > 0) {
            sub.endDateIso
          } else {
            todayIso
          }
        RegistrationDateCalculator.addDaysToIso(anchorIso, 30) ?: sub.endDateIso
      } else {
        ""
      }

    val renewalAmount = sub.amount.coerceAtLeast(0)
    val renewalTx =
      FinancialTransactionEntity(
        transactionId = generateOpaqueId("fin"),
        centerId = centerId,
        studentId = studentId,
        subscriptionId = sub.subscriptionId,
        courseId = sub.courseId,
        enrollmentId = sub.enrollmentId,
        titleAr = "تجديد اشتراك - ${student.nameAr}",
        titleTr = "Üyelik Yenileme - ${student.nameTr}",
        categoryAr = "اشتراكات الطلاب",
        categoryTr = "Üyelik Geliri",
        type = TransactionType.INCOME,
        status = TransactionStatus.RECEIVED,
        amount = renewalAmount,
        currencySymbol = sub.currencySymbol.ifBlank { "₺" },
        paymentMethod = PaymentMethod.CASH,
        notes = "",
        dateLabelAr = todayIso,
        dateLabelTr = todayIso,
        receivedDateIso = todayIso,
        occurredAtEpochMs = now,
        receivedAtEpochMs = now,
        studentNameSnapshotAr = student.nameAr,
        studentNameSnapshotTr = student.nameTr,
      )

    database.withTransaction {
      val updatedSub =
        sub.copy(
          amount = sub.amount + renewalAmount,
          daysRemaining = newDays,
          endDateEpochMs = newEnd,
          endDateIso = newEndDateIso,
          status = SubscriptionStatus.ACTIVE,
        )
      opsDao.upsertSubscription(updatedSub)
      opsDao.upsertTransaction(renewalTx)
      opsDao.upsertRenewal(
        com.example.data.local.SubscriptionRenewalEntity(
          renewalId = generateOpaqueId("rnw"),
          centerId = centerId,
          subscriptionId = sub.subscriptionId,
          studentId = studentId,
          courseId = sub.courseId,
          enrollmentId = sub.enrollmentId,
          renewalType = RenewalType.PAID,
          durationMonths = 1,
          amount = renewalAmount,
          paidAmount = renewalAmount,
          startDateIso = todayIso,
          endDateIso = newEndDateIso.ifBlank { todayIso },
          paymentMethod = PaymentMethod.CASH,
          reasonOrNotes = "",
          performedBy = "manager",
          createdAtEpochMs = now,
        ),
      )
      ledgerOps.recalculateSubscriptionBalancesLocked(centerId, updatedSub)
    }
  }

  override suspend fun enrollStudentInAdditionalCourse(
    centerId: String,
    studentId: String,
    courseId: String,
    groupId: String,
    durationMonths: Int,
    customPrice: Int,
    paidNow: Int,
    paymentMethod: PaymentMethod,
    startDateIso: String,
    notes: String,
    performedBy: String,
    referenceDateIso: String,
  ): Result<Subscription> =
    ledgerOps.enrollStudentInAdditionalCourse(
      centerId = centerId,
      studentId = studentId,
      courseId = courseId,
      groupId = groupId,
      durationMonths = durationMonths,
      customPrice = customPrice,
      paidNow = paidNow,
      paymentMethod = paymentMethod,
      startDateIso = startDateIso,
      notes = notes,
      performedBy = performedBy,
      referenceDateIso = referenceDateIso,
    )

  override suspend fun renewSubscriptionComplete(
    centerId: String,
    subscriptionId: String,
    renewalType: RenewalType,
    durationMonths: Int,
    customAmount: Int,
    startDateIso: String,
    paymentMethod: PaymentMethod?,
    reasonOrNotes: String,
    performedBy: String,
    referenceDateIso: String,
    paidNowAmount: Int?,
    allowOverpayment: Boolean,
  ): Result<Subscription> =
    ledgerOps.renewSubscriptionComplete(
      centerId = centerId,
      subscriptionId = subscriptionId,
      renewalType = renewalType,
      durationMonths = durationMonths,
      customAmount = customAmount,
      startDateIso = startDateIso,
      paymentMethod = paymentMethod,
      reasonOrNotes = reasonOrNotes,
      performedBy = performedBy,
      referenceDateIso = referenceDateIso,
      paidNowAmount = paidNowAmount,
      allowOverpayment = allowOverpayment,
    )

  override suspend fun recordStudentDebtOrCharge(
    centerId: String,
    studentId: String,
    referenceType: ReceivableReferenceType,
    courseId: String?,
    description: String,
    totalAmount: Int,
    paidNowAmount: Int,
    allowOverpayment: Boolean,
    paymentMethod: PaymentMethod?,
    dateIso: String,
    reasonOrNotes: String,
    isLegacyDebt: Boolean,
    performedBy: String,
  ): Result<FinancialTransaction> =
    ledgerOps.recordStudentDebtOrCharge(
      centerId = centerId,
      studentId = studentId,
      referenceType = referenceType,
      courseId = courseId,
      description = description,
      totalAmount = totalAmount,
      paidNowAmount = paidNowAmount,
      allowOverpayment = allowOverpayment,
      paymentMethod = paymentMethod,
      dateIso = dateIso,
      reasonOrNotes = reasonOrNotes,
      isLegacyDebt = isLegacyDebt,
      performedBy = performedBy,
    )

  override suspend fun collectStandaloneDebtPayment(
    centerId: String,
    sourceTransactionId: String,
    amount: Int,
    paymentMethod: PaymentMethod,
    receiptDateIso: String,
    notes: String,
    performedBy: String,
  ): Result<FinancialTransaction> =
    ledgerOps.collectStandaloneDebtPayment(
      centerId = centerId,
      sourceTransactionId = sourceTransactionId,
      amount = amount,
      paymentMethod = paymentMethod,
      receiptDateIso = receiptDateIso,
      notes = notes,
      performedBy = performedBy,
    )

  override suspend fun collectSubscriptionPayment(
    centerId: String,
    subscriptionId: String,
    amount: Int,
    paymentMethod: PaymentMethod,
    receiptDateIso: String,
    notes: String,
    sourceTransactionId: String?,
    performedBy: String,
  ): Result<FinancialTransaction> =
    ledgerOps.collectSubscriptionPayment(
      centerId = centerId,
      subscriptionId = subscriptionId,
      amount = amount,
      paymentMethod = paymentMethod,
      receiptDateIso = receiptDateIso,
      notes = notes,
      sourceTransactionId = sourceTransactionId,
      performedBy = performedBy,
    )

  override suspend fun editFinancialTransaction(
    centerId: String,
    transactionId: String,
    newAmount: Int,
    newDateIso: String,
    newMethod: PaymentMethod?,
    newNotes: String,
    reason: String,
    performedBy: String,
  ): Result<FinancialTransaction> =
    ledgerOps.editFinancialTransaction(
      centerId = centerId,
      transactionId = transactionId,
      newAmount = newAmount,
      newDateIso = newDateIso,
      newMethod = newMethod,
      newNotes = newNotes,
      reason = reason,
      performedBy = performedBy,
    )

  override suspend fun voidFinancialTransaction(
    centerId: String,
    transactionId: String,
    reason: String,
    performedBy: String,
  ): Result<FinancialTransaction> =
    ledgerOps.voidFinancialTransaction(
      centerId = centerId,
      transactionId = transactionId,
      reason = reason,
      performedBy = performedBy,
    )

  override suspend fun freezeSubscription(
    centerId: String,
    subscriptionId: String,
    startDateIso: String,
    endDateIso: String,
    reason: String,
    performedBy: String,
  ): Result<Subscription> =
    ledgerOps.freezeSubscription(
      centerId = centerId,
      subscriptionId = subscriptionId,
      startDateIso = startDateIso,
      endDateIso = endDateIso,
      reason = reason,
      performedBy = performedBy,
    )

  override suspend fun reactivateSubscription(
    centerId: String,
    subscriptionId: String,
    referenceDateIso: String,
    performedBy: String,
  ): Result<Subscription> =
    ledgerOps.reactivateSubscription(
      centerId = centerId,
      subscriptionId = subscriptionId,
      referenceDateIso = referenceDateIso,
      performedBy = performedBy,
    )

  override suspend fun suspendSubscription(
    centerId: String,
    subscriptionId: String,
    reason: String,
    performedBy: String,
    referenceDateIso: String,
  ): Result<Subscription> =
    ledgerOps.suspendSubscription(
      centerId = centerId,
      subscriptionId = subscriptionId,
      reason = reason,
      performedBy = performedBy,
      referenceDateIso = referenceDateIso,
    )

  override suspend fun updateAttendanceStatus(
    centerId: String,
    studentId: String,
    status: AttendanceStatus,
    dateIso: String,
  ) {
    val existing = opsDao.getAttendanceForStudentOnDate(centerId, studentId, dateIso) ?: return
    val time =
      when (status) {
        AttendanceStatus.PRESENT -> if (existing.checkInTime == "--:--" || existing.checkInTime == "--:--:--") "18:55:00" else existing.checkInTime
        AttendanceStatus.LATE -> if (existing.checkInTime == "--:--" || existing.checkInTime == "--:--:--") "19:12:00" else existing.checkInTime
        AttendanceStatus.ABSENT -> "--:--:--"
        AttendanceStatus.PENDING -> "--:--:--"
      }
    opsDao.updateAttendanceStatusForDate(
      centerId = centerId,
      studentId = studentId,
      dateIso = dateIso,
      status = status,
      checkInTime = time,
    )
  }

  override suspend fun markAllPresent(centerId: String, dateIso: String) {
    opsDao.markAllPresentForDate(centerId = centerId, dateIso = dateIso)
  }

  override suspend fun addTransaction(
    centerId: String,
    titleText: String,
    amount: Int,
    type: TransactionType,
    studentId: String?,
  ) {
    if (titleText.isBlank() || amount <= 0) return
    val trimmedTitle = titleText.trim()
    val student = if (studentId != null) coreDao.getStudent(centerId, studentId) else null
    val category =
      if (type == TransactionType.INCOME) {
        BilingualText("دخل مباشر", "Doğrudan Gelir")
      } else {
        BilingualText("مصروف تشغيلي", "İşletme Gideri")
      }
    val currency = coreDao.getAcademy(centerId)?.currencySymbol ?: "₺"
    val now = System.currentTimeMillis()
    val todayIso = RegistrationDateCalculator.todayIso()
    opsDao.upsertTransaction(
      FinancialTransactionEntity(
        transactionId = generateOpaqueId("fin"),
        centerId = centerId,
        studentId = studentId,
        subscriptionId = null,
        titleAr = trimmedTitle,
        titleTr = trimmedTitle,
        categoryAr = category.ar,
        categoryTr = category.tr,
        type = type,
        status = TransactionStatus.RECEIVED,
        amount = amount,
        currencySymbol = currency,
        paymentMethod = null,
        notes = "",
        dateLabelAr = todayIso,
        dateLabelTr = todayIso,
        receivedDateIso = todayIso,
        occurredAtEpochMs = now,
        receivedAtEpochMs = now,
        studentNameSnapshotAr = student?.nameAr,
        studentNameSnapshotTr = student?.nameTr,
      ),
    )
  }

  override suspend fun sendMessage(
    centerId: String,
    recipientText: String,
    bodyText: String,
  ) {
    if (bodyText.isBlank()) return
    val trimmedRecipient = recipientText.trim()
    val trimmedBody = bodyText.trim()
    val targetType =
      if (trimmedRecipient.isBlank()) {
        com.example.model.MessageTargetType.ALL_USERS
      } else {
        com.example.model.MessageTargetType.ALL_STUDENTS
      }
    messagingOps.sendStructuredMessage(
      request =
        SendMessageRequest(
          centerId = centerId,
          senderUserId = "manager",
          senderRole = UserRole.MANAGER,
          targetType = targetType,
          title = trimmedRecipient,
          body = trimmedBody,
        ),
      canSendMessages = true,
    )
  }

  override suspend fun sendStructuredMessage(
    request: SendMessageRequest,
    actorDisplayNameAr: String,
    actorDisplayNameTr: String,
    canSendMessages: Boolean,
  ): Result<AcademyMessage> =
    messagingOps.sendStructuredMessage(
      request = request,
      actorDisplayNameAr = actorDisplayNameAr,
      actorDisplayNameTr = actorDisplayNameTr,
      canSendMessages = canSendMessages,
    )

  override suspend fun editMessage(
    centerId: String,
    messageId: String,
    newTitle: String,
    newBody: String,
    reason: String,
    performedBy: String,
    canSendMessages: Boolean,
  ): Result<AcademyMessage> =
    messagingOps.editMessage(
      centerId = centerId,
      messageId = messageId,
      newTitle = newTitle,
      newBody = newBody,
      reason = reason,
      performedBy = performedBy,
      canSendMessages = canSendMessages,
    )

  override suspend fun deleteMessage(
    centerId: String,
    messageId: String,
    reason: String,
    performedBy: String,
    canSendMessages: Boolean,
  ): Result<Unit> =
    messagingOps.deleteMessage(
      centerId = centerId,
      messageId = messageId,
      reason = reason,
      performedBy = performedBy,
      canSendMessages = canSendMessages,
    )

  override suspend fun markMessageAsRead(
    centerId: String,
    messageId: String,
    recipientType: MessageRecipientType,
    recipientId: String,
    nowEpochMs: Long,
  ): Result<Boolean> =
    messagingOps.markMessageAsRead(
      centerId = centerId,
      messageId = messageId,
      recipientType = recipientType,
      recipientId = recipientId,
      nowEpochMs = nowEpochMs,
    )

  override fun observeDirectConversations(
    centerId: String,
    role: UserRole,
    entityId: String,
  ): Flow<List<DirectConversation>> =
    messagingOps.observeDirectConversations(centerId, role, entityId)

  override fun observeDirectMessages(
    centerId: String,
    conversationId: String,
  ): Flow<List<DirectMessage>> =
    messagingOps.observeDirectMessages(centerId, conversationId)

  override suspend fun getConversationWithMessages(
    centerId: String,
    conversationId: String,
    role: UserRole,
    entityId: String,
  ): Result<DirectConversation> =
    messagingOps.getConversationWithMessages(centerId, conversationId, role, entityId)

  override suspend fun startConversation(
    request: StartConversationRequest,
  ): Result<DirectConversation> =
    messagingOps.startConversation(request)

  override suspend fun openOrCreateParticipantConversation(
    centerId: String,
    participantRole: UserRole,
    participantEntityId: String,
    actorRole: UserRole,
    actorUserId: String,
    canSendMessages: Boolean,
  ): Result<DirectConversation> =
    messagingOps.openOrCreateParticipantConversation(
      centerId = centerId,
      participantRole = participantRole,
      participantEntityId = participantEntityId,
      actorRole = actorRole,
      actorUserId = actorUserId,
      canSendMessages = canSendMessages,
    )

  override suspend fun sendConversationReply(
    request: SendConversationReplyRequest,
  ): Result<DirectMessage> =
    messagingOps.sendConversationReply(request)

  override suspend fun updateConversationStatus(
    centerId: String,
    conversationId: String,
    newStatus: ConversationStatus,
    actorRole: UserRole,
    actorId: String,
  ): Result<DirectConversation> =
    messagingOps.updateConversationStatus(centerId, conversationId, newStatus, actorRole, actorId)

  override suspend fun markConversationAsRead(
    centerId: String,
    conversationId: String,
    readerRole: UserRole,
    readerEntityId: String,
  ): Result<Unit> =
    messagingOps.markConversationAsRead(centerId, conversationId, readerRole, readerEntityId)

  override suspend fun editDirectMessage(
    request: EditDirectMessageRequest,
  ): Result<DirectMessage> =
    messagingOps.editDirectMessage(request)

  override suspend fun softDeleteDirectMessage(
    request: DeleteDirectMessageRequest,
  ): Result<DirectMessage> =
    messagingOps.softDeleteDirectMessage(request)

  override suspend fun getDirectMessageAuditLogs(
    centerId: String,
    messageId: String,
    actorRole: UserRole,
  ): Result<List<DirectMessageAuditLog>> =
    messagingOps.getDirectMessageAuditLogs(centerId, messageId, actorRole)

  override suspend fun recordUserActivity(
    centerId: String,
    userId: String,
    userRole: UserRole,
    timestampEpochMs: Long,
  ) = messagingOps.recordUserActivity(centerId, userId, userRole, timestampEpochMs)

  override fun observeUserActivityByCenter(centerId: String): Flow<List<UserActivityRecord>> =
    messagingOps.observeUserActivityByCenter(centerId)

  override suspend fun saveStory(
    request: SaveStoryRequest,
    canManageContent: Boolean,
  ): Result<AcademyStory> =
    contentOps.saveStory(request = request, canManageContent = canManageContent)

  override suspend fun approveStory(
    centerId: String,
    storyId: String,
    canManageContent: Boolean,
  ): Result<AcademyStory> =
    contentOps.approveStory(
      centerId = centerId,
      storyId = storyId,
      canManageContent = canManageContent,
    )

  override fun observeActiveStoriesAt(
    centerId: String,
    nowEpochMs: Long,
  ): Flow<List<AcademyStory>> =
    commDao.observeActiveStoriesAt(centerId, nowEpochMs).map { list ->
      list.map { it.toDomain() }
    }

  override fun observeStoryPublishingSettings(centerId: String): Flow<StoryPublishingSettings> =
    contentOps.observeStoryPublishingSettings(centerId)

  override suspend fun getStoryPublishingSettings(centerId: String): StoryPublishingSettings =
    contentOps.getStoryPublishingSettings(centerId)

  override suspend fun updateStoryPublishingSettings(
    centerId: String,
    coachMode: StoryPublishMode,
    studentMode: StoryPublishMode,
    actorUserId: String,
    canManageContent: Boolean,
  ): Result<StoryPublishingSettings> =
    contentOps.updateStoryPublishingSettings(
      centerId = centerId,
      coachMode = coachMode,
      studentMode = studentMode,
      actorUserId = actorUserId,
      canManageContent = canManageContent,
    )

  override fun observeViewedStoryIds(centerId: String, viewerUserId: String): Flow<Set<String>> =
    contentOps.observeViewedStoryIds(centerId, viewerUserId)

  override fun observeStoryViewCounts(centerId: String): Flow<Map<String, Int>> =
    contentOps.observeStoryViewCounts(centerId)

  override suspend fun markStoryViewed(
    centerId: String,
    storyId: String,
    viewerUserId: String,
  ): Result<Unit> =
    contentOps.markStoryViewed(centerId, storyId, viewerUserId)

  override suspend fun getStoryViewCount(
    centerId: String,
    storyId: String,
    requesterUserId: String,
    canManageContent: Boolean,
  ): Result<Int> =
    contentOps.getStoryViewCount(centerId, storyId, requesterUserId, canManageContent)

  override suspend fun getStoryViewers(
    centerId: String,
    storyId: String,
    requesterUserId: String,
    canManageContent: Boolean,
  ): Result<List<com.example.model.StoryViewerInfo>> =
    contentOps.getStoryViewers(centerId, storyId, requesterUserId, canManageContent)

  override suspend fun archiveStory(
    centerId: String,
    storyId: String,
    canManageContent: Boolean,
  ): Result<AcademyStory> =
    contentOps.archiveStory(
      centerId = centerId,
      storyId = storyId,
      canManageContent = canManageContent,
    )

  override suspend fun restoreStory(
    centerId: String,
    storyId: String,
    newExpiresAtDateIso: String?,
    referenceDateIso: String,
    canManageContent: Boolean,
  ): Result<AcademyStory> =
    contentOps.restoreStory(
      centerId = centerId,
      storyId = storyId,
      newExpiresAtDateIso = newExpiresAtDateIso,
      referenceDateIso = referenceDateIso,
      canManageContent = canManageContent,
    )

  override suspend fun deleteStory(
    centerId: String,
    storyId: String,
    canManageContent: Boolean,
    requesterUserId: String,
  ): Result<Unit> =
    contentOps.deleteStory(
      centerId = centerId,
      storyId = storyId,
      canManageContent = canManageContent,
      requesterUserId = requesterUserId,
    )

  override suspend fun saveAchievement(
    request: SaveAchievementRequest,
    canManageContent: Boolean,
  ): Result<Achievement> =
    contentOps.saveAchievement(request = request, canManageContent = canManageContent)

  override suspend fun setAchievementPublishStatus(
    centerId: String,
    achievementId: String,
    newStatus: AchievementPublishStatus,
    canManageContent: Boolean,
  ): Result<Achievement> =
    contentOps.setAchievementPublishStatus(
      centerId = centerId,
      achievementId = achievementId,
      newStatus = newStatus,
      canManageContent = canManageContent,
    )

  override suspend fun deleteAchievement(
    centerId: String,
    achievementId: String,
    canManageContent: Boolean,
  ): Result<Unit> =
    contentOps.deleteAchievement(
      centerId = centerId,
      achievementId = achievementId,
      canManageContent = canManageContent,
    )

  override suspend fun getOrEnsureAcademyQrPair(centerId: String): AcademyQrPair =
    attendanceOps.ensureAcademyQrTokens(centerId = centerId)

  override suspend fun regenerateAcademyQrToken(
    centerId: String,
    type: QrTokenType,
    performedBy: String,
  ): Result<AcademyQrPair> =
    attendanceOps.regenerateAcademyQrToken(
      centerId = centerId,
      type = type,
      performedBy = performedBy,
    )

  override suspend fun prepareCourseQrToken(
    centerId: String,
    courseId: String,
    sessionId: String?,
    performedBy: String,
  ): Result<CourseQrTokenBlueprint> =
    attendanceOps.prepareCourseQrToken(
      centerId = centerId,
      courseId = courseId,
      sessionId = sessionId,
      performedBy = performedBy,
    )

  override suspend fun checkInStudentWithQr(
    centerId: String,
    studentId: String,
    rawQrInput: String,
    nowEpochMs: Long,
    referenceDateIso: String,
  ): Result<AcademyAttendanceLog> =
    attendanceOps.checkInWithQr(
      centerId = centerId,
      studentId = studentId,
      rawQrInput = rawQrInput,
      nowEpochMs = nowEpochMs,
      referenceDateIso = referenceDateIso,
    )

  override suspend fun checkOutStudentWithQr(
    centerId: String,
    studentId: String,
    rawQrInput: String,
    nowEpochMs: Long,
    referenceDateIso: String,
  ): Result<AcademyAttendanceLog> =
    attendanceOps.checkOutWithQr(
      centerId = centerId,
      studentId = studentId,
      rawQrInput = rawQrInput,
      nowEpochMs = nowEpochMs,
      referenceDateIso = referenceDateIso,
    )

  override suspend fun correctGeneralAttendance(
    centerId: String,
    attendanceId: String,
    newStatus: GeneralAttendanceStatus,
    newCheckInTime: String,
    newCheckOutTime: String?,
    reason: String,
    performedBy: String,
    canCorrect: Boolean,
    performedByRole: String,
  ): Result<AcademyAttendanceLog> =
    attendanceOps.correctGeneralAttendance(
      centerId = centerId,
      attendanceId = attendanceId,
      newStatus = newStatus,
      newCheckInTime = newCheckInTime,
      newCheckOutTime = newCheckOutTime,
      reason = reason,
      performedBy = performedBy,
      canCorrect = canCorrect,
      performedByRole = performedByRole,
    )

  override suspend fun correctCourseAttendance(
    centerId: String,
    recordId: String,
    newStatus: AttendanceStatus,
    newCheckInTime: String,
    reason: String,
    performedBy: String,
    canConfirm: Boolean,
    performedByRole: String,
    gracePeriodElapsed: Boolean,
  ): Result<AttendanceRecord> =
    attendanceOps.correctCourseAttendance(
      centerId = centerId,
      recordId = recordId,
      newStatus = newStatus,
      newCheckInTime = newCheckInTime,
      reason = reason,
      performedBy = performedBy,
      canConfirm = canConfirm,
      performedByRole = performedByRole,
      gracePeriodElapsed = gracePeriodElapsed,
    )

  override suspend fun saveAttendanceSettings(
    settings: AttendanceSettings,
    canManage: Boolean,
    performedBy: String,
  ): Result<AttendanceSettings> =
    attendanceOps.saveAttendanceSettings(
      settings = settings,
      canManage = canManage,
      performedBy = performedBy,
    )

  override suspend fun recordCourseAttendanceWithQr(
    centerId: String,
    studentId: String,
    rawQrInput: String,
  ): Result<AttendanceRecord> =
    attendanceOps.recordCourseAttendanceWithQr(
      centerId = centerId,
      studentId = studentId,
      rawQrInput = rawQrInput,
    )

  override suspend fun addStudentNote(
    centerId: String,
    studentId: String,
    title: String,
    details: String,
    authorUserId: String,
    authorName: String,
    authorRole: String,
    canWrite: Boolean,
    visibleToStudent: Boolean,
  ): Result<StudentNote> =
    attendanceOps.addStudentNote(
      centerId = centerId,
      studentId = studentId,
      title = title,
      details = details,
      authorUserId = authorUserId,
      authorName = authorName,
      authorRole = authorRole,
      canWrite = canWrite,
      visibleToStudent = visibleToStudent,
    )

  override suspend fun editStudentNote(
    centerId: String,
    noteId: String,
    newTitle: String,
    newDetails: String,
    reason: String,
    editedByUserId: String,
    editedByName: String,
    editedByRole: String,
    canEdit: Boolean,
    visibleToStudent: Boolean?,
  ): Result<StudentNote> =
    attendanceOps.editStudentNote(
      centerId = centerId,
      noteId = noteId,
      newTitle = newTitle,
      newDetails = newDetails,
      reason = reason,
      editedByUserId = editedByUserId,
      editedByName = editedByName,
      editedByRole = editedByRole,
      canEdit = canEdit,
      visibleToStudent = visibleToStudent,
    )

  override suspend fun getCoachProfileAuthorized(
    actor: SessionActor,
    centerId: String,
    coachId: String,
  ): Result<CoachProfileDetails> =
    profileOps.getCoachProfileAuthorized(actor, centerId, coachId)

  override suspend fun saveCoachProfileDetails(
    actor: SessionActor,
    details: CoachProfileDetails,
    reason: String,
  ): Result<CoachProfileDetails> =
    profileOps.saveCoachProfileDetails(actor, details, reason)

  override suspend fun addCoachDocument(
    actor: SessionActor,
    centerId: String,
    coachId: String,
    title: String,
    docType: CoachDocumentType,
    relativePath: String,
    mimeType: String,
    issueDateIso: String,
    notes: String,
  ): Result<CoachDocument> =
    profileOps.addCoachDocument(
      actor = actor,
      centerId = centerId,
      coachId = coachId,
      title = title,
      docType = docType,
      relativePath = relativePath,
      mimeType = mimeType,
      issueDateIso = issueDateIso,
      notes = notes,
    )

  override suspend fun deleteCoachDocument(
    actor: SessionActor,
    centerId: String,
    documentId: String,
    reason: String,
  ): Result<Unit> =
    profileOps.deleteCoachDocument(actor, centerId, documentId, reason)

  override suspend fun addCoachEvaluation(
    actor: SessionActor,
    centerId: String,
    coachId: String,
    rating: Int,
    summary: String,
    strengths: String,
    improvements: String,
    evaluationDateIso: String,
  ): Result<CoachEvaluation> =
    profileOps.addCoachEvaluation(
      actor = actor,
      centerId = centerId,
      coachId = coachId,
      rating = rating,
      summary = summary,
      strengths = strengths,
      improvements = improvements,
      evaluationDateIso = evaluationDateIso,
    )

  override suspend fun updateStudentNoteVisibility(
    actor: SessionActor,
    centerId: String,
    noteId: String,
    visibleToStudent: Boolean,
  ): Result<StudentNote> =
    profileOps.updateStudentNoteVisibility(actor, centerId, noteId, visibleToStudent)

  override suspend fun submitStudentProfileEditRequest(
    actor: SessionActor,
    request: StudentProfileEditRequest,
  ): Result<StudentProfileEditRequest> =
    profileOps.submitStudentProfileEditRequest(actor, request)

  override suspend fun reviewStudentProfileEditRequest(
    actor: SessionActor,
    centerId: String,
    requestId: String,
    approve: Boolean,
    reviewNote: String,
  ): Result<StudentProfileEditRequest> =
    profileOps.reviewStudentProfileEditRequest(actor, centerId, requestId, approve, reviewNote)

  override suspend fun saveCourseFull(
    centerId: String,
    existingCourseId: String?,
    title: BilingualText,
    discipline: CourseDiscipline,
    coachId: String?,
    level: BilingualText,
    scheduleSummary: BilingualText,
    capacity: Int,
    monthlyPrice: Int,
    description: BilingualText,
    imageUri: String?,
    durationMonths: Int,
    ageGroup: BilingualText,
    status: CourseStatus,
    isPublishedForEnrollment: Boolean,
    allowWaitlist: Boolean,
    primaryGroupName: BilingualText?,
    primarySessionDayIndex: Int,
    primarySessionTimeRange: String,
    primarySessionHall: BilingualText,
    reasonForCoachChange: String,
    performedBy: String,
    canManageCourses: Boolean,
    specializationId: String?,
    inlineSpecializationName: String?,
    ageCategoryId: String?,
    inlineAgeCategoryName: String?,
    startDateIso: String,
    endDateIso: String,
    weeklySlotDrafts: List<WeeklyScheduleSlotDraft>?,
    requireQualifiedCoach: Boolean,
    clearImage: Boolean,
  ): Result<Course> =
    courseCoachOps.saveCourseFull(
      centerId = centerId,
      existingCourseId = existingCourseId,
      title = title,
      discipline = discipline,
      coachId = coachId,
      level = level,
      scheduleSummary = scheduleSummary,
      capacity = capacity,
      monthlyPrice = monthlyPrice,
      description = description,
      imageUri = imageUri,
      durationMonths = durationMonths,
      ageGroup = ageGroup,
      status = status,
      isPublishedForEnrollment = isPublishedForEnrollment,
      allowWaitlist = allowWaitlist,
      primaryGroupName = primaryGroupName,
      primarySessionDayIndex = primarySessionDayIndex,
      primarySessionTimeRange = primarySessionTimeRange,
      primarySessionHall = primarySessionHall,
      reasonForCoachChange = reasonForCoachChange,
      performedBy = performedBy,
      canManageCourses = canManageCourses,
      specializationId = specializationId,
      inlineSpecializationName = inlineSpecializationName,
      ageCategoryId = ageCategoryId,
      inlineAgeCategoryName = inlineAgeCategoryName,
      startDateIso = startDateIso,
      endDateIso = endDateIso,
      weeklySlotDrafts = weeklySlotDrafts,
      requireQualifiedCoach = requireQualifiedCoach,
      clearImage = clearImage,
    )

  override suspend fun setCourseStatus(
    centerId: String,
    courseId: String,
    status: CourseStatus,
    isPublishedForEnrollment: Boolean,
    canManageCourses: Boolean,
  ): Result<Course> =
    courseCoachOps.setCourseStatus(
      centerId = centerId,
      courseId = courseId,
      status = status,
      isPublishedForEnrollment = isPublishedForEnrollment,
      canManageCourses = canManageCourses,
    )

  override suspend fun assignCoachToTarget(
    centerId: String,
    targetType: CoachAssignmentTargetType,
    targetId: String,
    newCoachId: String,
    reason: String,
    performedBy: String,
    canManage: Boolean,
  ): Result<Unit> =
    courseCoachOps.assignCoachToTarget(
      centerId = centerId,
      targetType = targetType,
      targetId = targetId,
      newCoachId = newCoachId,
      reason = reason,
      performedBy = performedBy,
      canManage = canManage,
    )

  override suspend fun submitEnrollmentRequest(
    centerId: String,
    studentId: String,
    courseId: String,
    groupId: String?,
    studentNote: String,
  ): Result<CourseEnrollmentRequest> =
    enrollmentRequestOps.submitEnrollmentRequest(
      centerId = centerId,
      studentId = studentId,
      courseId = courseId,
      groupId = groupId,
      studentNote = studentNote,
    )

  override suspend fun approveEnrollmentRequest(
    centerId: String,
    requestId: String,
    groupIdOverride: String?,
    adminNote: String,
    performedBy: String,
    canManage: Boolean,
    referenceDateIso: String,
  ): Result<CourseEnrollmentRequest> =
    enrollmentRequestOps.approveEnrollmentRequest(
      centerId = centerId,
      requestId = requestId,
      groupIdOverride = groupIdOverride,
      adminNote = adminNote,
      performedBy = performedBy,
      canManage = canManage,
      referenceDateIso = referenceDateIso,
    )

  override suspend fun rejectEnrollmentRequest(
    centerId: String,
    requestId: String,
    rejectionReason: String,
    adminNote: String,
    performedBy: String,
    canManage: Boolean,
  ): Result<CourseEnrollmentRequest> =
    enrollmentRequestOps.rejectEnrollmentRequest(
      centerId = centerId,
      requestId = requestId,
      rejectionReason = rejectionReason,
      adminNote = adminNote,
      performedBy = performedBy,
      canManage = canManage,
    )

  override suspend fun waitlistEnrollmentRequest(
    centerId: String,
    requestId: String,
    adminNote: String,
    performedBy: String,
    canManage: Boolean,
  ): Result<CourseEnrollmentRequest> =
    enrollmentRequestOps.waitlistEnrollmentRequest(
      centerId = centerId,
      requestId = requestId,
      adminNote = adminNote,
      performedBy = performedBy,
      canManage = canManage,
    )

  override suspend fun cancelEnrollmentRequest(
    centerId: String,
    requestId: String,
    actingStudentId: String?,
    canManage: Boolean,
    reason: String,
    performedBy: String,
  ): Result<CourseEnrollmentRequest> =
    enrollmentRequestOps.cancelEnrollmentRequest(
      centerId = centerId,
      requestId = requestId,
      actingStudentId = actingStudentId,
      canManage = canManage,
      reason = reason,
      performedBy = performedBy,
    )

  override suspend fun markSectionNotificationRead(centerId: String, notificationId: String) =
    enrollmentRequestOps.markSectionNotificationRead(centerId, notificationId)

  override suspend fun markAllSectionNotificationsRead(
    centerId: String,
    role: UserRole,
    recipientEntityId: String?,
  ) = enrollmentRequestOps.markAllSectionNotificationsRead(centerId, role, recipientEntityId)

  override suspend fun saveSpecialization(
    centerId: String,
    existingId: String?,
    name: BilingualText,
    legacyDiscipline: CourseDiscipline?,
    canManage: Boolean,
  ): Result<Specialization> =
    specSchedOps.saveSpecialization(centerId, existingId, name, legacyDiscipline, canManage)

  override suspend fun setSpecializationArchived(
    centerId: String,
    specializationId: String,
    archived: Boolean,
    canManage: Boolean,
  ): Result<Specialization> =
    specSchedOps.setSpecializationArchived(centerId, specializationId, archived, canManage)

  override suspend fun saveAgeCategory(
    centerId: String,
    existingId: String?,
    name: BilingualText,
    minAge: Int?,
    maxAge: Int?,
    canManage: Boolean,
  ): Result<AgeCategory> =
    specSchedOps.saveAgeCategory(centerId, existingId, name, minAge, maxAge, canManage)

  override suspend fun setAgeCategoryArchived(
    centerId: String,
    ageCategoryId: String,
    archived: Boolean,
    canManage: Boolean,
  ): Result<AgeCategory> =
    specSchedOps.setAgeCategoryArchived(centerId, ageCategoryId, archived, canManage)

  override suspend fun saveWeeklyScheduleSlot(
    centerId: String,
    courseId: String,
    existingSlotId: String?,
    groupId: String?,
    coachIdOverride: String?,
    dayIndex: Int,
    startMinuteOfDay: Int,
    endMinuteOfDay: Int,
    hall: BilingualText,
    reason: String,
    performedBy: String,
    canManage: Boolean,
  ): Result<WeeklyScheduleSlot> =
    specSchedOps.saveWeeklyScheduleSlot(
      centerId = centerId,
      courseId = courseId,
      existingSlotId = existingSlotId,
      groupId = groupId,
      coachIdOverride = coachIdOverride,
      dayIndex = dayIndex,
      startMinuteOfDay = startMinuteOfDay,
      endMinuteOfDay = endMinuteOfDay,
      hall = hall,
      reason = reason,
      performedBy = performedBy,
      canManage = canManage,
    )

  override suspend fun deleteWeeklyScheduleSlot(
    centerId: String,
    slotId: String,
    reason: String,
    performedBy: String,
    canManage: Boolean,
  ): Result<Unit> =
    specSchedOps.deleteWeeklyScheduleSlot(centerId, slotId, reason, performedBy, canManage)

  override suspend fun recordOrExecuteActualClassSession(
    centerId: String,
    courseId: String,
    groupId: String?,
    slotId: String?,
    coachIdOverride: String?,
    sessionDateIso: String,
    startMinuteOfDay: Int,
    endMinuteOfDay: Int,
    hall: BilingualText,
    markExecuted: Boolean,
    approvedForPay: Boolean,
    notes: String,
    performedBy: String,
    canManage: Boolean,
  ): Result<ActualClassSession> =
    specSchedOps.recordOrExecuteActualClassSession(
      centerId = centerId,
      courseId = courseId,
      groupId = groupId,
      slotId = slotId,
      coachIdOverride = coachIdOverride,
      sessionDateIso = sessionDateIso,
      startMinuteOfDay = startMinuteOfDay,
      endMinuteOfDay = endMinuteOfDay,
      hall = hall,
      markExecuted = markExecuted,
      approvedForPay = approvedForPay,
      notes = notes,
      performedBy = performedBy,
      canManage = canManage,
    )

  override suspend fun markActualSessionExecuted(
    centerId: String,
    actualSessionId: String,
    approvedForPay: Boolean,
    notes: String,
    performedBy: String,
    canManage: Boolean,
  ): Result<ActualClassSession> =
    specSchedOps.markActualSessionExecuted(
      centerId = centerId,
      actualSessionId = actualSessionId,
      approvedForPay = approvedForPay,
      notes = notes,
      performedBy = performedBy,
      canManage = canManage,
    )

  override suspend fun overrideSingleOccurrence(
    centerId: String,
    actualSessionId: String?,
    slotId: String?,
    originalDateIso: String?,
    newDateIso: String,
    newStartMinuteOfDay: Int,
    newEndMinuteOfDay: Int,
    newCoachId: String?,
    hall: BilingualText?,
    reason: String,
    performedBy: String,
    canManage: Boolean,
  ): Result<ActualClassSession> =
    specSchedOps.overrideSingleOccurrence(
      centerId = centerId,
      actualSessionId = actualSessionId,
      slotId = slotId,
      originalDateIso = originalDateIso,
      newDateIso = newDateIso,
      newStartMinuteOfDay = newStartMinuteOfDay,
      newEndMinuteOfDay = newEndMinuteOfDay,
      newCoachId = newCoachId,
      hall = hall,
      reason = reason,
      performedBy = performedBy,
      canManage = canManage,
    )

  override suspend fun cancelSingleOccurrence(
    centerId: String,
    actualSessionId: String?,
    slotId: String?,
    sessionDateIso: String?,
    reason: String,
    performedBy: String,
    canManage: Boolean,
  ): Result<ActualClassSession> =
    specSchedOps.cancelSingleOccurrence(
      centerId = centerId,
      actualSessionId = actualSessionId,
      slotId = slotId,
      sessionDateIso = sessionDateIso,
      reason = reason,
      performedBy = performedBy,
      canManage = canManage,
    )

  override suspend fun saveCoachAgreement(
    centerId: String,
    existingAgreementId: String?,
    coachId: String,
    paymentType: CoachPaymentType,
    monthlyFixedAmount: Int,
    percentageBps: Int,
    perSessionAmount: Int,
    eligibleCourseIds: List<String>,
    startDateIso: String,
    endDateIso: String,
    notes: String,
    canManageFinance: Boolean,
    editMode: CoachAgreementEditMode,
    confirmRecalculate: Boolean,
    recalculatePeriodKey: String?,
  ): Result<CoachFinancialAgreement> =
    coachFinanceOps.saveAgreement(
      centerId = centerId,
      existingAgreementId = existingAgreementId,
      coachId = coachId,
      paymentType = paymentType,
      monthlyFixedAmount = monthlyFixedAmount,
      percentageBps = percentageBps,
      perSessionAmount = perSessionAmount,
      eligibleCourseIds = eligibleCourseIds,
      startDateIso = startDateIso,
      endDateIso = endDateIso,
      notes = notes,
      canManageFinance = canManageFinance,
      editMode = editMode,
      confirmRecalculate = confirmRecalculate,
      recalculatePeriodKey = recalculatePeriodKey,
    )

  override suspend fun calculateCoachAccruals(
    centerId: String,
    periodKey: String,
    periodStartIso: String,
    periodEndIso: String,
    coachIdFilter: String?,
    canManageFinance: Boolean,
  ): Result<List<CoachAccrual>> =
    coachFinanceOps.calculatePeriodAccruals(
      centerId = centerId,
      periodKey = periodKey,
      periodStartIso = periodStartIso,
      periodEndIso = periodEndIso,
      coachIdFilter = coachIdFilter,
      canManageFinance = canManageFinance,
    )

  override suspend fun approveCoachAccrual(
    centerId: String,
    accrualId: String,
    canManageFinance: Boolean,
  ): Result<CoachAccrual> =
    coachFinanceOps.approveAccrual(centerId, accrualId, canManageFinance)

  override suspend fun lockCoachAccrual(
    centerId: String,
    accrualId: String,
    performedBy: String,
    canManageFinance: Boolean,
  ): Result<CoachAccrual> =
    coachFinanceOps.lockAccrual(centerId, accrualId, performedBy, canManageFinance)

  override suspend fun addPostLockAdjustment(
    centerId: String,
    accrualId: String,
    deltaAmount: Int,
    reason: String,
    performedBy: String,
    canManageFinance: Boolean,
  ): Result<CoachAccrual> =
    coachFinanceOps.addPostLockAdjustment(
      centerId = centerId,
      accrualId = accrualId,
      deltaAmount = deltaAmount,
      reason = reason,
      performedBy = performedBy,
      canManageFinance = canManageFinance,
    )

  override suspend fun recordCoachPayout(
    centerId: String,
    accrualId: String,
    amount: Int,
    paymentMethod: PaymentMethod,
    payoutDateIso: String,
    idempotencyKey: String,
    notes: String,
    performedBy: String,
    canManageFinance: Boolean,
  ): Result<CoachPayout> =
    coachFinanceOps.recordCoachPayout(
      centerId = centerId,
      accrualId = accrualId,
      amount = amount,
      paymentMethod = paymentMethod,
      payoutDateIso = payoutDateIso,
      idempotencyKey = idempotencyKey,
      notes = notes,
      performedBy = performedBy,
      canManageFinance = canManageFinance,
    )

  override suspend fun saveCoachRewardOrGift(
    centerId: String,
    coachId: String,
    rewardType: CoachRewardType,
    title: String,
    description: String,
    estimatedValue: Int?,
    awardDateIso: String,
    reason: String,
    notes: String,
    markDeliveredNow: Boolean,
    recordedBy: String,
    canManageFinance: Boolean,
  ): Result<CoachRewardOrGift> =
    coachFinanceOps.saveRewardOrGift(
      centerId = centerId,
      coachId = coachId,
      rewardType = rewardType,
      title = title,
      description = description,
      estimatedValue = estimatedValue,
      awardDateIso = awardDateIso,
      reason = reason,
      notes = notes,
      markDeliveredNow = markDeliveredNow,
      recordedBy = recordedBy,
      canManageFinance = canManageFinance,
    )

  override suspend fun markCoachRewardDelivered(
    centerId: String,
    rewardId: String,
    deliveredDateIso: String,
    performedBy: String,
    canManageFinance: Boolean,
  ): Result<CoachRewardOrGift> =
    coachFinanceOps.markRewardDelivered(centerId, rewardId, deliveredDateIso, performedBy, canManageFinance)

  override suspend fun cancelAndDeleteCoachReward(
    centerId: String,
    rewardId: String,
    reason: String,
    canManageFinance: Boolean,
  ): Result<Unit> =
    coachFinanceOps.cancelAndDeleteReward(centerId, rewardId, reason, canManageFinance)

  override suspend fun resetDefaultCenter(actor: SessionActor) {
    requireManagerActor(actor, SampleAcademyData.DEFAULT_CENTER_ID).getOrThrow()
    database.resetDefaultCenterToSeed()
    attendanceOps.ensureAcademyQrTokens(SampleAcademyData.DEFAULT_CENTER_ID)
  }
}
