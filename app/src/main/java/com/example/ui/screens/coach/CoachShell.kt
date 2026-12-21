package com.example.ui.screens.coach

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
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.Person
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
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.AppStrings
import com.example.model.AcademyStory
import com.example.model.AppLanguage
import com.example.model.AttendanceStatus
import com.example.model.CoachDestination
import com.example.model.ContentErrorCode
import com.example.model.ContentOperationException
import com.example.model.DirectConversation
import com.example.model.DirectMessage
import com.example.model.SaveStoryRequest
import com.example.model.ThemePreference
import com.example.ui.components.AcademyLogoAvatar
import com.example.ui.components.LanguageDropdownButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudentOrCoachDirectMessagingScreen
import com.example.ui.screens.manager.AchievementsScreen
import com.example.ui.screens.manager.StoriesScreen
import com.example.ui.screens.manager.StoryPreviewDialog
import com.example.ui.theme.LocalAcademyThemeTokens
import com.example.ui.viewmodel.AcademyUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoachShell(
  state: AcademyUiState,
  strings: AppStrings,
  onSelectDestination: (CoachDestination) -> Unit,
  onToggleLanguage: () -> Unit,
  onSelectLanguage: (AppLanguage) -> Unit,
  onSelectTheme: (ThemePreference) -> Unit,
  onLogout: () -> Unit,
  onSelectScheduleDay: (Int) -> Unit,
  onUpdateAttendanceStatus: (String, AttendanceStatus) -> Unit,
  onMarkAllPresent: () -> Unit,
  onMarkMessageRead: (String) -> Unit = {},
  onSelectStory: (AcademyStory?) -> Unit = {},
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
  onStartConversation: suspend (String?, String) -> Result<DirectConversation> = { _, _ ->
    Result.failure(IllegalStateException("Start conversation handler unavailable"))
  },
  onSendReply: suspend (String, String) -> Result<DirectMessage> = { _, _ ->
    Result.failure(IllegalStateException("Send reply handler unavailable"))
  },
  onSelectConversation: (String?) -> Unit = {},
  onEditDirectMessage: (suspend (String, String, String) -> Result<DirectMessage>)? = null,
  onDeleteDirectMessage: (suspend (String, String, String) -> Result<DirectMessage>)? = null,
) {
  if (state.coachDestination != CoachDestination.DASHBOARD) {
    BackHandler { onSelectDestination(CoachDestination.DASHBOARD) }
  }

  val tabs =
    listOf(
      Triple(CoachDestination.DASHBOARD, strings.coachNavDashboard, Icons.Rounded.Dashboard),
      Triple(CoachDestination.COURSES, strings.coachNavCourses, Icons.Rounded.FitnessCenter),
      Triple(CoachDestination.SCHEDULE, strings.coachNavSchedule, Icons.Rounded.CalendarMonth),
      Triple(CoachDestination.STUDENTS, strings.coachNavStudents, Icons.Rounded.Groups),
      Triple(CoachDestination.ATTENDANCE, strings.coachNavAttendance, Icons.Rounded.FactCheck),
      Triple(CoachDestination.PROFILE, strings.coachNavProfile, Icons.Rounded.Person),
    )

  val railTabs =
    tabs +
      listOf(
        Triple(CoachDestination.STORIES, strings.storiesTitle, Icons.Rounded.AutoStories),
        Triple(CoachDestination.ACHIEVEMENTS, strings.achievementsTitle, Icons.Rounded.EmojiEvents),
        Triple(CoachDestination.MESSAGES, strings.inboxTitle, Icons.Rounded.MarkEmailUnread),
      )

  BoxWithConstraints(modifier = Modifier.fillMaxSize().testTag("coach_shell_root")) {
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
                  AcademyLogoAvatar(profile = state.profile, size = 34.dp)
                  Column {
                    Text(
                      text = state.profile.displayName(state.language),
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.testTag("coach_header_academy_name"),
                    )
                    val subtitleText =
                      if (state.coachDestination == CoachDestination.DASHBOARD) {
                        state.activeCoachProfile?.name?.get(state.language)
                          ?: strings.coachDashboardGreeting
                      } else {
                        railTabs.firstOrNull { it.first == state.coachDestination }?.second
                          ?: state.activeCoachProfile?.name?.get(state.language).orEmpty()
                      }
                    Text(
                      text = subtitleText,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              },
              actions = {
                IconButton(
                  onClick = { onSelectDestination(CoachDestination.MESSAGES) },
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("coach_messages_topbar_btn"),
                ) {
                  BadgedBox(
                    badge = {
                      if (state.totalUnreadMessagesAndConversationsCount > 0) {
                        Badge(modifier = Modifier.testTag("coach_unread_msg_badge")) {
                          Text(state.totalUnreadMessagesAndConversationsCount.toString())
                        }
                      }
                    },
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.MarkEmailUnread,
                      contentDescription = strings.inboxTitle,
                    )
                  }
                }
                StatusBadge(
                  text = strings.coachRoleBadge,
                  textColor = MaterialTheme.colorScheme.secondary,
                  backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                  modifier = Modifier.testTag("shell_role_badge"),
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
              tabs.forEach { (dest, label, icon) ->
                NavigationBarItem(
                  selected = state.coachDestination == dest,
                  onClick = { onSelectDestination(dest) },
                  icon = { Icon(imageVector = icon, contentDescription = label) },
                  label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                  colors = itemColors,
                  modifier = Modifier.testTag("coach_tab_${dest.name}"),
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
            railTabs.forEach { (dest, label, icon) ->
              NavigationRailItem(
                selected = state.coachDestination == dest,
                onClick = { onSelectDestination(dest) },
                icon = { Icon(imageVector = icon, contentDescription = label) },
                label = { Text(label) },
                colors = railColors,
                modifier = Modifier.testTag("coach_rail_${dest.name}"),
              )
            }
            Spacer(modifier = Modifier.weight(1f))
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
          when (state.coachDestination) {
            CoachDestination.DASHBOARD ->
              CoachDashboardScreen(
                state = state,
                strings = strings,
                onNavigate = onSelectDestination,
                onOpenStory = { onSelectStory(it) },
                onOpenPublisherStories = onSelectStoryWithQueue,
              )
            CoachDestination.COURSES ->
              CoachCoursesScreen(
                state = state,
                strings = strings,
              )
            CoachDestination.SCHEDULE ->
              CoachScheduleScreen(
                state = state,
                strings = strings,
                onSelectDay = onSelectScheduleDay,
              )
            CoachDestination.STUDENTS ->
              CoachStudentsScreen(
                state = state,
                strings = strings,
              )
            CoachDestination.ATTENDANCE ->
              CoachAttendanceScreen(
                state = state,
                strings = strings,
                onUpdateStatus = onUpdateAttendanceStatus,
                onMarkAllPresent = onMarkAllPresent,
              )
            CoachDestination.STORIES ->
              StoriesScreen(
                state = state,
                strings = strings,
                onSelectStory = onSelectStory,
                onSelectStoryWithQueue = onSelectStoryWithQueue,
                onSaveStory = onSaveStory,
                onDeleteStory = onDeleteStory,
                onLoadStoryViewers = onLoadStoryViewers,
              )
            CoachDestination.ACHIEVEMENTS ->
              AchievementsScreen(
                state = state,
                strings = strings,
              )
            CoachDestination.MESSAGES ->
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
            CoachDestination.PROFILE ->
              CoachProfileScreen(
                state = state,
                strings = strings,
                onSelectLanguage = onSelectLanguage,
                onSelectTheme = onSelectTheme,
                onLogout = onLogout,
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
