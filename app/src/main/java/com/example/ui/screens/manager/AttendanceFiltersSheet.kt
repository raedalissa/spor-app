package com.example.ui.screens.manager

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.localization.AppStrings
import com.example.model.AppLanguage
import com.example.model.CourseListItem
import com.example.model.TrainingGroup
import java.util.Calendar
import java.util.Locale

enum class AttendanceDateFilterMode {
  ALL_DATES,
  TODAY_ONLY,
  DATE_RANGE,
}

data class AttendanceFilterState(
  val dateMode: AttendanceDateFilterMode = AttendanceDateFilterMode.ALL_DATES,
  val startDateIso: String = "",
  val endDateIso: String = "",
  val courseId: String? = null,
  val groupId: String? = null,
) {
  val activeCount: Int
    get() {
      var count = 0
      if (dateMode != AttendanceDateFilterMode.ALL_DATES) count++
      if (!courseId.isNullOrBlank()) count++
      if (!groupId.isNullOrBlank()) count++
      return count
    }

  fun matchesDate(dateIso: String, todayIso: String): Boolean =
    when (dateMode) {
      AttendanceDateFilterMode.ALL_DATES -> true
      AttendanceDateFilterMode.TODAY_ONLY -> dateIso == todayIso
      AttendanceDateFilterMode.DATE_RANGE -> {
        val afterStart = startDateIso.isBlank() || dateIso >= startDateIso
        val beforeEnd = endDateIso.isBlank() || dateIso <= endDateIso
        afterStart && beforeEnd
      }
    }

  fun summaryLabel(
    language: AppLanguage,
    strings: AppStrings,
    courses: List<CourseListItem>,
    groups: List<TrainingGroup>,
  ): String {
    val parts = mutableListOf<String>()
    when (dateMode) {
      AttendanceDateFilterMode.ALL_DATES -> parts.add(strings.filterAllDates)
      AttendanceDateFilterMode.TODAY_ONLY -> parts.add(strings.filterTodayOnly)
      AttendanceDateFilterMode.DATE_RANGE -> {
        val rangeText =
          when {
            startDateIso.isNotBlank() && endDateIso.isNotBlank() -> "$startDateIso → $endDateIso"
            startDateIso.isNotBlank() -> "≥ $startDateIso"
            endDateIso.isNotBlank() -> "≤ $endDateIso"
            else -> if (language == AppLanguage.AR) "فترة زمنية" else "Tarih Aralığı"
          }
        parts.add(rangeText)
      }
    }
    if (!courseId.isNullOrBlank()) {
      courses.firstOrNull { it.id == courseId }?.title?.get(language)?.let { parts.add(it) }
    }
    if (!groupId.isNullOrBlank()) {
      groups.firstOrNull { it.groupId == groupId }?.name?.get(language)?.let { parts.add(it) }
    }
    return parts.joinToString(" • ")
  }
}

private val ISO_DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

internal fun validateAttendanceDateRange(
  mode: AttendanceDateFilterMode,
  startDateIso: String,
  endDateIso: String,
  language: AppLanguage,
): String? {
  if (mode != AttendanceDateFilterMode.DATE_RANGE) return null
  val s = startDateIso.trim()
  val e = endDateIso.trim()
  if (s.isBlank() && e.isBlank()) {
    return if (language == AppLanguage.AR) {
      "يرجى تحديد تاريخ البداية أو النهاية."
    } else {
      "Lütfen başlangıç veya bitiş tarihini seçin."
    }
  }
  if (s.isNotBlank() && !ISO_DATE_REGEX.matches(s)) {
    return if (language == AppLanguage.AR) {
      "صيغة تاريخ البداية غير صحيحة (YYYY-MM-DD)."
    } else {
      "Başlangıç tarihi formatı geçersiz (YYYY-MM-DD)."
    }
  }
  if (e.isNotBlank() && !ISO_DATE_REGEX.matches(e)) {
    return if (language == AppLanguage.AR) {
      "صيغة تاريخ النهاية غير صحيحة (YYYY-MM-DD)."
    } else {
      "Bitiş tarihi formatı geçersiz (YYYY-MM-DD)."
    }
  }
  if (s.isNotBlank() && e.isNotBlank() && e < s) {
    return if (language == AppLanguage.AR) {
      "تاريخ النهاية لا يمكن أن يكون أقدم من تاريخ البداية."
    } else {
      "Bitiş tarihi başlangıç tarihinden önce olamaz."
    }
  }
  return null
}

