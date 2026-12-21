package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.ProfileDocumentStorage
import com.example.domain.QrTokenCodec
import com.example.domain.RegistrationDateCalculator
import com.example.localization.AppStrings
import com.example.model.ActualClassSession
import com.example.model.AppLanguage
import com.example.model.AttendanceRecord
import com.example.model.Coach
import com.example.model.CoachAccrual
import com.example.model.CoachAssignmentHistory
import com.example.model.CoachDocument
import com.example.model.CoachEvaluation
import com.example.model.CoachFinancialAdjustment
import com.example.model.CoachFinancialAgreement
import com.example.model.CoachPaymentType
import com.example.model.CoachPayout
import com.example.model.CoachPdfReportType
import com.example.model.CoachProfileDetails
import com.example.model.CoachReportPeriodMode
import com.example.model.CoachRewardOrGift
import com.example.model.CourseListItem
import com.example.model.Enrollment
import com.example.model.EnrollmentStatus
import com.example.model.ProfileErrorCode
import com.example.model.ProfileOperationException
import com.example.model.StudentListItem
import com.example.model.StudentNote
import com.example.model.TrainingGroup
import com.example.model.UserRole
import java.io.File

data class CoachReportFilterConfig(
  val periodMode: CoachReportPeriodMode = CoachReportPeriodMode.ALL_TIME,
  val periodMonth: String = RegistrationDateCalculator.todayIso().take(7),
  val startDateIso: String = "",
  val endDateIso: String = "",
  val year: String = RegistrationDateCalculator.todayIso().take(4),
  val courseId: String? = null,
  val groupId: String? = null,
  val studentStatusFilter: EnrollmentStatus? = null,
)

object CoachPdfReportGenerator {

  private fun periodLabel(
    filter: CoachReportFilterConfig,
    strings: AppStrings,
  ): String =
    when (filter.periodMode) {
      CoachReportPeriodMode.MONTHLY -> "${strings.reportPeriodMonthly}: ${filter.periodMonth}"
      CoachReportPeriodMode.DATE_RANGE ->
        "${strings.reportPeriodDateRange}: ${filter.startDateIso.ifBlank { "-" }} → ${filter.endDateIso.ifBlank { "-" }}"
      CoachReportPeriodMode.YEARLY -> "${strings.reportPeriodYearly}: ${filter.year}"
      CoachReportPeriodMode.ALL_TIME -> strings.reportPeriodAllTime
    }

  private fun matchesDateFilter(dateIso: String, filter: CoachReportFilterConfig): Boolean {
    val clean = dateIso.trim()
    return when (filter.periodMode) {
      CoachReportPeriodMode.ALL_TIME -> true
      CoachReportPeriodMode.MONTHLY ->
        filter.periodMonth.isBlank() || clean.startsWith(filter.periodMonth.trim())
      CoachReportPeriodMode.YEARLY ->
        filter.year.isBlank() || clean.startsWith("${filter.year.trim()}-") || clean == filter.year.trim()
      CoachReportPeriodMode.DATE_RANGE -> {
        val start = filter.startDateIso.trim()
        val end = filter.endDateIso.trim()
        if (clean.isBlank()) return false
        val geStart = start.isBlank() || clean >= start
        val leEnd = end.isBlank() || clean <= end
        geStart && leEnd
      }
    }
  }

  private fun matchesPeriodKeyFilter(periodKey: String, createdAtEpochMs: Long, filter: CoachReportFilterConfig): Boolean {
    val pk = periodKey.trim()
    val createdIso = RegistrationDateCalculator.epochMsToIso(createdAtEpochMs)
    return when (filter.periodMode) {
      CoachReportPeriodMode.ALL_TIME -> true
      CoachReportPeriodMode.MONTHLY ->
        filter.periodMonth.isBlank() || pk == filter.periodMonth.trim()
      CoachReportPeriodMode.YEARLY ->
        filter.year.isBlank() || pk.startsWith("${filter.year.trim()}-") || createdIso.startsWith("${filter.year.trim()}-")
      CoachReportPeriodMode.DATE_RANGE -> {
        val start = filter.startDateIso.trim()
        val end = filter.endDateIso.trim()
        if (pk.matches(Regex("\\d{4}-\\d{2}"))) {
          val monthStart = "$pk-01"
          val monthEnd = "$pk-31"
          val afterStart = start.isBlank() || monthEnd >= start
          val beforeEnd = end.isBlank() || monthStart <= end
          afterStart && beforeEnd
        } else {
          matchesDateFilter(createdIso, filter)
        }
      }
    }
  }

