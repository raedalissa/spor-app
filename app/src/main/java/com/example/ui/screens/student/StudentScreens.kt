package com.example.ui.screens.student

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.RegistrationDateCalculator
import com.example.localization.AppStrings
import com.example.model.AcademyStory
import com.example.model.AcademyWeekdayOrder
import com.example.model.AppLanguage
import com.example.model.MessageStatus
import com.example.model.StudentListItem
import com.example.model.StudentProfileEditRequest
import com.example.model.StudentTab
import com.example.model.ThemePreference
import com.example.model.TimeFormatUtils
import com.example.ui.components.AcademyLogoAvatar
import com.example.ui.components.RecipientMessageDetailDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.screens.manager.InstagramStoriesStrip
import com.example.ui.screens.manager.subscriptionStatusVisuals
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.runtime.rememberCoroutineScope
import com.example.ui.components.AthleticProfileBottomPdfBar
import com.example.ui.components.AthleticProfileCurvedHeader
import com.example.ui.components.AthleticProfileHeroSection
import com.example.ui.components.AthleticProfileKpiRow
import com.example.ui.components.AthleticProfileSectionRowCard
import com.example.ui.components.AthleticProfileSummaryCard
import com.example.ui.components.ProfileKpiStat
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentContainer
import com.example.ui.theme.SubscriptionElapsedBlue
import com.example.ui.viewmodel.AcademyUiState
import kotlinx.coroutines.launch

