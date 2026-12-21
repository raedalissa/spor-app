package com.example.model

import java.util.Locale

enum class SpecializationStatus {
  ACTIVE,
  ARCHIVED,
}

enum class AgeCategoryStatus {
  ACTIVE,
  ARCHIVED,
}

enum class TimeDisplayFormat {
  HOUR_24,
  HOUR_12,
}

enum class ActualClassSessionStatus {
  SCHEDULED,
  EXECUTED,
  MODIFIED,
  CANCELLED,
}

data class Specialization(
  val specializationId: String,
  val centerId: String,
  val name: BilingualText,
  val legacyDiscipline: CourseDiscipline? = null,
  val status: SpecializationStatus = SpecializationStatus.ACTIVE,
  val createdAtEpochMs: Long = 0L,
  val updatedAtEpochMs: Long = 0L,
)

data class CoachSpecializationLink(
  val centerId: String,
  val coachId: String,
  val specializationId: String,
  val createdAtEpochMs: Long = 0L,
)

data class AgeCategory(
  val ageCategoryId: String,
  val centerId: String,
  val name: BilingualText,
  val minAge: Int? = null,
  val maxAge: Int? = null,
  val status: AgeCategoryStatus = AgeCategoryStatus.ACTIVE,
  val createdAtEpochMs: Long = 0L,
  val updatedAtEpochMs: Long = 0L,
)

data class WeeklyScheduleSlot(
  val slotId: String,
  val centerId: String,
  val courseId: String,
  val groupId: String,
  val coachId: String,
  val dayIndex: Int, // 0=Mon..4=Fri, 5=Sat, 6=Sun (preserves existing storage semantics)
  val startMinuteOfDay: Int,
  val endMinuteOfDay: Int,
  val hall: BilingualText,
  val effectiveStartDateIso: String = "",
  val effectiveEndDateIso: String = "",
  val isActive: Boolean = true,
  val createdAtEpochMs: Long = 0L,
  val updatedAtEpochMs: Long = 0L,
) {
  val canonicalTimeRange: String
    get() = TimeFormatUtils.formatRange24(startMinuteOfDay, endMinuteOfDay)
}

data class WeeklyScheduleSlotDraft(
  val existingSlotId: String? = null,
  val groupId: String? = null,
  val dayIndex: Int,
  val startMinuteOfDay: Int,
  val endMinuteOfDay: Int,
  val hall: BilingualText = BilingualText("القاعة الرئيسية", "Ana Salon"),
)

data class ScheduleChangeLog(
  val logId: String,
  val centerId: String,
  val courseId: String,
  val slotId: String? = null,
  val actualSessionId: String? = null,
  val actionType: String, // CREATE_SLOT, UPDATE_SLOT, DELETE_SLOT, OVERRIDE_SESSION, CANCEL_SESSION, EXECUTE_SESSION
  val summary: String,
  val reason: String = "",
  val performedBy: String = "manager",
  val createdAtEpochMs: Long = 0L,
)

data class ActualClassSession(
  val actualSessionId: String,
  val centerId: String,
  val courseId: String,
  val groupId: String,
  val slotId: String? = null,
  val coachId: String,
  val sessionDateIso: String,
  val startMinuteOfDay: Int,
  val endMinuteOfDay: Int,
  val hall: BilingualText,
  val status: ActualClassSessionStatus = ActualClassSessionStatus.SCHEDULED,
  val approvedForPay: Boolean = false,
  val originalDateIso: String? = null,
  val originalStartMinuteOfDay: Int? = null,
  val originalEndMinuteOfDay: Int? = null,
  val originalCoachId: String? = null,
  val changeReason: String = "",
  val notes: String = "",
  val modifiedBy: String? = null,
  val modifiedAtEpochMs: Long? = null,
  val executedAtEpochMs: Long? = null,
  val createdAtEpochMs: Long = 0L,
  val updatedAtEpochMs: Long = 0L,
)

enum class CatalogErrorCode {
  PERMISSION_DENIED,
  EMPTY_NAME,
  DUPLICATE_NAME,
  NOT_FOUND,
  ARCHIVED_ITEM,
  INVALID_AGE_RANGE,
  COURSE_NOT_FOUND,
}

class CatalogOperationException(
  val code: CatalogErrorCode,
  message: String = code.name,
) : IllegalArgumentException(message)

