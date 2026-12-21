package com.example.ui.screens.manager

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.AssignmentInd
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import com.example.ui.theme.LocalAcademyThemeTokens
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.localization.AppStrings
import com.example.model.AcademyAttendanceLog
import com.example.model.AcademyMessage
import com.example.model.AcademyProfile
import com.example.model.ConversationStatus
import com.example.model.DirectConversation
import com.example.model.DirectMessage
import com.example.ui.components.ManagerMessagingHubScreen
import com.example.model.AcademyQrPair
import com.example.model.AcademyStory
import com.example.model.Achievement
import com.example.model.ActualClassSession
import com.example.model.AppLanguage
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.BilingualText
import com.example.model.CoachAccrual
import com.example.model.CoachDocument
import com.example.model.CoachDocumentType
import com.example.model.CoachEvaluation
import com.example.model.CoachFinancialAgreement
import com.example.model.CoachAgreementEditMode
import com.example.model.CoachPaymentType
import com.example.model.CoachPayout
import com.example.model.CoachProfileDetails
import com.example.model.CoachRewardOrGift
import com.example.model.CoachRewardType
import com.example.model.ContentErrorCode
import com.example.model.ContentOperationException
import com.example.model.Course
import com.example.model.CourseDiscipline
import com.example.model.CourseEnrollmentRequest
import com.example.model.CourseStatus
import com.example.model.FinancialTransaction
import com.example.model.GeneralAttendanceStatus
import com.example.model.ManagerDestination
import com.example.model.MessageErrorCode
import com.example.model.MessageException
import com.example.model.MessageTargetType
import com.example.model.PaymentMethod
import com.example.model.QrTokenType
import com.example.model.RenewalType
import com.example.model.SaveAchievementRequest
import com.example.model.SaveStoryRequest
import com.example.model.StoryPublishMode
import com.example.model.StoryPublishingSettings
import com.example.model.Student
import com.example.model.StudentProfileEditRequest
import com.example.model.StudentRegistrationRequest
import com.example.model.Subscription
import com.example.model.ThemePreference
import com.example.model.TimeDisplayFormat
import com.example.model.TransactionType
import com.example.model.UserRole
import com.example.ui.components.AcademyLogoAvatar
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.StatusBadge
import com.example.ui.viewmodel.AcademyUiState
import com.example.ui.viewmodel.CoachViewModel
import kotlinx.coroutines.launch

