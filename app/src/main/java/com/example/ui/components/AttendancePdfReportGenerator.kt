package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import com.example.data.local.ProfileDocumentStorage
import com.example.domain.QrTokenCodec
import com.example.domain.RegistrationDateCalculator
import com.example.localization.AppStrings
import com.example.model.AcademyAttendanceLog
import com.example.model.AppLanguage
import com.example.model.AttendanceAuditLog
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.StudentListItem
import com.example.model.StudentNote
import com.example.model.StudentNoteAuditLog
import com.example.model.UserRole
import java.io.File
import java.io.FileOutputStream

enum class AttendanceReportPeriod {
  DAILY,
  WEEKLY,
  MONTHLY,
}

/**
 * One-tap export toggles for Student and Coach Athletic CV PDFs.
 * Defaults prioritize privacy and safe sharing:
 * - Photo enabled (with strict ownership verification and monogram initials fallback)
 * - Private data hidden (masks phone, email, national ID, guardian phone, address, adminNotes)
 * - Attendance & commitment enabled
 * - Financial / subscription history disabled (and always locked off for Coach Read Only mode)
 */
data class CvExportOptions(
  val includePhoto: Boolean = true,
  val hidePrivateData: Boolean = true,
  val includeAttendance: Boolean = true,
  val includeFinancials: Boolean = false,
) {
  fun normalizedForRole(viewerRole: UserRole): CvExportOptions =
    if (viewerRole == UserRole.COACH) {
      copy(includeFinancials = false)
    } else {
      this
    }
}

data class CvKpiItem(
  val label: String,
  val value: String,
)

data class CvHeaderMetadata(
  val brandTitle: String = "YAVUZ27",
  val badgeLabel: String,
  val fullName: String,
  val subtitle: String,
  val statusLabel: String,
  val initials: String,
  val metaChips: List<String> = emptyList(),
  val kpis: List<CvKpiItem> = emptyList(),
  val generatedDateIso: String = RegistrationDateCalculator.todayIso(),
)

data class ReportSection(
  val title: String,
  val lines: List<String>,
)

data class StructuredPdfReport(
  val title: String,
  val subtitle: String,
  val isRtl: Boolean,
  val sections: List<ReportSection>,
  val cvHeader: CvHeaderMetadata? = null,
  val infoSectionTitle: String = "",
  val infoFields: List<CvInfoField> = emptyList(),
  val tables: List<CvTableBlock> = emptyList(),
  val financialSummary: CvFinancialSummaryBlock? = null,
  val extraNarrativeSections: List<ReportSection> = emptyList(),
)

private sealed interface PdfItem {
  val height: Float
}

private data class SectionTitleItem(val layout: android.text.StaticLayout) : PdfItem {
  override val height: Float = layout.height + 14f
}

private data class BodyLineItem(val layout: android.text.StaticLayout, val striped: Boolean) : PdfItem {
  override val height: Float = layout.height + 6f
}

private data class SpacerItem(override val height: Float = 8f) : PdfItem

object AttendancePdfReportGenerator {

  private const val LRI = "\u2066"
  private const val PDI = "\u2069"
  private const val BRAND_YAVUZ27 = "YAVUZ27"
  private const val MAX_AVATAR_DIM_PX = 320
  private const val MAX_LOGO_DIM_PX = 256
  internal const val MAX_RETAINED_PDF_FILES = 20

  // Matches mixed LTR tokens (emails, ISO dates, HH:mm(:ss) times, phones, ratios 1500/3000, percentages, IDs).
  private val BIDI_LTR_TOKEN_REGEX =
    Regex(
      """[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}|\+?\d[\d\s\-()]{5,}\d|\d{4}-\d{2}-\d{2}|\d{1,2}:\d{2}(?::\d{2})?|\d+(?:[.,]\d+)?/\d+(?:[.,]\d+)?|\d+(?:[.,]\d+)?%|#[A-Za-z0-9_-]+|[A-Za-z][A-Za-z0-9_-]*\d[A-Za-z0-9_-]*""",
    )

  internal fun isolateBidi(text: String, isRtl: Boolean): String {
    if (!isRtl || text.isBlank() || text.contains(LRI)) return text
    return BIDI_LTR_TOKEN_REGEX.replace(text) { match -> "$LRI${match.value}$PDI" }
  }

  internal fun extractInitials(fullName: String): String {
    val tokens =
      fullName
        .trim()
        .split(Regex("""[\s\-_]+"""))
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return "Y27"
    val first = tokens.first().take(1)
    val second = if (tokens.size >= 2) tokens.last().take(1) else tokens.first().drop(1).take(1)
    return (first + second).uppercase().ifBlank { "Y" }
  }

  fun filterDateRange(
    dateIso: String,
    period: AttendanceReportPeriod,
    referenceDateIso: String = RegistrationDateCalculator.todayIso(),
  ): Boolean {
    if (dateIso.isBlank()) return false
    val diff = RegistrationDateCalculator.calculateDaysBetweenSigned(dateIso, referenceDateIso)
    return when (period) {
      AttendanceReportPeriod.DAILY -> dateIso == referenceDateIso
      AttendanceReportPeriod.WEEKLY -> diff in 0..6
      AttendanceReportPeriod.MONTHLY -> diff in 0..29
    }
  }

  fun statusLabel(status: AttendanceStatus, strings: AppStrings): String =
    when (status) {
      AttendanceStatus.PRESENT -> strings.statusPresent
      AttendanceStatus.LATE -> strings.statusLate
      AttendanceStatus.ABSENT -> strings.statusAbsent
      AttendanceStatus.PENDING -> strings.statusPendingLabel
    }

