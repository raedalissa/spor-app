package com.example.ui.screens.manager

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.repository.StudentRegistrationValidationException
import com.example.domain.PasswordSecurity
import com.example.domain.RegistrationDateCalculator
import com.example.domain.RegistrationValidationError
import com.example.domain.RegistrationValidator
import com.example.localization.AppStrings
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.GuardianRelation
import com.example.model.PaymentMethod
import com.example.model.Student
import com.example.model.StudentGender
import com.example.model.StudentListItem
import com.example.model.StudentRegistrationRequest
import com.example.model.StudentRegistrationResult
import com.example.model.SubscriptionDuration
import com.example.model.SubscriptionStatus
import com.example.ui.components.SafeFormDialog
import com.example.ui.components.SafeFullScreenModal
import com.example.ui.components.UnifiedDateField
import com.example.ui.components.UnifiedDatePickerDialog
import com.example.ui.components.formatMoney
import com.example.ui.components.rememberSafeScreenInsets
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentContainer
import com.example.ui.theme.StatusExpiring
import com.example.ui.theme.StatusExpiringContainer
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentContainer
import com.example.ui.viewmodel.AcademyUiState
import kotlinx.coroutines.launch

enum class MemberFormMode {
  ADD,
  EDIT,
}

@Composable
fun StudentRegistrationWizard(
  state: AcademyUiState,
  strings: AppStrings,
  onCheckNationalId: suspend (String, String) -> Boolean,
  onSubmitRegistration: (StudentRegistrationRequest) -> Unit,
  onCancel: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxSize(),
    color = MaterialTheme.colorScheme.background,
  ) {
    UnifiedMemberFormBody(
      mode = MemberFormMode.ADD,
      initialItem = null,
      state = state,
      strings = strings,
      onCheckNationalId = onCheckNationalId,
      onSubmitAdd = onSubmitRegistration,
      onCancel = onCancel,
    )
  }
}