enum class ScheduleErrorCode {
  PERMISSION_DENIED,
  INVALID_TIME_RANGE,
  INVALID_DATE_RANGE,
  COACH_TIME_CONFLICT,
  GROUP_TIME_CONFLICT,
  SLOT_NOT_FOUND,
  SESSION_NOT_FOUND,
  COURSE_NOT_FOUND,
  REASON_REQUIRED,
  COACH_NOT_ACTIVE,
}

class ScheduleOperationException(
  val code: ScheduleErrorCode,
  message: String = code.name,
) : IllegalArgumentException(message)

object AcademyWeekdayOrder {
  // Saturday (5) -> Sunday (6) -> Monday (0) -> Tuesday (1) -> Wednesday (2) -> Thursday (3) -> Friday (4)
  val SAT_TO_FRI_DAY_INDICES: List<Int> = listOf(5, 6, 0, 1, 2, 3, 4)

  fun sortRank(dayIndex: Int): Int {
    val idx = SAT_TO_FRI_DAY_INDICES.indexOf(dayIndex)
    return if (idx >= 0) idx else 99
  }
}

object TimeFormatUtils {
  fun parseTimeToMinutes(raw: String): Int? {
    val trimmed = raw.trim()
    val match = Regex("""^(\d{1,2}):(\d{2})$""").matchEntire(trimmed) ?: return null
    val hour = match.groupValues[1].toIntOrNull() ?: return null
    val minute = match.groupValues[2].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour * 60 + minute
  }

  fun parseTimeRangeToMinutes(rawRange: String): Pair<Int, Int> {
    val parts = rawRange.split("-", "–", "—", "to", "إلى").map { it.trim() }.filter { it.isNotEmpty() }
    val firstMin = parts.firstOrNull()?.let { parseTimeToMinutes(it) }
    val secondMin = parts.getOrNull(1)?.let { parseTimeToMinutes(it) }
    val start = firstMin ?: (18 * 60)
    val end =
      if (secondMin != null && secondMin > start) {
        secondMin
      } else {
        (start + 60).coerceAtMost(23 * 60 + 59)
      }
    return start to end
  }

  fun formatRange24(startMinuteOfDay: Int, endMinuteOfDay: Int): String =
    "${formatMinute24(startMinuteOfDay)} - ${formatMinute24(endMinuteOfDay)}"

  fun formatMinute24(minuteOfDay: Int): String {
    val safe = minuteOfDay.coerceIn(0, 23 * 60 + 59)
    val h = safe / 60
    val m = safe % 60
    return String.format(Locale.US, "%02d:%02d", h, m)
  }

  fun formatMinute(
    minuteOfDay: Int,
    format: TimeDisplayFormat,
    language: AppLanguage,
  ): String {
    val safe = minuteOfDay.coerceIn(0, 23 * 60 + 59)
    if (format == TimeDisplayFormat.HOUR_24) {
      return formatMinute24(safe)
    }
    val hour24 = safe / 60
    val minute = safe % 60
    val isPm = hour24 >= 12
    val hour12 =
      when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
      }
    val suffix =
      when (language) {
        AppLanguage.AR -> if (isPm) "م" else "ص"
        AppLanguage.TR -> if (isPm) "ÖS" else "ÖÖ"
      }
    return String.format(Locale.US, "%02d:%02d %s", hour12, minute, suffix)
  }

  fun formatTimeRange(
    startMinuteOfDay: Int,
    endMinuteOfDay: Int,
    format: TimeDisplayFormat,
    language: AppLanguage,
  ): String =
    "${formatMinute(startMinuteOfDay, format, language)} - ${formatMinute(endMinuteOfDay, format, language)}"

  fun formatRawTimeRange(
    rawRange: String,
    format: TimeDisplayFormat,
    language: AppLanguage,
  ): String {
    val parts = rawRange.split("-", "–", "—").map { it.trim() }
    if (parts.size == 2) {
      val s = parseTimeToMinutes(parts[0])
      val e = parseTimeToMinutes(parts[1])
      if (s != null && e != null) {
        return formatTimeRange(s, e, format, language)
      }
    }
    val single = parseTimeToMinutes(rawRange.trim())
    if (single != null) {
      return formatMinute(single, format, language)
    }
    return rawRange
  }

  fun hasTimeOverlap(
    aStart: Int,
    aEnd: Int,
    bStart: Int,
    bEnd: Int,
  ): Boolean = aStart < bEnd && bStart < aEnd
}
