package com.example.ui.screens.student

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.AppStrings
import com.example.model.AcademyAttendanceLog
import com.example.model.AcademyStory
import com.example.model.AppLanguage
import com.example.model.StudentTab
import com.example.model.ThemePreference
import com.example.ui.components.AcademyLogoAvatar
import com.example.ui.components.StatusBadge
import com.example.ui.screens.manager.StoryPreviewDialog
import com.example.ui.theme.LocalAcademyThemeTokens
import com.example.ui.viewmodel.AcademyUiState

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MarkEmailUnread
import com.example.model.ContentErrorCode
import com.example.model.ContentOperationException
import com.example.model.CourseEnrollmentRequest
import com.example.model.DirectConversation
import com.example.model.DirectMessage
import com.example.model.SaveStoryRequest
import com.example.model.StudentProfileEditRequest
import com.example.ui.components.StudentOrCoachDirectMessagingScreen
import com.example.ui.screens.manager.StoriesScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentShell(
  state: AcademyUiState,
  strings: AppStrings,
  onSelectTab: (StudentTab) -> Unit,
  onToggleLanguage: () -> Unit,
  onSelectLanguage: (AppLanguage) -> Unit,
  onSelectTheme: (ThemePreference) -> Unit,
  onLogout: () -> Unit,
  onSelectScheduleDay: (Int) -> Unit,
  onSelectStory: (AcademyStory?) -> Unit,
  onSelectStoryWithQueue: (AcademyStory, List<AcademyStory>) -> Unit = { s, _ -> onSelectStory(s) },
  onSaveStory: suspend (SaveStoryRequest) -> Result<AcademyStory> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onDeleteStory: suspend (String) -> Result<Unit> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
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
  onCheckInQr: suspend (String) -> Result<AcademyAttendanceLog> = {
    Result.failure(IllegalStateException("Check-In handler unavailable"))
  },
  onCheckOutQr: suspend (String) -> Result<AcademyAttendanceLog> = {
    Result.failure(IllegalStateException("Check-Out handler unavailable"))
  },
  onScanCourseQr: (suspend (String) -> Result<com.example.model.AttendanceRecord>)? = null,
  onScanSmartQr: (suspend (String) -> Result<com.example.model.SmartQrScanResult>)? = null,
  onSubmitEnrollmentRequest: suspend (courseId: String, groupId: String?, studentNote: String) -> Result<CourseEnrollmentRequest> = { _, _, _ ->
    Result.failure(IllegalStateException("Submit request handler unavailable"))
  },
  onCancelEnrollmentRequest: suspend (requestId: String, reason: String) -> Result<CourseEnrollmentRequest> = { _, _ ->
    Result.failure(IllegalStateException("Cancel request handler unavailable"))
  },
  onMarkSectionNotificationRead: (String) -> Unit = {},
  onMarkAllSectionNotificationsRead: () -> Unit = {},
  onMarkMessageRead: (String) -> Unit = {},
  onStartConversation: suspend (String?, String) -> Result<DirectConversation> = { _, _ ->
    Result.failure(IllegalStateException("Start conversation handler unavailable"))
  },
  onSendReply: suspend (String, String) -> Result<DirectMessage> = { _, _ ->
    Result.failure(IllegalStateException("Send reply handler unavailable"))
  },
  onSelectConversation: (String?) -> Unit = {},
  onEditDirectMessage: (suspend (String, String, String) -> Result<DirectMessage>)? = null,
  onDeleteDirectMessage: (suspend (String, String, String) -> Result<DirectMessage>)? = null,
  onSubmitProfileEditRequest: (suspend (StudentProfileEditRequest) -> Result<StudentProfileEditRequest>)? = null,
) {
  if (state.studentTab != StudentTab.HOME) {
    BackHandler { onSelectTab(StudentTab.HOME) }
  }

  val bottomTabs =
    listOf(
      Triple(StudentTab.HOME, strings.studentTabHome, Icons.Rounded.Home),
      Triple(StudentTab.ATTENDANCE, strings.studentTabAttendance, Icons.Rounded.QrCodeScanner),
      Triple(StudentTab.SCHEDULE, strings.studentTabSchedule, Icons.Rounded.CalendarMonth),
      Triple(StudentTab.ACHIEVEMENTS, strings.studentTabAchievements, Icons.Rounded.EmojiEvents),
      Triple(StudentTab.PROFILE, strings.studentTabProfile, Icons.Rounded.Person),
    )

  val allTabs =
    listOf(
      Triple(StudentTab.HOME, strings.studentTabHome, Icons.Rounded.Home),
      Triple(StudentTab.DISCOVER_COURSES, strings.studentTabDiscoverCourses, Icons.Rounded.FitnessCenter),
      Triple(StudentTab.MY_REQUESTS, strings.studentTabMyRequests, Icons.Rounded.AssignmentTurnedIn),
      Triple(StudentTab.STORIES, strings.storiesTitle, Icons.Rounded.AutoStories),
      Triple(StudentTab.MESSAGES, strings.navMessages, Icons.Rounded.MarkEmailUnread),
      Triple(StudentTab.ATTENDANCE, strings.studentTabAttendance, Icons.Rounded.QrCodeScanner),
      Triple(StudentTab.SCHEDULE, strings.studentTabSchedule, Icons.Rounded.CalendarMonth),
      Triple(StudentTab.ACHIEVEMENTS, strings.studentTabAchievements, Icons.Rounded.EmojiEvents),
      Triple(StudentTab.PROFILE, strings.studentTabProfile, Icons.Rounded.Person),
    )

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isWide = maxWidth >= 780.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      topBar = {
        Surface(color = MaterialTheme.colorScheme.surface) {
          Column {
            TopAppBar(
              colors =
                TopAppBarDefaults.topAppBarColors(
                  containerColor = MaterialTheme.colorScheme.surface,
                ),
              title = {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  AcademyLogoAvatar(profile = state.profile, size = 36.dp)
                  Column {
                    Text(
                      text = state.profile.displayName(state.language),
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = state.profile.displayCity(state.language),
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                    )
                  }
                }
              },
              actions = {
                StatusBadge(
                  text = strings.studentRoleBadge,
                  textColor = MaterialTheme.colorScheme.tertiary,
                  backgroundColor = MaterialTheme.colorScheme.tertiaryContainer,
                )
                Spacer(modifier = Modifier.width(8.dp))
              },
            )
            val tokens = LocalAcademyThemeTokens.current
            HorizontalDivider(
              color = if (tokens.isBlackGold) tokens.subtleGoldBorderColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
            )
          }
        }
      },
      bottomBar = {
        if (!isWide) {
          val tokens = LocalAcademyThemeTokens.current
          Column {
            HorizontalDivider(
              color = if (tokens.isBlackGold) tokens.subtleGoldBorderColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            )
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
              val itemColors =
                NavigationBarItemDefaults.colors(
                  selectedIconColor = MaterialTheme.colorScheme.primary,
                  selectedTextColor = MaterialTheme.colorScheme.primary,
                  indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              bottomTabs.forEach { (tab, label, icon) ->
                NavigationBarItem(
                  selected = state.studentTab == tab,
                  onClick = { onSelectTab(tab) },
                  icon = { Icon(imageVector = icon, contentDescription = label) },
                  label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                  colors = itemColors,
                  modifier = Modifier.testTag("student_tab_${tab.name}"),
                )
              }
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (isWide) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxHeight(),
          ) {
            val railColors =
              NavigationRailItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            Spacer(modifier = Modifier.weight(0.1f))
            allTabs.forEach { (tab, label, icon) ->
              NavigationRailItem(
                selected = state.studentTab == tab,
                onClick = { onSelectTab(tab) },
                icon = { Icon(imageVector = icon, contentDescription = label) },
                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = railColors,
                modifier = Modifier.testTag("student_rail_${tab.name}"),
              )
            }
            Spacer(modifier = Modifier.weight(1f))
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
          when (state.studentTab) {
            StudentTab.HOME ->
              StudentHomeScreen(
                state = state,
                strings = strings,
                onNavigateTab = onSelectTab,
                onOpenStory = { onSelectStory(it) },
                onOpenPublisherStories = onSelectStoryWithQueue,
              )
            StudentTab.DISCOVER_COURSES ->
              StudentDiscoverCoursesScreen(
                state = state,
                strings = strings,
                onSubmitEnrollmentRequest = onSubmitEnrollmentRequest,
                onNavigateMyRequests = { onSelectTab(StudentTab.MY_REQUESTS) },
              )
            StudentTab.MY_REQUESTS ->
              StudentMyRequestsScreen(
                state = state,
                strings = strings,
                onCancelRequest = onCancelEnrollmentRequest,
                onMarkNotificationRead = onMarkSectionNotificationRead,
                onMarkAllNotificationsRead = onMarkAllSectionNotificationsRead,
              )
            StudentTab.STORIES ->
              StoriesScreen(
                state = state,
                strings = strings,
                onSelectStory = onSelectStory,
                onSelectStoryWithQueue = onSelectStoryWithQueue,
                onSaveStory = onSaveStory,
                onDeleteStory = onDeleteStory,
                onLoadStoryViewers = onLoadStoryViewers,
              )
            StudentTab.MESSAGES ->
              StudentOrCoachDirectMessagingScreen(
                state = state,
                strings = strings,
                onStartConversation = onStartConversation,
                onSendReply = onSendReply,
                onSelectConversation = onSelectConversation,
                onMarkAnnouncementRead = onMarkMessageRead,
                onEditDirectMessage = onEditDirectMessage,
                onDeleteDirectMessage = onDeleteDirectMessage,
              )
            StudentTab.ATTENDANCE ->
              StudentAttendanceScreen(
                state = state,
                strings = strings,
                onCheckInQr = onCheckInQr,
                onCheckOutQr = onCheckOutQr,
                onScanCourseQr = onScanCourseQr,
                onScanSmartQr = onScanSmartQr,
                openScannerNonce = state.studentAttendanceScannerRequestNonce,
              )
            StudentTab.SCHEDULE ->
              StudentScheduleScreen(
                state = state,
                strings = strings,
                onSelectDay = onSelectScheduleDay,
              )
            StudentTab.ACHIEVEMENTS ->
              StudentAchievementsScreen(state = state, strings = strings)
            StudentTab.PROFILE ->
              StudentProfileMessagesScreen(
                state = state,
                strings = strings,
                onSelectLanguage = onSelectLanguage,
                onSelectTheme = onSelectTheme,
                onLogout = onLogout,
                onMarkMessageRead = onMarkMessageRead,
                onSubmitProfileEditRequest = onSubmitProfileEditRequest,
              )
          }
        }
      }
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
