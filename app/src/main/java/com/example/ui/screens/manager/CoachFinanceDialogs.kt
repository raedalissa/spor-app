package com.example.ui.screens.manager

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.RegistrationDateCalculator
import com.example.localization.AppStrings
import com.example.model.AppLanguage
import com.example.model.CoachAccrual
import com.example.model.CoachAccrualStatus
import com.example.model.CoachAccountStatus
import com.example.model.CoachFinanceErrorCode
import com.example.model.CoachFinancialAgreement
import com.example.model.CoachPaymentType
import com.example.model.CoachRewardType
import com.example.model.PaymentMethod
import com.example.ui.components.AthleticGoldAvatar
import com.example.ui.components.SafeFormDialog
import com.example.ui.components.UnifiedDateField
import com.example.ui.components.formatMoney
import com.example.ui.components.isValidIsoDateRange
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import com.example.model.CoachAgreementEditMode
import com.example.ui.components.UnifiedGoldDropdownField
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalAcademyThemeTokens
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentContainer
import com.example.ui.theme.StatusExpiring
import com.example.ui.theme.StatusExpiringContainer
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentContainer
import com.example.ui.viewmodel.AcademyUiState

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun CoachAgreementDialog(
  state: AcademyUiState,
  strings: AppStrings,
  initialCoachId: String?,
  onDismiss: () -> Unit,
  onSave: (
    coachId: String,
    paymentType: CoachPaymentType,
    monthlyFixed: Int,
    percentageBps: Int,
    perSession: Int,
    eligibleCourseIds: List<String>,
    startDateIso: String,
    endDateIso: String,
    notes: String,
    editMode: CoachAgreementEditMode,
    confirmRecalculate: Boolean,
    recalculatePeriodKey: String?,
  ) -> Unit,
  existingAgreementToEdit: CoachFinancialAgreement? = null,
  isCoachLocked: Boolean = false,
  defaultPeriodKey: String = RegistrationDateCalculator.todayIso().take(7),
  onSaveWithAgreementId: (
    (
      existingAgreementId: String?,
      coachId: String,
      paymentType: CoachPaymentType,
      monthlyFixed: Int,
      percentageBps: Int,
      perSession: Int,
      eligibleCourseIds: List<String>,
      startDateIso: String,
      endDateIso: String,
      notes: String,
      editMode: CoachAgreementEditMode,
      confirmRecalculate: Boolean,
      recalculatePeriodKey: String?,
    ) -> Unit
  )? = null,
) {
  val centerCoaches =
    remember(state.coaches, state.activeCenterId) {
      state.coaches.filter { state.activeCenterId.isBlank() || it.centerId == state.activeCenterId }
    }
  val defaultCoachId =
    existingAgreementToEdit?.coachId
      ?: initialCoachId
      ?: centerCoaches.firstOrNull { it.status == CoachAccountStatus.ACTIVE }?.coachId
      ?: centerCoaches.firstOrNull()?.coachId.orEmpty()
  var coachId by remember { mutableStateOf(defaultCoachId) }
  var coachMenuExpanded by remember { mutableStateOf(false) }
  var coachSearchQuery by remember { mutableStateOf("") }

  val existing =
    remember(coachId, state.coachAgreements, state.activeCenterId, existingAgreementToEdit) {
      if (existingAgreementToEdit != null && existingAgreementToEdit.coachId == coachId) {
        existingAgreementToEdit
      } else {
        state.coachAgreements.firstOrNull {
          it.coachId == coachId &&
            it.isActive &&
            (state.activeCenterId.isBlank() || it.centerId == state.activeCenterId)
        }
      }
    }

  var editMode by remember(existing) { mutableStateOf(CoachAgreementEditMode.KEEP_OLD_START_NEW_PERIOD) }
  var confirmRecalculateChecked by remember(existing) { mutableStateOf(false) }
  val canSubmitAgreementUpdate =
    existing == null ||
      editMode == CoachAgreementEditMode.KEEP_OLD_START_NEW_PERIOD ||
      confirmRecalculateChecked
  val tokens = LocalAcademyThemeTokens.current

  var paymentType by remember(existing) { mutableStateOf(existing?.paymentType ?: CoachPaymentType.MONTHLY_FIXED) }
  var fixedText by remember(existing) { mutableStateOf((existing?.monthlyFixedAmount ?: 5000).toString()) }
  var percentText by remember(existing) { mutableStateOf(((existing?.percentageBps ?: 2000) / 100).toString()) }
  var perSessionText by remember(existing) { mutableStateOf((existing?.perSessionAmount ?: 250).toString()) }
  var eligibleCourseIds by remember(existing) { mutableStateOf(existing?.eligibleCourseIds?.toSet() ?: emptySet()) }
  var startDateIso by remember(existing) { mutableStateOf(existing?.startDateIso ?: RegistrationDateCalculator.todayIso()) }
  var endDateIso by remember(existing) { mutableStateOf(existing?.endDateIso.orEmpty()) }
  var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
  var settingsExpanded by remember { mutableStateOf(true) }
  var coursesMenuExpanded by remember { mutableStateOf(false) }
  var notesExpanded by remember(existing) { mutableStateOf(!existing?.notes.isNullOrBlank()) }
  var localErr by remember { mutableStateOf<String?>(null) }

  val coachCourses =
    remember(state.courses, coachId, state.activeCenterId) {
      state.courses.filter { c ->
        c.course.coachId == coachId &&
          (state.activeCenterId.isBlank() || c.course.centerId == state.activeCenterId)
      }
    }
  val isDateRangeValid = isValidIsoDateRange(startDateIso, endDateIso)
  val selectedCoachObj = centerCoaches.firstOrNull { it.coachId == coachId }

  SafeFormDialog(
    onDismissRequest = onDismiss,
    title = strings.coachAgreementTitle,
    maxWidth = 540.dp,
    footer = {
      TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
      Button(
        enabled = coachId.isNotBlank() && isDateRangeValid && canSubmitAgreementUpdate,
        onClick = {
          localErr = null
          if (!canSubmitAgreementUpdate) {
            localErr = strings.agreementEditRecalculateWarning
            return@Button
          }
          if (coachId.isBlank() || startDateIso.isBlank()) {
            localErr = strings.requiredFieldHint
            return@Button
          }
          if (!isValidIsoDateRange(startDateIso, endDateIso)) {
            localErr = strings.dateRangeInvalidError
            return@Button
          }
          val fixed = fixedText.toIntOrNull() ?: -1
          val pct = percentText.toDoubleOrNull() ?: -1.0
          val perSess = perSessionText.toIntOrNull() ?: -1
          val pctBps = (pct * 100).toInt()
          when (paymentType) {
            CoachPaymentType.MONTHLY_FIXED ->
              if (fixed <= 0) {
                localErr = strings.coachFinanceErrorMessage(CoachFinanceErrorCode.INVALID_AMOUNT)
                return@Button
              }
            CoachPaymentType.PERCENT_OF_RECEIVED ->
              if (pctBps !in 1..10000) {
                localErr = strings.coachFinanceErrorMessage(CoachFinanceErrorCode.INVALID_PERCENTAGE)
                return@Button
              }
            CoachPaymentType.PER_EXECUTED_SESSION ->
              if (perSess <= 0) {
                localErr = strings.coachFinanceErrorMessage(CoachFinanceErrorCode.INVALID_AMOUNT)
                return@Button
              }
            CoachPaymentType.MIXED -> {
              if (fixed < 0 || perSess < 0 || (fixed == 0 && pctBps == 0 && perSess == 0)) {
                localErr = strings.coachFinanceErrorMessage(CoachFinanceErrorCode.INVALID_AMOUNT)
                return@Button
              }
              if (pctBps !in 0..10000) {
                localErr = strings.coachFinanceErrorMessage(CoachFinanceErrorCode.INVALID_PERCENTAGE)
                return@Button
              }
            }
          }
          val effectiveFixed =
            if (paymentType == CoachPaymentType.MONTHLY_FIXED || paymentType == CoachPaymentType.MIXED) fixed else 0
          val effectiveBps =
            if (paymentType == CoachPaymentType.PERCENT_OF_RECEIVED || paymentType == CoachPaymentType.MIXED) pctBps else 0
          val effectivePerSess =
            if (paymentType == CoachPaymentType.PER_EXECUTED_SESSION || paymentType == CoachPaymentType.MIXED) perSess else 0
          val effectiveExistingId = existing?.agreementId
          val effectiveRecalcPeriod =
            if (editMode == CoachAgreementEditMode.RECALCULATE_PRIOR_PERIOD) defaultPeriodKey.takeIf { it.isNotBlank() }
            else null

          if (onSaveWithAgreementId != null) {
            onSaveWithAgreementId(
              effectiveExistingId,
              coachId,
              paymentType,
              effectiveFixed,
              effectiveBps,
              effectivePerSess,
              eligibleCourseIds.toList(),
              startDateIso.trim(),
              endDateIso.trim(),
              notes.trim(),
              editMode,
              confirmRecalculateChecked,
              effectiveRecalcPeriod,
            )
          } else {
            onSave(
              coachId,
              paymentType,
              effectiveFixed,
              effectiveBps,
              effectivePerSess,
              eligibleCourseIds.toList(),
              startDateIso.trim(),
              endDateIso.trim(),
              notes.trim(),
              editMode,
              confirmRecalculateChecked,
              effectiveRecalcPeriod,
            )
          }
        },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("agreement_save_btn"),
      ) {
        Text(strings.saveLabel)
      }
    },
  ) {
    if (localErr != null) {
      Text(text = localErr.orEmpty(), color = StatusAbsent, style = MaterialTheme.typography.bodySmall)
    }

    if (existing != null) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth().testTag("agreement_edit_mode_card"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = strings.agreementEditModeTitle,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          // Option 1: Safe accounting default
          Surface(
            onClick = {
              editMode = CoachAgreementEditMode.KEEP_OLD_START_NEW_PERIOD
              confirmRecalculateChecked = false
            },
            shape = RoundedCornerShape(10.dp),
            color =
              if (editMode == CoachAgreementEditMode.KEEP_OLD_START_NEW_PERIOD) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
              } else {
                MaterialTheme.colorScheme.surface
              },
            border =
              BorderStroke(
                1.dp,
                if (editMode == CoachAgreementEditMode.KEEP_OLD_START_NEW_PERIOD) GoldPrimary
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
              ),
            modifier = Modifier.fillMaxWidth().testTag("agreement_mode_keep_old"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              RadioButton(
                selected = editMode == CoachAgreementEditMode.KEEP_OLD_START_NEW_PERIOD,
                onClick = null,
                colors = RadioButtonDefaults.colors(selectedColor = GoldPrimary),
              )
              Text(
                text = strings.agreementEditKeepOldLabel,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
              )
            }
          }
          // Option 2: Recalculate prior period with explicit admin confirmation
          Surface(
            onClick = { editMode = CoachAgreementEditMode.RECALCULATE_PRIOR_PERIOD },
            shape = RoundedCornerShape(10.dp),
            color =
              if (editMode == CoachAgreementEditMode.RECALCULATE_PRIOR_PERIOD) {
                StatusExpiringContainer
              } else {
                MaterialTheme.colorScheme.surface
              },
            border =
              BorderStroke(
                1.dp,
                if (editMode == CoachAgreementEditMode.RECALCULATE_PRIOR_PERIOD) StatusExpiring
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
              ),
            modifier = Modifier.fillMaxWidth().testTag("agreement_mode_recalculate"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              RadioButton(
                selected = editMode == CoachAgreementEditMode.RECALCULATE_PRIOR_PERIOD,
                onClick = null,
                colors = RadioButtonDefaults.colors(selectedColor = StatusExpiring),
              )
              Text(
                text = strings.agreementEditRecalculateLabel,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
              )
            }
          }
          AnimatedVisibility(visible = editMode == CoachAgreementEditMode.RECALCULATE_PRIOR_PERIOD) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = strings.agreementEditRecalculateWarning,
                style = MaterialTheme.typography.labelSmall,
                color = StatusExpiring,
                fontWeight = FontWeight.SemiBold,
              )
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clickable { confirmRecalculateChecked = !confirmRecalculateChecked }
                    .testTag("agreement_recalculate_confirm_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Checkbox(
                  checked = confirmRecalculateChecked,
                  onCheckedChange = { confirmRecalculateChecked = it },
                  modifier = Modifier.testTag("agreement_recalculate_confirm_checkbox"),
                )
                Text(
                  text = strings.agreementEditConfirmCheckbox,
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      }
    }

    // Searchable Coach Dropdown with Avatar
    val filteredDialogCoaches =
      remember(centerCoaches, coachSearchQuery, state.language) {
        val q = coachSearchQuery.trim().lowercase()
        if (q.isEmpty()) centerCoaches
        else {
          centerCoaches.filter { c ->
            c.name.ar.lowercase().contains(q) ||
              c.name.tr.lowercase().contains(q) ||
              c.coachId.lowercase().contains(q)
          }
        }
      }
    ExposedDropdownMenuBox(
      expanded = coachMenuExpanded && !isCoachLocked,
      onExpandedChange = { if (!isCoachLocked) coachMenuExpanded = !coachMenuExpanded },
      modifier = Modifier.fillMaxWidth(),
    ) {
      OutlinedTextField(
        value =
          if (coachMenuExpanded) coachSearchQuery
          else selectedCoachObj?.name?.get(state.language) ?: strings.responsibleCoachTitle,
        onValueChange = {
          if (!isCoachLocked) {
            coachSearchQuery = it
            coachMenuExpanded = true
          }
        },
        readOnly = isCoachLocked,
        enabled = !isCoachLocked,
        label = { Text(strings.responsibleCoachTitle) },
        leadingIcon =
          selectedCoachObj?.let { c ->
            {
              AthleticGoldAvatar(
                photoUri = c.photoUri,
                displayName = c.name.get(state.language),
                size = 28.dp,
                borderWidth = 1.5.dp,
              )
            }
          },
        trailingIcon = {
          if (!isCoachLocked) {
            ExposedDropdownMenuDefaults.TrailingIcon(expanded = coachMenuExpanded)
          }
        },
        singleLine = true,
        modifier =
          Modifier.fillMaxWidth()
            .menuAnchor()
            .testTag("agreement_coach_dropdown"),
      )
      ExposedDropdownMenu(
        expanded = coachMenuExpanded && !isCoachLocked,
        onDismissRequest = {
          coachMenuExpanded = false
          coachSearchQuery = ""
        },
      ) {
        filteredDialogCoaches.forEach { coach ->
          DropdownMenuItem(
            leadingIcon = {
              AthleticGoldAvatar(
                photoUri = coach.photoUri,
                displayName = coach.name.get(state.language),
                size = 28.dp,
                borderWidth = 1.5.dp,
              )
            },
            text = { Text(coach.name.get(state.language)) },
            onClick = {
              coachId = coach.coachId
              coachSearchQuery = ""
              coachMenuExpanded = false
            },
            modifier = Modifier.testTag("agreement_coach_option_${coach.coachId}"),
          )
        }
      }
    }

    // Collapsible Agreement Settings (Payment Type + Start/End UnifiedDateFields)
    Surface(
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clickable { settingsExpanded = !settingsExpanded }
              .testTag("agreement_settings_toggle"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = strings.agreementSettingsSectionTitle,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          Icon(
            imageVector = if (settingsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = null,
          )
        }

        AnimatedVisibility(visible = settingsExpanded) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val paymentTypeOptions =
              listOf(
                CoachPaymentType.MONTHLY_FIXED,
                CoachPaymentType.PERCENT_OF_RECEIVED,
                CoachPaymentType.PER_EXECUTED_SESSION,
                CoachPaymentType.MIXED,
              )
            fun paymentTypeText(t: CoachPaymentType): String =
              when (t) {
                CoachPaymentType.MONTHLY_FIXED -> strings.paymentTypeFixed
                CoachPaymentType.PERCENT_OF_RECEIVED -> strings.paymentTypePercent
                CoachPaymentType.PER_EXECUTED_SESSION -> strings.paymentTypePerSession
                CoachPaymentType.MIXED -> strings.paymentTypeMixed
              }
            UnifiedGoldDropdownField(
              label = strings.paymentTypeLabel,
              selectedValueText = paymentTypeText(paymentType),
              options = paymentTypeOptions,
              optionLabel = ::paymentTypeText,
              onSelect = { paymentType = it },
              isOptionSelected = { it == paymentType },
              fieldTestTag = "agreement_payment_type_dropdown",
              optionTestTagPrefix = "agreement_type_",
            )

            UnifiedDateField(
              valueIso = startDateIso,
              onDateSelected = {
                startDateIso = it
                localErr = null
              },
              label = strings.courseStartDateLabel,
              language = state.language,
              strings = strings,
              testTag = "agreement_start_date_field",
              modifier = Modifier.fillMaxWidth(),
            )
            UnifiedDateField(
              valueIso = endDateIso,
              onDateSelected = {
                endDateIso = it
                localErr = null
              },
              label = strings.courseEndDateLabel,
              language = state.language,
              strings = strings,
              clearable = true,
              onClear = { endDateIso = "" },
              isError = !isDateRangeValid,
              supportingText = if (!isDateRangeValid) strings.dateRangeInvalidError else null,
              testTag = "agreement_end_date_field",
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      }
    }

    // Conditional rate fields strictly by CoachPaymentType
    if (paymentType == CoachPaymentType.MONTHLY_FIXED || paymentType == CoachPaymentType.MIXED) {
      OutlinedTextField(
        value = fixedText,
        onValueChange = { fixedText = it.filter { c -> c.isDigit() } },
        label = { Text(strings.monthlyFixedAmountLabel) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("agreement_fixed_input"),
      )
    }
    if (paymentType == CoachPaymentType.PERCENT_OF_RECEIVED || paymentType == CoachPaymentType.MIXED) {
      OutlinedTextField(
        value = percentText,
        onValueChange = { percentText = it.filter { c -> c.isDigit() || c == '.' } },
        label = { Text(strings.percentageLabel) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("agreement_percent_input"),
      )
    }
    if (paymentType == CoachPaymentType.PER_EXECUTED_SESSION || paymentType == CoachPaymentType.MIXED) {
      OutlinedTextField(
        value = perSessionText,
        onValueChange = { perSessionText = it.filter { c -> c.isDigit() } },
        label = { Text(strings.perSessionAmountLabel) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("agreement_per_session_input"),
      )
    }

    // Multi-Select Course ExposedDropdownMenuBox
    val coursesSummaryText =
      if (eligibleCourseIds.isEmpty()) {
        strings.allCoachCoursesOption
      } else {
        coachCourses
          .filter { it.id in eligibleCourseIds }
          .joinToString(" • ") { it.title.get(state.language) }
          .ifBlank { "${strings.eligibleCoursesLabel}: ${eligibleCourseIds.size}" }
      }
    ExposedDropdownMenuBox(
      expanded = coursesMenuExpanded,
      onExpandedChange = { coursesMenuExpanded = !coursesMenuExpanded },
      modifier = Modifier.fillMaxWidth(),
    ) {
      OutlinedTextField(
        value = coursesSummaryText,
        onValueChange = {},
        readOnly = true,
        label = { Text(strings.eligibleCoursesLabel) },
        trailingIcon = {
          ExposedDropdownMenuDefaults.TrailingIcon(expanded = coursesMenuExpanded)
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor =
              if (tokens.isBlackGold) tokens.subtleGoldBorderColor
              else MaterialTheme.colorScheme.outline,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            focusedTrailingIconColor = MaterialTheme.colorScheme.primary,
            unfocusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
          ),
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 56.dp)
            .menuAnchor()
            .testTag("agreement_courses_dropdown"),
      )
      ExposedDropdownMenu(
        expanded = coursesMenuExpanded,
        onDismissRequest = { coursesMenuExpanded = false },
      ) {
        DropdownMenuItem(
          leadingIcon = {
            Checkbox(
              checked = eligibleCourseIds.isEmpty(),
              onCheckedChange = null,
            )
          },
          text = { Text(strings.allCoachCoursesOption) },
          onClick = { eligibleCourseIds = emptySet() },
          modifier = Modifier.testTag("agreement_course_all"),
        )
        coachCourses.forEach { c ->
          val sel = c.id in eligibleCourseIds
          DropdownMenuItem(
            leadingIcon = {
              Checkbox(checked = sel, onCheckedChange = null)
            },
            text = { Text(c.title.get(state.language)) },
            onClick = {
              eligibleCourseIds = if (sel) eligibleCourseIds - c.id else eligibleCourseIds + c.id
            },
            modifier = Modifier.testTag("agreement_course_${c.id}"),
          )
        }
      }
    }

    // Collapsible Optional Notes
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clickable { notesExpanded = !notesExpanded }
            .padding(vertical = 4.dp)
            .testTag("agreement_notes_toggle"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = strings.agreementNotesSectionTitle,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = FontWeight.Medium,
        )
        Icon(
          imageVector = if (notesExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      AnimatedVisibility(visible = notesExpanded) {
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text(strings.coachNotesLabel) },
          modifier = Modifier.fillMaxWidth().testTag("agreement_notes_input"),
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CoachPayoutDialog(
  accrual: CoachAccrual,
  currencySymbol: String,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onConfirm: (amount: Int, method: PaymentMethod, dateIso: String, notes: String) -> Unit,
) {
  var amountText by remember(accrual) { mutableStateOf(accrual.remainingAmount.toString()) }
  var method by remember { mutableStateOf(PaymentMethod.CASH) }
  var dateIso by remember { mutableStateOf(RegistrationDateCalculator.todayIso()) }
  var notes by remember { mutableStateOf("") }
  var localErr by remember { mutableStateOf<String?>(null) }

  SafeFormDialog(
    onDismissRequest = onDismiss,
    title = strings.recordPayoutAction,
    maxWidth = 460.dp,
    footer = {
      TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
      Button(
        onClick = {
          localErr = null
          val amt = amountText.toIntOrNull() ?: 0
          when {
            amt <= 0 -> localErr = strings.errorInvalidAmount
            amt > accrual.remainingAmount -> localErr = strings.errorExceedsRemaining
            else -> onConfirm(amt, method, dateIso.trim(), notes.trim())
          }
        },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("payout_confirm_btn"),
      ) {
        Text(strings.saveLabel)
      }
    },
  ) {
    Text(
      text = "${strings.remainingLabel}: ${formatMoney(accrual.remainingAmount, currencySymbol)}",
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
    )
    if (localErr != null) {
      Text(text = localErr.orEmpty(), color = StatusAbsent, style = MaterialTheme.typography.bodySmall)
    }
    OutlinedTextField(
      value = amountText,
      onValueChange = { amountText = it.filter { c -> c.isDigit() } },
      label = { Text(strings.payoutAmountLabel) },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("payout_amount_input"),
    )
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      listOf(
        PaymentMethod.CASH to strings.paymentCash,
        PaymentMethod.BANK_TRANSFER to strings.paymentBankTransfer,
        PaymentMethod.CARD to strings.paymentCard,
      ).forEach { (pm, lbl) ->
        FilterChip(selected = method == pm, onClick = { method = pm }, label = { Text(lbl) })
      }
    }
    val uiLang = if (strings.languageCode == "AR") AppLanguage.AR else AppLanguage.TR
    UnifiedDateField(
      valueIso = dateIso,
      onDateSelected = { dateIso = it },
      label = strings.receiptDateLabel,
      language = uiLang,
      strings = strings,
      testTag = "payout_date_field",
      modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
      value = notes,
      onValueChange = { notes = it },
      label = { Text(strings.coachNotesLabel) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
  }
}

@Composable
internal fun PostLockAdjustmentDialog(
  accrual: CoachAccrual,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onConfirm: (deltaAmount: Int, reason: String) -> Unit,
) {
  var deltaText by remember { mutableStateOf("") }
  var reason by remember { mutableStateOf("") }
  var localErr by remember { mutableStateOf<String?>(null) }

  SafeFormDialog(
    onDismissRequest = onDismiss,
    title = strings.adjustAfterLockAction,
    maxWidth = 460.dp,
    footer = {
      TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
      Button(
        onClick = {
          localErr = null
          val delta = deltaText.trim().toIntOrNull()
          when {
            delta == null || delta == 0 -> localErr = strings.errorInvalidAmount
            reason.isBlank() -> localErr = strings.errorReasonRequired
            else -> onConfirm(delta, reason.trim())
          }
        },
        modifier = Modifier.testTag("adjustment_confirm_btn"),
      ) {
        Text(strings.saveLabel)
      }
    },
  ) {
    if (localErr != null) {
      Text(text = localErr.orEmpty(), color = StatusAbsent, style = MaterialTheme.typography.bodySmall)
    }
    OutlinedTextField(
      value = deltaText,
      onValueChange = { deltaText = it.filter { c -> c.isDigit() || c == '-' || c == '+' } },
      label = { Text(strings.adjustmentDeltaHint) },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("adjustment_delta_input"),
    )
    OutlinedTextField(
      value = reason,
      onValueChange = { reason = it },
      label = { Text(strings.adjustmentReasonLabel) },
      modifier = Modifier.fillMaxWidth().testTag("adjustment_reason_input"),
    )
  }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun GrantRewardDialog(
  state: AcademyUiState,
  strings: AppStrings,
  initialCoachId: String?,
  onDismiss: () -> Unit,
  onConfirm: (
    coachId: String,
    rewardType: CoachRewardType,
    title: String,
    description: String,
    estimatedValue: Int?,
    awardDateIso: String,
    reason: String,
    notes: String,
    markDeliveredNow: Boolean,
  ) -> Unit,
) {
  val defaultCoachId =
    initialCoachId
      ?: state.coaches.firstOrNull { it.status == CoachAccountStatus.ACTIVE }?.coachId
      ?: state.coaches.firstOrNull()?.coachId.orEmpty()
  var coachId by remember { mutableStateOf(defaultCoachId) }
  var showCoachMenu by remember { mutableStateOf(false) }
  var rewardType by remember { mutableStateOf(CoachRewardType.FINANCIAL_BONUS) }
  var title by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var valueText by remember { mutableStateOf("") }
  var dateIso by remember { mutableStateOf(RegistrationDateCalculator.todayIso()) }
  var reason by remember { mutableStateOf("") }
  var notes by remember { mutableStateOf("") }
  var markDeliveredNow by remember { mutableStateOf(false) }
  var localErr by remember { mutableStateOf<String?>(null) }

  SafeFormDialog(
    onDismissRequest = onDismiss,
    title = strings.grantRewardOrGiftAction,
    maxWidth = 520.dp,
    footer = {
      TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
      Button(
        enabled = coachId.isNotBlank(),
        onClick = {
          localErr = null
          val parsedVal = valueText.trim().toIntOrNull()
          when {
            title.isBlank() -> localErr = strings.requiredFieldHint
            rewardType.isCashAffecting && (parsedVal == null || parsedVal <= 0) -> localErr = strings.errorInvalidAmount
            else ->
              onConfirm(
                coachId,
                rewardType,
                title.trim(),
                description.trim(),
                parsedVal,
                dateIso.trim(),
                reason.trim(),
                notes.trim(),
                markDeliveredNow,
              )
          }
        },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("reward_save_btn"),
      ) {
        Text(strings.saveLabel)
      }
    },
  ) {
    if (localErr != null) {
      Text(text = localErr.orEmpty(), color = StatusAbsent, style = MaterialTheme.typography.bodySmall)
    }

    ExposedDropdownMenuBox(
      expanded = showCoachMenu,
      onExpandedChange = { showCoachMenu = !showCoachMenu },
      modifier = Modifier.fillMaxWidth(),
    ) {
      val selectedCoachObj = state.coaches.firstOrNull { it.coachId == coachId }
      OutlinedTextField(
        value = selectedCoachObj?.name?.get(state.language) ?: strings.responsibleCoachTitle,
        onValueChange = {},
        readOnly = true,
        label = { Text(strings.responsibleCoachTitle) },
        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showCoachMenu) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().menuAnchor(),
      )
      ExposedDropdownMenu(
        expanded = showCoachMenu,
        onDismissRequest = { showCoachMenu = false },
      ) {
        state.coaches.forEach { coach ->
          DropdownMenuItem(
            text = { Text(coach.name.get(state.language)) },
            onClick = {
              coachId = coach.coachId
              showCoachMenu = false
            },
          )
        }
      }
    }

    val rewardTypeOptions =
      listOf(
        CoachRewardType.FINANCIAL_INCENTIVE,
        CoachRewardType.FINANCIAL_BONUS,
        CoachRewardType.HONORARY_AWARD,
        CoachRewardType.IN_KIND_GIFT,
      )
    fun rewardTypeText(rt: CoachRewardType): String =
      when (rt) {
        CoachRewardType.FINANCIAL_INCENTIVE -> strings.rewardTypeFinancialIncentive
        CoachRewardType.FINANCIAL_BONUS -> strings.rewardTypeFinancialBonus
        CoachRewardType.HONORARY_AWARD -> strings.rewardTypeHonoraryAward
        CoachRewardType.IN_KIND_GIFT -> strings.rewardTypeInKindGift
      }
    UnifiedGoldDropdownField(
      label = strings.rewardTypeLabel,
      selectedValueText = rewardTypeText(rewardType),
      options = rewardTypeOptions,
      optionLabel = ::rewardTypeText,
      onSelect = { rewardType = it },
      isOptionSelected = { it == rewardType },
      fieldTestTag = "reward_type_dropdown",
      optionTestTagPrefix = "reward_type_",
    )
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = if (rewardType.isCashAffecting) StatusExpiringContainer else StatusPresentContainer,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(
        text =
          if (rewardType.isCashAffecting) strings.rewardCashPendingNote
          else strings.rewardNonCashNote,
        style = MaterialTheme.typography.labelSmall,
        color = if (rewardType.isCashAffecting) StatusExpiring else StatusPresent,
        modifier = Modifier.padding(10.dp),
      )
    }

    OutlinedTextField(
      value = title,
      onValueChange = { title = it },
      label = { Text(strings.rewardTitleLabel) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("reward_title_input"),
    )
    OutlinedTextField(
      value = valueText,
      onValueChange = { valueText = it.filter { c -> c.isDigit() } },
      label = { Text(strings.rewardEstimatedValueLabel) },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("reward_value_input"),
    )
    UnifiedDateField(
      valueIso = dateIso,
      onDateSelected = { dateIso = it },
      label = strings.newDateIsoLabel,
      language = state.language,
      strings = strings,
      testTag = "reward_date_field",
      modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
      value = reason,
      onValueChange = { reason = it },
      label = { Text(strings.rewardReasonLabel) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("reward_reason_input"),
    )
    OutlinedTextField(
      value = description,
      onValueChange = { description = it },
      label = { Text(strings.courseDescriptionLabel) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(strings.markDeliveredAction, style = MaterialTheme.typography.bodySmall)
      Switch(checked = markDeliveredNow, onCheckedChange = { markDeliveredNow = it })
    }
  }
}