  fun buildCoachCvReport(
    academyName: String,
    coach: Coach,
    details: CoachProfileDetails?,
    documents: List<CoachDocument>,
    courses: List<CourseListItem>,
    groups: List<TrainingGroup>,
    language: AppLanguage,
    strings: AppStrings,
    options: CvExportOptions = CvExportOptions(),
    viewerRole: UserRole = UserRole.COACH,
    actualSessions: List<ActualClassSession> = emptyList(),
    attendanceRecords: List<AttendanceRecord> = emptyList(),
    coachAgreements: List<CoachFinancialAgreement> = emptyList(),
    coachAccruals: List<CoachAccrual> = emptyList(),
    currencySymbol: String = "",
  ): StructuredPdfReport {
    val effectiveOptions = options.normalizedForRole(viewerRole)
    val isRtl = language == AppLanguage.AR
    val iso = { text: String -> AttendancePdfReportGenerator.isolateBidi(text, isRtl) }
    val todayIso = RegistrationDateCalculator.todayIso()
    val displayName = coach.name.get(language)
    val joinDate =
      RegistrationDateCalculator.formatCoachJoinDateOrDash(
        details?.joinDateIso,
        coach.createdAtEpochMs,
      )
    val specLabel =
      coach.specializations.joinToString(", ") { it.name.get(language) }.ifBlank { coach.specialty.name }
    val coachCourses =
      courses.filter { c ->
        c.course.coachId == coach.coachId || groups.any { g -> g.courseId == c.id && g.coachId == coach.coachId }
      }
    val coachCourseIds = coachCourses.map { it.id }.toSet()
    val coachGroups = groups.filter { it.coachId == coach.coachId || coachCourses.any { c -> c.id == it.courseId } }
    val coachDocs = documents.filter { it.coachId == coach.coachId }
    val statusText =
      if (coach.status == com.example.model.CoachAccountStatus.ACTIVE) strings.activeLabel else strings.archivedLabel

    // adminNotes are NEVER emitted in the Athletic CV regardless of role or toggle.
    val personalLines = buildList {
      add(iso("${strings.coachLabel}: $displayName (${coach.coachId})"))
      add(iso("${strings.specializationLabel}: $specLabel"))
      if (effectiveOptions.hidePrivateData) {
        add(iso("${strings.phoneLabel}: ${strings.cvPrivateHiddenValue}"))
      } else {
        add(iso("${strings.phoneLabel}: ${coach.phone.ifBlank { "-" }}"))
        coach.email?.takeIf { it.isNotBlank() }?.let { add(iso("${strings.emailOptionalLabel}: $it")) }
        coach.nationalId?.takeIf { it.isNotBlank() }?.let { add(iso("ID: $it")) }
      }
      add(iso("${strings.coachJoinDateLabel}: $joinDate"))
      add(iso("${strings.statusLabel}: $statusText"))
      add(iso("${strings.coursesTitle}: ${coachCourses.size} | ${strings.groupLabel}: ${coachGroups.size}"))
    }

    val cvLines = buildList {
      add(iso("${strings.coachBioLabel}: ${details?.bio?.ifBlank { "-" } ?: "-"}"))
      add(iso("${strings.coachQualificationsLabel}: ${details?.qualifications?.ifBlank { "-" } ?: "-"}"))
      add(iso("${strings.coachCertificationsLabel}: ${details?.certifications?.ifBlank { "-" } ?: "-"}"))
      add(iso("${strings.coachCompletedCoursesLabel}: ${details?.completedCourses?.ifBlank { "-" } ?: "-"}"))
      add(iso("${strings.coachExperienceLabel}: ${details?.experience?.ifBlank { "-" } ?: "-"}"))
      add(iso("${strings.coachAchievementsLabel}: ${details?.achievements?.ifBlank { "-" } ?: "-"}"))
      add(iso("${strings.coachSkillsLabel}: ${details?.skills?.ifBlank { "-" } ?: "-"}"))
    }

    val docLines =
      coachDocs
        .map { doc ->
          val issueDate = doc.issueDateIso.ifBlank { RegistrationDateCalculator.epochMsToIso(doc.createdAtEpochMs) }
          val base = "${doc.title} | ${doc.docType.name} | $issueDate"
          val withNotes =
            if (!effectiveOptions.hidePrivateData && doc.notes.isNotBlank()) "$base | ${doc.notes}" else base
          iso(withNotes)
        }
        .ifEmpty { listOf(strings.noDocumentsAttachedYet) }

    val assignedLines =
      coachCourses
        .map { c ->
          val grps = coachGroups.filter { it.courseId == c.id }.joinToString(", ") { it.name.get(language) }
          iso("${c.title.get(language)} | ${c.scheduleSummary.get(language)} | ${strings.groupLabel}: ${grps.ifBlank { "-" }}")
        }
        .ifEmpty { listOf("-") }

    val sections = mutableListOf(
      ReportSection("1. ${strings.coachSectionPersonal}", personalLines),
      ReportSection("2. ${strings.coachSectionCv}", cvLines),
      ReportSection("3. ${strings.coachDocumentsTitle}", docLines),
      ReportSection("4. ${strings.coachSectionCourses}", assignedLines),
    )

    val scopedSessions =
      actualSessions.filter { ses -> ses.coachId == coach.coachId || ses.courseId in coachCourseIds }
    val scopedAttendance =
      attendanceRecords.filter { rec -> rec.courseId in coachCourseIds }
    val executedCount =
      scopedSessions.count { it.status == com.example.model.ActualClassSessionStatus.EXECUTED }

    // Append section 5 only when attendance toggle is ON and activity records exist,
    // preserving the 4-section baseline for empty/default CV reports.
    if (effectiveOptions.includeAttendance && (scopedSessions.isNotEmpty() || scopedAttendance.isNotEmpty())) {
      val attendanceLines = buildList {
        add(iso("${strings.executedSessionsCountLabel}: $executedCount | ${strings.attendanceSummaryHeader}: ${scopedAttendance.size}"))
        scopedAttendance.take(40).forEach { rec ->
          val t = QrTokenCodec.formatTimeWithSecondsDisplay(rec.checkInTime, rec.recordedAtEpochMs)
          add(
            iso(
              "${rec.dateIso} | ${rec.courseTitleSnapshot.get(language)} | ${AttendancePdfReportGenerator.statusLabel(rec.status, strings)} | $t",
            ),
          )
        }
        if (scopedAttendance.isEmpty()) {
          scopedSessions.take(25).forEach { s ->
            add(iso("${s.sessionDateIso} | ${s.hall.get(language)} | ${s.status.name}"))
          }
        }
      }
      sections += ReportSection("${sections.size + 1}. ${strings.attendanceModeCourses} & ${strings.executedSessionsCountLabel}", attendanceLines)
    }

    // Append financial summary ONLY when explicitly enabled by MANAGER (never COACH Read Only).
    val scopedAgreements = coachAgreements.filter { it.coachId == coach.coachId }
    val scopedAccruals = coachAccruals.filter { it.coachId == coach.coachId }
    if (effectiveOptions.includeFinancials && viewerRole == UserRole.MANAGER && (scopedAgreements.isNotEmpty() || scopedAccruals.isNotEmpty())) {
      val totalDue = scopedAccruals.sumOf { it.netPayableAmount }
      val totalPaid = scopedAccruals.sumOf { it.paidAmount }
      val totalRemaining = scopedAccruals.sumOf { it.remainingAmount }
      val cur = currencySymbol.trim()
      val finLines = buildList {
        add(iso("${strings.netPayableLabel}: $totalDue $cur | ${strings.paidOutLabel}: $totalPaid $cur | ${strings.unpaidRemainingLabel}: $totalRemaining $cur"))
        scopedAgreements.take(10).forEach { agr ->
          val range = "${agr.startDateIso} → ${agr.endDateIso.ifBlank { strings.ongoingLabel }}"
          val st = if (agr.isActive) strings.activeLabel else strings.historicalRetiredLabel
          add(iso("${agr.agreementId.takeLast(6)} | ${agr.paymentType.name} | $range | [$st]"))
        }
      }
      sections += ReportSection("${sections.size + 1}. ${strings.financeSummaryHeader}", finLines)
    }

    val kpis = buildList {
      add(CvKpiItem(label = strings.coursesTitle, value = "${coachCourses.size}"))
      add(CvKpiItem(label = strings.groupLabel, value = "${coachGroups.size}"))
      add(CvKpiItem(label = strings.coachDocumentsTitle, value = "${coachDocs.size}"))
      if (effectiveOptions.includeAttendance && scopedSessions.isNotEmpty()) {
        add(CvKpiItem(label = strings.executedSessionsCountLabel, value = "$executedCount"))
      } else {
        add(CvKpiItem(label = strings.coachJoinDateLabel, value = joinDate.take(7).ifBlank { "-" }))
      }
    }

    val metaChips = buildList {
      add(iso("ID: ${coach.coachId}"))
      add(iso(joinDate))
    }

    val cvHeader =
      CvHeaderMetadata(
        brandTitle = "YAVUZ27",
        badgeLabel = strings.cvBadgeAthleticCoach,
        fullName = displayName,
        subtitle = iso("$academyName • $specLabel"),
        statusLabel = statusText,
        initials = AttendancePdfReportGenerator.extractInitials(displayName),
        metaChips = metaChips,
        kpis = kpis,
        generatedDateIso = todayIso,
      )

    // Structured two-column info grid (empty fields omitted automatically by renderer).
    val infoFields = buildList {
      add(CvInfoField(strings.coachLabel, iso(displayName)))
      add(CvInfoField(strings.specializationLabel, iso(specLabel)))
      add(CvInfoField(strings.coachJoinDateLabel, iso(joinDate)))
      add(CvInfoField(strings.statusLabel, statusText))
      if (effectiveOptions.hidePrivateData) {
        add(CvInfoField(strings.phoneLabel, strings.cvPrivateHiddenValue))
      } else {
        if (coach.phone.isNotBlank()) add(CvInfoField(strings.phoneLabel, iso(coach.phone)))
        coach.email?.takeIf { it.isNotBlank() }?.let { add(CvInfoField(strings.emailOptionalLabel, iso(it))) }
        coach.nationalId?.takeIf { it.isNotBlank() }?.let { add(CvInfoField("ID", iso(it))) }
      }
      details?.bio?.takeIf { it.isNotBlank() }?.let { add(CvInfoField(strings.coachBioLabel, iso(it))) }
      details?.qualifications?.takeIf { it.isNotBlank() }?.let { add(CvInfoField(strings.coachQualificationsLabel, iso(it))) }
      details?.certifications?.takeIf { it.isNotBlank() }?.let { add(CvInfoField(strings.coachCertificationsLabel, iso(it))) }
      details?.completedCourses?.takeIf { it.isNotBlank() }?.let { add(CvInfoField(strings.coachCompletedCoursesLabel, iso(it))) }
      details?.experience?.takeIf { it.isNotBlank() }?.let { add(CvInfoField(strings.coachExperienceLabel, iso(it))) }
      details?.achievements?.takeIf { it.isNotBlank() }?.let { add(CvInfoField(strings.coachAchievementsLabel, iso(it))) }
      details?.skills?.takeIf { it.isNotBlank() }?.let { add(CvInfoField(strings.coachSkillsLabel, iso(it))) }
    }

    val tables = mutableListOf<CvTableBlock>()
    val courseTableRows =
      coachCourses.map { c ->
        val grps = coachGroups.filter { it.courseId == c.id }.joinToString(", ") { it.name.get(language) }.ifBlank { "-" }
        CvTableRow(listOf(iso(c.title.get(language)), iso(grps), iso(c.scheduleSummary.get(language))))
      }
    tables +=
      CvTableBlock(
        sectionTitle = "${tables.size + 2}. ${strings.coachSectionCourses} & ${strings.groupLabel}",
        columns = listOf(
          CvTableColumn(strings.coursesTitle, 2.3f),
          CvTableColumn(strings.groupLabel, 1.9f),
          CvTableColumn(strings.navSchedule, 2.2f),
        ),
        rows = courseTableRows,
        emptyMessage = "-",
      )

    val docTableRows =
      coachDocs.map { doc ->
        val issueDate = doc.issueDateIso.ifBlank { RegistrationDateCalculator.epochMsToIso(doc.createdAtEpochMs) }
        val noteCol = if (!effectiveOptions.hidePrivateData && doc.notes.isNotBlank()) iso(doc.notes) else "-"
        CvTableRow(listOf(iso(doc.title), doc.docType.name, iso(issueDate), noteCol))
      }
    tables +=
      CvTableBlock(
        sectionTitle = "${tables.size + 2}. ${strings.coachDocumentsTitle}",
        columns = listOf(
          CvTableColumn(strings.coachDocumentsTitle, 2.4f),
          CvTableColumn(strings.statusLabel, 1.4f),
          CvTableColumn(strings.coachJoinDateLabel, 1.3f),
          CvTableColumn(strings.studentNotesTitle, 1.7f),
        ),
        rows = docTableRows,
        emptyMessage = strings.noDocumentsAttachedYet,
      )

    if (effectiveOptions.includeAttendance && (scopedSessions.isNotEmpty() || scopedAttendance.isNotEmpty())) {
      val actRows =
        if (scopedAttendance.isNotEmpty()) {
          scopedAttendance.take(40).map { rec ->
            val t = QrTokenCodec.formatTimeWithSecondsDisplay(rec.checkInTime, rec.recordedAtEpochMs)
            CvTableRow(listOf(iso(rec.dateIso), iso(rec.courseTitleSnapshot.get(language)), AttendancePdfReportGenerator.statusLabel(rec.status, strings), iso(t)))
          }
        } else {
          scopedSessions.take(25).map { s ->
            CvTableRow(listOf(iso(s.sessionDateIso), iso(s.hall.get(language)), s.status.name, iso("${s.startMinuteOfDay / 60}:${(s.startMinuteOfDay % 60).toString().padStart(2, '0')}")))
          }
        }
      tables +=
        CvTableBlock(
          sectionTitle = "${tables.size + 2}. ${strings.attendanceModeCourses} & ${strings.executedSessionsCountLabel}",
          columns = listOf(
            CvTableColumn(strings.filterPeriodStartLabel, 1.3f),
            CvTableColumn(strings.coursesTitle, 2.2f),
            CvTableColumn(strings.statusLabel, 1.4f),
            CvTableColumn(strings.checkInTimeLabel, 1.2f),
          ),
          rows = actRows,
          emptyMessage = strings.noGeneralLogsFound,
        )
    }

    var financialSummary: CvFinancialSummaryBlock? = null
    if (effectiveOptions.includeFinancials && viewerRole == UserRole.MANAGER && (scopedAgreements.isNotEmpty() || scopedAccruals.isNotEmpty())) {
      val totalDue = scopedAccruals.sumOf { it.netPayableAmount }
      val totalPaid = scopedAccruals.sumOf { it.paidAmount }
      val totalRemaining = scopedAccruals.sumOf { it.remainingAmount }
      val cur = currencySymbol.trim()
      val finRows =
        scopedAgreements.take(10).map { agr ->
          val range = "${agr.startDateIso} → ${agr.endDateIso.ifBlank { strings.ongoingLabel }}"
          val st = if (agr.isActive) strings.activeLabel else strings.historicalRetiredLabel
          CvTableRow(listOf(iso(agr.agreementId.takeLast(6)), agr.paymentType.name, iso(range), st))
        }
      financialSummary =
        CvFinancialSummaryBlock(
          sectionTitle = "${tables.size + 2}. ${strings.financeSummaryHeader}",
          metrics = listOf(
            CvKpiItem(strings.netPayableLabel, iso("$totalDue $cur")),
            CvKpiItem(strings.paidOutLabel, iso("$totalPaid $cur")),
            CvKpiItem(strings.unpaidRemainingLabel, iso("$totalRemaining $cur")),
            CvKpiItem(strings.effectiveAgreementsHeader, "${scopedAgreements.size}"),
          ),
          columns = listOf(
            CvTableColumn("ID", 1.1f),
            CvTableColumn(strings.statusLabel, 1.8f),
            CvTableColumn(strings.reportPeriodLabel, 2.3f),
            CvTableColumn(strings.activeLabel, 1.3f),
          ),
          rows = finRows,
        )
    }

    return StructuredPdfReport(
      title = "$academyName — ${strings.pdfReportCoachCv}",
      subtitle = iso("$displayName | $todayIso"),
      isRtl = isRtl,
      sections = sections,
      cvHeader = cvHeader,
      infoSectionTitle = "1. ${strings.coachSectionPersonal}",
      infoFields = infoFields,
      tables = tables,
      financialSummary = financialSummary,
    )
  }

