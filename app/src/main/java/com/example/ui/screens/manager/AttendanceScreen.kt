package com.example.ui.screens.manager

import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.QrTokenCodec
import com.example.domain.RegistrationDateCalculator
import com.example.localization.AppStrings
import com.example.model.AcademyAttendanceLog
import com.example.model.AcademyQrPair
import com.example.model.AppLanguage
import com.example.model.AttendanceAuditLog
import com.example.model.AttendanceRecord
import com.example.model.AttendanceSettings
import com.example.model.AttendanceStatus
import com.example.model.CourseQrTokenBlueprint
import com.example.model.GeneralAttendanceStatus
import com.example.model.QrTokenType
import com.example.ui.components.AttendancePdfReportGenerator
import com.example.ui.components.AttendanceReportPeriod
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.QrCodeTools
import com.example.ui.components.StatusBadge
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentContainer
import com.example.ui.theme.StatusLate
import com.example.ui.theme.StatusLateContainer
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentContainer
import com.example.ui.viewmodel.AcademyUiState
import kotlinx.coroutines.launch

private enum class AttendanceManagerMode {
  GENERAL,
  COURSES,
  AUDIT,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttendanceScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onUpdateStatus: (String, AttendanceStatus) -> Unit,
  onMarkAllPresent: () -> Unit,
  onCorrectGeneralAttendance:
    suspend (
      attendanceId: String,
      newStatus: GeneralAttendanceStatus,
      newCheckInTime: String,
      newCheckOutTime: String?,
      reason: String,
    ) -> Result<AcademyAttendanceLog> = { _, _, _, _, _ ->
    Result.failure(IllegalStateException("Correction handler unavailable"))
  },
  onCorrectCourseAttendance:
    suspend (
      recordId: String,
      newStatus: AttendanceStatus,
      newCheckInTime: String,
      reason: String,
    ) -> Result<AttendanceRecord> = { _, _, _, _ ->
    Result.failure(IllegalStateException("Course correction handler unavailable"))
  },
  onSaveAttendanceSettings: (suspend (AttendanceSettings) -> Result<AttendanceSettings>)? = null,
  onPrepareCourseQr: (suspend (courseId: String, sessionId: String?) -> Result<CourseQrTokenBlueprint>)? = null,
  onEnsureQrReady: () -> Unit = {},
  onRegenerateQrToken: suspend (QrTokenType) -> Result<AcademyQrPair> = {
    Result.failure(IllegalStateException("QR regeneration unavailable"))
  },
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val canManageQr = state.permissions.canManageAcademySettings
  var qrExpanded by remember { mutableStateOf(true) }
  var qrFeedback by remember { mutableStateOf<String?>(null) }
  var pendingRegenerateType by remember { mutableStateOf<QrTokenType?>(null) }

  SideEffect {
    Log.i(
      "SettingsQrDiag",
      "AttendanceScreen_COMPOSE: activeUserId=${state.activeUserId}, currentRole=${state.currentRole}, activeCenterId=${state.activeCenterId}, canManageAcademySettings=$canManageQr, hasQr=${state.academyQrPair != null}",
    )
  }

  LaunchedEffect(canManageQr, state.academyQrPair, state.qrLoading, state.qrLoadError) {
    if (canManageQr && state.academyQrPair == null && !state.qrLoading && state.qrLoadError == null) {
      onEnsureQrReady()
    }
  }