  fun buildAttendanceReport(
    academyName: String,
    centerId: String,
    period: AttendanceReportPeriod,
    singleStudentId: String?,
    generalLogs: List<AcademyAttendanceLog>,
    courseRecords: List<AttendanceRecord>,
    auditLogs: List<AttendanceAuditLog>,
    language: AppLanguage,
    strings: AppStrings,
    referenceDateIso: String = RegistrationDateCalculator.todayIso(),
  ): StructuredPdfReport {
    val isRtl = language == AppLanguage.AR
    val scopedGeneral =
      generalLogs.filter { log ->
        log.centerId == centerId &&
          (singleStudentId == null || log.studentId == singleStudentId) &&
          filterDateRange(log.dateIso, period, referenceDateIso)
      }
    val scopedCourses =
      courseRecords.filter { rec ->
        rec.centerId == centerId &&
          (singleStudentId == null || rec.studentId == singleStudentId) &&
          filterDateRange(rec.dateIso, period, referenceDateIso)
      }
    val relatedIds = (scopedGeneral.map { it.attendanceId } + scopedCourses.map { it.recordId }).toSet()
    val scopedAudits =
      auditLogs.filter { aud ->
        aud.centerId == centerId &&
          (singleStudentId == null || aud.studentId == singleStudentId) &&
          (aud.attendanceId in relatedIds ||
            filterDateRange(RegistrationDateCalculator.epochMsToIso(aud.createdAtEpochMs), period, referenceDateIso))
      }

    val gateLines =
      if (scopedGeneral.isEmpty()) {
        listOf(strings.noGeneralLogsFound)
      } else {
        scopedGeneral.map { log ->
          val inTime = QrTokenCodec.formatTimeWithSecondsDisplay(log.checkInTime, log.checkInEpochMs)
          val outTime =
            if (log.checkOutTime.isNullOrBlank() && log.checkOutEpochMs == null) strings.didNotCheckOutLabel
            else QrTokenCodec.formatTimeWithSecondsDisplay(log.checkOutTime, log.checkOutEpochMs)
          val duration =
            QrTokenCodec.formatDurationHhMmSs(log.checkInEpochMs, log.checkOutEpochMs)
              ?: strings.didNotCheckOutLabel
          isolateBidi(
            "${log.dateIso} | ${log.studentNameSnapshot.get(language)} | ${strings.checkInTimeLabel}: $inTime | ${strings.checkOutTimeLabel}: $outTime | ${strings.stayDurationLabel}: $duration",
            isRtl,
          )
        }
      }

    val courseLines = buildList {
      if (scopedCourses.isEmpty()) {
        add(strings.noGeneralLogsFound)
      } else {
        scopedCourses.forEach { rec ->
          val t = QrTokenCodec.formatTimeWithSecondsDisplay(rec.checkInTime, rec.recordedAtEpochMs)
          add(
            isolateBidi(
              "${rec.dateIso} | ${rec.studentNameSnapshot.get(language)} | ${rec.courseTitleSnapshot.get(language)} | ${statusLabel(rec.status, strings)} | $t",
              isRtl,
            ),
          )
        }
      }
      if (scopedAudits.isNotEmpty()) {
        add("--- ${strings.attendanceModeAudit} ---")
        scopedAudits.forEach { aud ->
          val auditTime = QrTokenCodec.formatEpochToDateTimeHhMmSs(aud.createdAtEpochMs)
          add(
            isolateBidi(
              "$auditTime | ${aud.scope} | ${aud.oldStatus} → ${aud.newStatus} | ${aud.performedBy} (${aud.performedByRole}) | ${aud.reason}",
              isRtl,
            ),
          )
        }
      }
    }

    val periodLabel =
      when (period) {
        AttendanceReportPeriod.DAILY -> strings.reportDailyLabel
        AttendanceReportPeriod.WEEKLY -> strings.reportWeeklyLabel
        AttendanceReportPeriod.MONTHLY -> strings.reportMonthlyLabel
      }
    return StructuredPdfReport(
      title = "$academyName — ${strings.attendanceReportTitle}",
      subtitle = isolateBidi("$periodLabel | $referenceDateIso", isRtl),
      isRtl = isRtl,
      sections =
        listOf(
          ReportSection(title = "1. ${strings.attendanceModeGeneral}", lines = gateLines),
          ReportSection(title = "2. ${strings.attendanceModeCourses} & ${strings.attendanceModeAudit}", lines = courseLines),
        ),
    )
  }