  fun buildCoachFinancialReport(
    academyName: String,
    coach: Coach,
    details: CoachProfileDetails?,
    agreements: List<CoachFinancialAgreement>,
    accruals: List<CoachAccrual>,
    adjustments: List<CoachFinancialAdjustment>,
    payouts: List<CoachPayout>,
    rewards: List<CoachRewardOrGift>,
    courses: List<CourseListItem>,
    filter: CoachReportFilterConfig,
    currencySymbol: String,
    language: AppLanguage,
    strings: AppStrings,
    viewerRole: UserRole,
  ): Result<StructuredPdfReport> = runCatching {
    if (viewerRole == UserRole.STUDENT) {
      throw ProfileOperationException(ProfileErrorCode.PERMISSION_DENIED)
    }
    if (viewerRole == UserRole.COACH && details?.allowCoachViewFinance == false) {
      throw ProfileOperationException(ProfileErrorCode.PERMISSION_DENIED)
    }

    val courseTitleById = courses.associate { it.id to it.title.get(language) }
    val scopedAccruals =
      accruals
        .filter { it.coachId == coach.coachId }
        .distinctBy { it.accrualId }
        .filter { matchesPeriodKeyFilter(it.periodKey, it.createdAtEpochMs, filter) }
    val scopedAccrualIds = scopedAccruals.map { it.accrualId }.toSet()

    val scopedAdjustments =
      adjustments
        .filter { it.coachId == coach.coachId }
        .distinctBy { it.adjustmentId }
        .filter { adj ->
          adj.accrualId in scopedAccrualIds ||
            matchesPeriodKeyFilter(adj.periodKey, adj.createdAtEpochMs, filter)
        }

    val scopedPayouts =
      payouts
        .filter { it.coachId == coach.coachId }
        .distinctBy { it.payoutId }
        .filter { p ->
          matchesDateFilter(p.payoutDateIso, filter) ||
            (filter.periodMode == CoachReportPeriodMode.MONTHLY && p.periodKey == filter.periodMonth.trim())
        }

    val scopedRewards =
      rewards
        .filter { it.coachId == coach.coachId }
        .distinctBy { it.rewardId }
        .filter { matchesDateFilter(it.awardDateIso, filter) }

    val cashRewards = scopedRewards.filter { it.rewardType.isCashAffecting }
    val nonCashRewards = scopedRewards.filter { !it.rewardType.isCashAffecting }

    // Historical agreement integrity: resolve each accrual's own linked agreementId first,
    // plus any agreements overlapping the requested period. Never recompute closed accruals.
    val referencedAgreementIds = scopedAccruals.map { it.agreementId }.toSet()
    val effectiveAgreements =
      agreements
        .filter { it.coachId == coach.coachId }
        .distinctBy { it.agreementId }
        .filter { agr ->
          agr.agreementId in referencedAgreementIds ||
            filter.periodMode == CoachReportPeriodMode.ALL_TIME ||
            matchesDateFilter(agr.startDateIso, filter) ||
            agr.isActive
        }

    val totalGross = scopedAccruals.sumOf { it.grossAmount }
    val totalAdj = scopedAccruals.sumOf { it.adjustedNetAmount }
    val totalDue = scopedAccruals.sumOf { it.netPayableAmount }
    val totalPaidOnAccruals = scopedAccruals.sumOf { it.paidAmount }
    val totalPayoutTx = scopedPayouts.sumOf { it.amount }
    val totalPaidDisplay = maxOf(totalPaidOnAccruals, totalPayoutTx)
    val totalRemaining = scopedAccruals.sumOf { it.remainingAmount }

    val agreementLines =
      effectiveAgreements.map { agr ->
        val modeDesc =
          when (agr.paymentType) {
            CoachPaymentType.MONTHLY_FIXED -> "${strings.monthlyFixedLabel}: ${agr.monthlyFixedAmount} $currencySymbol"
            CoachPaymentType.PERCENT_OF_RECEIVED -> "${strings.percentageLabel}: ${agr.percentageDisplay}%"
            CoachPaymentType.PER_EXECUTED_SESSION -> "${strings.perSessionLabel}: ${agr.perSessionAmount} $currencySymbol"
            CoachPaymentType.MIXED ->
              "${strings.mixedAgreementLabel} (${agr.monthlyFixedAmount} $currencySymbol + ${agr.percentageDisplay}% + ${agr.perSessionAmount} $currencySymbol)"
          }
        val range = "${agr.startDateIso} → ${agr.endDateIso.ifBlank { strings.ongoingLabel }}"
        val status = if (agr.isActive) strings.activeLabel else strings.historicalRetiredLabel
        "${agr.agreementId.takeLast(6)} | $modeDesc | $range | [$status]"
      }.ifEmpty { listOf("-") }

    val summaryLines = listOf(
      "${strings.reportPeriodLabel}: ${periodLabel(filter, strings)}",
      "${strings.grossEarnedLabel}: $totalGross $currencySymbol",
      "${strings.adjustmentsLabel}: $totalAdj $currencySymbol",
      "${strings.netPayableLabel}: $totalDue $currencySymbol",
      "${strings.paidOutLabel}: $totalPaidDisplay $currencySymbol",
      "${strings.unpaidRemainingLabel}: $totalRemaining $currencySymbol",
      "${strings.cashIncentivesCountLabel}: ${cashRewards.size} | ${strings.honoraryGiftsCountLabel}: ${nonCashRewards.size}",
    )

    val accrualLines =
      scopedAccruals.map { acc ->
        val cTitle = acc.courseId?.let { courseTitleById[it] }?.let { " ($it)" } ?: ""
        "${acc.periodKey} | ${acc.description.get(language)}$cTitle | ${acc.status.name} | " +
          "${strings.netPayableLabel}: ${acc.netPayableAmount} | ${strings.paidLabel}: ${acc.paidAmount} | " +
          "${strings.remainingLabel}: ${acc.remainingAmount} $currencySymbol [agr:${acc.agreementId.takeLast(6)}]"
      }.ifEmpty { listOf(strings.noAccrualsInPeriod) }

    val payoutLines =
      scopedPayouts.map { pay ->
        "${pay.payoutDateIso} (${pay.periodKey}) | ${pay.amount} $currencySymbol | ${pay.paymentMethod.name} | ${pay.performedBy}" +
          if (pay.notes.isNotBlank()) " | ${pay.notes}" else ""
      }.ifEmpty { listOf(strings.noPayoutsInPeriod) }

    val adjustmentLines =
      scopedAdjustments.map { adj ->
        val sign = if (adj.deltaAmount >= 0) "+" else ""
        "${adj.periodKey} | $sign${adj.deltaAmount} $currencySymbol | ${adj.reason} | ${adj.performedBy}"
      }

    val cashRewardLines =
      cashRewards.map { r ->
        "${r.awardDateIso} | ${r.title} | ${r.estimatedValue ?: 0} $currencySymbol | ${r.deliveryStatus.name} | ${r.reason.ifBlank { "-" }}"
      }.ifEmpty { listOf("-") }

    val nonCashLines =
      nonCashRewards.map { r ->
        val est = r.estimatedValue?.let { "$it $currencySymbol (${strings.nonCashValueTag})" } ?: strings.nonCashValueTag
        "${r.awardDateIso} | ${r.title} | $est | ${r.deliveryStatus.name} | ${r.reason.ifBlank { "-" }}"
      }.ifEmpty { listOf("-") }

    val sections = mutableListOf(
      ReportSection("1. ${strings.financeSummaryHeader}", summaryLines),
      ReportSection("2. ${strings.effectiveAgreementsHeader}", agreementLines),
      ReportSection("3. ${strings.accrualsBreakdownHeader}", accrualLines),
      ReportSection("4. ${strings.payoutsHistoryHeader}", payoutLines),
    )
    if (adjustmentLines.isNotEmpty()) {
      sections += ReportSection("${sections.size + 1}. ${strings.adjustmentsHistoryHeader}", adjustmentLines)
    }
    sections += ReportSection("${sections.size + 1}. ${strings.cashIncentivesHeader}", cashRewardLines)
    sections += ReportSection("${sections.size + 1}. ${strings.honoraryGiftsSeparatedHeader}", nonCashLines)

    StructuredPdfReport(
      title = "$academyName — ${strings.pdfReportCoachFinance}",
      subtitle = "${coach.name.get(language)} | ${periodLabel(filter, strings)}",
      isRtl = language == AppLanguage.AR,
      sections = sections,
    )
  }

