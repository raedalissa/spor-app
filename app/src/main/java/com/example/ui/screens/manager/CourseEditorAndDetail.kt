package com.example.ui.screens.manager

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AppPreferencesRepository
import kotlinx.coroutines.launch
import com.example.localization.AppStrings
import com.example.model.AcademyWeekdayOrder
import com.example.model.AgeCategoryStatus
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.Coach
import com.example.model.CoachAccountStatus
import com.example.model.Course
import com.example.model.CourseDiscipline
import com.example.model.CourseListItem
import com.example.model.CourseStatus
import com.example.model.SpecializationStatus
import com.example.model.TimeDisplayFormat
import com.example.model.TimeFormatUtils
import com.example.model.WeeklyScheduleSlot
import com.example.model.WeeklyScheduleSlotDraft
import com.example.ui.components.CoachAvatarBadge
import com.example.ui.components.CourseBannerImage
import com.example.ui.components.SafeFormDialog
import com.example.ui.components.UnifiedDateField
import com.example.ui.components.isValidIsoDateRange
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentContainer
import com.example.ui.theme.StatusExpiring
import com.example.ui.theme.StatusExpiringContainer
import com.example.ui.viewmodel.AcademyUiState

data class FullCourseFormSubmission(
  val existingCourseId: String?,
  val title: BilingualText,
  val discipline: CourseDiscipline,
  val coachId: String?,
  val level: BilingualText,
  val scheduleSummary: BilingualText,
  val capacity: Int,
  val monthlyPrice: Int,
  val description: BilingualText,
  val imageUri: String?,
  val durationMonths: Int,
  val ageGroup: BilingualText,
  val status: CourseStatus,
  val isPublishedForEnrollment: Boolean,
  val allowWaitlist: Boolean,
  val reasonForCoachChange: String,
  val specializationId: String? = null,
  val inlineSpecializationName: String? = null,
  val ageCategoryId: String? = null,
  val inlineAgeCategoryName: String? = null,
  val startDateIso: String = "",
  val endDateIso: String = "",
  val weeklySlotDrafts: List<WeeklyScheduleSlotDraft>? = null,
  val requireQualifiedCoach: Boolean = false,
  val clearImage: Boolean = false,
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FullCourseEditorDialog(
  existingCourse: CourseListItem?,
  state: AcademyUiState,
  strings: AppStrings,
  externalError: String?,
  onDismiss: () -> Unit,
  onSubmit: (FullCourseFormSubmission) -> Unit,
) {
  val initial: Course? = existingCourse?.course
  val initialKey = initial?.courseId
  val context = LocalContext.current
  val formScope = rememberCoroutineScope()
  var titleAr by remember(initialKey) { mutableStateOf(initial?.title?.ar.orEmpty()) }
  var titleTr by remember(initialKey) { mutableStateOf(initial?.title?.tr.orEmpty()) }
  var descriptionAr by remember(initialKey) { mutableStateOf(initial?.description?.ar.orEmpty()) }
  var discipline by remember(initialKey) { mutableStateOf(initial?.discipline ?: CourseDiscipline.KICKBOXING) }
  var selectedSpecId by remember(initialKey, state.specializations) {
    mutableStateOf(
      initial?.specializationId?.takeIf { it.isNotBlank() }
        ?: state.specializations.firstOrNull {
          it.status == SpecializationStatus.ACTIVE &&
            it.legacyDiscipline == (initial?.discipline ?: CourseDiscipline.KICKBOXING)
        }?.specializationId,
    )
  }
  var inlineSpecInput by remember { mutableStateOf("") }
  var confirmedInlineSpec by remember(initialKey) { mutableStateOf("") }

  var selectedAgeCategoryId by remember(initialKey, state.ageCategories) {
    mutableStateOf(
      initial?.ageCategoryId?.takeIf { it.isNotBlank() }
        ?: state.ageCategories.firstOrNull { it.status == AgeCategoryStatus.ACTIVE }?.ageCategoryId,
    )
  }
  var inlineAgeInput by remember { mutableStateOf("") }
  var confirmedInlineAge by remember(initialKey) { mutableStateOf("") }

  var selectedCoachId by remember(initialKey) { mutableStateOf(initial?.coachId?.takeIf { it.isNotBlank() }) }
  var showAllActiveFallback by remember(initialKey) { mutableStateOf(false) }

  var levelText by remember(initialKey) { mutableStateOf(initial?.level?.get(state.language) ?: "جميع المستويات") }
  var ageGroupText by remember(initialKey) { mutableStateOf(initial?.ageGroup?.get(state.language) ?: "جميع الأعمار") }
  var scheduleText by remember(initialKey) { mutableStateOf(initial?.scheduleSummary?.get(state.language) ?: "السبت • الإثنين | 18:00") }
  var startDateIso by remember(initialKey) { mutableStateOf(initial?.startDateIso.orEmpty()) }
  var endDateIso by remember(initialKey) { mutableStateOf(initial?.endDateIso.orEmpty()) }
  val isDateRangeValid = isValidIsoDateRange(startDateIso, endDateIso)

  var capacityText by remember(initialKey) { mutableStateOf((initial?.capacity ?: 20).toString()) }
  var priceText by remember(initialKey) { mutableStateOf((initial?.monthlyPrice ?: 2000).toString()) }
  var durationText by remember(initialKey) { mutableStateOf((initial?.durationMonths ?: 1).toString()) }
  var imageUri by remember(initialKey) { mutableStateOf(initial?.imageUri) }
  var imageRemoved by remember(initialKey) { mutableStateOf(false) }
  var status by remember(initialKey) { mutableStateOf(initial?.status ?: CourseStatus.ACTIVE) }
  var isPublished by remember(initialKey) { mutableStateOf(initial?.isPublishedForEnrollment ?: true) }
  var allowWaitlist by remember(initialKey) { mutableStateOf(initial?.allowWaitlist ?: true) }
  var coachChangeReason by remember { mutableStateOf("") }
  var showCoachMenu by remember { mutableStateOf(false) }
  var localError by remember { mutableStateOf<String?>(null) }

  val initialCourseSlots =
    remember(initial, state.weeklyScheduleSlots) {
      if (initial == null) emptyList()
      else {
        state.weeklyScheduleSlots
          .filter { it.courseId == initial.courseId && it.isActive }
          .sortedWith(compareBy({ AcademyWeekdayOrder.sortRank(it.dayIndex) }, { it.startMinuteOfDay }))
          .map {
            WeeklyScheduleSlotDraft(
              existingSlotId = it.slotId,
              groupId = it.groupId,
              dayIndex = it.dayIndex,
              startMinuteOfDay = it.startMinuteOfDay,
              endMinuteOfDay = it.endMinuteOfDay,
              hall = it.hall,
            )
          }
      }
    }
  var slotDrafts by remember(initialCourseSlots) { mutableStateOf(initialCourseSlots) }
  var slotsTouched by remember(initial) { mutableStateOf(false) }
  var editingSlotIndex by remember { mutableStateOf<Int?>(null) }
  var showSlotDialog by remember { mutableStateOf(false) }
  var pendingDeleteSlotIndex by remember { mutableStateOf<Int?>(null) }

  val visibleSpecializations =
    remember(state.specializations, initial) {
      state.specializations.filter {
        it.status == SpecializationStatus.ACTIVE || it.specializationId == initial?.specializationId
      }
    }
  val visibleAgeCategories =
    remember(state.ageCategories, initial) {
      state.ageCategories.filter {
        it.status == AgeCategoryStatus.ACTIVE || it.ageCategoryId == initial?.ageCategoryId
      }
    }

  val activeCoaches: List<Coach> =
    remember(state.coaches) { state.coaches.filter { it.status == CoachAccountStatus.ACTIVE } }
  val activeInlineSpec = confirmedInlineSpec.ifBlank { inlineSpecInput.trim() }
  val qualifiedActiveCoaches: List<Coach> =
    remember(activeCoaches, state.coachSpecializationLinks, selectedSpecId, activeInlineSpec) {
      val specId = selectedSpecId
      if (specId.isNullOrBlank() || activeInlineSpec.isNotBlank()) {
        activeCoaches
      } else {
        activeCoaches.filter { coach ->
          coach.specializationIds.contains(specId) ||
            state.coachSpecializationLinks.any {
              it.coachId == coach.coachId && it.specializationId == specId
            }
        }
      }
    }
  val displayedCoaches: List<Coach> =
    remember(activeCoaches, qualifiedActiveCoaches, showAllActiveFallback, selectedSpecId, activeInlineSpec) {
      if (selectedSpecId.isNullOrBlank() || activeInlineSpec.isNotBlank() || showAllActiveFallback || qualifiedActiveCoaches.isEmpty()) {
        activeCoaches
      } else {
        qualifiedActiveCoaches
      }
    }
  val selectedCoach: Coach? =
    selectedCoachId?.let { cid -> state.coaches.firstOrNull { it.coachId == cid } }
  val coachWasChanged = initial != null && (selectedCoachId ?: "") != initial.coachId

  val imageLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
      onResult = { uri ->
        if (uri != null) {
          formScope.launch {
            val savedPath =
              AppPreferencesRepository.persistCourseImageToInternalStorage(
                context = context,
                uriString = uri.toString(),
                courseIdHint = initial?.courseId ?: titleAr.ifBlank { titleTr }.ifBlank { "course" },
                centerId = state.activeCenterId,
              )
            if (!savedPath.isNullOrBlank()) {
              imageUri = savedPath
              imageRemoved = false
            }
          }
        }
      },
    )

  SafeFormDialog(
    onDismissRequest = onDismiss,
    title = if (initial == null) strings.addCourseTitle else strings.editCourseTitle,
    maxWidth = 620.dp,
    footer = {
      TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
        Text(strings.cancelLabel)
      }
      Button(
        onClick = {
          localError = null
          val cap = capacityText.toIntOrNull() ?: 0
          val price = priceText.toIntOrNull() ?: -1
          val dur = durationText.toIntOrNull() ?: 0
          val finalInlineSpec = confirmedInlineSpec.ifBlank { inlineSpecInput.trim() }.ifBlank { null }
          val finalInlineAge = confirmedInlineAge.ifBlank { inlineAgeInput.trim() }.ifBlank { null }
          val resolvedAgeGroupText =
            finalInlineAge
              ?: visibleAgeCategories.firstOrNull { it.ageCategoryId == selectedAgeCategoryId }?.name?.get(state.language)
              ?: ageGroupText.trim().ifBlank { "جميع الأعمار" }
          val isoRegex = Regex("""^\d{4}-\d{2}-\d{2}$""")
          when {
            titleAr.isBlank() && titleTr.isBlank() -> localError = strings.requiredFieldHint
            cap <= 0 -> localError = strings.errorInvalidAmount
            price < 0 -> localError = strings.errorInvalidAmount
            dur <= 0 -> localError = strings.errorInvalidAmount
            !isDateRangeValid ->
              localError = strings.dateRangeInvalidError
            startDateIso.isNotBlank() && !isoRegex.matches(startDateIso.trim()) ->
              localError = strings.errorInvalidDateRange
            endDateIso.isNotBlank() && !isoRegex.matches(endDateIso.trim()) ->
              localError = strings.errorInvalidDateRange
            startDateIso.isNotBlank() && endDateIso.isNotBlank() && endDateIso.trim() < startDateIso.trim() ->
              localError = strings.dateRangeInvalidError
            else -> {
              val resolvedAr = titleAr.trim().ifBlank { titleTr.trim() }
              val resolvedTr = titleTr.trim().ifBlank { resolvedAr }
              val shouldEnforceQual =
                !selectedSpecId.isNullOrBlank() &&
                  finalInlineSpec == null &&
                  !showAllActiveFallback &&
                  qualifiedActiveCoaches.isNotEmpty()
              val slotSummaryText =
                if (slotDrafts.isNotEmpty()) {
                  slotDrafts
                    .sortedWith(compareBy({ AcademyWeekdayOrder.sortRank(it.dayIndex) }, { it.startMinuteOfDay }))
                    .joinToString(" • ") { s ->
                      val dayLbl = strings.weekdaysShort.getOrNull(s.dayIndex).orEmpty()
                      "$dayLbl ${TimeFormatUtils.formatRange24(s.startMinuteOfDay, s.endMinuteOfDay)}"
                    }
                } else {
                  scheduleText.trim().ifBlank { "18:00 - 19:00" }
                }
              onSubmit(
                FullCourseFormSubmission(
                  existingCourseId = initial?.courseId,
                  title = BilingualText(resolvedAr, resolvedTr),
                  discipline = discipline,
                  coachId = selectedCoachId,
                  level = BilingualText(levelText.trim().ifBlank { "جميع المستويات" }, levelText.trim().ifBlank { "Tüm Seviyeler" }),
                  scheduleSummary = BilingualText(slotSummaryText, slotSummaryText),
                  capacity = cap,
                  monthlyPrice = price,
                  description = BilingualText(descriptionAr.trim(), descriptionAr.trim()),
                  imageUri =
                    if (imageRemoved) null
                    else imageUri?.takeIf { it.isNotBlank() } ?: initial?.imageUri,
                  durationMonths = dur,
                  ageGroup = BilingualText(resolvedAgeGroupText, resolvedAgeGroupText),
                  status = status,
                  isPublishedForEnrollment = isPublished,
                  allowWaitlist = allowWaitlist,
                  reasonForCoachChange = coachChangeReason.trim(),
                  specializationId = if (finalInlineSpec != null) null else selectedSpecId,
                  inlineSpecializationName = finalInlineSpec,
                  ageCategoryId = if (finalInlineAge != null) null else selectedAgeCategoryId,
                  inlineAgeCategoryName = finalInlineAge,
                  startDateIso = startDateIso.trim(),
                  endDateIso = endDateIso.trim(),
                  weeklySlotDrafts = if (slotsTouched || slotDrafts.isNotEmpty()) slotDrafts else null,
                  requireQualifiedCoach = shouldEnforceQual,
                  clearImage = imageRemoved,
                ),
              )
            }
          }
        },
        enabled = isDateRangeValid,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("course_form_submit_btn"),
      ) {
        Text(strings.saveLabel)
      }
    },
  ) {
    val shownError = localError ?: externalError
    if (shownError != null) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = StatusAbsentContainer,
        border = BorderStroke(1.dp, StatusAbsent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().testTag("course_form_error"),
      ) {
        Row(
          modifier = Modifier.padding(10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StatusAbsent)
          Text(text = shownError, style = MaterialTheme.typography.bodySmall, color = StatusAbsent)
        }
      }
    }

    CourseBannerImage(
      imageUri = imageUri,
      discipline = discipline,
      contentDescription = titleAr,
      height = 110.dp,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(
        onClick = {
          imageLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        modifier = Modifier.testTag("pick_course_image_btn"),
      ) {
        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(strings.pickCourseImage)
      }
      if (!imageUri.isNullOrBlank()) {
        TextButton(
          onClick = {
            imageUri = null
            imageRemoved = true
          },
          modifier = Modifier.testTag("remove_course_image_btn"),
        ) { Text(strings.removePhotoLabel) }
      }
    }

    OutlinedTextField(
      value = titleAr,
      onValueChange = { titleAr = it },
      label = { Text("${strings.coursesTitle} (AR) *") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("course_title_ar_input"),
    )
    OutlinedTextField(
      value = titleTr,
      onValueChange = { titleTr = it },
      label = { Text("${strings.coursesTitle} (TR)") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("course_title_tr_input"),
    )
    OutlinedTextField(
      value = descriptionAr,
      onValueChange = { descriptionAr = it },
      label = { Text(strings.courseDescriptionLabel) },
      maxLines = 3,
      modifier = Modifier.fillMaxWidth().testTag("course_desc_input"),
    )

    // Dynamic Sports Specialization Section + Inline Create
    Text(
      text = strings.specializationsTitle,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
    )
    if (visibleSpecializations.isNotEmpty() || confirmedInlineSpec.isNotBlank()) {
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        visibleSpecializations.forEach { spec ->
          val archived = spec.status == SpecializationStatus.ARCHIVED
          FilterChip(
            selected = confirmedInlineSpec.isBlank() && selectedSpecId == spec.specializationId,
            onClick = {
              if (!archived) {
                confirmedInlineSpec = ""
                selectedSpecId = spec.specializationId
                if (spec.legacyDiscipline != null) discipline = spec.legacyDiscipline
              }
            },
            label = {
              Text(
                if (archived) "${spec.name.get(state.language)} (${strings.specializationArchivedLabel})"
                else spec.name.get(state.language),
              )
            },
            modifier = Modifier.testTag("course_spec_chip_${spec.specializationId}"),
          )
        }
        if (confirmedInlineSpec.isNotBlank()) {
          FilterChip(
            selected = true,
            onClick = { confirmedInlineSpec = "" },
            label = { Text(confirmedInlineSpec) },
          )
        }
      }
    } else {
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(
          CourseDiscipline.KICKBOXING to strings.disciplineKickboxing,
          CourseDiscipline.BOXING to strings.disciplineBoxing,
          CourseDiscipline.KIDS to strings.disciplineKids,
          CourseDiscipline.CONDITIONING to strings.disciplineConditioning,
        ).forEach { (disc, label) ->
          FilterChip(
            selected = discipline == disc,
            onClick = { discipline = disc },
            label = { Text(label) },
          )
        }
      }
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = inlineSpecInput,
        onValueChange = { inlineSpecInput = it },
        label = { Text(strings.addSpecializationHint) },
        singleLine = true,
        modifier = Modifier.weight(1f).testTag("course_inline_spec_input"),
      )
      OutlinedButton(
        onClick = {
          val trimmed = inlineSpecInput.trim()
          if (trimmed.isNotEmpty()) {
            confirmedInlineSpec = trimmed
            selectedSpecId = null
            inlineSpecInput = ""
          }
        },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("course_inline_spec_add_btn"),
      ) {
        Text(strings.addSpecializationInlineAction)
      }
    }

    // Active & Qualified Coach Picker (with flexible all-active fallback)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text(
        text =
          if (!selectedSpecId.isNullOrBlank() && activeInlineSpec.isBlank() && qualifiedActiveCoaches.isNotEmpty() && !showAllActiveFallback) {
            "${strings.responsibleCoachTitle} (${strings.qualifiedCoachesLabel})"
          } else {
            strings.responsibleCoachTitle
          },
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
      )
      if (!selectedSpecId.isNullOrBlank() && activeInlineSpec.isBlank() && qualifiedActiveCoaches.isEmpty()) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = StatusExpiringContainer.copy(alpha = 0.6f),
          border = BorderStroke(1.dp, StatusExpiring.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = strings.noQualifiedCoachesNotice,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(10.dp),
          )
        }
      } else if (!selectedSpecId.isNullOrBlank() && activeInlineSpec.isBlank() && qualifiedActiveCoaches.size < activeCoaches.size) {
        FilterChip(
          selected = showAllActiveFallback,
          onClick = { showAllActiveFallback = !showAllActiveFallback },
          label = { Text(strings.showAllActiveCoachesOption) },
          modifier = Modifier.testTag("course_show_all_coaches_toggle"),
        )
      }
      OutlinedButton(
        onClick = { showCoachMenu = true },
        modifier = Modifier.fillMaxWidth().testTag("course_coach_picker_btn"),
      ) {
        CoachAvatarBadge(coach = selectedCoach, size = 28.dp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = selectedCoach?.name?.get(state.language) ?: strings.noCoachAssignedLabel,
          modifier = Modifier.weight(1f),
        )
        Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
      }
      DropdownMenu(expanded = showCoachMenu, onDismissRequest = { showCoachMenu = false }) {
        DropdownMenuItem(
          text = { Text(strings.noCoachAssignedLabel) },
          onClick = {
            selectedCoachId = null
            showCoachMenu = false
          },
        )
        displayedCoaches.forEach { coach ->
          DropdownMenuItem(
            text = {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                CoachAvatarBadge(coach = coach, size = 26.dp)
                Text(coach.name.get(state.language))
              }
            },
            onClick = {
              selectedCoachId = coach.coachId
              showCoachMenu = false
            },
          )
        }
      }
      if (coachWasChanged) {
        OutlinedTextField(
          value = coachChangeReason,
          onValueChange = { coachChangeReason = it },
          label = { Text(strings.reasonOrNotesLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("course_coach_change_reason"),
        )
      }
    }

    // Independent Age Categories + Inline Create
    Text(
      text = strings.ageCategoriesTitle,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
    )
    if (visibleAgeCategories.isNotEmpty() || confirmedInlineAge.isNotBlank()) {
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        visibleAgeCategories.forEach { cat ->
          val archived = cat.status == AgeCategoryStatus.ARCHIVED
          FilterChip(
            selected = confirmedInlineAge.isBlank() && selectedAgeCategoryId == cat.ageCategoryId,
            onClick = {
              if (!archived) {
                confirmedInlineAge = ""
                selectedAgeCategoryId = cat.ageCategoryId
                ageGroupText = cat.name.get(state.language)
              }
            },
            label = {
              Text(
                if (archived) "${cat.name.get(state.language)} (${strings.specializationArchivedLabel})"
                else cat.name.get(state.language),
              )
            },
            modifier = Modifier.testTag("course_age_chip_${cat.ageCategoryId}"),
          )
        }
        if (confirmedInlineAge.isNotBlank()) {
          FilterChip(
            selected = true,
            onClick = { confirmedInlineAge = "" },
            label = { Text(confirmedInlineAge) },
          )
        }
      }
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = inlineAgeInput,
        onValueChange = { inlineAgeInput = it },
        label = { Text(strings.addAgeCategoryHint) },
        singleLine = true,
        modifier = Modifier.weight(1f).testTag("course_inline_age_input"),
      )
      OutlinedButton(
        onClick = {
          val trimmed = inlineAgeInput.trim()
          if (trimmed.isNotEmpty()) {
            confirmedInlineAge = trimmed
            selectedAgeCategoryId = null
            ageGroupText = trimmed
            inlineAgeInput = ""
          }
        },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("course_inline_age_add_btn"),
      ) {
        Text(strings.addAgeCategoryInlineAction)
      }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = priceText,
        onValueChange = { priceText = it.filter { c -> c.isDigit() } },
        label = { Text(strings.courseMonthlyPriceLabel) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.weight(1f).testTag("course_price_input"),
      )
      OutlinedTextField(
        value = capacityText,
        onValueChange = { capacityText = it.filter { c -> c.isDigit() } },
        label = { Text(strings.courseCapacityLabel) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.weight(1f).testTag("course_capacity_input"),
      )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = durationText,
        onValueChange = { durationText = it.filter { c -> c.isDigit() } },
        label = { Text(strings.courseDurationMonthsLabel) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.weight(1f),
      )
      OutlinedTextField(
        value = levelText,
        onValueChange = { levelText = it },
        label = { Text(strings.levelLabel) },
        singleLine = true,
        modifier = Modifier.weight(1f),
      )
    }

    UnifiedDateField(
      valueIso = startDateIso,
      onDateSelected = { startDateIso = it },
      label = strings.courseStartDateLabel,
      language = state.language,
      strings = strings,
      clearable = true,
      onClear = { startDateIso = "" },
      testTag = "course_start_date_input",
      modifier = Modifier.fillMaxWidth(),
    )
    UnifiedDateField(
      valueIso = endDateIso,
      onDateSelected = { endDateIso = it },
      label = strings.courseEndDateLabel,
      language = state.language,
      strings = strings,
      clearable = true,
      onClear = { endDateIso = "" },
      isError = !isDateRangeValid,
      supportingText = if (!isDateRangeValid) strings.dateRangeInvalidError else null,
      testTag = "course_end_date_input",
      modifier = Modifier.fillMaxWidth(),
    )

    // Weekly Schedule Builder ("إضافة وقت") ordered Saturday -> Friday
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.weeklySlotsTitle,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
          )
          OutlinedButton(
            onClick = {
              editingSlotIndex = null
              showSlotDialog = true
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("course_add_time_slot_btn"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(strings.addTimeSlotAction)
          }
        }
        if (slotDrafts.isEmpty()) {
          Text(
            text = strings.noWeeklySlotsYet,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = scheduleText,
            onValueChange = { scheduleText = it },
            label = { Text(strings.scheduleTitle) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        } else {
          val sortedIndexed =
            slotDrafts.withIndex()
              .sortedWith(compareBy({ AcademyWeekdayOrder.sortRank(it.value.dayIndex) }, { it.value.startMinuteOfDay }))
          sortedIndexed.forEach { (origIdx, draft) ->
            val dayLbl = strings.weekdaysShort.getOrNull(draft.dayIndex).orEmpty()
            val formattedRange =
              TimeFormatUtils.formatTimeRange(
                startMinuteOfDay = draft.startMinuteOfDay,
                endMinuteOfDay = draft.endMinuteOfDay,
                format = state.timeDisplayFormat,
                language = state.language,
              )
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
              modifier = Modifier.fillMaxWidth().testTag("course_slot_row_$origIdx"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "$dayLbl • $formattedRange",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = draft.hall.get(state.language),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Row {
                  IconButton(
                    onClick = {
                      editingSlotIndex = origIdx
                      showSlotDialog = true
                    },
                    modifier = Modifier.testTag("course_slot_edit_$origIdx"),
                  ) {
                    Icon(Icons.Rounded.Edit, contentDescription = strings.editTimeSlotTitle)
                  }
                  IconButton(
                    onClick = { pendingDeleteSlotIndex = origIdx },
                    modifier = Modifier.testTag("course_slot_delete_$origIdx"),
                  ) {
                    Icon(
                      Icons.Rounded.DeleteOutline,
                      contentDescription = strings.deleteTimeSlotTitle,
                      tint = MaterialTheme.colorScheme.error,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf(
        CourseStatus.ACTIVE to strings.courseStatusActive,
        CourseStatus.PAUSED to strings.courseStatusPaused,
        CourseStatus.ARCHIVED to strings.courseStatusArchived,
      ).forEach { (st, lbl) ->
        FilterChip(
          selected = status == st,
          onClick = { status = st },
          label = { Text(lbl) },
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(strings.coursePublishForEnrollmentLabel, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
      Switch(checked = isPublished, onCheckedChange = { isPublished = it })
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(strings.courseAllowWaitlistLabel, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
      Switch(checked = allowWaitlist, onCheckedChange = { allowWaitlist = it })
    }
  }

  if (showSlotDialog) {
    val existingDraft = editingSlotIndex?.let { slotDrafts.getOrNull(it) }
    WeeklySlotBuilderDialog(
      initialDraft = existingDraft,
      existingCourseId = initial?.courseId,
      coachId = selectedCoachId,
      otherCourseDrafts = slotDrafts.filterIndexed { idx, _ -> idx != editingSlotIndex },
      existingCenterSlots = state.weeklyScheduleSlots,
      timeDisplayFormat = state.timeDisplayFormat,
      language = state.language,
      strings = strings,
      onDismiss = {
        showSlotDialog = false
        editingSlotIndex = null
      },
      onConfirm = { newDraft ->
        slotsTouched = true
        slotDrafts =
          if (editingSlotIndex != null) {
            slotDrafts.toMutableList().apply { set(editingSlotIndex!!, newDraft) }
          } else {
            slotDrafts + newDraft
          }
        showSlotDialog = false
        editingSlotIndex = null
      },
    )
  }

  pendingDeleteSlotIndex?.let { idxToDelete ->
    AlertDialog(
      onDismissRequest = { pendingDeleteSlotIndex = null },
      title = { Text(strings.deleteTimeSlotTitle, fontWeight = FontWeight.Bold) },
      text = { Text(strings.deleteTimeSlotConfirm) },
      confirmButton = {
        Button(
          onClick = {
            slotsTouched = true
            slotDrafts = slotDrafts.filterIndexed { i, _ -> i != idxToDelete }
            pendingDeleteSlotIndex = null
          },
          modifier = Modifier.testTag("confirm_delete_slot_btn"),
        ) {
          Text(strings.deleteCoachAction)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteSlotIndex = null }) { Text(strings.cancelLabel) }
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun WeeklySlotBuilderDialog(
  initialDraft: WeeklyScheduleSlotDraft?,
  existingCourseId: String?,
  coachId: String?,
  otherCourseDrafts: List<WeeklyScheduleSlotDraft>,
  existingCenterSlots: List<WeeklyScheduleSlot>,
  timeDisplayFormat: TimeDisplayFormat,
  language: AppLanguage,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onConfirm: (WeeklyScheduleSlotDraft) -> Unit,
) {
  var dayIndex by remember(initialDraft) { mutableIntStateOf(initialDraft?.dayIndex ?: AcademyWeekdayOrder.SAT_TO_FRI_DAY_INDICES.first()) }
  var startMinute by remember(initialDraft) { mutableIntStateOf(initialDraft?.startMinuteOfDay ?: (18 * 60)) }
  var endMinute by remember(initialDraft) { mutableIntStateOf(initialDraft?.endMinuteOfDay ?: (19 * 60)) }
  var hallText by remember(initialDraft) { mutableStateOf(initialDraft?.hall?.get(language) ?: "القاعة الرئيسية") }
  var pickingStart by remember { mutableStateOf(false) }
  var pickingEnd by remember { mutableStateOf(false) }
  var conflictError by remember { mutableStateOf<String?>(null) }

  val is24Hour = timeDisplayFormat == TimeDisplayFormat.HOUR_24

  SafeFormDialog(
    onDismissRequest = onDismiss,
    title = if (initialDraft == null) strings.addTimeSlotAction else strings.editTimeSlotTitle,
    maxWidth = 480.dp,
    footer = {
      TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
      Button(
        onClick = {
          conflictError = null
          if (endMinute <= startMinute) {
            conflictError = strings.scheduleErrorMessage(com.example.model.ScheduleErrorCode.INVALID_TIME_RANGE)
            return@Button
          }
          val draftOverlap =
            otherCourseDrafts.any { other ->
              other.dayIndex == dayIndex &&
                TimeFormatUtils.hasTimeOverlap(startMinute, endMinute, other.startMinuteOfDay, other.endMinuteOfDay)
            }
          val coachOverlap =
            !coachId.isNullOrBlank() &&
              existingCenterSlots.any { slot ->
                slot.isActive &&
                  slot.coachId == coachId &&
                  slot.dayIndex == dayIndex &&
                  slot.slotId != initialDraft?.existingSlotId &&
                  (existingCourseId == null || slot.courseId != existingCourseId) &&
                  TimeFormatUtils.hasTimeOverlap(startMinute, endMinute, slot.startMinuteOfDay, slot.endMinuteOfDay)
              }
          if (draftOverlap) {
            conflictError = strings.scheduleErrorMessage(com.example.model.ScheduleErrorCode.GROUP_TIME_CONFLICT)
            return@Button
          }
          if (coachOverlap) {
            conflictError = strings.scheduleErrorMessage(com.example.model.ScheduleErrorCode.COACH_TIME_CONFLICT)
            return@Button
          }
          val hallClean = hallText.trim().ifBlank { "القاعة الرئيسية" }
          onConfirm(
            WeeklyScheduleSlotDraft(
              existingSlotId = initialDraft?.existingSlotId,
              groupId = initialDraft?.groupId,
              dayIndex = dayIndex,
              startMinuteOfDay = startMinute,
              endMinuteOfDay = endMinute,
              hall = BilingualText(hallClean, hallClean),
            ),
          )
        },
        modifier = Modifier.testTag("slot_builder_confirm_btn"),
      ) {
        Text(strings.saveLabel)
      }
    },
  ) {
    if (conflictError != null) {
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = StatusAbsentContainer,
        modifier = Modifier.fillMaxWidth().testTag("slot_builder_error"),
      ) {
        Text(
          text = conflictError.orEmpty(),
          style = MaterialTheme.typography.bodySmall,
          color = StatusAbsent,
          modifier = Modifier.padding(10.dp),
        )
      }
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      AcademyWeekdayOrder.SAT_TO_FRI_DAY_INDICES.forEach { dIdx ->
        FilterChip(
          selected = dayIndex == dIdx,
          onClick = { dayIndex = dIdx },
          label = { Text(strings.weekdaysShort.getOrNull(dIdx).orEmpty()) },
          modifier = Modifier.testTag("slot_day_chip_$dIdx"),
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(
        onClick = { pickingStart = true },
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("slot_pick_start_time_btn"),
      ) {
        Icon(Icons.Rounded.AccessTime, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("${strings.startTimeLabel}: ${TimeFormatUtils.formatMinute(startMinute, timeDisplayFormat, language)}")
      }
      OutlinedButton(
        onClick = { pickingEnd = true },
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("slot_pick_end_time_btn"),
      ) {
        Icon(Icons.Rounded.AccessTime, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("${strings.endTimeLabel}: ${TimeFormatUtils.formatMinute(endMinute, timeDisplayFormat, language)}")
      }
    }

    OutlinedTextField(
      value = hallText,
      onValueChange = { hallText = it },
      label = { Text(strings.hallLabel) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("slot_hall_input"),
    )
  }

  if (pickingStart) {
    val timeState = rememberTimePickerState(
      initialHour = startMinute / 60,
      initialMinute = startMinute % 60,
      is24Hour = is24Hour,
    )
    AlertDialog(
      onDismissRequest = { pickingStart = false },
      title = { Text(strings.pickStartTimeAction) },
      text = { TimePicker(state = timeState) },
      confirmButton = {
        TextButton(
          onClick = {
            startMinute = timeState.hour * 60 + timeState.minute
            pickingStart = false
          },
        ) {
          Text(strings.saveLabel)
        }
      },
      dismissButton = {
        TextButton(onClick = { pickingStart = false }) { Text(strings.cancelLabel) }
      },
    )
  }

  if (pickingEnd) {
    val timeState = rememberTimePickerState(
      initialHour = endMinute / 60,
      initialMinute = endMinute % 60,
      is24Hour = is24Hour,
    )
    AlertDialog(
      onDismissRequest = { pickingEnd = false },
      title = { Text(strings.pickEndTimeAction) },
      text = { TimePicker(state = timeState) },
      confirmButton = {
        TextButton(
          onClick = {
            endMinute = timeState.hour * 60 + timeState.minute
            pickingEnd = false
          },
        ) {
          Text(strings.saveLabel)
        }
      },
      dismissButton = {
        TextButton(onClick = { pickingEnd = false }) { Text(strings.cancelLabel) }
      },
    )
  }
}
