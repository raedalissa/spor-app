package com.example.ui.screens.student

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.domain.QrTokenCodec
import com.example.localization.AppStrings
import com.example.model.AcademyAttendanceLog
import com.example.model.AttendanceErrorCode
import com.example.model.AttendanceOperationException
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.GeneralAttendanceStatus
import com.example.model.QrTokenType
import com.example.model.SmartQrScanResult
import com.example.ui.components.QrScannerDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentContainer
import com.example.ui.viewmodel.AcademyUiState

@Composable
fun StudentAttendanceScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onCheckInQr: suspend (String) -> Result<AcademyAttendanceLog>,
  onCheckOutQr: suspend (String) -> Result<AcademyAttendanceLog>,
  modifier: Modifier = Modifier,
  onScanCourseQr: (suspend (String) -> Result<AttendanceRecord>)? = null,
  onScanSmartQr: (suspend (String) -> Result<SmartQrScanResult>)? = null,
  openScannerNonce: Int = 0,
) {
  var isScannerOpen by remember { mutableStateOf(openScannerNonce > 0) }
  var feedbackMessage by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(openScannerNonce) {
    if (openScannerNonce > 0) {
      isScannerOpen = true
    }
  }

  val openLog = state.activeStudentOpenAttendance

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("student_attendance_list"),
    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Surface(
              shape = MaterialTheme.shapes.small,
              color = MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier.size(42.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.QrCodeScanner,
                contentDescription = strings.studentAttendanceTitle,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(9.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.studentAttendanceTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = strings.studentAttendanceSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          if (openLog != null) {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = StatusPresentContainer.copy(alpha = 0.7f),
              border = BorderStroke(1.dp, StatusPresent.copy(alpha = 0.45f)),
              modifier = Modifier.fillMaxWidth().testTag("student_open_attendance_card"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  StatusBadge(
                    text = strings.openAttendanceBadge,
                    textColor = StatusPresent,
                    backgroundColor = StatusPresentContainer,
                  )
                  Text(
                    text = "${strings.checkInTimeLabel}: ${QrTokenCodec.formatEpochToDateTimeHhMmSs(openLog.checkInEpochMs)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
                Icon(
                  imageVector = Icons.Rounded.Schedule,
                  contentDescription = null,
                  tint = StatusPresent,
                )
              }
            }
          } else {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
              modifier = Modifier.fillMaxWidth().testTag("student_no_open_attendance_card"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.History,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = strings.noOpenSessionHint,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          Button(
            onClick = { isScannerOpen = true },
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
            modifier =
              Modifier.fillMaxWidth()
                .height(54.dp)
                .minimumInteractiveComponentSize()
                .testTag("student_smart_qr_scan_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.QrCodeScanner,
              contentDescription = strings.smartQrScanAction,
              modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = strings.smartQrScanAction,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              fontWeight = FontWeight.Bold,
            )
          }

          if (feedbackMessage != null) {
            Surface(
              shape = MaterialTheme.shapes.small,
              color = StatusPresentContainer,
              border = BorderStroke(1.dp, StatusPresent.copy(alpha = 0.4f)),
              modifier = Modifier.fillMaxWidth().testTag("student_attendance_feedback_banner"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  tint = StatusPresent,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = feedbackMessage.orEmpty(),
                  style = MaterialTheme.typography.bodySmall,
                  color = StatusPresent,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }
    }

    item {
      SectionHeader(title = strings.attendanceHistoryTitle)
    }

    if (state.academyAttendanceLogs.isEmpty()) {
      item {
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = strings.noGeneralAttendanceYet,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      items(state.academyAttendanceLogs, key = { it.attendanceId }) { log ->
        StudentGeneralAttendanceCard(log = log, strings = strings)
      }
    }
  }

  if (isScannerOpen) {
    QrScannerDialog<SmartQrScanResult>(
      operationType = null,
      strings = strings,
      autoRequestPermission = true,
      onDismiss = { isScannerOpen = false },
      onSubmitQrCode = { code ->
        if (onScanSmartQr != null) {
          onScanSmartQr(code)
        } else {
          val parsed =
            QrTokenCodec.parsePayload(code)
              ?: return@QrScannerDialog Result.failure(
                AttendanceOperationException(AttendanceErrorCode.INVALID_QR_FORMAT),
              )
          when (parsed.tokenType) {
            QrTokenType.ACADEMY_CHECK_IN ->
              onCheckInQr(code).map { SmartQrScanResult.AcademyCheckIn(it) }
            QrTokenType.ACADEMY_CHECK_OUT ->
              onCheckOutQr(code).map { SmartQrScanResult.AcademyCheckOut(it) }
            QrTokenType.COURSE_ATTENDANCE, QrTokenType.SESSION_ATTENDANCE ->
              onScanCourseQr?.invoke(code)?.map { SmartQrScanResult.CourseAttendance(it) }
                ?: Result.failure(
                  AttendanceOperationException(AttendanceErrorCode.COURSE_QR_DISABLED),
                )
          }
        }
      },
      onSuccess = { scanResult ->
        isScannerOpen = false
        feedbackMessage =
          when (scanResult) {
            is SmartQrScanResult.AcademyCheckIn ->
              "${strings.checkInSuccessMsg} (${QrTokenCodec.formatEpochToDateTimeHhMmSs(scanResult.log.checkInEpochMs)})"
            is SmartQrScanResult.AcademyCheckOut -> {
              val epoch = scanResult.log.checkOutEpochMs ?: scanResult.log.checkInEpochMs
              "${strings.checkOutSuccessMsg} (${QrTokenCodec.formatEpochToDateTimeHhMmSs(epoch)})"
            }
            is SmartQrScanResult.CourseAttendance -> {
              val label =
                if (scanResult.record.status == AttendanceStatus.LATE) {
                  strings.courseAttendanceLateSuccessMsg
                } else {
                  strings.courseAttendancePresentSuccessMsg
                }
              "$label (${QrTokenCodec.formatEpochToDateTimeHhMmSs(scanResult.record.recordedAtEpochMs)})"
            }
          }
      },
    )
  }
}

@Composable
private fun StudentGeneralAttendanceCard(
  log: AcademyAttendanceLog,
  strings: AppStrings,
) {
  val isOpen = log.status == GeneralAttendanceStatus.OPEN
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
    modifier = Modifier.fillMaxWidth().testTag("student_att_log_${log.attendanceId}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = log.dateIso,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        StatusBadge(
          text = if (isOpen) strings.openAttendanceBadge else strings.completedAttendanceBadge,
          textColor = if (isOpen) MaterialTheme.colorScheme.primary else StatusPresent,
          backgroundColor =
            if (isOpen) MaterialTheme.colorScheme.primaryContainer else StatusPresentContainer,
        )
      }

      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        val checkInDisplay = QrTokenCodec.formatEpochToDateTimeHhMmSs(log.checkInEpochMs)
        val checkOutDisplay =
          log.checkOutEpochMs?.let { QrTokenCodec.formatEpochToDateTimeHhMmSs(it) }
            ?: log.checkOutTime
            ?: "—"
        Text(
          text = "${strings.checkInTimeLabel}: $checkInDisplay",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "${strings.checkOutTimeLabel}: $checkOutDisplay",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (!log.correctionReason.isNullOrBlank()) {
        Text(
          text = "${strings.manualCorrectionAction}: ${log.correctionReason}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.secondary,
        )
      }
    }
  }
}
