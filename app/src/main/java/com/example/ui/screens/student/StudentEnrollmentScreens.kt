package com.example.ui.screens.student

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.EnrollmentRequestException
import com.example.localization.AppStrings
import com.example.model.CourseDiscipline
import com.example.model.CourseEnrollmentRequest
import com.example.model.CourseListItem
import com.example.model.EnrollmentRequestStatus
import com.example.model.Subscription
import com.example.ui.components.CoachAvatarBadge
import com.example.ui.components.CourseBannerImage
import com.example.ui.components.CourseDetailsModal
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatMoney
import com.example.ui.screens.manager.enrollmentRequestStatusVisual
import com.example.ui.screens.manager.subscriptionStatusVisuals
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentContainer
import com.example.ui.theme.StatusExpiring
import com.example.ui.theme.StatusExpiringContainer
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentContainer
import com.example.ui.viewmodel.AcademyUiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentDiscoverCoursesScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onSubmitEnrollmentRequest: suspend (courseId: String, groupId: String?, studentNote: String) -> Result<CourseEnrollmentRequest>,
  onNavigateMyRequests: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scope = rememberCoroutineScope()
  val studentId = state.activeStudentProfile?.id.orEmpty()
  var selectedCourseIdForDetail by remember { mutableStateOf<String?>(null) }
  var applyDialogCourse by remember { mutableStateOf<CourseListItem?>(null) }
  var selectedGroupId by remember { mutableStateOf<String?>(null) }
  var requestNote by remember { mutableStateOf("") }
  var bannerMessage by remember { mutableStateOf<String?>(null) }
  var bannerIsError by remember { mutableStateOf(false) }

  val enrolledCourseIds =
    remember(state.enrollments, studentId) {
      state.enrollments
        .filter { it.studentId == studentId && it.status == com.example.model.EnrollmentStatus.ACTIVE }
        .map { it.courseId }
        .toSet()
    }
  val openRequestCourseIds =
    remember(state.enrollmentRequests, studentId) {
      state.enrollmentRequests
        .filter {
          it.request.studentId == studentId &&
            (it.request.status == EnrollmentRequestStatus.PENDING ||
              it.request.status == EnrollmentRequestStatus.WAITLISTED ||
              it.request.status == EnrollmentRequestStatus.APPROVED)
        }
        .map { it.request.courseId }
        .toSet()
    }

  val detailCourse =
    selectedCourseIdForDetail?.let { cid -> state.discoverableCourses.firstOrNull { it.id == cid } }

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("student_discover_courses_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = strings.discoverCoursesTitle,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = strings.discoverCoursesSubtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (bannerMessage != null) {
      item {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (bannerIsError) StatusAbsentContainer else StatusPresentContainer,
          border =
            BorderStroke(
              1.dp,
              (if (bannerIsError) StatusAbsent else StatusPresent).copy(alpha = 0.45f),
            ),
          modifier = Modifier.fillMaxWidth().testTag("student_discover_feedback_banner"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = bannerMessage.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              color = if (bannerIsError) StatusAbsent else StatusPresent,
              modifier = Modifier.weight(1f),
            )
            if (!bannerIsError) {
              TextButton(onClick = onNavigateMyRequests) {
                Text(strings.studentTabMyRequests)
              }
            }
          }
        }
      }
    }

    if (state.discoverableCourses.isEmpty()) {
      item {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = strings.noAvailableCoursesToEnroll,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(18.dp),
          )
        }
      }
    } else {
      items(state.discoverableCourses, key = { it.id }) { item ->
        val course = item.course
        val dynamicCoach =
          course.coachId
            .takeIf { it.isNotBlank() }
            ?.let { cid -> state.discoverableCoaches.firstOrNull { it.coachId == cid } ?: item.coach }
        val isEnrolled = course.courseId in enrolledCourseIds
        val hasOpenReq = course.courseId in openRequestCourseIds
        val hasSeats = item.activeEnrolledCount < course.capacity
        val canApply = !isEnrolled && !hasOpenReq && (hasSeats || course.allowWaitlist)
        val availabilityBadge =
          when {
            isEnrolled -> Triple(strings.alreadyEnrolledBadge, StatusPresent, StatusPresentContainer)
            hasOpenReq -> Triple(strings.requestOpenBadge, StatusExpiring, StatusExpiringContainer)
            hasSeats -> Triple(strings.courseSeatsAvailable, StatusPresent, StatusPresentContainer)
            course.allowWaitlist -> Triple(strings.courseFullWaitlistOpen, StatusExpiring, StatusExpiringContainer)
            else -> Triple(strings.courseFullClosed, StatusAbsent, StatusAbsentContainer)
          }
        val disciplineLabel =
          when (course.discipline) {
            CourseDiscipline.KICKBOXING -> strings.disciplineKickboxing
            CourseDiscipline.BOXING -> strings.disciplineBoxing
            CourseDiscipline.KIDS -> strings.disciplineKids
            CourseDiscipline.CONDITIONING -> strings.disciplineConditioning
          }

        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
          modifier =
            Modifier.fillMaxWidth()
              .clickable { selectedCourseIdForDetail = course.courseId }
              .testTag("discover_course_card_${course.courseId}"),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CourseBannerImage(
              imageUri = course.imageUri,
              discipline = course.discipline,
              contentDescription = course.title.get(state.language),
              height = 120.dp,
            )
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = course.title.get(state.language),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.weight(1f),
                )
                StatusBadge(
                  text = availabilityBadge.first,
                  textColor = availabilityBadge.second,
                  backgroundColor = availabilityBadge.third,
                )
              }

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                CoachAvatarBadge(coach = dynamicCoach, size = 34.dp)
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text =
                      if (dynamicCoach != null) dynamicCoach.name.get(state.language)
                      else strings.noCoachAssignedLabel,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "$disciplineLabel • ${course.scheduleSummary.get(state.language)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = "${formatMoney(course.monthlyPrice, state.profile.currencySymbol)} / ${strings.monthlySuffix}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }

              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                  onClick = { selectedCourseIdForDetail = course.courseId },
                  modifier = Modifier.testTag("discover_course_details_btn_${course.courseId}"),
                ) {
                  Text(strings.courseDetailsTitle)
                }
                Button(
                  enabled = canApply,
                  onClick = {
                    val groupsForCourse = state.discoverableGroups.filter { it.courseId == course.courseId }
                    selectedGroupId = groupsForCourse.firstOrNull()?.groupId
                    requestNote = ""
                    applyDialogCourse = item
                  },
                  modifier = Modifier.testTag("apply_course_btn_${course.courseId}"),
                ) {
                  Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(strings.applyToCourseAction)
                }
              }
            }
          }
        }
      }
    }
  }

  if (detailCourse != null) {
    val isEnrolled = detailCourse.id in enrolledCourseIds
    val hasOpenReq = detailCourse.id in openRequestCourseIds
    val hasSeats = detailCourse.activeEnrolledCount < detailCourse.capacity
    val canApply = !isEnrolled && !hasOpenReq && (hasSeats || detailCourse.course.allowWaitlist)
    CourseDetailsModal(
      courseItem = detailCourse,
      coaches = state.discoverableCoaches,
      groups = state.discoverableGroups,
      assignmentHistory = emptyList(),
      language = state.language,
      currencySymbol = state.profile.currencySymbol,
      strings = strings,
      showPrice = true,
      canEditCourse = false,
      canViewCoachProfile = false,
      weeklySlots = state.weeklyScheduleSlots,
      timeDisplayFormat = state.timeDisplayFormat,
      onDismiss = { selectedCourseIdForDetail = null },
      extraFooterContent = {
        Button(
          enabled = canApply,
          onClick = {
            val groupsForCourse = state.discoverableGroups.filter { it.courseId == detailCourse.id }
            selectedGroupId = groupsForCourse.firstOrNull()?.groupId
            requestNote = ""
            selectedCourseIdForDetail = null
            applyDialogCourse = detailCourse
          },
          modifier = Modifier.fillMaxWidth().testTag("course_detail_apply_btn_${detailCourse.id}"),
        ) {
          Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(strings.applyToCourseAction)
        }
      },
    )
  }

  applyDialogCourse?.let { targetCourse ->
    val courseGroups = state.discoverableGroups.filter { it.courseId == targetCourse.id }
    AlertDialog(
      onDismissRequest = { applyDialogCourse = null },
      title = { Text(strings.submitEnrollmentRequestTitle) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = targetCourse.title.get(state.language),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          if (courseGroups.isNotEmpty()) {
            Text(
              text = strings.selectPreferredGroupLabel,
              style = MaterialTheme.typography.labelLarge,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              courseGroups.forEach { grp ->
                FilterChip(
                  selected = selectedGroupId == grp.groupId,
                  onClick = { selectedGroupId = grp.groupId },
                  label = { Text(grp.name.get(state.language)) },
                )
              }
            }
          }
          OutlinedTextField(
            value = requestNote,
            onValueChange = { requestNote = it },
            label = { Text(strings.requestNoteOptionalLabel) },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth().testTag("student_request_note_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            scope.launch {
              onSubmitEnrollmentRequest(targetCourse.id, selectedGroupId, requestNote.trim()).fold(
                onSuccess = {
                  bannerIsError = false
                  bannerMessage = strings.enrollmentRequestSubmittedMsg
                  applyDialogCourse = null
                },
                onFailure = { err ->
                  bannerIsError = true
                  bannerMessage =
                    (err as? EnrollmentRequestException)?.let { strings.enrollmentErrorMessage(it.code) }
                      ?: strings.errorGenericOperation
                  applyDialogCourse = null
                },
              )
            }
          },
          modifier = Modifier.testTag("confirm_submit_request_btn"),
        ) {
          Text(strings.submitRequestAction)
        }
      },
      dismissButton = {
        TextButton(onClick = { applyDialogCourse = null }) { Text(strings.cancelLabel) }
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentMyRequestsScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onCancelRequest: suspend (requestId: String, reason: String) -> Result<CourseEnrollmentRequest>,
  onMarkNotificationRead: (String) -> Unit,
  onMarkAllNotificationsRead: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scope = rememberCoroutineScope()
  var bannerMsg by remember { mutableStateOf<String?>(null) }
  var bannerIsError by remember { mutableStateOf(false) }
  var inspectingSubscription by remember { mutableStateOf<Subscription?>(null) }

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("student_my_requests_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text(
        text = strings.myRequestsTitle,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    }

    // Section-scoped Student Notifications
    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth().testTag("student_requests_notifications_card"),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Text(
                text = "${strings.sectionNotificationsTitle} (${state.unreadEnrollmentNotificationCount})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
            }
            if (state.unreadEnrollmentNotificationCount > 0) {
              TextButton(
                onClick = onMarkAllNotificationsRead,
                modifier = Modifier.testTag("student_mark_all_notifs_read"),
              ) {
                Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.markAllReadAction)
              }
            }
          }
          if (state.sectionNotifications.isEmpty()) {
            Text(
              text = strings.noNotificationsYet,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            state.sectionNotifications.take(4).forEach { notif ->
              Surface(
                shape = RoundedCornerShape(8.dp),
                color =
                  if (notif.isRead) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                  else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier =
                  Modifier.fillMaxWidth()
                    .clickable { if (!notif.isRead) onMarkNotificationRead(notif.notificationId) },
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = notif.title.get(state.language),
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = if (notif.isRead) FontWeight.Medium else FontWeight.Bold,
                    )
                    Text(
                      text = notif.body.get(state.language),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  if (!notif.isRead) {
                    StatusBadge(
                      text = strings.unreadBadgeLabel,
                      textColor = MaterialTheme.colorScheme.primary,
                      backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    if (bannerMsg != null) {
      item {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (bannerIsError) StatusAbsentContainer else StatusPresentContainer,
          border =
            BorderStroke(
              1.dp,
              (if (bannerIsError) StatusAbsent else StatusPresent).copy(alpha = 0.45f),
            ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = bannerMsg.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = if (bannerIsError) StatusAbsent else StatusPresent,
            modifier = Modifier.padding(12.dp),
          )
        }
      }
    }

    if (state.enrollmentRequests.isEmpty()) {
      item {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = strings.noEnrollmentRequestsYet,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(18.dp),
          )
        }
      }
    } else {
      items(state.enrollmentRequests, key = { it.request.requestId }) { item ->
        val statusVisual = enrollmentRequestStatusVisual(item.request.status, strings)
        val courseTitle =
          item.course?.title?.get(state.language)
            ?: state.discoverableCourses.firstOrNull { it.id == item.request.courseId }?.title?.get(state.language)
            ?: item.request.courseId
        val groupName =
          item.group?.name?.get(state.language)
            ?: item.request.groupId?.let { gid ->
              state.discoverableGroups.firstOrNull { it.groupId == gid }?.name?.get(state.language)
            }
        val linkedSub: Subscription? =
          item.request.resultingSubscriptionId?.let { subId ->
            state.subscriptions.firstOrNull { it.subscriptionId == subId }
          } ?: item.existingSubscription

        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth().testTag("student_request_card_${item.request.requestId}"),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.Rounded.FitnessCenter, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                  Text(
                    text = courseTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  if (groupName != null) {
                    Text(
                      text = groupName,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
              StatusBadge(
                text = statusVisual.first,
                textColor = statusVisual.second,
                backgroundColor = statusVisual.third,
              )
            }

            if (item.request.studentNote.isNotBlank()) {
              Text(
                text = item.request.studentNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (!item.request.rejectionReason.isNullOrBlank()) {
              Text(
                text = "${strings.rejectionReasonLabel}: ${item.request.rejectionReason}",
                style = MaterialTheme.typography.bodySmall,
                color = StatusAbsent,
              )
            }
            if (item.request.adminNote.isNotBlank()) {
              Text(
                text = "${strings.adminNoteLabel}: ${item.request.adminNote}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              if (
                item.request.status == EnrollmentRequestStatus.PENDING ||
                  item.request.status == EnrollmentRequestStatus.WAITLISTED
              ) {
                OutlinedButton(
                  onClick = {
                    scope.launch {
                      onCancelRequest(item.request.requestId, "").fold(
                        onSuccess = {
                          bannerIsError = false
                          bannerMsg = strings.requestCancelledMsg
                        },
                        onFailure = { err ->
                          bannerIsError = true
                          bannerMsg =
                            (err as? EnrollmentRequestException)?.let { strings.enrollmentErrorMessage(it.code) }
                              ?: strings.errorGenericOperation
                        },
                      )
                    }
                  },
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusAbsent),
                  modifier = Modifier.testTag("cancel_request_btn_${item.request.requestId}"),
                ) {
                  Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(strings.cancelRequestAction)
                }
              }

              if (item.request.status == EnrollmentRequestStatus.APPROVED && linkedSub != null) {
                Button(
                  onClick = { inspectingSubscription = linkedSub },
                  modifier = Modifier.testTag("view_subscription_btn_${item.request.requestId}"),
                ) {
                  Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(strings.viewSubscriptionAction)
                }
              }
            }
          }
        }
      }
    }
  }

  inspectingSubscription?.let { sub ->
    val subStatusVisual = subscriptionStatusVisuals(sub.status, strings)
    val courseTitle =
      state.courses.firstOrNull { it.id == sub.courseId }?.title?.get(state.language)
        ?: state.discoverableCourses.firstOrNull { it.id == sub.courseId }?.title?.get(state.language)
        ?: sub.courseId
    AlertDialog(
      onDismissRequest = { inspectingSubscription = null },
      title = { Text(strings.subscriptionDetailTitle) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = courseTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          StatusBadge(
            text = subStatusVisual.label,
            textColor = subStatusVisual.foreground,
            backgroundColor = subStatusVisual.background,
          )
          HorizontalDivider()
          Text(
            text = "${strings.subscriptionPeriodLabel}: ${strings.formatDateRange(sub.startDateIso, sub.endDateIso)}",
            style = MaterialTheme.typography.bodySmall,
          )
          Text(
            text = "${strings.totalBilledLabel}: ${formatMoney(sub.amount, state.profile.currencySymbol)}",
            style = MaterialTheme.typography.bodySmall,
          )
          Text(
            text = "${strings.paidLabel}: ${formatMoney(sub.paidAmount, state.profile.currencySymbol)}",
            style = MaterialTheme.typography.bodySmall,
            color = StatusPresent,
          )
          Text(
            text = "${strings.remainingLabel}: ${formatMoney(sub.remainingAmount, state.profile.currencySymbol)}",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = if (sub.remainingAmount > 0) StatusExpiring else StatusPresent,
          )
        }
      },
      confirmButton = {
        Button(
          onClick = { inspectingSubscription = null },
          modifier = Modifier.testTag("close_approved_sub_dialog_btn"),
        ) {
          Text(strings.closeLabel)
        }
      },
    )
  }
}