  private fun studentBirthBit(
    birthLabel: String,
    birthDateIso: String,
    isRtl: Boolean,
  ): String =
    if (birthDateIso.isNotBlank()) {
      "$birthLabel: ${AttendancePdfReportGenerator.isolateBidi(birthDateIso, isRtl)} | "
    } else {
      ""
    }

  fun buildCoachStudentsListReport(
    academyName: String,
    coach: Coach,
    students: List<StudentListItem>,
    courses: List<CourseListItem>,
    groups: List<TrainingGroup>,
    enrollments: List<Enrollment>,
    filter: CoachReportFilterConfig,
    language: AppLanguage,
    strings: AppStrings,
    viewerRole: UserRole,
  ): StructuredPdfReport {
    val includeStudentPii = (viewerRole == UserRole.MANAGER)
    val courseTitleById = courses.associate { it.id to it.title.get(language) }
    val groupNameById = groups.associate { it.groupId to it.name.get(language) }

    val coachCourseIds =
      (courses.filter { it.course.coachId == coach.coachId }.map { it.id } +
        groups.filter { it.coachId == coach.coachId }.map { it.courseId }).toSet()
    val coachGroupIds =
      groups.filter { it.coachId == coach.coachId || it.courseId in coachCourseIds }.map { it.groupId }.toSet()

    val matchingEnrollments =
      enrollments.filter { enr ->
        val belongsToCoach = enr.courseId in coachCourseIds || enr.groupId in coachGroupIds
        val matchesCourse = filter.courseId.isNullOrBlank() || enr.courseId == filter.courseId
        val matchesGroup = filter.groupId.isNullOrBlank() || enr.groupId == filter.groupId
        val matchesStatus = filter.studentStatusFilter == null || enr.status == filter.studentStatusFilter
        val enrolledIso = RegistrationDateCalculator.epochMsToIso(enr.enrolledAtEpochMs)
        val matchesPeriod = matchesDateFilter(enrolledIso, filter)
        belongsToCoach && matchesCourse && matchesGroup && matchesStatus && matchesPeriod
      }

    val matchingStudentIds = matchingEnrollments.map { it.studentId }.toSet()
    val linkedStudents =
      students.filter { stu ->
        val enrolledMatch = stu.id in matchingStudentIds
        val primaryMatchNoCourseFilter =
          filter.courseId.isNullOrBlank() &&
            filter.groupId.isNullOrBlank() &&
            filter.studentStatusFilter == null &&
            filter.periodMode == CoachReportPeriodMode.ALL_TIME &&
            stu.student.primaryCoachId == coach.coachId
        enrolledMatch || primaryMatchNoCourseFilter
      }.distinctBy { it.id }

    val filterSummary = buildList {
      add("${strings.coachLabel}: ${coach.name.get(language)}")
      add("${strings.reportPeriodLabel}: ${periodLabel(filter, strings)}")
      filter.courseId?.takeIf { it.isNotBlank() }?.let { cid ->
        add("${strings.coursesTitle}: ${courseTitleById[cid] ?: cid}")
      }
      filter.groupId?.takeIf { it.isNotBlank() }?.let { gid ->
        add("${strings.groupLabel}: ${groupNameById[gid] ?: gid}")
      }
      add("${strings.totalStudentsCountLabel}: ${linkedStudents.size}")
    }

    val rowLines =
      if (linkedStudents.isEmpty()) {
        listOf(strings.noMatchingStudents)
      } else {
        linkedStudents.mapIndexed { idx, stu ->
          val stuEnrs = matchingEnrollments.filter { it.studentId == stu.id }
          val coursesStr =
            stuEnrs.mapNotNull { courseTitleById[it.courseId] }.distinct().joinToString(", ")
              .ifBlank { stu.courses.joinToString(", ") { it.title.get(language) }.ifBlank { "-" } }
          val groupsStr =
            stuEnrs.mapNotNull { groupNameById[it.groupId] }.distinct().joinToString(", ")
              .ifBlank { stu.groups.joinToString(", ") { it.name.get(language) }.ifBlank { "-" } }
          val latestEnrDate =
            stuEnrs.maxOfOrNull { it.enrolledAtEpochMs }?.let { RegistrationDateCalculator.epochMsToIso(it) }
              ?: stu.student.trainingStartDateIso.ifBlank { "-" }
          val birthLabel =
            strings.birthDateLabel
              .removeSuffix(" (YYYY-MM-DD) *")
              .removeSuffix(" (YYYY-AA-GG) *")
          val birthBit =
            studentBirthBit(
              birthLabel = birthLabel,
              birthDateIso = stu.student.birthDateIso,
              isRtl = language == AppLanguage.AR,
            )
          val base =
            "${idx + 1}. ${stu.name.get(language)} | ${strings.coursesTitle}: $coursesStr | " +
              "${strings.groupLabel}: $groupsStr | ${strings.levelLabel}: ${stu.beltOrLevel.get(language)} | " +
              "${birthBit}${strings.startDateShortLabel}: ${AttendancePdfReportGenerator.isolateBidi(latestEnrDate, language == AppLanguage.AR)} | ${strings.attendanceRateLabel}: ${stu.student.attendanceRate}%"
          if (includeStudentPii) {
            "$base | ${strings.phoneLabel}: ${AttendancePdfReportGenerator.isolateBidi(stu.phone, language == AppLanguage.AR)}"
          } else {
            base
          }
        }
      }

    return StructuredPdfReport(
      title = "$academyName — ${strings.pdfReportCoachStudents}",
      subtitle = "${coach.name.get(language)} | ${RegistrationDateCalculator.todayIso()}",
      isRtl = language == AppLanguage.AR,
      sections = listOf(
        ReportSection("1. ${strings.reportFilterSummaryHeader}", filterSummary),
        ReportSection("2. ${strings.linkedStudentsListHeader}", rowLines),
      ),
    )
  }

