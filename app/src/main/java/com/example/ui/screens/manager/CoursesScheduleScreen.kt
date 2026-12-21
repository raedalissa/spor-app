package com.example.ui.screens.manager

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SportsKabaddi
import androidx.compose.material.icons.rounded.SportsMma
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.CoachDeleteOutcome
import com.example.domain.CourseOperationException
import com.example.domain.RegistrationDateCalculator
import com.example.domain.ScheduledSessionExecutionResolver
import com.example.ui.components.UnifiedDateField
import com.example.localization.AppStrings
import com.example.model.AcademyWeekdayOrder
import com.example.model.ActualClassSession
import com.example.model.ActualClassSessionStatus
import com.example.model.BilingualText
import com.example.model.Coach
import com.example.model.CoachAccountStatus
import com.example.model.Course
import com.example.model.CourseDiscipline
import com.example.model.CourseListItem
import com.example.model.CourseStatus
import com.example.model.ScheduleErrorCode
import com.example.model.ScheduleOperationException
import com.example.model.SessionActor
import com.example.model.StudentListItem
import com.example.model.TimeDisplayFormat
import com.example.model.TimeFormatUtils
import com.example.model.WeeklyScheduleSlot
import com.example.ui.components.CoachAvatarBadge
import com.example.ui.components.CourseBannerImage
import com.example.ui.components.CourseDetailsModal
import com.example.ui.components.enrolledStudentsForCourse
import com.example.ui.components.SafeFormDialog
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatMoney
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentContainer
import com.example.ui.theme.StatusExpiring
import com.example.ui.theme.StatusExpiringContainer
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentContainer
import com.example.ui.viewmodel.AcademyUiState
import com.example.ui.viewmodel.CoachViewModel
import kotlinx.coroutines.launch