  fun buildStudentComprehensiveReport(
    academyName: String,
    centerId: String,
    student: StudentListItem,
    generalLogs: List<AcademyAttendanceLog>,
    courseRecords: List<AttendanceRecord>,
    attendanceAudits: List<AttendanceAuditLog>,
    notes: List<StudentNote>,
    noteAudits: List<StudentNoteAuditLog>,
    language: AppLanguage,
    currencySymbol: String,
    strings: AppStrings,
    includeFinancials: Boolean,
    options: CvExportOptions = CvExportOptions(
      includePhoto = true,
      hidePrivateData = true,
      includeAttendance = true,
      includeFinancials = includeFinancials,
    ),
    viewerRole: UserRole = if (includeFinancials) UserRole.MANAGER else UserRole.COACH,
  ): StructuredPdfReport {
    val effectiveOptions = options.normalizedForRole(viewerRole)
    val isRtl = language == AppLanguage.AR
    val iso = { text: String -> isolateBidi(text, isRtl) }
    val stuId = student.id
    val displayName = student.name.get(language)
    val levelLabel = student.beltOrLevel.get(language)
    val coursesText = student.courses.joinToString(", ") { it.title.get(language) }.ifBlank { "-" }
    val groupsText = student.groups.joinToString(", ") { it.name.get(language) }.ifBlank { "-" }
    val todayIso = RegistrationDateCalculator.todayIso()
    val statusText = if (student.student.isActive) strings.activeLabel else strings.archivedLabel
    val scopedGeneral = generalLogs.filter { it.centerId == centerId && it.studentId == stuId }
    val scopedCourses = courseRecords.filter { it.centerId == centerId && it.studentId == stuId }
    val scopedAudits = attendanceAudits.filter { it.centerId == centerId && it.studentId == stuId }
    val scopedNotes = notes.filter { it.centerId == centerId && it.studentId == stuId }
    val scopedNoteAudits = noteAudits.filter { it.centerId == centerId && it.studentId == stuId }

    val sections = mutableListOf<ReportSection>()

    // 1. Athletic Profile & Personal Info (sections retained for tests & structured compatibility)
    val infoFields = mutableListOf<CvInfoField>()
    val infoLines = buildList {
      add(iso("${strings.studentNameLabel}: $displayName ($stuId)"))
      add(iso("${strings.levelLabel}: $levelLabel"))
      add(iso("${strings.coursesTitle}: $coursesText"))
      add(iso("${strings.groupLabel}: $groupsText"))
      add(iso("${strings.statusLabel}: $statusText"))
      infoFields += CvInfoField(strings.studentNameLabel, iso(displayName))
      infoFields += CvInfoField(strings.levelLabel, iso(levelLabel))
      infoFields += CvInfoField(strings.statusLabel, statusText)
      if (student.student.age > 0) infoFields += CvInfoField(strings.studentAgeLabel, "${student.age}")
      if (student.student.birthDateIso.isNotBlank()) {
        val birthLabel =
          strings.birthDateLabel
            .removeSuffix(" (YYYY-MM-DD) *")
            .removeSuffix(" (YYYY-AA-GG) *")
        add(iso("$birthLabel: ${student.student.birthDateIso}"))
        infoFields += CvInfoField(birthLabel, iso(student.student.birthDateIso))
      }
      if (student.student.trainingStartDateIso.isNotBlank()) {
        add(iso("${strings.startDateShortLabel}: ${student.student.trainingStartDateIso}"))
        infoFields += CvInfoField(strings.startDateShortLabel, iso(student.student.trainingStartDateIso))
      }
      if (student.student.priorSportsExperience.isNotBlank()) {
        add(iso(student.student.priorSportsExperience))
        infoFields += CvInfoField(strings.coachExperienceLabel, iso(student.student.priorSportsExperience))
      }
      if (student.student.athleticGoalsNotes.isNotBlank()) {
        add(iso(student.student.athleticGoalsNotes))
        infoFields += CvInfoField(strings.coachAchievementsLabel, iso(student.student.athleticGoalsNotes))
      }
      if (effectiveOptions.hidePrivateData) {
        add(iso("${strings.phoneLabel}: ${strings.cvPrivateHiddenValue}"))
        infoFields += CvInfoField(strings.phoneLabel, strings.cvPrivateHiddenValue)
      } else {
        if (student.phone.isNotBlank()) {
          add(iso("${strings.phoneLabel}: ${student.phone}"))
          infoFields += CvInfoField(strings.phoneLabel, iso(student.phone))
        }
        student.student.email?.takeIf { it.isNotBlank() }?.let {
          add(iso("${strings.emailOptionalLabel}: $it"))
          infoFields += CvInfoField(strings.emailOptionalLabel, iso(it))
        }
        student.student.nationalId?.takeIf { it.isNotBlank() }?.let {
          add(iso("ID: $it"))
          infoFields += CvInfoField("ID", iso(it))
        }
        student.student.guardianPhone?.takeIf { it.isNotBlank() }?.let {
          add(iso("${strings.guardianPhoneLabel}: $it"))
          infoFields += CvInfoField(strings.guardianPhoneLabel, iso(it))
        }
        val locationParts =
          listOf(student.student.city, student.student.district, student.student.streetAddress)
            .filter { it.isNotBlank() }
        if (locationParts.isNotEmpty()) {
          val loc = locationParts.joinToString(" - ")
          add(iso(loc))
          infoFields += CvInfoField(strings.cityLabel, iso(loc))
        }
      }
    }
    sections.add(ReportSection(title = "1. ${strings.studentProfileTitle}", lines = infoLines))

    // Courses & Groups table
    val tables = mutableListOf<CvTableBlock>()
    val courseGroupRows =
      student.courses.map { c ->
        val grps =
          student.groups.filter { it.courseId == c.courseId }.joinToString(", ") { it.name.get(language) }
            .ifBlank { "-" }
        CvTableRow(
          listOf(
            iso(c.title.get(language)),
            iso(grps),
            iso(c.level.get(language)),
            iso(c.scheduleSummary.get(language)),
          ),
        )
      }
    tables +=
      CvTableBlock(
        sectionTitle = "${tables.size + 2}. ${strings.coursesTitle} & ${strings.groupLabel}",
        columns = listOf(
          CvTableColumn(strings.coursesTitle, 2.2f),
          CvTableColumn(strings.groupLabel, 1.8f),
          CvTableColumn(strings.levelLabel, 1.2f),
          CvTableColumn(strings.navSchedule, 2.0f),
        ),
        rows = courseGroupRows,
        emptyMessage = "-",
      )

    // 2. Subscriptions & Financial History (ONLY when enabled AND not Read Only Coach)
    var financialBlock: CvFinancialSummaryBlock? = null
    if (effectiveOptions.includeFinancials) {
      val subLines =
        if (student.subscriptions.isEmpty()) listOf("-")
        else {
          student.subscriptions.map { sub ->
            iso("${sub.planTitle.get(language)} | ${sub.status.name} | ${sub.paidAmount}/${sub.amount} $currencySymbol | ${sub.endDateIso}")
          }
        }
      sections.add(ReportSection(title = "${sections.size + 1}. ${strings.subscriptionsSummaryTitle}", lines = subLines))

      val finRows =
        student.subscriptions.map { sub ->
          CvTableRow(
            listOf(
              iso(sub.planTitle.get(language)),
              sub.status.name,
              iso("${sub.paidAmount}/${sub.amount} $currencySymbol"),
              iso(sub.endDateIso),
            ),
          )
        }
      financialBlock =
        CvFinancialSummaryBlock(
          sectionTitle = "${sections.size}. ${strings.subscriptionsSummaryTitle}",
          metrics = listOf(
            CvKpiItem(strings.paidLabel, iso("${student.paidAmount} $currencySymbol")),
            CvKpiItem(strings.remainingLabel, iso("${student.remainingAmount} $currencySymbol")),
            CvKpiItem(strings.subscriptionsSummaryTitle, "${student.subscriptions.size}"),
            CvKpiItem(strings.statusLabel, student.subscriptionStatus.name),
          ),
          columns = listOf(
            CvTableColumn(strings.subscriptionsSummaryTitle, 2.2f),
            CvTableColumn(strings.statusLabel, 1.3f),
            CvTableColumn(strings.paidLabel, 1.8f),
            CvTableColumn(strings.filterPeriodEndLabel, 1.4f),
          ),
          rows = finRows,
        )
    }

    // 3. Attendance & Commitment (optional toggle, default ON)
    if (effectiveOptions.includeAttendance) {
      val gateLines =
        scopedGeneral
          .map { log ->
            val inTime = QrTokenCodec.formatTimeWithSecondsDisplay(log.checkInTime, log.checkInEpochMs)
            val outTime =
              if (log.checkOutTime.isNullOrBlank() && log.checkOutEpochMs == null) strings.didNotCheckOutLabel
              else QrTokenCodec.formatTimeWithSecondsDisplay(log.checkOutTime, log.checkOutEpochMs)
            val duration =
              QrTokenCodec.formatDurationHhMmSs(log.checkInEpochMs, log.checkOutEpochMs)
                ?: strings.didNotCheckOutLabel
            iso("${log.dateIso} | $inTime → $outTime | ${strings.stayDurationLabel}: $duration")
          }
          .ifEmpty { listOf(strings.noGeneralLogsFound) }
      sections.add(ReportSection(title = "${sections.size + 1}. ${strings.attendanceModeGeneral}", lines = gateLines))

      val courseLines = buildList {
        if (scopedCourses.isEmpty()) {
          add(strings.noGeneralLogsFound)
        } else {
          scopedCourses.forEach { rec ->
            val t = QrTokenCodec.formatTimeWithSecondsDisplay(rec.checkInTime, rec.recordedAtEpochMs)
            add(iso("${rec.dateIso} | ${rec.courseTitleSnapshot.get(language)} | ${statusLabel(rec.status, strings)} | $t"))
          }
        }
        if (scopedAudits.isNotEmpty()) {
          add("--- ${strings.attendanceModeAudit} ---")
          scopedAudits.forEach { aud ->
            val at = QrTokenCodec.formatEpochToDateTimeHhMmSs(aud.createdAtEpochMs)
            add(iso("$at | ${aud.oldStatus} → ${aud.newStatus} | ${aud.performedBy} (${aud.performedByRole}) | ${aud.reason}"))
          }
        }
      }
      sections.add(ReportSection(title = "${sections.size + 1}. ${strings.attendanceModeCourses}", lines = courseLines))

      val activityRows = buildList {
        scopedCourses.forEach { rec ->
          val t = QrTokenCodec.formatTimeWithSecondsDisplay(rec.checkInTime, rec.recordedAtEpochMs)
          add(
            CvTableRow(
              listOf(
                iso(rec.dateIso),
                iso(rec.courseTitleSnapshot.get(language)),
                statusLabel(rec.status, strings),
                iso(t),
              ),
            ),
          )
        }
        scopedGeneral.forEach { log ->
          val inTime = QrTokenCodec.formatTimeWithSecondsDisplay(log.checkInTime, log.checkInEpochMs)
          val outTime =
            if (log.checkOutTime.isNullOrBlank() && log.checkOutEpochMs == null) strings.didNotCheckOutLabel
            else QrTokenCodec.formatTimeWithSecondsDisplay(log.checkOutTime, log.checkOutEpochMs)
          add(
            CvTableRow(
              listOf(
                iso(log.dateIso),
                strings.attendanceModeGeneral,
                iso("$inTime → $outTime"),
                iso(QrTokenCodec.formatDurationHhMmSs(log.checkInEpochMs, log.checkOutEpochMs) ?: "-"),
              ),
            ),
          )
        }
      }
      tables +=
        CvTableBlock(
          sectionTitle = "${tables.size + 2}. ${strings.attendanceModeCourses} & ${strings.attendanceModeGeneral}",
          columns = listOf(
            CvTableColumn(strings.filterPeriodStartLabel, 1.3f),
            CvTableColumn(strings.coursesTitle, 2.2f),
            CvTableColumn(strings.statusLabel, 1.6f),
            CvTableColumn(strings.stayDurationLabel, 1.4f),
          ),
          rows = activityRows,
          emptyMessage = strings.noGeneralLogsFound,
        )
    }

    // 4. Notes & Note Edit Audits
    val noteLines = buildList {
      if (scopedNotes.isEmpty()) {
        add(strings.noStudentNotesYet)
      } else {
        scopedNotes.forEach { n ->
          val created = QrTokenCodec.formatEpochToDateTimeHhMmSs(n.createdAtEpochMs)
          add(iso("${n.title} — ${n.details} | ${n.authorName} (${n.authorRole}) | $created"))
        }
      }
      if (scopedNoteAudits.isNotEmpty()) {
        add("--- ${strings.noteHistoryTitle} ---")
        scopedNoteAudits.forEach { a ->
          val at = QrTokenCodec.formatEpochToDateTimeHhMmSs(a.editedAtEpochMs)
          add(iso("$at | ${a.editedByName} (${a.editedByRole}) | ${a.oldTitle} → ${a.newTitle} | ${a.reason}"))
        }
      }
    }
    val notesSection = ReportSection(title = "${sections.size + 1}. ${strings.studentNotesTitle}", lines = noteLines)
    sections.add(notesSection)

    // Always provide exactly 4 balanced KPI metric cards in the Athletic CV header.
    val kpis = buildList {
      add(CvKpiItem(label = strings.attendanceRateLabel, value = if (effectiveOptions.includeAttendance) "${student.attendanceRate}%" else "—"))
      add(CvKpiItem(label = strings.coursesTitle, value = "${student.courses.size}"))
      add(CvKpiItem(label = strings.groupLabel, value = "${student.groups.size}"))
      if (effectiveOptions.includeFinancials) {
        add(CvKpiItem(label = strings.remainingLabel, value = iso("${student.remainingAmount} $currencySymbol")))
      } else {
        add(CvKpiItem(label = strings.studentAgeLabel, value = if (student.student.age > 0) "${student.age}" else "—"))
      }
    }.take(4)

    val metaChips = buildList {
      add(iso("ID: $stuId"))
      if (student.student.age > 0) add("${strings.studentAgeLabel}: ${student.age}")
      if (student.student.trainingStartDateIso.isNotBlank()) add(iso(student.student.trainingStartDateIso))
    }

    val cvHeader =
      CvHeaderMetadata(
        brandTitle = BRAND_YAVUZ27,
        badgeLabel = strings.cvBadgeAthleticStudent,
        fullName = displayName,
        subtitle = iso("$academyName • $levelLabel"),
        statusLabel = statusText,
        initials = extractInitials(displayName),
        metaChips = metaChips,
        kpis = kpis,
        generatedDateIso = todayIso,
      )

    return StructuredPdfReport(
      title = "$academyName — ${strings.comprehensiveStudentReportAction}",
      subtitle = iso("$displayName | $todayIso"),
      isRtl = isRtl,
      sections = sections,
      cvHeader = cvHeader,
      infoSectionTitle = "1. ${strings.studentProfileTitle}",
      infoFields = infoFields,
      tables = tables,
      financialSummary = financialBlock,
      extraNarrativeSections = listOf(notesSection),
    )
  }

