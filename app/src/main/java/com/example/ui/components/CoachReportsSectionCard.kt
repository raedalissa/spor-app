package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.RegistrationDateCalculator
import com.example.localization.AppStrings
import com.example.model.Coach
import com.example.model.CoachPdfReportType
import com.example.model.CoachProfileDetails
import com.example.model.CoachReportPeriodMode
import com.example.model.EnrollmentStatus
import com.example.model.ProfileOperationException
import com.example.model.UserRole
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentContainer
import com.example.ui.viewmodel.AcademyUiState
import java.io.File

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CoachReportsGeneratorCard(
  coach: Coach,
  details: CoachProfileDetails?,
  state: AcademyUiState,
  strings: AppStrings,
  viewerRole: UserRole,
) {
  val context = LocalContext.current
  val canViewFinanceReport =
    viewerRole == UserRole.MANAGER ||
      (viewerRole == UserRole.COACH && (state.coachOwnFinance?.allowCoachViewFinance ?: details?.allowCoachViewFinance ?: false))

  val availableTypes =
    remember(canViewFinanceReport) {
      CoachPdfReportType.entries.filter {
        it != CoachPdfReportType.FINANCIAL || canViewFinanceReport
      }
    }

  var selectedReportType by remember(canViewFinanceReport) {
    mutableStateOf(CoachPdfReportType.CV)
  }
  var periodMode by remember { mutableStateOf(CoachReportPeriodMode.ALL_TIME) }
  var periodMonth by remember { mutableStateOf(RegistrationDateCalculator.todayIso().take(7)) }
  var periodYear by remember { mutableStateOf(RegistrationDateCalculator.todayIso().take(4)) }
  var startDateIso by remember { mutableStateOf("") }
  var endDateIso by remember { mutableStateOf("") }
  var selectedCourseId by remember { mutableStateOf<String?>(null) }
  var selectedStatus by remember { mutableStateOf<EnrollmentStatus?>(null) }
  var cvOptions by remember(viewerRole) { mutableStateOf(CvExportOptions()) }
  val isReadOnlyFinance = viewerRole == UserRole.COACH

  var generatedFile by remember { mutableStateOf<File?>(null) }
  var generatedReport by remember { mutableStateOf<StructuredPdfReport?>(null) }
  var feedbackError by remember { mutableStateOf<String?>(null) }
  var savedToDeviceNotice by remember { mutableStateOf(false) }

  val saveDocumentLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { destUri ->
      val file = generatedFile
      if (destUri != null && file != null) {
        CoachPdfReportGenerator.copyPdfToDestinationUri(context, file, destUri)
          .onSuccess { savedToDeviceNotice = true }
          .onFailure { feedbackError = it.message }
      }
    }

  val coachCourses =
    remember(state.courses, state.groups, coach.coachId) {
      state.courses.filter { c ->
        c.course.coachId == coach.coachId ||
          state.groups.any { g -> g.courseId == c.id && g.coachId == coach.coachId }
      }
    }

  fun buildActiveReport(): Result<StructuredPdfReport> {
    val filter =
      CoachReportFilterConfig(
        periodMode = periodMode,
        periodMonth = periodMonth,
        startDateIso = startDateIso,
        endDateIso = endDateIso,
        year = periodYear,
        courseId = selectedCourseId,
        studentStatusFilter = selectedStatus,
      )
    val academyName = state.profile.displayName(state.language)
    return when (selectedReportType) {
      CoachPdfReportType.CV -> {
        val effectiveOptions = cvOptions.normalizedForRole(viewerRole)
        Result.success(
          CoachPdfReportGenerator.buildCoachCvReport(
            academyName = academyName,
            coach = coach,
            details = details,
            documents = state.coachDocuments.filter { it.coachId == coach.coachId },
            courses = state.courses,
            groups = state.groups,
            language = state.language,
            strings = strings,
            options = effectiveOptions,
            viewerRole = viewerRole,
            actualSessions = state.actualClassSessions,
            attendanceRecords = state.attendance,
            coachAgreements = if (viewerRole == UserRole.MANAGER) state.coachAgreements else emptyList(),
            coachAccruals = if (viewerRole == UserRole.MANAGER) state.coachAccruals else emptyList(),
            currencySymbol = state.profile.currencySymbol,
          ),
        )
      }
      CoachPdfReportType.FINANCIAL -> {
        val agreements =
          if (viewerRole == UserRole.COACH) state.coachOwnFinance?.agreements.orEmpty() else state.coachAgreements
        val accruals =
          if (viewerRole == UserRole.COACH) state.coachOwnFinance?.accruals.orEmpty() else state.coachAccruals
        val adjustments =
          if (viewerRole == UserRole.COACH) state.coachOwnFinance?.adjustments.orEmpty() else state.coachAdjustments
        val payouts =
          if (viewerRole == UserRole.COACH) state.coachOwnFinance?.payouts.orEmpty() else state.coachPayouts
        val rewards =
          if (viewerRole == UserRole.COACH) state.coachOwnFinance?.rewards.orEmpty() else state.coachRewards
        CoachPdfReportGenerator.buildCoachFinancialReport(
          academyName = academyName,
          coach = coach,
          details = details,
          agreements = agreements,
          accruals = accruals,
          adjustments = adjustments,
          payouts = payouts,
          rewards = rewards,
          courses = state.courses,
          filter = filter,
          currencySymbol = state.profile.currencySymbol,
          language = state.language,
          strings = strings,
          viewerRole = viewerRole,
        )
      }
      CoachPdfReportType.STUDENTS_LIST ->
        Result.success(
          CoachPdfReportGenerator.buildCoachStudentsListReport(
            academyName = academyName,
            coach = coach,
            students = state.students,
            courses = state.courses,
            groups = state.groups,
            enrollments = state.enrollments,
            filter = filter,
            language = state.language,
            strings = strings,
            viewerRole = viewerRole,
          ),
        )
      CoachPdfReportType.ACTIVITY ->
        Result.success(
          CoachPdfReportGenerator.buildCoachActivityReport(
            academyName = academyName,
            coach = coach,
            details = details,
            courses = state.courses,
            groups = state.groups,
            assignmentHistory = state.coachAssignmentHistory,
            actualSessions = state.actualClassSessions,
            attendanceRecords = state.attendance,
            evaluations = state.coachEvaluations.filter { it.coachId == coach.coachId },
            studentNotes = state.studentNotes,
            filter = filter,
            language = state.language,
            strings = strings,
          ),
        )
    }
  }

  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth().testTag("coach_reports_section_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(
          text = strings.coachSectionReports,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }

      var reportTypeMenuExpanded by remember { mutableStateOf(false) }
      ExposedDropdownMenuBox(
        expanded = reportTypeMenuExpanded,
        onExpandedChange = { reportTypeMenuExpanded = !reportTypeMenuExpanded },
        modifier = Modifier.fillMaxWidth(),
      ) {
        OutlinedTextField(
          value = reportTypeLabel(selectedReportType, strings),
          onValueChange = {},
          readOnly = true,
          label = { Text(strings.selectReportTypeLabel) },
          trailingIcon = {
            ExposedDropdownMenuDefaults.TrailingIcon(expanded = reportTypeMenuExpanded)
          },
          singleLine = true,
          modifier =
            Modifier.fillMaxWidth()
              .menuAnchor()
              .testTag("coach_report_type_dropdown"),
        )
        ExposedDropdownMenu(
          expanded = reportTypeMenuExpanded,
          onDismissRequest = { reportTypeMenuExpanded = false },
        ) {
          availableTypes.forEach { type ->
            DropdownMenuItem(
              text = { Text(reportTypeLabel(type, strings)) },
              onClick = {
                selectedReportType = type
                generatedFile = null
                generatedReport = null
                savedToDeviceNotice = false
                reportTypeMenuExpanded = false
              },
              modifier = Modifier.testTag("coach_report_type_${type.name}"),
            )
          }
        }
      }

      if (viewerRole == UserRole.COACH && !canViewFinanceReport) {
        Text(
          text = strings.financeHiddenByManagerNotice,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (selectedReportType == CoachPdfReportType.CV) {
        CvExportOptionsPanel(
          options = cvOptions.normalizedForRole(viewerRole),
          onOptionsChange = { cvOptions = it.normalizedForRole(viewerRole) },
          isReadOnlyFinance = isReadOnlyFinance,
          strings = strings,
        )
      } else {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CoachReportPeriodMode.entries.forEach { mode ->
            FilterChip(
              selected = periodMode == mode,
              onClick = { periodMode = mode },
              label = { Text(periodModeLabel(mode, strings)) },
            )
          }
        }
        when (periodMode) {
          CoachReportPeriodMode.MONTHLY ->
            OutlinedTextField(
              value = periodMonth,
              onValueChange = { periodMonth = it },
              label = { Text(strings.periodMonthLabel) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
          CoachReportPeriodMode.YEARLY ->
            OutlinedTextField(
              value = periodYear,
              onValueChange = { periodYear = it },
              label = { Text(strings.filterYearLabel) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
          CoachReportPeriodMode.DATE_RANGE ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = startDateIso,
                onValueChange = { startDateIso = it },
                label = { Text(strings.filterPeriodStartLabel) },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = endDateIso,
                onValueChange = { endDateIso = it },
                label = { Text(strings.filterPeriodEndLabel) },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
            }
          CoachReportPeriodMode.ALL_TIME -> Unit
        }
      }

      if (selectedReportType == CoachPdfReportType.STUDENTS_LIST && coachCourses.isNotEmpty()) {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = selectedCourseId == null,
            onClick = { selectedCourseId = null },
            label = { Text(strings.allLabel) },
          )
          coachCourses.forEach { c ->
            FilterChip(
              selected = selectedCourseId == c.id,
              onClick = { selectedCourseId = c.id },
              label = { Text(c.title.get(state.language)) },
            )
          }
        }
      }

      if (feedbackError != null) {
        Text(text = feedbackError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = {
            feedbackError = null
            savedToDeviceNotice = false
            buildActiveReport()
              .onSuccess { report ->
                val includePhoto =
                  selectedReportType != CoachPdfReportType.CV || cvOptions.includePhoto
                val accessCtx =
                  PdfExportAccessContext(
                    isLoggedIn = state.isLoggedIn,
                    actorRole = viewerRole,
                    actorCenterId = state.activeCenterId,
                    actorLinkedEntityId =
                      state.activeUser?.linkedEntityId
                        ?: state.activeCoachProfile?.coachId
                        ?: if (viewerRole == UserRole.COACH) coach.coachId else null,
                    allowCoachViewFinance = canViewFinanceReport,
                  )
                CoachPdfReportGenerator.generateCoachPdfFile(
                  context = context,
                  centerId = state.activeCenterId,
                  reportType = selectedReportType,
                  coach = coach,
                  report = report,
                  logoPathOrUri = state.profile.customLogoUri,
                  includePhoto = includePhoto,
                  accessContext = accessCtx,
                ).onSuccess { file ->
                  generatedReport = report
                  generatedFile = file
                }.onFailure { err ->
                  feedbackError =
                    (err as? ProfileOperationException)?.let { strings.profileErrorMessage(it.code) }
                      ?: err.message
                }
              }
              .onFailure { err ->
                feedbackError =
                  (err as? ProfileOperationException)?.let { strings.profileErrorMessage(it.code) }
                    ?: err.message
              }
          },
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("coach_generate_pdf_btn"),
        ) {
          Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(strings.generatePdfAction, fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
          onClick = {
            feedbackError = null
            buildActiveReport()
              .onSuccess { report ->
                val includePhoto =
                  selectedReportType != CoachPdfReportType.CV || cvOptions.includePhoto
                val accessCtx =
                  PdfExportAccessContext(
                    isLoggedIn = state.isLoggedIn,
                    actorRole = viewerRole,
                    actorCenterId = state.activeCenterId,
                    actorLinkedEntityId =
                      state.activeUser?.linkedEntityId
                        ?: state.activeCoachProfile?.coachId
                        ?: if (viewerRole == UserRole.COACH) coach.coachId else null,
                    allowCoachViewFinance = canViewFinanceReport,
                  )
                AttendancePdfReportGenerator.printStructuredReport(
                  context = context,
                  jobName = "AKD-Coach-${coach.coachId}-${selectedReportType.name}",
                  report = report,
                  logoPathOrUri = state.profile.customLogoUri,
                  avatarPathOrUri = if (includePhoto) coach.photoUri else null,
                  centerId = state.activeCenterId,
                  avatarOwner = PdfImageOwner(
                    centerId = state.activeCenterId,
                    ownerType = PdfImageOwnerType.COACH,
                    ownerId = coach.coachId,
                    usernameHint = coach.username,
                  ),
                  accessContext = accessCtx,
                  isFinancialReport = selectedReportType == CoachPdfReportType.FINANCIAL || report.financialSummary != null,
                  includePhoto = includePhoto,
                )
              }
              .onFailure { err ->
                feedbackError =
                  (err as? ProfileOperationException)?.let { strings.profileErrorMessage(it.code) }
                    ?: err.message
              }
          },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("coach_print_pdf_btn"),
        ) {
          Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(strings.printPdfAction)
        }
      }

      generatedFile?.let { file ->
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = StatusPresentContainer,
          modifier = Modifier.fillMaxWidth().testTag("coach_pdf_ready_banner"),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "${strings.pdfGeneratedSuccessNotice}: ${file.name}",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = StatusPresent,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(
                onClick = {
                  CoachPdfReportGenerator.openPdfFile(context, file)
                    .onFailure { feedbackError = it.message }
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("coach_pdf_open_btn"),
              ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.openPdfAction)
              }
              OutlinedButton(
                onClick = {
                  CoachPdfReportGenerator.sharePdfFile(context, file, reportTypeLabel(selectedReportType, strings))
                    .onFailure { feedbackError = it.message }
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("coach_pdf_share_btn"),
              ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.sharePdfAction)
              }
              OutlinedButton(
                onClick = { saveDocumentLauncher.launch(file.name) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("coach_pdf_save_btn"),
              ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.savePdfAction)
              }
            }
            if (savedToDeviceNotice) {
              Text(
                text = strings.pdfGeneratedSuccessNotice,
                style = MaterialTheme.typography.labelSmall,
                color = StatusPresent,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun CvExportOptionsPanel(
  options: CvExportOptions,
  onOptionsChange: (CvExportOptions) -> Unit,
  isReadOnlyFinance: Boolean,
  strings: AppStrings,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    modifier = modifier.fillMaxWidth().testTag("cv_export_options_panel"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = strings.cvExportOptionsTitle,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
      CvToggleRow(
        icon = Icons.Rounded.Person,
        label = strings.cvOptIncludePhoto,
        checked = options.includePhoto,
        enabled = true,
        tag = "cv_opt_include_photo",
        onCheckedChange = { onOptionsChange(options.copy(includePhoto = it)) },
      )
      CvToggleRow(
        icon = Icons.Rounded.VisibilityOff,
        label = strings.cvOptHidePrivateData,
        checked = options.hidePrivateData,
        enabled = true,
        tag = "cv_opt_hide_private",
        onCheckedChange = { onOptionsChange(options.copy(hidePrivateData = it)) },
      )
      CvToggleRow(
        icon = Icons.Rounded.FactCheck,
        label = strings.cvOptIncludeAttendance,
        checked = options.includeAttendance,
        enabled = true,
        tag = "cv_opt_include_attendance",
        onCheckedChange = { onOptionsChange(options.copy(includeAttendance = it)) },
      )
      CvToggleRow(
        icon = if (isReadOnlyFinance) Icons.Rounded.Lock else Icons.Rounded.AccountBalanceWallet,
        label = strings.cvOptIncludeFinancials,
        supportingText = if (isReadOnlyFinance) strings.cvOptReadOnlyFinancialLocked else null,
        checked = if (isReadOnlyFinance) false else options.includeFinancials,
        enabled = !isReadOnlyFinance,
        tag = "cv_opt_include_financials",
        onCheckedChange = { checked ->
          if (!isReadOnlyFinance) onOptionsChange(options.copy(includeFinancials = checked))
        },
      )
    }
  }
}

@Composable
private fun CvToggleRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  checked: Boolean,
  enabled: Boolean,
  tag: String,
  supportingText: String? = null,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint =
        if (enabled) MaterialTheme.colorScheme.onSurfaceVariant
        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
      modifier = Modifier.size(18.dp),
    )
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Medium,
        color =
          if (enabled) MaterialTheme.colorScheme.onSurface
          else MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (!supportingText.isNullOrBlank()) {
        Text(
          text = supportingText,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      enabled = enabled,
      modifier = Modifier.minimumInteractiveComponentSize().testTag(tag),
    )
  }
}

private fun reportTypeLabel(type: CoachPdfReportType, strings: AppStrings): String =
  when (type) {
    CoachPdfReportType.CV -> strings.pdfReportCoachCv
    CoachPdfReportType.FINANCIAL -> strings.pdfReportCoachFinance
    CoachPdfReportType.STUDENTS_LIST -> strings.pdfReportCoachStudents
    CoachPdfReportType.ACTIVITY -> strings.pdfReportCoachActivity
  }

private fun periodModeLabel(mode: CoachReportPeriodMode, strings: AppStrings): String =
  when (mode) {
    CoachReportPeriodMode.ALL_TIME -> strings.reportPeriodAllTime
    CoachReportPeriodMode.MONTHLY -> strings.reportPeriodMonthly
    CoachReportPeriodMode.YEARLY -> strings.reportPeriodYearly
    CoachReportPeriodMode.DATE_RANGE -> strings.reportPeriodDateRange
  }
