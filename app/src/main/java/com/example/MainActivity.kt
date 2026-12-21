package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.localization.localizedStrings
import com.example.model.AppLanguage
import com.example.model.ThemePreference
import com.example.model.UserRole
import com.example.ui.screens.auth.ForceChangePasswordScreen
import com.example.ui.screens.auth.LoginScreen
import com.example.ui.screens.coach.CoachShell
import com.example.ui.screens.manager.ManagerShell
import com.example.ui.screens.setup.AcademySetupScreen
import com.example.ui.screens.splash.YavuzSplashGate
import com.example.ui.screens.student.StudentShell
import com.example.ui.theme.RingFlowTheme
import com.example.ui.viewmodel.AcademyViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    installSplashScreen()
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent { RingFlowAcademyApp() }
  }
}

@Composable
fun RingFlowAcademyApp(
  viewModel: AcademyViewModel = viewModel(factory = AcademyViewModel.factory(LocalContext.current)),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val strings = localizedStrings(state.language)
  val layoutDirection =
    if (state.language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
  val isBlackGoldTheme = state.themePreference == ThemePreference.BLACK_GOLD
  val useDarkTheme =
    when (state.themePreference) {
      ThemePreference.BLACK_GOLD -> true
      ThemePreference.SYSTEM -> isSystemInDarkTheme()
      ThemePreference.LIGHT -> false
      ThemePreference.DARK -> true
    }

  CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
    RingFlowTheme(darkTheme = useDarkTheme, blackGoldTheme = isBlackGoldTheme) {
      YavuzSplashGate(
        isSessionInitialized = state.isSessionInitialized,
        activeCenterId = state.activeCenterId,
        academyNameAr = state.profile.nameAr,
        academyNameTr = state.profile.nameTr,
        strings = strings,
      ) {
        when {
          !state.isSetupComplete -> {
          AcademySetupScreen(
            initialProfile = state.profile,
            language = state.language,
            strings = strings,
            isSubmitting = state.authSubmitting,
            authError = state.authError,
            onClearError = viewModel::clearAuthError,
            onToggleLanguage = viewModel::toggleLanguage,
            onCompleteSetup = viewModel::completeSetup,
          )
        }
        !state.isLoggedIn -> {
          LoginScreen(
            profile = state.profile,
            language = state.language,
            strings = strings,
            managerAccountNeedsSetup = state.managerAccountNeedsSetup,
            isSubmitting = state.authSubmitting,
            authError = state.authError,
            onClearError = viewModel::clearAuthError,
            onToggleLanguage = viewModel::toggleLanguage,
            onSelectLanguage = viewModel::setLanguage,
            onLogin = viewModel::login,
            onLoginAuto = viewModel::loginUnified,
            onClaimManagerAccount = viewModel::claimManagerAccount,
          )
        }
        state.mustChangePasswordRequired -> {
          ForceChangePasswordScreen(
            profile = state.profile,
            username = state.activeUser?.username.orEmpty(),
            language = state.language,
            strings = strings,
            isSubmitting = state.authSubmitting,
            authError = state.authError,
            onClearError = viewModel::clearAuthError,
            onToggleLanguage = viewModel::toggleLanguage,
            onChangePassword = viewModel::changeForcedPassword,
            onLogout = viewModel::logout,
          )
        }
        else -> {
          when (state.currentRole) {
            UserRole.MANAGER ->
              ManagerShell(
                state = state,
                strings = strings,
                onSelectDestination = viewModel::selectManagerDestination,
                onToggleLanguage = viewModel::toggleLanguage,
                onSelectLanguage = viewModel::setLanguage,
                onSelectTheme = viewModel::setThemePreference,
                onLogout = viewModel::logout,
                onOpenSetupWizard = viewModel::openSetupWizard,
                onResetDemoData = viewModel::resetDemoData,
                onUpdateProfile = viewModel::updateAcademyProfile,
                onClearSettingsFeedback = viewModel::clearSettingsFeedback,
                onRenewSubscription = viewModel::renewStudentSubscription,
                onRegisterStudent = viewModel::registerStudent,
                onCheckNationalId = viewModel::checkNationalIdExists,
                onClearRegistrationFeedback = viewModel::clearRegistrationFeedback,
                onUpdateFullStudent = viewModel::saveEditedStudent,
                onSaveEditedMember = viewModel::saveEditedMember,
                onAddCourse = viewModel::addCourse,
                onSelectScheduleDay = viewModel::selectScheduleDay,
                onUpdateAttendanceStatus = viewModel::updateAttendanceStatus,
                onMarkAllPresent = viewModel::markAllPresent,
                onAddTransaction = viewModel::addTransaction,
                onSendMessage = viewModel::sendMessage,
                onSendStructuredMessage = viewModel::sendStructuredMessage,
                onEditMessage = viewModel::editMessage,
                onDeleteMessage = viewModel::deleteMessage,
                onSelectStory = viewModel::openStoryPreview,
                onEnrollAdditionalCourse = viewModel::enrollStudentInAdditionalCourse,
                onCollectSubscriptionPayment = viewModel::collectSubscriptionPayment,
                onRenewSubscriptionComplete = { subId, type, months, amount, startIso, method, notes ->
                  viewModel.renewSubscriptionComplete(subId, type, months, amount, startIso, method, notes)
                },
                onRenewSubscriptionPartial = viewModel::renewSubscriptionComplete,
                onRecordStudentDebt = viewModel::recordStudentDebtOrCharge,
                onCollectStandaloneDebt = viewModel::collectStandaloneDebtPayment,
                onFreezeSubscription = viewModel::freezeSubscription,
                onReactivateSubscription = viewModel::reactivateSubscription,
                onSuspendSubscription = viewModel::suspendSubscription,
                onEditTransaction = viewModel::editFinancialTransaction,
                onVoidTransaction = viewModel::voidFinancialTransaction,
                onEnsureQrReady = viewModel::ensureAcademyQrTokensReady,
                onRegenerateQrToken = viewModel::regenerateAcademyQrToken,
                onCorrectGeneralAttendance = viewModel::correctGeneralAttendance,
                onCorrectCourseAttendance = viewModel::correctCourseAttendance,
                onSaveCourseFull = { existingCourseId, title, discipline, coachId, level, scheduleSummary, capacity, monthlyPrice, description, imageUri, durationMonths, ageGroup, status, isPublished, allowWaitlist, reason ->
                  viewModel.saveCourseFull(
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
                    isPublishedForEnrollment = isPublished,
                    allowWaitlist = allowWaitlist,
                    reasonForCoachChange = reason,
                  )
                },
                onSetCourseStatus = viewModel::setCourseStatus,
                onApproveEnrollmentRequest = viewModel::approveEnrollmentRequest,
                onRejectEnrollmentRequest = viewModel::rejectEnrollmentRequest,
                onWaitlistEnrollmentRequest = viewModel::waitlistEnrollmentRequest,
                onCancelEnrollmentRequest = viewModel::cancelEnrollmentRequest,
                onMarkSectionNotificationRead = viewModel::markSectionNotificationRead,
                onMarkAllSectionNotificationsRead = viewModel::markAllSectionNotificationsRead,
                onSelectTimeFormat = viewModel::setTimeDisplayFormat,
                onSaveCourseFullSubmission = { sub ->
                  viewModel.saveCourseFull(
                    existingCourseId = sub.existingCourseId,
                    title = sub.title,
                    discipline = sub.discipline,
                    coachId = sub.coachId,
                    level = sub.level,
                    scheduleSummary = sub.scheduleSummary,
                    capacity = sub.capacity,
                    monthlyPrice = sub.monthlyPrice,
                    description = sub.description,
                    imageUri = sub.imageUri,
                    durationMonths = sub.durationMonths,
                    ageGroup = sub.ageGroup,
                    status = sub.status,
                    isPublishedForEnrollment = sub.isPublishedForEnrollment,
                    allowWaitlist = sub.allowWaitlist,
                    reasonForCoachChange = sub.reasonForCoachChange,
                    specializationId = sub.specializationId,
                    inlineSpecializationName = sub.inlineSpecializationName,
                    ageCategoryId = sub.ageCategoryId,
                    inlineAgeCategoryName = sub.inlineAgeCategoryName,
                    startDateIso = sub.startDateIso,
                    endDateIso = sub.endDateIso,
                    weeklySlotDrafts = sub.weeklySlotDrafts,
                    requireQualifiedCoach = sub.requireQualifiedCoach,
                    clearImage = sub.clearImage,
                  )
                },
                onRecordOrExecuteSession = { courseId, slotId, sessionDateIso, startMin, endMin, hall, markExecuted, approvedForPay, notes ->
                  viewModel.recordOrExecuteActualClassSession(
                    courseId = courseId,
                    slotId = slotId,
                    sessionDateIso = sessionDateIso,
                    startMinuteOfDay = startMin,
                    endMinuteOfDay = endMin,
                    hall = hall,
                    markExecuted = markExecuted,
                    approvedForPay = approvedForPay,
                    notes = notes,
                  )
                },
                onMarkActualSessionExecuted = viewModel::markActualSessionExecuted,
                onOverrideSingleOccurrence = viewModel::overrideSingleOccurrence,
                onCancelSingleOccurrence = viewModel::cancelSingleOccurrence,
                onSaveCoachAgreement = viewModel::saveCoachAgreement,
                onCalculateCoachAccruals = viewModel::calculateCoachAccruals,
                onApproveCoachAccrual = viewModel::approveCoachAccrual,
                onLockCoachAccrual = viewModel::lockCoachAccrual,
                onAddPostLockAdjustment = viewModel::addPostLockAdjustment,
                onRecordCoachPayout = viewModel::recordCoachPayout,
                onSaveCoachRewardOrGift = viewModel::saveCoachRewardOrGift,
                onMarkCoachRewardDelivered = viewModel::markCoachRewardDelivered,
                onCancelAndDeleteCoachReward = viewModel::cancelAndDeleteCoachReward,
                onSaveStory = viewModel::saveStory,
                onApproveStory = viewModel::approveStory,
                onUpdateStoryPublishingSettings = viewModel::updateStoryPublishingSettings,
                onSelectStoryWithQueue = viewModel::openStoryPreview,
                onMarkStoryViewed = viewModel::markStoryViewed,
                onLoadStoryViewers = viewModel::loadStoryViewers,
                onStoryNavigateNext = viewModel::navigateStoryNext,
                onStoryNavigatePrevious = viewModel::navigateStoryPrevious,
                onStoryPauseByHold = viewModel::pauseStoryByHold,
                onStoryResumeFromHold = viewModel::resumeStoryFromHold,
                onStoryPauseByLifecycle = viewModel::pauseStoryByLifecycle,
                onStoryResumeFromLifecycle = viewModel::resumeStoryFromLifecycle,
                onStoryExpandCaption = viewModel::pauseStoryByCaption,
                onStoryCollapseCaption = viewModel::collapseStoryCaption,
                onArchiveStory = viewModel::archiveStory,
                onRestoreStory = viewModel::restoreStory,
                onDeleteStory = viewModel::deleteStory,
                onSaveAchievement = viewModel::saveAchievement,
                onArchiveAchievement = viewModel::archiveAchievement,
                onHideAchievement = viewModel::hideAchievement,
                onRestoreAchievement = viewModel::restoreAchievement,
                onDeleteAchievement = viewModel::deleteAchievement,
                onSelectConversation = viewModel::selectConversation,
                onOpenDirectConversation = viewModel::openOrCreateParticipantConversation,
                onSendReply = viewModel::sendConversationReply,
                onUpdateConversationStatus = viewModel::updateConversationStatus,
                onEditDirectMessage = viewModel::editDirectMessage,
                onDeleteDirectMessage = viewModel::softDeleteDirectMessage,
                onSaveAttendanceSettings = viewModel::saveAttendanceSettings,
                onPrepareCourseQr = viewModel::prepareCourseQrToken,
                onAddStudentNote = { sid, title, details ->
                  viewModel.addStudentNote(sid, title, details)
                },
                onEditStudentNote = { noteId, newTitle, newDetails, reason ->
                  viewModel.editStudentNote(noteId, newTitle, newDetails, reason)
                },
                onAddStudentNoteWithVisibility = { sid, title, details, visibleToStudent ->
                  viewModel.addStudentNote(sid, title, details, visibleToStudent)
                },
                onEditStudentNoteWithVisibility = { noteId, newTitle, newDetails, reason, visibleToStudent ->
                  viewModel.editStudentNote(noteId, newTitle, newDetails, reason, visibleToStudent)
                },
                onUpdateStudentNoteVisibility = viewModel::updateStudentNoteVisibility,
                onReviewStudentEditRequest = { requestId, approve, reviewNote ->
                  viewModel.reviewStudentProfileEditRequest(requestId, approve, reviewNote)
                },
                onSaveCoachProfileDetails = { details, reason ->
                  viewModel.saveCoachProfileDetails(details, reason)
                },
                onAddCoachDocument = { coachId, title, docType, relativePath, mimeType, issueDateIso, notes ->
                  viewModel.addCoachDocument(coachId, title, docType, relativePath, mimeType, issueDateIso, notes)
                },
                onDeleteCoachDocument = { documentId, reason ->
                  viewModel.deleteCoachDocument(documentId, reason)
                },
                onAddCoachEvaluation = { coachId, rating, summary, strengths, improvements, evaluationDateIso ->
                  viewModel.addCoachEvaluation(coachId, rating, summary, strengths, improvements, evaluationDateIso)
                },
                onOpenDailySummary = viewModel::openDailySummaryForDate,
                onShiftDailySummaryDate = viewModel::shiftDailySummaryDate,
              )
            UserRole.COACH ->
              CoachShell(
                state = state,
                strings = strings,
                onSelectDestination = viewModel::selectCoachDestination,
                onToggleLanguage = viewModel::toggleLanguage,
                onSelectLanguage = viewModel::setLanguage,
                onSelectTheme = viewModel::setThemePreference,
                onLogout = viewModel::logout,
                onSelectScheduleDay = viewModel::selectScheduleDay,
                onUpdateAttendanceStatus = viewModel::updateAttendanceStatus,
                onMarkAllPresent = viewModel::markAllPresent,
                onMarkMessageRead = viewModel::markMessageAsRead,
                onSelectStory = viewModel::openStoryPreview,
                onSelectStoryWithQueue = viewModel::openStoryPreview,
                onSaveStory = viewModel::saveStory,
                onDeleteStory = viewModel::deleteStory,
                onMarkStoryViewed = viewModel::markStoryViewed,
                onLoadStoryViewers = viewModel::loadStoryViewers,
                onStoryNavigateNext = viewModel::navigateStoryNext,
                onStoryNavigatePrevious = viewModel::navigateStoryPrevious,
                onStoryPauseByHold = viewModel::pauseStoryByHold,
                onStoryResumeFromHold = viewModel::resumeStoryFromHold,
                onStoryPauseByLifecycle = viewModel::pauseStoryByLifecycle,
                onStoryResumeFromLifecycle = viewModel::resumeStoryFromLifecycle,
                onStoryExpandCaption = viewModel::pauseStoryByCaption,
                onStoryCollapseCaption = viewModel::collapseStoryCaption,
                onStartConversation = viewModel::startDirectConversation,
                onSendReply = viewModel::sendConversationReply,
                onSelectConversation = viewModel::selectConversation,
                onEditDirectMessage = viewModel::editDirectMessage,
                onDeleteDirectMessage = viewModel::softDeleteDirectMessage,
              )
            UserRole.STUDENT ->
              StudentShell(
                state = state,
                strings = strings,
                onSelectTab = viewModel::selectStudentTab,
                onToggleLanguage = viewModel::toggleLanguage,
                onSelectLanguage = viewModel::setLanguage,
                onSelectTheme = viewModel::setThemePreference,
                onLogout = viewModel::logout,
                onSelectScheduleDay = viewModel::selectScheduleDay,
                onSelectStory = viewModel::openStoryPreview,
                onSelectStoryWithQueue = viewModel::openStoryPreview,
                onSaveStory = viewModel::saveStory,
                onDeleteStory = viewModel::deleteStory,
                onMarkStoryViewed = viewModel::markStoryViewed,
                onLoadStoryViewers = viewModel::loadStoryViewers,
                onStoryNavigateNext = viewModel::navigateStoryNext,
                onStoryNavigatePrevious = viewModel::navigateStoryPrevious,
                onStoryPauseByHold = viewModel::pauseStoryByHold,
                onStoryResumeFromHold = viewModel::resumeStoryFromHold,
                onStoryPauseByLifecycle = viewModel::pauseStoryByLifecycle,
                onStoryResumeFromLifecycle = viewModel::resumeStoryFromLifecycle,
                onStoryExpandCaption = viewModel::pauseStoryByCaption,
                onStoryCollapseCaption = viewModel::collapseStoryCaption,
                onCheckInQr = viewModel::checkInWithQr,
                onCheckOutQr = viewModel::checkOutWithQr,
                onScanCourseQr = viewModel::recordCourseAttendanceWithQr,
                onScanSmartQr = viewModel::scanSmartQr,
                onSubmitEnrollmentRequest = viewModel::submitEnrollmentRequest,
                onCancelEnrollmentRequest = viewModel::cancelEnrollmentRequest,
                onMarkSectionNotificationRead = viewModel::markSectionNotificationRead,
                onMarkAllSectionNotificationsRead = viewModel::markAllSectionNotificationsRead,
                onMarkMessageRead = viewModel::markMessageAsRead,
                onStartConversation = viewModel::startDirectConversation,
                onSendReply = viewModel::sendConversationReply,
                onSelectConversation = viewModel::selectConversation,
                onEditDirectMessage = viewModel::editDirectMessage,
                onDeleteDirectMessage = viewModel::softDeleteDirectMessage,
                onSubmitProfileEditRequest = viewModel::submitStudentProfileEditRequest,
              )
          }
        }
      }
      }
    }
  }
}
