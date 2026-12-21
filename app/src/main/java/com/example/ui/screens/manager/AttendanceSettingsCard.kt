package com.example.ui.screens.manager

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.AppStrings
import com.example.model.AttendanceSettings
import com.example.model.CourseQrTokenBlueprint
import com.example.ui.components.QrCodeTools
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentContainer
import com.example.ui.viewmodel.AcademyUiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttendanceSettingsSectionCard(
  state: AcademyUiState,
  strings: AppStrings,
  onSaveAttendanceSettings: suspend (AttendanceSettings) -> Result<AttendanceSettings>,
  onPrepareCourseQr: suspend (courseId: String, sessionId: String?) -> Result<CourseQrTokenBlueprint>,
  initiallyExpanded: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val initial = state.attendanceSettings

  var expanded by remember { mutableStateOf(initiallyExpanded) }
  var courseAttEnabled by remember { mutableStateOf(initial.courseAttendanceEnabled) }
  var courseQrEnabled by remember { mutableStateOf(initial.courseQrEnabled) }
  var coachCanRecord by remember { mutableStateOf(initial.coachCanRecordCourseAttendance) }
  var coachCanEdit by remember { mutableStateOf(initial.coachCanEditCourseAttendance) }
  var graceMinutes by remember { mutableIntStateOf(initial.lateGraceMinutes) }
  var selectedCourseId by remember { mutableStateOf(state.courses.firstOrNull()?.id.orEmpty()) }
  var feedback by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(initial) {
    courseAttEnabled = initial.courseAttendanceEnabled
    courseQrEnabled = initial.courseQrEnabled
    coachCanRecord = initial.coachCanRecordCourseAttendance
    coachCanEdit = initial.coachCanEditCourseAttendance
    graceMinutes = initial.lateGraceMinutes
  }

  val summaryLine =
    if (state.language == com.example.model.AppLanguage.AR) {
      val st = if (courseAttEnabled) "حضور الكورسات مفعّل" else "حضور الكورسات متوقف"
      "$st • مهلة التأخير: $graceMinutes د"
    } else {
      val st = if (courseAttEnabled) "Kurs yoklaması açık" else "Kurs yoklaması kapalı"
      "$st • Gecikme toleransı: $graceMinutes dk"
    }

  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
    modifier = modifier.fillMaxWidth().testTag("attendance_settings_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clickable { expanded = !expanded }
            .testTag("attendance_settings_toggle"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Rounded.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Column {
            Text(
              text = strings.attendanceSettingsTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = summaryLine,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Icon(
          imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      AnimatedVisibility(visible = expanded) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {

      SettingToggleRow(
        label = strings.enableCourseAttendanceLabel,
        checked = courseAttEnabled,
        onCheckedChange = { courseAttEnabled = it },
        testTag = "att_setting_course_enabled",
      )
      SettingToggleRow(
        label = strings.enableCourseQrLabel,
        checked = courseQrEnabled,
        onCheckedChange = { courseQrEnabled = it },
        testTag = "att_setting_course_qr_enabled",
      )
      SettingToggleRow(
        label = strings.coachCanRecordAttendanceLabel,
        checked = coachCanRecord,
        onCheckedChange = { coachCanRecord = it },
        testTag = "att_setting_coach_record",
      )
      SettingToggleRow(
        label = strings.coachCanEditAttendanceLabel,
        checked = coachCanEdit,
        onCheckedChange = { coachCanEdit = it },
        testTag = "att_setting_coach_edit",
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(text = strings.lateGraceMinutesLabel, style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = { graceMinutes = (graceMinutes - 1).coerceAtLeast(0) },
            modifier = Modifier.testTag("att_setting_grace_minus"),
          ) {
            Icon(Icons.Rounded.Remove, contentDescription = "-")
          }
          Text(
            text = "$graceMinutes",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.testTag("att_setting_grace_value"),
          )
          IconButton(
            onClick = { graceMinutes = (graceMinutes + 1).coerceAtMost(120) },
            modifier = Modifier.testTag("att_setting_grace_plus"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = "+")
          }
        }
      }

      Button(
        onClick = {
          scope.launch {
            onSaveAttendanceSettings(
              AttendanceSettings(
                centerId = state.activeCenterId,
                courseAttendanceEnabled = courseAttEnabled,
                courseQrEnabled = courseQrEnabled,
                coachCanRecordCourseAttendance = coachCanRecord,
                coachCanEditCourseAttendance = coachCanEdit,
                lateGraceMinutes = graceMinutes,
              ),
            ).onSuccess {
              feedback = strings.attendanceSettingsSaved
            }
          }
        },
        modifier = Modifier.fillMaxWidth().testTag("att_settings_save_btn"),
      ) {
        Text(strings.saveLabel)
      }

      if (feedback != null) {
        Surface(
          shape = MaterialTheme.shapes.small,
          color = StatusPresentContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusPresent, modifier = Modifier.size(16.dp))
            Text(feedback.orEmpty(), color = StatusPresent, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
          }
        }
      }

      if (state.courses.isNotEmpty() && courseAttEnabled && courseQrEnabled) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          state.courses.forEach { course ->
            FilterChip(
              selected = selectedCourseId == course.id,
              onClick = { selectedCourseId = course.id },
              label = { Text(course.title.get(state.language), maxLines = 1) },
            )
          }
        }
        OutlinedButton(
          onClick = {
            val cid = selectedCourseId.ifBlank { state.courses.firstOrNull()?.id.orEmpty() }
            if (cid.isNotBlank()) {
              scope.launch {
                onPrepareCourseQr(cid, null).onSuccess { blueprint ->
                  val courseTitle =
                    state.courses.firstOrNull { it.id == cid }?.title?.get(state.language) ?: cid
                  QrCodeTools.printQrPoster(
                    context = context,
                    jobName = "AKD-Course-QR-$cid",
                    academyName = state.profile.displayName(state.language),
                    title = courseTitle,
                    subtitle = strings.scanCourseQrAction,
                    payload = blueprint.payload,
                  )
                }
              }
            }
          },
          modifier = Modifier.fillMaxWidth().testTag("att_generate_course_qr_btn"),
        ) {
          Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(strings.generateCourseQrAction)
        }
      }
      }
      }
    }
  }
}

@Composable
private fun SettingToggleRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      modifier = Modifier.weight(1f).padding(end = 8.dp),
    )
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}
