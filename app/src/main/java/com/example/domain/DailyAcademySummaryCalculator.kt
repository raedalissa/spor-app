package com.example.domain

import com.example.model.ActualClassSessionStatus
import com.example.model.AttendanceStatus
import com.example.model.BilingualText
import com.example.model.FinancialTransaction
import com.example.model.GeneralAttendanceStatus
import com.example.model.TransactionStatus
import com.example.model.TransactionType
import com.example.model.UserRole
import com.example.ui.viewmodel.AcademyUiState

data class DailyGateLogEntry(
  val attendanceId: String,
  val studentName: BilingualText,
  val courseName: BilingualText?,
  val checkInTime: String,
  val checkOutTime: String?,
  val status: GeneralAttendanceStatus,
)

data class DailyCourseAttendanceEntry(
  val recordId: String,
  val studentName: BilingualText,
  val courseTitle: BilingualText,
  val status: AttendanceStatus,
  val checkInTime: String,
)

data class DailySessionEntry(
  val sessionId: String,
  val courseTitle: BilingualText,
  val coachName: BilingualText,
  val hall: BilingualText,
  val startMinuteOfDay: Int,
  val endMinuteOfDay: Int,
  val status: ActualClassSessionStatus,
)

data class DailyFinancialEntry(
  val id: String,
  val title: BilingualText,
  val category: BilingualText,
  val type: TransactionType,
  val amount: Int,
  val currencySymbol: String,
)

data class DailyUpdateEntry(
  val id: String,
  val title: BilingualText,
  val subtitle: BilingualText,
  val badge: BilingualText,
)

data class DailyFinancialSummary(
  val totalIncome: Int,
  val totalExpenses: Int,
  val totalCoachPayouts: Int,
  val netBalance: Int,
  val currencySymbol: String,
  val entries: List<DailyFinancialEntry>,
)

data class DailyAcademySummary(
  val dateIso: String,
  val centerId: String,
  val viewerRole: UserRole,
  val isReadOnly: Boolean,
  val canViewFinance: Boolean,
  val gateCheckInsTotal: Int,
  val gateOpenCount: Int,
  val gateCompletedCount: Int,
  val coursePresentCount: Int,
  val courseLateCount: Int,
  val courseAbsentCount: Int,
  val sessionsExecutedCount: Int,
  val sessionsScheduledCount: Int,
  val sessionsCancelledCount: Int,
  val gateLogs: List<DailyGateLogEntry>,
  val courseAttendance: List<DailyCourseAttendanceEntry>,
  val sessions: List<DailySessionEntry>,
  val financialSummary: DailyFinancialSummary?,
  val updates: List<DailyUpdateEntry>,
) {
  val hasAttendanceOrSessionData: Boolean
    get() = gateLogs.isNotEmpty() || courseAttendance.isNotEmpty() || sessions.isNotEmpty()

  val hasAnyData: Boolean
    get() =
      hasAttendanceOrSessionData ||
        (financialSummary != null && financialSummary.entries.isNotEmpty()) ||
        updates.isNotEmpty()
}

object DailyAcademySummaryCalculator {

  fun clampToTodayIso(
    candidateIso: String,
    todayIso: String = RegistrationDateCalculator.todayIso(),
  ): String {
    val parsedCandidate = RegistrationDateCalculator.parseIsoCalendar(candidateIso)
    val parsedToday = RegistrationDateCalculator.parseIsoCalendar(todayIso)
    if (parsedCandidate == null) return todayIso
    if (parsedToday != null && parsedCandidate.after(parsedToday)) return todayIso
    return RegistrationDateCalculator.formatIso(
      parsedCandidate.get(java.util.Calendar.YEAR),
      parsedCandidate.get(java.util.Calendar.MONTH) + 1,
      parsedCandidate.get(java.util.Calendar.DAY_OF_MONTH),
    )
  }

  fun shiftDateIso(
    currentIso: String,
    deltaDays: Int,
    todayIso: String = RegistrationDateCalculator.todayIso(),
  ): String {
    val shifted = RegistrationDateCalculator.addDaysToIso(currentIso, deltaDays) ?: return todayIso
    return clampToTodayIso(shifted, todayIso)
  }