@Composable
fun UnifiedMemberFormModal(
  mode: MemberFormMode,
  initialItem: StudentListItem? = null,
  state: AcademyUiState,
  strings: AppStrings,
  onCheckNationalId: suspend (String, String) -> Boolean,
  onSubmitAdd: (StudentRegistrationRequest) -> Unit = {},
  onSubmitEdit: suspend (
    student: Student,
    courseId: String?,
    groupId: String?,
    newPassword: String?,
    mustChangePassword: Boolean?,
  ) -> Result<Unit> = { _, _, _, _, _ -> Result.success(Unit) },
  onCancel: () -> Unit,
  onEditSavedSuccess: () -> Unit = {},
) {
  SafeFullScreenModal(
    onDismissRequest = onCancel,
    maxWidth = 720.dp,
    fillHeight = true,
  ) {
    UnifiedMemberFormBody(
      mode = mode,
      initialItem = initialItem,
      state = state,
      strings = strings,
      onCheckNationalId = onCheckNationalId,
      onSubmitAdd = onSubmitAdd,
      onSubmitEdit = onSubmitEdit,
      onCancel = onCancel,
      onEditSavedSuccess = onEditSavedSuccess,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnifiedMemberFormBody(
  mode: MemberFormMode,
  initialItem: StudentListItem? = null,
  state: AcademyUiState,
  strings: AppStrings,
  onCheckNationalId: suspend (String, String) -> Boolean,
  onSubmitAdd: (StudentRegistrationRequest) -> Unit = {},
  onSubmitEdit: suspend (
    student: Student,
    courseId: String?,
    groupId: String?,
    newPassword: String?,
    mustChangePassword: Boolean?,
  ) -> Result<Unit> = { _, _, _, _, _ -> Result.success(Unit) },
  onCancel: () -> Unit,
  onEditSavedSuccess: () -> Unit = {},
) {
  val scope = rememberCoroutineScope()
  val context = LocalContext.current
  val isAr = state.language == AppLanguage.AR
  val isEdit = mode == MemberFormMode.EDIT
  val existingStudent = initialItem?.student

  val activeCoaches =
    remember(state.coaches) {
      state.coaches.filter { it.status == com.example.model.CoachAccountStatus.ACTIVE }
    }
  val initialCourseId =
    initialItem?.primaryCourse?.courseId ?: state.courses.firstOrNull()?.id.orEmpty()
  val initialGroupId =
    initialItem?.primaryGroup?.groupId
      ?: state.groups.firstOrNull { it.courseId == initialCourseId }?.groupId.orEmpty()
  val initialCoachId =
    existingStudent?.primaryCoachId
      ?: initialItem?.primaryCoach?.coachId
      ?: state.courses.firstOrNull { it.id == initialCourseId }?.course?.coachId?.takeIf { cid ->
        activeCoaches.any { it.coachId == cid }
      }
      ?: activeCoaches.firstOrNull()?.coachId.orEmpty()
  val initialMonthlyPrice =
    state.courses.firstOrNull { it.id == initialCourseId }?.monthlyPrice ?: 0

  var draft by remember(existingStudent?.studentId, mode) {
    mutableStateOf(
      if (isEdit && existingStudent != null) {
        StudentRegistrationDraft(
          studentId = existingStudent.studentId,
          fullName = existingStudent.name.get(state.language),
          fatherName = existingStudent.fatherName,
          motherName = existingStudent.motherName,
          birthDateIso = existingStudent.birthDateIso,
          gender = existingStudent.gender,
          nationalId = existingStudent.nationalId.orEmpty(),
          nationality = existingStudent.nationality,
          photoUri = existingStudent.photoUri,
          primaryPhone = existingStudent.phone,
          secondaryPhone = existingStudent.secondaryPhone.orEmpty(),
          email = existingStudent.email.orEmpty(),
          country = existingStudent.country,
          city = existingStudent.city,
          district = existingStudent.district,
          streetAddress = existingStudent.streetAddress,
          guardianName = existingStudent.guardianName.orEmpty(),
          guardianRelation = existingStudent.guardianRelation,
          guardianPhone = existingStudent.guardianPhone.orEmpty(),
          emergencyContactName = existingStudent.emergencyContactName,
          emergencyContactPhone = existingStudent.emergencyContactPhone,
          guardianConsentConfirmed = existingStudent.guardianConsentConfirmed,
          courseId = initialCourseId,
          groupId = initialGroupId,
          beltOrLevel = existingStudent.beltOrLevel.get(state.language),
          coachId = initialCoachId,
          trainingStartDateIso =
            existingStudent.trainingStartDateIso.ifBlank { RegistrationDateCalculator.todayIso() },
          priorSportsExperience = existingStudent.priorSportsExperience,
          athleticGoalsNotes = existingStudent.athleticGoalsNotes,
          mustChangePassword = initialItem.accountUser?.mustChangePassword ?: false,
          currencySymbol = state.profile.currencySymbol.ifBlank { "₺" },
        )
      } else {
        StudentRegistrationDraft(
          country = if (isAr) "تركيا" else "Türkiye",
          city = if (isAr) "إسطنبول" else "İstanbul",
          courseId = initialCourseId,
          groupId = initialGroupId,
          coachId = initialCoachId,
          beltOrLevel = if (isAr) "مبتدئ" else "Başlangıç",
          currencySymbol = state.profile.currencySymbol.ifBlank { "₺" },
          subscriptionPriceText = initialMonthlyPrice.takeIf { it > 0 }?.toString().orEmpty(),
          paidAmountText = initialMonthlyPrice.takeIf { it > 0 }?.toString().orEmpty(),
        )
      },
    )
  }

  var editNewPassword by remember(existingStudent?.studentId) { mutableStateOf("") }
  var editPasswordVisible by remember { mutableStateOf(false) }
  var termsAccepted by remember(existingStudent?.studentId, mode) { mutableStateOf(isEdit) }

  // Matching reference mockup: Edit opens sections 1, 4, 5 (0, 3, 4); Add opens section 1 (0)
  var expandedSections by remember(mode, existingStudent?.studentId) {
    mutableStateOf(if (isEdit) setOf(0, 3, 4) else setOf(0))
  }

  var isNationalIdDuplicate by remember { mutableStateOf(false) }
  var validationErrors by remember { mutableStateOf<List<String>>(emptyList()) }
  var isSavingEdit by remember { mutableStateOf(false) }

  // Keep Add-mode defaults synced if state finishes loading asynchronously
  LaunchedEffect(state.courses, state.groups, mode) {
    if (!isEdit && draft.courseId.isBlank() && state.courses.isNotEmpty()) {
      val firstCourse = state.courses.first()
      val linkedGroup = state.groups.firstOrNull { it.courseId == firstCourse.id }
      draft =
        draft.copy(
          courseId = firstCourse.id,
          groupId = linkedGroup?.groupId.orEmpty(),
          coachId =
            firstCourse.course.coachId.takeIf { cid -> activeCoaches.any { it.coachId == cid } }
              ?: activeCoaches.firstOrNull()?.coachId.orEmpty(),
          subscriptionPriceText =
            if (draft.subscriptionPriceText.isBlank()) {
              (firstCourse.monthlyPrice * draft.subscriptionDuration.months).toString()
            } else {
              draft.subscriptionPriceText
            },
          paidAmountText =
            if (draft.paidAmountText.isBlank()) {
              (firstCourse.monthlyPrice * draft.subscriptionDuration.months).toString()
            } else {
              draft.paidAmountText
            },
        )
    }
  }

  // Live duplicate National ID check excluding current student in Edit mode
  LaunchedEffect(draft.nationalId, draft.studentId, isEdit, state.activeCenterId) {
    val trimmed = draft.nationalId.trim()
    isNationalIdDuplicate =
      if (trimmed.length == 11) {
        onCheckNationalId(trimmed, if (isEdit) draft.studentId else "")
      } else {
        false
      }
  }

  // Sync repository errors on Add mode
  LaunchedEffect(state.registrationErrors, isEdit) {
    if (!isEdit && state.registrationErrors.isNotEmpty()) {
      validationErrors =
        state.registrationErrors.map { err -> mapRepositoryErrorToText(err, state.language, strings) }
    }
  }

  val isSubmitting = if (isEdit) isSavingEdit else state.registrationSubmitting

  BackHandler(enabled = !isSubmitting) { onCancel() }

  val photoLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
      onResult = { uri ->
        if (uri != null) {
          scope.launch {
            val savedPath =
              AppPreferencesRepository.persistStudentPhotoToInternalStorage(
                context = context,
                uriString = uri.toString(),
                studentIdHint = draft.studentId.ifBlank { existingStudent?.studentId ?: "new_student" },
                centerId = state.activeCenterId,
              )
            if (!savedPath.isNullOrBlank()) {
              draft = draft.copy(photoUri = savedPath)
            }
          }
        }
      },
    )

  val editComputedAge =
    remember(draft.birthDateIso, existingStudent?.age, isEdit) {
      if (draft.birthDateIso.isNotBlank()) {
        RegistrationDateCalculator.calculateAge(draft.birthDateIso)
      } else if (isEdit && existingStudent != null) {
        existingStudent.age
      } else {
        null
      }
    }
  val effectiveIsMinor = (editComputedAge ?: 18) < 18

  val section1Complete =
    draft.fullName.isNotBlank() &&
      RegistrationValidator.isValidNationalId(draft.nationalId) &&
      !isNationalIdDuplicate &&
      (!isEdit || draft.birthDateIso.isBlank() || editComputedAge != null) &&
      (isEdit ||
        (draft.fatherName.isNotBlank() &&
          draft.motherName.isNotBlank() &&
          editComputedAge != null &&
          draft.nationality.isNotBlank()))

  val section2Complete =
    RegistrationValidator.isValidPhone(draft.primaryPhone) &&
      (draft.secondaryPhone.isEmpty() || RegistrationValidator.isValidPhone(draft.secondaryPhone)) &&
      RegistrationValidator.isValidEmail(draft.email) &&
      (isEdit ||
        (draft.country.isNotBlank() &&
          draft.city.isNotBlank() &&
          draft.district.isNotBlank() &&
          draft.streetAddress.isNotBlank()))

  val section3Complete =
    if (isEdit) {
      (draft.guardianPhone.isEmpty() || RegistrationValidator.isValidPhone(draft.guardianPhone)) &&
        (draft.emergencyContactPhone.isEmpty() ||
          RegistrationValidator.isValidPhone(draft.emergencyContactPhone))
    } else {
      draft.emergencyContactName.isNotBlank() &&
        RegistrationValidator.isValidPhone(draft.emergencyContactPhone) &&
        (!effectiveIsMinor ||
          (draft.guardianName.isNotBlank() &&
            draft.guardianRelation != null &&
            RegistrationValidator.isValidPhone(draft.guardianPhone) &&
            draft.guardianConsentConfirmed))
    }

  val linkedGroups =
    remember(state.groups, draft.courseId) {
      state.groups.filter { it.courseId == draft.courseId }
    }
  val hasValidCourseLink =
    draft.courseId.isBlank() ||
      (state.courses.any { it.id == draft.courseId } &&
        (linkedGroups.isEmpty() || linkedGroups.any { it.groupId == draft.groupId }))

  val section4Complete =
    if (isEdit) {
      hasValidCourseLink && draft.beltOrLevel.isNotBlank()
    } else {
      state.courses.any { it.id == draft.courseId } &&
        linkedGroups.any { it.groupId == draft.groupId } &&
        draft.beltOrLevel.isNotBlank() &&
        draft.coachId.isNotBlank() &&
        RegistrationDateCalculator.parseIsoCalendar(draft.trainingStartDateIso) != null
    }

  val section5Complete =
    termsAccepted &&
      if (isEdit) {
        editNewPassword.isBlank() || PasswordSecurity.isValidPassword(editNewPassword.trim())
      } else {
        PasswordSecurity.isValidPassword(draft.temporaryPassword) &&
          RegistrationDateCalculator.parseIsoCalendar(draft.subscriptionStartDateIso) != null &&
          draft.subscriptionPriceInt > 0 &&
          draft.paidAmountInt in 0..draft.subscriptionPriceInt
      }

  val sectionStatuses =
    listOf(section1Complete, section2Complete, section3Complete, section4Complete, section5Complete)
  val completedCount = sectionStatuses.count { it }

  fun triggerSave() {
    if (isSubmitting) return
    if (isEdit && existingStudent != null) {
      val errs = mutableListOf<String>()
      val expandedOnErr = expandedSections.toMutableSet()

      val requirePersonal =
        existingStudent.fatherName.isNotBlank() ||
          existingStudent.motherName.isNotBlank() ||
          existingStudent.birthDateIso.isNotBlank() ||
          existingStudent.nationality.isNotBlank()

      val computedAge =
        if (draft.birthDateIso.isNotBlank()) {
          RegistrationDateCalculator.calculateAge(draft.birthDateIso)
        } else {
          existingStudent.age
        }
      if (draft.birthDateIso.isNotBlank() && computedAge == null) {
        errs += if (isAr) "تاريخ الميلاد غير صحيح" else "Geçersiz doğum tarihi"
        expandedOnErr += 0
      }

      val updatedStudent =
        existingStudent.copy(
          name = BilingualText(draft.fullName.trim(), draft.fullName.trim()),
          fatherName = draft.fatherName.trim(),
          motherName = draft.motherName.trim(),
          birthDateIso = draft.birthDateIso.trim(),
          gender = draft.gender,
          nationalId = draft.nationalId.trim(),
          nationality = draft.nationality.trim(),
          photoUri = draft.photoUri?.takeIf { it.isNotBlank() } ?: existingStudent.photoUri,
          phone = draft.primaryPhone.trim(),
          secondaryPhone = draft.secondaryPhone.trim().ifBlank { null },
          email = draft.email.trim().ifBlank { null },
          country = draft.country.trim(),
          city = draft.city.trim(),
          district = draft.district.trim(),
          streetAddress = draft.streetAddress.trim(),
          guardianName = draft.guardianName.trim().ifBlank { null },
          guardianRelation = draft.guardianRelation,
          guardianPhone = draft.guardianPhone.trim().ifBlank { null },
          emergencyContactName = draft.emergencyContactName.trim(),
          emergencyContactPhone = draft.emergencyContactPhone.trim(),
          guardianConsentConfirmed = draft.guardianConsentConfirmed,
          age = computedAge ?: existingStudent.age,
          beltOrLevel = BilingualText(draft.beltOrLevel.trim(), draft.beltOrLevel.trim()),
          primaryCoachId = draft.coachId.ifBlank { existingStudent.primaryCoachId },
          trainingStartDateIso = draft.trainingStartDateIso.trim(),
          priorSportsExperience = draft.priorSportsExperience.trim(),
          athleticGoalsNotes = draft.athleticGoalsNotes.trim(),
        )

      val modelErrors =
        RegistrationValidator.validateEditedStudent(
          student = updatedStudent,
          isNationalIdDuplicate = isNationalIdDuplicate,
          requireAllPersonalFields = requirePersonal,
        )
      modelErrors.forEach { err ->
        errs += mapRepositoryErrorToText(err, state.language, strings)
        when (err) {
          RegistrationValidationError.MissingFullName,
          RegistrationValidationError.MissingFatherName,
          RegistrationValidationError.MissingMotherName,
          RegistrationValidationError.InvalidBirthDate,
          RegistrationValidationError.InvalidNationalId,
          RegistrationValidationError.DuplicateNationalId,
          RegistrationValidationError.MissingNationality -> expandedOnErr += 0
          RegistrationValidationError.MissingPrimaryPhone,
          RegistrationValidationError.InvalidSecondaryPhone,
          RegistrationValidationError.InvalidEmail,
          RegistrationValidationError.MissingAddressFields -> expandedOnErr += 1
          RegistrationValidationError.MissingMinorGuardianInfo,
          RegistrationValidationError.InvalidGuardianPhone,
          RegistrationValidationError.MissingEmergencyContact,
          RegistrationValidationError.InvalidEmergencyPhone,
          RegistrationValidationError.MissingMinorConsent -> expandedOnErr += 2
          else -> expandedOnErr += 3
        }
      }

      val targetCourseId = draft.courseId.takeIf { it.isNotBlank() }
      val targetGroupId = draft.groupId.takeIf { it.isNotBlank() }
      if (targetCourseId != null && linkedGroups.isNotEmpty() && linkedGroups.none { it.groupId == targetGroupId }) {
        errs +=
          if (isAr) "يرجى اختيار مجموعة مرتبطة بالكورس المحدد فقط"
          else "Lütfen seçili kursa bağlı bir grup seçin"
        expandedOnErr += 3
      }

      val trimmedNewPwd = editNewPassword.trim()
      if (trimmedNewPwd.isNotEmpty() && !PasswordSecurity.isValidPassword(trimmedNewPwd)) {
        errs += strings.passwordFormatError
        expandedOnErr += 4
      }
      if (!termsAccepted) {
        errs += strings.termsRequiredError
        expandedOnErr += 4
      }

      if (errs.isNotEmpty()) {
        validationErrors = errs.distinct()
        expandedSections = expandedOnErr
        return
      }

      validationErrors = emptyList()
      isSavingEdit = true
      scope.launch {
        val result =
          onSubmitEdit(
            updatedStudent,
            targetCourseId,
            targetGroupId,
            trimmedNewPwd.ifBlank { null },
            draft.mustChangePassword,
          )
        isSavingEdit = false
        result.fold(
          onSuccess = { onEditSavedSuccess() },
          onFailure = { err ->
            val mapped =
              if (err is StudentRegistrationValidationException) {
                err.errors.map { mapRepositoryErrorToText(it, state.language, strings) }
              } else {
                listOf(err.message ?: strings.validationCheckError)
              }
            validationErrors = mapped.distinct()
          },
        )
      }
    } else {
      val allErrors = mutableListOf<String>()
      val expandedOnErr = expandedSections.toMutableSet()
      for (stepIdx in 0..4) {
        val stepErrs =
          validateWizardStep(
            stepIndex = stepIdx,
            draft = draft,
            isNationalIdDuplicate = isNationalIdDuplicate,
            courses = state.courses,
            groups = state.groups,
            language = state.language,
            strings = strings,
          )
        if (stepErrs.isNotEmpty()) {
          allErrors += stepErrs
          expandedOnErr += stepIdx
        }
      }
      if (!termsAccepted) {
        allErrors += strings.termsRequiredError
        expandedOnErr += 4
      }
      if (allErrors.isNotEmpty()) {
        validationErrors = allErrors.distinct()
        expandedSections = expandedOnErr
        return
      }
      validationErrors = emptyList()
      onSubmitAdd(draft.toRequest(state.activeCenterId))
    }
  }

  val safeInsets = rememberSafeScreenInsets()

  Column(modifier = Modifier.fillMaxSize()) {
    // 1. Dark Blue Top Header matching reference mockup
    Surface(
      color = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary,
      shadowElevation = 2.dp,
    ) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .windowInsetsPadding(safeInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(
          onClick = onCancel,
          enabled = !isSubmitting,
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .testTag(if (isEdit) "edit_student_back_button" else "wizard_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = strings.cancelLabel,
          )
        }

        Text(
          text = if (isEdit) strings.editMemberTitle else strings.addStudentTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )

        IconButton(
          onClick = ::triggerSave,
          enabled = !isSubmitting,
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .testTag(if (isEdit) "edit_student_top_save_button" else "wizard_top_save_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Save,
            contentDescription = if (isEdit) strings.saveAllChangesLabel else strings.saveRegistrationLabel,
          )
        }
      }
    }

    // 2. 5-Dot Visual Progress Stepper + "X من 5" Pill Badge
    Surface(
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          for (idx in 0..4) {
            val isCompleted = sectionStatuses[idx]
            val isExpanded = idx in expandedSections
            val dotBg =
              when {
                isCompleted -> StatusPresent
                isExpanded -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.surfaceVariant
              }
            val dotBorder =
              when {
                isCompleted -> StatusPresent
                isExpanded -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outline
              }
            Box(
              modifier =
                Modifier.size(20.dp)
                  .clip(CircleShape)
                  .background(dotBg)
                  .border(2.dp, dotBorder, CircleShape)
                  .clickable {
                    expandedSections =
                      if (idx in expandedSections) expandedSections - idx else expandedSections + idx
                  }
                  .testTag("member_form_step_dot_$idx"),
              contentAlignment = Alignment.Center,
            ) {
              if (isCompleted || isExpanded) {
                Box(
                  modifier = Modifier.size(6.dp).clip(CircleShape).background(Color.White),
                )
              }
            }
            if (idx < 4) {
              Box(
                modifier =
                  Modifier.weight(1f)
                    .height(2.dp)
                    .background(
                      if (sectionStatuses[idx]) StatusPresent.copy(alpha = 0.55f)
                      else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                    ),
              )
            }
          }
        }

        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.testTag("member_form_progress_badge"),
        ) {
          Text(
            text = "$completedCount ${strings.ofWord} 5",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
          )
        }
      }
    }

    // 3. Scrollable 5-Section Accordion Body
    Column(
      modifier =
        Modifier.weight(1f)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (validationErrors.isNotEmpty()) {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = StatusAbsentContainer,
          border = BorderStroke(1.dp, StatusAbsent.copy(alpha = 0.5f)),
          modifier =
            Modifier.fillMaxWidth()
              .testTag(if (isEdit) "edit_student_error_banner" else "member_form_error_banner"),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = StatusAbsent,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = strings.validationCheckError,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = StatusAbsent,
              )
            }
            validationErrors.forEach { msg ->
              Text(
                text = "• $msg",
                style = MaterialTheme.typography.bodySmall,
                color = StatusAbsent,
              )
            }
          }
        }
      }

      // SECTION 1: 1. المعلومات الشخصية
      AccordionSectionCard(
        sectionNumber = 1,
        title = "1. ${strings.step1Title}",
        subtitle =
          if (draft.fullName.isNotBlank()) {
            "${draft.fullName} • ${draft.nationalId.ifBlank { "—" }}"
          } else null,
        icon = Icons.Rounded.Person,
        expanded = 0 in expandedSections,
        completed = section1Complete,
        onToggle = {
          expandedSections =
            if (0 in expandedSections) expandedSections - 0 else expandedSections + 0
        },
        headerTestTag = "member_section_header_0",
      ) {
        // Photo Avatar with Blue Camera Overlay + Primary Names Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
              modifier =
                Modifier.size(82.dp)
                  .clip(CircleShape)
                  .clickable {
                    photoLauncher.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                  }
                  .testTag("member_photo_picker"),
            ) {
              Box(
                modifier =
                  Modifier.fillMaxSize()
                    .clip(CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
              ) {
                if (!draft.photoUri.isNullOrBlank()) {
                  AsyncImage(
                    model = draft.photoUri,
                    contentDescription = strings.studentPhotoLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                  )
                } else {
                  Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = strings.studentPhotoLabel,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(38.dp),
                  )
                }
              }
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                modifier = Modifier.size(28.dp).align(Alignment.BottomEnd),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.PhotoCamera,
                    contentDescription = strings.pickStudentPhoto,
                    modifier = Modifier.size(15.dp),
                  )
                }
              }
            }
            val showRemovePhoto =
              if (isEdit) !draft.photoUri.isNullOrBlank() && draft.photoUri != existingStudent?.photoUri
              else !draft.photoUri.isNullOrBlank()
            if (showRemovePhoto) {
              TextButton(
                onClick = {
                  draft = draft.copy(photoUri = if (isEdit) existingStudent?.photoUri else null)
                },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(
                  imageVector = Icons.Rounded.DeleteOutline,
                  contentDescription = strings.removePhotoLabel,
                  modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.removePhotoLabel, style = MaterialTheme.typography.labelSmall)
              }
            }
          }

          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = draft.fullName,
              onValueChange = { draft = draft.copy(fullName = it) },
              label = { Text(strings.fullNameLabel) },
              singleLine = true,
              modifier =
                Modifier.fillMaxWidth()
                  .testTag(if (isEdit) "edit_student_name_input" else "step1_full_name_input"),
            )
            OutlinedTextField(
              value = draft.fatherName,
              onValueChange = { draft = draft.copy(fatherName = it) },
              label = { Text(strings.fatherNameLabel) },
              singleLine = true,
              modifier =
                Modifier.fillMaxWidth()
                  .testTag(if (isEdit) "edit_student_father_name_input" else "step1_father_name_input"),
            )
          }
        }

        // Mother Name + Nationality 2-Column Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = draft.motherName,
            onValueChange = { draft = draft.copy(motherName = it) },
            label = { Text(strings.motherNameLabel) },
            singleLine = true,
            modifier =
              Modifier.weight(1f)
                .testTag(if (isEdit) "edit_student_mother_name_input" else "step1_mother_name_input"),
          )
          NationalitySelectorField(
            value = draft.nationality,
            onValueChange = { draft = draft.copy(nationality = it) },
            strings = strings,
            isAr = isAr,
            modifier = Modifier.weight(1f),
          )
        }

        // Birth Date + Auto Age + Gender Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.Top,
        ) {
          UnifiedDateField(
            valueIso = draft.birthDateIso,
            onDateSelected = { draft = draft.copy(birthDateIso = it) },
            label = strings.birthDateLabel,
            language = state.language,
            strings = strings,
            maxDateIso = RegistrationDateCalculator.todayIso(),
            defaultPickerInitialIso = "2006-12-14",
            isError = draft.birthDateIso.isNotBlank() && editComputedAge == null,
            supportingText =
              if (draft.birthDateIso.isNotBlank() && editComputedAge == null) {
                if (isAr) "صيغة غير صالحة" else "Geçersiz tarih"
              } else null,
            testTag = if (isEdit) "edit_student_birth_date_input" else "step1_birth_date_input",
            modifier = Modifier.weight(1.35f),
          )

          GenderDropdownField(
            gender = draft.gender,
            onSelect = { draft = draft.copy(gender = it) },
            strings = strings,
            modifier = Modifier.weight(0.95f),
          )
        }

        Surface(
          shape = RoundedCornerShape(10.dp),
          color =
            if (editComputedAge != null) StatusPresentContainer
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.computedAgeLabel,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text =
                if (editComputedAge != null) "$editComputedAge ${strings.yearsUnit}" else "—",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color =
                if (editComputedAge != null) StatusPresent
                else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.testTag("step1_computed_age_text"),
            )
          }
        }

        // Strict 11-Digit National ID Input + Counter (X / 11)
        val natDigits = draft.nationalId
        val natLenValid = RegistrationValidator.isValidNationalId(natDigits)
        val natErrorText =
          when {
            natDigits.isNotEmpty() && !natLenValid -> strings.nationalIdExact11Error
            natLenValid && isNationalIdDuplicate -> strings.nationalIdDuplicateError
            else -> null
          }
        OutlinedTextField(
          value = natDigits,
          onValueChange = { raw ->
            draft = draft.copy(nationalId = RegistrationValidator.filterDigits(raw, maxLength = 11))
          },
          label = { Text(strings.nationalIdLabel) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          isError = natErrorText != null,
          supportingText = {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text =
                  natErrorText
                    ?: if (natLenValid) strings.nationalIdAvailableLabel
                    else if (isAr) "أرقام فقط (11 رقماً)" else "Yalnızca rakam (11 hane)",
                color =
                  when {
                    natErrorText != null -> StatusAbsent
                    natLenValid -> StatusPresent
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                  },
                modifier = Modifier.weight(1f),
              )
              Text(
                text = "${natDigits.length} / 11",
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color =
                  when {
                    natErrorText != null -> StatusAbsent
                    natLenValid -> StatusPresent
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                  },
                modifier =
                  Modifier.testTag(
                    if (isEdit) "edit_student_national_id_counter"
                    else "step1_national_id_counter",
                  ),
              )
            }
          },
          modifier =
            Modifier.fillMaxWidth()
              .testTag(
                if (isEdit) "edit_student_national_id_input" else "step1_national_id_input",
              ),
        )
      }

      // SECTION 2: 2. التواصل والعنوان
      AccordionSectionCard(
        sectionNumber = 2,
        title = "2. ${strings.step2Title}",
        subtitle =
          if (draft.primaryPhone.isNotBlank() || draft.city.isNotBlank()) {
            listOf(draft.primaryPhone, draft.country, draft.city, draft.district)
              .filter { it.isNotBlank() }
              .joinToString(" • ")
          } else {
            strings.sectionContactAddressSubtitle
          },
        icon = Icons.Rounded.Phone,
        expanded = 1 in expandedSections,
        completed = section2Complete,
        onToggle = {
          expandedSections =
            if (1 in expandedSections) expandedSections - 1 else expandedSections + 1
        },
        headerTestTag = "member_section_header_1",
      ) {
        val primaryValid = RegistrationValidator.isValidPhone(draft.primaryPhone)
        val secondaryValid =
          draft.secondaryPhone.isEmpty() || RegistrationValidator.isValidPhone(draft.secondaryPhone)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = draft.primaryPhone,
            onValueChange = { raw ->
              draft = draft.copy(primaryPhone = RegistrationValidator.filterDigits(raw, maxLength = 11))
            },
            label = { Text(strings.primaryPhoneLabel) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = draft.primaryPhone.isNotEmpty() && !primaryValid,
            supportingText = {
              Text(
                text =
                  if (draft.primaryPhone.isNotEmpty() && !primaryValid) strings.phoneLengthError
                  else "${draft.primaryPhone.length} / 10-11",
              )
            },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("step2_primary_phone_input"),
          )
          if (isEdit) {
            OutlinedTextField(
              value = draft.secondaryPhone,
              onValueChange = { raw ->
                draft =
                  draft.copy(secondaryPhone = RegistrationValidator.filterDigits(raw, maxLength = 11))
              },
              label = { Text(strings.secondaryPhoneLabel) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              isError = !secondaryValid,
              supportingText = {
                Text(
                  text =
                    if (!secondaryValid) strings.secondaryPhoneLengthError
                    else "${draft.secondaryPhone.length} / 10-11",
                )
              },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("step2_secondary_phone_input"),
            )
          }
        }

        if (isEdit) {
          OutlinedTextField(
            value = draft.email,
            onValueChange = { draft = draft.copy(email = it) },
            label = { Text(strings.emailOptionalLabel) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            isError = !RegistrationValidator.isValidEmail(draft.email),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("step2_email_input"),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = draft.country,
            onValueChange = { draft = draft.copy(country = it) },
            label = { Text(strings.countryLabel) },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("step2_country_input"),
          )
          OutlinedTextField(
            value = draft.city,
            onValueChange = { draft = draft.copy(city = it) },
            label = { Text(strings.cityOnlyLabel) },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("step2_city_input"),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = draft.district,
            onValueChange = { draft = draft.copy(district = it) },
            label = { Text(strings.districtLabel) },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("step2_district_input"),
          )
          OutlinedTextField(
            value = draft.streetAddress,
            onValueChange = { draft = draft.copy(streetAddress = it) },
            label = { Text(strings.streetAddressLabel) },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("step2_street_input"),
          )
        }
      }

      // SECTION 3: 3. بيانات ولي الأمر والطوارئ
      AccordionSectionCard(
        sectionNumber = 3,
        title = "3. ${strings.sectionGuardianEmergencyTitle}",
        subtitle =
          if (draft.guardianName.isNotBlank() || draft.emergencyContactName.isNotBlank()) {
            listOf(
              draft.guardianName,
              guardianRelationDisplay(draft.guardianRelation, strings),
              draft.guardianPhone.ifBlank { draft.emergencyContactPhone },
            ).filter { it.isNotBlank() }.joinToString(" • ")
          } else {
            strings.sectionGuardianEmergencySubtitle
          },
        icon = Icons.Rounded.Groups,
        expanded = 2 in expandedSections,
        completed = section3Complete,
        onToggle = {
          expandedSections =
            if (2 in expandedSections) expandedSections - 2 else expandedSections + 2
        },
        headerTestTag = "member_section_header_2",
      ) {
        if (effectiveIsMinor) {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = StatusExpiringContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = StatusExpiring,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = strings.minorBadgeRequired,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = StatusExpiring,
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = draft.guardianName,
            onValueChange = { draft = draft.copy(guardianName = it) },
            label = { Text(strings.guardianNameLabel) },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("step2_guardian_name_input"),
          )
          GuardianRelationDropdownField(
            relation = draft.guardianRelation,
            onSelect = { draft = draft.copy(guardianRelation = it) },
            strings = strings,
            modifier = Modifier.weight(1f),
          )
        }

        val gValid =
          draft.guardianPhone.isEmpty() || RegistrationValidator.isValidPhone(draft.guardianPhone)
        OutlinedTextField(
          value = draft.guardianPhone,
          onValueChange = { raw ->
            draft =
              draft.copy(guardianPhone = RegistrationValidator.filterDigits(raw, maxLength = 11))
          },
          label = { Text(strings.guardianPhoneLabel) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          isError = !gValid,
          supportingText = {
            Text(
              text =
                if (!gValid) strings.guardianPhoneLengthError
                else "${draft.guardianPhone.length} / 10-11",
            )
          },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("step2_guardian_phone_input"),
        )

        val emergencyValid =
          draft.emergencyContactPhone.isEmpty() ||
            RegistrationValidator.isValidPhone(draft.emergencyContactPhone)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = draft.emergencyContactName,
            onValueChange = { draft = draft.copy(emergencyContactName = it) },
            label = { Text(strings.emergencyContactNameLabel) },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("step2_emergency_name_input"),
          )
          OutlinedTextField(
            value = draft.emergencyContactPhone,
            onValueChange = { raw ->
              draft =
                draft.copy(
                  emergencyContactPhone = RegistrationValidator.filterDigits(raw, maxLength = 11),
                )
            },
            label = { Text(strings.emergencyContactPhoneLabel) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = !emergencyValid,
            supportingText = {
              Text(
                text =
                  if (!emergencyValid) strings.emergencyPhoneLengthError
                  else "${draft.emergencyContactPhone.length} / 10-11",
              )
            },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("step2_emergency_phone_input"),
          )
        }

        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          border =
            BorderStroke(
              1.dp,
              if (effectiveIsMinor && !draft.guardianConsentConfirmed) StatusExpiring
              else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
            ),
          modifier =
            Modifier.fillMaxWidth()
              .clip(MaterialTheme.shapes.medium)
              .clickable {
                draft = draft.copy(guardianConsentConfirmed = !draft.guardianConsentConfirmed)
              },
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Checkbox(
              checked = draft.guardianConsentConfirmed,
              onCheckedChange = { draft = draft.copy(guardianConsentConfirmed = it) },
              modifier = Modifier.testTag("step2_guardian_consent_checkbox"),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.minorConsentTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = strings.minorConsentSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // SECTION 4: 4. المعلومات الرياضية
      AccordionSectionCard(
        sectionNumber = 4,
        title = "4. ${strings.step3Title}",
        subtitle =
          listOfNotNull(
            state.courses.firstOrNull { it.id == draft.courseId }?.title?.get(state.language),
            state.groups.firstOrNull { it.groupId == draft.groupId }?.name?.get(state.language),
            draft.beltOrLevel.takeIf { it.isNotBlank() },
          ).joinToString(" • ").ifBlank { null },
        icon = Icons.Rounded.FitnessCenter,
        expanded = 3 in expandedSections,
        completed = section4Complete,
        onToggle = {
          expandedSections =
            if (3 in expandedSections) expandedSections - 3 else expandedSections + 3
        },
        headerTestTag = "member_section_header_3",
      ) {
        val selectedCourse = state.courses.firstOrNull { it.id == draft.courseId }
        val selectedGroup = linkedGroups.firstOrNull { it.groupId == draft.groupId }
        val selectedCoach = state.coaches.firstOrNull { it.coachId == draft.coachId }

        val levelSuggestions =
          if (isAr) listOf("مبتدئ", "الحزام الأصفر", "الحزام الأزرق", "الحزام البني", "متقدم")
          else listOf("Başlangıç", "Sarı Kuşak", "Mavi Kuşak", "Kahverengi Kuşak", "İleri")

        // Top Row: Level + Course + Group (clean compact dropdowns matching reference mockup)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          SimpleDropdownSelector(
            label = strings.levelLabel,
            selectedText = draft.beltOrLevel.ifBlank { levelSuggestions.first() },
            options = levelSuggestions.map { it to it },
            onSelect = { lvl -> draft = draft.copy(beltOrLevel = lvl) },
            modifier = Modifier.weight(1f),
            testTag = "step3_level_dropdown",
          )

          SimpleDropdownSelector(
            label = strings.studentCourseLabel,
            selectedText = selectedCourse?.title?.get(state.language) ?: "—",
            options = state.courses.map { it.id to it.title.get(state.language) },
            onSelect = { courseId ->
              val pickedCourse = state.courses.firstOrNull { it.id == courseId }
              val firstGroup = state.groups.firstOrNull { it.courseId == courseId }
              val updatedPrice =
                ((pickedCourse?.monthlyPrice ?: 0) * draft.subscriptionDuration.months).toString()
              draft =
                draft.copy(
                  courseId = courseId,
                  groupId = firstGroup?.groupId.orEmpty(),
                  coachId = pickedCourse?.course?.coachId ?: draft.coachId,
                  subscriptionPriceText = if (!isEdit) updatedPrice else draft.subscriptionPriceText,
                  paidAmountText = if (!isEdit) updatedPrice else draft.paidAmountText,
                )
            },
            modifier = Modifier.weight(1f),
            testTag = "step3_course_dropdown",
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          SimpleDropdownSelector(
            label = strings.groupLabel,
            selectedText =
              selectedGroup?.name?.get(state.language)
                ?: if (linkedGroups.isEmpty()) strings.noGroupsForCourseWarning else "—",
            options = linkedGroups.map { it.groupId to it.name.get(state.language) },
            onSelect = { groupId -> draft = draft.copy(groupId = groupId) },
            enabled = linkedGroups.isNotEmpty(),
            modifier = Modifier.weight(1f),
            testTag = "step3_group_dropdown",
          )

          SimpleDropdownSelector(
            label = strings.coachLabel,
            selectedText = selectedCoach?.name?.get(state.language) ?: "—",
            options = activeCoaches.map { it.coachId to it.name.get(state.language) },
            onSelect = { cId -> draft = draft.copy(coachId = cId) },
            modifier = Modifier.weight(1f),
            testTag = "step3_coach_dropdown",
          )
        }

        if (draft.courseId.isNotBlank() && linkedGroups.isEmpty()) {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = StatusAbsentContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = strings.noGroupsForCourseWarning,
              style = MaterialTheme.typography.bodySmall,
              color = StatusAbsent,
              modifier = Modifier.padding(10.dp),
            )
          }
        }

        // Training start date + custom athletic level input
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = draft.beltOrLevel,
            onValueChange = { draft = draft.copy(beltOrLevel = it) },
            label = { Text(strings.athleticLevelRequiredLabel) },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("step3_level_input"),
          )
          UnifiedDateField(
            valueIso = draft.trainingStartDateIso,
            onDateSelected = { draft = draft.copy(trainingStartDateIso = it) },
            label = strings.startDateShortLabel,
            language = state.language,
            strings = strings,
            testTag = "step3_start_date_input",
            modifier = Modifier.weight(1f),
          )
        }

        // Prior experience & athletic goals (shown in EDIT mode to keep ADD flow simple)
        if (isEdit) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = draft.priorSportsExperience,
              onValueChange = { draft = draft.copy(priorSportsExperience = it) },
              label = { Text(strings.priorExperienceLabel) },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = draft.athleticGoalsNotes,
              onValueChange = { draft = draft.copy(athleticGoalsNotes = it) },
              label = { Text(strings.athleticGoalsLabel) },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      // SECTION 5: 5. الحساب والأمان والموافقات القانونية
      AccordionSectionCard(
        sectionNumber = 5,
        title = "5. ${strings.sectionAccountSecurityLegalTitle}",
        subtitle =
          if (isEdit) {
            "${strings.internalStudentIdLabel}: ${draft.studentId}"
          } else {
            "${strings.step4Title} • ${strings.step5Title}"
          },
        icon = Icons.Rounded.VerifiedUser,
        expanded = 4 in expandedSections,
        completed = section5Complete,
        onToggle = {
          expandedSections =
            if (4 in expandedSections) expandedSections - 4 else expandedSections + 4
        },
        headerTestTag = "member_section_header_4",
      ) {
        if (isEdit) {
          // Immutable ID + Username info strip
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Text(
                text = "${strings.internalStudentIdLabel}: ${draft.studentId}",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Text(
                text = strings.historicalRecordsProtectedHint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
              )
            }
          }

          // Two-column layout matching reference mockup Section 5:
          // Password Reset field + Legal Terms checkbox
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
          ) {
            OutlinedTextField(
              value = editNewPassword,
              onValueChange = { editNewPassword = it },
              label = { Text(strings.optionalNewPasswordLabel) },
              placeholder = { Text(strings.newPasswordHint) },
              visualTransformation =
                if (editPasswordVisible) VisualTransformation.None
                else PasswordVisualTransformation(),
              trailingIcon = {
                IconButton(
                  onClick = { editPasswordVisible = !editPasswordVisible },
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(
                    imageVector =
                      if (editPasswordVisible) Icons.Rounded.VisibilityOff
                      else Icons.Rounded.Visibility,
                    contentDescription = strings.optionalNewPasswordLabel,
                  )
                }
              },
              isError =
                editNewPassword.isNotBlank() &&
                  !PasswordSecurity.isValidPassword(editNewPassword.trim()),
              supportingText = {
                if (
                  editNewPassword.isNotBlank() &&
                    !PasswordSecurity.isValidPassword(editNewPassword.trim())
                ) {
                  Text(strings.passwordFormatError, color = StatusAbsent)
                }
              },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("edit_student_new_password_input"),
            )

            Surface(
              shape = MaterialTheme.shapes.medium,
              color =
                if (termsAccepted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                else StatusAbsentContainer.copy(alpha = 0.5f),
              border =
                BorderStroke(
                  1.dp,
                  if (termsAccepted) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                  else StatusAbsent.copy(alpha = 0.5f),
                ),
              modifier =
                Modifier.weight(1f)
                  .clip(MaterialTheme.shapes.medium)
                  .clickable { termsAccepted = !termsAccepted },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Checkbox(
                  checked = termsAccepted,
                  onCheckedChange = { termsAccepted = it },
                  modifier = Modifier.testTag("member_terms_checkbox"),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = strings.termsAcceptanceTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = strings.termsAcceptanceLabel,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }

          if (initialItem?.accountUser != null) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = strings.mustChangePasswordLabel,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
              )
              Switch(
                checked = draft.mustChangePassword,
                onCheckedChange = { draft = draft.copy(mustChangePassword = it) },
              )
            }
          }
        } else {
          // ADD MODE: Masked Username Credentials (no plaintext password display/copy) + Subscription & Payment + Legal Terms
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "${strings.internalStudentIdLabel}: ${draft.studentId}",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("step4_student_id_text"),
              )
              com.example.ui.components.MaskedUsernameSecurityRow(
                username = draft.nationalId.trim(),
                label = strings.usernameNationalIdLabel,
                revealContentDescription = strings.revealUsernameAction,
                hideContentDescription = strings.hideUsernameAction,
                copyContentDescription = strings.copyUsernameAction,
                copiedNotice = strings.usernameCopiedNotice,
                passwordProtectedNotice = strings.credentialsPasswordProtectedNotice,
                testTagPrefix = "step4_username",
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = strings.mustChangePasswordLabel,
                  style = MaterialTheme.typography.bodySmall,
                  modifier = Modifier.weight(1f),
                )
                Switch(
                  checked = draft.mustChangePassword,
                  onCheckedChange = { draft = draft.copy(mustChangePassword = it) },
                  modifier = Modifier.testTag("step4_force_change_switch"),
                )
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

          // Subscription & Payment fields
          Text(
            text = strings.subscriptionDurationLabel,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
              SubscriptionDuration.ONE_MONTH to strings.duration1Month,
              SubscriptionDuration.THREE_MONTHS to strings.duration3Months,
              SubscriptionDuration.SIX_MONTHS to strings.duration6Months,
              SubscriptionDuration.TWELVE_MONTHS to strings.duration12Months,
            ).forEach { (duration, label) ->
              FilterChip(
                selected = draft.subscriptionDuration == duration,
                onClick = {
                  val coursePrice =
                    state.courses.firstOrNull { it.id == draft.courseId }?.monthlyPrice ?: 0
                  val newTotal = if (coursePrice > 0) (coursePrice * duration.months).toString() else draft.subscriptionPriceText
                  draft =
                    draft.copy(
                      subscriptionDuration = duration,
                      subscriptionPriceText = newTotal,
                      paidAmountText = newTotal,
                    )
                },
                label = { Text(label) },
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            UnifiedDateField(
              valueIso = draft.subscriptionStartDateIso,
              onDateSelected = { draft = draft.copy(subscriptionStartDateIso = it) },
              label = strings.subscriptionStartDateLabel,
              language = state.language,
              strings = strings,
              testTag = "step5_sub_start_input",
              modifier = Modifier.weight(1f),
            )
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
              modifier = Modifier.weight(0.9f),
            ) {
              Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Text(
                  text = strings.subscriptionEndDateLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = draft.calculatedEndDateIso ?: "—",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  fontFamily = FontFamily.Monospace,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.testTag("step5_sub_end_text"),
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = draft.subscriptionPriceText,
              onValueChange = { txt ->
                draft = draft.copy(subscriptionPriceText = txt.filter { it.isDigit() })
              },
              label = { Text(strings.subscriptionPriceLabel) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("step5_price_input"),
            )
            OutlinedTextField(
              value = draft.paidAmountText,
              onValueChange = { txt ->
                draft = draft.copy(paidAmountText = txt.filter { it.isDigit() })
              },
              label = { Text(strings.paidAmountLabel) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("step5_paid_input"),
            )
          }

          val remaining = draft.remainingAmountInt
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = if (remaining > 0) StatusExpiringContainer else StatusPresentContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = strings.remainingAmountLabel,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = formatMoney(remaining, draft.currencySymbol),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (remaining > 0) StatusExpiring else StatusPresent,
                modifier = Modifier.testTag("step5_remaining_text"),
              )
            }
          }

          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
              PaymentMethod.CASH to strings.paymentCash,
              PaymentMethod.BANK_TRANSFER to strings.paymentBankTransfer,
              PaymentMethod.CARD to strings.paymentCard,
            ).forEach { (method, label) ->
              FilterChip(
                selected = draft.paymentMethod == method,
                onClick = { draft = draft.copy(paymentMethod = method) },
                label = { Text(label) },
              )
            }
          }

          OutlinedTextField(
            value = draft.subscriptionNotes,
            onValueChange = { draft = draft.copy(subscriptionNotes = it) },
            label = { Text(strings.subscriptionNotesLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )

          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            border =
              BorderStroke(
                1.dp,
                if (termsAccepted) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.outline,
              ),
            modifier =
              Modifier.fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable { termsAccepted = !termsAccepted },
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Checkbox(
                checked = termsAccepted,
                onCheckedChange = { termsAccepted = it },
                modifier = Modifier.testTag("member_terms_checkbox"),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.termsAcceptanceTitle,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = strings.termsAcceptanceLabel,
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
    }

    // 4. Pinned Bottom Full-Width Dark Blue Save Button
    Surface(
      color = MaterialTheme.colorScheme.surface,
      shadowElevation = 8.dp,
      border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .windowInsetsPadding(safeInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .navigationBarsPadding()
            .imePadding()
            .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 16.dp),
      ) {
        Button(
          onClick = ::triggerSave,
          enabled = !isSubmitting,
          shape = MaterialTheme.shapes.medium,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
          modifier =
            Modifier.fillMaxWidth()
              .height(50.dp)
              .minimumInteractiveComponentSize()
              .testTag(if (isEdit) "edit_student_save_button" else "member_form_save_button"),
        ) {
          if (isSubmitting) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.savingLabel, fontWeight = FontWeight.Bold)
          } else {
            Icon(
              imageVector = Icons.Rounded.Save,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (isEdit) strings.saveAllChangesLabel else strings.saveRegistrationLabel,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AccordionSectionCard(
  sectionNumber: Int,
  title: String,
  subtitle: String?,
  icon: ImageVector,
  expanded: Boolean,
  completed: Boolean,
  onToggle: () -> Unit,
  headerTestTag: String,
  content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border =
      BorderStroke(
        1.dp,
        if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = if (expanded) 2.dp else 0.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (expanded) 0.55f else 0.38f),
        modifier =
          Modifier.fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onToggle)
            .testTag(headerTestTag),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier =
              Modifier.size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                  if (completed) StatusPresentContainer else MaterialTheme.colorScheme.surface,
                ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (completed) Icons.Rounded.CheckCircle else icon,
              contentDescription = null,
              tint = if (completed) StatusPresent else MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(19.dp),
            )
          }

          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (!expanded && !subtitle.isNullOrBlank()) {
              Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Icon(
            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = "$sectionNumber",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }

      AnimatedVisibility(visible = expanded) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          content = content,
        )
      }
    }
  }
}