@Composable
fun AttendanceFiltersSummaryBar(
  filterState: AttendanceFilterState,
  language: AppLanguage,
  strings: AppStrings,
  courses: List<CourseListItem>,
  groups: List<TrainingGroup>,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
  val activeCount = filterState.activeCount
  val summaryText = filterState.summaryLabel(language, strings, courses, groups)
  val titleText = if (language == AppLanguage.AR) "الفلاتر" else "Filtreler"

  Surface(
    shape = MaterialTheme.shapes.medium,
    color =
      if (activeCount > 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
      else MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        width = 1.dp,
        color =
          if (activeCount > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
          else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
      ),
    modifier =
      modifier
        .fillMaxWidth()
        .clickable(onClick = onClick)
        .testTag("att_filters_bar"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.FilterList,
        contentDescription = titleText,
        tint = if (activeCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
      )

      if (activeCount > 0) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.testTag("att_filters_active_badge"),
        ) {
          Text(
            text = activeCount.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
          )
        }
      }

      Text(
        text = titleText,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )

      Text(
        text = summaryText,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f).testTag("att_filters_summary_text"),
      )

      Icon(
        imageVector = if (isRtl) Icons.Rounded.ChevronLeft else Icons.Rounded.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AttendanceFiltersBottomSheet(
  appliedFilters: AttendanceFilterState,
  courses: List<CourseListItem>,
  groups: List<TrainingGroup>,
  language: AppLanguage,
  strings: AppStrings,
  onApply: (AttendanceFilterState) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val isAr = language == AppLanguage.AR
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  // Draft state: never mutates active results until Apply is pressed
  var draft by remember(appliedFilters) { mutableStateOf(appliedFilters) }
  var dateError by remember { mutableStateOf<String?>(null) }

  val groupsForSelectedCourse =
    remember(groups, draft.courseId) {
      if (draft.courseId.isNullOrBlank()) groups
      else groups.filter { it.courseId == draft.courseId }
    }

  fun openDatePicker(initialIso: String, onPicked: (String) -> Unit) {
    val cal = Calendar.getInstance()
    if (ISO_DATE_REGEX.matches(initialIso)) {
      val parts = initialIso.split("-")
      cal.set(Calendar.YEAR, parts[0].toInt())
      cal.set(Calendar.MONTH, parts[1].toInt() - 1)
      cal.set(Calendar.DAY_OF_MONTH, parts[2].toInt())
    }
    DatePickerDialog(
      context,
      { _, year, month, day ->
        onPicked(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day))
      },
      cal.get(Calendar.YEAR),
      cal.get(Calendar.MONTH),
      cal.get(Calendar.DAY_OF_MONTH),
    ).show()
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .imePadding()
          .padding(horizontal = 16.dp)
          .padding(bottom = 16.dp)
          .testTag("att_filters_sheet"),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.FilterList,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = if (isAr) "الفلاتر" else "Filtreler",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        }
        IconButton(onClick = onDismiss, modifier = Modifier.testTag("att_filters_close_btn")) {
          Icon(Icons.Rounded.Close, contentDescription = strings.cancelLabel)
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

      // Scrollable sections
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // 1. Date section
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = if (isAr) "التاريخ" else "Tarih",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            FilterChip(
              selected = draft.dateMode == AttendanceDateFilterMode.ALL_DATES,
              onClick = {
                draft = draft.copy(dateMode = AttendanceDateFilterMode.ALL_DATES)
                dateError = null
              },
              label = { Text(strings.filterAllDates) },
              modifier = Modifier.testTag("att_filter_date_all"),
            )
            FilterChip(
              selected = draft.dateMode == AttendanceDateFilterMode.TODAY_ONLY,
              onClick = {
                draft = draft.copy(dateMode = AttendanceDateFilterMode.TODAY_ONLY)
                dateError = null
              },
              label = { Text(strings.filterTodayOnly) },
              modifier = Modifier.testTag("att_filter_date_today"),
            )
            FilterChip(
              selected = draft.dateMode == AttendanceDateFilterMode.DATE_RANGE,
              onClick = {
                draft = draft.copy(dateMode = AttendanceDateFilterMode.DATE_RANGE)
                dateError = null
              },
              label = { Text(if (isAr) "تحديد فترة زمنية" else "Tarih Aralığı") },
              modifier = Modifier.testTag("att_filter_date_range"),
            )
          }

          if (draft.dateMode == AttendanceDateFilterMode.DATE_RANGE) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = draft.startDateIso,
                onValueChange = {
                  draft = draft.copy(startDateIso = it.trim())
                  dateError = null
                },
                label = { Text(if (isAr) "تاريخ البداية" else "Başlangıç") },
                placeholder = { Text("YYYY-MM-DD") },
                singleLine = true,
                trailingIcon = {
                  IconButton(
                    onClick = {
                      openDatePicker(draft.startDateIso) { picked ->
                        draft = draft.copy(startDateIso = picked)
                        dateError = null
                      }
                    },
                  ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                  }
                },
                modifier = Modifier.weight(1f).testTag("att_filter_start_date"),
              )
              OutlinedTextField(
                value = draft.endDateIso,
                onValueChange = {
                  draft = draft.copy(endDateIso = it.trim())
                  dateError = null
                },
                label = { Text(if (isAr) "تاريخ النهاية" else "Bitiş") },
                placeholder = { Text("YYYY-MM-DD") },
                singleLine = true,
                trailingIcon = {
                  IconButton(
                    onClick = {
                      openDatePicker(draft.endDateIso) { picked ->
                        draft = draft.copy(endDateIso = picked)
                        dateError = null
                      }
                    },
                  ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                  }
                },
                modifier = Modifier.weight(1f).testTag("att_filter_end_date"),
              )
            }
            if (dateError != null) {
              Text(
                text = dateError.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.testTag("att_filter_date_error"),
              )
            }
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

        // 2. Course section
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = if (isAr) "الكورس" else "Kurs",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            FilterChip(
              selected = draft.courseId == null,
              onClick = { draft = draft.copy(courseId = null, groupId = null) },
              label = { Text(strings.filterAllCourses) },
              modifier = Modifier.testTag("att_filter_course_ALL"),
            )
            courses.forEach { course ->
              FilterChip(
                selected = draft.courseId == course.id,
                onClick = {
                  val validGroup =
                    draft.groupId?.takeIf { gid ->
                      groups.any { it.groupId == gid && it.courseId == course.id }
                    }
                  draft = draft.copy(courseId = course.id, groupId = validGroup)
                },
                label = { Text(course.title.get(language), maxLines = 1) },
                modifier = Modifier.testTag("att_filter_course_${course.id}"),
              )
            }
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

        // 3. Group section (filtered strictly by selected course relation)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = if (isAr) "المجموعة" else "Grup",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          if (groupsForSelectedCourse.isEmpty()) {
            Text(
              text = if (isAr) "لا توجد مجموعات مرتبطة بهذا الكورس." else "Bu kursa bağlı grup bulunamadı.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              FilterChip(
                selected = draft.groupId == null,
                onClick = { draft = draft.copy(groupId = null) },
                label = { Text(strings.filterAllGroups) },
                modifier = Modifier.testTag("att_filter_group_ALL"),
              )
              groupsForSelectedCourse.forEach { grp ->
                FilterChip(
                  selected = draft.groupId == grp.groupId,
                  onClick = { draft = draft.copy(groupId = grp.groupId) },
                  label = { Text(grp.name.get(language), maxLines = 1) },
                  modifier = Modifier.testTag("att_filter_group_${grp.groupId}"),
                )
              }
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

      // Pinned bottom actions: Reset (draft only) & Apply
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = {
            draft = AttendanceFilterState()
            dateError = null
          },
          modifier = Modifier.weight(1f).height(48.dp).testTag("att_filters_reset_btn"),
        ) {
          Text(if (isAr) "إعادة ضبط" else "Sıfırla")
        }
        Button(
          onClick = {
            val validationError =
              validateAttendanceDateRange(
                mode = draft.dateMode,
                startDateIso = draft.startDateIso,
                endDateIso = draft.endDateIso,
                language = language,
              )
            if (validationError != null) {
              dateError = validationError
              return@Button
            }
            onApply(
              draft.copy(
                startDateIso = draft.startDateIso.trim(),
                endDateIso = draft.endDateIso.trim(),
              ),
            )
          },
          modifier = Modifier.weight(1.2f).height(48.dp).testTag("att_filters_apply_btn"),
        ) {
          Text(if (isAr) "تطبيق الفلاتر" else "Filtreleri Uygula", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}
