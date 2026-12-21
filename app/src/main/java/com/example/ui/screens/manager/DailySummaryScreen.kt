package com.example.ui.screens.manager

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DailyAcademySummary
import com.example.domain.DailyAcademySummaryCalculator
import com.example.domain.DailyFinancialSummary
import com.example.domain.RegistrationDateCalculator
import com.example.localization.AppStrings
import com.example.model.ActualClassSessionStatus
import com.example.model.AppLanguage
import com.example.model.AttendanceStatus
import com.example.model.GeneralAttendanceStatus
import com.example.model.TimeFormatUtils
import com.example.model.TransactionType
import com.example.ui.components.AcademyLuxuryCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.UnifiedDatePickerDialog
import com.example.ui.components.formatMoney
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalAcademyThemeTokens
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentContainer
import com.example.ui.theme.StatusExpiring
import com.example.ui.theme.StatusExpiringContainer
import com.example.ui.theme.StatusLate
import com.example.ui.theme.StatusLateContainer
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentContainer
import com.example.ui.viewmodel.AcademyUiState
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun DailySummaryScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onShiftDay: (Int) -> Unit,
  onSelectDate: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalAcademyThemeTokens.current
  val todayIso = remember { RegistrationDateCalculator.todayIso() }
  val summary: DailyAcademySummary =
    remember(
      state.activeCenterId,
      state.activeUserId,
      state.currentRole,
      state.selectedDailySummaryDateIso,
      state.academyAttendanceLogs,
      state.attendance,
      state.actualClassSessions,
      state.transactions,
      state.coachPayouts,
      state.coachRewards,
      state.renewals,
      state.enrollmentRequests,
      state.studentNotes,
      state.stories,
      state.achievements,
      state.courses,
      state.coaches,
      state.students,
      todayIso,
    ) {
      DailyAcademySummaryCalculator.build(
        state = state,
        targetDateIso = state.selectedDailySummaryDateIso,
        todayIso = todayIso,
      )
    }

  var showDatePicker by remember { mutableStateOf(false) }

  val formattedDayTitle =
    remember(summary.dateIso, state.language) {
      val cal = RegistrationDateCalculator.parseIsoCalendar(summary.dateIso)
      if (cal == null) {
        summary.dateIso
      } else {
        val locale = if (state.language == AppLanguage.AR) Locale("ar") else Locale("tr", "TR")
        SimpleDateFormat("EEEE d MMMM yyyy", locale).format(cal.time)
      }
    }

  val canGoNextDay = summary.dateIso < todayIso
  val accentColor = if (tokens.isBlackGold) GoldPrimary else MaterialTheme.colorScheme.primary

  LazyColumn(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .testTag("daily_summary_screen"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. Date Header Card + Direct Picker Trigger + Prev/Next Day Navigation
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border =
          BorderStroke(
            width = 1.dp,
            color =
              if (tokens.isBlackGold) tokens.subtleGoldBorderColor
              else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
          ),
        modifier = Modifier.fillMaxWidth().testTag("daily_summary_header_card"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = strings.dailySummaryTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (tokens.isBlackGold) GoldBright else MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = formattedDayTitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("daily_summary_formatted_date"),
              )
            }

            if (summary.isReadOnly) {
              StatusBadge(
                text = strings.readOnlyViewBadge,
                textColor = if (tokens.isBlackGold) GoldBright else MaterialTheme.colorScheme.secondary,
                backgroundColor =
                  if (tokens.isBlackGold) GoldPrimary.copy(alpha = 0.14f)
                  else MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.testTag("daily_summary_readonly_badge"),
              )
            }
          }

          // Clickable gold date pill to pick another date directly
          Surface(
            onClick = { showDatePicker = true },
            shape = RoundedCornerShape(20.dp),
            color = if (tokens.isBlackGold) GoldPrimary else MaterialTheme.colorScheme.primaryContainer,
            modifier =
              Modifier
                .minimumInteractiveComponentSize()
                .testTag("daily_summary_date_badge"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.DateRange,
                contentDescription = strings.pickSummaryDateTitle,
                tint =
                  if (tokens.isBlackGold) Color(0xFF0A0A0D)
                  else MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = summary.dateIso,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color =
                  if (tokens.isBlackGold) Color(0xFF0A0A0D)
                  else MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.testTag("daily_summary_date_iso_text"),
              )
              Text(
                text = "• ${strings.dailySummaryTapDateHint}",
                style = MaterialTheme.typography.labelSmall,
                color =
                  (if (tokens.isBlackGold) Color(0xFF0A0A0D)
                  else MaterialTheme.colorScheme.onPrimaryContainer).copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          // Previous Day / Next Day buttons
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = { onShiftDay(-1) },
              shape = RoundedCornerShape(12.dp),
              border =
                BorderStroke(
                  1.dp,
                  if (tokens.isBlackGold) tokens.subtleGoldBorderColor
                  else MaterialTheme.colorScheme.outline,
                ),
              modifier =
                Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("daily_summary_prev_day_btn"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = strings.previousDayAction,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            Button(
              onClick = { onShiftDay(1) },
              enabled = canGoNextDay,
              shape = RoundedCornerShape(12.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor =
                    if (tokens.isBlackGold) GoldPrimary else MaterialTheme.colorScheme.primary,
                  contentColor =
                    if (tokens.isBlackGold) Color(0xFF0A0A0D) else MaterialTheme.colorScheme.onPrimary,
                ),
              modifier =
                Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("daily_summary_next_day_btn"),
            ) {
              Text(
                text = strings.nextDayAction,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Spacer(modifier = Modifier.width(4.dp))
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }

    // 2. Empty State when no verified records exist for the chosen date
    if (!summary.hasAnyData) {
      item {
        AcademyLuxuryCard(
          modifier = Modifier.fillMaxWidth().testTag("daily_summary_empty_state"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier =
                Modifier
                  .size(52.dp)
                  .background(
                    color = accentColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(16.dp),
                  ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.EventBusy,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(28.dp),
              )
            }
            Text(
              text = strings.dailySummaryNoDataTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              textAlign = TextAlign.Center,
            )
            Text(
              text = strings.dailySummaryNoDataSubtitle,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
      }
    } else {
      // 3. Verified Non-Zero Day KPI Tiles (never show fake/default zeros)
      val kpiTiles =
        buildList {
          if (summary.gateCheckInsTotal > 0) {
            add(
              Triple(
                strings.dailySummaryGateCheckInsLabel,
                summary.gateCheckInsTotal.toString(),
                Icons.Rounded.VerifiedUser,
              ),
            )
          }
          if (summary.coursePresentCount > 0) {
            add(
              Triple(
                strings.kpiPresentToday,
                summary.coursePresentCount.toString(),
                Icons.Rounded.FactCheck,
              ),
            )
          }
          if (summary.courseLateCount > 0) {
            add(
              Triple(
                strings.kpiLateToday,
                summary.courseLateCount.toString(),
                Icons.Rounded.FactCheck,
              ),
            )
          }
          if (summary.courseAbsentCount > 0) {
            add(
              Triple(
                strings.kpiAbsentToday,
                summary.courseAbsentCount.toString(),
                Icons.Rounded.FactCheck,
              ),
            )
          }
          if (summary.sessions.isNotEmpty()) {
            add(
              Triple(
                strings.dailySummarySessionsLabel,
                summary.sessions.size.toString(),
                Icons.Rounded.FitnessCenter,
              ),
            )
          }
        }

      if (kpiTiles.isNotEmpty()) {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            kpiTiles.chunked(2).forEach { rowTiles ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                rowTiles.forEach { (label, value, icon) ->
                  SummaryKpiTile(
                    label = label,
                    value = value,
                    icon = icon,
                    accent = accentColor,
                    modifier = Modifier.weight(1f),
                  )
                }
                if (rowTiles.size == 1) {
                  Spacer(modifier = Modifier.weight(1f))
                }
              }
            }
          }
        }
      }

      // 4. Financial Section (STRICTLY Manager + canViewFinance ONLY; hidden in Read Only / Coach / Student)
      val finance = summary.financialSummary
      if (finance != null) {
        item {
          DailyFinanceSectionCard(
            finance = finance,
            strings = strings,
            language = state.language,
            accentColor = accentColor,
          )
        }
      } else if (summary.isReadOnly || !summary.canViewFinance) {
        item {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            border =
              BorderStroke(
                1.dp,
                if (tokens.isBlackGold) tokens.subtleGoldBorderColor
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
              ),
            modifier = Modifier.fillMaxWidth().testTag("daily_summary_finance_restricted_notice"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = strings.dailySummaryFinanceRestrictedNotice,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // 5. Gate Attendance Logs
      if (summary.gateLogs.isNotEmpty()) {
        item {
          SummarySectionTitle(
            title = strings.dailySummaryGateCheckInsLabel,
            icon = Icons.Rounded.VerifiedUser,
            accent = accentColor,
          )
        }
        items(summary.gateLogs, key = { "gate_${it.attendanceId}" }) { log ->
          val statusLabel =
            if (log.status == GeneralAttendanceStatus.OPEN) strings.kpiCurrentlyInside
            else strings.kpiCompletedToday
          val statusBg =
            if (log.status == GeneralAttendanceStatus.OPEN) StatusExpiringContainer
            else StatusPresentContainer
          val statusFg =
            if (log.status == GeneralAttendanceStatus.OPEN) StatusExpiring else StatusPresent
          AcademyLuxuryCard(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = log.studentName.get(state.language),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                val timeText =
                  if (!log.checkOutTime.isNullOrBlank()) "${log.checkInTime} → ${log.checkOutTime}"
                  else log.checkInTime
                val subtitle =
                  listOfNotNull(log.courseName?.get(state.language), timeText)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                Text(
                  text = subtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              StatusBadge(
                text = statusLabel,
                textColor = statusFg,
                backgroundColor = statusBg,
              )
            }
          }
        }
      }

      // 6. Course Attendance Records
      if (summary.courseAttendance.isNotEmpty()) {
        item {
          SummarySectionTitle(
            title = strings.attendanceModeCourses,
            icon = Icons.Rounded.FactCheck,
            accent = accentColor,
          )
        }
        items(summary.courseAttendance, key = { "att_${it.recordId}" }) { rec ->
          val (label, fg, bg) =
            when (rec.status) {
              AttendanceStatus.PRESENT -> Triple(strings.statusPresent, StatusPresent, StatusPresentContainer)
              AttendanceStatus.LATE -> Triple(strings.statusLate, StatusLate, StatusLateContainer)
              AttendanceStatus.ABSENT -> Triple(strings.statusAbsent, StatusAbsent, StatusAbsentContainer)
              AttendanceStatus.PENDING -> Triple(strings.statusPendingLabel, StatusExpiring, StatusExpiringContainer)
            }
          AcademyLuxuryCard(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = rec.studentName.get(state.language),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text =
                    listOf(rec.courseTitle.get(state.language), rec.checkInTime)
                      .filter { it.isNotBlank() }
                      .joinToString(" • "),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              StatusBadge(text = label, textColor = fg, backgroundColor = bg)
            }
          }
        }
      }

      // 7. Class Sessions
      if (summary.sessions.isNotEmpty()) {
        item {
          SummarySectionTitle(
            title = strings.dailySummarySessionsLabel,
            icon = Icons.Rounded.CalendarMonth,
            accent = accentColor,
          )
        }
        items(summary.sessions, key = { "ses_${it.sessionId}" }) { ses ->
          val (statusText, fg, bg) =
            when (ses.status) {
              ActualClassSessionStatus.EXECUTED -> Triple(strings.executedBadge, StatusPresent, StatusPresentContainer)
              ActualClassSessionStatus.SCHEDULED -> Triple(strings.scheduledBadge, StatusExpiring, StatusExpiringContainer)
              ActualClassSessionStatus.MODIFIED -> Triple(strings.modifiedBadge, StatusLate, StatusLateContainer)
              ActualClassSessionStatus.CANCELLED -> Triple(strings.cancelledBadge, StatusAbsent, StatusAbsentContainer)
            }
          val timeRange =
            TimeFormatUtils.formatTimeRange(
              startMinuteOfDay = ses.startMinuteOfDay,
              endMinuteOfDay = ses.endMinuteOfDay,
              format = state.timeDisplayFormat,
              language = state.language,
            )
          AcademyLuxuryCard(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = ses.courseTitle.get(state.language),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text =
                    listOf(
                      ses.coachName.get(state.language),
                      ses.hall.get(state.language),
                      timeRange,
                    ).filter { it.isNotBlank() }.joinToString(" • "),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              StatusBadge(text = statusText, textColor = fg, backgroundColor = bg)
            }
          }
        }
      }

      // 8. Updates, Requests, Visible Notes (never adminNotes), Stories & Achievements
      if (summary.updates.isNotEmpty()) {
        item {
          SummarySectionTitle(
            title = strings.dailySummaryUpdatesSection,
            icon = Icons.Rounded.NotificationsActive,
            accent = accentColor,
          )
        }
        items(summary.updates, key = { it.id }) { upd ->
          AcademyLuxuryCard(
            modifier = Modifier.fillMaxWidth().testTag("daily_summary_update_${upd.id}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = upd.title.get(state.language),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (upd.subtitle.get(state.language).isNotBlank()) {
                  Text(
                    text = upd.subtitle.get(state.language),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              Spacer(modifier = Modifier.width(8.dp))
              StatusBadge(
                text = upd.badge.get(state.language),
                textColor = if (tokens.isBlackGold) GoldBright else MaterialTheme.colorScheme.primary,
                backgroundColor = accentColor.copy(alpha = 0.14f),
              )
            }
          }
        }
      }
    }
  }

  if (showDatePicker) {
    UnifiedDatePickerDialog(
      initialDateIso = summary.dateIso,
      maxDateIso = todayIso,
      language = state.language,
      strings = strings,
      title = strings.pickSummaryDateTitle,
      confirmText = strings.searchShowSummaryAction,
      onDismiss = { showDatePicker = false },
      onConfirm = { pickedIso ->
        showDatePicker = false
        onSelectDate(DailyAcademySummaryCalculator.clampToTodayIso(pickedIso, todayIso))
      },
    )
  }
}

@Composable
private fun SummaryKpiTile(
  label: String,
  value: String,
  icon: ImageVector,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  AcademyLuxuryCard(modifier = modifier) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier
            .size(38.dp)
            .background(color = accent.copy(alpha = 0.15f), shape = RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = value,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = accent,
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun SummarySectionTitle(
  title: String,
  icon: ImageVector,
  accent: Color,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onBackground,
    )
  }
}

@Composable
private fun DailyFinanceSectionCard(
  finance: DailyFinancialSummary,
  strings: AppStrings,
  language: AppLanguage,
  accentColor: Color,
) {
  AcademyLuxuryCard(
    modifier = Modifier.fillMaxWidth().testTag("daily_summary_finance_section"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.AccountBalanceWallet,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = strings.dailySummaryFinanceSection,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = strings.totalIncomeLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = formatMoney(finance.totalIncome, finance.currencySymbol),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = StatusPresent,
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = strings.totalExpensesLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = formatMoney(finance.totalExpenses + finance.totalCoachPayouts, finance.currencySymbol),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = StatusAbsent,
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = strings.netBalanceLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = formatMoney(finance.netBalance, finance.currencySymbol),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = accentColor,
          )
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
      finance.entries.forEach { entry ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = entry.title.get(language),
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Medium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = entry.category.get(language),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          val prefix = if (entry.type == TransactionType.INCOME) "+" else "-"
          val amtColor = if (entry.type == TransactionType.INCOME) StatusPresent else StatusAbsent
          Text(
            text = "$prefix${formatMoney(entry.amount, entry.currencySymbol)}",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = amtColor,
          )
        }
      }
    }
  }
}