  fun buildCoachActivityReport(
    academyName: String,
    coach: Coach,
    details: CoachProfileDetails?,
    courses: List<CourseListItem>,
    groups: List<TrainingGroup>,
    assignmentHistory: List<CoachAssignmentHistory>,
    actualSessions: List<ActualClassSession>,
    attendanceRecords: List<AttendanceRecord>,
    evaluations: List<CoachEvaluation>,
    studentNotes: List<StudentNote>,
    filter: CoachReportFilterConfig,
    language: AppLanguage,
    strings: AppStrings,
  ): StructuredPdfReport {
    val coachCourseIds =
      (courses.filter { it.course.coachId == coach.coachId }.map { it.id } +
        groups.filter { it.coachId == coach.coachId }.map { it.courseId }).toSet()
    val coachCourses = courses.filter { it.id in coachCourseIds }
    val coachGroups = groups.filter { it.coachId == coach.coachId || it.courseId in coachCourseIds }

    val assignmentLines = buildList {
      coachCourses.forEach { c ->
        val grps = coachGroups.filter { it.courseId == c.id }.joinToString(", ") { it.name.get(language) }
        add("${c.title.get(language)} | ${strings.groupLabel}: ${grps.ifBlank { "-" }} | ${c.scheduleSummary.get(language)}")
      }
      val hist =
        assignmentHistory.filter {
          (it.newCoachId == coach.coachId || it.previousCoachId == coach.coachId) &&
            matchesDateFilter(RegistrationDateCalculator.epochMsToIso(it.createdAtEpochMs), filter)
        }
      if (hist.isNotEmpty()) {
        add("--- ${strings.coachAssignmentHistoryTitle} ---")
        hist.forEach { h ->
          val d = RegistrationDateCalculator.epochMsToIso(h.createdAtEpochMs)
          val targetLabel =
            courses.firstOrNull { it.id == h.targetId }?.title?.get(language)
              ?: groups.firstOrNull { it.groupId == h.targetId }?.name?.get(language)
              ?: "${h.targetType.name}:${h.targetId}"
          val prev = h.previousCoachId ?: "-"
          val next = h.newCoachId ?: "-"
          add("$d | $targetLabel | $prev → $next | ${h.reason.ifBlank { "-" }}")
        }
      }
    }.ifEmpty { listOf("-") }

    val scopedSessions =
      actualSessions.filter { ses ->
        (ses.coachId == coach.coachId || ses.courseId in coachCourseIds) &&
          matchesDateFilter(ses.sessionDateIso, filter)
      }
    val scopedAttendance =
      attendanceRecords.filter { rec ->
        rec.courseId in coachCourseIds && matchesDateFilter(rec.dateIso, filter)
      }
    val sessionAttendanceLines = buildList {
      add(
        "${strings.executedSessionsCountLabel}: ${scopedSessions.count { it.status == com.example.model.ActualClassSessionStatus.EXECUTED }} | " +
          "${strings.attendanceSummaryHeader}: ${scopedAttendance.size}",
      )
      scopedAttendance.take(60).forEach { rec ->
        val t = QrTokenCodec.formatTimeWithSecondsDisplay(rec.checkInTime, rec.recordedAtEpochMs)
        add("${rec.dateIso} | ${rec.courseTitleSnapshot.get(language)} | ${rec.studentNameSnapshot.get(language)} | ${AttendancePdfReportGenerator.statusLabel(rec.status, strings)} | $t")
      }
      if (scopedAttendance.isEmpty() && scopedSessions.isNotEmpty()) {
        scopedSessions.take(40).forEach { s ->
          add("${s.sessionDateIso} | ${s.hall.get(language)} | ${s.status.name}")
        }
      }
    }

    val evalLines =
      evaluations
        .filter { it.coachId == coach.coachId && matchesDateFilter(it.evaluationDateIso, filter) }
        .map { ev ->
          "${ev.evaluationDateIso} | ${ev.rating}/5 | ${ev.evaluatorName} | ${ev.summary}" +
            (if (ev.strengths.isNotBlank()) " | +: ${ev.strengths}" else "") +
            (if (ev.improvements.isNotBlank()) " | Δ: ${ev.improvements}" else "")
        }
        .ifEmpty { listOf("-") }

    val coachUserId = coach.userId?.takeIf { it.isNotBlank() }
    val noteLines =
      studentNotes
        .filter {
          coachUserId != null &&
            it.authorUserId == coachUserId &&
            matchesDateFilter(RegistrationDateCalculator.epochMsToIso(it.createdAtEpochMs), filter)
        }
        .map { n ->
          val d = RegistrationDateCalculator.epochMsToIso(n.createdAtEpochMs)
          "$d | ${n.title} — ${n.details} | ${n.authorName}"
        }
        .ifEmpty { listOf("-") }

    val achievementLines = buildList {
      details?.achievements?.takeIf { it.isNotBlank() }?.let { add("${strings.coachAchievementsLabel}: $it") }
      details?.experience?.takeIf { it.isNotBlank() }?.let { add("${strings.coachExperienceLabel}: $it") }
      val specs = coach.specializations.joinToString(", ") { it.name.get(language) }
      if (specs.isNotBlank()) add("${strings.specializationLabel}: $specs")
    }.ifEmpty { listOf("-") }

    return StructuredPdfReport(
      title = "$academyName — ${strings.pdfReportCoachActivity}",
      subtitle = "${coach.name.get(language)} | ${periodLabel(filter, strings)}",
      isRtl = language == AppLanguage.AR,
      sections = listOf(
        ReportSection("1. ${strings.coachSectionCourses} & ${strings.coachAssignmentHistoryTitle}", assignmentLines),
        ReportSection("2. ${strings.attendanceModeCourses} & ${strings.executedSessionsCountLabel}", sessionAttendanceLines),
        ReportSection("3. ${strings.coachEvaluationsTitle}", evalLines),
        ReportSection("4. ${strings.studentNotesTitle}", noteLines),
        ReportSection("5. ${strings.coachAchievementsLabel}", achievementLines),
      ),
    )
  }

