package com.example.domain

import com.example.model.AttendanceStatus
import java.util.Calendar

/**
 * Pure time-based attendance evaluation rules (seconds-accurate, zero DB dependencies).
 */
object AttendanceTimeRules {

  /**
   * Parses a raw schedule range like "18:00 - 19:30" or "09:15-10:45" into (startMinute, endMinute).
   */
  fun parseTimeRangeMinutes(rawTimeRange: String?): Pair<Int, Int>? {
    if (rawTimeRange.isNullOrBlank()) return null
    val matches = Regex("([01]?\\d|2[0-3]):([0-5]\\d)").findAll(rawTimeRange).toList()
    if (matches.size < 2) return null
    val startMin = matches[0].groupValues[1].toInt() * 60 + matches[0].groupValues[2].toInt()
    val endMin = matches[1].groupValues[1].toInt() * 60 + matches[1].groupValues[2].toInt()
    if (endMin <= startMin) return null
    return startMin to endMin
  }

  /**
   * Extracts minute-of-day (0..1439) and second-of-day (0..86399) from epoch milliseconds.
   */
  fun secondOfDay(epochMs: Long): Int {
    val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
    return cal.get(Calendar.HOUR_OF_DAY) * 3600 +
      cal.get(Calendar.MINUTE) * 60 +
      cal.get(Calendar.SECOND)
  }

  /**
   * Evaluates PRESENT vs LATE strictly using scheduled start minute + grace period in minutes.
   * If no scheduled start is available, defaults to PRESENT (never falsely marks LATE).
   */
  fun evaluateScanStatus(
    scanEpochMs: Long,
    scheduledStartMinute: Int?,
    lateGraceMinutes: Int,
  ): AttendanceStatus {
    if (scheduledStartMinute == null) return AttendanceStatus.PRESENT
    val grace = lateGraceMinutes.coerceAtLeast(0)
    val deadlineSecond = (scheduledStartMinute + grace) * 60
    val scanSecond = secondOfDay(scanEpochMs)
    return if (scanSecond > deadlineSecond) AttendanceStatus.LATE else AttendanceStatus.PRESENT
  }

  /**
   * True only when the scheduled session end time (+ optional grace) has strictly elapsed.
   * A student must NEVER be marked ABSENT before the scheduled session ends.
   */
  fun canMarkAbsent(
    nowEpochMs: Long,
    scheduledEndMinute: Int?,
    graceMinutesAfterEnd: Int = 0,
  ): Boolean {
    if (scheduledEndMinute == null) return false
    val cutoffSecond = (scheduledEndMinute + graceMinutesAfterEnd.coerceAtLeast(0)) * 60
    return secondOfDay(nowEpochMs) > cutoffSecond
  }

  /**
   * Resolves a student's effective status for a course session:
   * - If an explicit record exists with PRESENT/LATE -> keep it.
   * - If an explicit record exists with ABSENT -> keep it only if session end elapsed; otherwise PENDING.
   * - If missing/PENDING -> PENDING until session end elapsed, then ABSENT.
   * Note: Missing academy check-out NEVER makes a student ABSENT.
   */
  fun resolveEffectiveStatus(
    recordedStatus: AttendanceStatus?,
    nowEpochMs: Long,
    scheduledEndMinute: Int?,
    graceMinutesAfterEnd: Int = 0,
  ): AttendanceStatus =
    when (recordedStatus) {
      AttendanceStatus.PRESENT -> AttendanceStatus.PRESENT
      AttendanceStatus.LATE -> AttendanceStatus.LATE
      AttendanceStatus.ABSENT -> AttendanceStatus.ABSENT
      AttendanceStatus.PENDING, null ->
        if (canMarkAbsent(nowEpochMs, scheduledEndMinute, graceMinutesAfterEnd)) {
          AttendanceStatus.ABSENT
        } else {
          AttendanceStatus.PENDING
        }
    }
}
