package com.example.domain

import com.example.model.StudentRegistrationRequest
import com.example.model.SubscriptionDuration
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordSecurity {
  private const val UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ"
  private const val LOWER = "abcdefghijkmnpqrstuvwxyz"
  private const val DIGITS = "23456789"
  private const val SYMBOLS = "@#%!*?"
  private const val ALL = UPPER + LOWER + DIGITS + SYMBOLS
  private const val ITERATIONS = 10_000
  private const val KEY_LENGTH_BITS = 256
  private val random = SecureRandom()

  fun generateTemporaryPassword(length: Int = 10): String {
    val targetLen = length.coerceAtLeast(8)
    val chars = ArrayList<Char>(targetLen)
    chars += UPPER[random.nextInt(UPPER.length)]
    chars += LOWER[random.nextInt(LOWER.length)]
    chars += DIGITS[random.nextInt(DIGITS.length)]
    chars += SYMBOLS[random.nextInt(SYMBOLS.length)]
    while (chars.size < targetLen) {
      chars += ALL[random.nextInt(ALL.length)]
    }
    for (i in chars.lastIndex downTo 1) {
      val j = random.nextInt(i + 1)
      val tmp = chars[i]
      chars[i] = chars[j]
      chars[j] = tmp
    }
    return chars.joinToString("")
  }

  fun generateSaltBase64(): String {
    val bytes = ByteArray(16)
    random.nextBytes(bytes)
    return Base64.getEncoder().encodeToString(bytes)
  }

  fun hashPassword(rawPassword: String, saltBase64: String): String {
    val salt = Base64.getDecoder().decode(saltBase64)
    val spec = PBEKeySpec(rawPassword.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
    return try {
      val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
      val derived = factory.generateSecret(spec).encoded
      Base64.getEncoder().encodeToString(derived)
    } finally {
      spec.clearPassword()
    }
  }

  fun verifyPassword(
    rawPassword: String,
    saltBase64: String,
    expectedHashBase64: String,
  ): Boolean {
    if (saltBase64.isBlank() || expectedHashBase64.isBlank()) return false
    val candidate = hashPassword(rawPassword, saltBase64)
    return MessageDigest.isEqual(
      candidate.toByteArray(Charsets.UTF_8),
      expectedHashBase64.toByteArray(Charsets.UTF_8),
    )
  }

  fun isValidPassword(rawPassword: String): Boolean =
    rawPassword.length >= 8 && rawPassword.none { it.isWhitespace() }
}

object RegistrationDateCalculator {
  private val isoRegex = Regex("""^\d{4}-\d{2}-\d{2}$""")

  fun todayIso(referenceCalendar: Calendar = Calendar.getInstance()): String =
    formatIso(
      referenceCalendar.get(Calendar.YEAR),
      referenceCalendar.get(Calendar.MONTH) + 1,
      referenceCalendar.get(Calendar.DAY_OF_MONTH),
    )

  fun formatIso(year: Int, month1Based: Int, dayOfMonth: Int): String =
    String.format(Locale.US, "%04d-%02d-%02d", year, month1Based, dayOfMonth)

  fun isValidIsoDate(iso: String): Boolean = parseIsoCalendar(iso) != null

  fun parseIsoCalendar(iso: String): Calendar? {
    val trimmed = iso.trim()
    if (!isoRegex.matches(trimmed)) return null
    val parts = trimmed.split("-")
    val year = parts[0].toIntOrNull() ?: return null
    val month = parts[1].toIntOrNull() ?: return null
    val day = parts[2].toIntOrNull() ?: return null
    if (year !in 1920..2150 || month !in 1..12) return null

    val cal =
      GregorianCalendar(year, month - 1, day).apply {
        isLenient = false
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
    return try {
      // Force validation of month/day (e.g., rejects 2025-02-30)
      cal.get(Calendar.YEAR)
      cal.get(Calendar.MONTH)
      cal.get(Calendar.DAY_OF_MONTH)
      cal
    } catch (_: IllegalArgumentException) {
      null
    }
  }

  fun calculateAge(
    birthDateIso: String,
    referenceDateIso: String = todayIso(),
  ): Int? {
    val birth = parseIsoCalendar(birthDateIso) ?: return null
    val reference = parseIsoCalendar(referenceDateIso) ?: return null
    if (birth.after(reference)) return null

    var age = reference.get(Calendar.YEAR) - birth.get(Calendar.YEAR)
    val refMonth = reference.get(Calendar.MONTH)
    val birthMonth = birth.get(Calendar.MONTH)
    val refDay = reference.get(Calendar.DAY_OF_MONTH)
    val birthDay = birth.get(Calendar.DAY_OF_MONTH)
    if (refMonth < birthMonth || (refMonth == birthMonth && refDay < birthDay)) {
      age -= 1
    }
    return age.takeIf { it in 4..90 }
  }

  fun calculateSubscriptionEndDate(
    startDateIso: String,
    duration: SubscriptionDuration,
  ): String? {
    val startCal = parseIsoCalendar(startDateIso) ?: return null
    val endCal = (startCal.clone() as Calendar).apply { add(Calendar.MONTH, duration.months) }
    return formatIso(
      endCal.get(Calendar.YEAR),
      endCal.get(Calendar.MONTH) + 1,
      endCal.get(Calendar.DAY_OF_MONTH),
    )
  }

  fun calculateDaysBetween(startIso: String, endIso: String): Int =
    calculateDaysBetweenSigned(startIso, endIso).coerceAtLeast(0)

  fun calculateDaysBetweenSigned(startIso: String, endIso: String): Int {
    val start = parseIsoCalendar(startIso) ?: return 0
    val end = parseIsoCalendar(endIso) ?: return 0
    val diffMs = end.timeInMillis - start.timeInMillis
    return (diffMs / 86_400_000L).toInt()
  }

  fun addDaysToIso(startIso: String, days: Int): String? {
    val cal = parseIsoCalendar(startIso) ?: return null
    val shifted = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, days) }
    return formatIso(
      shifted.get(Calendar.YEAR),
      shifted.get(Calendar.MONTH) + 1,
      shifted.get(Calendar.DAY_OF_MONTH),
    )
  }

  fun addMonthsToIso(startIso: String, months: Int): String? {
    val cal = parseIsoCalendar(startIso) ?: return null
    val shifted = (cal.clone() as Calendar).apply { add(Calendar.MONTH, months.coerceAtLeast(1)) }
    return formatIso(
      shifted.get(Calendar.YEAR),
      shifted.get(Calendar.MONTH) + 1,
      shifted.get(Calendar.DAY_OF_MONTH),
    )
  }

  fun epochMsToIso(epochMs: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
    return formatIso(
      cal.get(Calendar.YEAR),
      cal.get(Calendar.MONTH) + 1,
      cal.get(Calendar.DAY_OF_MONTH),
    )
  }

  fun isMissingOrEpochZeroIso(iso: String?): Boolean {
    val trimmed = iso?.trim().orEmpty()
    return trimmed.isBlank() ||
      trimmed == "-" ||
      trimmed == "—" ||
      trimmed == "1970-01-01" ||
      trimmed == "1969-12-31"
  }

  fun formatCoachJoinDateOrDash(joinDateIso: String?, createdAtEpochMs: Long?): String {
    val stored = joinDateIso?.trim().orEmpty()
    if (!isMissingOrEpochZeroIso(stored)) return stored
    val epoch = createdAtEpochMs ?: 0L
    if (epoch > 0L) {
      val formatted = epochMsToIso(epoch)
      if (!isMissingOrEpochZeroIso(formatted)) return formatted
    }
    return "-"
  }

  fun formatCoachJoinDateOrEmpty(joinDateIso: String?, createdAtEpochMs: Long?): String {
    val value = formatCoachJoinDateOrDash(joinDateIso, createdAtEpochMs)
    return if (value == "-") "" else value
  }

  fun yearMonthFromIso(iso: String): String {
    val cal = parseIsoCalendar(iso) ?: return ""
    return String.format(
      Locale.US,
      "%04d-%02d",
      cal.get(Calendar.YEAR),
      cal.get(Calendar.MONTH) + 1,
    )
  }

  fun monthLabel(yearMonth: String): com.example.model.BilingualText {
    val parts = yearMonth.split("-")
    val month = parts.getOrNull(1)?.toIntOrNull() ?: return com.example.model.BilingualText(yearMonth, yearMonth)
    return when (month) {
      1 -> com.example.model.BilingualText("يناير", "Oca")
      2 -> com.example.model.BilingualText("فبراير", "Şub")
      3 -> com.example.model.BilingualText("مارس", "Mar")
      4 -> com.example.model.BilingualText("أبريل", "Nis")
      5 -> com.example.model.BilingualText("مايو", "May")
      6 -> com.example.model.BilingualText("يونيو", "Haz")
      7 -> com.example.model.BilingualText("يوليو", "Tem")
      8 -> com.example.model.BilingualText("أغسطس", "Ağu")
      9 -> com.example.model.BilingualText("سبتمبر", "Eyl")
      10 -> com.example.model.BilingualText("أكتوبر", "Eki")
      11 -> com.example.model.BilingualText("نوفمبر", "Kas")
      12 -> com.example.model.BilingualText("ديسمبر", "Ara")
      else -> com.example.model.BilingualText(yearMonth, yearMonth)
    }
  }

  fun isoToEpochMs(iso: String): Long =
    parseIsoCalendar(iso)?.timeInMillis ?: System.currentTimeMillis()
}

