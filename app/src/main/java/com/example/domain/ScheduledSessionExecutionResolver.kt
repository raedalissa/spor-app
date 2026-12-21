package com.example.domain

import com.example.model.ActualClassSession
import com.example.model.ActualClassSessionStatus
import com.example.model.WeeklyScheduleSlot
import java.util.Calendar

/**
 * Single source of truth for resolving effective executed class sessions.
 *
 * Execution is the default state for every active weekly schedule slot:
 * - A scheduled occurrence counts as executed automatically unless an exception exists.
 * - CANCELLED occurrences are excluded.
 * - Explicit EXECUTED records with approvedForPay == false are excluded (respecting manual pay hold).
 * - MODIFIED single-occurrence overrides replace their original slot/date occurrence and follow the
 *   overridden date, coach, and status.
 */
object ScheduledSessionExecutionResolver {

  fun dayIndexForCalendar(cal: Calendar): Int =
    when (cal.get(Calendar.DAY_OF_WEEK)) {
      Calendar.MONDAY -> 0
      Calendar.TUESDAY -> 1
      Calendar.WEDNESDAY -> 2
      Calendar.THURSDAY -> 3
      Calendar.FRIDAY -> 4
      Calendar.SATURDAY -> 5
      Calendar.SUNDAY -> 6
      else -> 0
    }

  fun isoDateForCalendar(cal: Calendar): String =
    String.format(
      java.util.Locale.US,
      "%04d-%02d-%02d",
      cal.get(Calendar.YEAR),
      cal.get(Calendar.MONTH) + 1,
      cal.get(Calendar.DAY_OF_MONTH),
    )

  /**
   * Returns true if an explicit [ActualClassSession] counts as executed for reporting / coach pay.
   */
  fun countsAsExecuted(session: ActualClassSession): Boolean =
    when (session.status) {
      ActualClassSessionStatus.CANCELLED -> false
      ActualClassSessionStatus.EXECUTED -> session.approvedForPay
      ActualClassSessionStatus.MODIFIED -> true
      ActualClassSessionStatus.SCHEDULED -> true
    }

  /**
   * Finds the exception/override record (if any) matching a specific recurring slot on [dateIso].
   * Matches against either `originalDateIso` (for moved overrides) or `sessionDateIso`.
   */
  fun findOccurrenceRecord(
    slotId: String,
    dateIso: String,
    actualSessions: List<ActualClassSession>,
  ): ActualClassSession? =
    actualSessions.firstOrNull { actual ->
      actual.slotId == slotId && (actual.originalDateIso ?: actual.sessionDateIso) == dateIso
    } ?: actualSessions.firstOrNull { actual ->
      actual.slotId == slotId && actual.sessionDateIso == dateIso
    }

  /**
   * Counts effective executed sessions for [coachId] in [startDateIso]..[endDateIso] within [centerId].
   * Combines:
   * 1) Active weekly schedule slots (auto-executed on each matching weekday unless cancelled or overridden).
   * 2) Explicit standalone/override [ActualClassSession] records assigned to [coachId] in the period.
   */
  fun countEffectiveExecutedSessionsForCoach(
    centerId: String,
    coachId: String,
    startDateIso: String,
    endDateIso: String,
    weeklySlots: List<WeeklyScheduleSlot>,
    actualSessions: List<ActualClassSession>,
    eligibleCourseIds: Set<String> = emptySet(),
  ): Int {
    val startCal = RegistrationDateCalculator.parseIsoCalendar(startDateIso.trim()) ?: return 0
    val endCal = RegistrationDateCalculator.parseIsoCalendar(endDateIso.trim()) ?: return 0
    if (endCal.before(startCal)) return 0

    val centerActuals = actualSessions.filter { it.centerId == centerId }
    val coachActiveSlots =
      weeklySlots.filter { slot ->
        slot.centerId == centerId &&
          slot.isActive &&
          slot.coachId == coachId &&
          (eligibleCourseIds.isEmpty() || slot.courseId in eligibleCourseIds)
      }

    // Index explicit records by (slotId, originalDateIso ?: sessionDateIso) for O(1) lookup
    val overridesBySlotOrigDate = HashMap<Pair<String, String>, ActualClassSession>()
    for (act in centerActuals) {
      val sid = act.slotId ?: continue
      val key = sid to (act.originalDateIso ?: act.sessionDateIso)
      overridesBySlotOrigDate[key] = act
    }

    val handledActualIds = HashSet<String>()
    var count = 0

    val cursor = startCal.clone() as Calendar
    var guard = 0
    while (!cursor.after(endCal) && guard < 400) {
      guard++
      val dateIso = isoDateForCalendar(cursor)
      val dayIdx = dayIndexForCalendar(cursor)

      for (slot in coachActiveSlots) {
        if (slot.dayIndex != dayIdx) continue
        val override = overridesBySlotOrigDate[slot.slotId to dateIso]
        if (override != null) {
          handledActualIds.add(override.actualSessionId)
          if (override.coachId == coachId &&
            override.sessionDateIso in startDateIso..endDateIso &&
            countsAsExecuted(override)
          ) {
            count++
          }
        } else {
          // Normal scheduled session: automatically counted as executed
          count++
        }
      }
      cursor.add(Calendar.DAY_OF_MONTH, 1)
    }

    // Count standalone or cross-coach/cross-date override records assigned to this coach in the period
    for (act in centerActuals) {
      if (act.actualSessionId in handledActualIds) continue
      if (act.coachId != coachId) continue
      if (act.sessionDateIso !in startDateIso..endDateIso) continue
      if (eligibleCourseIds.isNotEmpty() && act.courseId !in eligibleCourseIds) continue
      if (countsAsExecuted(act)) {
        count++
      }
    }

    return count
  }

  /**
   * Computes current-month bounds (YYYY-MM-01..todayIso) for dashboard / summary counts.
   */
  fun currentMonthRange(referenceCalendar: Calendar = Calendar.getInstance()): Pair<String, String> {
    val today = RegistrationDateCalculator.todayIso(referenceCalendar)
    val monthStart = "${today.take(7)}-01"
    return monthStart to today
  }
}