@Composable
private fun SimpleDropdownSelector(
  label: String,
  selectedText: String,
  options: List<Pair<String, String>>,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  testTag: String = "",
) {
  var expanded by remember { mutableStateOf(false) }
  Box(modifier = modifier) {
    OutlinedTextField(
      value = selectedText,
      onValueChange = {},
      readOnly = true,
      enabled = enabled,
      label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
      trailingIcon = {
        Icon(imageVector = Icons.Rounded.ExpandMore, contentDescription = null)
      },
      singleLine = true,
      modifier =
        Modifier.fillMaxWidth()
          .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
    )
    Box(
      modifier =
        Modifier.matchParentSize()
          .clickable(enabled = enabled && options.isNotEmpty()) { expanded = true },
    )
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      options.forEach { (id, text) ->
        DropdownMenuItem(
          text = { Text(text) },
          onClick = {
            onSelect(id)
            expanded = false
          },
        )
      }
    }
  }
}

@Composable
private fun GenderDropdownField(
  gender: StudentGender,
  onSelect: (StudentGender) -> Unit,
  strings: AppStrings,
  modifier: Modifier = Modifier,
) {
  SimpleDropdownSelector(
    label = strings.genderLabel.removeSuffix(" *"),
    selectedText = if (gender == StudentGender.MALE) strings.genderMale else strings.genderFemale,
    options =
      listOf(
        StudentGender.MALE.name to strings.genderMale,
        StudentGender.FEMALE.name to strings.genderFemale,
      ),
    onSelect = { name -> onSelect(StudentGender.valueOf(name)) },
    modifier = modifier,
    testTag = "member_gender_dropdown",
  )
}

