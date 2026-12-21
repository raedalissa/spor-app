package com.example.ui.viewmodel

import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.preferences.AppSettingsState
import com.example.data.repository.AcademyRepository
import com.example.data.repository.AuthException
import com.example.data.repository.AuthFailureReason
import com.example.data.repository.AuthSessionRepository
import com.example.data.repository.CenterSnapshot
import com.example.data.repository.CloudSyncStatus
import com.example.data.repository.LocalSessionAuthRepository
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.data.repository.StudentRegistrationValidationException
import com.example.data.repository.UnconfiguredCloudSyncGateway
import com.example.domain.DailyAcademySummaryCalculator
import com.example.domain.RegistrationDateCalculator
import com.example.domain.RegistrationValidationError
import com.example.domain.SubscriptionErrorCode
import com.example.domain.SubscriptionOperationException
import com.example.model.Academy
import com.example.model.AcademyAttendanceLog
import com.example.model.AcademyMessage
import com.example.model.AcademyPermissions
import com.example.model.AcademyProfile
import com.example.model.AcademyQrPair
import com.example.model.AcademyStory
import com.example.model.Achievement
import com.example.model.AchievementPublishStatus
import com.example.model.ActualClassSession
import com.example.model.ActualClassSessionStatus
import com.example.model.AgeCategory
import com.example.model.AppLanguage
import com.example.model.AttendanceAuditLog
import com.example.model.AttendanceDashboardMetrics
import com.example.model.AttendanceErrorCode
import com.example.model.AttendanceOperationException
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.BilingualText
import com.example.model.Coach
import com.example.model.CoachAccrual
import com.example.model.CoachAssignmentHistory
import com.example.model.CoachAssignmentTargetType
import com.example.model.CoachDestination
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
import com.example.model.ConversationStatus
import com.example.model.DeleteDirectMessageRequest
import com.example.model.DirectConversation
import com.example.model.DirectMessage
import com.example.model.EditDirectMessageRequest
import com.example.model.MessageErrorCode
import com.example.model.MessageException
import com.example.model.SendConversationReplyRequest
import com.example.model.SessionActor
import com.example.model.StartConversationRequest
import com.example.model.UserActivityRecord
import kotlinx.coroutines.Job
import com.example.model.Course
import com.example.model.CourseDiscipline
import com.example.model.CourseEnrollmentRequest
import com.example.model.CourseEnrollmentRequestItem
import com.example.model.CourseListItem
import com.example.model.CourseStatus
import com.example.model.Enrollment
import com.example.model.EnrollmentRequestAudit
import com.example.model.FinancialSummary
import com.example.model.FinancialTransaction
import com.example.model.GeneralAttendanceStatus
import com.example.model.ManagerDestination
import com.example.model.MonthlyFinancePoint
import com.example.model.PaymentMethod
import com.example.model.QrTokenRecord
import com.example.model.QrTokenType
import com.example.model.ReceivableReferenceType
import com.example.model.RenewalType
import com.example.model.computeStandaloneReceivables
import com.example.model.SaveAchievementRequest
import com.example.model.SaveStoryRequest
import com.example.model.ScheduleChangeLog
import com.example.model.ScheduleSessionItem
import com.example.model.SectionNotification
import com.example.model.ContentErrorCode
import com.example.model.ContentOperationException
import com.example.model.Specialization
import com.example.model.STORY_DISPLAY_DURATION_MS
import com.example.model.StoryPublishMode
import com.example.model.StoryPublishingSettings
import com.example.model.StoryViewerTimerState
import com.example.model.Student
import com.example.model.StudentListItem
import com.example.model.StudentProfileEditRequest
import com.example.model.StudentRegistrationRequest
import com.example.model.StudentRegistrationResult
import com.example.model.StudentTab
import com.example.model.Subscription
import com.example.model.SubscriptionRenewal
import com.example.model.SubscriptionStatus
import com.example.model.ThemePreference
import com.example.model.TimeDisplayFormat
import com.example.model.TrainingGroup
import com.example.model.TransactionAuditLog
import com.example.model.TransactionStatus
import com.example.model.TransactionType
import com.example.model.User
import com.example.model.UserRole
import com.example.model.WeeklyScheduleSlot
import com.example.model.WeeklyScheduleSlotDraft
import com.example.model.generateOpaqueId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AcademyUiState(
  val activeCenterId: String = SampleAcademyData.DEFAULT_CENTER_ID,
  val activeUserId: String = "",
  val language: AppLanguage = AppLanguage.AR,
  val themePreference: ThemePreference = ThemePreference.BLACK_GOLD,
  val timeDisplayFormat: TimeDisplayFormat = TimeDisplayFormat.HOUR_24,
  val isSetupComplete: Boolean = false,
  val isLoggedIn: Boolean = false,
  val mustChangePasswordRequired: Boolean = false,
  val managerAccountNeedsSetup: Boolean = false,
  val currentRole: UserRole = UserRole.MANAGER,
  val activeUser: User? = null,
  val managerDestination: ManagerDestination = ManagerDestination.DASHBOARD,
  val selectedDailySummaryDateIso: String = RegistrationDateCalculator.todayIso(),
  val coachDestination: CoachDestination = CoachDestination.DASHBOARD,
  val studentTab: StudentTab = StudentTab.HOME,
  val studentAttendanceScannerRequestNonce: Int = 0,
  val profile: Academy = SampleAcademyData.defaultProfile,
  val students: List<StudentListItem> = emptyList(),
  val courses: List<CourseListItem> = emptyList(),
  val discoverableCourses: List<CourseListItem> = emptyList(),
  val discoverableGroups: List<TrainingGroup> = emptyList(),
  val discoverableCoaches: List<Coach> = emptyList(),
  val schedule: List<ScheduleSessionItem> = emptyList(),
  val attendance: List<AttendanceRecord> = emptyList(),
  val academyAttendanceLogs: List<AcademyAttendanceLog> = emptyList(),
  val attendanceAuditLogs: List<AttendanceAuditLog> = emptyList(),
  val attendanceSettings: com.example.model.AttendanceSettings =
    com.example.model.AttendanceSettings(centerId = ""),
  val studentNotes: List<com.example.model.StudentNote> = emptyList(),
  val studentNoteAuditLogs: List<com.example.model.StudentNoteAuditLog> = emptyList(),
  val qrTokens: List<QrTokenRecord> = emptyList(),
  val academyQrPair: AcademyQrPair? = null,
  val qrLoading: Boolean = false,
  val qrLoadError: Boolean = false,
  val transactions: List<FinancialTransaction> = emptyList(),
  val coaches: List<Coach> = emptyList(),
  val groups: List<TrainingGroup> = emptyList(),
  val enrollments: List<Enrollment> = emptyList(),
  val subscriptions: List<Subscription> = emptyList(),
  val renewals: List<SubscriptionRenewal> = emptyList(),
  val auditLogs: List<TransactionAuditLog> = emptyList(),
  val financialSummary: FinancialSummary = FinancialSummary(),
  val monthlyFinance: List<MonthlyFinancePoint> = SampleAcademyData.monthlyFinance,
  val messages: List<AcademyMessage> = emptyList(),
  val achievements: List<Achievement> = emptyList(),
  val stories: List<AcademyStory> = emptyList(),
  val storyPublishingSettings: StoryPublishingSettings = StoryPublishingSettings(),
  val storyViewCounts: Map<String, Int> = emptyMap(),
  val viewedStoryIds: Set<String> = emptySet(),
  val storyViewerState: StoryViewerTimerState = StoryViewerTimerState(),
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
  val coachProfiles: List<CoachProfileDetails> = emptyList(),
  val coachDocuments: List<CoachDocument> = emptyList(),
  val coachEvaluations: List<CoachEvaluation> = emptyList(),
  val coachProfileAuditLogs: List<CoachProfileAuditLog> = emptyList(),
  val studentEditRequests: List<StudentProfileEditRequest> = emptyList(),
  val coachOwnFinance: CoachOwnFinanceSummary? = null,
  val directConversations: List<DirectConversation> = emptyList(),
  val activeConversationId: String? = null,
  val activeConversationMessages: List<DirectMessage> = emptyList(),
  val userActivities: List<UserActivityRecord> = emptyList(),
  val weeklyTrend: List<Pair<BilingualText, Int>> = SampleAcademyData.weeklyAttendanceTrend,
  val selectedScheduleDay: Int = 0,
  val selectedStoryForPreview: AcademyStory? = null,
  val registrationSubmitting: Boolean = false,
  val registrationErrors: List<RegistrationValidationError> = emptyList(),
  val lastRegistrationResult: StudentRegistrationResult? = null,
  val subscriptionSubmitting: Boolean = false,
  val subscriptionError: SubscriptionErrorCode? = null,
  val authSubmitting: Boolean = false,
  val authError: AuthFailureReason? = null,
  val settingsSaveSuccess: Boolean = false,
  val settingsSaveError: AuthFailureReason? = null,
  val cloudSyncStatus: CloudSyncStatus = CloudSyncStatus.UNCONFIGURED_USER_DECLINED,
  val isLoaded: Boolean = false,
  val isSessionInitialized: Boolean = false,
) {
  val permissions: AcademyPermissions
    get() = AcademyPermissions.forRole(currentRole)

  val totalStudentsCount: Int
    get() = students.size

  val presentTodayCount: Int
    get() =
      attendance.count { it.status == AttendanceStatus.PRESENT } +
        academyAttendanceLogs.count {
          it.dateIso == RegistrationDateCalculator.todayIso() &&
            (it.status == GeneralAttendanceStatus.OPEN ||
              it.status == GeneralAttendanceStatus.COMPLETED)
        }

  val lateTodayCount: Int
    get() = attendance.count { it.status == AttendanceStatus.LATE }

  val absentTodayCount: Int
    get() = attendance.count { it.status == AttendanceStatus.ABSENT }

  val attendanceDashboardMetrics: AttendanceDashboardMetrics
    get() {
      val todayIso = RegistrationDateCalculator.todayIso()
      val todayGateLogs = academyAttendanceLogs.filter { it.dateIso == todayIso }
      val openLogs = academyAttendanceLogs.filter { it.status == GeneralAttendanceStatus.OPEN }
      val currentlyInside = openLogs.size
      val completedToday = todayGateLogs.count { it.status == GeneralAttendanceStatus.COMPLETED }
      val gatePresentToday = todayGateLogs.map { it.studentId }.distinct().size
      val coursePresentToday =
        attendance.filter { it.status == AttendanceStatus.PRESENT }.map { it.studentId }.distinct().size
      return AttendanceDashboardMetrics(
        totalPresentToday = maxOf(gatePresentToday, gatePresentToday + coursePresentToday),
        currentlyInsideCount = currentlyInside,
        completedTodayCount = completedToday,
        lateSessionsCount = lateTodayCount,
        confirmedAbsentCount = absentTodayCount,
        openRecordsCount = openLogs.size,
      )
    }

  val activeStudentOpenAttendance: AcademyAttendanceLog?
    get() {
      val stuId = activeStudentProfile?.id ?: return null
      return academyAttendanceLogs.firstOrNull {
        it.studentId == stuId && it.status == GeneralAttendanceStatus.OPEN
      }
    }

  val expiringStudents: List<StudentListItem>
    get() =
      students.filter {
        it.subscriptionStatus == SubscriptionStatus.EXPIRING_SOON ||
          it.subscriptionStatus == SubscriptionStatus.EXPIRED
      }

  val totalIncome: Int
    get() =
      if (transactions.isNotEmpty()) {
        transactions
          .filter { it.type == TransactionType.INCOME && it.status == TransactionStatus.RECEIVED }
          .sumOf { it.amount }
      } else {
        financialSummary.actualIncome
      }

  val totalExpenses: Int
    get() =
      if (transactions.isNotEmpty()) {
        transactions
          .filter { it.type == TransactionType.EXPENSE && it.status != TransactionStatus.VOIDED }
          .sumOf { it.amount }
      } else {
        financialSummary.actualExpenses
      }

  val netBalance: Int
    get() = totalIncome - totalExpenses

  val courseIncome: Int
    get() =
      if (transactions.isNotEmpty()) {
        transactions
          .filter {
            it.type == TransactionType.INCOME &&
              it.status == TransactionStatus.RECEIVED &&
              !it.courseId.isNullOrBlank()
          }
          .sumOf { it.amount }
      } else {
        financialSummary.courseIncome
      }

  val generalIncome: Int
    get() =
      if (transactions.isNotEmpty()) {
        transactions
          .filter {
            it.type == TransactionType.INCOME &&
              it.status == TransactionStatus.RECEIVED &&
              it.courseId.isNullOrBlank()
          }
          .sumOf { it.amount }
      } else {
        financialSummary.generalIncome
      }

  val courseReceivables: Int
    get() =
      if (subscriptions.isNotEmpty() || transactions.isNotEmpty()) {
        subscriptions.sumOf { it.remainingAmount.coerceAtLeast(0) } +
          computeStandaloneReceivables(transactions)
            .filter { !it.transaction.courseId.isNullOrBlank() }
            .sumOf { it.remainingAmount }
      } else {
        financialSummary.courseReceivables
      }

  val generalReceivables: Int
    get() =
      if (transactions.isNotEmpty()) {
        computeStandaloneReceivables(transactions)
          .filter { it.transaction.courseId.isNullOrBlank() }
          .sumOf { it.remainingAmount }
      } else {
        financialSummary.generalReceivables
      }

  val totalReceivables: Int
    get() =
      if (subscriptions.isNotEmpty() || transactions.isNotEmpty()) {
        courseReceivables + generalReceivables
      } else {
        financialSummary.outstandingReceivables
      }

  val activeStudentProfile: StudentListItem?
    get() =
      if (currentRole == UserRole.STUDENT) {
        students.firstOrNull {
          it.student.userId == activeUserId ||
            (activeUser?.linkedEntityId != null && it.id == activeUser.linkedEntityId)
        }
      } else {
        null
      }

  val activeCoachProfile: Coach?
    get() =
      if (currentRole == UserRole.COACH) {
        coaches.firstOrNull {
          it.userId == activeUserId ||
            (activeUser?.linkedEntityId != null && it.coachId == activeUser.linkedEntityId)
        }
      } else {
        null
      }

  val unreadEnrollmentNotificationCount: Int
    get() = sectionNotifications.count { !it.isRead }

  val unreadMessagesCount: Int
    get() =
      when (currentRole) {
        UserRole.STUDENT,
        UserRole.COACH ->
          messages.count {
            (activeCenterId.isBlank() || it.centerId == activeCenterId) &&
              it.status != com.example.model.MessageStatus.DELETED &&
              !it.currentUserIsRead
          }
        UserRole.MANAGER ->
          // Manager sent/broadcast messages set `unread` based on recipient read status,
          // not incoming messages awaiting a manager reply. Real incoming unread messages
          // are tracked in `directConversations.unreadCountForManager`.
          0
      }

  val unreadIncomingConversationsCount: Int
    get() =
      directConversations
        .filter { activeCenterId.isBlank() || it.centerId == activeCenterId }
        .sumOf {
          when (currentRole) {
            UserRole.MANAGER -> it.unreadCountForManager
            UserRole.STUDENT, UserRole.COACH -> it.unreadCountForParticipant
          }
        }

  val totalUnreadMessagesAndConversationsCount: Int
    get() = unreadMessagesCount + unreadIncomingConversationsCount

  val canCreateStory: Boolean
    get() =
      permissions.canManageCommunityContent ||
        storyPublishingSettings.modeFor(currentRole) != StoryPublishMode.VIEW_ONLY

  val openEnrollmentRequestsCount: Int
    get() =
      enrollmentRequests.count {
        it.request.status == com.example.model.EnrollmentRequestStatus.PENDING ||
          it.request.status == com.example.model.EnrollmentRequestStatus.WAITLISTED
      }

  fun coachFinanceSummaryFor(coachId: String): CoachFinanceSummary {
    val accruals = coachAccruals.filter { it.coachId == coachId }
    val payouts = coachPayouts.filter { it.coachId == coachId }
    val rewards = coachRewards.filter { it.coachId == coachId }
    val gross = accruals.sumOf { it.grossAmount }
    val adj = accruals.sumOf { it.adjustedNetAmount }
    val net = accruals.sumOf { it.netPayableAmount }
    val paid = accruals.sumOf { it.paidAmount }
    val rem = accruals.sumOf { it.remainingAmount }
    val (monthStart, todayIso) = com.example.domain.ScheduledSessionExecutionResolver.currentMonthRange()
    val executed =
      com.example.domain.ScheduledSessionExecutionResolver.countEffectiveExecutedSessionsForCoach(
        centerId = activeCenterId,
        coachId = coachId,
        startDateIso = monthStart,
        endDateIso = todayIso,
        weeklySlots = weeklyScheduleSlots,
        actualSessions = actualClassSessions,
      )
    return CoachFinanceSummary(
      coachId = coachId,
      totalGrossEarned = gross,
      totalAdjustments = adj,
      totalNetPayable = net,
      totalPaidOut = maxOf(paid, payouts.sumOf { it.amount }),
      totalUnpaidPayables = rem,
      executedSessionsCount = executed,
      cashRewardsCount = rewards.count { it.rewardType.isCashAffecting },
      honoraryOrGiftsCount = rewards.count { !it.rewardType.isCashAffecting },
    )
  }
}

