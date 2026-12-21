package com.example.ui.screens.manager

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.RegistrationDateCalculator
import com.example.localization.AppStrings
import com.example.model.CoachAccrual
import com.example.model.CoachAccrualSourceType
import com.example.model.CoachAccrualStatus
import com.example.model.CoachAgreementEditMode
import com.example.model.CoachFinanceException
import com.example.model.CoachFinancialAgreement
import com.example.model.CoachPaymentType
import com.example.model.CoachPayout
import com.example.model.CoachRewardOrGift
import com.example.model.CoachRewardType
import com.example.model.PaymentMethod
import com.example.model.RewardDeliveryStatus
import com.example.model.generateOpaqueId
import com.example.ui.components.AthleticGoldAvatar
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatMoney
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentContainer
import com.example.ui.theme.StatusExpiring
import com.example.ui.theme.StatusExpiringContainer
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentContainer
import com.example.ui.viewmodel.AcademyUiState
import java.time.YearMonth
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CoachFinanceScreen(
  state: AcademyUiState,
  strings: AppStrings,
  initialCoachId: String? = null,
  onSaveAgreement:
    suspend (
      existingAgreementId: String?,
      coachId: String,
      paymentType: CoachPaymentType,
      monthlyFixedAmount: Int,
      percentageBps: Int,
      perSessionAmount: Int,
      eligibleCourseIds: List<String>,
      startDateIso: String,
      endDateIso: String,
      notes: String,
      editMode: CoachAgreementEditMode,
      confirmRecalculate: Boolean,
      recalculatePeriodKey: String?,
    ) -> Result<Any?> = { _, _, _, _, _, _, _, _, _, _, _, _, _ ->
    Result.failure(IllegalStateException("Agreement handler unavailable"))
  },
  onCalculateAccruals:
    suspend (periodKey: String, periodStartIso: String, periodEndIso: String, coachIdFilter: String?) -> Result<List<CoachAccrual>> =
    { _, _, _, _ -> Result.failure(IllegalStateException("Accrual handler unavailable")) },
  onApproveAccrual: suspend (accrualId: String) -> Result<CoachAccrual> = {
    Result.failure(IllegalStateException("Approve accrual unavailable"))
  },
  onLockAccrual: suspend (accrualId: String) -> Result<CoachAccrual> = {
    Result.failure(IllegalStateException("Lock accrual unavailable"))
  },
  onAddPostLockAdjustment: suspend (accrualId: String, deltaAmount: Int, reason: String) -> Result<CoachAccrual> = { _, _, _ ->
    Result.failure(IllegalStateException("Adjustment unavailable"))
  },
  onRecordPayout:
    suspend (
      accrualId: String,
      amount: Int,
      paymentMethod: PaymentMethod,
      payoutDateIso: String,
      idempotencyKey: String,
      notes: String,
    ) -> Result<CoachPayout> = { _, _, _, _, _, _ ->
    Result.failure(IllegalStateException("Payout unavailable"))
  },
  onSaveRewardOrGift:
    suspend (
      coachId: String,
      rewardType: CoachRewardType,
      title: String,
      description: String,
      estimatedValue: Int?,
      awardDateIso: String,
      reason: String,
      notes: String,
      markDeliveredNow: Boolean,
    ) -> Result<CoachRewardOrGift> = { _, _, _, _, _, _, _, _, _ ->
    Result.failure(IllegalStateException("Reward handler unavailable"))
  },
  onMarkRewardDelivered: suspend (rewardId: String, deliveredDateIso: String) -> Result<CoachRewardOrGift> = { _, _ ->
    Result.failure(IllegalStateException("Deliver handler unavailable"))
  },
  onCancelAndDeleteReward: suspend (rewardId: String, reason: String) -> Result<Unit> = { _, _ ->
    Result.failure(IllegalStateException("Cancel reward handler unavailable"))
  },
  modifier: Modifier = Modifier,
) {
  if (!state.permissions.canViewFinance || !state.permissions.canManageFinance) {
    Box(
      modifier = modifier.fillMaxSize().padding(24.dp).testTag("coach_finance_restricted"),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = strings.coachFinanceErrorMessage(com.example.model.CoachFinanceErrorCode.PERMISSION_DENIED),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.error,
      )
    }
    return
  }

  val scope = rememberCoroutineScope()
  val currency = state.profile.currencySymbol
  val centerCoaches =
    remember(state.coaches, state.activeCenterId) {
      state.coaches.filter { state.activeCenterId.isBlank() || it.centerId == state.activeCenterId }
    }
  var isCoachBound by remember(initialCoachId) { mutableStateOf(!initialCoachId.isNullOrBlank()) }
  var selectedCoachFilter by remember(initialCoachId) {
    mutableStateOf(initialCoachId?.takeIf { it.isNotBlank() })
  }
  var coachDropdownExpanded by remember { mutableStateOf(false) }
  var coachSearchQuery by remember { mutableStateOf("") }
  var periodKey by remember { mutableStateOf(RegistrationDateCalculator.todayIso().take(7)) }
  var activeTab by remember { mutableIntStateOf(0) } // 0=Accruals, 1=Agreements, 2=Rewards

  var showAgreementDialog by remember { mutableStateOf(false) }
  var agreementDialogTarget by remember { mutableStateOf<CoachFinancialAgreement?>(null) }
  var showRewardDialog by remember { mutableStateOf(false) }
  var showPeriodPickerDialog by remember { mutableStateOf(false) }
  var showRecalcConfirmDialog by remember { mutableStateOf(false) }
  var cancelRewardTarget by remember { mutableStateOf<CoachRewardOrGift?>(null) }
  var cancelRewardReason by remember { mutableStateOf("") }
  var payoutTargetAccrual by remember { mutableStateOf<CoachAccrual?>(null) }
  var adjustTargetAccrual by remember { mutableStateOf<CoachAccrual?>(null) }
  var detailAccrual by remember { mutableStateOf<CoachAccrual?>(null) }
  var detailAgreement by remember { mutableStateOf<CoachFinancialAgreement?>(null) }
  var detailReward by remember { mutableStateOf<CoachRewardOrGift?>(null) }

  var feedbackMsg by remember { mutableStateOf<String?>(null) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  val filteredAccruals =
    remember(state.coachAccruals, selectedCoachFilter, periodKey, state.activeCenterId) {
      state.coachAccruals.filter { acc ->
        (state.activeCenterId.isBlank() || acc.centerId == state.activeCenterId) &&
          (selectedCoachFilter == null || acc.coachId == selectedCoachFilter) &&
          (periodKey.isBlank() || acc.periodKey.startsWith(periodKey.trim()))
      }
    }
  val filteredAgreements =
    remember(state.coachAgreements, selectedCoachFilter, state.activeCenterId) {
      state.coachAgreements.filter { ag ->
        (state.activeCenterId.isBlank() || ag.centerId == state.activeCenterId) &&
          (selectedCoachFilter == null || ag.coachId == selectedCoachFilter)
      }
    }
  val filteredRewards =
    remember(state.coachRewards, selectedCoachFilter, state.activeCenterId) {
      state.coachRewards.filter { rw ->
        (state.activeCenterId.isBlank() || rw.centerId == state.activeCenterId) &&
          (selectedCoachFilter == null || rw.coachId == selectedCoachFilter)
      }
    }

  val totalPayables = filteredAccruals.sumOf { it.remainingAmount }
  val totalPaidOut = filteredAccruals.sumOf { it.paidAmount }
  val nonCashRewardsCount = filteredRewards.count { !it.rewardType.isCashAffecting }
  val selectedCoachObj = remember(centerCoaches, selectedCoachFilter) {
    centerCoaches.firstOrNull { it.coachId == selectedCoachFilter }
  }
  val coachPickerDisplayLabel =
    selectedCoachObj?.name?.get(state.language)
      ?: "${strings.coachPickerAllCoachesOption} (${centerCoaches.size})"

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("coach_finance_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 1. Coach Selection & Financial Summary Header
    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = strings.coachFinanceTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = strings.coachFinanceSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          if (isCoachBound && selectedCoachFilter != null) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
              modifier = Modifier.fillMaxWidth().testTag("coach_finance_bound_banner"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  AthleticGoldAvatar(
                    photoUri = selectedCoachObj?.photoUri,
                    displayName = selectedCoachObj?.name?.get(state.language) ?: selectedCoachFilter.orEmpty(),
                    size = 36.dp,
                    borderWidth = 2.dp,
                  )
                  Column {
                    Text(
                      text = selectedCoachObj?.name?.get(state.language) ?: selectedCoachFilter.orEmpty(),
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = strings.boundCoachFilterNotice,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                TextButton(
                  onClick = {
                    isCoachBound = false
                    selectedCoachFilter = null
                    coachSearchQuery = ""
                  },
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("coach_finance_clear_bound_btn"),
                ) {
                  Text(strings.clearCoachFilterAction)
                }
              }
            }
          } else {
            val matchingCoaches =
              remember(centerCoaches, coachSearchQuery) {
                val q = coachSearchQuery.trim().lowercase()
                if (q.isEmpty()) centerCoaches
                else {
                  centerCoaches.filter { c ->
                    c.name.ar.lowercase().contains(q) ||
                      c.name.tr.lowercase().contains(q) ||
                      c.specialty.name.lowercase().contains(q) ||
                      c.coachId.lowercase().contains(q)
                  }
                }
              }
            ExposedDropdownMenuBox(
              expanded = coachDropdownExpanded,
              onExpandedChange = {
                coachDropdownExpanded = !coachDropdownExpanded
                if (!coachDropdownExpanded) coachSearchQuery = ""
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              OutlinedTextField(
                value = if (coachDropdownExpanded) coachSearchQuery else coachPickerDisplayLabel,
                onValueChange = {
                  coachSearchQuery = it
                  coachDropdownExpanded = true
                },
                readOnly = false,
                label = { Text(strings.coachFinanceCoachSectionTitle) },
                placeholder = { Text(strings.coachPickerSearchLabel) },
                leadingIcon = {
                  if (selectedCoachObj != null) {
                    AthleticGoldAvatar(
                      photoUri = selectedCoachObj.photoUri,
                      displayName = selectedCoachObj.name.get(state.language),
                      size = 28.dp,
                      borderWidth = 1.5.dp,
                    )
                  } else {
                    Icon(Icons.Rounded.Search, contentDescription = null)
                  }
                },
                trailingIcon = {
                  ExposedDropdownMenuDefaults.TrailingIcon(expanded = coachDropdownExpanded)
                },
                singleLine = true,
                modifier =
                  Modifier.fillMaxWidth()
                    .menuAnchor()
                    .testTag("coach_finance_coach_dropdown"),
              )
              ExposedDropdownMenu(
                expanded = coachDropdownExpanded,
                onDismissRequest = {
                  coachDropdownExpanded = false
                  coachSearchQuery = ""
                },
              ) {
                DropdownMenuItem(
                  text = { Text("${strings.coachPickerAllCoachesOption} (${centerCoaches.size})") },
                  onClick = {
                    selectedCoachFilter = null
                    coachSearchQuery = ""
                    coachDropdownExpanded = false
                  },
                  modifier = Modifier.testTag("coach_finance_filter_ALL"),
                )
                matchingCoaches.forEach { coach ->
                  DropdownMenuItem(
                    leadingIcon = {
                      AthleticGoldAvatar(
                        photoUri = coach.photoUri,
                        displayName = coach.name.get(state.language),
                        size = 30.dp,
                        borderWidth = 1.5.dp,
                      )
                    },
                    text = {
                      Column {
                        Text(coach.name.get(state.language), fontWeight = FontWeight.SemiBold)
                        val spec = coach.specialty.name
                        if (spec.isNotBlank()) {
                          Text(
                            text = spec,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                      }
                    },
                    onClick = {
                      selectedCoachFilter = coach.coachId
                      coachSearchQuery = ""
                      coachDropdownExpanded = false
                    },
                    modifier = Modifier.testTag("coach_finance_filter_${coach.coachId}"),
                  )
                }
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(strings.totalCoachPayablesLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(
                text = formatMoney(totalPayables, currency),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = StatusExpiring,
                modifier = Modifier.testTag("coach_finance_total_payables"),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(strings.totalCoachPaidLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(
                text = formatMoney(totalPaidOut, currency),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = StatusPresent,
                modifier = Modifier.testTag("coach_finance_total_paid"),
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(strings.nonCashRewardsCountLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(
                text = nonCashRewardsCount.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }
          }
          Text(
            text = strings.unpaidLiabilityNote,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = strings.nonCashLedgerNote,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    if (feedbackMsg != null) {
      item {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = StatusPresentContainer,
          modifier = Modifier.fillMaxWidth().testTag("coach_finance_feedback"),
        ) {
          Text(
            text = feedbackMsg.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = StatusPresent,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(12.dp),
          )
        }
      }
    }
    if (errorMsg != null) {
      item {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = StatusAbsentContainer,
          modifier = Modifier.fillMaxWidth().testTag("coach_finance_error"),
        ) {
          Text(
            text = errorMsg.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = StatusAbsent,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(12.dp),
          )
        }
      }
    }

    // 2. Month + Year Period Picker & Calculate Action
    item {
      val currentYm =
        remember(periodKey) {
          runCatching { YearMonth.parse(periodKey.trim()) }
            .getOrElse { YearMonth.parse(RegistrationDateCalculator.todayIso().take(7)) }
        }
      val displayMonthName = strings.monthNames.getOrElse(currentYm.monthValue - 1) { currentYm.monthValue.toString() }
      val periodReadableLabel = "$displayMonthName ${currentYm.year}"
      val hasExistingAccrualsForPeriod =
        filteredAccruals.any { it.sourceType != CoachAccrualSourceType.CASH_BONUS }

      fun runCalculate() {
        errorMsg = null
        val cleanKey = String.format(Locale.US, "%04d-%02d", currentYm.year, currentYm.monthValue)
        val startIso = currentYm.atDay(1).toString()
        val endIso = currentYm.atEndOfMonth().toString()
        scope.launch {
          onCalculateAccruals(cleanKey, startIso, endIso, selectedCoachFilter).fold(
            onSuccess = { list -> feedbackMsg = "${strings.calculateAccrualsAction}: ${list.size}" },
            onFailure = { err ->
              errorMsg =
                (err as? CoachFinanceException)?.let { strings.coachFinanceErrorMessage(it.code) }
                  ?: strings.errorGenericOperation
            },
          )
        }
      }

      Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            IconButton(
              onClick = {
                val prev = currentYm.minusMonths(1)
                periodKey = String.format(Locale.US, "%04d-%02d", prev.year, prev.monthValue)
              },
              modifier = Modifier.testTag("coach_finance_period_prev_btn"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = strings.selectPeriodTitle,
                tint = GoldPrimary,
              )
            }
            Surface(
              onClick = { showPeriodPickerDialog = true },
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
              border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
              modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("coach_finance_period_input"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
              ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = periodReadableLabel,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            IconButton(
              onClick = {
                val next = currentYm.plusMonths(1)
                periodKey = String.format(Locale.US, "%04d-%02d", next.year, next.monthValue)
              },
              modifier = Modifier.testTag("coach_finance_period_next_btn"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = strings.selectPeriodTitle,
                tint = GoldPrimary,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedButton(
              onClick = {
                periodKey = RegistrationDateCalculator.todayIso().take(7)
              },
              border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
              modifier = Modifier.heightIn(min = 48.dp).testTag("coach_finance_current_month_btn"),
            ) {
              Icon(Icons.Rounded.Today, contentDescription = null, modifier = Modifier.size(16.dp), tint = GoldPrimary)
              Spacer(modifier = Modifier.width(4.dp))
              Text(strings.currentMonthAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Button(
              onClick = {
                if (hasExistingAccrualsForPeriod) {
                  showRecalcConfirmDialog = true
                } else {
                  runCalculate()
                }
              },
              modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("coach_finance_calc_accruals_btn"),
            ) {
              Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(strings.calculateAccrualsAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        }
      }

      if (showPeriodPickerDialog) {
        var pickerYear by remember(currentYm) { mutableIntStateOf(currentYm.year) }
        AlertDialog(
          onDismissRequest = { showPeriodPickerDialog = false },
          title = { Text(strings.selectPeriodTitle, fontWeight = FontWeight.Bold) },
          text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                IconButton(onClick = { pickerYear-- }) {
                  Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null)
                }
                Text(pickerYear.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                IconButton(onClick = { pickerYear++ }) {
                  Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                }
              }
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (rowIdx in 0 until 4) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    for (colIdx in 0 until 3) {
                      val monthNum = rowIdx * 3 + colIdx + 1
                      val isSelected = pickerYear == currentYm.year && monthNum == currentYm.monthValue
                      val mLabel = strings.monthNames.getOrElse(monthNum - 1) { monthNum.toString() }
                      Surface(
                        onClick = {
                          periodKey = String.format(Locale.US, "%04d-%02d", pickerYear, monthNum)
                          showPeriodPickerDialog = false
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) GoldPrimary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, if (isSelected) GoldPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                      ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
                          Text(
                            text = mLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          },
          confirmButton = {
            TextButton(onClick = { showPeriodPickerDialog = false }) { Text(strings.closeLabel) }
          },
        )
      }

      if (showRecalcConfirmDialog) {
        AlertDialog(
          onDismissRequest = { showRecalcConfirmDialog = false },
          title = { Text(strings.recalculateWarningTitle, fontWeight = FontWeight.Bold) },
          text = { Text(strings.recalculateWarningMessage, style = MaterialTheme.typography.bodyMedium) },
          confirmButton = {
            Button(
              onClick = {
                showRecalcConfirmDialog = false
                runCalculate()
              },
              modifier = Modifier.testTag("coach_finance_recalc_confirm_btn"),
            ) {
              Text(strings.recalculateConfirmAction)
            }
          },
          dismissButton = {
            TextButton(onClick = { showRecalcConfirmDialog = false }) { Text(strings.cancelLabel) }
          },
        )
      }
    }

    // 3. Single-Row Balanced Financial Section Tabs (المستحقات | الاتفاقيات | المكافآت والهدايا)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          val tabs =
            listOf(
              Triple(0, "${strings.accrualsTabLabel} (${filteredAccruals.size})", "coach_finance_tab_accruals"),
              Triple(1, "${strings.agreementsTabLabel} (${filteredAgreements.size})", "coach_finance_tab_agreements"),
              Triple(2, "${strings.rewardsTabLabel} (${filteredRewards.size})", "coach_finance_tab_rewards"),
            )
          tabs.forEach { (idx, label, tag) ->
            val selected = activeTab == idx
            Surface(
              onClick = { activeTab = idx },
              shape = RoundedCornerShape(12.dp),
              color = if (selected) GoldPrimary else MaterialTheme.colorScheme.surface,
              border =
                BorderStroke(
                  1.dp,
                  if (selected) GoldPrimary else GoldPrimary.copy(alpha = 0.35f),
                ),
              modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag(tag),
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }
        }
        val activeSectionTitle =
          when (activeTab) {
            0 -> strings.coachFinanceAccrualsSectionTitle
            1 -> strings.coachFinanceAgreementsSectionTitle
            else -> strings.coachFinanceRewardsSectionTitle
          }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = activeSectionTitle,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = strings.tapItemForDetailsHint,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    when (activeTab) {
      0 -> {
        if (filteredAccruals.isEmpty()) {
          item {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = strings.noPaymentsYet,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(18.dp),
              )
            }
          }
        } else {
          // Per-Course Dues Breakdown + Separate Rewards + Overall Coach Total
          item {
            val regularAccruals = filteredAccruals.filter { it.sourceType != CoachAccrualSourceType.CASH_BONUS }
            val rewardAccruals = filteredAccruals.filter { it.sourceType == CoachAccrualSourceType.CASH_BONUS }
            val byCourse = regularAccruals.filter { !it.courseId.isNullOrBlank() }.groupBy { it.courseId!! }
            val unlinkedRegular = regularAccruals.filter { it.courseId.isNullOrBlank() }

            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
              modifier = Modifier.fillMaxWidth().testTag("coach_finance_course_breakdown_card"),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = strings.courseDuesBreakdownTitle,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = GoldPrimary,
                )
                byCourse.forEach { (courseId, list) ->
                  val cTitle =
                    state.courses.firstOrNull { it.id == courseId }?.title?.get(state.language) ?: courseId
                  val sumNet = list.sumOf { it.netPayableAmount }
                  val sumRem = list.sumOf { it.remainingAmount }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = cTitle,
                      style = MaterialTheme.typography.bodySmall,
                      fontWeight = FontWeight.SemiBold,
                      modifier = Modifier.weight(1f),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${formatMoney(sumNet, currency)} (${strings.remainingLabel}: ${formatMoney(sumRem, currency)})",
                      style = MaterialTheme.typography.labelMedium,
                      color = if (sumRem > 0) StatusExpiring else StatusPresent,
                    )
                  }
                }
                if (unlinkedRegular.isNotEmpty()) {
                  val sumNet = unlinkedRegular.sumOf { it.netPayableAmount }
                  val sumRem = unlinkedRegular.sumOf { it.remainingAmount }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(strings.generalFixedOrOtherLabel, style = MaterialTheme.typography.bodySmall)
                    Text(
                      text = "${formatMoney(sumNet, currency)} (${strings.remainingLabel}: ${formatMoney(sumRem, currency)})",
                      style = MaterialTheme.typography.labelMedium,
                      color = if (sumRem > 0) StatusExpiring else StatusPresent,
                    )
                  }
                }
                if (rewardAccruals.isNotEmpty()) {
                  val sumRewardNet = rewardAccruals.sumOf { it.netPayableAmount }
                  val sumRewardRem = rewardAccruals.sumOf { it.remainingAmount }
                  HorizontalDivider()
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = strings.rewardsSeparateSummaryLabel,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                      text = "${formatMoney(sumRewardNet, currency)} (${strings.remainingLabel}: ${formatMoney(sumRewardRem, currency)})",
                      style = MaterialTheme.typography.labelMedium,
                      color = if (sumRewardRem > 0) StatusExpiring else StatusPresent,
                    )
                  }
                }
                HorizontalDivider(color = GoldPrimary.copy(alpha = 0.45f))
                val grandTotalNet = filteredAccruals.sumOf { it.netPayableAmount }
                val grandTotalRem = filteredAccruals.sumOf { it.remainingAmount }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = strings.coachGrandTotalLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "${formatMoney(grandTotalNet, currency)} • ${strings.remainingLabel}: ${formatMoney(grandTotalRem, currency)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = GoldPrimary,
                    modifier = Modifier.testTag("coach_finance_grand_total"),
                  )
                }
              }
            }
          }

          items(filteredAccruals, key = { it.accrualId }) { accrual ->
            val coachName =
              centerCoaches.firstOrNull { it.coachId == accrual.coachId }?.name?.get(state.language)
                ?: accrual.coachId
            val statusVisual =
              when (accrual.status) {
                CoachAccrualStatus.PAID -> Triple(accrual.status.name, StatusPresent, StatusPresentContainer)
                CoachAccrualStatus.PARTIALLY_PAID,
                CoachAccrualStatus.LOCKED -> Triple(accrual.status.name, StatusExpiring, StatusExpiringContainer)
                CoachAccrualStatus.APPROVED -> Triple(accrual.status.name, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                CoachAccrualStatus.DRAFT -> Triple(accrual.status.name, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
              }

            Card(
              onClick = { detailAccrual = accrual },
              shape = MaterialTheme.shapes.large,
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
              modifier = Modifier.fillMaxWidth().testTag("accrual_card_${accrual.accrualId}"),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(text = coachName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                      text = "${accrual.periodKey} • ${accrual.description.get(state.language)}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  StatusBadge(
                    text = statusVisual.first,
                    textColor = statusVisual.second,
                    backgroundColor = statusVisual.third,
                  )
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = "${strings.totalBilledLabel}: ${formatMoney(accrual.netPayableAmount, currency)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "${strings.paidLabel}: ${formatMoney(accrual.paidAmount, currency)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = StatusPresent,
                  )
                  Text(
                    text = "${strings.remainingLabel}: ${formatMoney(accrual.remainingAmount, currency)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = StatusExpiring,
                    fontWeight = FontWeight.Bold,
                  )
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  if (accrual.status == CoachAccrualStatus.DRAFT) {
                    OutlinedButton(
                      onClick = {
                        scope.launch {
                          onApproveAccrual(accrual.accrualId)
                            .onSuccess { feedbackMsg = strings.approveAccrualAction }
                            .onFailure { err -> errorMsg = (err as? CoachFinanceException)?.let { strings.coachFinanceErrorMessage(it.code) } }
                        }
                      },
                      modifier = Modifier.testTag("accrual_approve_${accrual.accrualId}"),
                    ) {
                      Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(strings.approveAccrualAction)
                    }
                  }
                  if (accrual.status == CoachAccrualStatus.DRAFT || accrual.status == CoachAccrualStatus.APPROVED) {
                    OutlinedButton(
                      onClick = {
                        scope.launch {
                          onLockAccrual(accrual.accrualId)
                            .onSuccess { feedbackMsg = strings.lockAccrualAction }
                            .onFailure { err -> errorMsg = (err as? CoachFinanceException)?.let { strings.coachFinanceErrorMessage(it.code) } }
                        }
                      },
                      modifier = Modifier.testTag("accrual_lock_${accrual.accrualId}"),
                    ) {
                      Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(strings.lockAccrualAction)
                    }
                  }
                  if (accrual.status == CoachAccrualStatus.LOCKED || accrual.status == CoachAccrualStatus.PARTIALLY_PAID) {
                    OutlinedButton(
                      onClick = { adjustTargetAccrual = accrual },
                      modifier = Modifier.testTag("accrual_adjust_${accrual.accrualId}"),
                    ) {
                      Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(strings.adjustAfterLockAction)
                    }
                  }
                  if (accrual.remainingAmount > 0 &&
                    (accrual.status == CoachAccrualStatus.APPROVED ||
                      accrual.status == CoachAccrualStatus.LOCKED ||
                      accrual.status == CoachAccrualStatus.PARTIALLY_PAID)
                  ) {
                    Button(
                      onClick = { payoutTargetAccrual = accrual },
                      modifier = Modifier.testTag("accrual_payout_${accrual.accrualId}"),
                    ) {
                      Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(strings.recordPayoutAction)
                    }
                  }
                }
              }
            }
          }
        }
      }

      1 -> {
        item {
          Button(
            onClick = {
              agreementDialogTarget = null
              showAgreementDialog = true
            },
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("coach_finance_edit_agreement_btn"),
          ) {
            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.editAgreementAction)
          }
        }
        items(filteredAgreements, key = { it.agreementId }) { ag ->
          val coachName =
            centerCoaches.firstOrNull { it.coachId == ag.coachId }?.name?.get(state.language) ?: ag.coachId
          val isLocked =
            state.coachAccruals.any { it.agreementId == ag.agreementId && it.status != CoachAccrualStatus.DRAFT }
          val typeLabel =
            when (ag.paymentType) {
              CoachPaymentType.MONTHLY_FIXED -> strings.paymentTypeFixed
              CoachPaymentType.PERCENT_OF_RECEIVED -> strings.paymentTypePercent
              CoachPaymentType.PER_EXECUTED_SESSION -> strings.paymentTypePerSession
              CoachPaymentType.MIXED -> strings.paymentTypeMixed
            }
          Card(
            onClick = { detailAgreement = ag },
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth().testTag("agreement_card_${ag.agreementId}"),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(coachName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                  if (isLocked) {
                    Icon(
                      imageVector = Icons.Rounded.Lock,
                      contentDescription = strings.agreementLockedByAccrualNotice,
                      tint = StatusExpiring,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                  StatusBadge(
                    text = if (ag.isActive) strings.activeLabel else strings.courseStatusArchived,
                    textColor = if (ag.isActive) StatusPresent else MaterialTheme.colorScheme.onSurfaceVariant,
                    backgroundColor = if (ag.isActive) StatusPresentContainer else MaterialTheme.colorScheme.surfaceVariant,
                  )
                }
              }
              Text(typeLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
              val details =
                buildList {
                  if (ag.monthlyFixedAmount > 0) add("${strings.monthlyFixedAmountLabel}: ${formatMoney(ag.monthlyFixedAmount, currency)}")
                  if (ag.percentageBps > 0) add("${strings.percentageLabel}: ${ag.percentageDisplay}%")
                  if (ag.perSessionAmount > 0) add("${strings.perSessionAmountLabel}: ${formatMoney(ag.perSessionAmount, currency)}")
                }.joinToString(" • ")
              if (details.isNotBlank()) {
                Text(details, style = MaterialTheme.typography.bodySmall)
              }
              Text(
                text =
                  if (ag.eligibleCourseIds.isEmpty()) strings.allCoachCoursesOption
                  else "${strings.eligibleCoursesLabel}: ${ag.eligibleCourseIds.size}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      else -> {
        item {
          Button(
            onClick = { showRewardDialog = true },
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("coach_finance_grant_reward_btn"),
          ) {
            Icon(Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.grantRewardOrGiftAction)
          }
        }
        items(filteredRewards, key = { it.rewardId }) { reward ->
          val coachName =
            centerCoaches.firstOrNull { it.coachId == reward.coachId }?.name?.get(state.language) ?: reward.coachId
          val typeLabel =
            when (reward.rewardType) {
              CoachRewardType.FINANCIAL_INCENTIVE -> strings.rewardTypeFinancialIncentive
              CoachRewardType.FINANCIAL_BONUS -> strings.rewardTypeFinancialBonus
              CoachRewardType.HONORARY_AWARD -> strings.rewardTypeHonoraryAward
              CoachRewardType.IN_KIND_GIFT -> strings.rewardTypeInKindGift
            }
          Card(
            onClick = { detailReward = reward },
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth().testTag("reward_card_${reward.rewardId}"),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(reward.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                StatusBadge(
                  text =
                    if (reward.deliveryStatus == RewardDeliveryStatus.DELIVERED) strings.deliveredBadge
                    else strings.pendingDeliveryBadge,
                  textColor =
                    if (reward.deliveryStatus == RewardDeliveryStatus.DELIVERED) StatusPresent
                    else StatusExpiring,
                  backgroundColor =
                    if (reward.deliveryStatus == RewardDeliveryStatus.DELIVERED) StatusPresentContainer
                    else StatusExpiringContainer,
                )
              }
              Text(
                text = "$coachName • $typeLabel • ${reward.awardDateIso}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              reward.estimatedValue?.let { v ->
                Text(
                  text = formatMoney(v, currency),
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (reward.deliveryStatus == RewardDeliveryStatus.PENDING) {
                  OutlinedButton(
                    onClick = {
                      scope.launch {
                        onMarkRewardDelivered(reward.rewardId, RegistrationDateCalculator.todayIso())
                          .onSuccess { feedbackMsg = strings.deliveredBadge }
                          .onFailure { err -> errorMsg = (err as? CoachFinanceException)?.let { strings.coachFinanceErrorMessage(it.code) } }
                      }
                    },
                    modifier = Modifier.testTag("reward_deliver_${reward.rewardId}"),
                  ) {
                    Text(strings.markDeliveredAction)
                  }
                }
                OutlinedButton(
                  onClick = {
                    cancelRewardReason = ""
                    cancelRewardTarget = reward
                  },
                  border = BorderStroke(1.dp, StatusAbsent.copy(alpha = 0.6f)),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusAbsent),
                  modifier = Modifier.testTag("reward_cancel_${reward.rewardId}"),
                ) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(strings.cancelRewardAction)
                }
              }
            }
          }
        }
      }
    }
  }

  detailAccrual?.let { acc ->
    val coachName = centerCoaches.firstOrNull { it.coachId == acc.coachId }?.name?.get(state.language) ?: acc.coachId
    val linkedPayouts = state.coachPayouts.filter { it.accrualId == acc.accrualId }
    val linkedAdjustments = state.coachAdjustments.filter { it.accrualId == acc.accrualId }
    AlertDialog(
      onDismissRequest = { detailAccrual = null },
      title = { Text(coachName, fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("${acc.periodKey} • ${acc.status.name}", fontWeight = FontWeight.SemiBold)
          Text(acc.description.get(state.language), style = MaterialTheme.typography.bodySmall)
          HorizontalDivider()
          Text("${strings.grossEarnedLabel}: ${formatMoney(acc.grossAmount, currency)}")
          Text("${strings.adjustmentsLabel}: ${formatMoney(acc.adjustedNetAmount, currency)}")
          Text("${strings.netPayableLabel}: ${formatMoney(acc.netPayableAmount, currency)}", fontWeight = FontWeight.Bold)
          Text("${strings.paidLabel}: ${formatMoney(acc.paidAmount, currency)}", color = StatusPresent)
          Text("${strings.remainingLabel}: ${formatMoney(acc.remainingAmount, currency)}", color = StatusExpiring)
          if (linkedPayouts.isNotEmpty()) {
            HorizontalDivider()
            Text("${strings.payoutsHistoryHeader} (${linkedPayouts.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            linkedPayouts.take(5).forEach { pay ->
              Text("${pay.payoutDateIso}: ${formatMoney(pay.amount, currency)} (${pay.paymentMethod.name})", style = MaterialTheme.typography.bodySmall)
            }
          }
          if (linkedAdjustments.isNotEmpty()) {
            HorizontalDivider()
            Text("${strings.adjustmentsHistoryHeader} (${linkedAdjustments.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            linkedAdjustments.take(5).forEach { adj ->
              Text("${formatMoney(adj.deltaAmount, currency)} — ${adj.reason}", style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { detailAccrual = null }) { Text(strings.closeLabel) }
      },
      modifier = Modifier.testTag("coach_finance_item_detail_dialog"),
    )
  }

  detailAgreement?.let { ag ->
    val coachName = centerCoaches.firstOrNull { it.coachId == ag.coachId }?.name?.get(state.language) ?: ag.coachId
    val isLocked = state.coachAccruals.any { it.agreementId == ag.agreementId && it.status != CoachAccrualStatus.DRAFT }
    AlertDialog(
      onDismissRequest = { detailAgreement = null },
      title = { Text(coachName, fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("${strings.courseStartDateLabel}: ${ag.startDateIso}", style = MaterialTheme.typography.bodySmall)
          if (ag.endDateIso.isNotBlank()) {
            Text("${strings.courseEndDateLabel}: ${ag.endDateIso}", style = MaterialTheme.typography.bodySmall)
          }
          if (ag.monthlyFixedAmount > 0) {
            Text("${strings.monthlyFixedAmountLabel}: ${formatMoney(ag.monthlyFixedAmount, currency)}")
          }
          if (ag.percentageBps > 0) {
            Text("${strings.percentageLabel}: ${ag.percentageDisplay}%")
          }
          if (ag.perSessionAmount > 0) {
            Text("${strings.perSessionAmountLabel}: ${formatMoney(ag.perSessionAmount, currency)}")
          }
          val courseNames =
            if (ag.eligibleCourseIds.isEmpty()) strings.allCoachCoursesOption
            else ag.eligibleCourseIds.mapNotNull { id -> state.courses.firstOrNull { it.id == id }?.title?.get(state.language) }.joinToString(" • ").ifBlank { ag.eligibleCourseIds.size.toString() }
          Text("${strings.eligibleCoursesLabel}: $courseNames", style = MaterialTheme.typography.bodySmall)
          if (ag.notes.isNotBlank()) {
            Text("${strings.coachNotesLabel}: ${ag.notes}", style = MaterialTheme.typography.bodySmall)
          }
          if (isLocked) {
            Text(strings.agreementLockedByAccrualNotice, style = MaterialTheme.typography.labelSmall, color = StatusExpiring, fontWeight = FontWeight.SemiBold)
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            detailAgreement = null
            agreementDialogTarget = ag
            showAgreementDialog = true
          },
        ) {
          Text(strings.editAgreementAction)
        }
      },
      dismissButton = {
        TextButton(onClick = { detailAgreement = null }) { Text(strings.closeLabel) }
      },
      modifier = Modifier.testTag("coach_finance_item_detail_dialog"),
    )
  }

  detailReward?.let { rw ->
    val coachName = centerCoaches.firstOrNull { it.coachId == rw.coachId }?.name?.get(state.language) ?: rw.coachId
    AlertDialog(
      onDismissRequest = { detailReward = null },
      title = { Text(rw.title, fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(coachName, fontWeight = FontWeight.SemiBold)
          Text("${strings.newDateIsoLabel}: ${rw.awardDateIso}", style = MaterialTheme.typography.bodySmall)
          rw.estimatedValue?.let { v ->
            Text(formatMoney(v, currency), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
          }
          if (rw.reason.isNotBlank()) Text("${strings.rewardReasonLabel}: ${rw.reason}", style = MaterialTheme.typography.bodySmall)
          if (rw.description.isNotBlank()) Text("${strings.courseDescriptionLabel}: ${rw.description}", style = MaterialTheme.typography.bodySmall)
          if (rw.notes.isNotBlank()) Text("${strings.coachNotesLabel}: ${rw.notes}", style = MaterialTheme.typography.bodySmall)
        }
      },
      confirmButton = {
        TextButton(onClick = { detailReward = null }) { Text(strings.closeLabel) }
      },
      dismissButton = {
        TextButton(
          onClick = {
            detailReward = null
            cancelRewardReason = ""
            cancelRewardTarget = rw
          },
          colors = ButtonDefaults.textButtonColors(contentColor = StatusAbsent),
        ) {
          Text(strings.cancelRewardAction)
        }
      },
      modifier = Modifier.testTag("coach_finance_item_detail_dialog"),
    )
  }

  cancelRewardTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { cancelRewardTarget = null },
      title = { Text(strings.cancelRewardDialogTitle, fontWeight = FontWeight.Bold, color = StatusAbsent) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(target.title, fontWeight = FontWeight.SemiBold)
          Text(strings.cancelRewardWarning, style = MaterialTheme.typography.bodySmall)
          OutlinedTextField(
            value = cancelRewardReason,
            onValueChange = { cancelRewardReason = it },
            label = { Text(strings.cancelRewardReasonHint) },
            singleLine = false,
            maxLines = 3,
            modifier = Modifier.fillMaxWidth().testTag("cancel_reward_reason_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            scope.launch {
              onCancelAndDeleteReward(target.rewardId, cancelRewardReason.trim()).fold(
                onSuccess = {
                  feedbackMsg = strings.rewardCancelledDeletedMsg
                  errorMsg = null
                  cancelRewardTarget = null
                  cancelRewardReason = ""
                },
                onFailure = { err ->
                  errorMsg =
                    (err as? CoachFinanceException)?.let { strings.coachFinanceErrorMessage(it.code) }
                      ?: strings.errorGenericOperation
                },
              )
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = StatusAbsent),
          modifier = Modifier.testTag("cancel_reward_confirm_btn"),
        ) {
          Text(strings.confirmCancelDeleteAction)
        }
      },
      dismissButton = {
        TextButton(onClick = { cancelRewardTarget = null }) { Text(strings.cancelLabel) }
      },
      modifier = Modifier.testTag("cancel_reward_dialog"),
    )
  }

  if (showAgreementDialog) {
    CoachAgreementDialog(
      state = state,
      strings = strings,
      initialCoachId = agreementDialogTarget?.coachId ?: selectedCoachFilter,
      existingAgreementToEdit = agreementDialogTarget,
      isCoachLocked = isCoachBound && selectedCoachFilter != null,
      defaultPeriodKey = periodKey,
      onDismiss = {
        showAgreementDialog = false
        agreementDialogTarget = null
      },
      onSave = { coachId, type, fixed, bps, perSess, eligibleIds, startIso, endIso, notes, editMode, confirmRecalc, recalcPeriod ->
        scope.launch {
          onSaveAgreement(
            agreementDialogTarget?.agreementId,
            coachId,
            type,
            fixed,
            bps,
            perSess,
            eligibleIds,
            startIso,
            endIso,
            notes,
            editMode,
            confirmRecalc,
            recalcPeriod,
          ).fold(
            onSuccess = {
              feedbackMsg = strings.coachSavedSuccess
              errorMsg = null
              showAgreementDialog = false
              agreementDialogTarget = null
            },
            onFailure = { err ->
              errorMsg =
                (err as? CoachFinanceException)?.let { strings.coachFinanceErrorMessage(it.code) }
                  ?: strings.errorGenericOperation
            },
          )
        }
      },
      onSaveWithAgreementId = { existingId, coachId, type, fixed, bps, perSess, eligibleIds, startIso, endIso, notes, editMode, confirmRecalc, recalcPeriod ->
        scope.launch {
          onSaveAgreement(
            existingId,
            coachId,
            type,
            fixed,
            bps,
            perSess,
            eligibleIds,
            startIso,
            endIso,
            notes,
            editMode,
            confirmRecalc,
            recalcPeriod,
          ).fold(
            onSuccess = {
              feedbackMsg = strings.coachSavedSuccess
              errorMsg = null
              showAgreementDialog = false
              agreementDialogTarget = null
            },
            onFailure = { err ->
              errorMsg =
                (err as? CoachFinanceException)?.let { strings.coachFinanceErrorMessage(it.code) }
                  ?: strings.errorGenericOperation
            },
          )
        }
      },
    )
  }

  payoutTargetAccrual?.let { targetAccrual ->
    CoachPayoutDialog(
      accrual = targetAccrual,
      currencySymbol = currency,
      strings = strings,
      onDismiss = { payoutTargetAccrual = null },
      onConfirm = { amt, method, dateIso, notes ->
        scope.launch {
          onRecordPayout(
            targetAccrual.accrualId,
            amt,
            method,
            dateIso,
            generateOpaqueId("pay"),
            notes,
          ).fold(
            onSuccess = {
              feedbackMsg = strings.recordPayoutAction
              errorMsg = null
              payoutTargetAccrual = null
            },
            onFailure = { err ->
              errorMsg =
                (err as? CoachFinanceException)?.let { strings.coachFinanceErrorMessage(it.code) }
                  ?: strings.errorGenericOperation
            },
          )
        }
      },
    )
  }

  adjustTargetAccrual?.let { targetAccrual ->
    PostLockAdjustmentDialog(
      accrual = targetAccrual,
      strings = strings,
      onDismiss = { adjustTargetAccrual = null },
      onConfirm = { delta, reason ->
        scope.launch {
          onAddPostLockAdjustment(targetAccrual.accrualId, delta, reason).fold(
            onSuccess = {
              feedbackMsg = strings.adjustAfterLockAction
              errorMsg = null
              adjustTargetAccrual = null
            },
            onFailure = { err ->
              errorMsg =
                (err as? CoachFinanceException)?.let { strings.coachFinanceErrorMessage(it.code) }
                  ?: strings.errorGenericOperation
            },
          )
        }
      },
    )
  }

  if (showRewardDialog) {
    GrantRewardDialog(
      state = state,
      strings = strings,
      initialCoachId = selectedCoachFilter,
      onDismiss = { showRewardDialog = false },
      onConfirm = { coachId, rewardType, title, desc, estVal, dateIso, reason, notes, delivered ->
        scope.launch {
          onSaveRewardOrGift(coachId, rewardType, title, desc, estVal, dateIso, reason, notes, delivered).fold(
            onSuccess = {
              feedbackMsg = strings.grantRewardOrGiftAction
              errorMsg = null
              showRewardDialog = false
            },
            onFailure = { err ->
              errorMsg =
                (err as? CoachFinanceException)?.let { strings.coachFinanceErrorMessage(it.code) }
                  ?: strings.errorGenericOperation
            },
          )
        }
      },
    )
  }
}
