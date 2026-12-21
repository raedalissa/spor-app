package com.example.ui.screens.student

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.QrTokenCodec
import com.example.domain.RegistrationDateCalculator
import com.example.domain.RegistrationValidator
import com.example.localization.AppStrings
import com.example.model.AttendanceStatus
import com.example.model.ProfileEditRequestStatus
import com.example.model.ProfileOperationException
import com.example.model.StudentListItem
import com.example.model.StudentProfileEditRequest
import com.example.ui.components.AttendancePdfReportGenerator
import com.example.ui.components.CoachPdfReportGenerator
import com.example.ui.components.CvExportOptions
import com.example.ui.components.CvExportOptionsPanel
import com.example.ui.components.PdfExportAccessContext
import com.example.ui.components.PdfImageOwner
import com.example.ui.components.PdfImageOwnerType
import com.example.ui.components.SafeFormDialog
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatMoney
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.ui.graphics.Color
import com.example.ui.components.AthleticGoldAvatar
import com.example.ui.components.AthleticProfileSectionRowCard
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentContainer
import com.example.ui.theme.StatusExpiring
import com.example.ui.theme.StatusExpiringContainer
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentContainer
import com.example.ui.viewmodel.AcademyUiState
import java.io.File
import kotlinx.coroutines.launch

