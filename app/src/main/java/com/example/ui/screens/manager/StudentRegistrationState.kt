package com.example.ui.screens.manager

import com.example.domain.PasswordSecurity
import com.example.domain.RegistrationDateCalculator
import com.example.domain.RegistrationValidator
import com.example.localization.AppStrings
import com.example.model.AppLanguage
import com.example.model.CourseListItem
import com.example.model.GuardianRelation
import com.example.model.PaymentMethod
import com.example.model.StudentGender
import com.example.model.StudentRegistrationRequest
import com.example.model.SubscriptionDuration
import com.example.model.TrainingGroup
import com.example.model.generateOpaqueId

data class StudentRegistrationDraft(
  val studentId: String = generateOpaqueId("stu"),
  // Step 1
  val fullName: String = "",
  val fatherName: String = "",
  val motherName: String = "",
  val birthDateIso: String = "",
  val gender: StudentGender = StudentGender.MALE,
  val nationalId: String = "",
  val nationality: String = "",
  val photoUri: String? = null,
  // Step 2
  val primaryPhone: String = "",
  val secondaryPhone: String = "",
  val email: String = "",
  val country: String = "",
  val city: String = "",
  val district: String = "",
  val streetAddress: String = "",
  val guardianName: String = "",
  val guardianRelation: GuardianRelation? = null,
  val guardianPhone: String = "",
  val emergencyContactName: String = "",
  val emergencyContactPhone: String = "",
  val guardianConsentConfirmed: Boolean = false,
  // Step 3
  val courseId: String = "",
  val groupId: String = "",
  val beltOrLevel: String = "",
  val coachId: String = "",
  val trainingStartDateIso: String = RegistrationDateCalculator.todayIso(),
  val priorSportsExperience: String = "",
  val athleticGoalsNotes: String = "",
  // Step 4
  val temporaryPassword: String = PasswordSecurity.generateTemporaryPassword(),
  val mustChangePassword: Boolean = true,
  // Step 5
  val subscriptionDuration: SubscriptionDuration = SubscriptionDuration.ONE_MONTH,
  val subscriptionStartDateIso: String = RegistrationDateCalculator.todayIso(),
  val subscriptionPriceText: String = "",
  val paidAmountText: String = "",
  val currencySymbol: String = "₺",
  val paymentMethod: PaymentMethod = PaymentMethod.CASH,
  val subscriptionNotes: String = "",
) {
  val computedAge: Int?
    get() = RegistrationDateCalculator.calculateAge(birthDateIso)

  val isMinor: Boolean
    get() = (computedAge ?: 18) < 18

  val calculatedEndDateIso: String?
    get() =
      RegistrationDateCalculator.calculateSubscriptionEndDate(
        subscriptionStartDateIso,
        subscriptionDuration,
      )

  val subscriptionPriceInt: Int
    get() = subscriptionPriceText.toIntOrNull() ?: 0

  val paidAmountInt: Int
    get() = paidAmountText.toIntOrNull() ?: 0

  val remainingAmountInt: Int
    get() = (subscriptionPriceInt - paidAmountInt).coerceAtLeast(0)

  fun toRequest(centerId: String): StudentRegistrationRequest =
    StudentRegistrationRequest(
      studentId = studentId,
      centerId = centerId,
      fullName = fullName.trim(),
      fatherName = fatherName.trim(),
      motherName = motherName.trim(),
      birthDateIso = birthDateIso.trim(),
      gender = gender,
      nationalId = nationalId.trim(),
      nationality = nationality.trim(),
      photoUri = photoUri,
      primaryPhone = primaryPhone.trim(),
      secondaryPhone = secondaryPhone.trim(),
      email = email.trim(),
      country = country.trim(),
      city = city.trim(),
      district = district.trim(),
      streetAddress = streetAddress.trim(),
      guardianName = guardianName.trim(),
      guardianRelation = guardianRelation,
      guardianPhone = guardianPhone.trim(),
      emergencyContactName = emergencyContactName.trim(),
      emergencyContactPhone = emergencyContactPhone.trim(),
      guardianConsentConfirmed = guardianConsentConfirmed,
      courseId = courseId,
      groupId = groupId,
      beltOrLevel = beltOrLevel.trim(),
      coachId = coachId,
      trainingStartDateIso = trainingStartDateIso.trim(),
      priorSportsExperience = priorSportsExperience.trim(),
      athleticGoalsNotes = athleticGoalsNotes.trim(),
      temporaryPassword = temporaryPassword,
      mustChangePassword = mustChangePassword,
      subscriptionDuration = subscriptionDuration,
      subscriptionStartDateIso = subscriptionStartDateIso.trim(),
      subscriptionPrice = subscriptionPriceInt,
      paidAmount = paidAmountInt,
      currencySymbol = currencySymbol,
      paymentMethod = paymentMethod,
      subscriptionNotes = subscriptionNotes.trim(),
    )
}