enum class SubscriptionErrorCode {
  SUBSCRIPTION_NOT_FOUND,
  ENROLLMENT_ALREADY_HAS_SUBSCRIPTION,
  DUPLICATE_COURSE_ENROLLMENT,
  INVALID_AMOUNT,
  AMOUNT_EXCEEDS_REMAINING,
  REASON_REQUIRED,
  INVALID_DATE_RANGE,
  TRANSACTION_NOT_FOUND,
  ALREADY_VOIDED,
  CANNOT_EDIT_VOIDED,
  CROSS_CENTER_DENIED,
  INVALID_STATE_TRANSITION,
  NEGATIVE_OR_OVERCOLLECTED_BALANCE,
  GROUP_NOT_IN_COURSE,
}

class SubscriptionOperationException(
  val code: SubscriptionErrorCode,
  message: String = code.name,
) : IllegalStateException(message)

sealed interface RegistrationValidationError {
  data object MissingFullName : RegistrationValidationError
  data object MissingFatherName : RegistrationValidationError
  data object MissingMotherName : RegistrationValidationError
  data object InvalidBirthDate : RegistrationValidationError
  data object InvalidNationalId : RegistrationValidationError
  data object DuplicateNationalId : RegistrationValidationError
  data object MissingNationality : RegistrationValidationError
  data object MissingPrimaryPhone : RegistrationValidationError
  data object InvalidSecondaryPhone : RegistrationValidationError
  data object InvalidEmail : RegistrationValidationError
  data object MissingAddressFields : RegistrationValidationError
  data object MissingMinorGuardianInfo : RegistrationValidationError
  data object InvalidGuardianPhone : RegistrationValidationError
  data object MissingEmergencyContact : RegistrationValidationError
  data object InvalidEmergencyPhone : RegistrationValidationError
  data object MissingMinorConsent : RegistrationValidationError
  data object MissingCourse : RegistrationValidationError
  data object InvalidGroupForCourse : RegistrationValidationError
  data object MissingAthleticLevel : RegistrationValidationError
  data object MissingCoach : RegistrationValidationError
  data object InvalidTrainingStartDate : RegistrationValidationError
  data object InvalidTemporaryPassword : RegistrationValidationError
  data object InvalidNewPassword : RegistrationValidationError
  data object InvalidSubscriptionStartDate : RegistrationValidationError
  data object InvalidSubscriptionPrice : RegistrationValidationError
  data object InvalidPaidAmount : RegistrationValidationError
}