  fun build(
    state: AcademyUiState,
    targetDateIso: String,
    todayIso: String = RegistrationDateCalculator.todayIso(),
  ): DailyAcademySummary {
    val activeCenterId = state.activeCenterId.trim()
    val safeDateIso = clampToTodayIso(targetDateIso, todayIso)
    val role = state.currentRole
    val isManager = role == UserRole.MANAGER
    val isReadOnly = !isManager
    val canViewFinance = isManager && state.permissions.canViewFinance

    if (activeCenterId.isBlank() || RegistrationDateCalculator.parseIsoCalendar(safeDateIso) == null) {
      return emptySummary(
        dateIso = safeDateIso,
        centerId = activeCenterId,
        role = role,
        isReadOnly = isReadOnly,
        canViewFinance = canViewFinance,
      )
    }

    val scopedStudentId =
      if (role == UserRole.STUDENT) {
        state.activeStudentProfile?.id ?: state.activeUser?.linkedEntityId
      } else {
        null
      }
    val scopedCoachId =
      if (role == UserRole.COACH) {
        state.activeCoachProfile?.coachId ?: state.activeUser?.linkedEntityId
      } else {
        null
      }

    // Center-isolated maps
    val centerCourses =
      state.courses.filter { it.course.centerId == activeCenterId }
    val courseMap = centerCourses.associateBy { it.id }
    val coachMap =
      state.coaches.filter { it.centerId == activeCenterId }.associateBy { it.coachId }

    val coachCourseIds =
      if (scopedCoachId != null) {
        centerCourses
          .filter { courseItem ->
            courseItem.course.coachId == scopedCoachId ||
              state.groups.any { g ->
                g.centerId == activeCenterId && g.courseId == courseItem.id && g.coachId == scopedCoachId
              }
          }
          .map { it.id }
          .toSet()
      } else {
        emptySet()
      }
    val coachStudentIds =
      if (scopedCoachId != null) {
        state.students
          .filter { it.student.centerId == activeCenterId }
          .filter { stu ->
            stu.courses.any { it.courseId in coachCourseIds } ||
              stu.student.primaryCoachId == scopedCoachId
          }
          .map { it.id }
          .toSet()
      } else {
        emptySet()
      }
    val studentCourseIds =
      if (scopedStudentId != null) {
        state.enrollments
          .filter { it.centerId == activeCenterId && it.studentId == scopedStudentId }
          .map { it.courseId }
          .toSet()
      } else {
        emptySet()
      }

    // 1. Gate Attendance Logs
    val gateLogs =
      state.academyAttendanceLogs
        .asSequence()
        .filter { it.centerId == activeCenterId && it.dateIso == safeDateIso }
        .filter { log ->
          when {
            scopedStudentId != null -> log.studentId == scopedStudentId
            scopedCoachId != null -> log.studentId in coachStudentIds || (log.courseId != null && log.courseId in coachCourseIds)
            else -> true
          }
        }
        .map { log ->
          DailyGateLogEntry(
            attendanceId = log.attendanceId,
            studentName = log.studentNameSnapshot,
            courseName = log.courseNameSnapshot,
            checkInTime = log.checkInTime,
            checkOutTime = log.checkOutTime,
            status = log.status,
          )
        }
        .toList()

    // 2. Course Attendance Records
    val courseAttendance =
      state.attendance
        .asSequence()
        .filter { it.centerId == activeCenterId && it.dateIso == safeDateIso }
        .filter { rec ->
          when {
            scopedStudentId != null -> rec.studentId == scopedStudentId
            scopedCoachId != null -> rec.courseId in coachCourseIds || rec.studentId in coachStudentIds
            else -> true
          }
        }
        .map { rec ->
          DailyCourseAttendanceEntry(
            recordId = rec.recordId,
            studentName = rec.studentNameSnapshot,
            courseTitle = rec.courseTitleSnapshot,
            status = rec.status,
            checkInTime = rec.checkInTime,
          )
        }
        .toList()

    // 3. Actual Class Sessions
    val sessions =
      state.actualClassSessions
        .asSequence()
        .filter { it.centerId == activeCenterId && it.sessionDateIso == safeDateIso }
        .filter { ses ->
          when {
            scopedStudentId != null -> ses.courseId in studentCourseIds
            scopedCoachId != null -> ses.coachId == scopedCoachId || ses.courseId in coachCourseIds
            else -> true
          }
        }
        .sortedBy { it.startMinuteOfDay }
        .map { ses ->
          val courseTitle =
            courseMap[ses.courseId]?.title ?: BilingualText("حصة تدريبية", "Antrenman")
          val coachName =
            coachMap[ses.coachId]?.name ?: BilingualText("المدرب", "Antrenör")
          DailySessionEntry(
            sessionId = ses.actualSessionId,
            courseTitle = courseTitle,
            coachName = coachName,
            hall = ses.hall,
            startMinuteOfDay = ses.startMinuteOfDay,
            endMinuteOfDay = ses.endMinuteOfDay,
            status = ses.status,
          )
        }
        .toList()

    // 4. Financial Summary (STRICTLY Manager + canViewFinance ONLY; hidden in Read Only / Coach / Student)
    val financialSummary =
      if (canViewFinance) {
        buildFinancialSummary(state, activeCenterId, safeDateIso)
      } else {
        null
      }

    // 5. Updates (Renewals, Enrollment Requests without adminNote, Visible Student Notes, Stories, Achievements)
    // adminNotes are NEVER exposed in DailyAcademySummary for any role.
    val updates = buildList {
      if (isManager) {
        state.renewals
          .filter {
            it.centerId == activeCenterId &&
              RegistrationDateCalculator.epochMsToIso(it.createdAtEpochMs) == safeDateIso
          }
          .forEach { ren ->
            val stuName =
              state.students.firstOrNull { it.id == ren.studentId }?.name
                ?: BilingualText(ren.studentId, ren.studentId)
            add(
              DailyUpdateEntry(
                id = "ren_${ren.renewalId}",
                title = stuName,
                subtitle = BilingualText("تجديد اشتراك (${ren.durationMonths} شهر)", "Üyelik yenileme (${ren.durationMonths} ay)"),
                badge = BilingualText("تجديد", "Yenileme"),
              ),
            )
          }

        state.enrollmentRequests
          .filter {
            it.request.centerId == activeCenterId &&
              RegistrationDateCalculator.epochMsToIso(it.request.submittedAtEpochMs) == safeDateIso
          }
          .forEach { item ->
            add(
              DailyUpdateEntry(
                id = "req_${item.request.requestId}",
                title = item.student?.name ?: BilingualText(item.request.studentId, item.request.studentId),
                subtitle = item.course?.title ?: BilingualText(item.request.courseId, item.request.courseId),
                badge = BilingualText("طلب تسجيل", "Kayıt Talebi"),
              ),
            )
          }
      } else if (scopedStudentId != null) {
        state.enrollmentRequests
          .filter {
            it.request.centerId == activeCenterId &&
              it.request.studentId == scopedStudentId &&
              RegistrationDateCalculator.epochMsToIso(it.request.submittedAtEpochMs) == safeDateIso
          }
          .forEach { item ->
            add(
              DailyUpdateEntry(
                id = "req_${item.request.requestId}",
                title = item.course?.title ?: BilingualText(item.request.courseId, item.request.courseId),
                subtitle = item.coach?.name ?: BilingualText("", ""),
                badge = BilingualText("طلبي", "Talebim"),
              ),
            )
          }
      }

      // Student notes: Student only sees visibleToStudent == true for themselves; Coach sees own students; Manager sees center notes (never coach adminNotes)
      state.studentNotes
        .filter { note ->
          note.centerId == activeCenterId &&
            RegistrationDateCalculator.epochMsToIso(note.createdAtEpochMs) == safeDateIso &&
            when {
              scopedStudentId != null -> note.studentId == scopedStudentId && note.visibleToStudent
              scopedCoachId != null -> note.studentId in coachStudentIds
              else -> true
            }
        }
        .forEach { note ->
          add(
            DailyUpdateEntry(
              id = "note_${note.noteId}",
              title = BilingualText(note.title, note.title),
              subtitle = BilingualText(note.details, note.details),
              badge = BilingualText("ملاحظة", "Not"),
            ),
          )
        }

      state.stories
        .filter {
          it.centerId == activeCenterId &&
            it.publishedDateIso == safeDateIso &&
            it.isPubliclyVisible(safeDateIso)
        }
        .forEach { story ->
          add(
            DailyUpdateEntry(
              id = "story_${story.id}",
              title = story.title,
              subtitle = story.subtitle,
              badge = BilingualText("قصة", "Hikaye"),
            ),
          )
        }

      state.achievements
        .filter {
          it.centerId == activeCenterId &&
            it.publishedDateIso == safeDateIso &&
            it.isPubliclyVisible &&
            (scopedStudentId == null || it.studentId == null || it.studentId == scopedStudentId)
        }
        .forEach { ach ->
          add(
            DailyUpdateEntry(
              id = "ach_${ach.id}",
              title = ach.title,
              subtitle = ach.recipient,
              badge = BilingualText("إنجاز", "Başarı"),
            ),
          )
        }
    }

    return DailyAcademySummary(
      dateIso = safeDateIso,
      centerId = activeCenterId,
      viewerRole = role,
      isReadOnly = isReadOnly,
      canViewFinance = canViewFinance,
      gateCheckInsTotal = gateLogs.size,
      gateOpenCount = gateLogs.count { it.status == GeneralAttendanceStatus.OPEN },
      gateCompletedCount = gateLogs.count { it.status == GeneralAttendanceStatus.COMPLETED },
      coursePresentCount = courseAttendance.count { it.status == AttendanceStatus.PRESENT },
      courseLateCount = courseAttendance.count { it.status == AttendanceStatus.LATE },
      courseAbsentCount = courseAttendance.count { it.status == AttendanceStatus.ABSENT },
      sessionsExecutedCount = sessions.count { it.status == ActualClassSessionStatus.EXECUTED },
      sessionsScheduledCount = sessions.count { it.status == ActualClassSessionStatus.SCHEDULED },
      sessionsCancelledCount = sessions.count { it.status == ActualClassSessionStatus.CANCELLED },
      gateLogs = gateLogs,
      courseAttendance = courseAttendance,
      sessions = sessions,
      financialSummary = financialSummary,
      updates = updates,
    )
  }