@Composable
private fun NationalitySelectorField(
  value: String,
  onValueChange: (String) -> Unit,
  strings: AppStrings,
  isAr: Boolean,
  modifier: Modifier = Modifier,
) {
  var expanded by remember { mutableStateOf(false) }
  val presets =
    if (isAr) {
      listOf("سوري - SYR", "تركي - TUR", "أردني - JOR", "مصري - EGY", "عراقي - IRQ")
    } else {
      listOf("Türkiye - TUR", "Suriye - SYR", "Ürdün - JOR", "Mısır - EGY", "Irak - IRQ")
    }
  Box(modifier = modifier) {
    OutlinedTextField(
      value = value,
      onValueChange = onValueChange,
      label = { Text(strings.nationalityLabel) },
      trailingIcon = {
        IconButton(onClick = { expanded = true }) {
          Icon(imageVector = Icons.Rounded.ExpandMore, contentDescription = null)
        }
      },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("step1_nationality_input"),
    )
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      presets.forEach { preset ->
        DropdownMenuItem(
          text = { Text(preset) },
          onClick = {
            onValueChange(preset)
            expanded = false
          },
        )
      }
    }
  }
}

@Composable
private fun GuardianRelationDropdownField(
  relation: GuardianRelation?,
  onSelect: (GuardianRelation) -> Unit,
  strings: AppStrings,
  modifier: Modifier = Modifier,
) {
  SimpleDropdownSelector(
    label = strings.guardianRelationLabel,
    selectedText = guardianRelationDisplay(relation, strings).ifBlank { "—" },
    options =
      listOf(
        GuardianRelation.FATHER.name to strings.relationFather,
        GuardianRelation.MOTHER.name to strings.relationMother,
        GuardianRelation.SIBLING.name to strings.relationSibling,
        GuardianRelation.RELATIVE.name to strings.relationRelative,
        GuardianRelation.LEGAL_GUARDIAN.name to strings.relationLegalGuardian,
      ),
    onSelect = { name -> onSelect(GuardianRelation.valueOf(name)) },
    modifier = modifier,
  )
}