object RegistrationValidator {
  private val emailRegex = Regex("""^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$""")

  fun filterDigits(value: String, maxLength: Int = 11): String =
    value.filter { it in '0'..'9' }.take(maxLength)

  fun isValidNationalId(value: String): Boolean =
    value.length == 11 && value.all { it in '0'..'9' }

  fun isValidPhone(value: String): Boolean =
    value.length in 10..11 && value.all { it in '0'..'9' }

  fun isValidEmail(value: String): Boolean {
    val trimmed = value.trim()
    return trimmed.isEmpty() || emailRegex.matches(trimmed)
  }

  fun validateAll(
    request: StudentRegistrationRequest,
    isNationalIdDuplicate: Boolean,
    validGroupBelongsToCourse: Boolean,
    referenceDateIso: String = RegistrationDateCalculator.todayIso(),
  ): List<RegistrationValidationError> {
    val errors = mutableListOf<RegistrationValidationError>()
    if (request.fullName.isBlank()) errors += RegistrationValidationError.MissingFullName
    if (request.fatherName.isBlank()) errors += RegistrationValidationError.MissingFatherName
    if (request.motherName.isBlank()) errors += RegistrationValidationError.MissingMotherName

    val age = RegistrationDateCalculator.calculateAge(request.birthDateIso, referenceDateIso)
    if (age == null) errors += RegistrationValidationError.InvalidBirthDate

    if (!isValidNationalId(request.nationalId)) {
      errors += RegistrationValidationError.InvalidNationalId
    } else if (isNationalIdDuplicate) {
      errors += RegistrationValidationError.DuplicateNationalId
    }
    if (request.nationality.isBlank()) errors += RegistrationValidationError.MissingNationality

    if (!isValidPhone(request.primaryPhone)) {
      errors += RegistrationValidationError.MissingPrimaryPhone
    }
    if (request.secondaryPhone.isNotEmpty() && !isValidPhone(request.secondaryPhone)) {
      errors += RegistrationValidationError.InvalidSecondaryPhone
    }
    if (!isValidEmail(request.email)) errors += RegistrationValidationError.InvalidEmail
    if (
      request.country.isBlank() ||
        request.city.isBlank() ||
        request.district.isBlank() ||
        request.streetAddress.isBlank()
    ) {
      errors += RegistrationValidationError.MissingAddressFields
    }
    if (age != null && age < 18) {
      if (request.guardianName.isBlank() || request.guardianRelation == null) {
        errors += RegistrationValidationError.MissingMinorGuardianInfo
      }
      if (!isValidPhone(request.guardianPhone)) {
        errors += RegistrationValidationError.InvalidGuardianPhone
      }
      if (!request.guardianConsentConfirmed) {
        errors += RegistrationValidationError.MissingMinorConsent
      }
    } else if (request.guardianPhone.isNotEmpty() && !isValidPhone(request.guardianPhone)) {
      errors += RegistrationValidationError.InvalidGuardianPhone
    }
    if (request.emergencyContactName.isBlank()) {
      errors += RegistrationValidationError.MissingEmergencyContact
    }
    if (!isValidPhone(request.emergencyContactPhone)) {
      errors += RegistrationValidationError.InvalidEmergencyPhone
    }

    if (request.courseId.isBlank()) errors += RegistrationValidationError.MissingCourse
    if (!validGroupBelongsToCourse) errors += RegistrationValidationError.InvalidGroupForCourse
    if (request.beltOrLevel.isBlank()) errors += RegistrationValidationError.MissingAthleticLevel
    if (request.coachId.isBlank()) errors += RegistrationValidationError.MissingCoach
    if (RegistrationDateCalculator.parseIsoCalendar(request.trainingStartDateIso) == null) {
      errors += RegistrationValidationError.InvalidTrainingStartDate
    }

    if (!PasswordSecurity.isValidPassword(request.temporaryPassword)) {
      errors += RegistrationValidationError.InvalidTemporaryPassword
    }

    if (RegistrationDateCalculator.parseIsoCalendar(request.subscriptionStartDateIso) == null) {
      errors += RegistrationValidationError.InvalidSubscriptionStartDate
    }
    if (request.subscriptionPrice <= 0) {
      errors += RegistrationValidationError.InvalidSubscriptionPrice
    }
    if (request.paidAmount < 0 || request.paidAmount > request.subscriptionPrice) {
      errors += RegistrationValidationError.InvalidPaidAmount
    }
    return errors
  }