  val saveCheckInLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("image/png"),
      onResult = { uri ->
        val pair = state.academyQrPair ?: return@rememberLauncherForActivityResult
        if (uri != null) {
          val payload = pair.checkInPayload
          val result =
            QrCodeTools.writeQrPosterPngToUri(
              context = context,
              uri = uri,
              academyName = state.profile.displayName(state.language),
              title = strings.checkInQrTitle,
              subtitle = "${strings.qrTokenStatusActive} • ${state.profile.displayCity(state.language)}",
              payload = payload,
            )
          qrFeedback =
            if (result.isSuccess) strings.qrSavedSuccess else strings.errorGenericOperation
        }
      },
    )

  val saveCheckOutLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("image/png"),
      onResult = { uri ->
        val pair = state.academyQrPair ?: return@rememberLauncherForActivityResult
        if (uri != null) {
          val payload = pair.checkOutPayload
          val result =
            QrCodeTools.writeQrPosterPngToUri(
              context = context,
              uri = uri,
              academyName = state.profile.displayName(state.language),
              title = strings.checkOutQrTitle,
              subtitle = "${strings.qrTokenStatusActive} • ${state.profile.displayCity(state.language)}",
              payload = payload,
            )
          qrFeedback =
            if (result.isSuccess) strings.qrSavedSuccess else strings.errorGenericOperation
        }
      },
    )
  var selectedMode by remember { mutableStateOf(AttendanceManagerMode.GENERAL) }
  var searchQuery by remember { mutableStateOf("") }
  var appliedFilters by remember { mutableStateOf(AttendanceFilterState()) }
  var showFiltersSheet by remember { mutableStateOf(false) }
  var selectedStatusFilter by remember { mutableStateOf<AttendanceStatus?>(null) }
  var showReportDialog by remember { mutableStateOf(false) }
  var editingGeneralLog by remember { mutableStateOf<AcademyAttendanceLog?>(null) }
  var editingCourseRecord by remember { mutableStateOf<AttendanceRecord?>(null) }
  var bannerMessage by remember { mutableStateOf<String?>(null) }

  val todayIso = remember { RegistrationDateCalculator.todayIso() }
  val metrics = state.attendanceDashboardMetrics
  val studentById = remember(state.students) { state.students.associateBy { it.id } }
  val enrollmentsByStudent =
    remember(state.enrollments) { state.enrollments.groupBy { it.studentId } }

  val filteredGeneralLogs =
    remember(
      state.academyAttendanceLogs,
      searchQuery,
      appliedFilters,
      studentById,
      enrollmentsByStudent,
      todayIso,
    ) {
      val q = searchQuery.trim().lowercase()
      state.academyAttendanceLogs.filter { log ->
        val matchesDate = appliedFilters.matchesDate(log.dateIso, todayIso)
        val stu = studentById[log.studentId]
        val stuEnrollments = enrollmentsByStudent[log.studentId].orEmpty()
        val courseFilter = appliedFilters.courseId
        val groupFilter = appliedFilters.groupId
        val matchesCourse =
          courseFilter == null ||
            log.courseId == courseFilter ||
            stu?.primaryCourse?.courseId == courseFilter ||
            stuEnrollments.any { it.courseId == courseFilter }
        val matchesGroup =
          groupFilter == null ||
            stu?.primaryGroup?.groupId == groupFilter ||
            stuEnrollments.any { it.groupId == groupFilter }
        val matchesQuery =
          q.isEmpty() ||
            log.studentNameSnapshot.ar.lowercase().contains(q) ||
            log.studentNameSnapshot.tr.lowercase().contains(q) ||
            log.studentId.lowercase().contains(q) ||
            (stu?.student?.nationalId?.lowercase()?.contains(q) == true) ||
            log.dateIso.contains(q)
        matchesDate && matchesCourse && matchesGroup && matchesQuery
      }
    }

  val courseRecordsMatchingFilters =
    remember(
      state.attendance,
      searchQuery,
      appliedFilters,
      studentById,
      enrollmentsByStudent,
      todayIso,
    ) {
      val q = searchQuery.trim().lowercase()
      val courseFilter = appliedFilters.courseId
      val groupFilter = appliedFilters.groupId
      state.attendance
        .filter { record ->
          val stu = studentById[record.studentId]
          val stuEnrollments = enrollmentsByStudent[record.studentId].orEmpty()
          val matchesDate = appliedFilters.matchesDate(record.dateIso, todayIso)
          val matchesCourse = courseFilter == null || record.courseId == courseFilter
          val matchesGroup =
            groupFilter == null ||
              record.groupId == groupFilter ||
              stu?.primaryGroup?.groupId == groupFilter ||
              stuEnrollments.any { it.groupId == groupFilter }
          val matchesQuery =
            q.isEmpty() ||
              record.studentNameSnapshot.ar.lowercase().contains(q) ||
              record.studentNameSnapshot.tr.lowercase().contains(q) ||
              record.courseTitleSnapshot.ar.lowercase().contains(q) ||
              record.courseTitleSnapshot.tr.lowercase().contains(q) ||
              record.studentId.lowercase().contains(q)
          matchesDate && matchesCourse && matchesGroup && matchesQuery
        }
        .distinctBy { "${it.studentId}:${it.courseId}:${it.dateIso}" }
    }

  val filteredCourseAttendance =
    remember(courseRecordsMatchingFilters, selectedStatusFilter) {
      if (selectedStatusFilter == null) courseRecordsMatchingFilters
      else courseRecordsMatchingFilters.filter { it.status == selectedStatusFilter }
    }

  val presentStudentsCount =
    remember(courseRecordsMatchingFilters) {
      courseRecordsMatchingFilters
        .filter { it.status == AttendanceStatus.PRESENT }
        .map { it.studentId }
        .distinct()
        .size
    }
  val absentStudentsCount =
    remember(courseRecordsMatchingFilters) {
      courseRecordsMatchingFilters
        .filter { it.status == AttendanceStatus.ABSENT }
        .map { it.studentId }
        .distinct()
        .size
    }
  val lateStudentsCount =
    remember(courseRecordsMatchingFilters) {
      courseRecordsMatchingFilters
        .filter { it.status == AttendanceStatus.LATE }
        .map { it.studentId }
        .distinct()
        .size
    }
  val pendingStudentsCount =
    remember(courseRecordsMatchingFilters) {
      courseRecordsMatchingFilters
        .filter { it.status == AttendanceStatus.PENDING }
        .map { it.studentId }
        .distinct()
        .size
    }

  val filteredAuditLogs =
    remember(state.attendanceAuditLogs, searchQuery, appliedFilters, studentById, todayIso) {
      val q = searchQuery.trim().lowercase()
      state.attendanceAuditLogs.filter { audit ->
        val stu = studentById[audit.studentId]
        val auditDateIso = RegistrationDateCalculator.epochMsToIso(audit.createdAtEpochMs)
        val matchesDate = appliedFilters.matchesDate(auditDateIso, todayIso)
        val matchesQuery =
          q.isEmpty() ||
            audit.reason.lowercase().contains(q) ||
            audit.attendanceId.lowercase().contains(q) ||
            audit.studentId.lowercase().contains(q) ||
            (stu?.student?.name?.ar?.lowercase()?.contains(q) == true) ||
            (stu?.student?.name?.tr?.lowercase()?.contains(q) == true)
        matchesDate && matchesQuery
      }
    }

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("manager_attendance_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 1. Live Attendance KPIs (2x3 / Flow grid)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          KpiMetricCard(
            title = strings.kpiTotalPresentToday,
            value = metrics.totalPresentToday.toString(),
            icon = Icons.Rounded.HowToReg,
            accentColor = StatusPresent,
            containerColor = StatusPresentContainer,
            modifier = Modifier.weight(1f).testTag("kpi_total_present_today"),
          )
          KpiMetricCard(
            title = strings.kpiCurrentlyInside,
            value = metrics.currentlyInsideCount.toString(),
            icon = Icons.Rounded.Login,
            accentColor = MaterialTheme.colorScheme.primary,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.weight(1f).testTag("kpi_currently_inside"),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          KpiMetricCard(
            title = strings.kpiCompletedToday,
            value = metrics.completedTodayCount.toString(),
            icon = Icons.Rounded.TaskAlt,
            accentColor = StatusPresent,
            containerColor = StatusPresentContainer,
            modifier = Modifier.weight(1f).testTag("kpi_completed_today"),
          )
          KpiMetricCard(
            title = strings.kpiOpenRecords,
            value = metrics.openRecordsCount.toString(),
            icon = Icons.Rounded.HourglassTop,
            accentColor = MaterialTheme.colorScheme.secondary,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.weight(1f).testTag("kpi_open_records"),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          KpiMetricCard(
            title = strings.kpiLateSessions,
            value = metrics.lateSessionsCount.toString(),
            icon = Icons.Rounded.Schedule,
            accentColor = StatusLate,
            containerColor = StatusLateContainer,
            modifier = Modifier.weight(1f).testTag("kpi_late_sessions"),
          )
          KpiMetricCard(
            title = strings.kpiConfirmedAbsent,
            value = metrics.confirmedAbsentCount.toString(),
            icon = Icons.Rounded.PersonOff,
            accentColor = StatusAbsent,
            containerColor = StatusAbsentContainer,
            modifier = Modifier.weight(1f).testTag("kpi_confirmed_absent"),
          )
        }
      }
    }

    // 2. Manager-Only Collapsible Attendance & Course QR Settings
    if (
      state.permissions.canManageAcademySettings &&
        onSaveAttendanceSettings != null &&
        onPrepareCourseQr != null
    ) {
      item {
        AttendanceSettingsSectionCard(
          state = state,
          strings = strings,
          onSaveAttendanceSettings = onSaveAttendanceSettings,
          onPrepareCourseQr = onPrepareCourseQr,
          initiallyExpanded = false,
        )
      }
    }

    // 2B. Academy Static Gate QR Cards (moved from SettingsScreen into AttendanceScreen)
    item {
      if (!canManageQr) {
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth().testTag("settings_qr_section"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Text(
                text = strings.academyQrSectionTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }
            Text(
              text = strings.qrBlockedByPermissionNotice,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.testTag("settings_qr_permission_notice"),
            )
          }
        }
      } else {
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth().testTag("settings_qr_section"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable { qrExpanded = !qrExpanded }
                  .testTag("settings_qr_toggle"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(
                  imageVector = Icons.Rounded.QrCode2,
                  contentDescription = strings.academyQrSectionTitle,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = strings.academyQrSectionTitle,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
              }
              Icon(
                imageVector = if (qrExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Security,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = strings.academyQrSecurityNotice,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }

            if (qrFeedback != null) {
              Surface(
                shape = MaterialTheme.shapes.small,
                color = StatusPresentContainer,
                border = BorderStroke(1.dp, StatusPresent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth().testTag("settings_qr_feedback"),
              ) {
                Text(
                  text = qrFeedback.orEmpty(),
                  style = MaterialTheme.typography.bodySmall,
                  color = StatusPresent,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
              }
            }

            AnimatedVisibility(visible = qrExpanded) {
              Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val pair = state.academyQrPair
                if (pair != null) {
                  val checkInPayload = pair.checkInPayload
                  AcademyStaticQrCard(
                    title = strings.checkInQrTitle,
                    statusLabel = strings.qrTokenStatusActive,
                    payload = checkInPayload,
                    strings = strings,
                    tagPrefix = "checkin",
                    onPrint = {
                      val ok =
                        QrCodeTools.printQrPoster(
                          context = context,
                          jobName = "AKD-CheckIn-QR-${state.activeCenterId}",
                          academyName = state.profile.displayName(state.language),
                          title = strings.checkInQrTitle,
                          subtitle = "${strings.qrTokenStatusActive} • ${state.profile.displayCity(state.language)}",
                          payload = checkInPayload,
                        )
                      qrFeedback =
                        if (ok) strings.qrPrintStartedNotice else strings.errorGenericOperation
                    },
                    onSavePng = { saveCheckInLauncher.launch("akd_gate_checkin_qr.png") },
                    onRegenerate = { pendingRegenerateType = QrTokenType.ACADEMY_CHECK_IN },
                  )

                  val checkOutPayload = pair.checkOutPayload
                  AcademyStaticQrCard(
                    title = strings.checkOutQrTitle,
                    statusLabel = strings.qrTokenStatusActive,
                    payload = checkOutPayload,
                    strings = strings,
                    tagPrefix = "checkout",
                    onPrint = {
                      val ok =
                        QrCodeTools.printQrPoster(
                          context = context,
                          jobName = "AKD-CheckOut-QR-${state.activeCenterId}",
                          academyName = state.profile.displayName(state.language),
                          title = strings.checkOutQrTitle,
                          subtitle = "${strings.qrTokenStatusActive} • ${state.profile.displayCity(state.language)}",
                          payload = checkOutPayload,
                        )
                      qrFeedback =
                        if (ok) strings.qrPrintStartedNotice else strings.errorGenericOperation
                    },
                    onSavePng = { saveCheckOutLauncher.launch("akd_gate_checkout_qr.png") },
                    onRegenerate = { pendingRegenerateType = QrTokenType.ACADEMY_CHECK_OUT },
                  )
                } else if (state.qrLoading) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp).testTag("qr_loading_state"),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(
                      text = strings.qrLoadingNotice,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                } else {
                  Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = StatusAbsentContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, StatusAbsent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("qr_error_state"),
                  ) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(12.dp),
                      verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Text(
                        text = (state.qrLoadError ?: strings.qrLoadErrorNotice).toString(),
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusAbsent,
                        fontWeight = FontWeight.SemiBold,
                      )
                      OutlinedButton(
                        onClick = onEnsureQrReady,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("qr_retry_button"),
                      ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.qrRetryAction)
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

    // 3. Mode Switcher (General Gate / Courses / Audit Trail)
    item {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        FilterChip(
          selected = selectedMode == AttendanceManagerMode.GENERAL,
          onClick = { selectedMode = AttendanceManagerMode.GENERAL },
          label = { Text(strings.attendanceModeGeneral) },
          modifier = Modifier.testTag("att_mode_general"),
        )
        FilterChip(
          selected = selectedMode == AttendanceManagerMode.COURSES,
          onClick = { selectedMode = AttendanceManagerMode.COURSES },
          label = { Text(strings.attendanceModeCourses) },
          modifier = Modifier.testTag("att_mode_courses"),
        )
        FilterChip(
          selected = selectedMode == AttendanceManagerMode.AUDIT,
          onClick = { selectedMode = AttendanceManagerMode.AUDIT },
          label = { Text(strings.attendanceModeAudit) },
          modifier = Modifier.testTag("att_mode_audit"),
        )
        OutlinedButton(
          onClick = { showReportDialog = true },
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier.testTag("att_export_pdf_button"),
        ) {
          Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(strings.attendanceReportTitle, style = MaterialTheme.typography.labelMedium)
        }
      }
    }

    // 3. Search + Compact Filters Bar (opens ModalBottomSheet)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          placeholder = { Text(strings.attendanceSearchHint) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("att_search_input"),
        )

        AttendanceFiltersSummaryBar(
          filterState = appliedFilters,
          language = state.language,
          strings = strings,
          courses = state.courses,
          groups = state.groups,
          onClick = { showFiltersSheet = true },
        )
      }
    }

    if (bannerMessage != null) {
      item {
        Surface(
          shape = MaterialTheme.shapes.small,
          color = StatusPresentContainer,
          border = BorderStroke(1.dp, StatusPresent.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth().testTag("att_correction_success_banner"),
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
              text = bannerMessage.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = StatusPresent,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }

    // 4. Mode Content
    when (selectedMode) {
      AttendanceManagerMode.GENERAL -> {
        if (filteredGeneralLogs.isEmpty()) {
          item {
            Card(
              shape = MaterialTheme.shapes.medium,
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = strings.noGeneralLogsFound,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
              )
            }
          }
        } else {
          items(filteredGeneralLogs, key = { it.attendanceId }) { log ->
            GeneralAttendanceManagerCard(
              log = log,
              language = state.language,
              strings = strings,
              canCorrect = state.permissions.canRecordAttendance,
              onCorrectClick = { editingGeneralLog = log },
            )
          }
        }
      }

      AttendanceManagerMode.COURSES -> {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilterChip(
                selected = selectedStatusFilter == AttendanceStatus.PRESENT,
                onClick = {
                  selectedStatusFilter =
                    if (selectedStatusFilter == AttendanceStatus.PRESENT) null
                    else AttendanceStatus.PRESENT
                },
                label = { Text("${strings.statusPresent}: $presentStudentsCount") },
                modifier = Modifier.weight(1f).testTag("att_summary_PRESENT"),
              )
              FilterChip(
                selected = selectedStatusFilter == AttendanceStatus.ABSENT,
                onClick = {
                  selectedStatusFilter =
                    if (selectedStatusFilter == AttendanceStatus.ABSENT) null
                    else AttendanceStatus.ABSENT
                },
                label = { Text("${strings.statusAbsent}: $absentStudentsCount") },
                modifier = Modifier.weight(1f).testTag("att_summary_ABSENT"),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilterChip(
                selected = selectedStatusFilter == AttendanceStatus.LATE,
                onClick = {
                  selectedStatusFilter =
                    if (selectedStatusFilter == AttendanceStatus.LATE) null
                    else AttendanceStatus.LATE
                },
                label = { Text("${strings.statusLate}: $lateStudentsCount") },
                modifier = Modifier.weight(1f).testTag("att_summary_LATE"),
              )
              FilterChip(
                selected = selectedStatusFilter == AttendanceStatus.PENDING,
                onClick = {
                  selectedStatusFilter =
                    if (selectedStatusFilter == AttendanceStatus.PENDING) null
                    else AttendanceStatus.PENDING
                },
                label = { Text("${strings.statusPendingLabel}: $pendingStudentsCount") },
                modifier = Modifier.weight(1f).testTag("att_summary_PENDING"),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End,
            ) {
              FilledTonalButton(
                onClick = onMarkAllPresent,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("mark_all_present_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.DoneAll,
                  contentDescription = strings.markAllPresent,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.markAllPresent, style = MaterialTheme.typography.labelMedium)
              }
            }
          }
        }

        items(filteredCourseAttendance, key = { it.recordId }) { entry ->
          AttendanceRowCard(
            entry = entry,
            language = state.language,
            strings = strings,
            canCorrect = state.permissions.canRecordAttendance,
            onSelectStatus = { status -> onUpdateStatus(entry.studentId, status) },
            onCorrectClick = { editingCourseRecord = entry },
          )
        }
      }

      AttendanceManagerMode.AUDIT -> {
        if (filteredAuditLogs.isEmpty()) {
          item {
            Card(
              shape = MaterialTheme.shapes.medium,
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.History,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = strings.auditHistoryEmpty,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else {
          items(filteredAuditLogs, key = { it.auditId }) { audit ->
            AttendanceAuditCard(
              audit = audit,
              studentName = studentById[audit.studentId]?.name?.get(state.language) ?: audit.studentId,
              strings = strings,
            )
          }
        }
      }
    }
  }

  editingGeneralLog?.let { log ->
    GeneralAttendanceCorrectionDialog(
      log = log,
      language = state.language,
      strings = strings,
      onDismiss = { editingGeneralLog = null },
      onSubmit = onCorrectGeneralAttendance,
      onSaved = {
        editingGeneralLog = null
        bannerMessage = strings.correctionSavedSuccess
      },
    )
  }

  editingCourseRecord?.let { record ->
    CourseAttendanceCorrectionDialog(
      record = record,
      language = state.language,
      strings = strings,
      onDismiss = { editingCourseRecord = null },
      onSubmit = onCorrectCourseAttendance,
      onSaved = {
        editingCourseRecord = null
        bannerMessage = strings.correctionSavedSuccess
      },
    )
  }

  if (showReportDialog) {
    AttendancePdfReportDialog(
      state = state,
      strings = strings,
      onDismiss = { showReportDialog = false },
      onExport = { period, singleStudentId ->
        showReportDialog = false
        val report =
          AttendancePdfReportGenerator.buildAttendanceReport(
            academyName = state.profile.displayName(state.language),
            centerId = state.activeCenterId,
            period = period,
            singleStudentId = singleStudentId,
            generalLogs = state.academyAttendanceLogs,
            courseRecords = state.attendance,
            auditLogs = state.attendanceAuditLogs,
            language = state.language,
            strings = strings,
          )
        AttendancePdfReportGenerator.printStructuredReport(
          context = context,
          jobName = "AKD-Attendance-${period.name}-${RegistrationDateCalculator.todayIso()}",
          report = report,
        )
      },
    )
  }

  if (showFiltersSheet) {
    AttendanceFiltersBottomSheet(
      appliedFilters = appliedFilters,
      courses = state.courses,
      groups = state.groups,
      language = state.language,
      strings = strings,
      onApply = { updated ->
        appliedFilters = updated
        showFiltersSheet = false
      },
      onDismiss = { showFiltersSheet = false },
    )
  }

  pendingRegenerateType?.let { tokenType ->
    AlertDialog(
      onDismissRequest = { pendingRegenerateType = null },
      title = { Text(strings.regenerateQrConfirmTitle, fontWeight = FontWeight.Bold) },
      text = { Text(strings.regenerateQrConfirmBody) },
      confirmButton = {
        Button(
          onClick = {
            pendingRegenerateType = null
            scope.launch {
              onRegenerateQrToken(tokenType)
                .onSuccess { qrFeedback = strings.qrRegeneratedSuccess }
                .onFailure { qrFeedback = strings.errorGenericOperation }
            }
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
          modifier = Modifier.testTag("confirm_regenerate_qr_btn"),
        ) {
          Text(strings.regenerateQrAction, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingRegenerateType = null }) {
          Text(strings.cancelLabel)
        }
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AcademyStaticQrCard(
  title: String,
  statusLabel: String,
  payload: String,
  strings: AppStrings,
  tagPrefix: String,
  onPrint: () -> Unit,
  onSavePng: () -> Unit,
  onRegenerate: () -> Unit,
) {
  val bitmap = remember(payload) { QrCodeTools.generateQrBitmap(payload, sizePx = 440) }
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth().testTag("qr_card_$tagPrefix"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f),
        )
        StatusBadge(
          text = statusLabel,
          textColor = StatusPresent,
          backgroundColor = StatusPresentContainer,
        )
      }

      if (bitmap != null) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = Color.White,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
          modifier = Modifier.size(180.dp),
        ) {
          Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = title,
            modifier = Modifier.fillMaxSize().padding(10.dp),
          )
        }
      }

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = onPrint,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("print_${tagPrefix}_qr_btn"),
        ) {
          Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(strings.printQrAction, style = MaterialTheme.typography.labelMedium)
        }
        OutlinedButton(
          onClick = onSavePng,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("save_${tagPrefix}_qr_btn"),
        ) {
          Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(strings.saveQrPngAction, style = MaterialTheme.typography.labelMedium)
        }
        OutlinedButton(
          onClick = onRegenerate,
          colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("regen_${tagPrefix}_qr_btn"),
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(strings.regenerateQrAction, style = MaterialTheme.typography.labelMedium)
        }
      }
    }
  }
}