@Composable
fun CoursesScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onAddCourse: (String, String, CourseDiscipline, Int) -> Unit,
  modifier: Modifier = Modifier,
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
  onSaveCourseFullSubmission: (suspend (FullCourseFormSubmission) -> Result<Course>)? = null,
  onSetCourseStatus: (suspend (String, CourseStatus, Boolean) -> Result<Course>)? = null,
  onOpenStudentProfile: ((StudentListItem) -> Unit)? = null,
) {
  val scope = rememberCoroutineScope()
  var showCreateDialog by remember { mutableStateOf(false) }
  var editingCourse by remember { mutableStateOf<CourseListItem?>(null) }
  var selectedCourseIdForDetail by remember { mutableStateOf<String?>(null) }
  var selectedCoachIdForDetail by remember { mutableStateOf<String?>(null) }
  var formError by remember { mutableStateOf<String?>(null) }
  var bannerMsg by remember { mutableStateOf<String?>(null) }

  val selectedCourseDetail =
    selectedCourseIdForDetail?.let { cid -> state.courses.firstOrNull { it.id == cid } }
  val selectedCoachDetail =
    selectedCoachIdForDetail?.let { cid -> state.coaches.firstOrNull { it.coachId == cid } }

  Scaffold(
    modifier = modifier.fillMaxSize().testTag("courses_screen"),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    floatingActionButton = {
      if (state.permissions.canManageCourses) {
        FloatingActionButton(
          onClick = {
            formError = null
            showCreateDialog = true
          },
          containerColor = MaterialTheme.colorScheme.secondary,
          contentColor = MaterialTheme.colorScheme.onSecondary,
          modifier = Modifier.testTag("add_course_fab"),
        ) {
          Icon(imageVector = Icons.Rounded.Add, contentDescription = strings.addCourseTitle)
        }
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (bannerMsg != null) {
        item {
          androidx.compose.material3.Surface(
            shape = RoundedCornerShape(10.dp),
            color = StatusPresentContainer,
            border = BorderStroke(1.dp, StatusPresent.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth().testTag("courses_feedback_banner"),
          ) {
            Text(
              text = bannerMsg.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              color = StatusPresent,
              modifier = Modifier.padding(12.dp),
            )
          }
        }
      }

      items(state.courses, key = { it.id }) { course ->
        val dynamicCoach =
          course.course.coachId
            .takeIf { it.isNotBlank() }
            ?.let { cid -> state.coaches.firstOrNull { it.coachId == cid } ?: course.coach }
        CourseCard(
          course = course,
          dynamicCoach = dynamicCoach,
          state = state,
          strings = strings,
          onClick = { selectedCourseIdForDetail = course.id },
          onEdit =
            if (state.permissions.canManageCourses && (onSaveCourseFullSubmission != null || onSaveCourseFull != null)) {
              {
                formError = null
                editingCourse = course
              }
            } else {
              null
            },
        )
      }
    }
  }

  if (selectedCourseDetail != null) {
    CourseDetailsModal(
      courseItem = selectedCourseDetail,
      coaches = state.coaches,
      groups = state.groups,
      assignmentHistory = state.coachAssignmentHistory,
      language = state.language,
      currencySymbol = state.profile.currencySymbol,
      strings = strings,
      showPrice = true,
      canEditCourse = state.permissions.canManageCourses,
      canViewCoachProfile = state.permissions.canManageCoaches,
      onOpenCoachProfile = { coach ->
        selectedCourseIdForDetail = null
        selectedCoachIdForDetail = coach.coachId
      },
      onEditCourse =
        if (onSaveCourseFullSubmission != null || onSaveCourseFull != null) {
          {
            formError = null
            editingCourse = selectedCourseDetail
            selectedCourseIdForDetail = null
          }
        } else {
          null
        },
      onToggleStatus =
        if (onSetCourseStatus != null) {
          { newStatus, publish ->
            scope.launch {
              onSetCourseStatus(selectedCourseDetail.id, newStatus, publish).onSuccess {
                bannerMsg = strings.courseSavedSuccess
              }
            }
          }
        } else {
          null
        },
      onDismiss = { selectedCourseIdForDetail = null },
      weeklySlots = state.weeklyScheduleSlots,
      timeDisplayFormat = state.timeDisplayFormat,
      enrolledStudents =
        enrolledStudentsForCourse(
          course = selectedCourseDetail.course,
          students = state.students,
          activeCenterId = state.activeCenterId,
        ),
      showEnrolledStudents = true,
      onOpenStudentProfile =
        if (onOpenStudentProfile != null) {
          { studentItem ->
            selectedCourseIdForDetail = null
            onOpenStudentProfile(studentItem)
          }
        } else {
          null
        },
    )
  }

  if (selectedCoachDetail != null) {
    CoachDetailModal(
      coach = selectedCoachDetail,
      state = state,
      strings = strings,
      onEdit = { selectedCoachIdForDetail = null },
      onSetStatus = { newStatus ->
        scope.launch {
          val actor =
            SessionActor(
              userId = state.activeUserId,
              role = state.currentRole,
              centerId = state.activeCenterId,
              linkedEntityId = state.activeUser?.linkedEntityId,
              displayName = state.activeUser?.displayName?.get(state.language).orEmpty(),
            )
          coachViewModel.setCoachStatus(
            actor = actor,
            centerId = state.activeCenterId,
            coachId = selectedCoachDetail.coachId,
            status = newStatus,
          )
        }
      },
      onResetPassword = { newPwd, force ->
        scope.launch {
          val actor =
            SessionActor(
              userId = state.activeUserId,
              role = state.currentRole,
              centerId = state.activeCenterId,
              linkedEntityId = state.activeUser?.linkedEntityId,
              displayName = state.activeUser?.displayName?.get(state.language).orEmpty(),
            )
          coachViewModel.resetCoachPassword(
            actor = actor,
            centerId = state.activeCenterId,
            coachId = selectedCoachDetail.coachId,
            newPassword = newPwd,
            forceChange = force,
          )
        }
      },
      onDeleteSafe = {
        scope.launch {
          val actor =
            SessionActor(
              userId = state.activeUserId,
              role = state.currentRole,
              centerId = state.activeCenterId,
              linkedEntityId = state.activeUser?.linkedEntityId,
              displayName = state.activeUser?.displayName?.get(state.language).orEmpty(),
            )
          coachViewModel.deleteCoachSafe(
            actor = actor,
            centerId = state.activeCenterId,
            coachId = selectedCoachDetail.coachId,
          ).onSuccess { outcome ->
            if (outcome == CoachDeleteOutcome.DELETED) {
              selectedCoachIdForDetail = null
            }
          }
        }
      },
      onDismiss = { selectedCoachIdForDetail = null },
    )
  }

  if (showCreateDialog || editingCourse != null) {
    if (onSaveCourseFullSubmission != null || onSaveCourseFull != null) {
      FullCourseEditorDialog(
        existingCourse = editingCourse,
        state = state,
        strings = strings,
        externalError = formError,
        onDismiss = {
          showCreateDialog = false
          editingCourse = null
          formError = null
        },
        onSubmit = { sub ->
          scope.launch {
            val res =
              if (onSaveCourseFullSubmission != null) {
                onSaveCourseFullSubmission(sub)
              } else {
                onSaveCourseFull!!(
                  sub.existingCourseId,
                  sub.title,
                  sub.discipline,
                  sub.coachId,
                  sub.level,
                  sub.scheduleSummary,
                  sub.capacity,
                  sub.monthlyPrice,
                  sub.description,
                  sub.imageUri,
                  sub.durationMonths,
                  sub.ageGroup,
                  sub.status,
                  sub.isPublishedForEnrollment,
                  sub.allowWaitlist,
                  sub.reasonForCoachChange,
                )
              }
            res.fold(
              onSuccess = {
                bannerMsg = strings.courseSavedSuccess
                showCreateDialog = false
                editingCourse = null
                formError = null
              },
              onFailure = { err ->
                formError =
                  when (err) {
                    is CourseOperationException -> strings.courseErrorMessage(err.code)
                    is ScheduleOperationException -> strings.scheduleErrorMessage(err.code)
                    else -> strings.errorGenericOperation
                  }
              },
            )
          }
        },
      )
    } else if (showCreateDialog) {
      AddCourseDialog(
        strings = strings,
        onDismiss = { showCreateDialog = false },
        onConfirm = { title, coach, discipline, price ->
          onAddCourse(title, coach, discipline, price)
          showCreateDialog = false
        },
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CourseCard(
  course: CourseListItem,
  dynamicCoach: Coach?,
  state: AcademyUiState,
  strings: AppStrings,
  onClick: () -> Unit,
  onEdit: (() -> Unit)?,
) {
  val disciplineLabel =
    when (course.discipline) {
      CourseDiscipline.KICKBOXING -> strings.disciplineKickboxing
      CourseDiscipline.BOXING -> strings.disciplineBoxing
      CourseDiscipline.KIDS -> strings.disciplineKids
      CourseDiscipline.CONDITIONING -> strings.disciplineConditioning
    }
  val (statusLabel, statusColor, statusBg) =
    when (course.course.status) {
      CourseStatus.ACTIVE -> Triple(strings.courseStatusActive, StatusPresent, StatusPresentContainer)
      CourseStatus.PAUSED -> Triple(strings.courseStatusPaused, StatusExpiring, StatusExpiringContainer)
      CourseStatus.ARCHIVED -> Triple(strings.courseStatusArchived, StatusAbsent, StatusAbsentContainer)
    }
  val ratio = (course.activeEnrolledCount.toFloat() / course.capacity.coerceAtLeast(1)).coerceIn(0f, 1f)

  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).testTag("course_card_${course.id}"),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      if (!course.course.imageUri.isNullOrBlank()) {
        CourseBannerImage(
          imageUri = course.course.imageUri,
          discipline = course.discipline,
          contentDescription = course.title.get(state.language),
          height = 110.dp,
        )
      }
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            CoachAvatarBadge(coach = dynamicCoach, size = 44.dp)
            Column {
              Text(
                text = course.title.get(state.language),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text =
                  if (dynamicCoach != null) "${strings.coachLabel}: ${dynamicCoach.name.get(state.language)}"
                  else strings.noCoachAssignedLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusBadge(text = statusLabel, textColor = statusColor, backgroundColor = statusBg)
            StatusBadge(
              text = course.course.specialization?.name?.get(state.language)?.takeIf { it.isNotBlank() } ?: disciplineLabel,
              textColor = MaterialTheme.colorScheme.secondary,
              backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
            )
          }
        }

        Text(
          text =
            "${course.level.get(state.language)} • ${
              TimeFormatUtils.formatRawTimeRange(
                rawRange = course.scheduleSummary.get(state.language),
                format = state.timeDisplayFormat,
                language = state.language,
              )
            }",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        LinearProgressIndicator(
          progress = { ratio },
          modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
          color = MaterialTheme.colorScheme.primary,
          trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${course.activeEnrolledCount} ${strings.enrolledOfCapacity} ${course.capacity}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "${formatMoney(course.monthlyPrice, state.profile.currencySymbol)} / ${strings.monthlySuffix}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TextButton(onClick = onClick, modifier = Modifier.testTag("course_details_btn_${course.id}")) {
            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(strings.courseDetailsTitle)
          }
          if (onEdit != null) {
            TextButton(onClick = onEdit, modifier = Modifier.testTag("course_edit_btn_${course.id}")) {
              Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(strings.editActionShort)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AddCourseDialog(
  strings: AppStrings,
  onDismiss: () -> Unit,
  onConfirm: (String, String, CourseDiscipline, Int) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var coach by remember { mutableStateOf("") }
  var price by remember { mutableStateOf("2000") }
  var discipline by remember { mutableStateOf(CourseDiscipline.KICKBOXING) }

  SafeFormDialog(
    onDismissRequest = onDismiss,
    title = strings.addCourseTitle,
    footer = {
      TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
        Text(strings.cancelLabel)
      }
      Button(
        onClick = { onConfirm(title, coach, discipline, price.toIntOrNull() ?: 2000) },
        enabled = title.isNotBlank(),
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Text(strings.addLabel)
      }
    },
  ) {
    OutlinedTextField(
      value = title,
      onValueChange = { title = it },
      label = { Text(strings.coursesTitle) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
      value = coach,
      onValueChange = { coach = it },
      label = { Text(strings.coachLabel) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
      value = price,
      onValueChange = { price = it.filter { c -> c.isDigit() } },
      label = { Text(strings.transactionAmountLabel) },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      listOf(
        CourseDiscipline.KICKBOXING to strings.disciplineKickboxing,
        CourseDiscipline.BOXING to strings.disciplineBoxing,
        CourseDiscipline.KIDS to strings.disciplineKids,
        CourseDiscipline.CONDITIONING to strings.disciplineConditioning,
      ).forEach { (disc, label) ->
        FilterChip(
          selected = discipline == disc,
          onClick = { discipline = disc },
          label = { Text(label) },
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onSelectDay: (Int) -> Unit,
  modifier: Modifier = Modifier,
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
) {
  val scope = rememberCoroutineScope()
  var activeSubTab by remember { mutableIntStateOf(0) } // 0 = Weekly, 1 = Actual Sessions
  var showRecordDialog by remember { mutableStateOf(false) }
  var overrideTarget by remember { mutableStateOf<ActualClassSession?>(null) }
  var overrideSlotTarget by remember { mutableStateOf<WeeklyScheduleSlot?>(null) }
  var cancelTarget by remember { mutableStateOf<Pair<ActualClassSession?, WeeklyScheduleSlot?>?>(null) }
  var scheduleFeedback by remember { mutableStateOf<String?>(null) }
  var scheduleError by remember { mutableStateOf<String?>(null) }

  val daySessions =
    remember(state.schedule, state.selectedScheduleDay) {
      state.schedule.filter { it.dayIndex == state.selectedScheduleDay }
    }

  Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp).testTag("schedule_screen")) {
    Spacer(modifier = Modifier.height(12.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilterChip(
        selected = activeSubTab == 0,
        onClick = { activeSubTab = 0 },
        label = { Text(strings.scheduleTitle) },
        modifier = Modifier.testTag("schedule_tab_weekly"),
      )
      FilterChip(
        selected = activeSubTab == 1,
        onClick = { activeSubTab = 1 },
        label = { Text("${strings.actualSessionsTabLabel} (${state.actualClassSessions.size})") },
        modifier = Modifier.testTag("schedule_tab_actual"),
      )
    }

    if (scheduleFeedback != null) {
      Spacer(modifier = Modifier.height(8.dp))
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = StatusPresentContainer,
        modifier = Modifier.fillMaxWidth().testTag("schedule_feedback_banner"),
      ) {
        Text(
          text = scheduleFeedback.orEmpty(),
          style = MaterialTheme.typography.bodySmall,
          color = StatusPresent,
          modifier = Modifier.padding(10.dp),
        )
      }
    }
    if (scheduleError != null) {
      Spacer(modifier = Modifier.height(8.dp))
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = StatusAbsentContainer,
        modifier = Modifier.fillMaxWidth().testTag("schedule_error_banner"),
      ) {
        Text(
          text = scheduleError.orEmpty(),
          style = MaterialTheme.typography.bodySmall,
          color = StatusAbsent,
          modifier = Modifier.padding(10.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    if (activeSubTab == 0) {
      // Ordered Saturday -> Friday
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AcademyWeekdayOrder.SAT_TO_FRI_DAY_INDICES.forEach { dayIndex ->
          val label = strings.weekdaysShort.getOrNull(dayIndex).orEmpty()
          FilterChip(
            selected = state.selectedScheduleDay == dayIndex,
            onClick = { onSelectDay(dayIndex) },
            label = { Text(label, fontWeight = FontWeight.SemiBold) },
            modifier = Modifier.testTag("schedule_day_chip_$dayIndex"),
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth().testTag("schedule_auto_execute_hint"),
      ) {
        Text(
          text = strings.scheduleAutoExecuteHint,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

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
            val matchingSlot =
              state.weeklyScheduleSlots.firstOrNull {
                it.slotId == session.id ||
                  (it.courseId == session.session.courseId && it.dayIndex == session.dayIndex && it.isActive)
              }
            val formattedTime =
              if (matchingSlot != null) {
                TimeFormatUtils.formatTimeRange(
                  matchingSlot.startMinuteOfDay,
                  matchingSlot.endMinuteOfDay,
                  state.timeDisplayFormat,
                  state.language,
                )
              } else {
                TimeFormatUtils.formatRawTimeRange(
                  session.timeRange,
                  state.timeDisplayFormat,
                  state.language,
                )
              }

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
                      text = formattedTime,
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
                    text = "${session.coachName.get(state.language)} • ${session.hall.get(state.language)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }

                val todayIso = remember { RegistrationDateCalculator.todayIso() }
                val todayOccurrence =
                  remember(matchingSlot?.slotId, todayIso, state.actualClassSessions) {
                    matchingSlot?.let {
                      ScheduledSessionExecutionResolver.findOccurrenceRecord(
                        slotId = it.slotId,
                        dateIso = todayIso,
                        actualSessions = state.actualClassSessions,
                      )
                    }
                  }
                val occurrenceBadge =
                  when (todayOccurrence?.status) {
                    ActualClassSessionStatus.CANCELLED ->
                      Triple(strings.cancelledBadge, StatusAbsent, StatusAbsentContainer)
                    ActualClassSessionStatus.MODIFIED ->
                      Triple(strings.modifiedBadge, StatusExpiring, StatusExpiringContainer)
                    else ->
                      Triple(strings.autoExecutedBadge, StatusPresent, StatusPresentContainer)
                  }

                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  StatusBadge(
                    text = occurrenceBadge.first,
                    textColor = occurrenceBadge.second,
                    backgroundColor = occurrenceBadge.third,
                    modifier =
                      matchingSlot?.let {
                        Modifier.testTag("slot_status_badge_${it.slotId}")
                      } ?: Modifier,
                  )
                }

                if (!todayOccurrence?.changeReason.isNullOrBlank()) {
                  Text(
                    text = "${strings.reasonOrNotesLabel}: ${todayOccurrence.changeReason}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }

                if (state.permissions.canManageCourses && matchingSlot != null) {
                  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onOverrideSingleOccurrence != null) {
                      OutlinedButton(
                        onClick = { overrideSlotTarget = matchingSlot },
                        modifier = Modifier.testTag("slot_override_btn_${matchingSlot.slotId}"),
                      ) {
                        Text(strings.overrideOccurrenceAction)
                      }
                    }
                    if (onCancelSingleOccurrence != null) {
                      TextButton(
                        onClick = { cancelTarget = null to matchingSlot },
                        modifier = Modifier.testTag("slot_cancel_btn_${matchingSlot.slotId}"),
                      ) {
                        Text(strings.cancelOccurrenceAction, color = MaterialTheme.colorScheme.error)
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    } else {
      // Actual Class Sessions Tab
      if (state.permissions.canManageCourses && onRecordOrExecuteSession != null) {
        Button(
          onClick = { showRecordDialog = true },
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("record_actual_session_btn"),
        ) {
          Icon(Icons.Rounded.EventNote, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(strings.recordActualSessionAction)
        }
        Spacer(modifier = Modifier.height(10.dp))
      }

      val sortedActual =
        remember(state.actualClassSessions) {
          state.actualClassSessions.sortedWith(
            compareByDescending<ActualClassSession> { it.sessionDateIso }.thenByDescending { it.startMinuteOfDay },
          )
        }

      if (sortedActual.isEmpty()) {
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
          items(sortedActual, key = { it.actualSessionId }) { actual ->
            val courseTitle =
              state.courses.firstOrNull { it.id == actual.courseId }?.title?.get(state.language)
                ?: actual.courseId
            val coachName =
              state.coaches.firstOrNull { it.coachId == actual.coachId }?.name?.get(state.language)
                ?: actual.coachId
            val statusBadge =
              when (actual.status) {
                ActualClassSessionStatus.EXECUTED -> Triple(strings.executedBadge, StatusPresent, StatusPresentContainer)
                ActualClassSessionStatus.MODIFIED -> Triple(strings.modifiedBadge, StatusExpiring, StatusExpiringContainer)
                ActualClassSessionStatus.CANCELLED -> Triple(strings.cancelledBadge, StatusAbsent, StatusAbsentContainer)
                ActualClassSessionStatus.SCHEDULED -> Triple(strings.scheduledBadge, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
              }
            val formattedTime =
              TimeFormatUtils.formatTimeRange(
                actual.startMinuteOfDay,
                actual.endMinuteOfDay,
                state.timeDisplayFormat,
                state.language,
              )

            Card(
              shape = MaterialTheme.shapes.large,
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
              modifier = Modifier.fillMaxWidth().testTag("actual_session_card_${actual.actualSessionId}"),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "${actual.sessionDateIso} • $formattedTime",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  StatusBadge(
                    text = statusBadge.first,
                    textColor = statusBadge.second,
                    backgroundColor = statusBadge.third,
                  )
                }
                Text(
                  text = courseTitle,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "$coachName • ${actual.hall.get(state.language)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (actual.approvedForPay) {
                  StatusBadge(
                    text = strings.approvedForPayLabel,
                    textColor = StatusPresent,
                    backgroundColor = StatusPresentContainer,
                  )
                }
                if (actual.changeReason.isNotBlank()) {
                  Text(
                    text = "${strings.reasonOrNotesLabel}: ${actual.changeReason}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (state.permissions.canManageCourses && actual.status != ActualClassSessionStatus.CANCELLED) {
                  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onOverrideSingleOccurrence != null) {
                      OutlinedButton(
                        onClick = { overrideTarget = actual },
                        modifier = Modifier.testTag("actual_override_btn_${actual.actualSessionId}"),
                      ) {
                        Text(strings.overrideOccurrenceAction)
                      }
                    }
                    if (onCancelSingleOccurrence != null) {
                      TextButton(
                        onClick = { cancelTarget = actual to null },
                        modifier = Modifier.testTag("actual_cancel_btn_${actual.actualSessionId}"),
                      ) {
                        Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.cancelOccurrenceAction, color = MaterialTheme.colorScheme.error)
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showRecordDialog && onRecordOrExecuteSession != null && state.courses.isNotEmpty()) {
    RecordActualSessionDialog(
      state = state,
      strings = strings,
      onDismiss = { showRecordDialog = false },
      onConfirm = { courseId, dateIso, startMin, endMin, hallText, approvedForPay, notes ->
        scope.launch {
          onRecordOrExecuteSession(
            courseId,
            null,
            dateIso,
            startMin,
            endMin,
            BilingualText(hallText, hallText),
            true,
            approvedForPay,
            notes,
          ).fold(
            onSuccess = {
              scheduleFeedback = strings.executedBadge
              scheduleError = null
              showRecordDialog = false
            },
            onFailure = { err ->
              scheduleError =
                (err as? ScheduleOperationException)?.let { strings.scheduleErrorMessage(it.code) }
                  ?: strings.errorGenericOperation
            },
          )
        }
      },
    )
  }

  if ((overrideTarget != null || overrideSlotTarget != null) && onOverrideSingleOccurrence != null) {
    val act = overrideTarget
    val slt = overrideSlotTarget
    OverrideOccurrenceDialog(
      initialDateIso = act?.sessionDateIso ?: RegistrationDateCalculator.todayIso(),
      initialStartMin = act?.startMinuteOfDay ?: slt?.startMinuteOfDay ?: (18 * 60),
      initialEndMin = act?.endMinuteOfDay ?: slt?.endMinuteOfDay ?: (19 * 60),
      initialCoachId = act?.coachId ?: slt?.coachId,
      state = state,
      strings = strings,
      onDismiss = {
        overrideTarget = null
        overrideSlotTarget = null
      },
      onConfirm = { newDateIso, startMin, endMin, coachId, reason ->
        scope.launch {
          onOverrideSingleOccurrence(
            act?.actualSessionId,
            slt?.slotId,
            act?.sessionDateIso ?: RegistrationDateCalculator.todayIso(),
            newDateIso,
            startMin,
            endMin,
            coachId,
            null,
            reason,
          ).fold(
            onSuccess = {
              scheduleFeedback = strings.modifiedBadge
              scheduleError = null
              overrideTarget = null
              overrideSlotTarget = null
            },
            onFailure = { err ->
              scheduleError =
                (err as? ScheduleOperationException)?.let { strings.scheduleErrorMessage(it.code) }
                  ?: strings.errorGenericOperation
            },
          )
        }
      },
    )
  }

  cancelTarget?.let { (act, slt) ->
    var reason by remember { mutableStateOf("") }
    var localErr by remember { mutableStateOf<String?>(null) }
    AlertDialog(
      onDismissRequest = { cancelTarget = null },
      title = { Text(strings.cancelOccurrenceAction, fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (localErr != null) {
            Text(text = localErr.orEmpty(), color = StatusAbsent, style = MaterialTheme.typography.bodySmall)
          }
          OutlinedTextField(
            value = reason,
            onValueChange = { reason = it },
            label = { Text(strings.overrideReasonRequired) },
            modifier = Modifier.fillMaxWidth().testTag("cancel_occurrence_reason_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (reason.isBlank()) {
              localErr = strings.overrideReasonRequired
              return@Button
            }
            scope.launch {
              onCancelSingleOccurrence?.invoke(
                act?.actualSessionId,
                slt?.slotId,
                act?.sessionDateIso ?: RegistrationDateCalculator.todayIso(),
                reason.trim(),
              )?.fold(
                onSuccess = {
                  scheduleFeedback = strings.cancelledBadge
                  scheduleError = null
                  cancelTarget = null
                },
                onFailure = { err ->
                  localErr =
                    (err as? ScheduleOperationException)?.let { strings.scheduleErrorMessage(it.code) }
                      ?: strings.errorGenericOperation
                },
              )
            }
          },
          modifier = Modifier.testTag("confirm_cancel_occurrence_btn"),
        ) {
          Text(strings.saveLabel)
        }
      },
      dismissButton = {
        TextButton(onClick = { cancelTarget = null }) { Text(strings.cancelLabel) }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordActualSessionDialog(
  state: AcademyUiState,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onConfirm: (courseId: String, dateIso: String, startMin: Int, endMin: Int, hall: String, approvedForPay: Boolean, notes: String) -> Unit,
) {
  var selectedCourseId by remember { mutableStateOf(state.courses.firstOrNull()?.id.orEmpty()) }
  var showCourseMenu by remember { mutableStateOf(false) }
  var dateIso by remember { mutableStateOf(RegistrationDateCalculator.todayIso()) }
  var startMinute by remember { mutableIntStateOf(18 * 60) }
  var endMinute by remember { mutableIntStateOf(19 * 60) }
  var hall by remember { mutableStateOf("القاعة الرئيسية") }
  var approvedForPay by remember { mutableStateOf(true) }
  var notes by remember { mutableStateOf("") }
  var pickStart by remember { mutableStateOf(false) }
  var pickEnd by remember { mutableStateOf(false) }

  val selectedCourse = state.courses.firstOrNull { it.id == selectedCourseId }
  val is24h = state.timeDisplayFormat == TimeDisplayFormat.HOUR_24

  SafeFormDialog(
    onDismissRequest = onDismiss,
    title = strings.recordActualSessionAction,
    maxWidth = 480.dp,
    footer = {
      TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
      Button(
        enabled = selectedCourseId.isNotBlank() && endMinute > startMinute,
        onClick = { onConfirm(selectedCourseId, dateIso.trim(), startMinute, endMinute, hall.trim(), approvedForPay, notes.trim()) },
        modifier = Modifier.testTag("record_actual_confirm_btn"),
      ) {
        Text(strings.saveLabel)
      }
    },
  ) {
    OutlinedButton(onClick = { showCourseMenu = true }, modifier = Modifier.fillMaxWidth()) {
      Text(selectedCourse?.title?.get(state.language) ?: strings.coursesTitle)
    }
    DropdownMenu(expanded = showCourseMenu, onDismissRequest = { showCourseMenu = false }) {
      state.courses.forEach { course ->
        DropdownMenuItem(
          text = { Text(course.title.get(state.language)) },
          onClick = {
            selectedCourseId = course.id
            showCourseMenu = false
          },
        )
      }
    }
    UnifiedDateField(
      valueIso = dateIso,
      onDateSelected = { dateIso = it },
      label = strings.newDateIsoLabel,
      language = state.language,
      strings = strings,
      testTag = "record_actual_date_input",
      modifier = Modifier.fillMaxWidth(),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      OutlinedButton(onClick = { pickStart = true }, modifier = Modifier.weight(1f)) {
        Icon(Icons.Rounded.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(TimeFormatUtils.formatMinute(startMinute, state.timeDisplayFormat, state.language))
      }
      OutlinedButton(onClick = { pickEnd = true }, modifier = Modifier.weight(1f)) {
        Icon(Icons.Rounded.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(TimeFormatUtils.formatMinute(endMinute, state.timeDisplayFormat, state.language))
      }
    }
    OutlinedTextField(
      value = hall,
      onValueChange = { hall = it },
      label = { Text(strings.hallLabel) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(strings.approvedForPayLabel, style = MaterialTheme.typography.bodySmall)
      Switch(checked = approvedForPay, onCheckedChange = { approvedForPay = it })
    }
    OutlinedTextField(
      value = notes,
      onValueChange = { notes = it },
      label = { Text(strings.reasonOrNotesLabel) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
  }

  if (pickStart) {
    val st = rememberTimePickerState(startMinute / 60, startMinute % 60, is24Hour = is24h)
    AlertDialog(
      onDismissRequest = { pickStart = false },
      title = { Text(strings.pickStartTimeAction) },
      text = { TimePicker(state = st) },
      confirmButton = {
        TextButton(onClick = { startMinute = st.hour * 60 + st.minute; pickStart = false }) { Text(strings.saveLabel) }
      },
      dismissButton = { TextButton(onClick = { pickStart = false }) { Text(strings.cancelLabel) } },
    )
  }
  if (pickEnd) {
    val st = rememberTimePickerState(endMinute / 60, endMinute % 60, is24Hour = is24h)
    AlertDialog(
      onDismissRequest = { pickEnd = false },
      title = { Text(strings.pickEndTimeAction) },
      text = { TimePicker(state = st) },
      confirmButton = {
        TextButton(onClick = { endMinute = st.hour * 60 + st.minute; pickEnd = false }) { Text(strings.saveLabel) }
      },
      dismissButton = { TextButton(onClick = { pickEnd = false }) { Text(strings.cancelLabel) } },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OverrideOccurrenceDialog(
  initialDateIso: String,
  initialStartMin: Int,
  initialEndMin: Int,
  initialCoachId: String?,
  state: AcademyUiState,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onConfirm: (newDateIso: String, startMin: Int, endMin: Int, newCoachId: String?, reason: String) -> Unit,
) {
  var dateIso by remember { mutableStateOf(initialDateIso) }
  var startMin by remember { mutableIntStateOf(initialStartMin) }
  var endMin by remember { mutableIntStateOf(initialEndMin) }
  var coachId by remember { mutableStateOf(initialCoachId) }
  var showCoachMenu by remember { mutableStateOf(false) }
  var reason by remember { mutableStateOf("") }
  var pickStart by remember { mutableStateOf(false) }
  var pickEnd by remember { mutableStateOf(false) }
  var localErr by remember { mutableStateOf<String?>(null) }
  val is24h = state.timeDisplayFormat == TimeDisplayFormat.HOUR_24

  SafeFormDialog(
    onDismissRequest = onDismiss,
    title = strings.overrideOccurrenceAction,
    maxWidth = 480.dp,
    footer = {
      TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
      Button(
        onClick = {
          localErr = null
          if (reason.isBlank()) {
            localErr = strings.overrideReasonRequired
            return@Button
          }
          if (endMin <= startMin) {
            localErr = strings.scheduleErrorMessage(ScheduleErrorCode.INVALID_TIME_RANGE)
            return@Button
          }
          onConfirm(dateIso.trim(), startMin, endMin, coachId, reason.trim())
        },
        modifier = Modifier.testTag("override_confirm_btn"),
      ) {
        Text(strings.saveLabel)
      }
    },
  ) {
    if (localErr != null) {
      Text(text = localErr.orEmpty(), color = StatusAbsent, style = MaterialTheme.typography.bodySmall)
    }
    UnifiedDateField(
      valueIso = dateIso,
      onDateSelected = { dateIso = it },
      label = strings.newDateIsoLabel,
      language = state.language,
      strings = strings,
      testTag = "override_date_input",
      modifier = Modifier.fillMaxWidth(),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      OutlinedButton(onClick = { pickStart = true }, modifier = Modifier.weight(1f)) {
        Text(TimeFormatUtils.formatMinute(startMin, state.timeDisplayFormat, state.language))
      }
      OutlinedButton(onClick = { pickEnd = true }, modifier = Modifier.weight(1f)) {
        Text(TimeFormatUtils.formatMinute(endMin, state.timeDisplayFormat, state.language))
      }
    }
    OutlinedButton(onClick = { showCoachMenu = true }, modifier = Modifier.fillMaxWidth()) {
      val cName = state.coaches.firstOrNull { it.coachId == coachId }?.name?.get(state.language) ?: strings.responsibleCoachTitle
      Text(cName)
    }
    DropdownMenu(expanded = showCoachMenu, onDismissRequest = { showCoachMenu = false }) {
      state.coaches.filter { it.status == CoachAccountStatus.ACTIVE }.forEach { coach ->
        DropdownMenuItem(
          text = { Text(coach.name.get(state.language)) },
          onClick = { coachId = coach.coachId; showCoachMenu = false },
        )
      }
    }
    OutlinedTextField(
      value = reason,
      onValueChange = { reason = it },
      label = { Text(strings.overrideReasonRequired) },
      modifier = Modifier.fillMaxWidth().testTag("override_reason_input"),
    )
  }

  if (pickStart) {
    val st = rememberTimePickerState(startMin / 60, startMin % 60, is24Hour = is24h)
    AlertDialog(
      onDismissRequest = { pickStart = false },
      title = { Text(strings.pickStartTimeAction) },
      text = { TimePicker(state = st) },
      confirmButton = { TextButton(onClick = { startMin = st.hour * 60 + st.minute; pickStart = false }) { Text(strings.saveLabel) } },
      dismissButton = { TextButton(onClick = { pickStart = false }) { Text(strings.cancelLabel) } },
    )
  }
  if (pickEnd) {
    val st = rememberTimePickerState(endMin / 60, endMin % 60, is24Hour = is24h)
    AlertDialog(
      onDismissRequest = { pickEnd = false },
      title = { Text(strings.pickEndTimeAction) },
      text = { TimePicker(state = st) },
      confirmButton = { TextButton(onClick = { endMin = st.hour * 60 + st.minute; pickEnd = false }) { Text(strings.saveLabel) } },
      dismissButton = { TextButton(onClick = { pickEnd = false }) { Text(strings.cancelLabel) } },
    )
  }
}
