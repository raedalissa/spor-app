package com.example.ui.screens.coach

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.RegistrationDateCalculator
import com.example.localization.AppStrings
import com.example.model.AcademyStory
import com.example.model.AcademyWeekdayOrder
import com.example.model.AppLanguage
import com.example.model.AttendanceStatus
import com.example.model.CoachDestination
import com.example.model.CourseDiscipline
import com.example.model.CourseListItem
import com.example.model.ThemePreference
import com.example.model.TimeFormatUtils
import com.example.model.UserRole
import com.example.ui.components.CoachAvatarBadge
import com.example.ui.components.CoachCvProfileSectionCard
import com.example.ui.components.CoachDocumentsSectionCard
import com.example.ui.components.CoachEvaluationsAndHistoryCard
import com.example.ui.components.CoachReportsGeneratorCard
import com.example.ui.components.CourseDetailsModal
import com.example.ui.components.enrolledStudentsForCourse
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatMoney
import com.example.ui.screens.manager.InstagramStoriesStrip
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentContainer
import com.example.ui.theme.StatusLate
import com.example.ui.theme.StatusLateContainer
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.School
import androidx.compose.runtime.rememberCoroutineScope
import com.example.model.CoachAccountStatus
import com.example.ui.components.AthleticProfileBottomPdfBar
import com.example.ui.components.AthleticProfileCurvedHeader
import com.example.ui.components.AthleticProfileHeroSection
import com.example.ui.components.AthleticProfileKpiRow
import com.example.ui.components.AthleticProfileSectionRowCard
import com.example.ui.components.AthleticProfileSummaryCard
import com.example.ui.components.ProfileKpiStat
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.StatusExpiring
import com.example.ui.theme.StatusExpiringContainer
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentContainer
import com.example.ui.viewmodel.AcademyUiState
import kotlinx.coroutines.launch