@Composable
fun StudentHomeScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onNavigateTab: (StudentTab) -> Unit,
  onOpenStory: (AcademyStory) -> Unit,
  modifier: Modifier = Modifier,
  onOpenPublisherStories: ((AcademyStory, List<AcademyStory>) -> Unit)? = null,
) {
  val student = state.activeStudentProfile
  val nextSession = state.schedule.firstOrNull { it.isActiveStudentEnrolled }
  val todayIso = remember { RegistrationDateCalculator.todayIso() }
  val nowEpochMs = remember(state.stories) { System.currentTimeMillis() }
  val visibleStories =
    remember(state.stories, state.activeCenterId, todayIso, nowEpochMs) {
      state.stories
        .asSequence()
        .filter { state.activeCenterId.isBlank() || it.centerId == state.activeCenterId }
        .filter { it.isPubliclyVisible(todayIso, nowEpochMs) }
        .distinctBy { it.id }
        .toList()
    }
  val visibleAchievements =
    remember(state.achievements) { state.achievements.filter { it.isPubliclyVisible } }
  if (student == null) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Text(text = strings.noMatchingStudents, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    return
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Student Greeting & Active Membership Card
    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Box(modifier = Modifier.fillMaxWidth()) {
          Image(
            painter = painterResource(id = R.drawable.img_hero_gym_1796346403162),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.2f,
            modifier = Modifier.matchParentSize(),
          )
          Box(
            modifier =
              Modifier.matchParentSize()
                .background(
                  Brush.verticalGradient(
                    listOf(
                      MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                      MaterialTheme.colorScheme.primary.copy(alpha = 0.96f),
                    ),
                  ),
                ),
          )
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                AcademyLogoAvatar(profile = state.profile, size = 44.dp)
                Column {
                  Text(
                    text = "${strings.studentGreeting} ${student.name.get(state.language)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                  )
                  val coursesSummary =
                    if (student.courses.size > 1) {
                      student.courses.joinToString(" • ") { it.title.get(state.language) }
                    } else {
                      student.enrolledCourseTitle.get(state.language)
                    }
                  Text(
                    text = "${student.beltOrLevel.get(state.language)} • $coursesSummary",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              val pillVisuals = subscriptionStatusVisuals(student.subscriptionStatus, strings)
              StatusBadge(
                text =
                  if (student.subscriptionStatus == com.example.model.SubscriptionStatus.ACTIVE) {
                    strings.membershipActivePill
                  } else {
                    pillVisuals.label
                  },
                textColor = pillVisuals.foreground,
                backgroundColor = pillVisuals.background,
              )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = strings.membershipCardTitle,
                  style = MaterialTheme.typography.labelMedium,
                  color = Color.White.copy(alpha = 0.85f),
                )
                Text(
                  text = "${student.daysRemaining} ${strings.daysLeftSuffix}",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.secondaryContainer,
                )
              }
              val remainingRatio = calculateSubscriptionRemainingRatio(student)
              LinearProgressIndicator(
                progress = { remainingRatio },
                modifier =
                  Modifier.fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .testTag("student_subscription_progress_bar"),
                color = GoldPrimary,
                trackColor = SubscriptionElapsedBlue,
                strokeCap = StrokeCap.Butt,
                gapSize = 0.dp,
                drawStopIndicator = {},
              )
            }
          }
        }
      }
    }

    // Academy Stories Circular Strip (directly below welcome card, before stats/shortcuts/schedule)
    item {
      Column(modifier = Modifier.fillMaxWidth().testTag("student_home_stories_section")) {
        SectionHeader(
          title = strings.academyStoriesSection,
          actionText = strings.viewAllAction,
          onAction = { onNavigateTab(StudentTab.STORIES) },
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (visibleStories.isEmpty() && !state.canCreateStory) {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth().testTag("student_home_stories_empty"),
          ) {
            Text(
              text = strings.noActiveStoriesMessage,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(14.dp),
            )
          }
        } else {
          InstagramStoriesStrip(
            stories = visibleStories,
            viewedStoryIds = state.viewedStoryIds,
            language = state.language,
            strings = strings,
            centerId = state.activeCenterId,
            showAddStoryCircle = state.canCreateStory,
            currentUserId =
              state.activeUser?.userId?.takeIf { it.isNotBlank() }
                ?: state.activeUserId.takeIf { it.isNotBlank() }
                ?: state.activeStudentProfile?.id.orEmpty(),
            currentUserDisplayName = state.activeStudentProfile?.name?.get(state.language).orEmpty(),
            currentUserPhotoUri = state.activeStudentProfile?.student?.photoUri,
            onAddStoryClick = { onNavigateTab(StudentTab.STORIES) },
            onStoryClick = onOpenStory,
            onPublisherClick = { group ->
              val firstStory = group.stories.firstOrNull() ?: return@InstagramStoriesStrip
              if (onOpenPublisherStories != null) {
                onOpenPublisherStories(firstStory, group.stories)
              } else {
                onOpenStory(firstStory)
              }
            },
          )
        }
      }
    }

    // Compact single-row shortcuts directly below Stories
    item {
      Row(
        modifier = Modifier.fillMaxWidth().testTag("student_home_shortcuts_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CompactHomeShortcutPill(
          label = strings.studentTabDiscoverCourses,
          icon = Icons.Rounded.FitnessCenter,
          badgeCount = 0,
          onClick = { onNavigateTab(StudentTab.DISCOVER_COURSES) },
          modifier = Modifier.weight(1f).testTag("home_discover_courses_btn"),
        )
        CompactHomeShortcutPill(
          label = strings.studentTabMyRequests,
          icon = Icons.Rounded.AssignmentTurnedIn,
          badgeCount = state.unreadEnrollmentNotificationCount,
          onClick = { onNavigateTab(StudentTab.MY_REQUESTS) },
          modifier = Modifier.weight(1f).testTag("home_my_requests_btn"),
        )
        CompactHomeShortcutPill(
          label = strings.inboxTitle,
          icon = Icons.Rounded.MarkEmailUnread,
          badgeCount = state.totalUnreadMessagesAndConversationsCount,
          onClick = { onNavigateTab(StudentTab.MESSAGES) },
          modifier = Modifier.weight(1f).testTag("home_messages_btn"),
        )
      }
    }

    // Next Training Session Highlight
    if (nextSession != null) {
      item {
        SectionHeader(
          title = strings.nextTrainingTitle,
          actionText = strings.studentTabSchedule,
          onAction = { onNavigateTab(StudentTab.SCHEDULE) },
        )
        Spacer(modifier = Modifier.height(8.dp))
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth().clickable { onNavigateTab(StudentTab.SCHEDULE) },
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier =
                Modifier.size(48.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(MaterialTheme.colorScheme.secondaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.FitnessCenter,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
              )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text(
                text = nextSession.courseTitle.get(state.language),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "${nextSession.coachName.get(state.language)} • ${nextSession.hall.get(state.language)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            StatusBadge(
              text =
                TimeFormatUtils.formatRawTimeRange(
                  rawRange = nextSession.timeRange,
                  format = state.timeDisplayFormat,
                  language = state.language,
                ),
              textColor = MaterialTheme.colorScheme.primary,
              backgroundColor = MaterialTheme.colorScheme.primaryContainer,
            )
          }
        }
      }
    }

    // Monthly Attendance Summary Pill
    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier =
                Modifier.size(40.dp).clip(CircleShape).background(StatusPresentContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = StatusPresent,
              )
            }
            Text(
              text = strings.myAttendanceSummary,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
          }
          Text(
            text = "${student.attendanceRate}%",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = StatusPresent,
          )
        }
      }
    }

    // Academy Achievements Highlight
    item {
      Column(modifier = Modifier.fillMaxWidth().testTag("student_home_achievements_section")) {
        SectionHeader(
          title = strings.academyAchievementsTitle,
          actionText = strings.viewAllAction,
          onAction = { onNavigateTab(StudentTab.ACHIEVEMENTS) },
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (visibleAchievements.isEmpty()) {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = strings.noPublishedAchievementsMessage,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(14.dp),
            )
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            visibleAchievements.take(2).forEach { ach ->
              StudentAchievementCard(
                centerId = ach.centerId,
                imageUri = ach.imageUri,
                fallbackLabel = strings.achievementImageMissingFallback,
                title = ach.title.get(state.language),
                subtitle = "${ach.recipient.get(state.language)} • ${ach.description.get(state.language)}",
                date = ach.dateLabel.get(state.language),
                isEarned = ach.studentId == student.id || ach.isStudentEarned,
                modifier = Modifier.clickable { onNavigateTab(StudentTab.ACHIEVEMENTS) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun StudentScheduleScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onSelectDay: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val sessions =
    state.schedule.filter { it.dayIndex == state.selectedScheduleDay && it.isActiveStudentEnrolled }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text(
        text = strings.myWeeklyScheduleTitle,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AcademyWeekdayOrder.SAT_TO_FRI_DAY_INDICES.forEach { idx ->
          val dayLabel = strings.weekdaysShort.getOrNull(idx).orEmpty()
          FilterChip(
            selected = state.selectedScheduleDay == idx,
            onClick = { onSelectDay(idx) },
            label = { Text(dayLabel) },
          )
        }
      }
    }

    if (sessions.isEmpty()) {
      item {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = strings.noSessionsForDay,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(18.dp),
          )
        }
      }
    } else {
      items(sessions, key = { it.id }) { session ->
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Schedule,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text =
                    TimeFormatUtils.formatRawTimeRange(
                      rawRange = session.timeRange,
                      format = state.timeDisplayFormat,
                      language = state.language,
                    ),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              if (session.isActiveStudentEnrolled) {
                StatusBadge(
                  text = strings.activeLabel,
                  textColor = StatusPresent,
                  backgroundColor = StatusPresentContainer,
                )
              }
            }
            Text(
              text = session.courseTitle.get(state.language),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = "${session.coachName.get(state.language)} • ${session.hall.get(state.language)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    item {
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = strings.myCoursesTitle,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    }

    val myEnrolledCourseIds =
      state.activeStudentProfile?.let { stu ->
        state.enrollments.filter { it.studentId == stu.id }.map { it.courseId }.toSet()
      } ?: emptySet()
    val displayedCourses = state.courses.filter { it.id in myEnrolledCourseIds }

    if (displayedCourses.isEmpty()) {
      item {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = strings.noEnrolledCoursesYet,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(18.dp),
          )
        }
      }
    } else {
      items(displayedCourses, key = { it.id }) { course ->
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = course.title.get(state.language),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${course.coachName.get(state.language)} • ${course.scheduleSummary.get(state.language)}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CompactHomeShortcutPill(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  badgeCount: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    modifier = modifier.minimumInteractiveComponentSize(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (badgeCount > 0) {
        Spacer(modifier = Modifier.width(4.dp))
        Badge {
          Text(
            text = badgeCount.toString(),
            style = MaterialTheme.typography.labelSmall,
          )
        }
      }
    }
  }
}

@Composable
fun StudentAchievementsScreen(
  state: AcademyUiState,
  strings: AppStrings,
  modifier: Modifier = Modifier,
) {
  val studentId = state.activeStudentProfile?.id
  val visibleAchievements =
    remember(state.achievements) { state.achievements.filter { it.isPubliclyVisible } }
  val academyWide =
    remember(visibleAchievements, studentId) {
      if (studentId == null) visibleAchievements
      else visibleAchievements.filter { it.studentId != studentId }
    }

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("student_achievements_list"),
    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.academyAchievementsTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        StatusBadge(
          text = strings.readOnlyViewBadge,
          textColor = MaterialTheme.colorScheme.secondary,
          backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
          modifier = Modifier.testTag("student_achievements_readonly_badge"),
        )
      }
    }
    if (academyWide.isEmpty()) {
      item {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = strings.noPublishedAchievementsMessage,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(18.dp),
          )
        }
      }
    } else {
      items(academyWide, key = { it.id }) { ach ->
        val subtitle =
          listOf(ach.recipient.get(state.language), ach.description.get(state.language))
            .filter { it.isNotBlank() }
            .joinToString(" • ")
        StudentAchievementCard(
          centerId = ach.centerId,
          imageUri = ach.imageUri,
          fallbackLabel = strings.achievementImageMissingFallback,
          title = ach.title.get(state.language),
          subtitle = subtitle,
          date = ach.dateLabel.get(state.language),
          isEarned = ach.isStudentEarned,
          modifier = Modifier.testTag("student_achievement_card_${ach.id}"),
        )
      }
    }
  }
}