  private data class ClassicLayoutPlan(
    val contentWidth: Int,
    val titleLayout: android.text.StaticLayout,
    val subtitleLayout: android.text.StaticLayout,
    val firstPageHeaderHeight: Float,
    val pages: List<List<PdfItem>>,
  )

  private fun buildStaticLayout(
    text: String,
    paint: android.text.TextPaint,
    width: Int,
    isRtl: Boolean,
  ): android.text.StaticLayout {
    val clean = text.ifBlank { " " }
    return android.text.StaticLayout.Builder
      .obtain(clean, 0, clean.length, paint, width.coerceAtLeast(60))
      .setAlignment(android.text.Layout.Alignment.ALIGN_NORMAL)
      .setTextDirection(if (isRtl) android.text.TextDirectionHeuristics.RTL else android.text.TextDirectionHeuristics.LTR)
      .setLineSpacing(2.5f, 1.05f)
      .setIncludePad(false)
      .build()
  }

  private fun planClassicPdfLayout(
    pageWidth: Int,
    pageHeight: Int,
    report: StructuredPdfReport,
    hasHeaderImage: Boolean,
    titlePaint: android.text.TextPaint,
    subtitlePaint: android.text.TextPaint,
    sectionPaint: android.text.TextPaint,
    bodyPaint: android.text.TextPaint,
    marginH: Float = 32f,
    marginTop: Float = 26f,
    marginBottom: Float = 36f,
  ): ClassicLayoutPlan {
    val contentWidth = (pageWidth - (marginH * 2)).toInt().coerceAtLeast(180)
    val headerImageSpace = if (hasHeaderImage) 46f else 0f
    val textHeaderWidth = (contentWidth - if (headerImageSpace > 0f) 56 else 0).coerceAtLeast(140)
    val titleLayout = buildStaticLayout(report.title, titlePaint, textHeaderWidth, report.isRtl)
    val subtitleLayout = buildStaticLayout(report.subtitle, subtitlePaint, textHeaderWidth, report.isRtl)
    val firstPageHeaderHeight = maxOf(titleLayout.height + subtitleLayout.height + 14f, headerImageSpace) + 18f

    val items = mutableListOf<PdfItem>()
    report.sections.forEach { sec ->
      items += SectionTitleItem(buildStaticLayout(sec.title, sectionPaint, contentWidth - 16, report.isRtl))
      sec.lines.forEachIndexed { idx, line ->
        items += BodyLineItem(buildStaticLayout(line, bodyPaint, contentWidth - 14, report.isRtl), striped = idx % 2 == 1)
      }
      items += SpacerItem(10f)
    }

    val pages = mutableListOf<List<PdfItem>>()
    var currentPageItems = mutableListOf<PdfItem>()
    val firstPageMaxH = pageHeight - marginTop - marginBottom - firstPageHeaderHeight
    val nextPageMaxH = pageHeight - marginTop - marginBottom - 32f
    var usedH = 0f
    var isFirstPage = true

    items.forEachIndexed { index, item ->
      val limit = if (isFirstPage) firstPageMaxH else nextPageMaxH
      val requiredH =
        if (item is SectionTitleItem && index + 1 < items.size && items[index + 1] is BodyLineItem) {
          item.height + items[index + 1].height
        } else {
          item.height
        }
      if (usedH + requiredH > limit && currentPageItems.isNotEmpty()) {
        pages += currentPageItems
        currentPageItems = mutableListOf()
        usedH = 0f
        isFirstPage = false
      }
      if (!(currentPageItems.isEmpty() && item is SpacerItem)) {
        currentPageItems += item
        usedH += item.height
      }
    }
    if (currentPageItems.isNotEmpty() || pages.isEmpty()) {
      pages += currentPageItems
    }
    return ClassicLayoutPlan(contentWidth, titleLayout, subtitleLayout, firstPageHeaderHeight, pages)
  }