  private fun buildFinancialSummary(
    state: AcademyUiState,
    activeCenterId: String,
    dateIso: String,
  ): DailyFinancialSummary? {
    val matchingTx =
      state.transactions.filter { tx ->
        tx.centerId == activeCenterId &&
          tx.status != TransactionStatus.VOIDED &&
          transactionDateIso(tx) == dateIso
      }
    val matchingPayouts =
      state.coachPayouts.filter { it.centerId == activeCenterId && it.payoutDateIso == dateIso }
    val matchingRewards =
      state.coachRewards.filter {
        it.centerId == activeCenterId &&
          it.awardDateIso == dateIso &&
          it.rewardType.isCashAffecting &&
          (it.estimatedValue ?: 0) > 0
      }

    if (matchingTx.isEmpty() && matchingPayouts.isEmpty() && matchingRewards.isEmpty()) {
      return null
    }

    val income =
      matchingTx
        .filter { it.type == TransactionType.INCOME && it.status == TransactionStatus.RECEIVED }
        .sumOf { it.amount }
    val expenses =
      matchingTx.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    val payouts = matchingPayouts.sumOf { it.amount }
    val currency = state.profile.currencySymbol

    val entries = buildList {
      matchingTx.forEach { tx ->
        add(
          DailyFinancialEntry(
            id = "tx_${tx.transactionId}",
            title = tx.title,
            category = tx.category,
            type = tx.type,
            amount = tx.amount,
            currencySymbol = tx.currencySymbol.ifBlank { currency },
          ),
        )
      }
      matchingPayouts.forEach { payout ->
        val coachName =
          state.coaches.firstOrNull { it.centerId == activeCenterId && it.coachId == payout.coachId }?.name
            ?: BilingualText(payout.coachId, payout.coachId)
        add(
          DailyFinancialEntry(
            id = "payout_${payout.payoutId}",
            title = coachName,
            category = BilingualText("دفعة مدرب", "Antrenör Ödemesi"),
            type = TransactionType.EXPENSE,
            amount = payout.amount,
            currencySymbol = currency,
          ),
        )
      }
      matchingRewards.forEach { rw ->
        add(
          DailyFinancialEntry(
            id = "reward_${rw.rewardId}",
            title = BilingualText(rw.title, rw.title),
            category = BilingualText("مكافأة مدرب", "Antrenör Ödülü"),
            type = TransactionType.EXPENSE,
            amount = rw.estimatedValue ?: 0,
            currencySymbol = currency,
          ),
        )
      }
    }

    return DailyFinancialSummary(
      totalIncome = income,
      totalExpenses = expenses,
      totalCoachPayouts = payouts,
      netBalance = income - expenses - payouts,
      currencySymbol = currency,
      entries = entries,
    )
  }

  private fun transactionDateIso(tx: FinancialTransaction): String =
    tx.receivedDateIso.trim().ifBlank { RegistrationDateCalculator.epochMsToIso(tx.occurredAtEpochMs) }

  private fun emptySummary(
    dateIso: String,
    centerId: String,
    role: UserRole,
    isReadOnly: Boolean,
    canViewFinance: Boolean,
  ) =
    DailyAcademySummary(
      dateIso = dateIso,
      centerId = centerId,
      viewerRole = role,
      isReadOnly = isReadOnly,
      canViewFinance = canViewFinance,
      gateCheckInsTotal = 0,
      gateOpenCount = 0,
      gateCompletedCount = 0,
      coursePresentCount = 0,
      courseLateCount = 0,
      courseAbsentCount = 0,
      sessionsExecutedCount = 0,
      sessionsScheduledCount = 0,
      sessionsCancelledCount = 0,
      gateLogs = emptyList(),
      courseAttendance = emptyList(),
      sessions = emptyList(),
      financialSummary = null,
      updates = emptyList(),
    )
}