  fun generateCoachPdfFile(
    context: Context,
    centerId: String,
    reportType: CoachPdfReportType,
    coach: Coach,
    report: StructuredPdfReport,
    logoPathOrUri: String? = null,
    includePhoto: Boolean = true,
    ownedAvatarBitmap: OwnedPdfBitmap? = null,
    ownedLogoBitmap: OwnedPdfBitmap? = null,
    accessContext: PdfExportAccessContext? = null,
    onAvatarResolved: ((PdfAvatarResolution) -> Unit)? = null,
  ): Result<File> =
    AttendancePdfReportGenerator.exportStructuredReportToPdfFile(
      context = context,
      centerId = centerId,
      fileNamePrefix = "coach_${coach.coachId}_${reportType.name.lowercase()}",
      report = report,
      logoPathOrUri = logoPathOrUri,
      avatarPathOrUri = if (includePhoto) coach.photoUri else null,
      avatarOwner = PdfImageOwner(
        centerId = centerId,
        ownerType = PdfImageOwnerType.COACH,
        ownerId = coach.coachId,
        usernameHint = coach.username,
      ),
      ownedAvatarBitmap = ownedAvatarBitmap,
      ownedLogoBitmap = ownedLogoBitmap,
      accessContext = accessContext,
      isFinancialReport = reportType == CoachPdfReportType.FINANCIAL || report.financialSummary != null,
      includePhoto = includePhoto,
      onAvatarResolved = onAvatarResolved,
    )

