package com.example.domain

import android.util.Base64
import com.example.model.QrTokenType
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Calendar
import java.util.Locale

data class ParsedQrPayload(
  val version: String,
  val centerId: String,
  val tokenType: QrTokenType,
  val rawSecretCode: String,
  val courseId: String? = null,
  val sessionId: String? = null,
)

object QrTokenCodec {
  private const val PREFIX = "AKDQR1"
  private val secureRandom = SecureRandom()

  fun generateRawSecretCode(): String {
    val bytes = ByteArray(24)
    secureRandom.nextBytes(bytes)
    return Base64.encodeToString(
      bytes,
      Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
    )
  }

  fun formatPayload(
    centerId: String,
    tokenType: QrTokenType,
    rawSecretCode: String,
    courseId: String? = null,
    sessionId: String? = null,
  ): String {
    val opCode =
      when (tokenType) {
        QrTokenType.ACADEMY_CHECK_IN -> "IN"
        QrTokenType.ACADEMY_CHECK_OUT -> "OUT"
        QrTokenType.COURSE_ATTENDANCE -> "CRS"
        QrTokenType.SESSION_ATTENDANCE -> "SES"
      }
    val base = "$PREFIX|$centerId|$opCode|$rawSecretCode"
    return when {
      !courseId.isNullOrBlank() && !sessionId.isNullOrBlank() -> "$base|$courseId|$sessionId"
      !courseId.isNullOrBlank() -> "$base|$courseId"
      else -> base
    }
  }

  fun parsePayload(rawInput: String): ParsedQrPayload? {
    val trimmed = rawInput.trim()
    if (trimmed.isBlank()) return null
    val parts = trimmed.split("|")
    if (parts.size < 4 || parts[0] != PREFIX) return null
    val centerId = parts[1].trim()
    val opCode = parts[2].trim()
    val secretCode = parts[3].trim()
    if (centerId.isBlank() || secretCode.length < 16) return null
    val tokenType =
      when (opCode) {
        "IN" -> QrTokenType.ACADEMY_CHECK_IN
        "OUT" -> QrTokenType.ACADEMY_CHECK_OUT
        "CRS" -> QrTokenType.COURSE_ATTENDANCE
        "SES" -> QrTokenType.SESSION_ATTENDANCE
        else -> return null
      }
    val courseId = parts.getOrNull(4)?.trim()?.takeIf { it.isNotBlank() }
    val sessionId = parts.getOrNull(5)?.trim()?.takeIf { it.isNotBlank() }
    if (tokenType == QrTokenType.COURSE_ATTENDANCE && courseId == null) return null
    if (tokenType == QrTokenType.SESSION_ATTENDANCE && (courseId == null || sessionId == null)) {
      return null
    }
    return ParsedQrPayload(
      version = PREFIX,
      centerId = centerId,
      tokenType = tokenType,
      rawSecretCode = secretCode,
      courseId = courseId,
      sessionId = sessionId,
    )
  }

  fun hashToken(
    centerId: String,
    tokenType: QrTokenType,
    rawSecretCode: String,
    courseId: String? = null,
    sessionId: String? = null,
  ): String {
    val canonical =
      buildString {
        append("AKD_HASH_V1:")
        append(centerId)
        append(':')
        append(tokenType.name)
        append(':')
        append(rawSecretCode)
        if (!courseId.isNullOrBlank()) {
          append(':')
          append(courseId)
        }
        if (!sessionId.isNullOrBlank()) {
          append(':')
          append(sessionId)
        }
      }
    val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { byte -> "%02x".format(Locale.US, byte.toInt() and 0xFF) }
  }

  fun formatEpochToTimeHhMm(epochMs: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
    return String.format(
      Locale.US,
      "%02d:%02d",
      cal.get(Calendar.HOUR_OF_DAY),
      cal.get(Calendar.MINUTE),
    )
  }

  fun formatEpochToTimeHhMmSs(epochMs: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
    return String.format(
      Locale.US,
      "%02d:%02d:%02d",
      cal.get(Calendar.HOUR_OF_DAY),
      cal.get(Calendar.MINUTE),
      cal.get(Calendar.SECOND),
    )
  }

  fun formatEpochToDateTimeHhMmSs(epochMs: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
    return String.format(
      Locale.US,
      "%04d-%02d-%02d %02d:%02d:%02d",
      cal.get(Calendar.YEAR),
      cal.get(Calendar.MONTH) + 1,
      cal.get(Calendar.DAY_OF_MONTH),
      cal.get(Calendar.HOUR_OF_DAY),
      cal.get(Calendar.MINUTE),
      cal.get(Calendar.SECOND),
    )
  }

  fun isValidTimeHhMm(value: String): Boolean {
    val match = Regex("^([01]\\d|2[0-3]):([0-5]\\d)$").matchEntire(value.trim())
    return match != null
  }

  fun isValidTimeHhMmOrHhMmSs(value: String): Boolean {
    val match = Regex("^([01]\\d|2[0-3]):([0-5]\\d)(:([0-5]\\d))?$").matchEntire(value.trim())
    return match != null
  }

  fun formatTimeWithSecondsDisplay(storedTime: String?, epochMs: Long?): String {
    val trimmed = storedTime?.trim().orEmpty()
    if (trimmed.matches(Regex("^([01]\\d|2[0-3]):([0-5]\\d):([0-5]\\d)$"))) {
      return trimmed
    }
    if (epochMs != null && epochMs > 0L) {
      return formatEpochToTimeHhMmSs(epochMs)
    }
    if (trimmed == "--:--" || trimmed.isBlank()) return "--:--:--"
    if (isValidTimeHhMm(trimmed)) return "$trimmed:00"
    return trimmed
  }

  fun formatDurationHhMmSs(startEpochMs: Long, endEpochMs: Long?): String? {
    if (endEpochMs == null || endEpochMs < startEpochMs) return null
    val totalSeconds = (endEpochMs - startEpochMs) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
  }
}