private data class NavUiState(
  val managerDestination: ManagerDestination = ManagerDestination.DASHBOARD,
  val selectedDailySummaryDateIso: String = RegistrationDateCalculator.todayIso(),
  val coachDestination: CoachDestination = CoachDestination.DASHBOARD,
  val studentTab: StudentTab = StudentTab.HOME,
  val studentAttendanceScannerRequestNonce: Int = 0,
  val selectedStoryForPreview: AcademyStory? = null,
  val registrationSubmitting: Boolean = false,
  val registrationErrors: List<RegistrationValidationError> = emptyList(),
  val lastRegistrationResult: StudentRegistrationResult? = null,
  val subscriptionSubmitting: Boolean = false,
  val subscriptionError: SubscriptionErrorCode? = null,
  val authSubmitting: Boolean = false,
  val authError: AuthFailureReason? = null,
  val settingsSaveSuccess: Boolean = false,
  val settingsSaveError: AuthFailureReason? = null,
  val qrLoading: Boolean = false,
  val qrLoadError: Boolean = false,
  val managerAccountRefreshTick: Int = 0,
  val activeConversationId: String? = null,
  val activeConversationMessages: List<DirectMessage> = emptyList(),
  val userActivities: List<UserActivityRecord> = emptyList(),
  val viewedStoryIds: Set<String> = emptySet(),
  val storyViewerState: StoryViewerTimerState = StoryViewerTimerState(),
  val startupSyncCompleted: Boolean = false,
)