  fun countStructuredPdfPages(
    report: StructuredPdfReport,
    pageWidth: Int = 595,
    pageHeight: Int = 842,
    hasHeaderImage: Boolean = false,
  ): Int {
    if (report.cvHeader != null) {
      return AthleticCvPdfRenderer.countPages(report, pageWidth, pageHeight)
    }
    val titlePaint = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      textSize = 15f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subtitlePaint = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 9.5f }
    val sectionPaint = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      textSize = 11.5f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 9.5f }
    return planClassicPdfLayout(pageWidth, pageHeight, report, hasHeaderImage, titlePaint, subtitlePaint, sectionPaint, bodyPaint).pages.size
  }

  fun buildStructuredPdfDocument(
    pdfDoc: android.graphics.pdf.PdfDocument,
    pageWidth: Int,
    pageHeight: Int,
    report: StructuredPdfReport,
    logoBitmap: Bitmap? = null,
    avatarBitmap: Bitmap? = null,
  ) {
    if (report.cvHeader != null) {
      AthleticCvPdfRenderer.renderDocument(pdfDoc, pageWidth, pageHeight, report, logoBitmap, avatarBitmap)
      return
    }
    val marginH = 32f
    val marginTop = 26f
    val marginBottom = 36f
    val titlePaint = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      textSize = 15f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subtitlePaint = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#475569")
      textSize = 9.5f
    }
    val sectionPaint = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#9A6B16")
      textSize = 11.5f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1E293B")
      textSize = 9.5f
    }
    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#64748B")
      textSize = 8.5f
      textAlign = Paint.Align.CENTER
    }
    val accentLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#D4AF37")
      strokeWidth = 1.6f
    }
    val sectionBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#F8FAFC")
      style = Paint.Style.FILL
    }
    val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#E2E8F0")
      style = Paint.Style.STROKE
      strokeWidth = 0.8f
    }

    val headerImageSpace = if (logoBitmap != null || avatarBitmap != null) 46f else 0f
    val plan = planClassicPdfLayout(pageWidth, pageHeight, report, headerImageSpace > 0f, titlePaint, subtitlePaint, sectionPaint, bodyPaint, marginH, marginTop, marginBottom)
    val totalPages = plan.pages.size

    plan.pages.forEachIndexed { pageIndex, pageItems ->
      val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create()
      val page = pdfDoc.startPage(pageInfo)
      val canvas = page.canvas
      var y = marginTop

      if (pageIndex == 0) {
        val headerBottom = y + maxOf(plan.titleLayout.height + plan.subtitleLayout.height + 12f, headerImageSpace)
        val logoSize = 40f
        val imageX = if (report.isRtl) marginH else (pageWidth - marginH - logoSize)
        val textX = if (report.isRtl && (logoBitmap != null || avatarBitmap != null)) marginH + 54f else marginH
        (avatarBitmap ?: logoBitmap)?.takeIf { !it.isRecycled }?.let { bmp ->
          canvas.drawBitmap(bmp, null, RectF(imageX, y, imageX + logoSize, y + logoSize), null)
        }
        canvas.save()
        canvas.translate(textX, y)
        plan.titleLayout.draw(canvas)
        canvas.translate(0f, plan.titleLayout.height + 4f)
        plan.subtitleLayout.draw(canvas)
        canvas.restore()
        y = headerBottom + 4f
        canvas.drawLine(marginH, y, pageWidth - marginH, y, accentLinePaint)
        y += 12f
      } else {
        val compactTitle = buildStaticLayout(report.title, subtitlePaint, plan.contentWidth, report.isRtl)
        canvas.save()
        canvas.translate(marginH, y)
        compactTitle.draw(canvas)
        canvas.restore()
        y += compactTitle.height + 6f
        canvas.drawLine(marginH, y, pageWidth - marginH, y, accentLinePaint)
        y += 10f
      }

      pageItems.forEach { item ->
        when (item) {
          is SectionTitleItem -> {
            val boxBottom = y + item.layout.height + 8f
            canvas.drawRoundRect(marginH, y, pageWidth - marginH, boxBottom, 5f, 5f, sectionBgPaint)
            canvas.drawRoundRect(marginH, y, pageWidth - marginH, boxBottom, 5f, 5f, cardBorderPaint)
            canvas.save()
            canvas.translate(marginH + 8f, y + 4f)
            item.layout.draw(canvas)
            canvas.restore()
            y = boxBottom + 6f
          }
          is BodyLineItem -> {
            if (item.striped) {
              canvas.drawRect(marginH + 2f, y - 1f, pageWidth - marginH - 2f, y + item.layout.height + 3f, sectionBgPaint)
            }
            canvas.save()
            canvas.translate(marginH + 7f, y + 1f)
            item.layout.draw(canvas)
            canvas.restore()
            y += item.height
          }
          is SpacerItem -> y += item.height
        }
      }

      val pageWord = if (report.isRtl) "صفحة" else "Sayfa"
      canvas.drawLine(marginH, pageHeight - marginBottom - 10f, pageWidth - marginH, pageHeight - marginBottom - 10f, cardBorderPaint)
      canvas.drawText("$pageWord ${pageIndex + 1} / $totalPages", pageWidth / 2f, pageHeight - 16f, footerPaint)
      pdfDoc.finishPage(page)
    }
  }

  fun exportStructuredReportToPdfFile(
    context: Context,
    centerId: String,
    fileNamePrefix: String,
    report: StructuredPdfReport,
    logoPathOrUri: String? = null,
    avatarPathOrUri: String? = null,
    avatarOwner: PdfImageOwner? = null,
    ownedAvatarBitmap: OwnedPdfBitmap? = null,
    ownedLogoBitmap: OwnedPdfBitmap? = null,
    accessContext: PdfExportAccessContext? = null,
    isFinancialReport: Boolean = report.financialSummary != null,
    includePhoto: Boolean = true,
    onAvatarResolved: ((PdfAvatarResolution) -> Unit)? = null,
  ): Result<File> = runCatching {
    if (accessContext != null && avatarOwner != null) {
      AthleticCvPdfSupport.validatePdfExportAccess(
        context = accessContext,
        targetCenterId = centerId,
        targetOwnerType = avatarOwner.ownerType,
        targetOwnerId = avatarOwner.ownerId,
        isFinancialReport = isFinancialReport,
      ).getOrThrow()
    } else if (accessContext != null) {
      if (!accessContext.isLoggedIn || accessContext.actorCenterId.isBlank() || accessContext.actorCenterId != centerId) {
        throw com.example.model.ProfileOperationException(com.example.model.ProfileErrorCode.CROSS_CENTER_DENIED)
      }
    }

    val reportsDir = ProfileDocumentStorage.centerReportsDir(context.filesDir, centerId)
    val safePrefix = fileNamePrefix.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(40).ifBlank { "report" }
    val outFile = File(reportsDir, "${safePrefix}_${System.currentTimeMillis()}.pdf")

    val logoOwner = PdfImageOwner(centerId = centerId, ownerType = PdfImageOwnerType.ACADEMY_LOGO, ownerId = "logo")
    val logoRes =
      AthleticCvPdfSupport.resolveVerifiedBitmap(
        filesDir = context.filesDir,
        owner = logoOwner,
        approvedPathOrUri = logoPathOrUri,
        ownedMemoryBitmap = ownedLogoBitmap,
        maxDimPx = MAX_LOGO_DIM_PX,
        enabled = !logoPathOrUri.isNullOrBlank() || ownedLogoBitmap != null,
      )
    val avatarRes =
      if (avatarOwner != null) {
        AthleticCvPdfSupport.resolveVerifiedBitmap(
          filesDir = context.filesDir,
          owner = avatarOwner,
          approvedPathOrUri = avatarPathOrUri,
          ownedMemoryBitmap = ownedAvatarBitmap,
          maxDimPx = MAX_AVATAR_DIM_PX,
          enabled = includePhoto,
        )
      } else {
        PdfAvatarResolution(
          bitmap = null,
          shouldRecycle = false,
          diagnostic = PdfAvatarDiagnostic(PdfAvatarSource.INITIALS_FALLBACK, "missing_owner_identity", listOf("owner_null")),
        )
      }
    onAvatarResolved?.invoke(avatarRes)

    val pdfDoc = android.graphics.pdf.PdfDocument()
    try {
      buildStructuredPdfDocument(
        pdfDoc = pdfDoc,
        pageWidth = 595,
        pageHeight = 842,
        report = report,
        logoBitmap = logoRes.bitmap,
        avatarBitmap = avatarRes.bitmap,
      )
      FileOutputStream(outFile).use { out ->
        pdfDoc.writeTo(out)
      }
      ActivePdfRegistry.markActive(outFile)
      AthleticCvPdfSupport.pruneCenterReports(
        reportsDir = reportsDir,
        maxRetained = MAX_RETAINED_PDF_FILES,
      )
      outFile
    } finally {
      // ONLY recycle bitmaps decoded by our own resolver; NEVER recycle caller-owned OwnedPdfBitmap!
      if (avatarRes.shouldRecycle) avatarRes.bitmap?.recycle()
      if (logoRes.shouldRecycle) logoRes.bitmap?.recycle()
      pdfDoc.close()
    }
  }

  internal fun pruneOldReportFiles(reportsDir: File, maxRetained: Int = MAX_RETAINED_PDF_FILES) {
    AthleticCvPdfSupport.pruneCenterReports(
      reportsDir = reportsDir,
      maxRetained = maxRetained,
    )
  }

  internal fun decodeOptionalBitmap(
    filesDir: File,
    centerId: String?,
    pathOrUri: String?,
    maxDimPx: Int = MAX_AVATAR_DIM_PX,
    owner: PdfImageOwner? = null,
  ): Bitmap? {
    if (centerId.isNullOrBlank()) return null
    val resolvedOwner =
      owner
        ?: run {
          // Strict fallback requires explicit owner metadata; reject unowned paths outside tests passing owner.
          val (candidate, _) = AthleticCvPdfSupport.normalizeCandidateToFile(filesDir, pathOrUri ?: return null)
          if (candidate == null) return null
          val relative = candidate.canonicalPath.removePrefix(filesDir.canonicalFile.path.trimEnd(File.separatorChar) + File.separatorChar).replace('\\', '/')
          val safeCenter = ProfileDocumentStorage.sanitizeSegment(centerId, "")
          val type = when {
            relative.startsWith("student_photos/$safeCenter/") -> PdfImageOwnerType.STUDENT
            relative.startsWith("coach_photos/$safeCenter/") -> PdfImageOwnerType.COACH
            relative.startsWith("academy_logos/$safeCenter/") -> PdfImageOwnerType.ACADEMY_LOGO
            else -> return null
          }
          val stem = candidate.name.substringBeforeLast('.', "")
          PdfImageOwner(centerId = centerId, ownerType = type, ownerId = stem)
        }
    return AthleticCvPdfSupport.resolveVerifiedBitmap(
      filesDir = filesDir,
      owner = resolvedOwner,
      approvedPathOrUri = pathOrUri,
      maxDimPx = maxDimPx,
    ).bitmap
  }

  fun printStructuredReport(
    context: Context,
    jobName: String,
    report: StructuredPdfReport,
    logoPathOrUri: String? = null,
    avatarPathOrUri: String? = null,
    centerId: String? = null,
    avatarOwner: PdfImageOwner? = null,
    ownedAvatarBitmap: OwnedPdfBitmap? = null,
    ownedLogoBitmap: OwnedPdfBitmap? = null,
    accessContext: PdfExportAccessContext? = null,
    isFinancialReport: Boolean = report.financialSummary != null,
    includePhoto: Boolean = true,
  ) {
    if (centerId.isNullOrBlank()) return
    if (accessContext != null && avatarOwner != null) {
      if (AthleticCvPdfSupport.validatePdfExportAccess(
          context = accessContext,
          targetCenterId = centerId,
          targetOwnerType = avatarOwner.ownerType,
          targetOwnerId = avatarOwner.ownerId,
          isFinancialReport = isFinancialReport,
        ).isFailure
      ) return
    } else if (accessContext != null && (!accessContext.isLoggedIn || accessContext.actorCenterId != centerId)) {
      return
    }

    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    val adapter =
      object : PrintDocumentAdapter() {
        private var currentAttrs: PrintAttributes? = null

        override fun onLayout(
          oldAttributes: PrintAttributes?,
          newAttributes: PrintAttributes,
          cancellationSignal: CancellationSignal?,
          callback: LayoutResultCallback,
          extras: Bundle?,
        ) {
          currentAttrs = newAttributes
          if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
          }
          val info =
            PrintDocumentInfo.Builder(jobName)
              .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
              .build()
          callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
          pages: Array<out PageRange>,
          destination: ParcelFileDescriptor,
          cancellationSignal: CancellationSignal?,
          callback: WriteResultCallback,
        ) {
          val attrs =
            currentAttrs
              ?: PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .build()
          val pdfDoc = PrintedPdfDocument(context, attrs)
          val logoOwner = PdfImageOwner(centerId = centerId, ownerType = PdfImageOwnerType.ACADEMY_LOGO, ownerId = "logo")
          val logoRes =
            AthleticCvPdfSupport.resolveVerifiedBitmap(
              filesDir = context.filesDir,
              owner = logoOwner,
              approvedPathOrUri = logoPathOrUri,
              ownedMemoryBitmap = ownedLogoBitmap,
              maxDimPx = MAX_LOGO_DIM_PX,
              enabled = !logoPathOrUri.isNullOrBlank() || ownedLogoBitmap != null,
            )
          val avatarRes =
            if (avatarOwner != null) {
              AthleticCvPdfSupport.resolveVerifiedBitmap(
                filesDir = context.filesDir,
                owner = avatarOwner,
                approvedPathOrUri = avatarPathOrUri,
                ownedMemoryBitmap = ownedAvatarBitmap,
                maxDimPx = MAX_AVATAR_DIM_PX,
                enabled = includePhoto,
              )
            } else {
              PdfAvatarResolution(null, false, PdfAvatarDiagnostic(PdfAvatarSource.INITIALS_FALLBACK, "missing_owner_identity", emptyList()))
            }
          try {
            val pageSize = attrs.mediaSize
            val wPts = if (pageSize != null) ((pageSize.widthMils / 1000f) * 72f).toInt().coerceAtLeast(420) else 595
            val hPts = if (pageSize != null) ((pageSize.heightMils / 1000f) * 72f).toInt().coerceAtLeast(600) else 842
            buildStructuredPdfDocument(
              pdfDoc = pdfDoc,
              pageWidth = wPts,
              pageHeight = hPts,
              report = report,
              logoBitmap = logoRes.bitmap,
              avatarBitmap = avatarRes.bitmap,
            )
            FileOutputStream(destination.fileDescriptor).use { out ->
              pdfDoc.writeTo(out)
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
          } catch (e: Exception) {
            callback.onWriteFailed(e.message)
          } finally {
            if (avatarRes.shouldRecycle) avatarRes.bitmap?.recycle()
            if (logoRes.shouldRecycle) logoRes.bitmap?.recycle()
            pdfDoc.close()
          }
        }
      }
    printManager.print(jobName, adapter, null)
  }
}