private fun guardianRelationDisplay(relation: GuardianRelation?, strings: AppStrings): String =
  when (relation) {
    GuardianRelation.FATHER -> strings.relationFather
    GuardianRelation.MOTHER -> strings.relationMother
    GuardianRelation.SIBLING -> strings.relationSibling
    GuardianRelation.RELATIVE -> strings.relationRelative
    GuardianRelation.LEGAL_GUARDIAN -> strings.relationLegalGuardian
    null -> ""
  }

@Composable
fun IsoDatePickerModal(
  initialIso: String,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
  strings: AppStrings,
) {
  val uiLang = if (strings.languageCode == "AR") AppLanguage.AR else AppLanguage.TR
  UnifiedDatePickerDialog(
    initialDateIso = initialIso,
    language = uiLang,
    strings = strings,
    onDismiss = onDismiss,
    onConfirm = onConfirm,
  )
}

@Composable
fun StudentRegistrationSuccessDialog(
  result: StudentRegistrationResult,
  strings: AppStrings,
  onDismiss: () -> Unit,
) {
  val clipboardManager = LocalClipboardManager.current
  var copied by remember { mutableStateOf(false) }

  SafeFormDialog(
    onDismissRequest = onDismiss,
    title = strings.registrationSuccessTitle,
    icon = {
      Icon(
        imageVector = Icons.Rounded.CheckCircle,
        contentDescription = null,
        tint = StatusPresent,
        modifier = Modifier.size(30.dp),
      )
    },
    footer = {
      Button(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
        Text(strings.closeLabel)
      }
    },
  ) {
    Text(
      text = result.fullName,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = "${strings.internalStudentIdLabel}: ${result.studentId}",
      fontFamily = FontFamily.Monospace,
      style = MaterialTheme.typography.bodySmall,
    )
    Text(
      text = "${strings.usernameNationalIdLabel}: ${result.username}",
      fontWeight = FontWeight.SemiBold,
    )
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = MaterialTheme.colorScheme.primaryContainer,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(strings.temporaryPasswordLabel, style = MaterialTheme.typography.labelSmall)
          Text(
            text = result.temporaryPassword,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
          )
        }
        TextButton(
          onClick = {
            clipboardManager.setText(
              AnnotatedString("${result.username} | ${result.temporaryPassword}"),
            )
            copied = true
          },
        ) {
          Text(if (copied) strings.copiedNoticeLabel else strings.copyCredentialsLabel)
        }
      }
    }
    Text("${strings.paidLabel}: ${formatMoney(result.paidAmount, result.currencySymbol)}")
    Text("${strings.remainingLabel}: ${formatMoney(result.remainingAmount, result.currencySymbol)}")
    Text("${strings.subscriptionEndDateLabel}: ${result.subscriptionEndDateIso}")
  }
}