fun validateWizardStep(
  stepIndex: Int,
  draft: StudentRegistrationDraft,
  isNationalIdDuplicate: Boolean,
  courses: List<CourseListItem>,
  groups: List<TrainingGroup>,
  language: AppLanguage,
  strings: AppStrings,
): List<String> {
  val errors = mutableListOf<String>()
  val isAr = language == AppLanguage.AR

  when (stepIndex) {
    0 -> {
      if (draft.fullName.isBlank()) {
        errors += if (isAr) "يرجى إدخال الاسم الكامل" else "Lütfen ad soyad girin"
      }
      if (draft.fatherName.isBlank()) {
        errors += if (isAr) "يرجى إدخال اسم الأب" else "Lütfen baba adını girin"
      }
      if (draft.motherName.isBlank()) {
        errors += if (isAr) "يرجى إدخال اسم الأم" else "Lütfen anne adını girin"
      }
      if (draft.computedAge == null) {
        errors +=
          if (isAr) {
            "يرجى إدخال تاريخ ميلاد صحيح بصيغة YYYY-MM-DD (العمر 4 - 90 سنة)"
          } else {
            "Lütfen geçerli bir doğum tarihi girin (YYYY-AA-GG, 4 - 90 yaş)"
          }
      }
      if (!RegistrationValidator.isValidNationalId(draft.nationalId)) {
        errors += strings.nationalIdExact11Error
      } else if (isNationalIdDuplicate) {
        errors += strings.nationalIdDuplicateError
      }
      if (draft.nationality.isBlank()) {
        errors += if (isAr) "يرجى إدخال الجنسية" else "Lütfen uyruk bilgisini girin"
      }
    }

    1 -> {
      if (!RegistrationValidator.isValidPhone(draft.primaryPhone)) {
        errors += strings.phoneLengthError
      }
      if (draft.secondaryPhone.isNotEmpty() && !RegistrationValidator.isValidPhone(draft.secondaryPhone)) {
        errors += strings.secondaryPhoneLengthError
      }
      if (!RegistrationValidator.isValidEmail(draft.email)) {
        errors += if (isAr) "صيغة البريد الإلكتروني غير صحيحة" else "Geçersiz e-posta adresi"
      }
      if (
        draft.country.isBlank() ||
          draft.city.isBlank() ||
          draft.district.isBlank() ||
          draft.streetAddress.isBlank()
      ) {
        errors +=
          if (isAr) {
            "يرجى استكمال جميع حقول العنوان (البلد، المدينة، المنطقة، الشارع)"
          } else {
            "Lütfen tüm adres alanlarını doldurun (Ülke, Şehir, İlçe, Sokak)"
          }
      }
      if (draft.isMinor) {
        if (draft.guardianName.isBlank() || draft.guardianRelation == null) {
          errors +=
            if (isAr) {
              "اسم ولي الأمر وصلة القرابة إلزاميان لمن هم دون 18 عاماً"
            } else {
              "18 yaş altı için veli adı ve yakınlık derecesi zorunludur"
            }
        }
        if (!RegistrationValidator.isValidPhone(draft.guardianPhone)) {
          errors += strings.guardianPhoneLengthError
        }
        if (!draft.guardianConsentConfirmed) {
          errors +=
            if (isAr) {
              "يجب تأكيد موافقة ولي الأمر للطالب القاصر"
            } else {
              "18 yaş altı öğrenci için veli onayı işaretlenmelidir"
            }
        }
      } else if (draft.guardianPhone.isNotEmpty() && !RegistrationValidator.isValidPhone(draft.guardianPhone)) {
        errors += strings.guardianPhoneLengthError
      }
      if (draft.emergencyContactName.isBlank()) {
        errors +=
          if (isAr) {
            "يرجى إدخال اسم جهة اتصال الطوارئ"
          } else {
            "Lütfen acil durum kişisinin adını girin"
          }
      }
      if (!RegistrationValidator.isValidPhone(draft.emergencyContactPhone)) {
        errors += strings.emergencyPhoneLengthError
      }
    }

    2 -> {
      val selectedCourse = courses.firstOrNull { it.id == draft.courseId }
      if (selectedCourse == null) {
        errors += if (isAr) "يرجى اختيار الكورس" else "Lütfen bir kurs seçin"
      } else {
        val linkedGroup =
          groups.firstOrNull { it.groupId == draft.groupId && it.courseId == selectedCourse.id }
        if (linkedGroup == null) {
          errors +=
            if (isAr) {
              "يرجى اختيار مجموعة مرتبطة بالكورس المحدد فقط"
            } else {
              "Lütfen yalnızca seçili kursa bağlı bir grup seçin"
            }
        }
      }
      if (draft.beltOrLevel.isBlank()) {
        errors += if (isAr) "يرجى تحديد المستوى الرياضي" else "Lütfen spor seviyesini belirtin"
      }
      if (draft.coachId.isBlank()) {
        errors += if (isAr) "يرجى اختيار المدرب المسؤول" else "Lütfen sorumlu antrenörü seçin"
      }
      if (RegistrationDateCalculator.parseIsoCalendar(draft.trainingStartDateIso) == null) {
        errors +=
          if (isAr) {
            "يرجى إدخال تاريخ بداية تدريب صحيح (YYYY-MM-DD)"
          } else {
            "Geçerli bir antrenman başlangıç tarihi girin (YYYY-AA-GG)"
          }
      }
    }

    3 -> {
      if (!RegistrationValidator.isValidNationalId(draft.nationalId)) {
        errors += strings.nationalIdExact11Error
      } else if (isNationalIdDuplicate) {
        errors += strings.nationalIdDuplicateError
      }
      if (!PasswordSecurity.isValidPassword(draft.temporaryPassword)) {
        errors += strings.passwordFormatError
      }
    }

    4 -> {
      if (RegistrationDateCalculator.parseIsoCalendar(draft.subscriptionStartDateIso) == null) {
        errors +=
          if (isAr) {
            "يرجى إدخال تاريخ بداية اشتراك صحيح (YYYY-MM-DD)"
          } else {
            "Geçerli bir üyelik başlangıç tarihi girin (YYYY-AA-GG)"
          }
      }
      if (draft.subscriptionPriceInt <= 0) {
        errors +=
          if (isAr) {
            "قيمة الاشتراك يجب أن تكون أكبر من صفر"
          } else {
            "Üyelik tutarı sıfırdan büyük olmalıdır"
          }
      }
      if (draft.paidAmountInt < 0 || draft.paidAmountInt > draft.subscriptionPriceInt) {
        errors +=
          if (isAr) {
            "المبلغ المدفوع يجب أن يكون بين 0 وقيمة الاشتراك"
          } else {
            "Ödenen tutar 0 ile üyelik tutarı arasında olmalıdır"
          }
      }
    }
  }
  return errors
}