private data class MenuItemMeta(
  val destination: ManagerDestination,
  val label: String,
  val icon: ImageVector,
  val badgeCount: Int = 0,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagerShell(
  state: AcademyUiState,
  strings: AppStrings,
  onSelectDestination: (ManagerDestination) -> Unit,
  onToggleLanguage: () -> Unit,
  onSelectLanguage: (AppLanguage) -> Unit,
  onSelectTheme: (ThemePreference) -> Unit,
  onLogout: () -> Unit,
  onSelectConversation: (String?) -> Unit = {},
  onOpenDirectConversation: suspend (UserRole, String) -> Result<DirectConversation> = { _, _ ->
    Result.failure(MessageException(MessageErrorCode.PERMISSION_DENIED))
  },
  onSendReply: suspend (String, String) -> Result<DirectMessage> = { _, _ -> Result.failure(IllegalStateException("Unavailable")) },
  onUpdateConversationStatus: suspend (String, ConversationStatus) -> Result<DirectConversation> = { _, _ -> Result.failure(IllegalStateException("Unavailable")) },
  onEditDirectMessage: (suspend (String, String, String) -> Result<DirectMessage>)? = null,
  onDeleteDirectMessage: (suspend (String, String, String) -> Result<DirectMessage>)? = null,
  onOpenSetupWizard: () -> Unit,
  onResetDemoData: () -> Unit,
  onUpdateProfile: (AcademyProfile) -> Unit,
  onClearSettingsFeedback: () -> Unit,
  onRenewSubscription: (String) -> Unit,
  onRegisterStudent: (StudentRegistrationRequest) -> Unit,
  onCheckNationalId: suspend (String, String) -> Boolean,
  onClearRegistrationFeedback: () -> Unit,
  onUpdateFullStudent: suspend (Student) -> Result<Unit>,
  onSaveEditedMember: (suspend (Student, String?, String?, String?, Boolean?) -> Result<Unit>)? = null,
  onAddCourse: (String, String, CourseDiscipline, Int) -> Unit,
  onSelectScheduleDay: (Int) -> Unit,
  onUpdateAttendanceStatus: (String, com.example.model.AttendanceStatus) -> Unit,
  onMarkAllPresent: () -> Unit,
  onAddTransaction: (String, Int, TransactionType) -> Unit,
  onSendMessage: (String, String) -> Unit,
  onSendStructuredMessage:
    suspend (
      targetType: MessageTargetType,
      selectedStudentIds: List<String>,
      selectedCoachIds: List<String>,
      groupId: String?,
      includeGroupCoach: Boolean,
      title: String,
      body: String,
    ) -> Result<AcademyMessage> = { _, _, _, _, _, _, _ ->
    Result.failure(MessageException(MessageErrorCode.PERMISSION_DENIED))
  },
  onEditMessage:
    suspend (
      messageId: String,
      newTitle: String,
      newBody: String,
      reason: String,
    ) -> Result<AcademyMessage> = { _, _, _, _ ->
    Result.failure(MessageException(MessageErrorCode.PERMISSION_DENIED))
  },
  onDeleteMessage: suspend (messageId: String, reason: String) -> Result<Unit> = { _, _ ->
    Result.failure(MessageException(MessageErrorCode.PERMISSION_DENIED))
  },
  onSelectStory: (com.example.model.AcademyStory?) -> Unit,
  onEnrollAdditionalCourse:
    suspend (
      studentId: String,
      courseId: String,
      groupId: String,
      durationMonths: Int,
      customPrice: Int,
      paidNow: Int,
      paymentMethod: PaymentMethod,
      startDateIso: String,
      notes: String,
    ) -> Result<Subscription> = { _, _, _, _, _, _, _, _, _ ->
    Result.failure(IllegalStateException("Enroll handler unavailable"))
  },
  onCollectSubscriptionPayment:
    suspend (
      subscriptionId: String,
      amount: Int,
      method: PaymentMethod,
      receiptDateIso: String,
      notes: String,
      sourceTransactionId: String?,
    ) -> Result<FinancialTransaction> = { _, _, _, _, _, _ ->
    Result.failure(IllegalStateException("Collect payment handler unavailable"))
  },
  onRenewSubscriptionComplete:
    suspend (
      subscriptionId: String,
      renewalType: RenewalType,
      durationMonths: Int,
      customAmount: Int,
      startDateIso: String,
      paymentMethod: PaymentMethod?,
      reasonOrNotes: String,
    ) -> Result<Subscription> = { _, _, _, _, _, _, _ ->
    Result.failure(IllegalStateException("Renew handler unavailable"))
  },
  onRenewSubscriptionPartial:
    (suspend (
      subscriptionId: String,
      renewalType: RenewalType,
      durationMonths: Int,
      customAmount: Int,
      startDateIso: String,
      paymentMethod: PaymentMethod?,
      reasonOrNotes: String,
      paidNowAmount: Int?,
      allowOverpayment: Boolean,
    ) -> Result<Subscription>)? = null,
  onRecordStudentDebt:
    (suspend (
      studentId: String,
      referenceType: com.example.model.ReceivableReferenceType,
      courseId: String?,
      description: String,
      totalAmount: Int,
      paidNowAmount: Int,
      allowOverpayment: Boolean,
      paymentMethod: PaymentMethod?,
      dateIso: String,
      reasonOrNotes: String,
      isLegacyDebt: Boolean,
    ) -> Result<FinancialTransaction>)? = null,
  onCollectStandaloneDebt:
    (suspend (
      sourceTransactionId: String,
      amount: Int,
      paymentMethod: PaymentMethod,
      receiptDateIso: String,
      notes: String,
    ) -> Result<FinancialTransaction>)? = null,
  onFreezeSubscription:
    suspend (
      subscriptionId: String,
      startDateIso: String,
      endDateIso: String,
      reason: String,
    ) -> Result<Subscription> = { _, _, _, _ ->
    Result.failure(IllegalStateException("Freeze handler unavailable"))
  },
  onReactivateSubscription: suspend (subscriptionId: String) -> Result<Subscription> = {
    Result.failure(IllegalStateException("Reactivate handler unavailable"))
  },
  onSuspendSubscription: suspend (subscriptionId: String, reason: String) -> Result<Subscription> =
    { _, _ ->
      Result.failure(IllegalStateException("Suspend handler unavailable"))
    },
  onEditTransaction:
    suspend (
      transactionId: String,
      newAmount: Int,
      newDateIso: String,
      newMethod: PaymentMethod?,
      newNotes: String,
      reason: String,
    ) -> Result<FinancialTransaction> = { _, _, _, _, _, _ ->
    Result.failure(IllegalStateException("Edit transaction handler unavailable"))
  },
  onVoidTransaction: suspend (transactionId: String, reason: String) -> Result<FinancialTransaction> =
    { _, _ ->
      Result.failure(IllegalStateException("Void transaction handler unavailable"))
    },
  onEnsureQrReady: () -> Unit = {},
  onRegenerateQrToken: suspend (QrTokenType) -> Result<AcademyQrPair> = {
    Result.failure(IllegalStateException("QR regeneration unavailable"))
  },
  onSaveAttendanceSettings: (suspend (com.example.model.AttendanceSettings) -> Result<com.example.model.AttendanceSettings>)? = null,
  onPrepareCourseQr: (suspend (courseId: String, sessionId: String?) -> Result<com.example.model.CourseQrTokenBlueprint>)? = null,
  onAddStudentNote: (suspend (studentId: String, title: String, details: String) -> Result<com.example.model.StudentNote>)? = null,
  onEditStudentNote: (suspend (noteId: String, newTitle: String, newDetails: String, reason: String) -> Result<com.example.model.StudentNote>)? = null,
  onCorrectGeneralAttendance:
    suspend (
      attendanceId: String,
      newStatus: GeneralAttendanceStatus,
      newCheckInTime: String,
      newCheckOutTime: String?,
      reason: String,
    ) -> Result<AcademyAttendanceLog> = { _, _, _, _, _ ->
    Result.failure(IllegalStateException("General correction unavailable"))
  },
  onCorrectCourseAttendance:
    suspend (
      recordId: String,
      newStatus: AttendanceStatus,
      newCheckInTime: String,
      reason: String,
    ) -> Result<AttendanceRecord> = { _, _, _, _ ->
    Result.failure(IllegalStateException("Course correction unavailable"))
  },
  coachViewModel: CoachViewModel = viewModel(factory = CoachViewModel.factory(LocalContext.current)),
  onSaveCourseFull:
    (suspend (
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
      reasonForCoachChange: String,
    ) -> Result<Course>)? = null,
  onSetCourseStatus: (suspend (String, CourseStatus, Boolean) -> Result<Course>)? = null,
  onApproveEnrollmentRequest: suspend (requestId: String, groupIdOverride: String?, adminNote: String) -> Result<CourseEnrollmentRequest> = { _, _, _ ->
    Result.failure(IllegalStateException("Approve handler unavailable"))
  },
  onRejectEnrollmentRequest: suspend (requestId: String, reason: String, adminNote: String) -> Result<CourseEnrollmentRequest> = { _, _, _ ->
    Result.failure(IllegalStateException("Reject handler unavailable"))
  },
  onWaitlistEnrollmentRequest: suspend (requestId: String, adminNote: String) -> Result<CourseEnrollmentRequest> = { _, _ ->
    Result.failure(IllegalStateException("Waitlist handler unavailable"))
  },
  onCancelEnrollmentRequest: suspend (requestId: String, reason: String) -> Result<CourseEnrollmentRequest> = { _, _ ->
    Result.failure(IllegalStateException("Cancel handler unavailable"))
  },
  onMarkSectionNotificationRead: (String) -> Unit = {},
  onMarkAllSectionNotificationsRead: () -> Unit = {},
  onSelectTimeFormat: (TimeDisplayFormat) -> Unit = {},
  onSaveCourseFullSubmission: (suspend (FullCourseFormSubmission) -> Result<Course>)? = null,
  onRecordOrExecuteSession:
    (suspend (
      courseId: String,
      slotId: String?,
      sessionDateIso: String,
      startMinuteOfDay: Int,
      endMinuteOfDay: Int,
      hall: BilingualText,
      markExecuted: Boolean,
      approvedForPay: Boolean,
      notes: String,
    ) -> Result<ActualClassSession>)? = null,
  onMarkActualSessionExecuted: (suspend (actualSessionId: String, approvedForPay: Boolean, notes: String) -> Result<ActualClassSession>)? = null,
  onOverrideSingleOccurrence:
    (suspend (
      actualSessionId: String?,
      slotId: String?,
      originalDateIso: String?,
      newDateIso: String,
      newStartMinuteOfDay: Int,
      newEndMinuteOfDay: Int,
      newCoachId: String?,
      hall: BilingualText?,
      reason: String,
    ) -> Result<ActualClassSession>)? = null,
  onCancelSingleOccurrence:
    (suspend (
      actualSessionId: String?,
      slotId: String?,
      sessionDateIso: String?,
      reason: String,
    ) -> Result<ActualClassSession>)? = null,
  onSaveCoachAgreement:
    suspend (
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
      editMode: CoachAgreementEditMode,
      confirmRecalculate: Boolean,
      recalculatePeriodKey: String?,
    ) -> Result<CoachFinancialAgreement> = { _, _, _, _, _, _, _, _, _, _, _, _, _ ->
    Result.failure(IllegalStateException("Agreement handler unavailable"))
  },
  onCalculateCoachAccruals:
    suspend (periodKey: String, periodStartIso: String, periodEndIso: String, coachIdFilter: String?) -> Result<List<CoachAccrual>> =
    { _, _, _, _ -> Result.failure(IllegalStateException("Accrual handler unavailable")) },
  onApproveCoachAccrual: suspend (accrualId: String) -> Result<CoachAccrual> = {
    Result.failure(IllegalStateException("Approve accrual unavailable"))
  },
  onLockCoachAccrual: suspend (accrualId: String) -> Result<CoachAccrual> = {
    Result.failure(IllegalStateException("Lock accrual unavailable"))
  },
  onAddPostLockAdjustment: suspend (accrualId: String, deltaAmount: Int, reason: String) -> Result<CoachAccrual> = { _, _, _ ->
    Result.failure(IllegalStateException("Adjustment unavailable"))
  },
  onRecordCoachPayout:
    suspend (
      accrualId: String,
      amount: Int,
      paymentMethod: PaymentMethod,
      payoutDateIso: String,
      idempotencyKey: String,
      notes: String,
    ) -> Result<CoachPayout> = { _, _, _, _, _, _ ->
    Result.failure(IllegalStateException("Payout unavailable"))
  },
  onSaveCoachRewardOrGift:
    suspend (
      coachId: String,
      rewardType: CoachRewardType,
      title: String,
      description: String,
      estimatedValue: Int?,
      awardDateIso: String,
      reason: String,
      notes: String,
      markDeliveredNow: Boolean,
    ) -> Result<CoachRewardOrGift> = { _, _, _, _, _, _, _, _, _ ->
    Result.failure(IllegalStateException("Reward handler unavailable"))
  },
  onMarkCoachRewardDelivered: suspend (rewardId: String, deliveredDateIso: String) -> Result<CoachRewardOrGift> = { _, _ ->
    Result.failure(IllegalStateException("Deliver handler unavailable"))
  },
  onCancelAndDeleteCoachReward: suspend (rewardId: String, reason: String) -> Result<Unit> = { _, _ ->
    Result.failure(IllegalStateException("Cancel reward handler unavailable"))
  },
  onSaveStory: suspend (SaveStoryRequest) -> Result<AcademyStory> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onApproveStory: suspend (String) -> Result<AcademyStory> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onUpdateStoryPublishingSettings:
    suspend (coachMode: StoryPublishMode, studentMode: StoryPublishMode) -> Result<StoryPublishingSettings> = { _, _ ->
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onSelectStoryWithQueue: (AcademyStory, List<AcademyStory>) -> Unit = { s, _ -> onSelectStory(s) },
  onMarkStoryViewed: (String) -> Unit = {},
  onLoadStoryViewers: suspend (String) -> Result<List<com.example.model.StoryViewerInfo>> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onStoryNavigateNext: () -> Unit = {},
  onStoryNavigatePrevious: () -> Unit = {},
  onStoryPauseByHold: () -> Unit = {},
  onStoryResumeFromHold: () -> Unit = {},
  onStoryPauseByLifecycle: () -> Unit = {},
  onStoryResumeFromLifecycle: () -> Unit = {},
  onStoryExpandCaption: () -> Unit = {},
  onStoryCollapseCaption: () -> Unit = {},
  onArchiveStory: suspend (String) -> Result<AcademyStory> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onRestoreStory: suspend (String, String?) -> Result<AcademyStory> = { _, _ ->
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onDeleteStory: suspend (String) -> Result<Unit> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onSaveAchievement: suspend (SaveAchievementRequest) -> Result<Achievement> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onArchiveAchievement: suspend (String) -> Result<Achievement> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onHideAchievement: suspend (String) -> Result<Achievement> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onRestoreAchievement: suspend (String) -> Result<Achievement> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onDeleteAchievement: suspend (String) -> Result<Unit> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onAddStudentNoteWithVisibility: (suspend (studentId: String, title: String, details: String, visibleToStudent: Boolean) -> Result<com.example.model.StudentNote>)? = null,
  onEditStudentNoteWithVisibility: (suspend (noteId: String, newTitle: String, newDetails: String, reason: String, visibleToStudent: Boolean?) -> Result<com.example.model.StudentNote>)? = null,
  onUpdateStudentNoteVisibility: (suspend (noteId: String, visibleToStudent: Boolean) -> Result<com.example.model.StudentNote>)? = null,
  onReviewStudentEditRequest: (suspend (requestId: String, approve: Boolean, reviewNote: String) -> Result<StudentProfileEditRequest>)? = null,
  onSaveCoachProfileDetails: (suspend (CoachProfileDetails, String) -> Result<CoachProfileDetails>)? = null,
  onAddCoachDocument: (suspend (coachId: String, title: String, docType: CoachDocumentType, relativePath: String, mimeType: String, issueDateIso: String, notes: String) -> Result<CoachDocument>)? = null,
  onDeleteCoachDocument: (suspend (documentId: String, reason: String) -> Result<Unit>)? = null,
  onAddCoachEvaluation: (suspend (coachId: String, rating: Int, summary: String, strengths: String, improvements: String, evaluationDateIso: String) -> Result<CoachEvaluation>)? = null,
  onOpenDailySummary: (String) -> Unit = {},
  onShiftDailySummaryDate: (Int) -> Unit = {},
) {
  if (state.managerDestination != ManagerDestination.DASHBOARD) {
    BackHandler { onSelectDestination(ManagerDestination.DASHBOARD) }
  }

  var coachFinanceInitialCoachId by remember { mutableStateOf<String?>(null) }

  val permissions = state.permissions
  val academyItems =
    buildList {
      add(MenuItemMeta(ManagerDestination.STUDENTS, strings.navStudents, Icons.Rounded.Groups))
      if (permissions.canManageCoaches) {
        add(MenuItemMeta(ManagerDestination.COACHES, strings.navCoaches, Icons.Rounded.AssignmentInd))
      }
      add(MenuItemMeta(ManagerDestination.COURSES, strings.navCourses, Icons.Rounded.FitnessCenter))
      if (permissions.canManageEnrollmentRequests) {
        add(
          MenuItemMeta(
            destination = ManagerDestination.ENROLLMENT_REQUESTS,
            label = strings.navEnrollmentRequests,
            icon = Icons.Rounded.AssignmentTurnedIn,
            badgeCount = state.unreadEnrollmentNotificationCount.coerceAtLeast(state.openEnrollmentRequestsCount),
          ),
        )
      }
      add(MenuItemMeta(ManagerDestination.SCHEDULE, strings.navSchedule, Icons.Rounded.CalendarMonth))
      add(MenuItemMeta(ManagerDestination.ATTENDANCE, strings.navAttendance, Icons.Rounded.FactCheck))
      if (permissions.canViewFinance) {
        add(
          MenuItemMeta(
            ManagerDestination.FINANCE,
            strings.navFinance,
            Icons.Rounded.AccountBalanceWallet,
          ),
        )
        add(
          MenuItemMeta(
            ManagerDestination.COACH_FINANCE,
            strings.navCoachFinance,
            Icons.Rounded.Payments,
          ),
        )
      }
    }
  val communityItems =
    buildList {
      add(
        MenuItemMeta(
          destination = ManagerDestination.MESSAGES,
          label = strings.navMessages,
          icon = Icons.Rounded.MarkEmailUnread,
          badgeCount = state.unreadIncomingConversationsCount,
        ),
      )
      add(
        MenuItemMeta(
          ManagerDestination.ACHIEVEMENTS,
          strings.navAchievements,
          Icons.Rounded.EmojiEvents,
        ),
      )
      add(MenuItemMeta(ManagerDestination.STORIES, strings.navStories, Icons.Rounded.AutoStories))
      if (permissions.canViewReports) {
        add(MenuItemMeta(ManagerDestination.REPORTS, strings.navReports, Icons.Rounded.Assessment))
      }
    }

  val menuGroups =
    listOf(
      strings.menuGroupOverview to
        listOf(
          MenuItemMeta(ManagerDestination.DASHBOARD, strings.navDashboard, Icons.Rounded.Dashboard),
        ),
      strings.menuGroupAcademy to academyItems,
      strings.menuGroupCommunity to communityItems,
      strings.menuGroupSystem to
        listOf(
          MenuItemMeta(ManagerDestination.SETTINGS, strings.navSettings, Icons.Rounded.Settings),
          MenuItemMeta(ManagerDestination.ABOUT, strings.navAbout, Icons.Rounded.Info),
        ),
    )

  val activeTitle =
    if (state.managerDestination == ManagerDestination.DAILY_SUMMARY) {
      strings.dailySummaryTitle
    } else {
      menuGroups.flatMap { it.second }.firstOrNull { it.destination == state.managerDestination }?.label
        ?: strings.navDashboard
    }

  ManagerMainScaffold(
    state = state,
    strings = strings,
    activeTitle = activeTitle,
    showMenuButton = false,
    showBottomBar = true,
    onOpenMenu = {},
    onToggleLanguage = onToggleLanguage,
    onSelectDestination = onSelectDestination,
    onSelectLanguage = onSelectLanguage,
    onSelectTheme = onSelectTheme,
    onLogout = onLogout,
    onSelectConversation = onSelectConversation,
    onOpenDirectConversation = onOpenDirectConversation,
    onSendReply = onSendReply,
    onUpdateConversationStatus = onUpdateConversationStatus,
    onEditDirectMessage = onEditDirectMessage,
    onDeleteDirectMessage = onDeleteDirectMessage,
    onOpenSetupWizard = onOpenSetupWizard,
    onResetDemoData = onResetDemoData,
    onUpdateProfile = onUpdateProfile,
    onClearSettingsFeedback = onClearSettingsFeedback,
    onRenewSubscription = onRenewSubscription,
    onRegisterStudent = onRegisterStudent,
    onCheckNationalId = onCheckNationalId,
    onClearRegistrationFeedback = onClearRegistrationFeedback,
    onUpdateFullStudent = onUpdateFullStudent,
    onSaveEditedMember = onSaveEditedMember,
    onAddCourse = onAddCourse,
    onSelectScheduleDay = onSelectScheduleDay,
    onUpdateAttendanceStatus = onUpdateAttendanceStatus,
    onMarkAllPresent = onMarkAllPresent,
    onAddTransaction = onAddTransaction,
    onSendMessage = onSendMessage,
    onSendStructuredMessage = onSendStructuredMessage,
    onEditMessage = onEditMessage,
    onDeleteMessage = onDeleteMessage,
    onSelectStory = onSelectStory,
    onEnrollAdditionalCourse = onEnrollAdditionalCourse,
    onCollectSubscriptionPayment = onCollectSubscriptionPayment,
    onRenewSubscriptionComplete = onRenewSubscriptionComplete,
    onRenewSubscriptionPartial = onRenewSubscriptionPartial,
    onRecordStudentDebt = onRecordStudentDebt,
    onCollectStandaloneDebt = onCollectStandaloneDebt,
    onFreezeSubscription = onFreezeSubscription,
    onReactivateSubscription = onReactivateSubscription,
    onSuspendSubscription = onSuspendSubscription,
    onEditTransaction = onEditTransaction,
    onVoidTransaction = onVoidTransaction,
    onEnsureQrReady = onEnsureQrReady,
    onRegenerateQrToken = onRegenerateQrToken,
    onSaveAttendanceSettings = onSaveAttendanceSettings,
    onPrepareCourseQr = onPrepareCourseQr,
    onAddStudentNote = onAddStudentNote,
    onEditStudentNote = onEditStudentNote,
    onCorrectGeneralAttendance = onCorrectGeneralAttendance,
    onCorrectCourseAttendance = onCorrectCourseAttendance,
    coachViewModel = coachViewModel,
    onSaveCourseFull = onSaveCourseFull,
    onSetCourseStatus = onSetCourseStatus,
    onApproveEnrollmentRequest = onApproveEnrollmentRequest,
    onRejectEnrollmentRequest = onRejectEnrollmentRequest,
    onWaitlistEnrollmentRequest = onWaitlistEnrollmentRequest,
    onCancelEnrollmentRequest = onCancelEnrollmentRequest,
    onMarkSectionNotificationRead = onMarkSectionNotificationRead,
    onMarkAllSectionNotificationsRead = onMarkAllSectionNotificationsRead,
    coachFinanceInitialCoachId = coachFinanceInitialCoachId,
    onOpenCoachFinance = { coachId ->
      coachFinanceInitialCoachId = coachId
      onSelectDestination(ManagerDestination.COACH_FINANCE)
    },
    onSelectTimeFormat = onSelectTimeFormat,
    onSaveCourseFullSubmission = onSaveCourseFullSubmission,
    onRecordOrExecuteSession = onRecordOrExecuteSession,
    onMarkActualSessionExecuted = onMarkActualSessionExecuted,
    onOverrideSingleOccurrence = onOverrideSingleOccurrence,
    onCancelSingleOccurrence = onCancelSingleOccurrence,
    onSaveCoachAgreement = onSaveCoachAgreement,
    onCalculateCoachAccruals = onCalculateCoachAccruals,
    onApproveCoachAccrual = onApproveCoachAccrual,
    onLockCoachAccrual = onLockCoachAccrual,
    onAddPostLockAdjustment = onAddPostLockAdjustment,
    onRecordCoachPayout = onRecordCoachPayout,
    onSaveCoachRewardOrGift = onSaveCoachRewardOrGift,
    onMarkCoachRewardDelivered = onMarkCoachRewardDelivered,
    onCancelAndDeleteCoachReward = onCancelAndDeleteCoachReward,
    onSaveStory = onSaveStory,
    onApproveStory = onApproveStory,
    onUpdateStoryPublishingSettings = onUpdateStoryPublishingSettings,
    onSelectStoryWithQueue = onSelectStoryWithQueue,
    onMarkStoryViewed = onMarkStoryViewed,
    onLoadStoryViewers = onLoadStoryViewers,
    onStoryNavigateNext = onStoryNavigateNext,
    onStoryNavigatePrevious = onStoryNavigatePrevious,
    onStoryPauseByHold = onStoryPauseByHold,
    onStoryResumeFromHold = onStoryResumeFromHold,
    onStoryPauseByLifecycle = onStoryPauseByLifecycle,
    onStoryResumeFromLifecycle = onStoryResumeFromLifecycle,
    onStoryExpandCaption = onStoryExpandCaption,
    onStoryCollapseCaption = onStoryCollapseCaption,
    onArchiveStory = onArchiveStory,
    onRestoreStory = onRestoreStory,
    onDeleteStory = onDeleteStory,
    onSaveAchievement = onSaveAchievement,
    onArchiveAchievement = onArchiveAchievement,
    onHideAchievement = onHideAchievement,
    onRestoreAchievement = onRestoreAchievement,
    onDeleteAchievement = onDeleteAchievement,
    onAddStudentNoteWithVisibility = onAddStudentNoteWithVisibility,
    onEditStudentNoteWithVisibility = onEditStudentNoteWithVisibility,
    onUpdateStudentNoteVisibility = onUpdateStudentNoteVisibility,
    onReviewStudentEditRequest = onReviewStudentEditRequest,
    onSaveCoachProfileDetails = onSaveCoachProfileDetails,
    onAddCoachDocument = onAddCoachDocument,
    onDeleteCoachDocument = onDeleteCoachDocument,
    onAddCoachEvaluation = onAddCoachEvaluation,
    onOpenDailySummary = onOpenDailySummary,
    onShiftDailySummaryDate = onShiftDailySummaryDate,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManagerMainScaffold(
  state: AcademyUiState,
  strings: AppStrings,
  activeTitle: String,
  showMenuButton: Boolean,
  showBottomBar: Boolean,
  onOpenMenu: () -> Unit,
  onToggleLanguage: () -> Unit,
  onSelectDestination: (ManagerDestination) -> Unit,
  onSelectLanguage: (AppLanguage) -> Unit,
  onSelectTheme: (ThemePreference) -> Unit,
  onLogout: () -> Unit,
  onSelectConversation: (String?) -> Unit = {},
  onOpenDirectConversation: suspend (UserRole, String) -> Result<DirectConversation> = { _, _ ->
    Result.failure(MessageException(MessageErrorCode.PERMISSION_DENIED))
  },
  onSendReply: suspend (String, String) -> Result<DirectMessage> = { _, _ -> Result.failure(IllegalStateException("Unavailable")) },
  onUpdateConversationStatus: suspend (String, ConversationStatus) -> Result<DirectConversation> = { _, _ -> Result.failure(IllegalStateException("Unavailable")) },
  onEditDirectMessage: (suspend (String, String, String) -> Result<DirectMessage>)? = null,
  onDeleteDirectMessage: (suspend (String, String, String) -> Result<DirectMessage>)? = null,
  onOpenSetupWizard: () -> Unit,
  onResetDemoData: () -> Unit,
  onUpdateProfile: (AcademyProfile) -> Unit,
  onClearSettingsFeedback: () -> Unit,
  onRenewSubscription: (String) -> Unit,
  onRegisterStudent: (StudentRegistrationRequest) -> Unit,
  onCheckNationalId: suspend (String, String) -> Boolean,
  onClearRegistrationFeedback: () -> Unit,
  onUpdateFullStudent: suspend (Student) -> Result<Unit>,
  onSaveEditedMember: (suspend (Student, String?, String?, String?, Boolean?) -> Result<Unit>)?,
  onAddCourse: (String, String, CourseDiscipline, Int) -> Unit,
  onSelectScheduleDay: (Int) -> Unit,
  onUpdateAttendanceStatus: (String, com.example.model.AttendanceStatus) -> Unit,
  onMarkAllPresent: () -> Unit,
  onAddTransaction: (String, Int, TransactionType) -> Unit,
  onSendMessage: (String, String) -> Unit,
  onSendStructuredMessage:
    suspend (
      targetType: MessageTargetType,
      selectedStudentIds: List<String>,
      selectedCoachIds: List<String>,
      groupId: String?,
      includeGroupCoach: Boolean,
      title: String,
      body: String,
    ) -> Result<AcademyMessage> = { _, _, _, _, _, _, _ ->
    Result.failure(MessageException(MessageErrorCode.PERMISSION_DENIED))
  },
  onEditMessage:
    suspend (
      messageId: String,
      newTitle: String,
      newBody: String,
      reason: String,
    ) -> Result<AcademyMessage> = { _, _, _, _ ->
    Result.failure(MessageException(MessageErrorCode.PERMISSION_DENIED))
  },
  onDeleteMessage: suspend (messageId: String, reason: String) -> Result<Unit> = { _, _ ->
    Result.failure(MessageException(MessageErrorCode.PERMISSION_DENIED))
  },
  onSelectStory: (com.example.model.AcademyStory?) -> Unit,
  onEnrollAdditionalCourse:
    suspend (
      studentId: String,
      courseId: String,
      groupId: String,
      durationMonths: Int,
      customPrice: Int,
      paidNow: Int,
      paymentMethod: PaymentMethod,
      startDateIso: String,
      notes: String,
    ) -> Result<Subscription>,
  onCollectSubscriptionPayment:
    suspend (
      subscriptionId: String,
      amount: Int,
      method: PaymentMethod,
      receiptDateIso: String,
      notes: String,
      sourceTransactionId: String?,
    ) -> Result<FinancialTransaction>,
  onRenewSubscriptionComplete:
    suspend (
      subscriptionId: String,
      renewalType: RenewalType,
      durationMonths: Int,
      customAmount: Int,
      startDateIso: String,
      paymentMethod: PaymentMethod?,
      reasonOrNotes: String,
    ) -> Result<Subscription>,
  onRenewSubscriptionPartial:
    (suspend (
      subscriptionId: String,
      renewalType: RenewalType,
      durationMonths: Int,
      customAmount: Int,
      startDateIso: String,
      paymentMethod: PaymentMethod?,
      reasonOrNotes: String,
      paidNowAmount: Int?,
      allowOverpayment: Boolean,
    ) -> Result<Subscription>)? = null,
  onRecordStudentDebt:
    (suspend (
      studentId: String,
      referenceType: com.example.model.ReceivableReferenceType,
      courseId: String?,
      description: String,
      totalAmount: Int,
      paidNowAmount: Int,
      allowOverpayment: Boolean,
      paymentMethod: PaymentMethod?,
      dateIso: String,
      reasonOrNotes: String,
      isLegacyDebt: Boolean,
    ) -> Result<FinancialTransaction>)? = null,
  onCollectStandaloneDebt:
    (suspend (
      sourceTransactionId: String,
      amount: Int,
      paymentMethod: PaymentMethod,
      receiptDateIso: String,
      notes: String,
    ) -> Result<FinancialTransaction>)? = null,
  onFreezeSubscription:
    suspend (
      subscriptionId: String,
      startDateIso: String,
      endDateIso: String,
      reason: String,
    ) -> Result<Subscription>,
  onReactivateSubscription: suspend (subscriptionId: String) -> Result<Subscription>,
  onSuspendSubscription: suspend (subscriptionId: String, reason: String) -> Result<Subscription>,
  onEditTransaction:
    suspend (
      transactionId: String,
      newAmount: Int,
      newDateIso: String,
      newMethod: PaymentMethod?,
      newNotes: String,
      reason: String,
    ) -> Result<FinancialTransaction>,
  onVoidTransaction: suspend (transactionId: String, reason: String) -> Result<FinancialTransaction>,
  onEnsureQrReady: () -> Unit,
  onRegenerateQrToken: suspend (QrTokenType) -> Result<AcademyQrPair>,
  onSaveAttendanceSettings: (suspend (com.example.model.AttendanceSettings) -> Result<com.example.model.AttendanceSettings>)? = null,
  onPrepareCourseQr: (suspend (courseId: String, sessionId: String?) -> Result<com.example.model.CourseQrTokenBlueprint>)? = null,
  onAddStudentNote: (suspend (studentId: String, title: String, details: String) -> Result<com.example.model.StudentNote>)? = null,
  onEditStudentNote: (suspend (noteId: String, newTitle: String, newDetails: String, reason: String) -> Result<com.example.model.StudentNote>)? = null,
  onCorrectGeneralAttendance:
    suspend (
      attendanceId: String,
      newStatus: GeneralAttendanceStatus,
      newCheckInTime: String,
      newCheckOutTime: String?,
      reason: String,
    ) -> Result<AcademyAttendanceLog>,
  onCorrectCourseAttendance:
    suspend (
      recordId: String,
      newStatus: AttendanceStatus,
      newCheckInTime: String,
      reason: String,
    ) -> Result<AttendanceRecord>,
  coachViewModel: CoachViewModel,
  onSaveCourseFull:
    (suspend (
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
      reasonForCoachChange: String,
    ) -> Result<Course>)?,
  onSetCourseStatus: (suspend (String, CourseStatus, Boolean) -> Result<Course>)?,
  onApproveEnrollmentRequest: suspend (requestId: String, groupIdOverride: String?, adminNote: String) -> Result<CourseEnrollmentRequest>,
  onRejectEnrollmentRequest: suspend (requestId: String, reason: String, adminNote: String) -> Result<CourseEnrollmentRequest>,
  onWaitlistEnrollmentRequest: suspend (requestId: String, adminNote: String) -> Result<CourseEnrollmentRequest>,
  onCancelEnrollmentRequest: suspend (requestId: String, reason: String) -> Result<CourseEnrollmentRequest>,
  onMarkSectionNotificationRead: (String) -> Unit,
  onMarkAllSectionNotificationsRead: () -> Unit,
  coachFinanceInitialCoachId: String? = null,
  onOpenCoachFinance: (String) -> Unit = {},
  onSelectTimeFormat: (TimeDisplayFormat) -> Unit = {},
  onSaveCourseFullSubmission: (suspend (FullCourseFormSubmission) -> Result<Course>)? = null,
  onRecordOrExecuteSession:
    (suspend (
      courseId: String,
      slotId: String?,
      sessionDateIso: String,
      startMinuteOfDay: Int,
      endMinuteOfDay: Int,
      hall: BilingualText,
      markExecuted: Boolean,
      approvedForPay: Boolean,
      notes: String,
    ) -> Result<ActualClassSession>)? = null,
  onMarkActualSessionExecuted: (suspend (actualSessionId: String, approvedForPay: Boolean, notes: String) -> Result<ActualClassSession>)? = null,
  onOverrideSingleOccurrence:
    (suspend (
      actualSessionId: String?,
      slotId: String?,
      originalDateIso: String?,
      newDateIso: String,
      newStartMinuteOfDay: Int,
      newEndMinuteOfDay: Int,
      newCoachId: String?,
      hall: BilingualText?,
      reason: String,
    ) -> Result<ActualClassSession>)? = null,
  onCancelSingleOccurrence:
    (suspend (
      actualSessionId: String?,
      slotId: String?,
      sessionDateIso: String?,
      reason: String,
    ) -> Result<ActualClassSession>)? = null,
  onSaveCoachAgreement:
    suspend (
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
      editMode: CoachAgreementEditMode,
      confirmRecalculate: Boolean,
      recalculatePeriodKey: String?,
    ) -> Result<CoachFinancialAgreement> = { _, _, _, _, _, _, _, _, _, _, _, _, _ ->
    Result.failure(IllegalStateException("Agreement handler unavailable"))
  },
  onCalculateCoachAccruals:
    suspend (periodKey: String, periodStartIso: String, periodEndIso: String, coachIdFilter: String?) -> Result<List<CoachAccrual>> =
    { _, _, _, _ -> Result.failure(IllegalStateException("Accrual handler unavailable")) },
  onApproveCoachAccrual: suspend (accrualId: String) -> Result<CoachAccrual> = {
    Result.failure(IllegalStateException("Approve accrual unavailable"))
  },
  onLockCoachAccrual: suspend (accrualId: String) -> Result<CoachAccrual> = {
    Result.failure(IllegalStateException("Lock accrual unavailable"))
  },
  onAddPostLockAdjustment: suspend (accrualId: String, deltaAmount: Int, reason: String) -> Result<CoachAccrual> = { _, _, _ ->
    Result.failure(IllegalStateException("Adjustment unavailable"))
  },
  onRecordCoachPayout:
    suspend (
      accrualId: String,
      amount: Int,
      paymentMethod: PaymentMethod,
      payoutDateIso: String,
      idempotencyKey: String,
      notes: String,
    ) -> Result<CoachPayout> = { _, _, _, _, _, _ ->
    Result.failure(IllegalStateException("Payout unavailable"))
  },
  onSaveCoachRewardOrGift:
    suspend (
      coachId: String,
      rewardType: CoachRewardType,
      title: String,
      description: String,
      estimatedValue: Int?,
      awardDateIso: String,
      reason: String,
      notes: String,
      markDeliveredNow: Boolean,
    ) -> Result<CoachRewardOrGift> = { _, _, _, _, _, _, _, _, _ ->
    Result.failure(IllegalStateException("Reward handler unavailable"))
  },
  onMarkCoachRewardDelivered: suspend (rewardId: String, deliveredDateIso: String) -> Result<CoachRewardOrGift> = { _, _ ->
    Result.failure(IllegalStateException("Deliver handler unavailable"))
  },
  onCancelAndDeleteCoachReward: suspend (rewardId: String, reason: String) -> Result<Unit> = { _, _ ->
    Result.failure(IllegalStateException("Cancel reward handler unavailable"))
  },
  onSaveStory: suspend (SaveStoryRequest) -> Result<AcademyStory> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onApproveStory: suspend (String) -> Result<AcademyStory> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onUpdateStoryPublishingSettings:
    suspend (coachMode: StoryPublishMode, studentMode: StoryPublishMode) -> Result<StoryPublishingSettings> = { _, _ ->
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onSelectStoryWithQueue: (AcademyStory, List<AcademyStory>) -> Unit = { s, _ -> onSelectStory(s) },
  onMarkStoryViewed: (String) -> Unit = {},
  onLoadStoryViewers: suspend (String) -> Result<List<com.example.model.StoryViewerInfo>> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onStoryNavigateNext: () -> Unit = {},
  onStoryNavigatePrevious: () -> Unit = {},
  onStoryPauseByHold: () -> Unit = {},
  onStoryResumeFromHold: () -> Unit = {},
  onStoryPauseByLifecycle: () -> Unit = {},
  onStoryResumeFromLifecycle: () -> Unit = {},
  onStoryExpandCaption: () -> Unit = {},
  onStoryCollapseCaption: () -> Unit = {},
  onArchiveStory: suspend (String) -> Result<AcademyStory> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onRestoreStory: suspend (String, String?) -> Result<AcademyStory> = { _, _ ->
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onDeleteStory: suspend (String) -> Result<Unit> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onSaveAchievement: suspend (SaveAchievementRequest) -> Result<Achievement> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onArchiveAchievement: suspend (String) -> Result<Achievement> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onHideAchievement: suspend (String) -> Result<Achievement> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onRestoreAchievement: suspend (String) -> Result<Achievement> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onDeleteAchievement: suspend (String) -> Result<Unit> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onAddStudentNoteWithVisibility: (suspend (studentId: String, title: String, details: String, visibleToStudent: Boolean) -> Result<com.example.model.StudentNote>)? = null,
  onEditStudentNoteWithVisibility: (suspend (noteId: String, newTitle: String, newDetails: String, reason: String, visibleToStudent: Boolean?) -> Result<com.example.model.StudentNote>)? = null,
  onUpdateStudentNoteVisibility: (suspend (noteId: String, visibleToStudent: Boolean) -> Result<com.example.model.StudentNote>)? = null,
  onReviewStudentEditRequest: (suspend (requestId: String, approve: Boolean, reviewNote: String) -> Result<StudentProfileEditRequest>)? = null,
  onSaveCoachProfileDetails: (suspend (CoachProfileDetails, String) -> Result<CoachProfileDetails>)? = null,
  onAddCoachDocument: (suspend (coachId: String, title: String, docType: CoachDocumentType, relativePath: String, mimeType: String, issueDateIso: String, notes: String) -> Result<CoachDocument>)? = null,
  onDeleteCoachDocument: (suspend (documentId: String, reason: String) -> Result<Unit>)? = null,
  onAddCoachEvaluation: (suspend (coachId: String, rating: Int, summary: String, strengths: String, improvements: String, evaluationDateIso: String) -> Result<CoachEvaluation>)? = null,
  onOpenDailySummary: (String) -> Unit = {},
  onShiftDailySummaryDate: (Int) -> Unit = {},
) {
  val permissions = state.permissions
  var selectedStudentIdFromCourse by remember { mutableStateOf<String?>(null) }
  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      if (state.managerDestination != ManagerDestination.DASHBOARD) {
        Surface(
          tonalElevation = 0.dp,
          shadowElevation = 0.dp,
          color = MaterialTheme.colorScheme.surface,
        ) {
          Column {
            TopAppBar(
            colors =
              TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
              ),
            navigationIcon = {
              IconButton(
                onClick = { onSelectDestination(ManagerDestination.DASHBOARD) },
                modifier = Modifier.testTag("manager_back_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                  contentDescription = strings.navDashboard,
                )
              }
            },
            title = {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                AcademyLogoAvatar(profile = state.profile, size = 34.dp)
                Column {
                  Text(
                    text = activeTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = state.profile.displayName(state.language),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            },
            actions = {
              if (state.managerDestination != ManagerDestination.SETTINGS) {
                IconButton(
                  onClick = { onSelectDestination(ManagerDestination.SETTINGS) },
                  modifier = Modifier.testTag("manager_settings_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = strings.navSettings,
                  )
                }
              }
              StatusBadge(
                text =
                  if (state.currentRole == UserRole.COACH) strings.coachRoleBadge
                  else strings.managerRoleBadge,
                textColor = MaterialTheme.colorScheme.primary,
                backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.testTag("shell_role_badge"),
              )
              Spacer(modifier = Modifier.width(8.dp))
            },
          )
          HorizontalDivider(
            color =
              if (LocalAcademyThemeTokens.current.isBlackGold) {
                LocalAcademyThemeTokens.current.subtleGoldBorderColor
              } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
              },
          )
        }
      }
      }
    },
    bottomBar = {
      if (showBottomBar) {
        val tokens = LocalAcademyThemeTokens.current
        val navItemColors =
          NavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        Column {
          HorizontalDivider(
            color =
              if (tokens.isBlackGold) tokens.subtleGoldBorderColor
              else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
          )
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
          ) {
            val unreadMessagesCount = state.totalUnreadMessagesAndConversationsCount.coerceAtLeast(0)
            val quickTabs =
              buildList {
                add(Triple(ManagerDestination.DASHBOARD, strings.navDashboard, Icons.Rounded.Dashboard))
                add(
                  Triple(
                    ManagerDestination.MESSAGES,
                    strings.navMessages,
                    Icons.Rounded.MarkEmailUnread,
                  ),
                )
                add(
                  Triple(
                    ManagerDestination.ATTENDANCE,
                    strings.navAttendance,
                    Icons.Rounded.FactCheck,
                  ),
                )
                if (permissions.canViewReports) {
                  add(
                    Triple(
                      ManagerDestination.REPORTS,
                      strings.navReports,
                      Icons.Rounded.Assessment,
                    ),
                  )
                }
              }
            quickTabs.forEach { (dest, label, icon) ->
              NavigationBarItem(
                selected = state.managerDestination == dest,
                onClick = { onSelectDestination(dest) },
                icon = {
                  if (dest == ManagerDestination.MESSAGES) {
                    BadgedBox(
                      badge = {
                        if (unreadMessagesCount > 0) {
                          Badge(
                            containerColor = Color(0xFFD9382E),
                            contentColor = Color.White,
                            modifier = Modifier.testTag("bottom_nav_messages_badge"),
                          ) {
                            Text(
                              text = if (unreadMessagesCount > 99) "99+" else unreadMessagesCount.toString(),
                              style = MaterialTheme.typography.labelSmall,
                              fontWeight = FontWeight.Bold,
                            )
                          }
                        }
                      },
                    ) {
                      Icon(imageVector = icon, contentDescription = label)
                    }
                  } else {
                    Icon(imageVector = icon, contentDescription = label)
                  }
                },
                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = navItemColors,
                modifier = Modifier.testTag("bottom_nav_${dest.name}"),
              )
            }
          }
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
    ) {
      when (state.managerDestination) {
        ManagerDestination.DASHBOARD ->
          ManagerDashboardScreen(
            state = state,
            strings = strings,
            onNavigate = onSelectDestination,
            onRenewSubscription = onRenewSubscription,
            onToggleLanguage = onToggleLanguage,
            onOpenMenu = if (showMenuButton) onOpenMenu else null,
            onMarkNotificationRead = onMarkSectionNotificationRead,
            onMarkAllNotificationsRead = onMarkAllSectionNotificationsRead,
            onOpenDailySummary = onOpenDailySummary,
          )
        ManagerDestination.DAILY_SUMMARY ->
          DailySummaryScreen(
            state = state,
            strings = strings,
            onShiftDay = onShiftDailySummaryDate,
            onSelectDate = onOpenDailySummary,
          )
        ManagerDestination.STUDENTS ->
          StudentsScreen(
            state = state,
            strings = strings,
            onRegisterStudent = onRegisterStudent,
            onCheckNationalId = onCheckNationalId,
            onClearRegistrationFeedback = onClearRegistrationFeedback,
            onUpdateFullStudent = onUpdateFullStudent,
            onSaveEditedMember = onSaveEditedMember,
            onRenewSubscription = onRenewSubscription,
            onEnrollAdditionalCourse = onEnrollAdditionalCourse,
            onCollectSubscriptionPayment = onCollectSubscriptionPayment,
            onRenewSubscriptionComplete = onRenewSubscriptionComplete,
            onRenewSubscriptionPartial = onRenewSubscriptionPartial,
            onRecordStudentDebt = onRecordStudentDebt,
            onCollectStandaloneDebt = onCollectStandaloneDebt,
            onFreezeSubscription = onFreezeSubscription,
            onReactivateSubscription = onReactivateSubscription,
            onSuspendSubscription = onSuspendSubscription,
            onEditTransaction = onEditTransaction,
            onVoidTransaction = onVoidTransaction,
            onOpenDirectConversation = { studentId ->
              onOpenDirectConversation(UserRole.STUDENT, studentId)
            },
            onSendDirectReply = onSendReply,
            onUpdateConversationStatus = onUpdateConversationStatus,
            onSelectConversation = onSelectConversation,
            onEditDirectMessage = onEditDirectMessage,
            onDeleteDirectMessage = onDeleteDirectMessage,
            onAddStudentNote = onAddStudentNote,
            onEditStudentNote = onEditStudentNote,
            onAddStudentNoteWithVisibility = onAddStudentNoteWithVisibility,
            onEditStudentNoteWithVisibility = onEditStudentNoteWithVisibility,
            onUpdateStudentNoteVisibility = onUpdateStudentNoteVisibility,
            onReviewStudentEditRequest = onReviewStudentEditRequest,
          )
        ManagerDestination.COACHES ->
          if (permissions.canManageCoaches) {
            CoachesScreen(
              state = state,
              strings = strings,
              coachViewModel = coachViewModel,
              onOpenCoachFinance =
                if (permissions.canViewFinance) { coachId -> onOpenCoachFinance(coachId) }
                else null,
              onOpenDirectConversation = { coachId ->
                onOpenDirectConversation(UserRole.COACH, coachId)
              },
              onSendDirectReply = onSendReply,
              onUpdateConversationStatus = onUpdateConversationStatus,
              onSelectConversation = onSelectConversation,
              onEditDirectMessage = onEditDirectMessage,
              onDeleteDirectMessage = onDeleteDirectMessage,
              onSaveCoachProfileDetails = onSaveCoachProfileDetails,
              onAddCoachDocument = onAddCoachDocument,
              onDeleteCoachDocument = onDeleteCoachDocument,
              onAddCoachEvaluation = onAddCoachEvaluation,
            )
          } else {
            ManagerDashboardScreen(
              state = state,
              strings = strings,
              onNavigate = onSelectDestination,
              onRenewSubscription = onRenewSubscription,
            )
          }
        ManagerDestination.COACH_FINANCE ->
          if (permissions.canViewFinance) {
            CoachFinanceScreen(
              state = state,
              strings = strings,
              initialCoachId = coachFinanceInitialCoachId,
              onSaveAgreement = onSaveCoachAgreement,
              onCalculateAccruals = onCalculateCoachAccruals,
              onApproveAccrual = onApproveCoachAccrual,
              onLockAccrual = onLockCoachAccrual,
              onAddPostLockAdjustment = onAddPostLockAdjustment,
              onRecordPayout = onRecordCoachPayout,
              onSaveRewardOrGift = onSaveCoachRewardOrGift,
              onMarkRewardDelivered = onMarkCoachRewardDelivered,
              onCancelAndDeleteReward = onCancelAndDeleteCoachReward,
            )
          } else {
            ManagerDashboardScreen(
              state = state,
              strings = strings,
              onNavigate = onSelectDestination,
              onRenewSubscription = onRenewSubscription,
            )
          }
        ManagerDestination.COURSES ->
          CoursesScreen(
            state = state,
            strings = strings,
            onAddCourse = onAddCourse,
            coachViewModel = coachViewModel,
            onSaveCourseFull = onSaveCourseFull,
            onSaveCourseFullSubmission = onSaveCourseFullSubmission,
            onSetCourseStatus = onSetCourseStatus,
            onOpenStudentProfile = { stu -> selectedStudentIdFromCourse = stu.id },
          )
        ManagerDestination.ENROLLMENT_REQUESTS ->
          if (permissions.canManageEnrollmentRequests) {
            ManagerEnrollmentRequestsScreen(
              state = state,
              strings = strings,
              onApproveRequest = onApproveEnrollmentRequest,
              onRejectRequest = onRejectEnrollmentRequest,
              onWaitlistRequest = onWaitlistEnrollmentRequest,
              onCancelRequest = onCancelEnrollmentRequest,
              onMarkNotificationRead = onMarkSectionNotificationRead,
              onMarkAllNotificationsRead = onMarkAllSectionNotificationsRead,
            )
          } else {
            ManagerDashboardScreen(
              state = state,
              strings = strings,
              onNavigate = onSelectDestination,
              onRenewSubscription = onRenewSubscription,
            )
          }
        ManagerDestination.SCHEDULE ->
          ScheduleScreen(
            state = state,
            strings = strings,
            onSelectDay = onSelectScheduleDay,
            onRecordOrExecuteSession = onRecordOrExecuteSession,
            onMarkActualSessionExecuted = onMarkActualSessionExecuted,
            onOverrideSingleOccurrence = onOverrideSingleOccurrence,
            onCancelSingleOccurrence = onCancelSingleOccurrence,
          )
        ManagerDestination.ATTENDANCE ->
          AttendanceScreen(
            state = state,
            strings = strings,
            onUpdateStatus = onUpdateAttendanceStatus,
            onMarkAllPresent = onMarkAllPresent,
            onCorrectGeneralAttendance = onCorrectGeneralAttendance,
            onCorrectCourseAttendance = onCorrectCourseAttendance,
            onSaveAttendanceSettings = onSaveAttendanceSettings,
            onPrepareCourseQr = onPrepareCourseQr,
            onEnsureQrReady = onEnsureQrReady,
            onRegenerateQrToken = onRegenerateQrToken,
          )
        ManagerDestination.FINANCE ->
          if (permissions.canViewFinance) {
            FinanceScreen(
              state = state,
              strings = strings,
              onAddTransaction = onAddTransaction,
              onEditTransaction = onEditTransaction,
              onVoidTransaction = onVoidTransaction,
            )
          } else {
            ManagerDashboardScreen(
              state = state,
              strings = strings,
              onNavigate = onSelectDestination,
              onRenewSubscription = onRenewSubscription,
            )
          }
        ManagerDestination.MESSAGES ->
          ManagerMessagingHubScreen(
            state = state,
            strings = strings,
            onSendMessage = onSendMessage,
            onSendStructuredMessage = onSendStructuredMessage,
            onEditMessage = onEditMessage,
            onDeleteMessage = onDeleteMessage,
            onSelectConversation = onSelectConversation,
            onSendReply = onSendReply,
            onUpdateStatus = onUpdateConversationStatus,
            onEditDirectMessage = onEditDirectMessage,
            onDeleteDirectMessage = onDeleteDirectMessage,
          )
        ManagerDestination.ACHIEVEMENTS ->
          AchievementsScreen(
            state = state,
            strings = strings,
            onSaveAchievement = onSaveAchievement,
            onArchiveAchievement = onArchiveAchievement,
            onHideAchievement = onHideAchievement,
            onRestoreAchievement = onRestoreAchievement,
            onDeleteAchievement = onDeleteAchievement,
          )
        ManagerDestination.STORIES ->
          StoriesScreen(
            state = state,
            strings = strings,
            onSelectStory = onSelectStory,
            onSelectStoryWithQueue = onSelectStoryWithQueue,
            onSaveStory = onSaveStory,
            onApproveStory = onApproveStory,
            onUpdateStoryPublishingSettings = onUpdateStoryPublishingSettings,
            onArchiveStory = onArchiveStory,
            onRestoreStory = onRestoreStory,
            onDeleteStory = onDeleteStory,
            onLoadStoryViewers = onLoadStoryViewers,
          )
        ManagerDestination.REPORTS ->
          if (permissions.canViewReports) {
            ReportsScreen(state = state, strings = strings)
          } else {
            ManagerDashboardScreen(
              state = state,
              strings = strings,
              onNavigate = onSelectDestination,
              onRenewSubscription = onRenewSubscription,
            )
          }
        ManagerDestination.SETTINGS -> {
          SideEffect {
            android.util.Log.i(
              "SettingsQrDiag",
              "ManagerShell routing to SettingsScreen: activeUserId=${state.activeUserId}, role=${state.currentRole}, centerId=${state.activeCenterId}, canManage=${permissions.canManageAcademySettings}",
            )
          }
          SettingsScreen(
            state = state,
            strings = strings,
            onUpdateProfile = onUpdateProfile,
            onClearSettingsFeedback = onClearSettingsFeedback,
            onSelectLanguage = onSelectLanguage,
            onSelectTheme = onSelectTheme,
            onLogout = onLogout,
            onOpenAbout = { onSelectDestination(ManagerDestination.ABOUT) },
            onOpenSetupWizard = onOpenSetupWizard,
            onResetDemoData = onResetDemoData,
            onEnsureQrReady = onEnsureQrReady,
            onRegenerateQrToken = onRegenerateQrToken,
            onSelectTimeFormat = onSelectTimeFormat,
          )
        }
        ManagerDestination.ABOUT ->
          AboutScreen(
            state = state,
            strings = strings,
          )
      }
    }
  }

  selectedStudentIdFromCourse?.let { studentId ->
    val targetStudent =
      state.students.firstOrNull { stu ->
        stu.id == studentId &&
          (state.activeCenterId.isBlank() || stu.student.centerId == state.activeCenterId)
      }
    if (targetStudent != null) {
      StudentProfileModal(
        item = targetStudent,
        state = state,
        strings = strings,
        onRenewSubscription = onRenewSubscription,
        onCheckNationalId = onCheckNationalId,
        onSaveEditedStudent = onUpdateFullStudent,
        onSaveEditedMember = onSaveEditedMember,
        onEnrollAdditionalCourse = onEnrollAdditionalCourse,
        onCollectSubscriptionPayment = onCollectSubscriptionPayment,
        onRenewSubscriptionComplete = onRenewSubscriptionComplete,
        onRenewSubscriptionPartial = onRenewSubscriptionPartial,
        onRecordStudentDebt = onRecordStudentDebt,
        onCollectStandaloneDebt = onCollectStandaloneDebt,
        onFreezeSubscription = onFreezeSubscription,
        onReactivateSubscription = onReactivateSubscription,
        onSuspendSubscription = onSuspendSubscription,
        onEditTransaction = onEditTransaction,
        onVoidTransaction = onVoidTransaction,
        onOpenDirectConversation = { stuId ->
          onOpenDirectConversation(UserRole.STUDENT, stuId)
        },
        onSendDirectReply = onSendReply,
        onUpdateConversationStatus = onUpdateConversationStatus,
        onSelectConversation = onSelectConversation,
        onEditDirectMessage = onEditDirectMessage,
        onDeleteDirectMessage = onDeleteDirectMessage,
        onAddStudentNote = onAddStudentNote,
        onEditStudentNote = onEditStudentNote,
        onAddStudentNoteWithVisibility = onAddStudentNoteWithVisibility,
        onEditStudentNoteWithVisibility = onEditStudentNoteWithVisibility,
        onUpdateStudentNoteVisibility = onUpdateStudentNoteVisibility,
        onReviewStudentEditRequest = onReviewStudentEditRequest,
        onDismiss = { selectedStudentIdFromCourse = null },
      )
    } else {
      selectedStudentIdFromCourse = null
    }
  }

  state.selectedStoryForPreview?.let { story ->
    val todayIso = com.example.domain.RegistrationDateCalculator.todayIso()
    val visiblePool =
      state.stories.filter {
        (state.activeCenterId.isBlank() || it.centerId == state.activeCenterId) &&
          it.isPubliclyVisible(todayIso)
      }
    val orderedIds = state.storyViewerState.orderedStoryIds
    val scopedStories =
      if (orderedIds.isNotEmpty()) {
        val byId = visiblePool.associateBy { it.id }
        orderedIds.mapNotNull { byId[it] }.ifEmpty { listOf(story) }
      } else {
        visiblePool.ifEmpty { listOf(story) }
      }
    StoryPreviewDialog(
      story = story,
      language = state.language,
      strings = strings,
      onDismiss = { onSelectStory(null) },
      allStories = scopedStories,
      onStoryViewed = onMarkStoryViewed,
      timerState = state.storyViewerState,
      onNavigateNext = onStoryNavigateNext,
      onNavigatePrevious = onStoryNavigatePrevious,
      onPauseByHold = onStoryPauseByHold,
      onResumeFromHold = onStoryResumeFromHold,
      onPauseByLifecycle = onStoryPauseByLifecycle,
      onResumeFromLifecycle = onStoryResumeFromLifecycle,
      onExpandCaption = onStoryExpandCaption,
      onCollapseCaption = onStoryCollapseCaption,
      viewCount = state.storyViewCounts[story.id] ?: 0,
      canViewInsights = com.example.model.canViewStoryInsights(story, state.activeUserId, state.permissions.canManageCommunityContent),
      onLoadViewers = onLoadStoryViewers,
    )
  }
}