class AcademyViewModel(
  private val academyRepository: AcademyRepository,
  private val authSessionRepository: AuthSessionRepository,
  private val persistLogoUri: suspend (String?, String) -> String? = { uri, _ -> uri },
  private val persistStudentPhotoUri: suspend (String?, String, String) -> String? = { uri, _, _ -> uri },
  private val persistCourseImageUri: suspend (String?, String, String) -> String? = { uri, _, _ -> uri },
  private val deleteManagedImageIfReplaced: (oldUri: String?, newUri: String?, folderName: String, centerId: String) -> Unit = { _, _, _, _ -> },
  private val savedStateHandle: SavedStateHandle? = null,
  private val monotonicClockMs: () -> Long = { SystemClock.elapsedRealtime() },
  private val wallClockMs: () -> Long = { System.currentTimeMillis() },
) : ViewModel() {

  private val navState = MutableStateFlow(NavUiState())
  private var activeConversationJob: Job? = null
  private var userActivityJob: Job? = null

  // Single authoritative story viewer timer state (never persist elapsedRealtime!)
  private var storyTimerJob: Job? = null
  private var storyTimerAnchorMonotonicMs: Long? = null
  private var storyTimerGeneration: Long = 0L
  private var storyTransitionLock: Boolean = false
  private var storyTickIntervalMs: Long = 50L
  private var fallbackStoriesPool: List<AcademyStory> = emptyList()

  init {
    viewModelScope.launch {
      try {
        val actualCenterId = authSessionRepository.syncActiveCenterIdIfNeeded()
        academyRepository.ensureSeeded(actualCenterId)
        val settings = authSessionRepository.currentSettings()
        if (settings.isLoggedIn && settings.activeRole == UserRole.MANAGER) {
          ensureQrInternal(actualCenterId)
        }
      } finally {
        navState.update { it.copy(startupSyncCompleted = true) }
      }
    }
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  val uiState: StateFlow<AcademyUiState> =
    authSessionRepository.settingsFlow
      .flatMapLatest { settings ->
        val resolvedUserFlow =
          if (settings.isLoggedIn && settings.activeUserId.isNotBlank()) {
            authSessionRepository.observeUser(settings.activeCenterId, settings.activeUserId)
          } else {
            flowOf(null)
          }

        resolvedUserFlow.flatMapLatest { activeUser ->
          val hasValidSession =
            settings.isLoggedIn &&
              activeUser != null &&
              activeUser.centerId == settings.activeCenterId
          val effectiveRole = activeUser?.role ?: settings.activeRole
          val activeStudentId =
            if (hasValidSession && effectiveRole == UserRole.STUDENT) {
              activeUser?.linkedEntityId ?: ""
            } else {
              ""
            }
          val restrictToStudentId =
            if (hasValidSession && effectiveRole == UserRole.STUDENT) {
              activeStudentId.ifBlank { "__unassigned__" }
            } else {
              null
            }
          val restrictToCoachId =
            if (hasValidSession && effectiveRole == UserRole.COACH) {
              (activeUser?.linkedEntityId ?: "").ifBlank { "__unassigned__" }
            } else {
              null
            }
          val isUnauthenticated =
            !hasValidSession ||
              (effectiveRole != UserRole.MANAGER &&
                effectiveRole != UserRole.COACH &&
                effectiveRole != UserRole.STUDENT)

          val viewedIdsFlow =
            if (hasValidSession && settings.activeCenterId.isNotBlank() && settings.activeUserId.isNotBlank()) {
              academyRepository.observeViewedStoryIds(settings.activeCenterId, settings.activeUserId)
            } else {
              flowOf(emptySet())
            }

          combine(
            academyRepository.observeCenterSnapshot(
              centerId = settings.activeCenterId,
              activeStudentId = activeStudentId,
              restrictToStudentId = restrictToStudentId,
              restrictToCoachId = restrictToCoachId,
              unauthenticated = isUnauthenticated,
            ),
            navState,
            authSessionRepository.cloudSyncStatus,
            viewedIdsFlow,
          ) { snapshot: CenterSnapshot, nav: NavUiState, syncStatus: CloudSyncStatus, persistedViewedIds: Set<String> ->
            val resolvedProfile =
              if (snapshot.profile.customLogoUri == null && settings.customLogoInternalPath != null) {
                snapshot.profile.copy(customLogoUri = settings.customLogoInternalPath)
              } else {
                snapshot.profile
              }
            val needsMgrSetup =
              !authSessionRepository.hasManagerPasswordConfigured(settings.activeCenterId)
            val mustChangePwd =
              settings.isLoggedIn &&
                (settings.activeRole == UserRole.STUDENT || settings.activeRole == UserRole.COACH) &&
                activeUser?.mustChangePassword == true

            buildUiState(
              settings = settings,
              activeUser = activeUser,
              mustChangePasswordRequired = mustChangePwd,
              managerAccountNeedsSetup = needsMgrSetup,
              snapshot = snapshot,
              resolvedProfile = resolvedProfile,
              nav = nav,
              syncStatus = syncStatus,
              persistedViewedIds = persistedViewedIds,
            )
          }
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AcademyUiState(),
      )

  private fun buildUiState(
    settings: AppSettingsState,
    activeUser: User?,
    mustChangePasswordRequired: Boolean,
    managerAccountNeedsSetup: Boolean,
    snapshot: CenterSnapshot,
    resolvedProfile: Academy,
    nav: NavUiState,
    syncStatus: CloudSyncStatus,
    persistedViewedIds: Set<String> = emptySet(),
  ): AcademyUiState =
    AcademyUiState(
      activeCenterId = settings.activeCenterId,
      activeUserId = settings.activeUserId,
      language = settings.language,
      themePreference = settings.themePreference,
      timeDisplayFormat = settings.timeDisplayFormat,
      isSetupComplete = settings.isSetupComplete,
      isLoggedIn = settings.isLoggedIn,
      mustChangePasswordRequired = mustChangePasswordRequired,
      managerAccountNeedsSetup = managerAccountNeedsSetup,
      currentRole = activeUser?.role ?: settings.activeRole,
      activeUser = activeUser,
      managerDestination = nav.managerDestination,
      selectedDailySummaryDateIso = nav.selectedDailySummaryDateIso,
      coachDestination = nav.coachDestination,
      studentTab = nav.studentTab,
      studentAttendanceScannerRequestNonce = nav.studentAttendanceScannerRequestNonce,
      profile = resolvedProfile,
      students = snapshot.students,
      courses = snapshot.courses,
      discoverableCourses = snapshot.discoverableCourses,
      discoverableGroups = snapshot.discoverableGroups,
      discoverableCoaches = snapshot.discoverableCoaches,
      schedule = snapshot.schedule,
      attendance = snapshot.attendance,
      academyAttendanceLogs = snapshot.academyAttendanceLogs,
      attendanceAuditLogs = snapshot.attendanceAuditLogs,
      attendanceSettings = snapshot.attendanceSettings,
      studentNotes = snapshot.studentNotes,
      studentNoteAuditLogs = snapshot.studentNoteAuditLogs,
      qrTokens = snapshot.qrTokens,
      academyQrPair = snapshot.academyQrPair,
      qrLoading = nav.qrLoading,
      qrLoadError = nav.qrLoadError,
      transactions = snapshot.transactions,
      coaches = snapshot.coaches,
      groups = snapshot.groups,
      enrollments = snapshot.enrollments,
      subscriptions = snapshot.subscriptions,
      renewals = snapshot.renewals,
      auditLogs = snapshot.auditLogs,
      financialSummary = snapshot.financialSummary,
      monthlyFinance = snapshot.monthlyFinance,
      messages = snapshot.messages,
      achievements = snapshot.achievements,
      stories = snapshot.stories,
      storyPublishingSettings = snapshot.storyPublishingSettings,
      storyViewCounts = snapshot.storyViewCounts,
      viewedStoryIds = persistedViewedIds,
      coachAssignmentHistory = snapshot.coachAssignmentHistory,
      enrollmentRequests = snapshot.enrollmentRequests,
      enrollmentRequestAudits = snapshot.enrollmentRequestAudits,
      sectionNotifications = snapshot.sectionNotifications,
      specializations = snapshot.specializations,
      coachSpecializationLinks = snapshot.coachSpecializationLinks,
      ageCategories = snapshot.ageCategories,
      weeklyScheduleSlots = snapshot.weeklyScheduleSlots,
      scheduleChangeLogs = snapshot.scheduleChangeLogs,
      actualClassSessions = snapshot.actualClassSessions,
      coachAgreements = snapshot.coachAgreements,
      coachAccruals = snapshot.coachAccruals,
      coachAdjustments = snapshot.coachAdjustments,
      coachPayouts = snapshot.coachPayouts,
      coachRewards = snapshot.coachRewards,
      coachProfiles = snapshot.coachProfiles,
      coachDocuments = snapshot.coachDocuments,
      coachEvaluations = snapshot.coachEvaluations,
      coachProfileAuditLogs = snapshot.coachProfileAuditLogs,
      studentEditRequests = snapshot.studentEditRequests,
      coachOwnFinance = snapshot.coachOwnFinance,
      directConversations = snapshot.directConversations,
      activeConversationId = nav.activeConversationId,
      activeConversationMessages = nav.activeConversationMessages,
      userActivities = nav.userActivities,
      selectedScheduleDay = settings.selectedScheduleDay,
      selectedStoryForPreview = nav.selectedStoryForPreview,
      storyViewerState = nav.storyViewerState,
      registrationSubmitting = nav.registrationSubmitting,
      registrationErrors = nav.registrationErrors,
      lastRegistrationResult = nav.lastRegistrationResult,
      subscriptionSubmitting = nav.subscriptionSubmitting,
      subscriptionError = nav.subscriptionError,
      authSubmitting = nav.authSubmitting,
      authError = nav.authError,
      settingsSaveSuccess = nav.settingsSaveSuccess,
      settingsSaveError = nav.settingsSaveError,
      cloudSyncStatus = syncStatus,
      isLoaded = true,
      isSessionInitialized = nav.startupSyncCompleted,
    )

  fun clearAuthError() {
    navState.update { it.copy(authError = null) }
  }

  fun clearSettingsFeedback() {
    navState.update { it.copy(settingsSaveSuccess = false, settingsSaveError = null) }
  }

  fun clearSubscriptionFeedback() {
    navState.update { it.copy(subscriptionSubmitting = false, subscriptionError = null) }
  }

  fun toggleLanguage() {
    val next = if (uiState.value.language == AppLanguage.AR) AppLanguage.TR else AppLanguage.AR
    viewModelScope.launch { authSessionRepository.setLanguage(next) }
  }

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch { authSessionRepository.setLanguage(language) }
  }

  fun setThemePreference(preference: ThemePreference) {
    viewModelScope.launch { authSessionRepository.setThemePreference(preference) }
  }

  fun setTimeDisplayFormat(format: TimeDisplayFormat) {
    viewModelScope.launch { authSessionRepository.setTimeDisplayFormat(format) }
  }

  fun completeSetup(
    profile: AcademyProfile,
    managerUsername: String,
    managerPassword: String,
    confirmManagerPassword: String,
  ) {
    if (navState.value.authSubmitting) return
    navState.update { it.copy(authSubmitting = true, authError = null) }
    viewModelScope.launch {
      val targetCenterId =
        profile.centerId.takeIf { it.isNotBlank() } ?: SampleAcademyData.DEFAULT_CENTER_ID
      academyRepository.ensureSeeded(targetCenterId)
      val persistedUri = persistLogoUri(profile.customLogoUri, targetCenterId)
      val updatedProfile = profile.copy(customLogoUri = persistedUri)
      val result =
        authSessionRepository.completeOnboarding(
          academy = updatedProfile,
          managerUsername = managerUsername,
          managerPassword = managerPassword,
          confirmManagerPassword = confirmManagerPassword,
        )
      result.fold(
        onSuccess = { createdManager ->
          navState.update {
            it.copy(
              authSubmitting = false,
              authError = null,
              managerDestination = ManagerDestination.DASHBOARD,
              studentTab = StudentTab.HOME,
              managerAccountRefreshTick = it.managerAccountRefreshTick + 1,
            )
          }
          viewModelScope.launch { ensureQrInternal(createdManager.centerId) }
        },
        onFailure = { err ->
          val reason = (err as? AuthException)?.reason ?: AuthFailureReason.INVALID_CREDENTIALS
          navState.update { it.copy(authSubmitting = false, authError = reason) }
        },
      )
    }
  }

  fun claimManagerAccount(
    username: String,
    password: String,
    confirmPassword: String,
  ) {
    if (navState.value.authSubmitting) return
    val centerId = uiState.value.activeCenterId
    navState.update { it.copy(authSubmitting = true, authError = null) }
    viewModelScope.launch {
      val actualCenterId = authSessionRepository.syncActiveCenterIdIfNeeded()
      academyRepository.ensureSeeded(actualCenterId)
      val configResult =
        authSessionRepository.configureManagerAccount(
          centerId = actualCenterId,
          username = username,
          rawPassword = password,
          confirmPassword = confirmPassword,
        )
      configResult.fold(
        onSuccess = {
          val loginResult =
            authSessionRepository.login(
              centerId = actualCenterId,
              role = UserRole.MANAGER,
              identifier = username,
              rawPassword = password,
            )
          loginResult.fold(
            onSuccess = { loggedInUser ->
              navState.update {
                it.copy(
                  authSubmitting = false,
                  authError = null,
                  managerDestination = ManagerDestination.DASHBOARD,
                  managerAccountRefreshTick = it.managerAccountRefreshTick + 1,
                )
              }
              viewModelScope.launch { ensureQrInternal(loggedInUser.centerId) }
            },
            onFailure = { err ->
              val reason = (err as? AuthException)?.reason ?: AuthFailureReason.INVALID_CREDENTIALS
              navState.update { it.copy(authSubmitting = false, authError = reason) }
            },
          )
        },
        onFailure = { err ->
          val reason = (err as? AuthException)?.reason ?: AuthFailureReason.INVALID_CREDENTIALS
          navState.update { it.copy(authSubmitting = false, authError = reason) }
        },
      )
    }
  }

  fun login(role: UserRole, identifier: String, rawPassword: String) {
    if (navState.value.authSubmitting) return
    val centerId = uiState.value.activeCenterId
    navState.update { it.copy(authSubmitting = true, authError = null) }
    viewModelScope.launch {
      val syncedCenterId = authSessionRepository.syncActiveCenterIdIfNeeded()
      academyRepository.ensureSeeded(syncedCenterId)
      val result =
        authSessionRepository.login(
          centerId = syncedCenterId.ifBlank { centerId },
          role = role,
          identifier = identifier,
          rawPassword = rawPassword,
        )
      result.fold(
        onSuccess = { loggedInUser ->
          navState.update {
            it.copy(
              authSubmitting = false,
              authError = null,
              managerDestination = ManagerDestination.DASHBOARD,
              coachDestination = CoachDestination.DASHBOARD,
              studentTab = StudentTab.HOME,
            )
          }
          if (loggedInUser.role == UserRole.MANAGER) {
            viewModelScope.launch { ensureQrInternal(loggedInUser.centerId) }
          }
        },
        onFailure = { err ->
          val reason = (err as? AuthException)?.reason ?: AuthFailureReason.INVALID_CREDENTIALS
          navState.update { it.copy(authSubmitting = false, authError = reason) }
        },
      )
    }
  }

  fun loginUnified(identifier: String, rawPassword: String) {
    if (navState.value.authSubmitting) return
    val centerId = uiState.value.activeCenterId
    navState.update { it.copy(authSubmitting = true, authError = null) }
    viewModelScope.launch {
      val syncedCenterId = authSessionRepository.syncActiveCenterIdIfNeeded()
      academyRepository.ensureSeeded(syncedCenterId)
      val result =
        authSessionRepository.loginAuto(
          centerId = syncedCenterId.ifBlank { centerId },
          identifier = identifier,
          rawPassword = rawPassword,
        )
      result.fold(
        onSuccess = { loggedInUser ->
          navState.update {
            it.copy(
              authSubmitting = false,
              authError = null,
              managerDestination = ManagerDestination.DASHBOARD,
              coachDestination = CoachDestination.DASHBOARD,
              studentTab = StudentTab.HOME,
            )
          }
          if (loggedInUser.role == UserRole.MANAGER) {
            viewModelScope.launch { ensureQrInternal(loggedInUser.centerId) }
          }
        },
        onFailure = { err ->
          val reason = (err as? AuthException)?.reason ?: AuthFailureReason.INVALID_CREDENTIALS
          navState.update { it.copy(authSubmitting = false, authError = reason) }
        },
      )
    }
  }

  fun changeForcedPassword(newPassword: String, confirmPassword: String) {
    if (navState.value.authSubmitting) return
    val state = uiState.value
    if (state.activeUserId.isBlank()) return
    navState.update { it.copy(authSubmitting = true, authError = null) }
    viewModelScope.launch {
      val result =
        authSessionRepository.changePasswordForUser(
          centerId = state.activeCenterId,
          userId = state.activeUserId,
          newPassword = newPassword,
          confirmPassword = confirmPassword,
        )
      result.fold(
        onSuccess = {
          navState.update {
            it.copy(
              authSubmitting = false,
              authError = null,
              coachDestination = CoachDestination.DASHBOARD,
              studentTab = StudentTab.HOME,
              managerAccountRefreshTick = it.managerAccountRefreshTick + 1,
            )
          }
        },
        onFailure = { err ->
          val reason = (err as? AuthException)?.reason ?: AuthFailureReason.INVALID_PASSWORD_FORMAT
          navState.update { it.copy(authSubmitting = false, authError = reason) }
        },
      )
    }
  }

  fun logout() {
    viewModelScope.launch {
      authSessionRepository.logout()
      navState.update {
        NavUiState(
          managerAccountRefreshTick = it.managerAccountRefreshTick + 1,
          startupSyncCompleted = it.startupSyncCompleted,
        )
      }
    }
  }

  fun openSetupWizard() {
    viewModelScope.launch {
      authSessionRepository.openSetupWizard()
      navState.update {
        NavUiState(
          managerAccountRefreshTick = it.managerAccountRefreshTick + 1,
          startupSyncCompleted = it.startupSyncCompleted,
        )
      }
    }
  }

  fun selectManagerDestination(destination: ManagerDestination) {
    navState.update { it.copy(managerDestination = destination) }
  }

  fun openDailySummaryForDate(dateIso: String) {
    val safeDate = DailyAcademySummaryCalculator.clampToTodayIso(dateIso)
    navState.update {
      it.copy(
        selectedDailySummaryDateIso = safeDate,
        managerDestination = ManagerDestination.DAILY_SUMMARY,
      )
    }
  }

  fun shiftDailySummaryDate(deltaDays: Int) {
    navState.update {
      val shifted =
        DailyAcademySummaryCalculator.shiftDateIso(
          currentIso = it.selectedDailySummaryDateIso,
          deltaDays = deltaDays,
        )
      it.copy(selectedDailySummaryDateIso = shifted)
    }
  }

  fun selectCoachDestination(destination: CoachDestination) {
    navState.update { it.copy(coachDestination = destination) }
  }

  fun selectStudentTab(tab: StudentTab) {
    navState.update {
      it.copy(
        studentTab = tab,
        studentAttendanceScannerRequestNonce =
          if (tab == StudentTab.ATTENDANCE) it.studentAttendanceScannerRequestNonce + 1
          else it.studentAttendanceScannerRequestNonce,
      )
    }
  }

  fun selectScheduleDay(dayIndex: Int) {
    viewModelScope.launch { authSessionRepository.setSelectedScheduleDay(dayIndex) }
  }

  fun updateAcademyProfile(profile: AcademyProfile) {
    if (!uiState.value.permissions.canManageAcademySettings) return
    navState.update { it.copy(settingsSaveSuccess = false, settingsSaveError = null) }
    viewModelScope.launch {
      val targetCenterId =
        profile.centerId.takeIf { it.isNotBlank() } ?: uiState.value.activeCenterId
      val persistedUri = persistLogoUri(profile.customLogoUri, targetCenterId)
      val result = academyRepository.updateAcademyProfile(profile.copy(customLogoUri = persistedUri))
      result.fold(
        onSuccess = {
          navState.update { it.copy(settingsSaveSuccess = true, settingsSaveError = null) }
        },
        onFailure = {
          navState.update {
            it.copy(settingsSaveSuccess = false, settingsSaveError = AuthFailureReason.INVALID_PHONE)
          }
        },
      )
    }
  }

  fun updateAttendanceStatus(studentId: String, status: AttendanceStatus) {
    val state = uiState.value
    if (!state.permissions.canRecordAttendance) return
    if (state.currentRole == UserRole.COACH) {
      if (!state.attendanceSettings.courseAttendanceEnabled) return
      if (!state.attendanceSettings.coachCanRecordCourseAttendance) return
      if (state.students.none { it.id == studentId }) return
    }
    val centerId = state.activeCenterId
    viewModelScope.launch { academyRepository.updateAttendanceStatus(centerId, studentId, status) }
  }

  fun markAllPresent() {
    val state = uiState.value
    if (!state.permissions.canRecordAttendance) return
    val centerId = state.activeCenterId
    viewModelScope.launch {
      if (state.currentRole == UserRole.COACH) {
        state.students.forEach { stu ->
          academyRepository.updateAttendanceStatus(centerId, stu.id, AttendanceStatus.PRESENT)
        }
      } else {
        academyRepository.markAllPresent(centerId)
      }
    }
  }

  fun renewStudentSubscription(studentId: String) {
    if (!uiState.value.permissions.canRenewSubscriptions) return
    val centerId = uiState.value.activeCenterId
    viewModelScope.launch { academyRepository.renewStudentSubscription(centerId, studentId) }
  }

  private fun actorIdentifier(): String {
    val state = uiState.value
    return state.activeUser?.username?.takeIf { it.isNotBlank() }
      ?: state.currentRole.name.lowercase()
  }

  suspend fun enrollStudentInAdditionalCourse(
    studentId: String,
    courseId: String,
    groupId: String,
    durationMonths: Int,
    customPrice: Int,
    paidNow: Int,
    paymentMethod: PaymentMethod,
    startDateIso: String = RegistrationDateCalculator.todayIso(),
    notes: String = "",
  ): Result<Subscription> {
    val state = uiState.value
    if (!state.permissions.canAddOrEditStudents && !state.permissions.canRenewSubscriptions) {
      return Result.failure(SubscriptionOperationException(SubscriptionErrorCode.CROSS_CENTER_DENIED))
    }
    navState.update { it.copy(subscriptionSubmitting = true, subscriptionError = null) }
    val res =
      academyRepository.enrollStudentInAdditionalCourse(
        centerId = state.activeCenterId,
        studentId = studentId,
        courseId = courseId,
        groupId = groupId,
        durationMonths = durationMonths,
        customPrice = customPrice,
        paidNow = paidNow,
        paymentMethod = paymentMethod,
        startDateIso = startDateIso,
        notes = notes,
        performedBy = actorIdentifier(),
      )
    navState.update {
      it.copy(
        subscriptionSubmitting = false,
        subscriptionError = (res.exceptionOrNull() as? SubscriptionOperationException)?.code,
      )
    }
    return res
  }

  suspend fun renewSubscriptionComplete(
    subscriptionId: String,
    renewalType: RenewalType,
    durationMonths: Int,
    customAmount: Int,
    startDateIso: String,
    paymentMethod: PaymentMethod?,
    reasonOrNotes: String,
    paidNowAmount: Int? = null,
    allowOverpayment: Boolean = false,
  ): Result<Subscription> {
    val state = uiState.value
    if (!state.permissions.canRenewSubscriptions) {
      return Result.failure(SubscriptionOperationException(SubscriptionErrorCode.CROSS_CENTER_DENIED))
    }
    navState.update { it.copy(subscriptionSubmitting = true, subscriptionError = null) }
    val res =
      academyRepository.renewSubscriptionComplete(
        centerId = state.activeCenterId,
        subscriptionId = subscriptionId,
        renewalType = renewalType,
        durationMonths = durationMonths,
        customAmount = customAmount,
        startDateIso = startDateIso,
        paymentMethod = paymentMethod,
        reasonOrNotes = reasonOrNotes,
        performedBy = actorIdentifier(),
        paidNowAmount = paidNowAmount,
        allowOverpayment = allowOverpayment,
      )
    navState.update {
      it.copy(
        subscriptionSubmitting = false,
        subscriptionError = (res.exceptionOrNull() as? SubscriptionOperationException)?.code,
      )
    }
    return res
  }

  suspend fun recordStudentDebtOrCharge(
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
  ): Result<FinancialTransaction> {
    val state = uiState.value
    if (!state.permissions.canRenewSubscriptions && !state.permissions.canManageFinance) {
      return Result.failure(SubscriptionOperationException(SubscriptionErrorCode.CROSS_CENTER_DENIED))
    }
    navState.update { it.copy(subscriptionSubmitting = true, subscriptionError = null) }
    val res =
      academyRepository.recordStudentDebtOrCharge(
        centerId = state.activeCenterId,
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
        performedBy = actorIdentifier(),
      )
    navState.update {
      it.copy(
        subscriptionSubmitting = false,
        subscriptionError = (res.exceptionOrNull() as? SubscriptionOperationException)?.code,
      )
    }
    return res
  }

  suspend fun collectStandaloneDebtPayment(
    sourceTransactionId: String,
    amount: Int,
    paymentMethod: PaymentMethod,
    receiptDateIso: String = RegistrationDateCalculator.todayIso(),
    notes: String = "",
  ): Result<FinancialTransaction> {
    val state = uiState.value
    if (!state.permissions.canCollectPayments) {
      return Result.failure(SubscriptionOperationException(SubscriptionErrorCode.CROSS_CENTER_DENIED))
    }
    navState.update { it.copy(subscriptionSubmitting = true, subscriptionError = null) }
    val res =
      academyRepository.collectStandaloneDebtPayment(
        centerId = state.activeCenterId,
        sourceTransactionId = sourceTransactionId,
        amount = amount,
        paymentMethod = paymentMethod,
        receiptDateIso = receiptDateIso,
        notes = notes,
        performedBy = actorIdentifier(),
      )
    navState.update {
      it.copy(
        subscriptionSubmitting = false,
        subscriptionError = (res.exceptionOrNull() as? SubscriptionOperationException)?.code,
      )
    }
    return res
  }

  suspend fun collectSubscriptionPayment(
    subscriptionId: String,
    amount: Int,
    paymentMethod: PaymentMethod,
    receiptDateIso: String = RegistrationDateCalculator.todayIso(),
    notes: String = "",
    sourceTransactionId: String? = null,
  ): Result<FinancialTransaction> {
    val state = uiState.value
    if (!state.permissions.canCollectPayments) {
      return Result.failure(SubscriptionOperationException(SubscriptionErrorCode.CROSS_CENTER_DENIED))
    }
    navState.update { it.copy(subscriptionSubmitting = true, subscriptionError = null) }
    val res =
      academyRepository.collectSubscriptionPayment(
        centerId = state.activeCenterId,
        subscriptionId = subscriptionId,
        amount = amount,
        paymentMethod = paymentMethod,
        receiptDateIso = receiptDateIso,
        notes = notes,
        sourceTransactionId = sourceTransactionId,
        performedBy = actorIdentifier(),
      )
    navState.update {
      it.copy(
        subscriptionSubmitting = false,
        subscriptionError = (res.exceptionOrNull() as? SubscriptionOperationException)?.code,
      )
    }
    return res
  }

  suspend fun editFinancialTransaction(
    transactionId: String,
    newAmount: Int,
    newDateIso: String,
    newMethod: PaymentMethod?,
    newNotes: String,
    reason: String,
  ): Result<FinancialTransaction> {
    val state = uiState.value
    if (!state.permissions.canEditOrVoidTransactions) {
      return Result.failure(SubscriptionOperationException(SubscriptionErrorCode.CROSS_CENTER_DENIED))
    }
    navState.update { it.copy(subscriptionSubmitting = true, subscriptionError = null) }
    val res =
      academyRepository.editFinancialTransaction(
        centerId = state.activeCenterId,
        transactionId = transactionId,
        newAmount = newAmount,
        newDateIso = newDateIso,
        newMethod = newMethod,
        newNotes = newNotes,
        reason = reason,
        performedBy = actorIdentifier(),
      )
    navState.update {
      it.copy(
        subscriptionSubmitting = false,
        subscriptionError = (res.exceptionOrNull() as? SubscriptionOperationException)?.code,
      )
    }
    return res
  }

  suspend fun voidFinancialTransaction(
    transactionId: String,
    reason: String,
  ): Result<FinancialTransaction> {
    val state = uiState.value
    if (!state.permissions.canEditOrVoidTransactions) {
      return Result.failure(SubscriptionOperationException(SubscriptionErrorCode.CROSS_CENTER_DENIED))
    }
    navState.update { it.copy(subscriptionSubmitting = true, subscriptionError = null) }
    val res =
      academyRepository.voidFinancialTransaction(
        centerId = state.activeCenterId,
        transactionId = transactionId,
        reason = reason,
        performedBy = actorIdentifier(),
      )
    navState.update {
      it.copy(
        subscriptionSubmitting = false,
        subscriptionError = (res.exceptionOrNull() as? SubscriptionOperationException)?.code,
      )
    }
    return res
  }

  suspend fun freezeSubscription(
    subscriptionId: String,
    startDateIso: String,
    endDateIso: String,
    reason: String,
  ): Result<Subscription> {
    val state = uiState.value
    if (!state.permissions.canFreezeOrSuspendSubscriptions) {
      return Result.failure(SubscriptionOperationException(SubscriptionErrorCode.CROSS_CENTER_DENIED))
    }
    navState.update { it.copy(subscriptionSubmitting = true, subscriptionError = null) }
    val res =
      academyRepository.freezeSubscription(
        centerId = state.activeCenterId,
        subscriptionId = subscriptionId,
        startDateIso = startDateIso,
        endDateIso = endDateIso,
        reason = reason,
        performedBy = actorIdentifier(),
      )
    navState.update {
      it.copy(
        subscriptionSubmitting = false,
        subscriptionError = (res.exceptionOrNull() as? SubscriptionOperationException)?.code,
      )
    }
    return res
  }

  suspend fun reactivateSubscription(subscriptionId: String): Result<Subscription> {
    val state = uiState.value
    if (!state.permissions.canFreezeOrSuspendSubscriptions) {
      return Result.failure(SubscriptionOperationException(SubscriptionErrorCode.CROSS_CENTER_DENIED))
    }
    navState.update { it.copy(subscriptionSubmitting = true, subscriptionError = null) }
    val res =
      academyRepository.reactivateSubscription(
        centerId = state.activeCenterId,
        subscriptionId = subscriptionId,
        performedBy = actorIdentifier(),
      )
    navState.update {
      it.copy(
        subscriptionSubmitting = false,
        subscriptionError = (res.exceptionOrNull() as? SubscriptionOperationException)?.code,
      )
    }
    return res
  }

  suspend fun suspendSubscription(
    subscriptionId: String,
    reason: String,
  ): Result<Subscription> {
    val state = uiState.value
    if (!state.permissions.canFreezeOrSuspendSubscriptions) {
      return Result.failure(SubscriptionOperationException(SubscriptionErrorCode.CROSS_CENTER_DENIED))
    }
    navState.update { it.copy(subscriptionSubmitting = true, subscriptionError = null) }
    val res =
      academyRepository.suspendSubscription(
        centerId = state.activeCenterId,
        subscriptionId = subscriptionId,
        reason = reason,
        performedBy = actorIdentifier(),
      )
    navState.update {
      it.copy(
        subscriptionSubmitting = false,
        subscriptionError = (res.exceptionOrNull() as? SubscriptionOperationException)?.code,
      )
    }
    return res
  }

  suspend fun checkNationalIdExists(nationalId: String, excludeStudentId: String = ""): Boolean =
    academyRepository.isNationalIdTaken(
      centerId = uiState.value.activeCenterId,
      nationalId = nationalId,
      excludeStudentId = excludeStudentId,
    )

  fun clearRegistrationFeedback() {
    navState.update {
      it.copy(
        registrationSubmitting = false,
        registrationErrors = emptyList(),
        lastRegistrationResult = null,
      )
    }
  }

  fun registerStudent(request: StudentRegistrationRequest) {
    if (navState.value.registrationSubmitting) return
    val centerId = uiState.value.activeCenterId
    navState.update {
      it.copy(registrationSubmitting = true, registrationErrors = emptyList())
    }
    viewModelScope.launch {
      val savedPhoto = persistStudentPhotoUri(request.photoUri, request.studentId, centerId)
      val normalizedRequest = request.copy(centerId = centerId, photoUri = savedPhoto)
      val result = academyRepository.registerStudent(normalizedRequest)
      result.fold(
        onSuccess = { regResult ->
          navState.update {
            it.copy(
              registrationSubmitting = false,
              registrationErrors = emptyList(),
              lastRegistrationResult = regResult,
            )
          }
        },
        onFailure = { error ->
          val errs =
            when {
              error is StudentRegistrationValidationException -> error.errors
              error.message?.contains("DUPLICATE_NATIONAL_ID") == true ||
                error.message?.contains("UNIQUE constraint failed") == true ->
                listOf(RegistrationValidationError.DuplicateNationalId)
              else -> emptyList()
            }
          navState.update {
            it.copy(registrationSubmitting = false, registrationErrors = errs)
          }
        },
      )
    }
  }

  suspend fun saveEditedStudent(student: Student): Result<Unit> =
    saveEditedMember(student = student)

  suspend fun saveEditedMember(
    student: Student,
    courseId: String? = null,
    groupId: String? = null,
    newPassword: String? = null,
    mustChangePassword: Boolean? = null,
  ): Result<Unit> {
    val state = uiState.value
    if (!state.isLoggedIn || state.currentRole != UserRole.MANAGER || !state.permissions.canManageStudents) {
      return Result.failure(
        com.example.model.ProfileOperationException(
          com.example.model.ProfileErrorCode.PERMISSION_DENIED,
        ),
      )
    }
    val previousPhotoUri =
      state.students.firstOrNull { it.id == student.studentId }?.student?.photoUri
    val savedPhoto =
      if (student.photoUri.isNullOrBlank()) null
      else persistStudentPhotoUri(student.photoUri, student.studentId, student.centerId)
    val result =
      academyRepository.updateMemberComplete(
        actor = currentSessionActor(state),
        student = student.copy(photoUri = savedPhoto),
        courseId = courseId,
        groupId = groupId,
        newPassword = newPassword,
        mustChangePassword = mustChangePassword,
      )
    return result.fold(
      onSuccess = {
        val effectiveNewPhoto = savedPhoto ?: previousPhotoUri
        deleteManagedImageIfReplaced(
          previousPhotoUri,
          effectiveNewPhoto,
          "student_photos",
          student.centerId,
        )
        Result.success(Unit)
      },
      onFailure = { error ->
        val mapped =
          when {
            error is StudentRegistrationValidationException -> error
            error.message?.contains("UNIQUE constraint failed") == true ->
              StudentRegistrationValidationException(listOf(RegistrationValidationError.DuplicateNationalId))
            else -> error
          }
        Result.failure(mapped)
      },
    )
  }

  fun updateFullStudent(student: Student) {
    viewModelScope.launch { saveEditedStudent(student) }
  }

  fun addStudent(
    nameText: String,
    age: Int,
    phone: String,
    courseId: String,
    discipline: CourseDiscipline,
  ) {
    val state = uiState.value
    if (!state.isLoggedIn || state.currentRole != UserRole.MANAGER || !state.permissions.canManageStudents) {
      return
    }
    val centerId = state.activeCenterId
    val actor = currentSessionActor(state)
    viewModelScope.launch {
      academyRepository.addStudent(
        actor = actor,
        centerId = centerId,
        nameText = nameText,
        age = age,
        phone = phone,
        courseId = courseId,
        discipline = discipline,
      )
    }
  }

  fun updateStudentProfile(
    studentId: String,
    name: BilingualText,
    phone: String,
    age: Int,
    beltOrLevel: BilingualText,
  ) {
    val state = uiState.value
    if (!state.isLoggedIn || state.currentRole != UserRole.MANAGER || !state.permissions.canManageStudents) {
      return
    }
    val centerId = state.activeCenterId
    val actor = currentSessionActor(state)
    viewModelScope.launch {
      academyRepository.updateStudentProfile(
        actor = actor,
        centerId = centerId,
        studentId = studentId,
        name = name,
        phone = phone,
        age = age,
        beltOrLevel = beltOrLevel,
      )
    }
  }

  fun addCourse(
    titleText: String,
    coachText: String,
    discipline: CourseDiscipline,
    monthlyPrice: Int,
  ) {
    if (!uiState.value.permissions.canManageCourses) return
    val centerId = uiState.value.activeCenterId
    viewModelScope.launch {
      academyRepository.addCourse(
        centerId = centerId,
        titleText = titleText,
        coachText = coachText,
        discipline = discipline,
        monthlyPrice = monthlyPrice,
      )
    }
  }

  suspend fun saveCourseFull(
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
    specializationId: String? = null,
    inlineSpecializationName: String? = null,
    ageCategoryId: String? = null,
    inlineAgeCategoryName: String? = null,
    startDateIso: String = "",
    endDateIso: String = "",
    weeklySlotDrafts: List<WeeklyScheduleSlotDraft>? = null,
    requireQualifiedCoach: Boolean = false,
    clearImage: Boolean = false,
  ): Result<Course> {
    val state = uiState.value
    if (!state.permissions.canManageCourses) {
      return Result.failure(
        com.example.domain.CourseOperationException(com.example.domain.CourseErrorCode.PERMISSION_DENIED),
      )
    }
    val previousImageUri =
      existingCourseId?.let { cid -> state.courses.firstOrNull { it.id == cid }?.course?.imageUri }
    val persistedImg =
      if (clearImage || imageUri.isNullOrBlank()) null
      else {
        persistCourseImageUri(
          imageUri,
          existingCourseId ?: title.ar.ifBlank { title.tr }.ifBlank { "course" },
          state.activeCenterId,
        )
      }
    val result =
      academyRepository.saveCourseFull(
        centerId = state.activeCenterId,
        existingCourseId = existingCourseId,
        title = title,
        discipline = discipline,
        coachId = coachId,
        level = level,
        scheduleSummary = scheduleSummary,
        capacity = capacity,
        monthlyPrice = monthlyPrice,
        description = description,
        imageUri = persistedImg,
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
        performedBy = actorIdentifier(),
        canManageCourses = state.permissions.canManageCourses,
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
    result.onSuccess { savedCourse ->
      deleteManagedImageIfReplaced(
        previousImageUri,
        savedCourse.imageUri,
        "course_images",
        state.activeCenterId,
      )
    }
    return result
  }

  suspend fun setCourseStatus(
    courseId: String,
    status: CourseStatus,
    isPublishedForEnrollment: Boolean,
  ): Result<Course> {
    val state = uiState.value
    return academyRepository.setCourseStatus(
      centerId = state.activeCenterId,
      courseId = courseId,
      status = status,
      isPublishedForEnrollment = isPublishedForEnrollment,
      canManageCourses = state.permissions.canManageCourses,
    )
  }

  suspend fun assignCoachToTarget(
    targetType: CoachAssignmentTargetType,
    targetId: String,
    newCoachId: String,
    reason: String = "",
  ): Result<Unit> {
    val state = uiState.value
    return academyRepository.assignCoachToTarget(
      centerId = state.activeCenterId,
      targetType = targetType,
      targetId = targetId,
      newCoachId = newCoachId,
      reason = reason,
      performedBy = actorIdentifier(),
      canManage = state.permissions.canManageCourses || state.permissions.canManageCoaches,
    )
  }

  suspend fun submitEnrollmentRequest(
    courseId: String,
    groupId: String? = null,
    studentNote: String = "",
  ): Result<CourseEnrollmentRequest> {
    val state = uiState.value
    if (state.currentRole != UserRole.STUDENT) {
      return Result.failure(
        com.example.domain.EnrollmentRequestException(
          com.example.domain.EnrollmentRequestErrorCode.PERMISSION_DENIED,
        ),
      )
    }
    val studentId =
      state.activeStudentProfile?.id
        ?: return Result.failure(
          com.example.domain.EnrollmentRequestException(
            com.example.domain.EnrollmentRequestErrorCode.STUDENT_NOT_FOUND,
          ),
        )
    return academyRepository.submitEnrollmentRequest(
      centerId = state.activeCenterId,
      studentId = studentId,
      courseId = courseId,
      groupId = groupId,
      studentNote = studentNote,
    )
  }

  suspend fun approveEnrollmentRequest(
    requestId: String,
    groupIdOverride: String? = null,
    adminNote: String = "",
  ): Result<CourseEnrollmentRequest> {
    val state = uiState.value
    return academyRepository.approveEnrollmentRequest(
      centerId = state.activeCenterId,
      requestId = requestId,
      groupIdOverride = groupIdOverride,
      adminNote = adminNote,
      performedBy = actorIdentifier(),
      canManage = state.permissions.canManageEnrollmentRequests,
    )
  }

  suspend fun rejectEnrollmentRequest(
    requestId: String,
    rejectionReason: String,
    adminNote: String = "",
  ): Result<CourseEnrollmentRequest> {
    val state = uiState.value
    return academyRepository.rejectEnrollmentRequest(
      centerId = state.activeCenterId,
      requestId = requestId,
      rejectionReason = rejectionReason,
      adminNote = adminNote,
      performedBy = actorIdentifier(),
      canManage = state.permissions.canManageEnrollmentRequests,
    )
  }

  suspend fun waitlistEnrollmentRequest(
    requestId: String,
    adminNote: String = "",
  ): Result<CourseEnrollmentRequest> {
    val state = uiState.value
    return academyRepository.waitlistEnrollmentRequest(
      centerId = state.activeCenterId,
      requestId = requestId,
      adminNote = adminNote,
      performedBy = actorIdentifier(),
      canManage = state.permissions.canManageEnrollmentRequests,
    )
  }

  suspend fun cancelEnrollmentRequest(
    requestId: String,
    reason: String = "",
  ): Result<CourseEnrollmentRequest> {
    val state = uiState.value
    return academyRepository.cancelEnrollmentRequest(
      centerId = state.activeCenterId,
      requestId = requestId,
      actingStudentId = state.activeStudentProfile?.id,
      canManage = state.permissions.canManageEnrollmentRequests,
      reason = reason,
      performedBy = actorIdentifier(),
    )
  }

  fun markSectionNotificationRead(notificationId: String) {
    val state = uiState.value
    viewModelScope.launch {
      academyRepository.markSectionNotificationRead(state.activeCenterId, notificationId)
    }
  }

  fun markAllSectionNotificationsRead() {
    val state = uiState.value
    viewModelScope.launch {
      academyRepository.markAllSectionNotificationsRead(
        centerId = state.activeCenterId,
        role = state.currentRole,
        recipientEntityId =
          when (state.currentRole) {
            UserRole.STUDENT -> state.activeStudentProfile?.id
            UserRole.COACH -> state.activeCoachProfile?.coachId
            UserRole.MANAGER -> null
          },
      )
    }
  }

  fun addTransaction(titleText: String, amount: Int, type: TransactionType) {
    if (!uiState.value.permissions.canManageFinance) return
    val centerId = uiState.value.activeCenterId
    viewModelScope.launch {
      academyRepository.addTransaction(
        centerId = centerId,
        titleText = titleText,
        amount = amount,
        type = type,
      )
    }
  }

  fun sendMessage(recipientText: String, bodyText: String) {
    if (!uiState.value.permissions.canSendMessages) return
    val centerId = uiState.value.activeCenterId
    viewModelScope.launch {
      academyRepository.sendMessage(
        centerId = centerId,
        recipientText = recipientText,
        bodyText = bodyText,
      )
    }
  }

  suspend fun sendStructuredMessage(
    targetType: com.example.model.MessageTargetType,
    selectedStudentIds: List<String> = emptyList(),
    selectedCoachIds: List<String> = emptyList(),
    groupId: String? = null,
    includeGroupCoach: Boolean = true,
    title: String = "",
    body: String,
  ): Result<AcademyMessage> {
    val state = uiState.value
    val senderNameAr = state.activeUser?.displayName?.ar?.ifBlank { null } ?: "إدارة الأكاديمية"
    val senderNameTr = state.activeUser?.displayName?.tr?.ifBlank { null } ?: "Akademi Yönetimi"
    return academyRepository.sendStructuredMessage(
      request =
        com.example.model.SendMessageRequest(
          centerId = state.activeCenterId,
          senderUserId = state.activeUserId.ifBlank { actorIdentifier() },
          senderRole = state.currentRole,
          targetType = targetType,
          selectedStudentIds = selectedStudentIds,
          selectedCoachIds = selectedCoachIds,
          groupId = groupId,
          includeGroupCoach = includeGroupCoach,
          title = title,
          body = body,
        ),
      actorDisplayNameAr = senderNameAr,
      actorDisplayNameTr = senderNameTr,
      canSendMessages = state.permissions.canSendMessages,
    )
  }

  suspend fun editMessage(
    messageId: String,
    newTitle: String,
    newBody: String,
    reason: String = "",
  ): Result<AcademyMessage> {
    val state = uiState.value
    return academyRepository.editMessage(
      centerId = state.activeCenterId,
      messageId = messageId,
      newTitle = newTitle,
      newBody = newBody,
      reason = reason,
      performedBy = actorIdentifier(),
      canSendMessages = state.permissions.canSendMessages,
    )
  }

  suspend fun deleteMessage(
    messageId: String,
    reason: String = "",
  ): Result<Unit> {
    val state = uiState.value
    return academyRepository.deleteMessage(
      centerId = state.activeCenterId,
      messageId = messageId,
      reason = reason,
      performedBy = actorIdentifier(),
      canSendMessages = state.permissions.canSendMessages,
    )
  }

  fun markMessageAsRead(messageId: String) {
    val state = uiState.value
    val (recType, recId) =
      when (state.currentRole) {
        UserRole.STUDENT ->
          com.example.model.MessageRecipientType.STUDENT to (state.activeStudentProfile?.id ?: "")
        UserRole.COACH ->
          com.example.model.MessageRecipientType.COACH to (state.activeCoachProfile?.coachId ?: "")
        UserRole.MANAGER -> return
      }
    if (recId.isBlank()) return
    viewModelScope.launch {
      academyRepository.markMessageAsRead(
        centerId = state.activeCenterId,
        messageId = messageId,
        recipientType = recType,
        recipientId = recId,
      )
    }
  }

  fun selectConversation(conversationId: String?) {
    activeConversationJob?.cancel()
    if (conversationId == null) {
      navState.update {
        it.copy(activeConversationId = null, activeConversationMessages = emptyList())
      }
      return
    }
    navState.update { it.copy(activeConversationId = conversationId) }
    recordCurrentUserActivity()
    markConversationRead(conversationId)
    val centerId = uiState.value.activeCenterId
    if (userActivityJob == null || userActivityJob?.isActive != true) {
      userActivityJob =
        viewModelScope.launch {
          academyRepository.observeUserActivityByCenter(centerId).collect { list ->
            navState.update { it.copy(userActivities = list) }
          }
        }
    }
    activeConversationJob =
      viewModelScope.launch {
        academyRepository.observeDirectMessages(centerId, conversationId).collect { msgs ->
          navState.update { it.copy(activeConversationMessages = msgs) }
        }
      }
  }

  suspend fun startDirectConversation(
    title: String?,
    body: String,
  ): Result<DirectConversation> {
    val state = uiState.value
    val senderEntityId =
      when (state.currentRole) {
        UserRole.STUDENT -> state.activeStudentProfile?.id
        UserRole.COACH -> state.activeCoachProfile?.coachId
        else -> null
      } ?: return Result.failure(MessageException(MessageErrorCode.PERMISSION_DENIED))

    val req =
      StartConversationRequest(
        centerId = state.activeCenterId,
        senderEntityId = senderEntityId,
        senderRole = state.currentRole,
        title = title,
        body = body,
      )
    return academyRepository.startConversation(req)
  }

  suspend fun openOrCreateParticipantConversation(
    participantRole: UserRole,
    participantEntityId: String,
  ): Result<DirectConversation> {
    val state = uiState.value
    val result =
      academyRepository.openOrCreateParticipantConversation(
        centerId = state.activeCenterId,
        participantRole = participantRole,
        participantEntityId = participantEntityId,
        actorRole = state.currentRole,
        actorUserId = state.activeUserId,
        canSendMessages = state.permissions.canSendMessages,
      )
    result.onSuccess { conv ->
      navState.update { it.copy(activeConversationMessages = conv.messages) }
      selectConversation(conv.conversationId)
    }
    return result
  }

  suspend fun sendConversationReply(
    conversationId: String,
    body: String,
  ): Result<DirectMessage> {
    val state = uiState.value
    val senderEntityId =
      when (state.currentRole) {
        UserRole.MANAGER -> "MANAGER"
        UserRole.STUDENT -> state.activeStudentProfile?.id
        UserRole.COACH -> state.activeCoachProfile?.coachId
      } ?: return Result.failure(MessageException(MessageErrorCode.PERMISSION_DENIED))

    val req =
      SendConversationReplyRequest(
        centerId = state.activeCenterId,
        conversationId = conversationId,
        senderEntityId = senderEntityId,
        senderRole = state.currentRole,
        body = body,
      )
    return academyRepository.sendConversationReply(req).also { res ->
      if (res.isSuccess) {
        recordCurrentUserActivity()
      }
    }
  }

  suspend fun editDirectMessage(
    conversationId: String,
    messageId: String,
    newBody: String,
  ): Result<DirectMessage> {
    val state = uiState.value
    val actorEntityId =
      when (state.currentRole) {
        UserRole.MANAGER -> "MANAGER"
        UserRole.STUDENT -> state.activeStudentProfile?.id
        UserRole.COACH -> state.activeCoachProfile?.coachId
      } ?: return Result.failure(MessageException(MessageErrorCode.PERMISSION_DENIED))

    return academyRepository.editDirectMessage(
      EditDirectMessageRequest(
        centerId = state.activeCenterId,
        conversationId = conversationId,
        messageId = messageId,
        actorEntityId = actorEntityId,
        actorRole = state.currentRole,
        newBody = newBody,
      ),
    ).also { res ->
      if (res.isSuccess) recordCurrentUserActivity()
    }
  }

  suspend fun softDeleteDirectMessage(
    conversationId: String,
    messageId: String,
    reason: String = "",
  ): Result<DirectMessage> {
    val state = uiState.value
    val actorEntityId =
      when (state.currentRole) {
        UserRole.MANAGER -> "MANAGER"
        UserRole.STUDENT -> state.activeStudentProfile?.id
        UserRole.COACH -> state.activeCoachProfile?.coachId
      } ?: return Result.failure(MessageException(MessageErrorCode.PERMISSION_DENIED))

    return academyRepository.softDeleteDirectMessage(
      DeleteDirectMessageRequest(
        centerId = state.activeCenterId,
        conversationId = conversationId,
        messageId = messageId,
        actorEntityId = actorEntityId,
        actorRole = state.currentRole,
        reason = reason,
      ),
    ).also { res ->
      if (res.isSuccess) recordCurrentUserActivity()
    }
  }

  fun recordCurrentUserActivity() {
    val state = uiState.value
    val entityId =
      when (state.currentRole) {
        UserRole.MANAGER -> "MANAGER"
        UserRole.STUDENT -> state.activeStudentProfile?.id ?: ""
        UserRole.COACH -> state.activeCoachProfile?.coachId ?: ""
      }
    if (entityId.isBlank()) return
    viewModelScope.launch {
      academyRepository.recordUserActivity(
        centerId = state.activeCenterId,
        userId = entityId,
        userRole = state.currentRole,
      )
    }
  }

  suspend fun updateConversationStatus(
    conversationId: String,
    newStatus: ConversationStatus,
  ): Result<DirectConversation> {
    val state = uiState.value
    return academyRepository.updateConversationStatus(
      centerId = state.activeCenterId,
      conversationId = conversationId,
      newStatus = newStatus,
      actorRole = state.currentRole,
      actorId = state.activeUserId,
    )
  }

  fun markConversationRead(conversationId: String) {
    val state = uiState.value
    val readerEntityId =
      when (state.currentRole) {
        UserRole.MANAGER -> "MANAGER"
        UserRole.STUDENT -> state.activeStudentProfile?.id ?: ""
        UserRole.COACH -> state.activeCoachProfile?.coachId ?: ""
      }
    if (readerEntityId.isBlank()) return
    viewModelScope.launch {
      academyRepository.markConversationAsRead(
        centerId = state.activeCenterId,
        conversationId = conversationId,
        readerRole = state.currentRole,
        readerEntityId = readerEntityId,
      )
    }
  }

  private fun persistStoryTimerSnapshot(state: StoryViewerTimerState) {
    savedStateHandle ?: return
    // Store ONLY independent remaining duration & IDs — NEVER elapsedRealtime timestamps!
    savedStateHandle[KEY_STORY_ACTIVE_ID] = state.activeStoryId
    savedStateHandle[KEY_STORY_REMAINING_MS] = state.remainingMs.coerceIn(0L, state.durationMs)
    savedStateHandle[KEY_STORY_IS_RUNNING] = state.isRunning
    savedStateHandle[KEY_STORY_PAUSED_BY_LIFECYCLE] = state.isPausedByLifecycle
    savedStateHandle[KEY_STORY_PAUSED_BY_CAPTION] = state.isPausedByCaption
    savedStateHandle[KEY_STORY_CAPTION_EXPANDED] = state.isCaptionExpanded
    savedStateHandle[KEY_STORY_ORDERED_IDS] = ArrayList(state.orderedStoryIds)
  }

  private fun clearPersistedStoryTimer() {
    savedStateHandle ?: return
    savedStateHandle.remove<String>(KEY_STORY_ACTIVE_ID)
    savedStateHandle.remove<Long>(KEY_STORY_REMAINING_MS)
    savedStateHandle.remove<Boolean>(KEY_STORY_IS_RUNNING)
    savedStateHandle.remove<Boolean>(KEY_STORY_PAUSED_BY_LIFECYCLE)
    savedStateHandle.remove<Boolean>(KEY_STORY_PAUSED_BY_CAPTION)
    savedStateHandle.remove<Boolean>(KEY_STORY_CAPTION_EXPANDED)
    savedStateHandle.remove<ArrayList<String>>(KEY_STORY_ORDERED_IDS)
  }

  private fun currentValidStories(candidateStories: List<AcademyStory>? = null): List<AcademyStory> {
    val now = wallClockMs()
    val pool =
      when {
        !candidateStories.isNullOrEmpty() -> candidateStories
        uiState.value.stories.isNotEmpty() -> uiState.value.stories
        else -> fallbackStoriesPool
      }
    return pool.filter { academyRepository.isStoryValidAt(it, nowEpochMs = now) }
  }

  private fun findStoryById(storyId: String, candidateStories: List<AcademyStory>? = null): AcademyStory? {
    val pool =
      when {
        !candidateStories.isNullOrEmpty() -> candidateStories
        uiState.value.stories.isNotEmpty() -> uiState.value.stories
        else -> fallbackStoriesPool
      }
    return pool.firstOrNull { it.id == storyId }
  }

  private fun cancelStoryTimerInternal() {
    storyTimerGeneration++
    storyTimerJob?.cancel()
    storyTimerJob = null
    storyTimerAnchorMonotonicMs = null
  }

  private fun startStoryTimerJob(expectedStoryId: String, expectedGen: Long) {
    storyTimerJob?.cancel()
    storyTimerAnchorMonotonicMs = monotonicClockMs()
    storyTimerJob =
      viewModelScope.launch {
        while (isActive && storyTimerGeneration == expectedGen) {
          delay(storyTickIntervalMs)
          if (storyTimerGeneration != expectedGen) return@launch
          val cur = navState.value.storyViewerState
          if (!cur.isRunning || cur.activeStoryId != expectedStoryId) return@launch
          tickStoryTimer()
        }
      }
  }

  /** Computes monotonic elapsed time while running; advances/closes on reaching zero. */
  fun tickStoryTimer() {
    val cur = navState.value.storyViewerState
    if (!cur.isRunning || cur.isPausedByHold || cur.isPausedByLifecycle || cur.isPausedByCaption) return
    val storyId = cur.activeStoryId ?: return
    val anchor = storyTimerAnchorMonotonicMs ?: return
    val nowMono = monotonicClockMs()
    val elapsed = (nowMono - anchor).coerceAtLeast(0L)
    if (elapsed == 0L) return
    storyTimerAnchorMonotonicMs = nowMono
    val newRemaining = (cur.remainingMs - elapsed).coerceAtLeast(0L)
    val updated = cur.copy(remainingMs = newRemaining)
    navState.update { it.copy(storyViewerState = updated) }
    persistStoryTimerSnapshot(updated)
    if (newRemaining <= 0L) {
      advanceStoryGuarded(expectedStoryId = storyId, expectedGen = storyTimerGeneration)
    }
  }

  private fun computeRemainingWhileRunning(cur: StoryViewerTimerState): Long {
    if (!cur.isRunning) return cur.remainingMs
    val anchor = storyTimerAnchorMonotonicMs ?: return cur.remainingMs
    val elapsed = (monotonicClockMs() - anchor).coerceAtLeast(0L)
    return (cur.remainingMs - elapsed).coerceAtLeast(0L)
  }

  private fun showStoryInternal(
    story: AcademyStory,
    orderedIds: List<String>,
    remainingMs: Long = STORY_DISPLAY_DURATION_MS,
    startRunning: Boolean = true,
    pausedByLifecycle: Boolean = false,
    pausedByCaption: Boolean = false,
    captionExpanded: Boolean = false,
  ) {
    cancelStoryTimerInternal()
    val gen = storyTimerGeneration
    val clampedRemaining = remainingMs.coerceIn(0L, STORY_DISPLAY_DURATION_MS)
    val shouldRun = startRunning && !pausedByLifecycle && !pausedByCaption && clampedRemaining > 0L
    val newState =
      StoryViewerTimerState(
        activeStoryId = story.id,
        orderedStoryIds = orderedIds,
        remainingMs = clampedRemaining,
        isRunning = shouldRun,
        isPausedByHold = false,
        isPausedByLifecycle = pausedByLifecycle,
        isPausedByCaption = pausedByCaption,
        isCaptionExpanded = captionExpanded,
        durationMs = STORY_DISPLAY_DURATION_MS,
      )
    navState.update {
      it.copy(
        selectedStoryForPreview = story,
        storyViewerState = newState,
      )
    }
    persistStoryTimerSnapshot(newState)
    markStoryViewed(story.id)
    if (shouldRun) {
      startStoryTimerJob(expectedStoryId = story.id, expectedGen = gen)
    }
  }

  fun openStoryPreview(
    story: AcademyStory?,
    orderedStories: List<AcademyStory>? = null,
  ) {
    if (story == null) {
      closeStoryViewer()
      return
    }
    if (!orderedStories.isNullOrEmpty()) {
      fallbackStoriesPool = orderedStories
    }
    val currentTimer = navState.value.storyViewerState
    // Avoid resetting timer or creating a parallel timer when rebinding the same active story
    if (currentTimer.activeStoryId == story.id && navState.value.selectedStoryForPreview?.id == story.id) {
      return
    }
    // Check if SavedStateHandle holds a restorable snapshot for this storyId (Activity recreation)
    val savedId = savedStateHandle?.get<String>(KEY_STORY_ACTIVE_ID)
    if (savedId == story.id) {
      val savedRemaining =
        savedStateHandle.get<Long>(KEY_STORY_REMAINING_MS) ?: STORY_DISPLAY_DURATION_MS
      val savedRunning = savedStateHandle.get<Boolean>(KEY_STORY_IS_RUNNING) ?: true
      val savedPausedLifecycle = savedStateHandle.get<Boolean>(KEY_STORY_PAUSED_BY_LIFECYCLE) ?: false
      val savedPausedCaption = savedStateHandle.get<Boolean>(KEY_STORY_PAUSED_BY_CAPTION) ?: false
      val savedCaptionExpanded = savedStateHandle.get<Boolean>(KEY_STORY_CAPTION_EXPANDED) ?: false
      val validNow = currentValidStories(orderedStories)
      val validById = validNow.associateBy { it.id }
      val target = validById[story.id]
      if (target != null) {
        val savedIds =
          savedStateHandle.get<ArrayList<String>>(KEY_STORY_ORDERED_IDS)
            ?.filter { it in validById }
            .orEmpty()
        val ids = savedIds.ifEmpty { validNow.map { it.id } }
        showStoryInternal(
          story = target,
          orderedIds = ids,
          remainingMs = savedRemaining,
          startRunning = savedRunning,
          pausedByLifecycle = savedPausedLifecycle,
          pausedByCaption = savedPausedCaption,
          captionExpanded = savedCaptionExpanded,
        )
        return
      }
    }

    val valid = currentValidStories(orderedStories)
    if (valid.isEmpty()) {
      closeStoryViewer()
      return
    }
    val target =
      valid.firstOrNull { it.id == story.id }
        ?: run {
          // Requested story is expired/deleted/unavailable -> skip to first valid story or close
          valid.firstOrNull() ?: return closeStoryViewer()
        }
    showStoryInternal(
      story = target,
      orderedIds = valid.map { it.id },
      remainingMs = STORY_DISPLAY_DURATION_MS,
      startRunning = true,
    )
  }

  /** Restores saved story viewer state after Activity/ViewModel recreation without resetting 15s timer. */
  fun restoreStoryViewerFromSavedState(availableStories: List<AcademyStory>? = null) {
    val handle = savedStateHandle ?: return
    val savedId = handle.get<String>(KEY_STORY_ACTIVE_ID) ?: return
    val savedRemaining = handle.get<Long>(KEY_STORY_REMAINING_MS) ?: STORY_DISPLAY_DURATION_MS
    val savedRunning = handle.get<Boolean>(KEY_STORY_IS_RUNNING) ?: false
    val savedPausedLifecycle = handle.get<Boolean>(KEY_STORY_PAUSED_BY_LIFECYCLE) ?: false
    val savedPausedCaption = handle.get<Boolean>(KEY_STORY_PAUSED_BY_CAPTION) ?: false
    val savedCaptionExpanded = handle.get<Boolean>(KEY_STORY_CAPTION_EXPANDED) ?: false
    if (!availableStories.isNullOrEmpty()) {
      fallbackStoriesPool = availableStories
    }
    val valid = currentValidStories(availableStories)
    val validById = valid.associateBy { it.id }
    val savedIds =
      handle.get<ArrayList<String>>(KEY_STORY_ORDERED_IDS)
        ?.filter { it in validById }
        .orEmpty()
    val restoredIds = savedIds.ifEmpty { valid.map { it.id } }
    val match = validById[savedId]
    if (match != null) {
      showStoryInternal(
        story = match,
        orderedIds = restoredIds,
        remainingMs = savedRemaining,
        startRunning = savedRunning,
        pausedByLifecycle = savedPausedLifecycle,
        pausedByCaption = savedPausedCaption,
        captionExpanded = savedCaptionExpanded,
      )
    } else if (valid.isNotEmpty()) {
      showStoryInternal(
        story = valid.first(),
        orderedIds = restoredIds,
        remainingMs = STORY_DISPLAY_DURATION_MS,
        startRunning = true,
      )
    } else {
      closeStoryViewer()
    }
  }

  fun pauseStoryByHold() {
    val cur = navState.value.storyViewerState
    if (cur.activeStoryId == null || cur.isPausedByHold) return
    val remaining = computeRemainingWhileRunning(cur)
    cancelStoryTimerInternal()
    val updated = cur.copy(remainingMs = remaining, isRunning = false, isPausedByHold = true)
    navState.update { it.copy(storyViewerState = updated) }
    persistStoryTimerSnapshot(updated)
  }

  fun pauseStoryByCaption() {
    val cur = navState.value.storyViewerState
    if (cur.activeStoryId == null) return
    val remaining = computeRemainingWhileRunning(cur)
    cancelStoryTimerInternal()
    val updated =
      cur.copy(
        remainingMs = remaining,
        isRunning = false,
        isPausedByCaption = true,
        isCaptionExpanded = true,
      )
    navState.update { it.copy(storyViewerState = updated) }
    persistStoryTimerSnapshot(updated)
  }

  fun collapseStoryCaption() {
    val cur = navState.value.storyViewerState
    if (cur.activeStoryId == null || !cur.isCaptionExpanded) return
    // Keep isPausedByCaption = true and isRunning = false until manual navigation to another story.
    val updated = cur.copy(isCaptionExpanded = false, isRunning = false)
    navState.update { it.copy(storyViewerState = updated) }
    persistStoryTimerSnapshot(updated)
  }

  fun resumeStoryFromHold() {
    val cur = navState.value.storyViewerState
    if (cur.activeStoryId == null || !cur.isPausedByHold) return
    val storyId = cur.activeStoryId
    val candidate = findStoryById(storyId)
    val now = wallClockMs()
    if (candidate == null || !academyRepository.isStoryValidAt(candidate, nowEpochMs = now)) {
      advanceStoryGuarded(expectedStoryId = storyId, expectedGen = storyTimerGeneration)
      return
    }
    if (cur.isPausedByLifecycle || cur.isPausedByCaption) {
      val updated = cur.copy(isPausedByHold = false, isRunning = false)
      navState.update { it.copy(storyViewerState = updated) }
      persistStoryTimerSnapshot(updated)
      return
    }
    val gen = storyTimerGeneration
    val updated = cur.copy(isPausedByHold = false, isRunning = true)
    navState.update { it.copy(storyViewerState = updated) }
    persistStoryTimerSnapshot(updated)
    startStoryTimerJob(expectedStoryId = storyId, expectedGen = gen)
  }

  fun pauseStoryByLifecycle() {
    val cur = navState.value.storyViewerState
    if (cur.activeStoryId == null || cur.isPausedByLifecycle) return
    val remaining = computeRemainingWhileRunning(cur)
    cancelStoryTimerInternal()
    val updated = cur.copy(remainingMs = remaining, isRunning = false, isPausedByLifecycle = true)
    navState.update { it.copy(storyViewerState = updated) }
    persistStoryTimerSnapshot(updated)
  }

  fun resumeStoryFromLifecycle() {
    val cur = navState.value.storyViewerState
    val storyId = cur.activeStoryId ?: return
    if (!cur.isPausedByLifecycle) return
    val now = wallClockMs()
    val candidate = findStoryById(storyId)
    if (candidate == null || !academyRepository.isStoryValidAt(candidate, nowEpochMs = now)) {
      // Story expired or disappeared while in background -> skip to next valid or close
      val valid = currentValidStories()
      val validById = valid.associateBy { it.id }
      val scopedIds =
        cur.orderedStoryIds.filter { it in validById }.ifEmpty { valid.map { it.id } }
      val oldIdx = cur.orderedStoryIds.indexOf(storyId)
      val nextValid =
        cur.orderedStoryIds
          .drop((oldIdx + 1).coerceAtLeast(0))
          .firstNotNullOfOrNull { id -> validById[id] }
          ?: scopedIds.firstOrNull()?.let { validById[it] }
      if (nextValid != null) {
        showStoryInternal(nextValid, scopedIds, STORY_DISPLAY_DURATION_MS, startRunning = true)
      } else {
        closeStoryViewer()
      }
      return
    }
    if (cur.isPausedByHold || cur.isPausedByCaption) {
      val updated = cur.copy(isPausedByLifecycle = false, isRunning = false)
      navState.update { it.copy(storyViewerState = updated) }
      persistStoryTimerSnapshot(updated)
      return
    }
    if (cur.remainingMs <= 0L) {
      advanceStoryGuarded(expectedStoryId = storyId, expectedGen = storyTimerGeneration)
      return
    }
    val gen = storyTimerGeneration
    val updated = cur.copy(isPausedByLifecycle = false, isRunning = true)
    navState.update { it.copy(storyViewerState = updated) }
    persistStoryTimerSnapshot(updated)
    startStoryTimerJob(expectedStoryId = storyId, expectedGen = gen)
  }

  private fun advanceStoryGuarded(expectedStoryId: String, expectedGen: Long) {
    if (storyTransitionLock) return
    val cur = navState.value.storyViewerState
    if (cur.activeStoryId != expectedStoryId || storyTimerGeneration != expectedGen) return
    storyTransitionLock = true
    try {
      navigateStoryNextInternal(cur)
    } finally {
      storyTransitionLock = false
    }
  }

  fun navigateStoryNext() {
    if (storyTransitionLock) return
    storyTransitionLock = true
    try {
      navigateStoryNextInternal(navState.value.storyViewerState)
    } finally {
      storyTransitionLock = false
    }
  }

  private fun navigateStoryNextInternal(cur: StoryViewerTimerState) {
    val currentId = cur.activeStoryId ?: return closeStoryViewer()
    val valid = currentValidStories()
    val validById = valid.associateBy { it.id }
    val ids = cur.orderedStoryIds.ifEmpty { valid.map { it.id } }
    val scopedValidIds = ids.filter { it in validById }.ifEmpty { valid.map { it.id } }
    val currentIndex = ids.indexOf(currentId)
    val nextValid =
      if (currentIndex >= 0) {
        ids.drop(currentIndex + 1).firstNotNullOfOrNull { id -> validById[id] }
      } else {
        scopedValidIds.firstOrNull()?.let { validById[it] }
      }
    if (nextValid != null) {
      showStoryInternal(
        story = nextValid,
        orderedIds = scopedValidIds,
        remainingMs = STORY_DISPLAY_DURATION_MS,
        startRunning = true,
      )
    } else {
      // Last story reached or no valid stories left -> auto-close viewer
      closeStoryViewer()
    }
  }

  fun navigateStoryPrevious() {
    if (storyTransitionLock) return
    storyTransitionLock = true
    try {
      val cur = navState.value.storyViewerState
      val currentId = cur.activeStoryId ?: return closeStoryViewer()
      val valid = currentValidStories()
      if (valid.isEmpty()) {
        closeStoryViewer()
        return
      }
      val validById = valid.associateBy { it.id }
      val ids = cur.orderedStoryIds.ifEmpty { valid.map { it.id } }
      val scopedValidIds = ids.filter { it in validById }.ifEmpty { valid.map { it.id } }
      val currentIndex = ids.indexOf(currentId)
      val prevValid =
        if (currentIndex > 0) {
          ids.take(currentIndex).reversed().firstNotNullOfOrNull { id -> validById[id] }
        } else {
          null
        }
      if (prevValid != null) {
        showStoryInternal(
          story = prevValid,
          orderedIds = scopedValidIds,
          remainingMs = STORY_DISPLAY_DURATION_MS,
          startRunning = true,
        )
      } else {
        // Already at first story -> stay on first valid story without replacing the scoped queue
        val stayStory = validById[currentId] ?: scopedValidIds.firstOrNull()?.let { validById[it] } ?: valid.first()
        showStoryInternal(
          story = stayStory,
          orderedIds = scopedValidIds,
          remainingMs = STORY_DISPLAY_DURATION_MS,
          startRunning = true,
        )
      }
    } finally {
      storyTransitionLock = false
    }
  }

  val storyViewerStateSnapshot: StoryViewerTimerState
    get() = navState.value.storyViewerState

  val selectedStoryForPreviewSnapshot: AcademyStory?
    get() = navState.value.selectedStoryForPreview

  fun closeStoryViewer() {
    cancelStoryTimerInternal()
    navState.update {
      it.copy(
        selectedStoryForPreview = null,
        storyViewerState = StoryViewerTimerState(),
      )
    }
    clearPersistedStoryTimer()
  }

  fun markStoryViewed(storyId: String) {
    val state = uiState.value
    val viewerId =
      state.activeUser?.userId?.takeIf { it.isNotBlank() }
        ?: state.activeUserId.takeIf { it.isNotBlank() }
        ?: when (state.currentRole) {
          UserRole.STUDENT -> state.activeStudentProfile?.id
          UserRole.COACH -> state.activeCoachProfile?.coachId
          UserRole.MANAGER -> null
        }?.takeIf { it.isNotBlank() }
        ?: actorIdentifier()
    if (viewerId.isBlank() || state.activeCenterId.isBlank() || storyId.isBlank()) return
    val story = findStoryById(storyId) ?: return
    if (story.centerId != state.activeCenterId) return
    // Never record or mark a publisher viewing their own story
    val isAuthor =
      story.createdByUserId.isNotBlank() &&
        (story.createdByUserId == viewerId ||
          story.createdByUserId == state.activeUserId ||
          story.createdByUserId == state.activeUser?.username ||
          story.createdByUserId == actorIdentifier())
    if (isAuthor) return
    // Never record views for pending, archived, hidden, unpublished, or expired stories
    val now = wallClockMs()
    if (!academyRepository.isStoryValidAt(story, nowEpochMs = now)) return
    navState.update { it.copy(viewedStoryIds = it.viewedStoryIds + storyId) }
    viewModelScope.launch {
      academyRepository.markStoryViewed(
        centerId = state.activeCenterId,
        storyId = storyId,
        viewerUserId = viewerId,
      )
    }
  }

  suspend fun loadStoryViewers(storyId: String): Result<List<com.example.model.StoryViewerInfo>> {
    val state = uiState.value
    val requesterId =
      state.activeUser?.userId?.takeIf { it.isNotBlank() }
        ?: state.activeUserId.takeIf { it.isNotBlank() }
        ?: actorIdentifier()
    return academyRepository.getStoryViewers(
      centerId = state.activeCenterId,
      storyId = storyId,
      requesterUserId = requesterId,
      canManageContent = state.permissions.canManageCommunityContent,
    )
  }

  suspend fun saveStory(request: SaveStoryRequest): Result<AcademyStory> {
    val state = uiState.value
    val canManage = state.permissions.canManageCommunityContent
    val mode = state.storyPublishingSettings.modeFor(state.currentRole)
    if (!canManage && mode == StoryPublishMode.VIEW_ONLY) {
      return Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
    }
    val authorName =
      state.activeUser?.displayName?.get(state.language)?.ifBlank {
        state.activeUser?.username.orEmpty()
      } ?: request.authorDisplayName
    return academyRepository.saveStory(
      request =
        request.copy(
          centerId = state.activeCenterId,
          authorRole = state.currentRole,
          authorDisplayName = authorName,
          actorUserId = actorIdentifier(),
        ),
      canManageContent = canManage,
    )
  }

  suspend fun approveStory(storyId: String): Result<AcademyStory> {
    val state = uiState.value
    if (!state.permissions.canManageCommunityContent) {
      return Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
    }
    return academyRepository.approveStory(
      centerId = state.activeCenterId,
      storyId = storyId,
      canManageContent = state.permissions.canManageCommunityContent,
    )
  }

  suspend fun updateStoryPublishingSettings(
    coachMode: StoryPublishMode,
    studentMode: StoryPublishMode,
  ): Result<StoryPublishingSettings> {
    val state = uiState.value
    if (!state.permissions.canManageCommunityContent) {
      return Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
    }
    return academyRepository.updateStoryPublishingSettings(
      centerId = state.activeCenterId,
      coachMode = coachMode,
      studentMode = studentMode,
      actorUserId = actorIdentifier(),
      canManageContent = state.permissions.canManageCommunityContent,
    )
  }

  suspend fun archiveStory(storyId: String): Result<AcademyStory> {
    val state = uiState.value
    return academyRepository.archiveStory(
      centerId = state.activeCenterId,
      storyId = storyId,
      canManageContent = state.permissions.canManageCommunityContent,
    )
  }

  suspend fun restoreStory(
    storyId: String,
    newExpiresAtDateIso: String? = null,
  ): Result<AcademyStory> {
    val state = uiState.value
    return academyRepository.restoreStory(
      centerId = state.activeCenterId,
      storyId = storyId,
      newExpiresAtDateIso = newExpiresAtDateIso,
      canManageContent = state.permissions.canManageCommunityContent,
    )
  }

  suspend fun deleteStory(storyId: String): Result<Unit> {
    val state = uiState.value
    val requesterId =
      state.activeUser?.userId?.takeIf { it.isNotBlank() } ?: state.activeUserId
    return academyRepository.deleteStory(
      centerId = state.activeCenterId,
      storyId = storyId,
      canManageContent = state.permissions.canManageCommunityContent,
      requesterUserId = requesterId,
    )
  }

  suspend fun saveAchievement(request: SaveAchievementRequest): Result<Achievement> {
    val state = uiState.value
    return academyRepository.saveAchievement(
      request =
        request.copy(
          centerId = state.activeCenterId,
          actorUserId = actorIdentifier(),
        ),
      canManageContent = state.permissions.canManageCommunityContent,
    )
  }

  suspend fun archiveAchievement(achievementId: String): Result<Achievement> {
    val state = uiState.value
    return academyRepository.setAchievementPublishStatus(
      centerId = state.activeCenterId,
      achievementId = achievementId,
      newStatus = AchievementPublishStatus.ARCHIVED,
      canManageContent = state.permissions.canManageCommunityContent,
    )
  }

  suspend fun hideAchievement(achievementId: String): Result<Achievement> {
    val state = uiState.value
    return academyRepository.setAchievementPublishStatus(
      centerId = state.activeCenterId,
      achievementId = achievementId,
      newStatus = AchievementPublishStatus.HIDDEN,
      canManageContent = state.permissions.canManageCommunityContent,
    )
  }

  suspend fun restoreAchievement(achievementId: String): Result<Achievement> {
    val state = uiState.value
    return academyRepository.setAchievementPublishStatus(
      centerId = state.activeCenterId,
      achievementId = achievementId,
      newStatus = AchievementPublishStatus.PUBLISHED,
      canManageContent = state.permissions.canManageCommunityContent,
    )
  }

  suspend fun deleteAchievement(achievementId: String): Result<Unit> {
    val state = uiState.value
    return academyRepository.deleteAchievement(
      centerId = state.activeCenterId,
      achievementId = achievementId,
      canManageContent = state.permissions.canManageCommunityContent,
    )
  }

  fun resetDemoData() {
    val state = uiState.value
    if (!state.isLoggedIn || state.currentRole != UserRole.MANAGER || !state.permissions.canResetDemoData) return
    val actor = currentSessionActor(state)
    viewModelScope.launch {
      academyRepository.resetDefaultCenter(actor)
      academyRepository.updateAcademyProfile(SampleAcademyData.defaultProfile)
      navState.update { it.copy(settingsSaveSuccess = true, settingsSaveError = null) }
    }
  }

  private suspend fun ensureQrInternal(preferredCenterId: String) {
    navState.update { it.copy(qrLoading = true, qrLoadError = false) }
    runCatching {
      val actualCenterId = authSessionRepository.resolveActualCenterId(preferredCenterId)
      academyRepository.ensureSeeded(actualCenterId)
      academyRepository.getOrEnsureAcademyQrPair(actualCenterId)
    }.fold(
      onSuccess = {
        navState.update { it.copy(qrLoading = false, qrLoadError = false) }
      },
      onFailure = {
        navState.update { it.copy(qrLoading = false, qrLoadError = true) }
      },
    )
  }

  fun ensureAcademyQrTokensReady() {
    val state = uiState.value
    if (!state.permissions.canManageAcademySettings) return
    if (navState.value.qrLoading) return
    viewModelScope.launch {
      ensureQrInternal(state.activeCenterId)
    }
  }

  suspend fun regenerateAcademyQrToken(type: QrTokenType): Result<AcademyQrPair> {
    val state = uiState.value
    if (!state.permissions.canManageAcademySettings) {
      return Result.failure(AttendanceOperationException(AttendanceErrorCode.PERMISSION_DENIED))
    }
    val actualCenterId = authSessionRepository.resolveActualCenterId(state.activeCenterId)
    return academyRepository.regenerateAcademyQrToken(
      centerId = actualCenterId,
      type = type,
      performedBy = actorIdentifier(),
    )
  }

  suspend fun checkInWithQr(rawQrInput: String): Result<AcademyAttendanceLog> {
    val state = uiState.value
    val studentId =
      state.activeStudentProfile?.id
        ?: return Result.failure(AttendanceOperationException(AttendanceErrorCode.STUDENT_NOT_FOUND))
    return academyRepository.checkInStudentWithQr(
      centerId = state.activeCenterId,
      studentId = studentId,
      rawQrInput = rawQrInput,
    )
  }

  suspend fun checkOutWithQr(rawQrInput: String): Result<AcademyAttendanceLog> {
    val state = uiState.value
    val studentId =
      state.activeStudentProfile?.id
        ?: return Result.failure(AttendanceOperationException(AttendanceErrorCode.STUDENT_NOT_FOUND))
    return academyRepository.checkOutStudentWithQr(
      centerId = state.activeCenterId,
      studentId = studentId,
      rawQrInput = rawQrInput,
    )
  }

  suspend fun correctGeneralAttendance(
    attendanceId: String,
    newStatus: GeneralAttendanceStatus,
    newCheckInTime: String,
    newCheckOutTime: String?,
    reason: String,
  ): Result<AcademyAttendanceLog> {
    val state = uiState.value
    return academyRepository.correctGeneralAttendance(
      centerId = state.activeCenterId,
      attendanceId = attendanceId,
      newStatus = newStatus,
      newCheckInTime = newCheckInTime,
      newCheckOutTime = newCheckOutTime,
      reason = reason,
      performedBy = actorIdentifier(),
      canCorrect =
        state.permissions.canManageAcademySettings ||
          (state.permissions.canManageStudents && state.currentRole == UserRole.MANAGER),
      performedByRole = state.currentRole.name,
    )
  }

  suspend fun correctCourseAttendance(
    recordId: String,
    newStatus: AttendanceStatus,
    newCheckInTime: String,
    reason: String,
  ): Result<AttendanceRecord> {
    val state = uiState.value
    val allowedForCoach =
      state.currentRole != UserRole.COACH ||
        (state.attendanceSettings.courseAttendanceEnabled &&
          state.attendanceSettings.coachCanEditCourseAttendance &&
          state.attendance.any { it.recordId == recordId })
    return academyRepository.correctCourseAttendance(
      centerId = state.activeCenterId,
      recordId = recordId,
      newStatus = newStatus,
      newCheckInTime = newCheckInTime,
      reason = reason,
      performedBy = actorIdentifier(),
      canConfirm = state.permissions.canRecordAttendance && allowedForCoach,
      performedByRole = state.currentRole.name,
      gracePeriodElapsed = true,
    )
  }

  suspend fun saveAttendanceSettings(
    settings: com.example.model.AttendanceSettings,
  ): Result<com.example.model.AttendanceSettings> {
    val state = uiState.value
    return academyRepository.saveAttendanceSettings(
      settings = settings.copy(centerId = state.activeCenterId),
      canManage = state.currentRole == UserRole.MANAGER && state.permissions.canManageAcademySettings,
      performedBy = actorIdentifier(),
    )
  }

  suspend fun prepareCourseQrToken(
    courseId: String,
    sessionId: String? = null,
  ): Result<com.example.model.CourseQrTokenBlueprint> {
    val state = uiState.value
    if (state.currentRole != UserRole.MANAGER || !state.permissions.canManageAcademySettings) {
      return Result.failure(
        com.example.model.AttendanceOperationException(
          com.example.model.AttendanceErrorCode.PERMISSION_DENIED,
        ),
      )
    }
    return academyRepository.prepareCourseQrToken(
      centerId = state.activeCenterId,
      courseId = courseId,
      sessionId = sessionId,
      performedBy = actorIdentifier(),
    )
  }

  suspend fun recordCourseAttendanceWithQr(rawQrInput: String): Result<AttendanceRecord> {
    val state = uiState.value
    val studentId = state.activeUser?.linkedEntityId.orEmpty()
    if (state.currentRole != UserRole.STUDENT || studentId.isBlank()) {
      return Result.failure(
        com.example.model.AttendanceOperationException(
          com.example.model.AttendanceErrorCode.PERMISSION_DENIED,
        ),
      )
    }
    return academyRepository.recordCourseAttendanceWithQr(
      centerId = state.activeCenterId,
      studentId = studentId,
      rawQrInput = rawQrInput,
    )
  }

  suspend fun scanSmartQr(rawQrInput: String): Result<com.example.model.SmartQrScanResult> {
    val state = uiState.value
    val studentId =
      state.activeStudentProfile?.id
        ?: state.activeUser?.linkedEntityId?.takeIf { it.isNotBlank() }
        ?: return Result.failure(AttendanceOperationException(AttendanceErrorCode.STUDENT_NOT_FOUND))
    val parsed =
      com.example.domain.QrTokenCodec.parsePayload(rawQrInput)
        ?: return Result.failure(AttendanceOperationException(AttendanceErrorCode.INVALID_QR_FORMAT))
    if (parsed.centerId != state.activeCenterId) {
      return Result.failure(AttendanceOperationException(AttendanceErrorCode.WRONG_CENTER))
    }
    return when (parsed.tokenType) {
      QrTokenType.ACADEMY_CHECK_IN ->
        academyRepository.checkInStudentWithQr(
          centerId = state.activeCenterId,
          studentId = studentId,
          rawQrInput = rawQrInput,
        ).map { com.example.model.SmartQrScanResult.AcademyCheckIn(it) }
      QrTokenType.ACADEMY_CHECK_OUT ->
        academyRepository.checkOutStudentWithQr(
          centerId = state.activeCenterId,
          studentId = studentId,
          rawQrInput = rawQrInput,
        ).map { com.example.model.SmartQrScanResult.AcademyCheckOut(it) }
      QrTokenType.COURSE_ATTENDANCE, QrTokenType.SESSION_ATTENDANCE -> {
        if (state.currentRole != UserRole.STUDENT) {
          return Result.failure(AttendanceOperationException(AttendanceErrorCode.PERMISSION_DENIED))
        }
        academyRepository.recordCourseAttendanceWithQr(
          centerId = state.activeCenterId,
          studentId = studentId,
          rawQrInput = rawQrInput,
        ).map { com.example.model.SmartQrScanResult.CourseAttendance(it) }
      }
    }
  }

  suspend fun addStudentNote(
    studentId: String,
    title: String,
    details: String,
    visibleToStudent: Boolean = false,
  ): Result<com.example.model.StudentNote> {
    val state = uiState.value
    val canWrite =
      state.currentRole == UserRole.MANAGER ||
        (state.currentRole == UserRole.COACH && state.students.any { it.id == studentId })
    val authorName =
      state.activeUser?.displayName?.get(state.language)?.takeIf { it.isNotBlank() }
        ?: actorIdentifier()
    return academyRepository.addStudentNote(
      centerId = state.activeCenterId,
      studentId = studentId,
      title = title,
      details = details,
      authorUserId = state.activeUserId,
      authorName = authorName,
      authorRole = state.currentRole.name,
      canWrite = canWrite,
      visibleToStudent = visibleToStudent,
    )
  }

  suspend fun editStudentNote(
    noteId: String,
    newTitle: String,
    newDetails: String,
    reason: String,
    visibleToStudent: Boolean? = null,
  ): Result<com.example.model.StudentNote> {
    val state = uiState.value
    val canEdit = state.currentRole == UserRole.MANAGER || state.currentRole == UserRole.COACH
    val editorName =
      state.activeUser?.displayName?.get(state.language)?.takeIf { it.isNotBlank() }
        ?: actorIdentifier()
    return academyRepository.editStudentNote(
      centerId = state.activeCenterId,
      noteId = noteId,
      newTitle = newTitle,
      newDetails = newDetails,
      reason = reason,
      editedByUserId = state.activeUserId,
      editedByName = editorName,
      editedByRole = state.currentRole.name,
      canEdit = canEdit,
      visibleToStudent = visibleToStudent,
    )
  }

  private fun currentSessionActor(state: AcademyUiState = uiState.value): SessionActor =
    SessionActor(
      userId = state.activeUserId,
      role = state.currentRole,
      centerId = state.activeCenterId,
      linkedEntityId = state.activeUser?.linkedEntityId,
      displayName =
        state.activeUser?.displayName?.get(state.language)?.takeIf { it.isNotBlank() }
          ?: actorIdentifier(),
    )

  suspend fun saveCoachProfileDetails(
    details: CoachProfileDetails,
    reason: String = "",
  ): Result<CoachProfileDetails> {
    val state = uiState.value
    return academyRepository.saveCoachProfileDetails(
      actor = currentSessionActor(state),
      details = details.copy(centerId = state.activeCenterId),
      reason = reason,
    )
  }

  suspend fun addCoachDocument(
    coachId: String,
    title: String,
    docType: CoachDocumentType,
    relativePath: String,
    mimeType: String,
    issueDateIso: String = "",
    notes: String = "",
  ): Result<CoachDocument> {
    val state = uiState.value
    return academyRepository.addCoachDocument(
      actor = currentSessionActor(state),
      centerId = state.activeCenterId,
      coachId = coachId,
      title = title,
      docType = docType,
      relativePath = relativePath,
      mimeType = mimeType,
      issueDateIso = issueDateIso,
      notes = notes,
    )
  }

  suspend fun deleteCoachDocument(
    documentId: String,
    reason: String = "",
  ): Result<Unit> {
    val state = uiState.value
    return academyRepository.deleteCoachDocument(
      actor = currentSessionActor(state),
      centerId = state.activeCenterId,
      documentId = documentId,
      reason = reason,
    )
  }

  suspend fun addCoachEvaluation(
    coachId: String,
    rating: Int,
    summary: String,
    strengths: String = "",
    improvements: String = "",
    evaluationDateIso: String = RegistrationDateCalculator.todayIso(),
  ): Result<CoachEvaluation> {
    val state = uiState.value
    return academyRepository.addCoachEvaluation(
      actor = currentSessionActor(state),
      centerId = state.activeCenterId,
      coachId = coachId,
      rating = rating,
      summary = summary,
      strengths = strengths,
      improvements = improvements,
      evaluationDateIso = evaluationDateIso,
    )
  }

  suspend fun updateStudentNoteVisibility(
    noteId: String,
    visibleToStudent: Boolean,
  ): Result<com.example.model.StudentNote> {
    val state = uiState.value
    return academyRepository.updateStudentNoteVisibility(
      actor = currentSessionActor(state),
      centerId = state.activeCenterId,
      noteId = noteId,
      visibleToStudent = visibleToStudent,
    )
  }

  suspend fun submitStudentProfileEditRequest(
    request: StudentProfileEditRequest,
  ): Result<StudentProfileEditRequest> {
    val state = uiState.value
    val targetStudentId =
      if (state.currentRole == UserRole.STUDENT) {
        state.activeUser?.linkedEntityId ?: state.activeStudentProfile?.id ?: request.studentId
      } else {
        request.studentId
      }
    return academyRepository.submitStudentProfileEditRequest(
      actor = currentSessionActor(state),
      request = request.copy(centerId = state.activeCenterId, studentId = targetStudentId),
    )
  }

  suspend fun reviewStudentProfileEditRequest(
    requestId: String,
    approve: Boolean,
    reviewNote: String = "",
  ): Result<StudentProfileEditRequest> {
    val state = uiState.value
    return academyRepository.reviewStudentProfileEditRequest(
      actor = currentSessionActor(state),
      centerId = state.activeCenterId,
      requestId = requestId,
      approve = approve,
      reviewNote = reviewNote,
    )
  }

  // --- Dynamic Specializations, Independent Age Categories, Weekly Schedule & Actual Sessions ---

  suspend fun saveSpecialization(
    existingId: String? = null,
    name: BilingualText,
    legacyDiscipline: CourseDiscipline? = null,
  ): Result<Specialization> {
    val state = uiState.value
    return academyRepository.saveSpecialization(
      centerId = state.activeCenterId,
      existingId = existingId,
      name = name,
      legacyDiscipline = legacyDiscipline,
      canManage = state.permissions.canManageCourses || state.permissions.canManageCoaches,
    )
  }

  suspend fun setSpecializationArchived(
    specializationId: String,
    archived: Boolean,
  ): Result<Specialization> {
    val state = uiState.value
    return academyRepository.setSpecializationArchived(
      centerId = state.activeCenterId,
      specializationId = specializationId,
      archived = archived,
      canManage = state.permissions.canManageCourses || state.permissions.canManageCoaches,
    )
  }

  suspend fun saveAgeCategory(
    existingId: String? = null,
    name: BilingualText,
    minAge: Int? = null,
    maxAge: Int? = null,
  ): Result<AgeCategory> {
    val state = uiState.value
    return academyRepository.saveAgeCategory(
      centerId = state.activeCenterId,
      existingId = existingId,
      name = name,
      minAge = minAge,
      maxAge = maxAge,
      canManage = state.permissions.canManageCourses,
    )
  }

  suspend fun setAgeCategoryArchived(
    ageCategoryId: String,
    archived: Boolean,
  ): Result<AgeCategory> {
    val state = uiState.value
    return academyRepository.setAgeCategoryArchived(
      centerId = state.activeCenterId,
      ageCategoryId = ageCategoryId,
      archived = archived,
      canManage = state.permissions.canManageCourses,
    )
  }

  suspend fun saveWeeklyScheduleSlot(
    courseId: String,
    existingSlotId: String? = null,
    groupId: String? = null,
    coachIdOverride: String? = null,
    dayIndex: Int,
    startMinuteOfDay: Int,
    endMinuteOfDay: Int,
    hall: BilingualText = BilingualText("القاعة الرئيسية", "Ana Salon"),
    reason: String = "",
  ): Result<WeeklyScheduleSlot> {
    val state = uiState.value
    return academyRepository.saveWeeklyScheduleSlot(
      centerId = state.activeCenterId,
      courseId = courseId,
      existingSlotId = existingSlotId,
      groupId = groupId,
      coachIdOverride = coachIdOverride,
      dayIndex = dayIndex,
      startMinuteOfDay = startMinuteOfDay,
      endMinuteOfDay = endMinuteOfDay,
      hall = hall,
      reason = reason,
      performedBy = actorIdentifier(),
      canManage = state.permissions.canManageCourses,
    )
  }

  suspend fun deleteWeeklyScheduleSlot(
    slotId: String,
    reason: String = "",
  ): Result<Unit> {
    val state = uiState.value
    return academyRepository.deleteWeeklyScheduleSlot(
      centerId = state.activeCenterId,
      slotId = slotId,
      reason = reason,
      performedBy = actorIdentifier(),
      canManage = state.permissions.canManageCourses,
    )
  }

  suspend fun recordOrExecuteActualClassSession(
    courseId: String,
    groupId: String? = null,
    slotId: String? = null,
    coachIdOverride: String? = null,
    sessionDateIso: String = RegistrationDateCalculator.todayIso(),
    startMinuteOfDay: Int,
    endMinuteOfDay: Int,
    hall: BilingualText = BilingualText("القاعة الرئيسية", "Ana Salon"),
    markExecuted: Boolean = true,
    approvedForPay: Boolean = true,
    notes: String = "",
  ): Result<ActualClassSession> {
    val state = uiState.value
    return academyRepository.recordOrExecuteActualClassSession(
      centerId = state.activeCenterId,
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
      performedBy = actorIdentifier(),
      canManage = state.permissions.canManageCourses || state.permissions.canRecordAttendance,
    )
  }

  suspend fun markActualSessionExecuted(
    actualSessionId: String,
    approvedForPay: Boolean = true,
    notes: String = "",
  ): Result<ActualClassSession> {
    val state = uiState.value
    return academyRepository.markActualSessionExecuted(
      centerId = state.activeCenterId,
      actualSessionId = actualSessionId,
      approvedForPay = approvedForPay,
      notes = notes,
      performedBy = actorIdentifier(),
      canManage = state.permissions.canManageCourses,
    )
  }

  suspend fun overrideSingleOccurrence(
    actualSessionId: String? = null,
    slotId: String? = null,
    originalDateIso: String? = null,
    newDateIso: String,
    newStartMinuteOfDay: Int,
    newEndMinuteOfDay: Int,
    newCoachId: String? = null,
    hall: BilingualText? = null,
    reason: String,
  ): Result<ActualClassSession> {
    val state = uiState.value
    return academyRepository.overrideSingleOccurrence(
      centerId = state.activeCenterId,
      actualSessionId = actualSessionId,
      slotId = slotId,
      originalDateIso = originalDateIso,
      newDateIso = newDateIso,
      newStartMinuteOfDay = newStartMinuteOfDay,
      newEndMinuteOfDay = newEndMinuteOfDay,
      newCoachId = newCoachId,
      hall = hall,
      reason = reason,
      performedBy = actorIdentifier(),
      canManage = state.permissions.canManageCourses,
    )
  }

  suspend fun cancelSingleOccurrence(
    actualSessionId: String? = null,
    slotId: String? = null,
    sessionDateIso: String? = null,
    reason: String,
  ): Result<ActualClassSession> {
    val state = uiState.value
    return academyRepository.cancelSingleOccurrence(
      centerId = state.activeCenterId,
      actualSessionId = actualSessionId,
      slotId = slotId,
      sessionDateIso = sessionDateIso,
      reason = reason,
      performedBy = actorIdentifier(),
      canManage = state.permissions.canManageCourses,
    )
  }

  // --- Manager-only Coach Finance Operations ---

  suspend fun saveCoachAgreement(
    existingAgreementId: String? = null,
    coachId: String,
    paymentType: CoachPaymentType,
    monthlyFixedAmount: Int,
    percentageBps: Int,
    perSessionAmount: Int,
    eligibleCourseIds: List<String> = emptyList(),
    startDateIso: String = RegistrationDateCalculator.todayIso(),
    endDateIso: String = "",
    notes: String = "",
    editMode: CoachAgreementEditMode = CoachAgreementEditMode.KEEP_OLD_START_NEW_PERIOD,
    confirmRecalculate: Boolean = false,
    recalculatePeriodKey: String? = null,
  ): Result<CoachFinancialAgreement> {
    val state = uiState.value
    return academyRepository.saveCoachAgreement(
      centerId = state.activeCenterId,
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
      canManageFinance = state.permissions.canManageFinance,
      editMode = editMode,
      confirmRecalculate = confirmRecalculate,
      recalculatePeriodKey = recalculatePeriodKey,
    )
  }

  suspend fun calculateCoachAccruals(
    periodKey: String,
    periodStartIso: String,
    periodEndIso: String,
    coachIdFilter: String? = null,
  ): Result<List<CoachAccrual>> {
    val state = uiState.value
    return academyRepository.calculateCoachAccruals(
      centerId = state.activeCenterId,
      periodKey = periodKey,
      periodStartIso = periodStartIso,
      periodEndIso = periodEndIso,
      coachIdFilter = coachIdFilter,
      canManageFinance = state.permissions.canManageFinance,
    )
  }

  suspend fun approveCoachAccrual(accrualId: String): Result<CoachAccrual> {
    val state = uiState.value
    return academyRepository.approveCoachAccrual(
      centerId = state.activeCenterId,
      accrualId = accrualId,
      canManageFinance = state.permissions.canManageFinance,
    )
  }

  suspend fun lockCoachAccrual(accrualId: String): Result<CoachAccrual> {
    val state = uiState.value
    return academyRepository.lockCoachAccrual(
      centerId = state.activeCenterId,
      accrualId = accrualId,
      performedBy = actorIdentifier(),
      canManageFinance = state.permissions.canManageFinance,
    )
  }

  suspend fun addPostLockAdjustment(
    accrualId: String,
    deltaAmount: Int,
    reason: String,
  ): Result<CoachAccrual> {
    val state = uiState.value
    return academyRepository.addPostLockAdjustment(
      centerId = state.activeCenterId,
      accrualId = accrualId,
      deltaAmount = deltaAmount,
      reason = reason,
      performedBy = actorIdentifier(),
      canManageFinance = state.permissions.canManageFinance,
    )
  }

  suspend fun recordCoachPayout(
    accrualId: String,
    amount: Int,
    paymentMethod: PaymentMethod = PaymentMethod.CASH,
    payoutDateIso: String = RegistrationDateCalculator.todayIso(),
    idempotencyKey: String = generateOpaqueId("ikey"),
    notes: String = "",
  ): Result<CoachPayout> {
    val state = uiState.value
    return academyRepository.recordCoachPayout(
      centerId = state.activeCenterId,
      accrualId = accrualId,
      amount = amount,
      paymentMethod = paymentMethod,
      payoutDateIso = payoutDateIso,
      idempotencyKey = idempotencyKey,
      notes = notes,
      performedBy = actorIdentifier(),
      canManageFinance = state.permissions.canManageFinance,
    )
  }

  suspend fun saveCoachRewardOrGift(
    coachId: String,
    rewardType: CoachRewardType,
    title: String,
    description: String = "",
    estimatedValue: Int? = null,
    awardDateIso: String = RegistrationDateCalculator.todayIso(),
    reason: String = "",
    notes: String = "",
    markDeliveredNow: Boolean = false,
  ): Result<CoachRewardOrGift> {
    val state = uiState.value
    return academyRepository.saveCoachRewardOrGift(
      centerId = state.activeCenterId,
      coachId = coachId,
      rewardType = rewardType,
      title = title,
      description = description,
      estimatedValue = estimatedValue,
      awardDateIso = awardDateIso,
      reason = reason,
      notes = notes,
      markDeliveredNow = markDeliveredNow,
      recordedBy = actorIdentifier(),
      canManageFinance = state.permissions.canManageFinance,
    )
  }

  suspend fun markCoachRewardDelivered(
    rewardId: String,
    deliveredDateIso: String = RegistrationDateCalculator.todayIso(),
  ): Result<CoachRewardOrGift> {
    val state = uiState.value
    return academyRepository.markCoachRewardDelivered(
      centerId = state.activeCenterId,
      rewardId = rewardId,
      deliveredDateIso = deliveredDateIso,
      performedBy = actorIdentifier(),
      canManageFinance = state.permissions.canManageFinance,
    )
  }

  suspend fun cancelAndDeleteCoachReward(
    rewardId: String,
    reason: String = "",
  ): Result<Unit> {
    val state = uiState.value
    return academyRepository.cancelAndDeleteCoachReward(
      centerId = state.activeCenterId,
      rewardId = rewardId,
      reason = reason,
      canManageFinance = state.permissions.canManageFinance,
    )
  }

  companion object {
    const val KEY_STORY_ACTIVE_ID = "story_viewer_active_id"
    const val KEY_STORY_REMAINING_MS = "story_viewer_remaining_ms"
    const val KEY_STORY_IS_RUNNING = "story_viewer_is_running"
    const val KEY_STORY_PAUSED_BY_LIFECYCLE = "story_viewer_paused_by_lifecycle"
    const val KEY_STORY_PAUSED_BY_CAPTION = "story_viewer_paused_by_caption"
    const val KEY_STORY_CAPTION_EXPANDED = "story_viewer_caption_expanded"
    const val KEY_STORY_ORDERED_IDS = "story_viewer_ordered_ids"

    fun factory(context: Context): ViewModelProvider.Factory {
      val appContext = context.applicationContext
      return viewModelFactory {
        initializer {
          val savedStateHandle = createSavedStateHandle()
          val database = AcademyDatabase.getInstance(appContext)
          val preferencesRepo = AppPreferencesRepository.create(appContext)
          val academyRepo =
            OfflineFirstAcademyRepository(
              database = database,
              qrPosterStorage = preferencesRepo,
              appFilesDir = appContext.filesDir,
            )
          val authRepo =
            LocalSessionAuthRepository(
              coreDao = database.coreDao(),
              academyRepository = academyRepo,
              preferencesRepository = preferencesRepo,
              cloudSyncGateway = UnconfiguredCloudSyncGateway(),
              coachDao = database.coachDao(),
            )
          AcademyViewModel(
            academyRepository = academyRepo,
            authSessionRepository = authRepo,
            persistLogoUri = { uri, centerId ->
              AppPreferencesRepository.persistPickedLogoToInternalStorage(
                appContext,
                uri,
                centerId,
              )
            },
            persistStudentPhotoUri = { uri, studentId, centerId ->
              AppPreferencesRepository.persistStudentPhotoToInternalStorage(
                appContext,
                uri,
                studentId,
                centerId,
              )
            },
            persistCourseImageUri = { uri, courseHint, centerId ->
              AppPreferencesRepository.persistCourseImageToInternalStorage(
                appContext,
                uri,
                courseHint,
                centerId,
              )
            },
            deleteManagedImageIfReplaced = { oldUri, newUri, folderName, centerId ->
              AppPreferencesRepository.deleteManagedEntityImageIfReplaced(
                filesDir = appContext.filesDir,
                oldUri = oldUri,
                newUri = newUri,
                folderName = folderName,
                centerId = centerId,
              )
            },
            savedStateHandle = savedStateHandle,
          )
        }
      }
    }
  }
}