  fun openPdfFile(context: Context, file: File): Result<Unit> = runCatching {
    ActivePdfRegistry.markActive(file)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent =
      Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/pdf")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    context.startActivity(Intent.createChooser(intent, file.name))
  }

  fun sharePdfFile(context: Context, file: File, chooserTitle: String): Result<Unit> = runCatching {
    ActivePdfRegistry.markActive(file)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    context.startActivity(
      Intent.createChooser(intent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
  }

  fun copyPdfToDestinationUri(context: Context, sourceFile: File, destUri: Uri): Result<Unit> = runCatching {
    ActivePdfRegistry.markActive(sourceFile)
    val out =
      context.contentResolver.openOutputStream(destUri)
        ?: error("Unable to open output stream for $destUri")
    out.use { stream ->
      sourceFile.inputStream().use { input ->
        input.copyTo(stream)
      }
    }
  }

  fun openDocumentFile(context: Context, relativePath: String, centerId: String, mimeType: String): Result<Unit> = runCatching {
    val file =
      ProfileDocumentStorage.resolveDocumentFile(context.filesDir, centerId, relativePath)
        ?: throw ProfileOperationException(ProfileErrorCode.DOCUMENT_NOT_FOUND)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val resolvedMime = mimeType.ifBlank { "*/*" }
    val intent =
      Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, resolvedMime)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    context.startActivity(Intent.createChooser(intent, file.name))
  }
}