@Composable
fun StudentPersonalAndEditRequestSection(
  studentItem: StudentListItem,
  state: AcademyUiState,
  strings: AppStrings,
  onSubmitProfileEditRequest: (suspend (StudentProfileEditRequest) -> Result<StudentProfileEditRequest>)? = null,
  showCompactHeader: Boolean = true,
) {
  val scope = rememberCoroutineScope()
  val student = studentItem.student
  val lang = state.language
  var showEditRequestDialog by remember { mutableStateOf(false) }
  var submitSuccessBanner by remember { mutableStateOf(false) }

  val myRequests =
    remember(state.studentEditRequests, student.studentId) {
      state.studentEditRequests.filter { it.studentId == student.studentId }
    }

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.25f)),
    modifier = Modifier.fillMaxWidth().testTag("student_account_personal_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (showCompactHeader) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          AthleticGoldAvatar(
            photoUri = student.photoUri,
            displayName = student.name.get(lang),
            size = 64.dp,
            borderWidth = 2.5.dp,
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
              text = student.name.get(lang),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${student.studentId} • ${student.beltOrLevel.get(lang)}",
              style = MaterialTheme.typography.labelMedium,
              fontFamily = FontFamily.Monospace,
              color = MaterialTheme.colorScheme.primary,
            )
            StatusBadge(
              text = strings.readOnlyViewBadge,
              textColor = MaterialTheme.colorScheme.secondary,
              backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
              modifier = Modifier.testTag("student_account_readonly_badge"),
            )
          }
        }
      }

      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(10.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
          Text(text = strings.studentReadOnlyNotice, style = MaterialTheme.typography.bodySmall)
        }
      }

      if (submitSuccessBanner) {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = StatusPresentContainer,
          modifier = Modifier.fillMaxWidth().testTag("student_edit_request_submitted_banner"),
        ) {
          Text(
            text = strings.editRequestSubmittedNotice,
            style = MaterialTheme.typography.bodySmall,
            color = StatusPresent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(10.dp),
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
      StudentInfoRow(strings.startDateShortLabel, student.trainingStartDateIso.ifBlank { "—" }, ltrIsolated = true)
      StudentInfoRow(strings.birthDateLabel.substringBefore(" ("), student.birthDateIso.ifBlank { "—" }, ltrIsolated = true)
      StudentInfoRow(strings.nationalIdLabel.removeSuffix(" *"), student.nationalId.orEmpty().ifBlank { "—" })
      StudentInfoRow(strings.primaryPhoneLabel.removeSuffix(" *"), student.phone)
      if (!student.secondaryPhone.isNullOrBlank()) {
        StudentInfoRow(strings.secondaryPhoneLabel, student.secondaryPhone)
      }
      if (!student.email.isNullOrBlank()) {
        StudentInfoRow(strings.emailOptionalLabel, student.email)
      }
      val addressJoined =
        listOf(student.country, student.city, student.district, student.streetAddress)
          .filter { it.isNotBlank() }
          .joinToString(" - ")
      StudentInfoRow(strings.step2Title, addressJoined.ifBlank { "—" })
      if (student.emergencyContactName.isNotBlank()) {
        StudentInfoRow(
          strings.emergencyContactNameLabel.removeSuffix(" *"),
          "${student.emergencyContactName} (${student.emergencyContactPhone})",
        )
      }

      if (onSubmitProfileEditRequest != null) {
        OutlinedButton(
          onClick = {
            submitSuccessBanner = false
            showEditRequestDialog = true
          },
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("student_request_profile_edit_btn"),
        ) {
          Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(strings.requestProfileEditAction, fontWeight = FontWeight.Bold)
        }
      }

      if (myRequests.isNotEmpty()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        Text(
          text = strings.studentEditRequestsTitle,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        myRequests.take(5).forEach { req ->
          val (stLabel, stFg, stBg) =
            when (req.status) {
              ProfileEditRequestStatus.PENDING -> Triple(strings.requestStatusPending, StatusExpiring, StatusExpiringContainer)
              ProfileEditRequestStatus.APPROVED -> Triple(strings.requestStatusApproved, StatusPresent, StatusPresentContainer)
              ProfileEditRequestStatus.REJECTED -> Triple(strings.requestStatusRejected, StatusAbsent, StatusAbsentContainer)
            }
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth().testTag("student_edit_request_item_${req.requestId}"),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = RegistrationDateCalculator.epochMsToIso(req.submittedAtEpochMs),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                StatusBadge(text = stLabel, textColor = stFg, backgroundColor = stBg)
              }
              Text(text = "${strings.phoneLabel}: ${req.requestedPhone}", style = MaterialTheme.typography.bodySmall)
              if (req.reviewNote.isNotBlank()) {
                Text(text = "${strings.adminNoteLabel}: ${req.reviewNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
              }
            }
          }
        }
      }
    }
  }

  if (showEditRequestDialog && onSubmitProfileEditRequest != null) {
    var phone by remember(student) { mutableStateOf(student.phone) }
    var secondaryPhone by remember(student) { mutableStateOf(student.secondaryPhone.orEmpty()) }
    var email by remember(student) { mutableStateOf(student.email.orEmpty()) }
    var country by remember(student) { mutableStateOf(student.country) }
    var city by remember(student) { mutableStateOf(student.city) }
    var district by remember(student) { mutableStateOf(student.district) }
    var street by remember(student) { mutableStateOf(student.streetAddress) }
    var emergencyName by remember(student) { mutableStateOf(student.emergencyContactName) }
    var emergencyPhone by remember(student) { mutableStateOf(student.emergencyContactPhone) }
    var notes by remember { mutableStateOf("") }
    var errMsg by remember { mutableStateOf<String?>(null) }

    SafeFormDialog(
      title = strings.requestProfileEditAction,
      onDismissRequest = { showEditRequestDialog = false },
      footer = {
        TextButton(onClick = { showEditRequestDialog = false }) { Text(strings.cancelLabel) }
        Button(
          onClick = {
            errMsg = null
            scope.launch {
              val req =
                StudentProfileEditRequest(
                  requestId = "",
                  centerId = state.activeCenterId,
                  studentId = student.studentId,
                  submittedByUserId = state.activeUserId,
                  requestedPhone = phone.trim(),
                  requestedSecondaryPhone = secondaryPhone.trim(),
                  requestedEmail = email.trim(),
                  requestedCountry = country.trim(),
                  requestedCity = city.trim(),
                  requestedDistrict = district.trim(),
                  requestedStreetAddress = street.trim(),
                  requestedEmergencyName = emergencyName.trim(),
                  requestedEmergencyPhone = emergencyPhone.trim(),
                  requestedNotes = notes.trim(),
                )
              onSubmitProfileEditRequest(req)
                .onSuccess {
                  submitSuccessBanner = true
                  showEditRequestDialog = false
                }
                .onFailure { err ->
                  errMsg =
                    (err as? ProfileOperationException)?.let { strings.profileErrorMessage(it.code) }
                      ?: err.message
                }
            }
          },
          modifier = Modifier.testTag("student_edit_request_submit_btn"),
        ) {
          Text(strings.saveLabel)
        }
      },
    ) {
      if (errMsg != null) {
        Text(text = errMsg.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
      }
      OutlinedTextField(
        value = phone,
        onValueChange = { phone = RegistrationValidator.filterDigits(it, 15) },
        label = { Text(strings.primaryPhoneLabel.removeSuffix(" *")) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("edit_req_phone_input"),
      )
      OutlinedTextField(
        value = secondaryPhone,
        onValueChange = { secondaryPhone = RegistrationValidator.filterDigits(it, 15) },
        label = { Text(strings.secondaryPhoneLabel) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = email,
        onValueChange = { email = it },
        label = { Text(strings.emailOptionalLabel) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = country,
          onValueChange = { country = it },
          label = { Text(strings.countryLabel.removeSuffix(" *")) },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = city,
          onValueChange = { city = it },
          label = { Text(strings.cityOnlyLabel.removeSuffix(" *")) },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = district,
          onValueChange = { district = it },
          label = { Text(strings.districtLabel.removeSuffix(" *")) },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = street,
          onValueChange = { street = it },
          label = { Text(strings.streetAddressLabel.removeSuffix(" *")) },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
      }
      OutlinedTextField(
        value = emergencyName,
        onValueChange = { emergencyName = it },
        label = { Text(strings.emergencyContactNameLabel.removeSuffix(" *")) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = emergencyPhone,
        onValueChange = { emergencyPhone = RegistrationValidator.filterDigits(it, 15) },
        label = { Text(strings.emergencyContactPhoneLabel.removeSuffix(" *")) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text(strings.studentEditNotesReasonLabel) },
        minLines = 2,
        modifier = Modifier.fillMaxWidth().testTag("edit_req_notes_input"),
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentAcademicAndFinanceOverviewSections(
  studentItem: StudentListItem,
  state: AcademyUiState,
  strings: AppStrings,
  expandedSection: String? = null,
  onToggleSection: ((String) -> Unit)? = null,
) {
  val context = LocalContext.current
  val lang = state.language
  val isAr = lang == com.example.model.AppLanguage.AR
  val stuId = studentItem.id
  val cur = state.profile.currencySymbol
  val collapsible = onToggleSection != null

  val mySchedule =
    remember(state.schedule, studentItem.courses) {
      val courseIds = studentItem.courses.map { it.courseId }.toSet()
      state.schedule.filter { it.session.courseId in courseIds }
    }
  val myGateLogs =
    remember(state.academyAttendanceLogs, stuId) {
      state.academyAttendanceLogs.filter { it.studentId == stuId }
    }
  val myCourseAttendance =
    remember(state.attendance, stuId) {
      state.attendance.filter { it.studentId == stuId }
    }
  val myTransactions =
    remember(state.transactions, stuId) {
      state.transactions.filter { it.studentId == stuId }
    }
  val myVisibleNotes =
    remember(state.studentNotes, stuId) {
      state.studentNotes.filter { it.studentId == stuId && it.visibleToStudent }
    }

  var generatedStudentPdf by remember { mutableStateOf<File?>(null) }
  var pdfErr by remember { mutableStateOf<String?>(null) }
  var cvOptions by remember { mutableStateOf(CvExportOptions()) }
  val savePdfLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
      val f = generatedStudentPdf
      if (uri != null && f != null) {
        CoachPdfReportGenerator.copyPdfToDestinationUri(context, f, uri)
      }
    }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    val coursesBody: @Composable () -> Unit = {
      if (studentItem.courses.isEmpty()) {
        Text(text = if (isAr) "لا توجد دورات مسجلة حالياً" else "Henüz kayıtlı kurs yok", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      } else {
        studentItem.courses.forEach { c ->
          val coachName = state.coaches.firstOrNull { it.coachId == c.coachId }?.name?.get(lang) ?: "—"
          val groupName = studentItem.groups.firstOrNull { it.courseId == c.courseId }?.name?.get(lang) ?: "—"
          Text(
            text = "• ${c.title.get(lang)} | ${strings.groupLabel}: $groupName | ${strings.coachLabel}: $coachName",
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
      if (mySchedule.isNotEmpty()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
          Text(text = strings.navSchedule, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        mySchedule.take(8).forEach { s ->
          Text(
            text = "• ${s.courseTitle.get(lang)} | ${s.timeRange} | ${s.session.hall.get(lang)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    if (collapsible) {
      AthleticProfileSectionRowCard(
        icon = Icons.Rounded.FitnessCenter,
        title = strings.coursesTitle,
        subtitle = if (isAr) "الدورات الحالية والمجموعات والجدول" else "Aktif kurslar, gruplar ve program",
        countBadgeText = if (studentItem.courses.isNotEmpty()) "${studentItem.courses.size}" else null,
        expanded = expandedSection == "courses",
        onToggleOrClick = { onToggleSection("courses") },
        modifier = Modifier.testTag("student_account_courses_card"),
      ) {
        coursesBody()
      }
    } else {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth().testTag("student_account_courses_card"),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.FitnessCenter, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(text = strings.coursesTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          coursesBody()
        }
      }
    }

    val attendanceCount = myGateLogs.size + myCourseAttendance.size
    val attendanceBody: @Composable () -> Unit = {
      val presentCnt = myCourseAttendance.count { it.status == AttendanceStatus.PRESENT }
      val lateCnt = myCourseAttendance.count { it.status == AttendanceStatus.LATE }
      val absentCnt = myCourseAttendance.count { it.status == AttendanceStatus.ABSENT }
      Text(
        text = "${strings.attendanceRateLabel}: ${studentItem.attendanceRate}% • ${strings.statusPresent}: $presentCnt • ${strings.statusLate}: $lateCnt • ${strings.statusAbsent}: $absentCnt",
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
      )
      myGateLogs.take(5).forEach { log ->
        val inT = QrTokenCodec.formatTimeWithSecondsDisplay(log.checkInTime, log.checkInEpochMs)
        val outT = if (log.checkOutEpochMs != null) QrTokenCodec.formatTimeWithSecondsDisplay(log.checkOutTime, log.checkOutEpochMs) else strings.didNotCheckOutLabel
        Text(text = "• ${log.dateIso}: $inT → $outT", style = MaterialTheme.typography.labelSmall)
      }
      myCourseAttendance.take(5).forEach { rec ->
        Text(
          text = "• ${rec.dateIso} | ${rec.courseTitleSnapshot.get(lang)} | ${AttendancePdfReportGenerator.statusLabel(rec.status, strings)}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (collapsible) {
      AthleticProfileSectionRowCard(
        icon = Icons.Rounded.FactCheck,
        title = strings.attendanceAndLogsSection,
        subtitle = if (isAr) "سجل الحضور والالتزام اليومي" else "Yoklama ve günlük devam kaydı",
        countBadgeText = if (attendanceCount > 0) "$attendanceCount" else null,
        expanded = expandedSection == "attendance",
        onToggleOrClick = { onToggleSection("attendance") },
        modifier = Modifier.testTag("student_account_attendance_card"),
      ) {
        attendanceBody()
      }
    } else {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth().testTag("student_account_attendance_card"),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.FactCheck, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(text = strings.attendanceAndLogsSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          attendanceBody()
        }
      }
    }

    val financeCount = studentItem.subscriptions.size + myTransactions.size
    val financeBody: @Composable () -> Unit = {
      Text(
        text = "${strings.paidLabel}: ${formatMoney(studentItem.paidAmount, cur)} • ${strings.remainingLabel}: ${formatMoney(studentItem.remainingAmount, cur)}",
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Bold,
        color = if (studentItem.remainingAmount > 0) StatusExpiring else StatusPresent,
      )
      studentItem.subscriptions.forEach { sub ->
        Text(
          text = "• ${sub.planTitle.get(lang)} | ${formatMoney(sub.paidAmount, sub.currencySymbol)} / ${formatMoney(sub.amount, sub.currencySymbol)} (${sub.endDateIso})",
          style = MaterialTheme.typography.bodySmall,
        )
      }
      myTransactions.take(6).forEach { tx ->
        Text(
          text = "• ${tx.receivedDateIso.ifBlank { tx.dateLabel.get(lang) }} | ${tx.title.get(lang)} | ${formatMoney(tx.amount, tx.currencySymbol)} [${tx.transactionId}]",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (collapsible) {
      AthleticProfileSectionRowCard(
        icon = Icons.Rounded.AccountBalanceWallet,
        title = strings.financialDuesAndReceiptsSection,
        subtitle = if (isAr) "الاشتراكات والمدفوعات والإيصالات" else "Abonelikler, ödemeler ve makbuzlar",
        countBadgeText = if (financeCount > 0) "${studentItem.subscriptions.size}" else null,
        expanded = expandedSection == "finance",
        onToggleOrClick = { onToggleSection("finance") },
        modifier = Modifier.testTag("student_account_finance_card"),
      ) {
        financeBody()
      }
    } else {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth().testTag("student_account_finance_card"),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(text = strings.financialDuesAndReceiptsSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          financeBody()
        }
      }
    }

    val notesBody: @Composable () -> Unit = {
      if (myVisibleNotes.isEmpty()) {
        Text(text = strings.noStudentNotesYet, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      } else {
        myVisibleNotes.forEach { note ->
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth().testTag("student_visible_note_${note.noteId}"),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text(text = note.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Text(text = note.details, style = MaterialTheme.typography.bodySmall)
              Text(
                text = "${note.authorName} • ${QrTokenCodec.formatEpochToDateTimeHhMmSs(note.createdAtEpochMs)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    if (collapsible) {
      AthleticProfileSectionRowCard(
        icon = Icons.Rounded.NoteAlt,
        title = strings.notesVisibleToMeSection,
        subtitle = if (isAr) "الملاحظات والتوجيهات المصرح بها لك" else "Size görünür notlar ve geri bildirimler",
        countBadgeText = if (myVisibleNotes.isNotEmpty()) "${myVisibleNotes.size}" else null,
        expanded = expandedSection == "notes",
        onToggleOrClick = { onToggleSection("notes") },
        modifier = Modifier.testTag("student_account_notes_card"),
      ) {
        notesBody()
      }
    } else {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth().testTag("student_account_notes_card"),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.NoteAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(text = strings.notesVisibleToMeSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          notesBody()
        }
      }
    }

    val pdfBody: @Composable () -> Unit = {
      CvExportOptionsPanel(
        options = cvOptions,
        onOptionsChange = { cvOptions = it },
        isReadOnlyFinance = false,
        strings = strings,
      )
      fun buildStudentReport() =
        AttendancePdfReportGenerator.buildStudentComprehensiveReport(
          academyName = state.profile.displayName(lang),
          centerId = state.activeCenterId,
          student = studentItem,
          generalLogs = myGateLogs,
          courseRecords = myCourseAttendance,
          attendanceAudits = state.attendanceAuditLogs.filter { it.studentId == stuId },
          notes = myVisibleNotes,
          noteAudits = state.studentNoteAuditLogs.filter { it.studentId == stuId },
          language = lang,
          currencySymbol = cur,
          strings = strings,
          includeFinancials = cvOptions.includeFinancials,
          options = cvOptions,
          viewerRole = com.example.model.UserRole.STUDENT,
        )

      if (pdfErr != null) {
        Text(text = pdfErr.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
      }
      val studentOwner =
        PdfImageOwner(
          centerId = state.activeCenterId,
          ownerType = PdfImageOwnerType.STUDENT,
          ownerId = stuId,
        )
      val accessCtx =
        PdfExportAccessContext(
          isLoggedIn = state.isLoggedIn,
          actorRole = com.example.model.UserRole.STUDENT,
          actorCenterId = state.activeCenterId,
          actorLinkedEntityId = state.activeUser?.linkedEntityId ?: state.activeStudentProfile?.id ?: stuId,
          allowCoachViewFinance = false,
        )
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = {
            pdfErr = null
            val report = buildStudentReport()
            AttendancePdfReportGenerator.exportStructuredReportToPdfFile(
              context = context,
              centerId = state.activeCenterId,
              fileNamePrefix = "student_${stuId}_comprehensive",
              report = report,
              logoPathOrUri = state.profile.customLogoUri,
              avatarPathOrUri = if (cvOptions.includePhoto) studentItem.student.photoUri else null,
              avatarOwner = studentOwner,
              accessContext = accessCtx,
              isFinancialReport = report.financialSummary != null,
              includePhoto = cvOptions.includePhoto,
            ).onSuccess { generatedStudentPdf = it }
              .onFailure { pdfErr = it.message }
          },
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("student_generate_pdf_btn"),
        ) {
          Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(strings.generatePdfAction, fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
          onClick = {
            val report = buildStudentReport()
            AttendancePdfReportGenerator.printStructuredReport(
              context = context,
              jobName = "AKD-Student-${stuId}-${RegistrationDateCalculator.todayIso()}",
              report = report,
              logoPathOrUri = state.profile.customLogoUri,
              avatarPathOrUri = if (cvOptions.includePhoto) studentItem.student.photoUri else null,
              centerId = state.activeCenterId,
              avatarOwner = studentOwner,
              accessContext = accessCtx,
              isFinancialReport = report.financialSummary != null,
              includePhoto = cvOptions.includePhoto,
            )
          },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("student_print_pdf_btn"),
        ) {
          Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(strings.printPdfAction)
        }
      }
      generatedStudentPdf?.let { file ->
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = { CoachPdfReportGenerator.openPdfFile(context, file) },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("student_open_pdf_btn"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(strings.openPdfAction)
          }
          OutlinedButton(
            onClick = { CoachPdfReportGenerator.sharePdfFile(context, file, strings.comprehensiveStudentReportAction) },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("student_share_pdf_btn"),
          ) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(strings.sharePdfAction)
          }
          OutlinedButton(
            onClick = { savePdfLauncher.launch(file.name) },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("student_save_pdf_btn"),
          ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(strings.savePdfAction)
          }
        }
      }
    }

    if (collapsible) {
      AthleticProfileSectionRowCard(
        icon = Icons.Rounded.PictureAsPdf,
        title = strings.comprehensiveStudentReportAction,
        subtitle = if (isAr) "تصدير ملف PDF رياضي بخيارات خصوصية آمنة" else "Gizlilik ayarlı sportif PDF raporu",
        expanded = expandedSection == "pdf",
        onToggleOrClick = { onToggleSection("pdf") },
        modifier = Modifier.testTag("student_account_pdf_card"),
      ) {
        pdfBody()
      }
    } else {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().testTag("student_account_pdf_card"),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = strings.comprehensiveStudentReportAction,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          pdfBody()
        }
      }
    }
  }
}

@Composable
private fun StudentInfoRow(
  label: String,
  value: String,
  ltrIsolated: Boolean = false,
) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.42f))
    if (ltrIsolated) {
      androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr,
      ) {
        Text(
          text = com.example.ui.components.isolateBidiLtrText(value),
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.weight(0.58f),
        )
      }
    } else {
      Text(text = value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.58f))
    }
  }
}
