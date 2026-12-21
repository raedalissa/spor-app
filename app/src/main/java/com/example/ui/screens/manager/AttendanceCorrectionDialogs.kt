package com.example.ui.screens.manager

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.localization.AppStrings
import com.example.model.AcademyAttendanceLog
import com.example.model.AppLanguage
import com.example.model.AttendanceErrorCode
import com.example.model.AttendanceOperationException
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.GeneralAttendanceStatus
import com.example.ui.components.SafeFormDialog
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentContainer
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeneralAttendanceCorrectionDialog(
  log: AcademyAttendanceLog,
  language: AppLanguage,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onSubmit:
    suspend (
      attendanceId: String,
      newStatus: GeneralAttendanceStatus,
      newCheckInTime: String,
      newCheckOutTime: String?,
      reason: String,
    ) -> Result<AcademyAttendanceLog>,
  onSaved: (AcademyAttendanceLog) -> Unit,
) {
  val scope = rememberCoroutineScope()
  var selectedStatus by remember(log) { mutableStateOf(log.status) }
  var checkInInput by remember(log) { mutableStateOf(log.checkInTime) }
  var checkOutInput by remember(log) { mutableStateOf(log.checkOutTime ?: "") }
  var reasonInput by remember(log) { mutableStateOf("") }
  var isSubmitting by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  SafeFormDialog(
    onDismissRequest = { if (!isSubmitting) onDismiss() },
    title = strings.correctionDialogTitle,
    icon = {
      Icon(
        imageVector = Icons.Rounded.EditNote,
        contentDescription = strings.correctionDialogTitle,
        tint = MaterialTheme.colorScheme.primary,
      )
    },
    footer = {
      TextButton(
        onClick = onDismiss,
        enabled = !isSubmitting,
        modifier = Modifier.testTag("corr_cancel_button"),
      ) {
        Text(strings.cancelLabel)
      }
      Spacer(modifier = Modifier.width(8.dp))
      Button(
        onClick = {
          if (reasonInput.isBlank()) {
            errorMsg = strings.attendanceErrorMessage(AttendanceErrorCode.REASON_REQUIRED)
            return@Button
          }
          isSubmitting = true
          errorMsg = null
          scope.launch {
            val res =
              onSubmit(
                log.attendanceId,
                selectedStatus,
                checkInInput,
                if (selectedStatus == GeneralAttendanceStatus.OPEN) null else checkOutInput,
                reasonInput,
              )
            isSubmitting = false
            res.fold(
              onSuccess = { updated -> onSaved(updated) },
              onFailure = { err ->
                val code = (err as? AttendanceOperationException)?.code
                errorMsg =
                  if (code != null) strings.attendanceErrorMessage(code)
                  else strings.errorGenericOperation
              },
            )
          }
        },
        enabled = !isSubmitting,
        modifier = Modifier.testTag("corr_save_button"),
      ) {
        if (isSubmitting) {
          CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
          Spacer(modifier = Modifier.width(6.dp))
        }
        Text(strings.saveLabel)
      }
    },
  ) {
    Text(
      text = "${log.studentNameSnapshot.get(language)} • ${log.dateIso}",
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
    )

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      FilterChip(
        selected = selectedStatus == GeneralAttendanceStatus.OPEN,
        onClick = {
          selectedStatus = GeneralAttendanceStatus.OPEN
          errorMsg = null
        },
        label = { Text(strings.openAttendanceBadge) },
        modifier = Modifier.testTag("corr_status_open"),
      )
      FilterChip(
        selected = selectedStatus == GeneralAttendanceStatus.COMPLETED,
        onClick = {
          selectedStatus = GeneralAttendanceStatus.COMPLETED
          errorMsg = null
        },
        label = { Text(strings.completedAttendanceBadge) },
        modifier = Modifier.testTag("corr_status_completed"),
      )
    }

    OutlinedTextField(
      value = checkInInput,
      onValueChange = {
        checkInInput = it
        errorMsg = null
      },
      label = { Text(strings.correctionCheckInLabel) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("corr_checkin_input"),
    )

    if (selectedStatus == GeneralAttendanceStatus.COMPLETED) {
      OutlinedTextField(
        value = checkOutInput,
        onValueChange = {
          checkOutInput = it
          errorMsg = null
        },
        label = { Text(strings.correctionCheckOutLabel) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("corr_checkout_input"),
      )
    }

    OutlinedTextField(
      value = reasonInput,
      onValueChange = {
        reasonInput = it
        errorMsg = null
      },
      label = { Text(strings.reasonRequiredLabel) },
      minLines = 2,
      maxLines = 4,
      modifier = Modifier.fillMaxWidth().testTag("corr_reason_input"),
    )

    if (errorMsg != null) {
      CorrectionErrorBox(message = errorMsg.orEmpty())
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CourseAttendanceCorrectionDialog(
  record: AttendanceRecord,
  language: AppLanguage,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onSubmit:
    suspend (
      recordId: String,
      newStatus: AttendanceStatus,
      newCheckInTime: String,
      reason: String,
    ) -> Result<AttendanceRecord>,
  onSaved: (AttendanceRecord) -> Unit,
) {
  val scope = rememberCoroutineScope()
  var selectedStatus by remember(record) { mutableStateOf(record.status) }
  var checkInInput by remember(record) {
    mutableStateOf(if (record.checkInTime == "--:--") "18:45" else record.checkInTime)
  }
  var reasonInput by remember(record) { mutableStateOf("") }
  var isSubmitting by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  SafeFormDialog(
    onDismissRequest = { if (!isSubmitting) onDismiss() },
    title = strings.correctionDialogTitle,
    icon = {
      Icon(
        imageVector = Icons.Rounded.EditNote,
        contentDescription = strings.correctionDialogTitle,
        tint = MaterialTheme.colorScheme.primary,
      )
    },
    footer = {
      TextButton(
        onClick = onDismiss,
        enabled = !isSubmitting,
        modifier = Modifier.testTag("corr_cancel_button"),
      ) {
        Text(strings.cancelLabel)
      }
      Spacer(modifier = Modifier.width(8.dp))
      Button(
        onClick = {
          if (reasonInput.isBlank()) {
            errorMsg = strings.attendanceErrorMessage(AttendanceErrorCode.REASON_REQUIRED)
            return@Button
          }
          isSubmitting = true
          errorMsg = null
          scope.launch {
            val res = onSubmit(record.recordId, selectedStatus, checkInInput, reasonInput)
            isSubmitting = false
            res.fold(
              onSuccess = { updated -> onSaved(updated) },
              onFailure = { err ->
                val code = (err as? AttendanceOperationException)?.code
                errorMsg =
                  if (code != null) strings.attendanceErrorMessage(code)
                  else strings.errorGenericOperation
              },
            )
          }
        },
        enabled = !isSubmitting,
        modifier = Modifier.testTag("corr_save_button"),
      ) {
        if (isSubmitting) {
          CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
          Spacer(modifier = Modifier.width(6.dp))
        }
        Text(strings.saveLabel)
      }
    },
  ) {
    Text(
      text = "${record.studentNameSnapshot.get(language)} • ${record.courseTitleSnapshot.get(language)}",
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
    )

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      FilterChip(
        selected = selectedStatus == AttendanceStatus.PRESENT,
        onClick = {
          selectedStatus = AttendanceStatus.PRESENT
          errorMsg = null
        },
        label = { Text(strings.statusPresent) },
        modifier = Modifier.testTag("corr_course_present"),
      )
      FilterChip(
        selected = selectedStatus == AttendanceStatus.LATE,
        onClick = {
          selectedStatus = AttendanceStatus.LATE
          errorMsg = null
        },
        label = { Text(strings.lateStatusBadge) },
        modifier = Modifier.testTag("corr_course_late"),
      )
      FilterChip(
        selected = selectedStatus == AttendanceStatus.ABSENT,
        onClick = {
          selectedStatus = AttendanceStatus.ABSENT
          errorMsg = null
        },
        label = { Text(strings.absentStatusBadge) },
        modifier = Modifier.testTag("corr_course_absent"),
      )
      FilterChip(
        selected = selectedStatus == AttendanceStatus.PENDING,
        onClick = {
          selectedStatus = AttendanceStatus.PENDING
          errorMsg = null
        },
        label = { Text(strings.statusPendingLabel) },
        modifier = Modifier.testTag("corr_course_pending"),
      )
    }

    if (selectedStatus != AttendanceStatus.ABSENT && selectedStatus != AttendanceStatus.PENDING) {
      OutlinedTextField(
        value = checkInInput,
        onValueChange = {
          checkInInput = it
          errorMsg = null
        },
        label = { Text(strings.correctionCheckInLabel) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("corr_checkin_input"),
      )
    }

    OutlinedTextField(
      value = reasonInput,
      onValueChange = {
        reasonInput = it
        errorMsg = null
      },
      label = { Text(strings.reasonRequiredLabel) },
      minLines = 2,
      maxLines = 4,
      modifier = Modifier.fillMaxWidth().testTag("corr_reason_input"),
    )

    if (errorMsg != null) {
      CorrectionErrorBox(message = errorMsg.orEmpty())
    }
  }
}

@Composable
private fun CorrectionErrorBox(message: String) {
  Surface(
    color = StatusAbsentContainer,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, StatusAbsent.copy(alpha = 0.5f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.ErrorOutline,
        contentDescription = null,
        tint = StatusAbsent,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = message,
        style = MaterialTheme.typography.bodySmall,
        color = StatusAbsent,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.testTag("corr_error_text"),
      )
    }
  }
}