@Composable
private fun StudentAchievementCard(
  centerId: String,
  imageUri: String?,
  fallbackLabel: String,
  title: String,
  subtitle: String,
  date: String,
  isEarned: Boolean,
  modifier: Modifier = Modifier,
) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border =
      BorderStroke(
        width = if (isEarned) 1.5.dp else 1.dp,
        color =
          if (isEarned) MaterialTheme.colorScheme.secondary
          else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
      ),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      if (!imageUri.isNullOrBlank()) {
        com.example.ui.screens.manager.AchievementImagePreview(
          centerId = centerId,
          storedPath = imageUri,
          contentDescription = title,
          fallbackLabel = fallbackLabel,
          modifier = Modifier.fillMaxWidth().height(150.dp).clip(MaterialTheme.shapes.medium),
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
      Box(
        modifier =
          Modifier.size(44.dp)
            .clip(CircleShape)
            .background(
              if (isEarned) MaterialTheme.colorScheme.secondaryContainer
              else MaterialTheme.colorScheme.surfaceVariant,
            ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (isEarned) Icons.Rounded.EmojiEvents else Icons.Rounded.MilitaryTech,
          contentDescription = title,
          tint =
            if (isEarned) MaterialTheme.colorScheme.secondary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (isEarned) {
        Icon(
          imageVector = Icons.Rounded.Verified,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.size(20.dp),
        )
      } else {
        Text(
          text = date,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentProfileMessagesScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onSelectLanguage: (AppLanguage) -> Unit,
  onSelectTheme: (ThemePreference) -> Unit,
  onLogout: () -> Unit,
  modifier: Modifier = Modifier,
  onMarkMessageRead: (String) -> Unit = {},
  onSubmitProfileEditRequest: (suspend (StudentProfileEditRequest) -> Result<StudentProfileEditRequest>)? = null,
) {
  val activeStudent = state.activeStudentProfile
  val studentId = activeStudent?.id
  val myAchievements =
    remember(state.achievements, studentId) {
      if (studentId == null) emptyList()
      else state.achievements.filter { it.isPubliclyVisible && it.studentId == studentId }
    }
  var languageMenuExpanded by remember { mutableStateOf(false) }
  var themeMenuExpanded by remember { mutableStateOf(false) }
  val currentLanguageLabel =
    if (state.language == AppLanguage.AR) "العربية (RTL)" else "Türkçe (LTR)"
  val currentThemeLabel =
    when (state.themePreference) {
      ThemePreference.BLACK_GOLD -> strings.themeBlackGold
      ThemePreference.SYSTEM -> strings.themeSystem
      ThemePreference.LIGHT -> strings.themeLight
      ThemePreference.DARK -> strings.themeDark
    }

  val isAr = state.language == AppLanguage.AR
  var bioExpanded by remember { mutableStateOf(false) }
  var expandedSection by remember { mutableStateOf<String?>("personal") }
  val listState = rememberLazyListState()
  val scrollScope = rememberCoroutineScope()
  val issueDateIso = remember { RegistrationDateCalculator.todayIso() }
  val hasAttendanceData =
    remember(state.attendance, state.academyAttendanceLogs, studentId, activeStudent) {
      activeStudent != null &&
        (state.attendance.any { it.studentId == studentId } ||
          state.academyAttendanceLogs.any { it.studentId == studentId } ||
          activeStudent.attendanceRate > 0)
    }
  val myRequestsCount =
    remember(state.studentEditRequests, studentId) {
      if (studentId == null) 0 else state.studentEditRequests.count { it.studentId == studentId }
    }

  Column(modifier = modifier.fillMaxSize()) {
    LazyColumn(
      state = listState,
      modifier = Modifier.weight(1f).fillMaxWidth().testTag("student_profile_list"),
      contentPadding = PaddingValues(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        AthleticProfileCurvedHeader(
          title = if (isAr) "ملف الطالب" else "Öğrenci Profili",
          navigationIcon = Icons.Rounded.PictureAsPdf,
          navigationContentDescription = strings.generatePdfAction,
          onNavigationClick = {
            expandedSection = "pdf"
            scrollScope.launch { listState.animateScrollToItem(if (activeStudent != null) 5 else 1) }
          },
        )
      }

      if (activeStudent != null) {
        val stu = activeStudent.student
        item {
          val statusVisuals = subscriptionStatusVisuals(activeStudent.subscriptionStatus, strings)
          Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            AthleticProfileHeroSection(
              name = stu.name.get(state.language),
              subtitle = stu.beltOrLevel.get(state.language),
              secondaryIdText = stu.studentId,
              statusText = statusVisuals.label,
              statusColor = statusVisuals.foreground,
              statusBackground = statusVisuals.background,
              photoUri = stu.photoUri,
              isReadOnly = true,
              readOnlyBadgeText = strings.readOnlyViewBadge,
              readOnlyBadgeTestTag = "student_account_readonly_badge",
              readOnlyNotice = strings.studentReadOnlyNotice,
            )
          }
        }

        val kpiItems =
          buildList {
            if (hasAttendanceData) {
              add(
                ProfileKpiStat(
                  icon = Icons.Rounded.AssignmentTurnedIn,
                  value = "${activeStudent.attendanceRate}%",
                  label = strings.attendanceRateLabel,
                  accentColor = GoldPrimary,
                ),
              )
            }
            if (activeStudent.courses.isNotEmpty()) {
              add(
                ProfileKpiStat(
                  icon = Icons.Rounded.FitnessCenter,
                  value = activeStudent.courses.size.toString(),
                  label = strings.coursesTitle,
                  accentColor = GoldPrimary,
                ),
              )
            }
            if (activeStudent.groups.isNotEmpty()) {
              add(
                ProfileKpiStat(
                  icon = Icons.Rounded.Groups,
                  value = activeStudent.groups.size.toString(),
                  label = strings.groupLabel,
                  accentColor = GoldPrimary,
                ),
              )
            }
            if (myAchievements.isNotEmpty()) {
              add(
                ProfileKpiStat(
                  icon = Icons.Rounded.EmojiEvents,
                  value = myAchievements.size.toString(),
                  label = strings.myEarnedBadgesTitle,
                  accentColor = GoldPrimary,
                ),
              )
            }
          }
        if (kpiItems.isNotEmpty()) {
          item {
            AthleticProfileKpiRow(
              items = kpiItems,
              modifier = Modifier.padding(horizontal = 16.dp),
            )
          }
        }

        val summaryBody = stu.athleticGoalsNotes.trim().ifBlank { stu.priorSportsExperience.trim() }
        if (summaryBody.isNotBlank()) {
          item {
            AthleticProfileSummaryCard(
              title = if (isAr) "نبذة مختصرة" else "Özet Bilgi",
              body = summaryBody,
              expanded = bioExpanded,
              expandLabel = if (isAr) "عرض التفاصيل" else "Detayları Gör",
              collapseLabel = if (isAr) "إخفاء التفاصيل" else "Detayları Gizle",
              onToggleExpand = { bioExpanded = !bioExpanded },
              modifier = Modifier.padding(horizontal = 16.dp),
            )
          }
        }

        item {
          AthleticProfileSectionRowCard(
            icon = Icons.Rounded.Person,
            title = if (isAr) "البيانات الشخصية وطلبات التعديل" else "Kişisel Bilgiler ve Talepler",
            subtitle = if (isAr) "عرض البيانات وطلب تعديل عبر المدير" else "Bilgileri gör ve düzenleme talep et",
            countBadgeText = if (myRequestsCount > 0) "$myRequestsCount" else null,
            expanded = expandedSection == "personal",
            onToggleOrClick = { expandedSection = if (expandedSection == "personal") null else "personal" },
            modifier = Modifier.padding(horizontal = 16.dp),
          ) {
            StudentPersonalAndEditRequestSection(
              studentItem = activeStudent,
              state = state,
              strings = strings,
              onSubmitProfileEditRequest = onSubmitProfileEditRequest,
              showCompactHeader = false,
            )
          }
        }

        item {
          Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            StudentAcademicAndFinanceOverviewSections(
              studentItem = activeStudent,
              state = state,
              strings = strings,
              expandedSection = expandedSection,
              onToggleSection = { key ->
                expandedSection = if (expandedSection == key) null else key
              },
            )
          }
        }
      }

      // Student Personal Achievements ("إنجازاتي") placed inside Account page
      item {
        AthleticProfileSectionRowCard(
          icon = Icons.Rounded.EmojiEvents,
          title = strings.myEarnedBadgesTitle,
          subtitle = if (isAr) "الشارات والإنجازات الرياضية" else "Rozetler ve sportif başarılar",
          countBadgeText = if (myAchievements.isNotEmpty()) "${myAchievements.size}" else null,
          expanded = expandedSection == "achievements",
          onToggleOrClick = {
            expandedSection = if (expandedSection == "achievements") null else "achievements"
          },
          modifier = Modifier.padding(horizontal = 16.dp).testTag("student_profile_my_achievements_section"),
        ) {
          if (myAchievements.isEmpty()) {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = strings.noEarnedAchievementsYet,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
              )
            }
          } else {
            myAchievements.forEach { ach ->
              StudentAchievementCard(
                centerId = ach.centerId,
                imageUri = ach.imageUri,
                fallbackLabel = strings.achievementImageMissingFallback,
                title = ach.title.get(state.language),
                subtitle = ach.description.get(state.language),
                date = ach.dateLabel.get(state.language),
                isEarned = true,
                modifier = Modifier.testTag("student_achievement_card_${ach.id}"),
              )
            }
          }
        }
      }

      // Account Preferences with Dropdowns matching main Settings screen
      item {
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = strings.accountSettingsTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )

          // Language Dropdown
          ExposedDropdownMenuBox(
            expanded = languageMenuExpanded,
            onExpandedChange = { languageMenuExpanded = !languageMenuExpanded },
            modifier = Modifier.fillMaxWidth(),
          ) {
            OutlinedTextField(
              value = currentLanguageLabel,
              onValueChange = {},
              readOnly = true,
              label = { Text(strings.languageAndDirectionSection) },
              trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = languageMenuExpanded)
              },
              singleLine = true,
              modifier =
                Modifier.fillMaxWidth()
                  .menuAnchor()
                  .testTag("student_language_dropdown"),
            )
            ExposedDropdownMenu(
              expanded = languageMenuExpanded,
              onDismissRequest = { languageMenuExpanded = false },
            ) {
              DropdownMenuItem(
                text = { Text("العربية (RTL)") },
                onClick = {
                  onSelectLanguage(AppLanguage.AR)
                  languageMenuExpanded = false
                },
                modifier = Modifier.testTag("student_lang_ar"),
              )
              DropdownMenuItem(
                text = { Text("Türkçe (LTR)") },
                onClick = {
                  onSelectLanguage(AppLanguage.TR)
                  languageMenuExpanded = false
                },
                modifier = Modifier.testTag("student_lang_tr"),
              )
            }
          }

          // Theme Dropdown
          ExposedDropdownMenuBox(
            expanded = themeMenuExpanded,
            onExpandedChange = { themeMenuExpanded = !themeMenuExpanded },
            modifier = Modifier.fillMaxWidth(),
          ) {
            OutlinedTextField(
              value = currentThemeLabel,
              onValueChange = {},
              readOnly = true,
              label = { Text(strings.appearanceSection) },
              trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = themeMenuExpanded)
              },
              singleLine = true,
              modifier =
                Modifier.fillMaxWidth()
                  .menuAnchor()
                  .testTag("student_theme_dropdown"),
            )
            ExposedDropdownMenu(
              expanded = themeMenuExpanded,
              onDismissRequest = { themeMenuExpanded = false },
            ) {
              listOf(
                Triple(ThemePreference.BLACK_GOLD, strings.themeBlackGold, "student_theme_black_gold"),
                Triple(ThemePreference.SYSTEM, strings.themeSystem, "student_theme_system"),
                Triple(ThemePreference.LIGHT, strings.themeLight, "student_theme_light"),
                Triple(ThemePreference.DARK, strings.themeDark, "student_theme_dark"),
              ).forEach { (pref, label, tag) ->
                DropdownMenuItem(
                  text = { Text(label) },
                  onClick = {
                    onSelectTheme(pref)
                    themeMenuExpanded = false
                  },
                  modifier = Modifier.testTag(tag),
                )
              }
            }
          }

          Button(
            onClick = onLogout,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth().testTag("logout_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Logout,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.logoutLabel, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
    }
    if (activeStudent != null) {
      AthleticProfileBottomPdfBar(
        issueDateIso = issueDateIso,
        issueDateLabel = if (isAr) "تاريخ الإصدار" else "Tarih",
        exportLabel = if (isAr) "تصدير تقرير PDF" else "PDF Rapor",
        onExportClick = {
          expandedSection = "pdf"
          scrollScope.launch { listState.animateScrollToItem(4) }
        },
        testTag = "student_profile_bottom_pdf_bar",
      )
    }
  }
}

internal fun calculateSubscriptionRemainingRatio(student: StudentListItem): Float {
  val remainingDays = student.daysRemaining.coerceAtLeast(0)
  if (remainingDays == 0) return 0f
  val sub = student.latestSubscription
  val isoDays =
    if (sub != null && sub.startDateIso.isNotBlank() && sub.endDateIso.isNotBlank()) {
      RegistrationDateCalculator.calculateDaysBetween(sub.startDateIso, sub.endDateIso)
    } else {
      0
    }
  val epochDays =
    if (sub != null && sub.endDateEpochMs > sub.startDateEpochMs) {
      ((sub.endDateEpochMs - sub.startDateEpochMs) / 86_400_000L).toInt()
    } else {
      0
    }
  val planDays = (sub?.durationMonths?.coerceAtLeast(1) ?: 1) * 30
  val totalDays =
    maxOf(
      isoDays.takeIf { it > 0 } ?: epochDays.takeIf { it > 0 } ?: planDays,
      remainingDays,
      1,
    )
  val ratio = remainingDays.toFloat() / totalDays.toFloat()
  return if (ratio.isNaN()) 0f else ratio.coerceIn(0f, 1f)
}