  fun validateEditedStudent(
    student: com.example.model.Student,
    isNationalIdDuplicate: Boolean,
    referenceDateIso: String = RegistrationDateCalculator.todayIso(),
    requireAllPersonalFields: Boolean = false,
  ): List<RegistrationValidationError> {
    val errors = mutableListOf<RegistrationValidationError>()
    if (student.name.ar.isBlank() && student.name.tr.isBlank()) {
      errors += RegistrationValidationError.MissingFullName
    }
    if (requireAllPersonalFields) {
      if (student.fatherName.isBlank()) errors += RegistrationValidationError.MissingFatherName
      if (student.motherName.isBlank()) errors += RegistrationValidationError.MissingMotherName
      if (student.nationality.isBlank()) errors += RegistrationValidationError.MissingNationality
      if (RegistrationDateCalculator.calculateAge(student.birthDateIso, referenceDateIso) == null) {
        errors += RegistrationValidationError.InvalidBirthDate
      }
    } else if (student.birthDateIso.isNotBlank() &&
      RegistrationDateCalculator.calculateAge(student.birthDateIso, referenceDateIso) == null
    ) {
      errors += RegistrationValidationError.InvalidBirthDate
    }

    val natId = student.nationalId.orEmpty()
    if (!isValidNationalId(natId)) {
      errors += RegistrationValidationError.InvalidNationalId
    } else if (isNationalIdDuplicate) {
      errors += RegistrationValidationError.DuplicateNationalId
    }
    if (!isValidPhone(student.phone)) {
      errors += RegistrationValidationError.MissingPrimaryPhone
    }
    val secondary = student.secondaryPhone.orEmpty()
    if (secondary.isNotEmpty() && !isValidPhone(secondary)) {
      errors += RegistrationValidationError.InvalidSecondaryPhone
    }
    val guardianPhone = student.guardianPhone.orEmpty()
    if (guardianPhone.isNotEmpty() && !isValidPhone(guardianPhone)) {
      errors += RegistrationValidationError.InvalidGuardianPhone
    }
    if (student.emergencyContactPhone.isNotEmpty() && !isValidPhone(student.emergencyContactPhone)) {
      errors += RegistrationValidationError.InvalidEmergencyPhone
    }
    if (!isValidEmail(student.email.orEmpty())) {
      errors += RegistrationValidationError.InvalidEmail
    }
    return errors
  }
}