fun mapRepositoryErrorToText(
  err: RegistrationValidationError,
  language: AppLanguage,
  strings: AppStrings,
): String {
  val isAr = language == AppLanguage.AR
  return when (err) {
    RegistrationValidationError.InvalidNationalId -> strings.nationalIdExact11Error
    RegistrationValidationError.DuplicateNationalId -> strings.nationalIdDuplicateError
    RegistrationValidationError.MissingPrimaryPhone -> strings.phoneLengthError
    RegistrationValidationError.InvalidSecondaryPhone -> strings.secondaryPhoneLengthError
    RegistrationValidationError.InvalidGuardianPhone -> strings.guardianPhoneLengthError
    RegistrationValidationError.InvalidEmergencyPhone -> strings.emergencyPhoneLengthError
    RegistrationValidationError.InvalidTemporaryPassword,
    RegistrationValidationError.InvalidNewPassword -> strings.passwordFormatError
    RegistrationValidationError.InvalidGroupForCourse ->
      if (isAr) "المجموعة المختارة لا تنتمي للكورس المحدد" else "Seçilen grup bu kursa ait değil"
    RegistrationValidationError.InvalidBirthDate ->
      if (isAr) "تاريخ الميلاد غير صالح" else "Geçersiz doğum tarihi"
    RegistrationValidationError.InvalidEmail ->
      if (isAr) "صيغة البريد الإلكتروني غير صحيحة" else "Geçersiz e-posta adresi"
    RegistrationValidationError.InvalidPaidAmount ->
      if (isAr) "المبلغ المدفوع غير صالح" else "Geçersiz ödenen tutar"
    RegistrationValidationError.InvalidSubscriptionPrice ->
      if (isAr) "قيمة الاشتراك يجب أن تكون أكبر من 0" else "Üyelik tutarı 0'dan büyük olmalı"
    RegistrationValidationError.MissingMinorConsent ->
      if (isAr) "موافقة ولي الأمر مطلوبة للقاصرين" else "18 yaş altı için veli onayı zorunludur"
    RegistrationValidationError.MissingMinorGuardianInfo ->
      if (isAr) "بيانات ولي الأمر مطلوبة للقاصرين" else "18 yaş altı için veli bilgileri zorunludur"
    else -> strings.validationCheckError
  }
}
