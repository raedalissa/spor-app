package com.example.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.RegistrationDateCalculator
import com.example.localization.AppStrings
import com.example.model.AppLanguage
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

private fun parseIsoDateOrNull(iso: String): LocalDate? {
  val cal = RegistrationDateCalculator.parseIsoCalendar(iso) ?: return null
  return LocalDate.of(
    cal.get(java.util.Calendar.YEAR),
    cal.get(java.util.Calendar.MONTH) + 1,
    cal.get(java.util.Calendar.DAY_OF_MONTH),
  )
}

private fun formatIsoDate(date: LocalDate): String =
  RegistrationDateCalculator.formatIso(date.year, date.monthValue, date.dayOfMonth)

fun isValidIsoDateRange(startIso: String, endIso: String): Boolean {
  val trimmedEnd = endIso.trim()
  if (trimmedEnd.isEmpty()) return true
  val parsedEnd = parseIsoDateOrNull(trimmedEnd) ?: return false
  val trimmedStart = startIso.trim()
  if (trimmedStart.isEmpty()) return true
  val parsedStart = parseIsoDateOrNull(trimmedStart) ?: return false
  return !parsedEnd.isBefore(parsedStart)
}

@Composable
fun UnifiedDateField(
  valueIso: String,
  onDateSelected: (String) -> Unit,
  label: String,
  language: AppLanguage,
  strings: AppStrings,
  modifier: Modifier = Modifier,
  testTag: String,
  minDateIso: String? = null,
  maxDateIso: String? = null,
  enabled: Boolean = true,
  isError: Boolean = false,
  supportingText: String? = null,
  clearable: Boolean = false,
  onClear: (() -> Unit)? = null,
  dialogTitle: String = strings.pickDateTitle,
  defaultPickerInitialIso: String? = null,
) {
  var showDialog by remember { mutableStateOf(false) }
  val interactionSource = remember { MutableInteractionSource() }

  LaunchedEffect(interactionSource, enabled) {
    interactionSource.interactions.collect { interaction ->
      if (enabled && interaction is PressInteraction.Release) {
        showDialog = true
      }
    }
  }

  Column(modifier = modifier) {
    OutlinedTextField(
      value = valueIso,
      onValueChange = {},
      readOnly = true,
      enabled = enabled,
      singleLine = true,
      isError = isError,
      interactionSource = interactionSource,
      label = { Text(label) },
      placeholder = { Text(strings.selectDateHint) },
      supportingText =
        if (!supportingText.isNullOrBlank()) {
          { Text(supportingText) }
        } else {
          null
        },
      trailingIcon = {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          if (clearable && valueIso.isNotBlank() && enabled) {
            IconButton(
              onClick = { onClear?.invoke() ?: onDateSelected("") },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("${testTag}_clear"),
            ) {
              Icon(
                imageVector = Icons.Default.Clear,
                contentDescription = strings.clearDateAction,
              )
            }
          }
          IconButton(
            onClick = { if (enabled) showDialog = true },
            enabled = enabled,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("${testTag}_icon"),
          ) {
            Icon(
              imageVector = Icons.Default.CalendarMonth,
              contentDescription = dialogTitle,
            )
          }
        }
      },
      shape = RoundedCornerShape(12.dp),
      modifier =
        Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag(testTag).semantics {
          contentDescription = label
        },
    )
  }

  if (showDialog) {
    UnifiedDatePickerDialog(
      initialDateIso = valueIso.ifBlank { defaultPickerInitialIso.orEmpty() },
      minDateIso = minDateIso,
      maxDateIso = maxDateIso,
      language = language,
      strings = strings,
      title = dialogTitle,
      onDismiss = { showDialog = false },
      onConfirm = { pickedIso ->
        showDialog = false
        onDateSelected(pickedIso)
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedDatePickerDialog(
  initialDateIso: String,
  language: AppLanguage,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
  minDateIso: String? = null,
  maxDateIso: String? = null,
  title: String = strings.pickDateTitle,
  confirmText: String = strings.confirmDateAction,
) {
  val initialDate =
    remember(initialDateIso) {
      parseIsoDateOrNull(initialDateIso.trim()) ?: LocalDate.now()
    }
  val minDate = remember(minDateIso) { minDateIso?.let { parseIsoDateOrNull(it) } }
  val maxDate = remember(maxDateIso) { maxDateIso?.let { parseIsoDateOrNull(it) } }

  val initialMillis =
    remember(initialDate, minDate, maxDate) {
      val clamped =
        when {
          minDate != null && initialDate.isBefore(minDate) -> minDate
          maxDate != null && initialDate.isAfter(maxDate) -> maxDate
          else -> initialDate
        }
      clamped.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
  val minMillis = remember(minDate) { minDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli() }
  val maxMillis = remember(maxDate) { maxDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli() }

  val datePickerState =
    rememberDatePickerState(
      initialSelectedDateMillis = initialMillis,
      selectableDates =
        object : SelectableDates {
          override fun isSelectableDate(utcTimeMillis: Long): Boolean {
            if (minMillis != null && utcTimeMillis < minMillis) return false
            if (maxMillis != null && utcTimeMillis > maxMillis) return false
            return true
          }
        },
    )

  val locale =
    remember(language) {
      if (language == AppLanguage.AR) Locale.forLanguageTag("ar") else Locale.forLanguageTag("tr")
    }
  val layoutDirection = if (language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
  val baseConfiguration = LocalConfiguration.current
  val localizedConfiguration =
    remember(baseConfiguration, locale) {
      Configuration(baseConfiguration).apply {
        setLocale(locale)
        setLayoutDirection(locale)
      }
    }

  CompositionLocalProvider(
    LocalLayoutDirection provides layoutDirection,
    LocalConfiguration provides localizedConfiguration,
  ) {
    DatePickerDialog(
      onDismissRequest = onDismiss,
      modifier = Modifier.testTag("unified_date_picker_dialog"),
      confirmButton = {
        Button(
          onClick = {
            val ms = datePickerState.selectedDateMillis ?: initialMillis
            val pickedDate = Instant.ofEpochMilli(ms).atOffset(ZoneOffset.UTC).toLocalDate()
            onConfirm(formatIsoDate(pickedDate))
          },
          modifier =
            Modifier.minimumInteractiveComponentSize().testTag("unified_date_picker_confirm_btn"),
        ) {
          Text(confirmText)
        }
      },
      dismissButton = {
        TextButton(
          onClick = onDismiss,
          modifier =
            Modifier.minimumInteractiveComponentSize().testTag("unified_date_picker_cancel_btn"),
        ) {
          Text(strings.cancelLabel)
        }
      },
    ) {
      DatePicker(
        state = datePickerState,
        title = {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
          )
        },
      )
    }
  }
}