@Composable
private fun GeneralAttendanceManagerCard(
  log: AcademyAttendanceLog,
  language: AppLanguage,
  strings: AppStrings,
  canCorrect: Boolean,
  onCorrectClick: () -> Unit,
) {
  val isOpen = log.status == GeneralAttendanceStatus.OPEN
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
    modifier = Modifier.fillMaxWidth().testTag("manager_general_att_${log.attendanceId}"),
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
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = log.studentNameSnapshot.get(language),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${log.dateIso} • ${log.studentId}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        StatusBadge(
          text = if (isOpen) strings.openAttendanceBadge else strings.completedAttendanceBadge,
          textColor = if (isOpen) MaterialTheme.colorScheme.primary else StatusPresent,
          backgroundColor =
            if (isOpen) MaterialTheme.colorScheme.primaryContainer else StatusPresentContainer,
        )
      }

      val formattedCheckIn =
        QrTokenCodec.formatTimeWithSecondsDisplay(log.checkInTime, log.checkInEpochMs)
      val formattedCheckOut =
        if (log.checkOutTime.isNullOrBlank() && log.checkOutEpochMs == null) {
          strings.didNotCheckOutLabel
        } else {
          QrTokenCodec.formatTimeWithSecondsDisplay(log.checkOutTime, log.checkOutEpochMs)
        }
      val durationText =
        QrTokenCodec.formatDurationHhMmSs(log.checkInEpochMs, log.checkOutEpochMs)
          ?: strings.didNotCheckOutLabel

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "${strings.checkInTimeLabel}: $formattedCheckIn",
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = "${strings.checkOutTimeLabel}: $formattedCheckOut",
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.SemiBold,
        )
      }
      Text(
        text = "${strings.stayDurationLabel}: $durationText",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
      )

      if (!log.correctionReason.isNullOrBlank()) {
        Text(
          text = "${strings.manualCorrectionAction}: ${log.correctionReason}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.secondary,
        )
      }

      if (canCorrect) {
        OutlinedButton(
          onClick = onCorrectClick,
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("att_correct_${log.attendanceId}"),
        ) {
          Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(strings.manualCorrectionAction)
        }
      }
    }
  }
}

