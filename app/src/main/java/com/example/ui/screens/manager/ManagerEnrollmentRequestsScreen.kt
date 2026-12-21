package com.example.ui.screens.manager

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import com.example.model.CourseEnrollmentRequest
import com.example.model.CourseEnrollmentRequestItem
import com.example.model.EnrollmentRequestStatus
import com.example.ui.components.StatusBadge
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
fun ManagerEnrollmentRequestsScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onApproveRequest: suspend (requestId: String, groupIdOverride: String?, adminNote: String) -> Result<CourseEnrollmentRequest>,
  onRejectRequest: suspend (requestId: String, reason: String, adminNote: String) -> Result<CourseEnrollmentRequest>,
  onWaitlistRequest: suspend (requestId: String, adminNote: String) -> Result<CourseEnrollmentRequest>,
  onCancelRequest: suspend (requestId: String, reason: String) -> Result<CourseEnrollmentRequest>,
  onMarkNotificationRead: (String) -> Unit,
  onMarkAllNotificationsRead: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scope = rememberCoroutineScope()
  var searchQuery by remember { mutableStateOf("") }
  var statusFilter by remember { mutableStateOf<EnrollmentRequestStatus?>(null) }
  var bannerMsg by remember { mutableStateOf<String?>(null) }
  var bannerIsError by remember { mutableStateOf(false) }

  var approvingItem by remember { mutableStateOf<CourseEnrollmentRequestItem?>(null) }
  var rejectingItem by remember { mutableStateOf<CourseEnrollmentRequestItem?>(null) }
  var actionNote by remember { mutableStateOf("") }
  var rejectionReason by remember { mutableStateOf("") }

  val filteredRequests =
    remember(state.enrollmentRequests, searchQuery, statusFilter) {
      val q = searchQuery.trim().lowercase()
      state.enrollmentRequests.filter { item ->
        val matchesStatus = statusFilter == null || item.request.status == statusFilter
        val matchesQuery =
          q.isEmpty() ||
            (item.student?.name?.ar?.lowercase()?.contains(q) == true) ||
            (item.student?.name?.tr?.lowercase()?.contains(q) == true) ||
            (item.course?.title?.ar?.lowercase()?.contains(q) == true) ||
            (item.course?.title?.tr?.lowercase()?.contains(q) == true) ||
            item.request.studentId.lowercase().contains(q)
        matchesStatus && matchesQuery
      }
    }

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("manager_enrollment_requests_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Section-scoped Notifications Panel
    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth().testTag("manager_requests_notifications_card"),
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
              Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "${strings.sectionNotificationsTitle} (${state.unreadEnrollmentNotificationCount})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
            }
            if (state.unreadEnrollmentNotificationCount > 0) {
              TextButton(
                onClick = onMarkAllNotificationsRead,
                modifier = Modifier.testTag("mark_all_req_notifications_read"),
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
          modifier = Modifier.fillMaxWidth().testTag("manager_requests_feedback_banner"),
        ) {
          Text(
            text = bannerMsg.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = if (bannerIsError) StatusAbsent else StatusPresent,
            modifier = Modifier.padding(12.dp),
          )
        }
      }
    }

    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        label = { Text(strings.searchHint) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("requests_search_input"),
      )
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = statusFilter == null,
          onClick = { statusFilter = null },
          label = { Text("${strings.allLabel} (${state.enrollmentRequests.size})") },
        )
        listOf(
          EnrollmentRequestStatus.PENDING to strings.requestStatusPending,
          EnrollmentRequestStatus.WAITLISTED to strings.requestStatusWaitlisted,
          EnrollmentRequestStatus.APPROVED to strings.requestStatusApproved,
          EnrollmentRequestStatus.REJECTED to strings.requestStatusRejected,
          EnrollmentRequestStatus.CANCELLED to strings.requestStatusCancelled,
        ).forEach { (st, lbl) ->
          FilterChip(
            selected = statusFilter == st,
            onClick = { statusFilter = st },
            label = { Text(lbl) },
          )
        }
      }
    }

    if (filteredRequests.isEmpty()) {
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
      items(filteredRequests, key = { it.request.requestId }) { item ->
        val statusVisual = enrollmentRequestStatusVisual(item.request.status, strings)
        val studentName =
          if (state.language == com.example.model.AppLanguage.AR) {
            item.student?.name?.ar ?: item.request.studentId
          } else {
            item.student?.name?.tr ?: item.request.studentId
          }
        val courseTitle = item.course?.title?.get(state.language) ?: item.request.courseId
        val groupName = item.group?.name?.get(state.language)

        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth().testTag("manager_request_card_${item.request.requestId}"),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = studentName,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = courseTitle + (if (groupName != null) " • $groupName" else ""),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.SemiBold,
                )
              }
              StatusBadge(
                text = statusVisual.first,
                textColor = statusVisual.second,
                backgroundColor = statusVisual.third,
              )
            }

            Text(
              text = "${strings.spotsLabel}: ${item.groupEnrolledCount}/${item.groupCapacity}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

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

            if (
              item.request.status == EnrollmentRequestStatus.PENDING ||
                item.request.status == EnrollmentRequestStatus.WAITLISTED
            ) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Button(
                  onClick = {
                    actionNote = ""
                    approvingItem = item
                  },
                  modifier = Modifier.testTag("approve_request_${item.request.requestId}"),
                ) {
                  Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(strings.approveRequestAction)
                }
                if (item.request.status == EnrollmentRequestStatus.PENDING) {
                  OutlinedButton(
                    onClick = {
                      scope.launch {
                        onWaitlistRequest(item.request.requestId, "").fold(
                          onSuccess = {
                            bannerIsError = false
                            bannerMsg = strings.requestWaitlistedMsg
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
                    modifier = Modifier.testTag("waitlist_request_${item.request.requestId}"),
                  ) {
                    Icon(Icons.Rounded.HourglassTop, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.waitlistRequestAction)
                  }
                }
                OutlinedButton(
                  onClick = {
                    rejectionReason = ""
                    actionNote = ""
                    rejectingItem = item
                  },
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusAbsent),
                  modifier = Modifier.testTag("reject_request_${item.request.requestId}"),
                ) {
                  Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(strings.rejectRequestAction)
                }
              }
            }
          }
        }
      }
    }
  }

  approvingItem?.let { target ->
    AlertDialog(
      onDismissRequest = { approvingItem = null },
      title = { Text(strings.approveRequestAction) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "${target.course?.title?.get(state.language).orEmpty()} (${target.groupEnrolledCount}/${target.groupCapacity})",
            style = MaterialTheme.typography.bodyMedium,
          )
          OutlinedTextField(
            value = actionNote,
            onValueChange = { actionNote = it },
            label = { Text(strings.adminNoteLabel) },
            singleLine = false,
            modifier = Modifier.fillMaxWidth().testTag("approve_admin_note_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            scope.launch {
              onApproveRequest(target.request.requestId, target.request.groupId, actionNote.trim()).fold(
                onSuccess = {
                  bannerIsError = false
                  bannerMsg = strings.requestApprovedMsg
                  approvingItem = null
                },
                onFailure = { err ->
                  bannerIsError = true
                  bannerMsg =
                    (err as? EnrollmentRequestException)?.let { strings.enrollmentErrorMessage(it.code) }
                      ?: strings.errorGenericOperation
                  approvingItem = null
                },
              )
            }
          },
          modifier = Modifier.testTag("confirm_approve_request_btn"),
        ) {
          Text(strings.approveRequestAction)
        }
      },
      dismissButton = {
        TextButton(onClick = { approvingItem = null }) { Text(strings.cancelLabel) }
      },
    )
  }

  rejectingItem?.let { target ->
    AlertDialog(
      onDismissRequest = { rejectingItem = null },
      title = { Text(strings.rejectRequestAction) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = rejectionReason,
            onValueChange = { rejectionReason = it },
            label = { Text("${strings.rejectionReasonLabel} *") },
            modifier = Modifier.fillMaxWidth().testTag("reject_reason_input"),
          )
          OutlinedTextField(
            value = actionNote,
            onValueChange = { actionNote = it },
            label = { Text(strings.adminNoteLabel) },
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          enabled = rejectionReason.isNotBlank(),
          onClick = {
            scope.launch {
              onRejectRequest(target.request.requestId, rejectionReason.trim(), actionNote.trim()).fold(
                onSuccess = {
                  bannerIsError = false
                  bannerMsg = strings.requestRejectedMsg
                  rejectingItem = null
                },
                onFailure = { err ->
                  bannerIsError = true
                  bannerMsg =
                    (err as? EnrollmentRequestException)?.let { strings.enrollmentErrorMessage(it.code) }
                      ?: strings.errorGenericOperation
                  rejectingItem = null
                },
              )
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = StatusAbsent),
          modifier = Modifier.testTag("confirm_reject_request_btn"),
        ) {
          Text(strings.rejectRequestAction)
        }
      },
      dismissButton = {
        TextButton(onClick = { rejectingItem = null }) { Text(strings.cancelLabel) }
      },
    )
  }
}

fun enrollmentRequestStatusVisual(
  status: EnrollmentRequestStatus,
  strings: AppStrings,
): Triple<String, androidx.compose.ui.graphics.Color, androidx.compose.ui.graphics.Color> =
  when (status) {
    EnrollmentRequestStatus.PENDING ->
      Triple(strings.requestStatusPending, StatusExpiring, StatusExpiringContainer)
    EnrollmentRequestStatus.WAITLISTED ->
      Triple(strings.requestStatusWaitlisted, StatusExpiring, StatusExpiringContainer)
    EnrollmentRequestStatus.APPROVED ->
      Triple(strings.requestStatusApproved, StatusPresent, StatusPresentContainer)
    EnrollmentRequestStatus.REJECTED ->
      Triple(strings.requestStatusRejected, StatusAbsent, StatusAbsentContainer)
    EnrollmentRequestStatus.CANCELLED ->
      Triple(strings.requestStatusCancelled, StatusAbsent, StatusAbsentContainer)
  }