@Composable
fun CoachDashboardScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onNavigate: (CoachDestination) -> Unit,
  modifier: Modifier = Modifier,
  onOpenStory: (AcademyStory) -> Unit = {},
  onOpenPublisherStories: ((AcademyStory, List<AcademyStory>) -> Unit)? = null,
) {
  val coach = state.activeCoachProfile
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
  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("coach_dashboard_list"),
    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          CoachAvatarBadge(coach = coach, size = 58.dp)
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = coach?.name?.get(state.language) ?: strings.coachDashboardGreeting,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
              text = strings.coachDashboardSubtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
            )
          }
        }
      }
    }

    // Academy Stories Circular Strip (directly below welcome card, before stats & schedule)
    item {
      Column(modifier = Modifier.fillMaxWidth().testTag("coach_dashboard_stories_section")) {
        SectionHeader(
          title = strings.academyStoriesSection,
          actionText = strings.viewAllAction,
          onAction = { onNavigate(CoachDestination.STORIES) },
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (visibleStories.isEmpty() && !state.canCreateStory) {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth().testTag("coach_dashboard_stories_empty"),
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
                ?: coach?.coachId.orEmpty(),
            currentUserDisplayName = coach?.name?.get(state.language).orEmpty(),
            currentUserPhotoUri = coach?.photoUri,
            onAddStoryClick = { onNavigate(CoachDestination.STORIES) },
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

    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        KpiMetricCard(
          title = strings.coachNavCourses,
          value = state.courses.size.toString(),
          icon = Icons.Rounded.FitnessCenter,
          accentColor = MaterialTheme.colorScheme.primary,
          containerColor = MaterialTheme.colorScheme.primaryContainer,
          onClick = { onNavigate(CoachDestination.COURSES) },
          modifier = Modifier.weight(1f),
        )
        KpiMetricCard(
          title = strings.coachNavStudents,
          value = state.students.size.toString(),
          icon = Icons.Rounded.Groups,
          accentColor = StatusPresent,
          containerColor = StatusPresentContainer,
          onClick = { onNavigate(CoachDestination.STUDENTS) },
          modifier = Modifier.weight(1f),
        )
      }
    }

    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        KpiMetricCard(
          title = strings.coachNavSchedule,
          value = state.schedule.size.toString(),
          icon = Icons.Rounded.CalendarMonth,
          accentColor = MaterialTheme.colorScheme.secondary,
          containerColor = MaterialTheme.colorScheme.secondaryContainer,
          onClick = { onNavigate(CoachDestination.SCHEDULE) },
          modifier = Modifier.weight(1f),
        )
        KpiMetricCard(
          title = strings.kpiPresentToday,
          value = state.attendance.count { it.status == AttendanceStatus.PRESENT }.toString(),
          icon = Icons.Rounded.CheckCircle,
          accentColor = StatusPresent,
          containerColor = StatusPresentContainer,
          onClick = { onNavigate(CoachDestination.ATTENDANCE) },
          modifier = Modifier.weight(1f),
        )
      }
    }

    item {
      SectionHeader(
        title = strings.todayClassesTitle,
        actionText = strings.coachNavSchedule,
        onAction = { onNavigate(CoachDestination.SCHEDULE) },
      )
      Spacer(modifier = Modifier.height(6.dp))
      val distinctSessions =
        remember(state.schedule, state.language) {
          state.schedule
            .distinctBy { "${it.courseTitle.get(state.language)}|${it.dayIndex}|${it.timeRange}|${it.hall.get(state.language)}" }
            .take(4)
        }
      if (distinctSessions.isEmpty()) {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = strings.noSessionsForDay,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp),
          )
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          distinctSessions.forEach { session ->
            val dayLabel = strings.weekdaysShort.getOrNull(session.dayIndex).orEmpty()
            val detailLine =
              listOf(dayLabel, session.hall.get(state.language))
                .filter { it.isNotBlank() }
                .joinToString(" • ")
            Card(
              shape = MaterialTheme.shapes.medium,
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
              modifier = Modifier.fillMaxWidth().clickable { onNavigate(CoachDestination.SCHEDULE) },
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = session.courseTitle.get(state.language),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = detailLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                StatusBadge(
                  text =
                    TimeFormatUtils.formatRawTimeRange(
                      rawRange = session.timeRange,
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
      }
    }

    item {
      Column(modifier = Modifier.fillMaxWidth().testTag("coach_dashboard_achievements_section")) {
        SectionHeader(
          title = strings.academyAchievementsTitle,
          actionText = strings.viewAllAction,
          onAction = { onNavigate(CoachDestination.ACHIEVEMENTS) },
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
            visibleAchievements.take(3).forEach { ach ->
              Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                modifier =
                  Modifier.fillMaxWidth()
                    .clickable { onNavigate(CoachDestination.ACHIEVEMENTS) }
                    .testTag("coach_dashboard_achievement_card_${ach.id}"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector =
                      if (ach.isStudentEarned) Icons.Rounded.EmojiEvents
                      else Icons.Rounded.MilitaryTech,
                    contentDescription = ach.title.get(state.language),
                    tint = MaterialTheme.colorScheme.secondary,
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = ach.title.get(state.language),
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = ach.recipient.get(state.language),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.primary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  StatusBadge(
                    text = ach.dateLabel.get(state.language),
                    textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun CoachCoursesScreen(
  state: AcademyUiState,
  strings: AppStrings,
  modifier: Modifier = Modifier,
) {
  var selectedCourse by remember { mutableStateOf<CourseListItem?>(null) }

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("coach_courses_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (state.courses.isEmpty()) {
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
      items(state.courses, key = { it.id }) { item ->
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
          modifier =
            Modifier.fillMaxWidth()
              .clickable { selectedCourse = item }
              .testTag("coach_course_card_${item.id}"),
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
              Text(
                text = item.title.get(state.language),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
              )
              StatusBadge(
                text = "${item.activeEnrolledCount} ${strings.enrolledOfCapacity} ${item.capacity}",
                textColor = MaterialTheme.colorScheme.primary,
                backgroundColor = MaterialTheme.colorScheme.primaryContainer,
              )
            }
            Text(
              text = "${item.level.get(state.language)} • ${item.scheduleSummary.get(state.language)}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }

  selectedCourse?.let { item ->
    CourseDetailsModal(
      courseItem = item,
      coaches = state.coaches,
      groups = state.groups,
      assignmentHistory = emptyList(),
      language = state.language,
      currencySymbol = state.profile.currencySymbol,
      strings = strings,
      showPrice = false,
      canEditCourse = false,
      canViewCoachProfile = false,
      onDismiss = { selectedCourse = null },
      weeklySlots = state.weeklyScheduleSlots,
      timeDisplayFormat = state.timeDisplayFormat,
      enrolledStudents =
        enrolledStudentsForCourse(
          course = item.course,
          students = state.students,
          activeCenterId = state.activeCenterId,
        ),
      showEnrolledStudents = true,
      onOpenStudentProfile = null,
    )
  }
}

@Composable
fun CoachScheduleScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onSelectDay: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val daySessions =
    remember(state.schedule, state.selectedScheduleDay) {
      state.schedule.filter { it.dayIndex == state.selectedScheduleDay }
    }

  Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp)) {
    Spacer(modifier = Modifier.height(12.dp))
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      AcademyWeekdayOrder.SAT_TO_FRI_DAY_INDICES.forEach { index ->
        val label = strings.weekdaysShort.getOrNull(index).orEmpty()
        FilterChip(
          selected = state.selectedScheduleDay == index,
          onClick = { onSelectDay(index) },
          label = { Text(label, fontWeight = FontWeight.SemiBold) },
        )
      }
    }
    Spacer(modifier = Modifier.height(12.dp))
    if (daySessions.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
          text = strings.noSessionsForDay,
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(daySessions, key = { it.id }) { session ->
          Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                StatusBadge(
                  text = "${strings.spotsLabel}: ${session.spotsLabel}",
                  textColor = MaterialTheme.colorScheme.tertiary,
                  backgroundColor = MaterialTheme.colorScheme.tertiaryContainer,
                )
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
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = session.hall.get(state.language),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun CoachStudentsScreen(
  state: AcademyUiState,
  strings: AppStrings,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("coach_students_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = strings.coachRestrictedPrivacyNotice,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.padding(12.dp),
        )
      }
    }

    if (state.students.isEmpty()) {
      item {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = strings.noMatchingStudents,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(18.dp),
          )
        }
      }
    } else {
      items(state.students, key = { it.id }) { item ->
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth().testTag("coach_student_card_${item.id}"),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = item.name.get(state.language),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
              )
              StatusBadge(
                text = "${item.attendanceRate}%",
                textColor = StatusPresent,
                backgroundColor = StatusPresentContainer,
              )
            }
            Text(
              text =
                "${item.beltOrLevel.get(state.language)} • ${
                  item.courses.joinToString(", ") { it.title.get(state.language) }
                    .ifBlank { item.enrolledCourseTitle.get(state.language) }
                }",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (item.phone.isNotBlank()) {
              Text(
                text = item.phone,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun CoachAttendanceScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onUpdateStatus: (String, AttendanceStatus) -> Unit,
  onMarkAllPresent: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("coach_attendance_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.attendanceModeCourses,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        FilledTonalButton(
          onClick = onMarkAllPresent,
          modifier = Modifier.testTag("coach_mark_all_present_btn"),
        ) {
          Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(strings.markAllPresent)
        }
      }
    }

    if (state.attendance.isEmpty()) {
      item {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = strings.noGeneralLogsFound,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(18.dp),
          )
        }
      }
    } else {
      items(state.attendance, key = { it.recordId }) { record ->
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth().testTag("coach_attendance_row_${record.recordId}"),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = record.studentNameSnapshot.get(state.language),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = record.courseTitleSnapshot.get(state.language),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(
                text = record.checkInTime,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterChip(
                selected = record.status == AttendanceStatus.PRESENT,
                onClick = { onUpdateStatus(record.studentId, AttendanceStatus.PRESENT) },
                label = { Text(strings.statusPresent) },
              )
              FilterChip(
                selected = record.status == AttendanceStatus.LATE,
                onClick = { onUpdateStatus(record.studentId, AttendanceStatus.LATE) },
                label = { Text(strings.statusLate) },
              )
              FilterChip(
                selected = record.status == AttendanceStatus.ABSENT,
                onClick = { onUpdateStatus(record.studentId, AttendanceStatus.ABSENT) },
                label = { Text(strings.statusAbsent) },
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoachProfileScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onSelectLanguage: (AppLanguage) -> Unit,
  onSelectTheme: (ThemePreference) -> Unit,
  onLogout: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val coach = state.activeCoachProfile
  val specialtyLabel =
    when (coach?.specialty ?: CourseDiscipline.KICKBOXING) {
      CourseDiscipline.KICKBOXING -> strings.disciplineKickboxing
      CourseDiscipline.BOXING -> strings.disciplineBoxing
      CourseDiscipline.KIDS -> strings.disciplineKids
      CourseDiscipline.CONDITIONING -> strings.disciplineConditioning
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
  var expandedSection by remember { mutableStateOf<String?>("courses") }
  val listState = rememberLazyListState()
  val scrollScope = rememberCoroutineScope()

  val coachStatus = coach?.status ?: CoachAccountStatus.ACTIVE
  val (statusText, statusColor, statusBg) =
    when (coachStatus) {
      CoachAccountStatus.ACTIVE -> Triple(strings.coachStatusActive, StatusPresent, StatusPresentContainer)
      CoachAccountStatus.SUSPENDED -> Triple(strings.coachStatusSuspended, StatusExpiring, StatusExpiringContainer)
      CoachAccountStatus.ARCHIVED -> Triple(strings.coachStatusArchived, StatusAbsent, StatusAbsentContainer)
    }

  val details = coach?.let { c -> state.coachProfiles.firstOrNull { it.coachId == c.coachId } }
  val ownDocs = coach?.let { c -> state.coachDocuments.filter { it.coachId == c.coachId } }.orEmpty()
  val ownCourses =
    coach?.let { c ->
      state.courses.filter { course ->
        course.course.coachId == c.coachId ||
          state.groups.any { g -> g.courseId == course.id && g.coachId == c.coachId }
      }
    }.orEmpty()
  val ownGroups =
    coach?.let { c ->
      state.groups.filter { it.coachId == c.coachId || ownCourses.any { course -> course.id == it.courseId } }
    }.orEmpty()
  val ownEvals = coach?.let { c -> state.coachEvaluations.filter { it.coachId == c.coachId } }.orEmpty()
  val ownAssignments =
    coach?.let { c ->
      state.coachAssignmentHistory.filter { it.newCoachId == c.coachId || it.previousCoachId == c.coachId }
    }.orEmpty()
  val ownStudentsCount = state.students.size
  val specSummary =
    coach?.specializations
      ?.takeIf { it.isNotEmpty() }
      ?.joinToString(" • ") { it.name.get(state.language) }
      ?: specialtyLabel
  val issueDateIso = remember { RegistrationDateCalculator.todayIso() }
  val pdfItemIndex = if (coach != null) 9 else 2

  Column(modifier = modifier.fillMaxSize()) {
    LazyColumn(
      state = listState,
      modifier = Modifier.weight(1f).fillMaxWidth().testTag("coach_profile_list"),
      contentPadding = PaddingValues(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        AthleticProfileCurvedHeader(
          title = if (isAr) "ملف المدرب" else "Antrenör Profili",
          navigationIcon = Icons.Rounded.PictureAsPdf,
          navigationContentDescription = strings.generatePdfAction,
          onNavigationClick = {
            expandedSection = "pdf"
            scrollScope.launch { listState.animateScrollToItem(pdfItemIndex) }
          },
        )
      }

      item {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
          val contactBits =
            listOfNotNull(
              coach?.phone?.takeIf { it.isNotBlank() },
              coach?.email?.takeIf { it.isNotBlank() },
            ).joinToString(" • ")

          AthleticProfileHeroSection(
            name = coach?.name?.get(state.language) ?: state.activeUser?.username.orEmpty(),
            subtitle = specSummary,
            secondaryIdText = contactBits.ifBlank { null },
            statusText = statusText,
            statusColor = statusColor,
            statusBackground = statusBg,
            photoUri = coach?.photoUri,
            isReadOnly = true,
            readOnlyBadgeText = strings.readOnlyViewBadge,
            readOnlyBadgeTestTag = "coach_profile_readonly_badge",
            readOnlyNotice = strings.coachProfileReadOnlyNotice,
          )
        }
      }

      if (coach != null) {
        val kpiItems =
          buildList {
            if (ownStudentsCount > 0 || ownCourses.isNotEmpty()) {
              add(
                ProfileKpiStat(
                  icon = Icons.Rounded.Groups,
                  value = ownStudentsCount.toString(),
                  label = strings.coachLinkedStudentsTitle,
                  accentColor = GoldPrimary,
                ),
              )
            }
            if (ownGroups.isNotEmpty()) {
              add(
                ProfileKpiStat(
                  icon = Icons.Rounded.FitnessCenter,
                  value = ownGroups.size.toString(),
                  label = strings.groupLabel,
                  accentColor = GoldPrimary,
                ),
              )
            }
            if (ownCourses.isNotEmpty()) {
              add(
                ProfileKpiStat(
                  icon = Icons.Rounded.AutoStories,
                  value = ownCourses.size.toString(),
                  label = strings.coursesTitle,
                  accentColor = GoldPrimary,
                ),
              )
            }
            if (ownDocs.isNotEmpty()) {
              add(
                ProfileKpiStat(
                  icon = Icons.Rounded.Description,
                  value = ownDocs.size.toString(),
                  label = strings.coachDocumentsTitle,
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

        val bioText = details?.bio?.trim().orEmpty()
        if (bioText.isNotBlank()) {
          item {
            AthleticProfileSummaryCard(
              title = if (isAr) "نبذة مختصرة" else "Özet Bilgi",
              body = bioText,
              expanded = bioExpanded,
              expandLabel = if (isAr) "عرض التفاصيل" else "Detayları Gör",
              collapseLabel = if (isAr) "إخفاء التفاصيل" else "Detayları Gizle",
              onToggleExpand = { bioExpanded = !bioExpanded },
              modifier = Modifier.padding(horizontal = 16.dp),
            )
          }
        }

        val cvFieldsCount =
          details?.let { d ->
            listOf(d.qualifications, d.certifications, d.completedCourses, d.experience, d.achievements, d.skills)
              .count { it.isNotBlank() }
          } ?: 0

        item {
          AthleticProfileSectionRowCard(
            icon = Icons.Rounded.School,
            title = if (isAr) "السيرة الذاتية والمؤهلات" else "Özgeçmiş ve Nitelikler",
            subtitle = if (isAr) "شهادات وخبرات احترافية" else "Sertifikalar ve mesleki deneyimler",
            countBadgeText = if (cvFieldsCount > 0) "$cvFieldsCount" else null,
            expanded = expandedSection == "cv",
            onToggleOrClick = { expandedSection = if (expandedSection == "cv") null else "cv" },
            modifier = Modifier.padding(horizontal = 16.dp),
          ) {
            CoachCvProfileSectionCard(
              coach = coach,
              details = details,
              strings = strings,
              isReadOnly = true,
            )
          }
        }

        item {
          AthleticProfileSectionRowCard(
            icon = Icons.Rounded.CalendarMonth,
            title = "${strings.coachSectionCourses} & ${strings.coachSectionStudents}",
            subtitle = if (isAr) "الدورات الحالية والمجموعات" else "Aktif kurslar ve gruplar",
            countBadgeText = if (ownCourses.isNotEmpty()) "${ownCourses.size}" else null,
            expanded = expandedSection == "courses",
            onToggleOrClick = { expandedSection = if (expandedSection == "courses") null else "courses" },
            modifier = Modifier.padding(horizontal = 16.dp).testTag("coach_own_courses_students_card"),
          ) {
            Text(
              text = "${strings.coursesTitle}: ${ownCourses.size} • ${strings.groupLabel}: ${ownGroups.size} • ${strings.coachLinkedStudentsTitle}: $ownStudentsCount",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
            )
            if (ownCourses.isEmpty()) {
              Text(
                text = if (isAr) "لا توجد دورات مسندة حالياً" else "Henüz atanmış kurs yok",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              ownCourses.forEach { c ->
                Text(
                  text = "• ${c.title.get(state.language)} (${c.activeEnrolledCount}/${c.capacity})",
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          }
        }

        item {
          AthleticProfileSectionRowCard(
            icon = Icons.Rounded.FolderOpen,
            title = strings.coachDocumentsTitle,
            subtitle = if (isAr) "الشهادات والوثائق الرسمية" else "Resmi belgeler ve sertifikalar",
            countBadgeText = if (ownDocs.isNotEmpty()) "${ownDocs.size}" else null,
            expanded = expandedSection == "docs",
            onToggleOrClick = { expandedSection = if (expandedSection == "docs") null else "docs" },
            modifier = Modifier.padding(horizontal = 16.dp),
          ) {
            CoachDocumentsSectionCard(
              coach = coach,
              centerId = state.activeCenterId,
              documents = ownDocs,
              strings = strings,
              isReadOnly = true,
            )
          }
        }

        item {
          val activityCount = ownEvals.size + ownAssignments.size
          AthleticProfileSectionRowCard(
            icon = Icons.Rounded.History,
            title = if (isAr) "سجل النشاط والتقييمات" else "Etkinlik ve Değerlendirmeler",
            subtitle = if (isAr) "الأنشطة والتقارير" else "Etkinlikler ve geçmiş",
            countBadgeText = if (activityCount > 0) "$activityCount" else null,
            expanded = expandedSection == "activity",
            onToggleOrClick = { expandedSection = if (expandedSection == "activity") null else "activity" },
            modifier = Modifier.padding(horizontal = 16.dp),
          ) {
            CoachEvaluationsAndHistoryCard(
              coachId = coach.coachId,
              evaluations = ownEvals,
              assignmentHistory = ownAssignments,
              auditLogs = emptyList(),
              isReadOnly = true,
              strings = strings,
            )
          }
        }

        item {
          val ownFinance = state.coachOwnFinance
          val cur = state.profile.currencySymbol
          AthleticProfileSectionRowCard(
            icon = Icons.Rounded.AccountBalanceWallet,
            title = strings.coachSectionFinance,
            subtitle = if (isAr) "المدفوعات والمستحقات" else "Ödemeler ve hakedişler",
            expanded = expandedSection == "finance",
            onToggleOrClick = { expandedSection = if (expandedSection == "finance") null else "finance" },
            modifier = Modifier.padding(horizontal = 16.dp).testTag("coach_own_finance_card"),
          ) {
            if (ownFinance == null || !ownFinance.allowCoachViewFinance) {
              Text(
                text = strings.financeHiddenByManagerNotice,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              Text(
                text =
                  "${strings.netPayableLabel}: ${formatMoney(ownFinance.summary.totalNetPayable, cur)} • " +
                    "${strings.paidOutLabel}: ${formatMoney(ownFinance.summary.totalPaidOut, cur)} • " +
                    "${strings.unpaidRemainingLabel}: ${formatMoney(ownFinance.summary.totalUnpaidPayables, cur)}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
              )
              ownFinance.payouts.take(5).forEach { pay ->
                Text(
                  text = "• ${pay.payoutDateIso} (${pay.periodKey}) | ${formatMoney(pay.amount, cur)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              ownFinance.rewards.take(5).forEach { rw ->
                Text(
                  text = "• ${rw.awardDateIso} | ${rw.title} (${rw.rewardType.name})",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
            }
          }
        }

        item {
          AthleticProfileSectionRowCard(
            icon = Icons.Rounded.PictureAsPdf,
            title = if (isAr) "تقارير PDF والطباعة" else "PDF Raporları ve Yazdırma",
            subtitle = if (isAr) "تصدير السيرة الذاتية والتقارير" else "Özgeçmiş ve rapor dışa aktarımı",
            expanded = expandedSection == "pdf",
            onToggleOrClick = { expandedSection = if (expandedSection == "pdf") null else "pdf" },
            modifier = Modifier.padding(horizontal = 16.dp),
          ) {
            CoachReportsGeneratorCard(
              coach = coach,
              details = details,
              state = state,
              strings = strings,
              viewerRole = UserRole.COACH,
            )
          }
        }
      }

    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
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
                  .testTag("coach_language_dropdown"),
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
                modifier = Modifier.testTag("coach_lang_ar"),
              )
              DropdownMenuItem(
                text = { Text("Türkçe (LTR)") },
                onClick = {
                  onSelectLanguage(AppLanguage.TR)
                  languageMenuExpanded = false
                },
                modifier = Modifier.testTag("coach_lang_tr"),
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
                  .testTag("coach_theme_dropdown"),
            )
            ExposedDropdownMenu(
              expanded = themeMenuExpanded,
              onDismissRequest = { themeMenuExpanded = false },
            ) {
              listOf(
                Triple(ThemePreference.BLACK_GOLD, strings.themeBlackGold, "coach_theme_black_gold"),
                Triple(ThemePreference.SYSTEM, strings.themeSystem, "coach_theme_system"),
                Triple(ThemePreference.LIGHT, strings.themeLight, "coach_theme_light"),
                Triple(ThemePreference.DARK, strings.themeDark, "coach_theme_dark"),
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
            Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.logoutLabel, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
    }
    if (coach != null) {
      AthleticProfileBottomPdfBar(
        issueDateIso = issueDateIso,
        issueDateLabel = if (isAr) "تاريخ الإصدار" else "Tarih",
        exportLabel = if (isAr) "تصدير تقرير PDF" else "PDF Rapor",
        onExportClick = {
          expandedSection = "pdf"
          scrollScope.launch { listState.animateScrollToItem(pdfItemIndex) }
        },
        testTag = "coach_profile_bottom_pdf_bar",
      )
    }
  }
}