@Composable
private fun AttendanceAuditCard(
  audit: AttendanceAuditLog,
  studentName: String,
  strings: AppStrings,
) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
    modifier = Modifier.fillMaxWidth().testTag("att_audit_${audit.auditId}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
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
            imageVector = Icons.Rounded.FactCheck,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = studentName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
        }
        StatusBadge(
          text = audit.scope,
          textColor = MaterialTheme.colorScheme.secondary,
          backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
        )
      }
      Text(
        text = "${audit.oldStatus} (${audit.oldCheckInTime}) -> ${audit.newStatus} (${audit.newCheckInTime})",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = "${strings.reasonOrNotesLabel}: ${audit.reason}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      val auditTs = QrTokenCodec.formatEpochToDateTimeHhMmSs(audit.createdAtEpochMs)
      Text(
        text = "${audit.performedBy} (${audit.performedByRole}) • $auditTs",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun AttendanceRowCard(
  entry: AttendanceRecord,
  language: AppLanguage,
  strings: AppStrings,
  canCorrect: Boolean,
  onSelectStatus: (AttendanceStatus) -> Unit,
  onCorrectClick: () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = entry.studentNameSnapshot.get(language),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = entry.courseTitleSnapshot.get(language),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = QrTokenCodec.formatTimeWithSecondsDisplay(entry.checkInTime, entry.recordedAtEpochMs),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (canCorrect) {
            OutlinedButton(
              onClick = onCorrectClick,
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
              modifier = Modifier.testTag("att_course_correct_${entry.recordId}"),
            ) {
              Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(14.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(strings.editActionShort, style = MaterialTheme.typography.labelSmall)
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AttendanceChoicePill(
          label = strings.statusPresent,
          selected = entry.status == AttendanceStatus.PRESENT,
          activeColor = StatusPresent,
          activeBg = StatusPresentContainer,
          onClick = { onSelectStatus(AttendanceStatus.PRESENT) },
          modifier = Modifier.weight(1f).testTag("att_present_${entry.studentId}"),
        )
        AttendanceChoicePill(
          label = strings.statusLate,
          selected = entry.status == AttendanceStatus.LATE,
          activeColor = StatusLate,
          activeBg = StatusLateContainer,
          onClick = { onSelectStatus(AttendanceStatus.LATE) },
          modifier = Modifier.weight(1f).testTag("att_late_${entry.studentId}"),
        )
        AttendanceChoicePill(
          label = strings.statusAbsent,
          selected = entry.status == AttendanceStatus.ABSENT,
          activeColor = StatusAbsent,
          activeBg = StatusAbsentContainer,
          onClick = { onSelectStatus(AttendanceStatus.ABSENT) },
          modifier = Modifier.weight(1f).testTag("att_absent_${entry.studentId}"),
        )
      }
    }
  }
}

@Composable
private fun AttendanceChoicePill(
  label: String,
  selected: Boolean,
  activeColor: Color,
  activeBg: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(10.dp),
    color = if (selected) activeBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    border =
      BorderStroke(
        width = if (selected) 1.5.dp else 1.dp,
        color = if (selected) activeColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
      ),
    modifier = modifier.minimumInteractiveComponentSize(),
  ) {
    Row(
      modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (selected) {
        Icon(
          imageVector = Icons.Rounded.CheckCircle,
          contentDescription = null,
          tint = activeColor,
          modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AttendancePdfReportDialog(
  state: AcademyUiState,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onExport: (AttendanceReportPeriod, String?) -> Unit,
) {
  var period by remember { mutableStateOf(AttendanceReportPeriod.DAILY) }
  var selectedStudentId by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.attendanceReportTitle) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          FilterChip(
            selected = period == AttendanceReportPeriod.DAILY,
            onClick = { period = AttendanceReportPeriod.DAILY },
            label = { Text(strings.reportDailyLabel) },
          )
          FilterChip(
            selected = period == AttendanceReportPeriod.WEEKLY,
            onClick = { period = AttendanceReportPeriod.WEEKLY },
            label = { Text(strings.reportWeeklyLabel) },
          )
          FilterChip(
            selected = period == AttendanceReportPeriod.MONTHLY,
            onClick = { period = AttendanceReportPeriod.MONTHLY },
            label = { Text(strings.reportMonthlyLabel) },
          )
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          FilterChip(
            selected = selectedStudentId == null,
            onClick = { selectedStudentId = null },
            label = { Text(strings.reportAllStudentsLabel) },
          )
          state.students.take(8).forEach { stu ->
            FilterChip(
              selected = selectedStudentId == stu.id,
              onClick = { selectedStudentId = stu.id },
              label = { Text(stu.name.get(state.language), maxLines = 1) },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onExport(period, selectedStudentId) },
        modifier = Modifier.testTag("att_pdf_confirm_export"),
      ) {
        Text(strings.exportPdfReportAction)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
    },
  )
}
