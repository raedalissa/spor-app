package com.example.ui.screens.manager

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.RegistrationDateCalculator
import com.example.domain.SubscriptionErrorCode
import com.example.domain.SubscriptionOperationException
import com.example.localization.AppStrings
import com.example.model.AppLanguage
import com.example.model.CourseListItem
import com.example.model.FinancialTransaction
import com.example.model.PaymentMethod
import com.example.model.ReceivableReferenceType
import com.example.model.RenewalSubmission
import com.example.model.RenewalType
import com.example.model.StandaloneReceivableSummary
import com.example.model.StudentListItem
import com.example.model.Subscription
import com.example.model.SubscriptionStatus
import com.example.model.TransactionStatus
import com.example.model.TransactionType
import com.example.model.computeStandaloneReceivables
import com.example.model.isGeneralOrStoreEntry
import com.example.model.isLegacyDebtEntry
import com.example.ui.components.SafeFormDialog
import com.example.ui.components.SafeFullScreenModal
import com.example.ui.components.StatusBadge
import com.example.ui.components.UnifiedDateField
import com.example.ui.components.UnifiedGoldDropdownField
import com.example.ui.components.formatMoney
import com.example.ui.components.isValidIsoDateRange
import com.example.ui.components.rememberSafeScreenInsets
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
import kotlinx.coroutines.launch

data class SubscriptionStatusVisuals(
  val label: String,
  val foreground: Color,
  val background: Color,
)

@Composable
fun subscriptionStatusVisuals(
  status: SubscriptionStatus,
  strings: AppStrings,
): SubscriptionStatusVisuals =
  when (status) {
    SubscriptionStatus.ACTIVE ->
      SubscriptionStatusVisuals(strings.activeLabel, StatusPresent, StatusPresentContainer)
    SubscriptionStatus.EXPIRING_SOON ->
      SubscriptionStatusVisuals(strings.expiringSoonLabel, StatusExpiring, StatusExpiringContainer)
    SubscriptionStatus.EXPIRED ->
      SubscriptionStatusVisuals(strings.expiredLabel, StatusAbsent, StatusAbsentContainer)
    SubscriptionStatus.FROZEN ->
      SubscriptionStatusVisuals(
        strings.frozenLabel,
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.primaryContainer,
      )
    SubscriptionStatus.SUSPENDED ->
      SubscriptionStatusVisuals(strings.suspendedLabel, StatusLate, StatusLateContainer)
  }

fun subscriptionErrorMessage(
  error: Throwable?,
  strings: AppStrings,
): String {
  val code = (error as? SubscriptionOperationException)?.code
  return when (code) {
    SubscriptionErrorCode.INVALID_AMOUNT -> strings.errorInvalidAmount
    SubscriptionErrorCode.AMOUNT_EXCEEDS_REMAINING -> strings.errorExceedsRemaining
    SubscriptionErrorCode.REASON_REQUIRED -> strings.errorReasonRequired
    SubscriptionErrorCode.INVALID_DATE_RANGE -> strings.errorInvalidDateRange
    SubscriptionErrorCode.ALREADY_VOIDED -> strings.errorAlreadyVoided
    SubscriptionErrorCode.CANNOT_EDIT_VOIDED -> strings.errorCannotEditVoided
    SubscriptionErrorCode.DUPLICATE_COURSE_ENROLLMENT,
    SubscriptionErrorCode.ENROLLMENT_ALREADY_HAS_SUBSCRIPTION -> strings.errorDuplicateCourse
    SubscriptionErrorCode.GROUP_NOT_IN_COURSE -> strings.errorGroupNotInCourse
    SubscriptionErrorCode.NEGATIVE_OR_OVERCOLLECTED_BALANCE -> strings.errorInvalidBalance
    SubscriptionErrorCode.INVALID_STATE_TRANSITION -> strings.errorInvalidTransition
    else -> strings.errorGenericOperation
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubscriptionDetailModal(
  subscription: Subscription,
  studentItem: StudentListItem,
  state: AcademyUiState,
  strings: AppStrings,
  onCollectPayment:
    suspend (
      subscriptionId: String,
      amount: Int,
      method: PaymentMethod,
      receiptDateIso: String,
      notes: String,
      sourceTransactionId: String?,
    ) -> Result<FinancialTransaction>,
  onRenewSubscription:
    suspend (
      subscriptionId: String,
      renewalType: RenewalType,
      durationMonths: Int,
      customAmount: Int,
      startDateIso: String,
      paymentMethod: PaymentMethod?,
      reasonOrNotes: String,
    ) -> Result<Subscription>,
  onFreezeSubscription:
    suspend (
      subscriptionId: String,
      startDateIso: String,
      endDateIso: String,
      reason: String,
    ) -> Result<Subscription>,
  onReactivateSubscription: suspend (subscriptionId: String) -> Result<Subscription>,
  onSuspendSubscription: suspend (subscriptionId: String, reason: String) -> Result<Subscription>,
  onEditTransaction:
    suspend (
      transactionId: String,
      newAmount: Int,
      newDateIso: String,
      newMethod: PaymentMethod?,
      newNotes: String,
      reason: String,
    ) -> Result<FinancialTransaction>,
  onVoidTransaction: suspend (transactionId: String, reason: String) -> Result<FinancialTransaction>,
  onDismiss: () -> Unit,
  onRenewSubscriptionPartial:
    (suspend (
      subscriptionId: String,
      renewalType: RenewalType,
      durationMonths: Int,
      customAmount: Int,
      startDateIso: String,
      paymentMethod: PaymentMethod?,
      reasonOrNotes: String,
      paidNowAmount: Int?,
      allowOverpayment: Boolean,
    ) -> Result<Subscription>)? = null,
  onRecordStudentDebt:
    (suspend (
      studentId: String,
      referenceType: ReceivableReferenceType,
      courseId: String?,
      description: String,
      totalAmount: Int,
      paidNowAmount: Int,
      allowOverpayment: Boolean,
      paymentMethod: PaymentMethod?,
      dateIso: String,
      reasonOrNotes: String,
      isLegacyDebt: Boolean,
    ) -> Result<FinancialTransaction>)? = null,
) {
  val freshSub =
    state.subscriptions.firstOrNull { it.subscriptionId == subscription.subscriptionId } ?: subscription
  val lang = state.language
  val permissions = state.permissions
  val scope = rememberCoroutineScope()
  val course =
    state.courses.firstOrNull { it.id == freshSub.courseId }?.course
      ?: studentItem.courses.firstOrNull { it.courseId == freshSub.courseId }
  val enrollment =
    studentItem.enrollments.firstOrNull { it.enrollmentId == freshSub.enrollmentId }
      ?: studentItem.enrollments.firstOrNull { it.courseId == freshSub.courseId }
  val group = state.groups.firstOrNull { it.groupId == enrollment?.groupId }
  val cur = freshSub.currencySymbol.ifBlank { state.profile.currencySymbol }

  val subRenewals =
    remember(state.renewals, freshSub.subscriptionId) {
      state.renewals.filter { it.subscriptionId == freshSub.subscriptionId }
    }
  val subTransactions =
    remember(state.transactions, freshSub.subscriptionId) {
      state.transactions.filter { it.subscriptionId == freshSub.subscriptionId }
    }
  val subAuditLogs =
    remember(state.auditLogs, freshSub.subscriptionId) {
      state.auditLogs.filter { it.subscriptionId == freshSub.subscriptionId }
    }
  val onAccountTxs =
    remember(subTransactions) {
      subTransactions.filter { it.status == TransactionStatus.ON_ACCOUNT }
    }
  val studentOldDebtTotal =
    remember(state.subscriptions, state.transactions, studentItem.id) {
      val subRem =
        state.subscriptions
          .filter { it.studentId == studentItem.id && it.centerId == state.activeCenterId }
          .sumOf { it.remainingAmount.coerceAtLeast(0) }
      val standaloneRem =
        computeStandaloneReceivables(state.transactions, studentItem.id)
          .sumOf { it.remainingAmount.coerceAtLeast(0) }
      subRem + standaloneRem
    }

  var showCollectDialog by remember { mutableStateOf(false) }
  var showRenewDialog by remember { mutableStateOf(false) }
  var showRecordDebtDialog by remember { mutableStateOf(false) }
  var showFreezeDialog by remember { mutableStateOf(false) }
  var showSuspendDialog by remember { mutableStateOf(false) }
  var editingTx by remember { mutableStateOf<FinancialTransaction?>(null) }
  var voidingTx by remember { mutableStateOf<FinancialTransaction?>(null) }
  var inlineFeedback by remember { mutableStateOf<String?>(null) }
  var inlineError by remember { mutableStateOf<String?>(null) }

  val visuals = subscriptionStatusVisuals(freshSub.status, strings)
  val progress =
    if (freshSub.amount > 0) {
      (freshSub.paidAmount.toFloat() / freshSub.amount.toFloat()).coerceIn(0f, 1f)
    } else {
      1f
    }

  SafeFullScreenModal(onDismissRequest = onDismiss, maxWidth = 760.dp, fillHeight = true) {
    val safeInsets = rememberSafeScreenInsets()
    Scaffold(
      modifier = Modifier.fillMaxSize().testTag("subscription_detail_modal"),
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      topBar = {
        Surface(
          color = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
          shadowElevation = 2.dp,
        ) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .windowInsetsPadding(
                  safeInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                )
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            IconButton(
              onClick = onDismiss,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("sub_detail_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = strings.closeLabel,
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.subscriptionDetailTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${studentItem.name.get(lang)} • ${course?.title?.get(lang) ?: freshSub.planTitle.get(lang)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      },
      bottomBar = {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          shadowElevation = 6.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .windowInsetsPadding(
                  safeInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                )
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.End,
          ) {
            Button(
              onClick = onDismiss,
              shape = RoundedCornerShape(50),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("sub_detail_close_button"),
            ) {
              Text(strings.closeLabel, fontWeight = FontWeight.Bold)
            }
          }
        }
      },
    ) { innerPadding ->
      Box(
        modifier =
          Modifier.fillMaxSize()
            .padding(innerPadding)
            .windowInsetsPadding(safeInsets.only(WindowInsetsSides.Horizontal)),
        contentAlignment = Alignment.TopCenter,
      ) {
        Column(
          modifier =
            Modifier.fillMaxSize()
              .widthIn(max = 860.dp)
              .verticalScroll(rememberScrollState())
              .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          AnimatedVisibility(visible = inlineFeedback != null) {
            inlineFeedback?.let { msg ->
              Surface(
                shape = MaterialTheme.shapes.medium,
                color = StatusPresentContainer,
                border = BorderStroke(1.dp, StatusPresent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusPresent)
                  Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = StatusPresent,
                  )
                }
              }
            }
          }

          AnimatedVisibility(visible = inlineError != null) {
            inlineError?.let { err ->
              Surface(
                shape = MaterialTheme.shapes.medium,
                color = StatusAbsentContainer,
                border = BorderStroke(1.dp, StatusAbsent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusAbsent)
                  Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = StatusAbsent,
                  )
                }
              }
            }
          }

          // Overview Card
          Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = course?.title?.get(lang) ?: freshSub.planTitle.get(lang),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text =
                      listOfNotNull(
                        group?.name?.get(lang),
                        freshSub.subscriptionId,
                      ).joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                StatusBadge(
                  text = visuals.label,
                  textColor = visuals.foreground,
                  backgroundColor = visuals.background,
                  modifier = Modifier.testTag("sub_detail_status_badge"),
                )
              }

              if (freshSub.status == SubscriptionStatus.FROZEN) {
                Surface(
                  shape = MaterialTheme.shapes.medium,
                  color = MaterialTheme.colorScheme.primaryContainer,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text =
                      "${strings.frozenLabel}: ${
                        strings.formatDateRange(
                          freshSub.freezeStartDateIso.orEmpty(),
                          freshSub.freezeEndDateIso.orEmpty(),
                        )
                      } (${freshSub.freezeReason})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(10.dp),
                  )
                }
              } else if (freshSub.status == SubscriptionStatus.SUSPENDED) {
                Surface(
                  shape = MaterialTheme.shapes.medium,
                  color = StatusLateContainer,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text =
                      "${strings.suspendedLabel} (${freshSub.suspendedAtIso.orEmpty()}): ${freshSub.suspendReason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusLate,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(10.dp),
                  )
                }
              }

              HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                MetricMiniColumn(
                  label = strings.subscriptionPeriodLabel,
                  value =
                    if (freshSub.startDateIso.isNotBlank() && freshSub.endDateIso.isNotBlank()) {
                      strings.formatDateRange(freshSub.startDateIso, freshSub.endDateIso)
                    } else {
                      "${freshSub.durationMonths}m"
                    },
                  monospace = false,
                )
                MetricMiniColumn(
                  label = strings.daysRemainingLabel,
                  value = "${freshSub.daysRemaining}",
                  monospace = true,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FinancialPillBox(
                  label = strings.totalBilledLabel,
                  value = formatMoney(freshSub.amount, cur),
                  tint = MaterialTheme.colorScheme.primary,
                  bg = MaterialTheme.colorScheme.primaryContainer,
                  modifier = Modifier.weight(1f).testTag("sub_detail_total_amount"),
                )
                FinancialPillBox(
                  label = strings.paidLabel,
                  value = formatMoney(freshSub.paidAmount, cur),
                  tint = StatusPresent,
                  bg = StatusPresentContainer,
                  modifier = Modifier.weight(1f).testTag("sub_detail_paid_amount"),
                )
                FinancialPillBox(
                  label = strings.remainingLabel,
                  value = formatMoney(freshSub.remainingAmount, cur),
                  tint = if (freshSub.remainingAmount > 0) StatusExpiring else StatusPresent,
                  bg =
                    if (freshSub.remainingAmount > 0) StatusExpiringContainer
                    else StatusPresentContainer,
                  modifier = Modifier.weight(1f).testTag("sub_detail_remaining_amount"),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = strings.collectionProgressLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "${(progress * 100).toInt()}%",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
              LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = StatusPresent,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
              )
            }
          }

          // Permission-Gated Management Actions
          if (
            permissions.canCollectPayments ||
              permissions.canRenewSubscriptions ||
              permissions.canFreezeOrSuspendSubscriptions
          ) {
            Card(
              shape = MaterialTheme.shapes.large,
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              FlowRow(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                if (permissions.canCollectPayments && freshSub.remainingAmount > 0) {
                  Button(
                    onClick = {
                      inlineError = null
                      showCollectDialog = true
                    },
                    shape = RoundedCornerShape(50),
                    modifier =
                      Modifier.heightIn(min = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("sub_detail_collect_button"),
                  ) {
                    Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.collectPaymentAction, fontWeight = FontWeight.Bold)
                  }
                }
                if (permissions.canRenewSubscriptions) {
                  FilledTonalButton(
                    onClick = {
                      inlineError = null
                      showRenewDialog = true
                    },
                    shape = RoundedCornerShape(50),
                    modifier =
                      Modifier.heightIn(min = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("sub_detail_renew_button"),
                  ) {
                    Icon(Icons.Rounded.Autorenew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.renewSubscriptionAction, fontWeight = FontWeight.Bold)
                  }
                }
                if (onRecordStudentDebt != null && (permissions.canRenewSubscriptions || permissions.canManageFinance)) {
                  OutlinedButton(
                    onClick = {
                      inlineError = null
                      showRecordDebtDialog = true
                    },
                    shape = RoundedCornerShape(50),
                    modifier =
                      Modifier.heightIn(min = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("sub_detail_record_debt_button"),
                  ) {
                    Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.recordLegacyOrGeneralDebtAction, fontWeight = FontWeight.SemiBold)
                  }
                }
                if (permissions.canFreezeOrSuspendSubscriptions) {
                  if (
                    freshSub.status == SubscriptionStatus.FROZEN ||
                      freshSub.status == SubscriptionStatus.SUSPENDED
                  ) {
                    FilledTonalButton(
                      onClick = {
                        scope.launch {
                          val res = onReactivateSubscription(freshSub.subscriptionId)
                          res.fold(
                            onSuccess = {
                              inlineError = null
                              inlineFeedback = strings.subscriptionOperationSaved
                            },
                            onFailure = { err ->
                              inlineError = subscriptionErrorMessage(err, strings)
                            },
                          )
                        }
                      },
                      shape = RoundedCornerShape(50),
                      modifier =
                        Modifier.heightIn(min = 48.dp)
                          .minimumInteractiveComponentSize()
                          .testTag("sub_detail_reactivate_button"),
                    ) {
                      Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(6.dp))
                      Text(strings.reactivateAction, fontWeight = FontWeight.Bold)
                    }
                  } else {
                    OutlinedButton(
                      onClick = {
                        inlineError = null
                        showFreezeDialog = true
                      },
                      shape = RoundedCornerShape(50),
                      modifier =
                        Modifier.heightIn(min = 48.dp)
                          .minimumInteractiveComponentSize()
                          .testTag("sub_detail_freeze_button"),
                    ) {
                      Icon(Icons.Rounded.AcUnit, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(6.dp))
                      Text(strings.freezeAction, fontWeight = FontWeight.SemiBold)
                    }
                  }

                  if (freshSub.status != SubscriptionStatus.SUSPENDED) {
                    OutlinedButton(
                      onClick = {
                        inlineError = null
                        showSuspendDialog = true
                      },
                      shape = RoundedCornerShape(50),
                      colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusAbsent),
                      border = BorderStroke(1.dp, StatusAbsent.copy(alpha = 0.6f)),
                      modifier =
                        Modifier.heightIn(min = 48.dp)
                          .minimumInteractiveComponentSize()
                          .testTag("sub_detail_suspend_button"),
                    ) {
                      Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(6.dp))
                      Text(strings.suspendAction, fontWeight = FontWeight.SemiBold)
                    }
                  }
                }
              }
            }
          }

          // Renewal History Card
          Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                  text = strings.renewalHistoryTitle,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
              if (subRenewals.isEmpty()) {
                Text(
                  text = strings.noRenewalsYet,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              } else {
                subRenewals.forEach { rnw ->
                  val typeLabel =
                    when (rnw.renewalType) {
                      RenewalType.PAID -> strings.renewalTypePaid
                      RenewalType.PARTIAL -> strings.renewalTypePartial
                      RenewalType.ON_ACCOUNT -> strings.renewalTypeOnAccount
                      RenewalType.FREE -> strings.renewalTypeFree
                    }
                  val remainingForRnw = (rnw.amount - rnw.paidAmount).coerceAtLeast(0)
                  Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(
                      modifier = Modifier.padding(10.dp),
                      verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Text(
                          text = "$typeLabel • ${rnw.durationMonths}m",
                          style = MaterialTheme.typography.labelLarge,
                          fontWeight = FontWeight.Bold,
                        )
                        Text(
                          text = formatMoney(rnw.amount, cur),
                          style = MaterialTheme.typography.labelLarge,
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.primary,
                        )
                      }
                      if (rnw.renewalType == RenewalType.PARTIAL) {
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                          Text(
                            text = "${strings.paidNowAmountLabel}: ${formatMoney(rnw.paidAmount, cur)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusPresent,
                            fontWeight = FontWeight.SemiBold,
                          )
                          Text(
                            text = "${strings.remainingOnAccountLabel}: ${formatMoney(remainingForRnw, cur)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (remainingForRnw > 0) StatusExpiring else StatusPresent,
                            fontWeight = FontWeight.SemiBold,
                          )
                        }
                      }
                      Text(
                        text = strings.formatDateRange(rnw.startDateIso, rnw.endDateIso),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      if (rnw.reasonOrNotes.isNotBlank()) {
                        Text(
                          text = rnw.reasonOrNotes,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          // Financial Ledger Card
          Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = StatusPresent)
                Text(
                  text = strings.paymentLedgerTitle,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
              if (subTransactions.isEmpty()) {
                Text(
                  text = strings.noPaymentsYet,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              } else {
                subTransactions.forEach { tx ->
                  LedgerTransactionRow(
                    tx = tx,
                    language = lang,
                    currency = cur,
                    strings = strings,
                    canEditOrVoid = permissions.canEditOrVoidTransactions,
                    onEdit = { editingTx = tx },
                    onVoid = { voidingTx = tx },
                  )
                }
              }
            }
          }

          // Audit Log Card (if any edits or voids occurred)
          if (subAuditLogs.isNotEmpty()) {
            Card(
              shape = MaterialTheme.shapes.large,
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = strings.auditLogTitle,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                subAuditLogs.forEach { log ->
                  val actionText =
                    if (log.actionType == "VOID") strings.auditVoidLabel else strings.auditEditLabel
                  Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(
                      modifier = Modifier.padding(10.dp),
                      verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                      Text(
                        text =
                          "$actionText (${log.performedBy}): ${log.oldAmount ?: 0} -> ${log.newAmount ?: 0} $cur",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                      )
                      Text(
                        text = log.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showCollectDialog) {
    CollectPaymentDialog(
      subscription = freshSub,
      currency = cur,
      onAccountSources = onAccountTxs,
      strings = strings,
      onDismiss = { showCollectDialog = false },
      onConfirm = { amount, method, dateIso, notes, sourceId ->
        val res =
          onCollectPayment(freshSub.subscriptionId, amount, method, dateIso, notes, sourceId)
        if (res.isSuccess) {
          showCollectDialog = false
          inlineFeedback = strings.subscriptionOperationSaved
          inlineError = null
        }
        res
      },
    )
  }

  if (showRenewDialog) {
    val enrolledCourseOptions =
      remember(state.courses, state.subscriptions, studentItem, state.activeCenterId) {
        val enrolledIds =
          buildSet {
            studentItem.enrollments
              .filter { it.centerId == state.activeCenterId }
              .forEach { add(it.courseId) }
            studentItem.subscriptions
              .filter { it.centerId == state.activeCenterId }
              .forEach { add(it.courseId) }
            state.subscriptions
              .filter { it.studentId == studentItem.id && it.centerId == state.activeCenterId }
              .forEach { add(it.courseId) }
          }
        state.courses.filter { it.course.centerId == state.activeCenterId && it.id in enrolledIds }
      }
    RenewSubscriptionDialog(
      subscription = freshSub,
      studentItem = studentItem,
      state = state,
      enrolledCourses = enrolledCourseOptions,
      existingOldDebt = studentOldDebtTotal,
      defaultPrice = course?.monthlyPrice ?: freshSub.amount.coerceAtLeast(1500),
      currency = cur,
      strings = strings,
      canRecordStandaloneCharge = onRecordStudentDebt != null,
      onDismiss = { showRenewDialog = false },
      onConfirm = { submission ->
        if (submission.referenceType == ReceivableReferenceType.GENERAL) {
          val recorder = onRecordStudentDebt
          if (recorder == null) {
            return@RenewSubscriptionDialog Result.failure(
              SubscriptionOperationException(SubscriptionErrorCode.INVALID_STATE_TRANSITION),
            )
          }
          val res =
            recorder(
              studentItem.id,
              ReceivableReferenceType.GENERAL,
              null,
              submission.itemDescription,
              submission.totalAmount,
              submission.paidNowAmount,
              submission.allowOverpayment,
              submission.paymentMethod,
              submission.startDateIso,
              submission.reasonOrNotes,
              false,
            )
          if (res.isSuccess && submission.legacyDebtAmount > 0) {
            recorder(
              studentItem.id,
              ReceivableReferenceType.GENERAL,
              null,
              submission.legacyDebtReason.ifBlank { strings.legacyDebtBadgeLabel },
              submission.legacyDebtAmount,
              0,
              false,
              null,
              submission.legacyDebtDateIso.ifBlank { submission.startDateIso },
              submission.legacyDebtReason,
              true,
            )
          }
          if (res.isSuccess) {
            showRenewDialog = false
            inlineFeedback = strings.subscriptionOperationSaved
            inlineError = null
          }
          res
        } else {
          val targetSubId =
            submission.subscriptionId.ifBlank { freshSub.subscriptionId }
          val res =
            if (onRenewSubscriptionPartial != null) {
              onRenewSubscriptionPartial(
                targetSubId,
                submission.renewalType,
                submission.durationMonths,
                submission.totalAmount,
                submission.startDateIso,
                submission.paymentMethod,
                submission.reasonOrNotes,
                if (submission.renewalType == RenewalType.PARTIAL) submission.paidNowAmount else null,
                submission.allowOverpayment,
              )
            } else {
              onRenewSubscription(
                targetSubId,
                submission.renewalType,
                submission.durationMonths,
                submission.totalAmount,
                submission.startDateIso,
                submission.paymentMethod,
                submission.reasonOrNotes,
              )
            }
          if (res.isSuccess && submission.legacyDebtAmount > 0 && onRecordStudentDebt != null) {
            onRecordStudentDebt(
              studentItem.id,
              if (!submission.courseId.isNullOrBlank()) ReceivableReferenceType.COURSE
              else ReceivableReferenceType.GENERAL,
              submission.courseId,
              submission.legacyDebtReason.ifBlank { strings.legacyDebtBadgeLabel },
              submission.legacyDebtAmount,
              0,
              false,
              null,
              submission.legacyDebtDateIso.ifBlank { submission.startDateIso },
              submission.legacyDebtReason,
              true,
            )
          }
          if (res.isSuccess) {
            showRenewDialog = false
            inlineFeedback = strings.subscriptionOperationSaved
            inlineError = null
          }
          res
        }
      },
    )
  }

  if (showRecordDebtDialog && onRecordStudentDebt != null) {
    val enrolledCourseOptions =
      remember(state.courses, state.subscriptions, studentItem, state.activeCenterId) {
        val enrolledIds =
          buildSet {
            studentItem.enrollments
              .filter { it.centerId == state.activeCenterId }
              .forEach { add(it.courseId) }
            studentItem.subscriptions
              .filter { it.centerId == state.activeCenterId }
              .forEach { add(it.courseId) }
            state.subscriptions
              .filter { it.studentId == studentItem.id && it.centerId == state.activeCenterId }
              .forEach { add(it.courseId) }
          }
        state.courses.filter { it.course.centerId == state.activeCenterId && it.id in enrolledIds }
      }
    RecordStudentDebtDialog(
      studentItem = studentItem,
      enrolledCourses = enrolledCourseOptions,
      initialCourseId = freshSub.courseId,
      existingOldDebt = studentOldDebtTotal,
      currency = cur,
      strings = strings,
      onDismiss = { showRecordDebtDialog = false },
      onConfirm = { refType, courseId, desc, total, paidNow, allowOver, method, dateIso, notes, isLegacy ->
        val res =
          onRecordStudentDebt(
            studentItem.id,
            refType,
            courseId,
            desc,
            total,
            paidNow,
            allowOver,
            method,
            dateIso,
            notes,
            isLegacy,
          )
        if (res.isSuccess) {
          showRecordDebtDialog = false
          inlineFeedback = strings.subscriptionOperationSaved
          inlineError = null
        }
        res
      },
    )
  }

  if (showFreezeDialog) {
    FreezeSubscriptionDialog(
      strings = strings,
      onDismiss = { showFreezeDialog = false },
      onConfirm = { startIso, endIso, reason ->
        val res = onFreezeSubscription(freshSub.subscriptionId, startIso, endIso, reason)
        if (res.isSuccess) {
          showFreezeDialog = false
          inlineFeedback = strings.subscriptionOperationSaved
          inlineError = null
        }
        res
      },
    )
  }

  if (showSuspendDialog) {
    SuspendSubscriptionDialog(
      strings = strings,
      onDismiss = { showSuspendDialog = false },
      onConfirm = { reason ->
        val res = onSuspendSubscription(freshSub.subscriptionId, reason)
        if (res.isSuccess) {
          showSuspendDialog = false
          inlineFeedback = strings.subscriptionOperationSaved
          inlineError = null
        }
        res
      },
    )
  }

  editingTx?.let { tx ->
    EditTransactionDialog(
      tx = tx,
      currency = cur,
      strings = strings,
      onDismiss = { editingTx = null },
      onConfirm = { newAmt, newDate, newMethod, newNotes, reason ->
        val res = onEditTransaction(tx.transactionId, newAmt, newDate, newMethod, newNotes, reason)
        if (res.isSuccess) {
          editingTx = null
          inlineFeedback = strings.subscriptionOperationSaved
          inlineError = null
        }
        res
      },
    )
  }

  voidingTx?.let { tx ->
    VoidTransactionDialog(
      tx = tx,
      currency = cur,
      strings = strings,
      onDismiss = { voidingTx = null },
      onConfirm = { reason ->
        val res = onVoidTransaction(tx.transactionId, reason)
        if (res.isSuccess) {
          voidingTx = null
          inlineFeedback = strings.subscriptionOperationSaved
          inlineError = null
        }
        res
      },
    )
  }
}

@Composable
fun LedgerTransactionRow(
  tx: FinancialTransaction,
  language: AppLanguage,
  currency: String,
  strings: AppStrings,
  canEditOrVoid: Boolean,
  onEdit: () -> Unit,
  onVoid: () -> Unit,
) {
  val isVoided = tx.status == TransactionStatus.VOIDED
  val isOnAccount = tx.status == TransactionStatus.ON_ACCOUNT
  val (statusLabel, statusFg, statusBg) =
    when (tx.status) {
      TransactionStatus.RECEIVED -> Triple(strings.statusReceivedLabel, StatusPresent, StatusPresentContainer)
      TransactionStatus.ON_ACCOUNT -> Triple(strings.statusOnAccountLabel, StatusExpiring, StatusExpiringContainer)
      TransactionStatus.VOIDED -> Triple(strings.statusVoidedLabel, StatusAbsent, StatusAbsentContainer)
    }

  Surface(
    shape = MaterialTheme.shapes.medium,
    color =
      if (isVoided) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    modifier = Modifier.fillMaxWidth().testTag("ledger_tx_${tx.transactionId}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = tx.title.get(language),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            textDecoration = if (isVoided) TextDecoration.LineThrough else TextDecoration.None,
            color =
              if (isVoided) MaterialTheme.colorScheme.onSurfaceVariant
              else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f, fill = false),
          )
          StatusBadge(text = statusLabel, textColor = statusFg, backgroundColor = statusBg)
        }
        if (tx.isLegacyDebtEntry() || tx.isGeneralOrStoreEntry()) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (tx.isLegacyDebtEntry()) {
              StatusBadge(
                text = strings.legacyDebtBadgeLabel,
                textColor = StatusLate,
                backgroundColor = StatusLateContainer,
              )
            } else if (tx.isGeneralOrStoreEntry()) {
              StatusBadge(
                text = strings.generalStoreBadgeLabel,
                textColor = MaterialTheme.colorScheme.primary,
                backgroundColor = MaterialTheme.colorScheme.primaryContainer,
              )
            }
          }
        }
        Text(
          text =
            listOfNotNull(
              tx.receivedDateIso.ifBlank { tx.dateLabel.get(language) },
              tx.paymentMethod?.let { paymentMethodLabel(it, strings) },
              tx.transactionId,
            ).joinToString(" • "),
          style = MaterialTheme.typography.labelSmall,
          fontFamily = FontFamily.Monospace,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!tx.voidReason.isNullOrBlank()) {
          Text(
            text = "${strings.voidedReasonPrefix}: ${tx.voidReason}",
            style = MaterialTheme.typography.labelSmall,
            color = StatusAbsent,
            fontWeight = FontWeight.SemiBold,
          )
        } else if (tx.notes.isNotBlank()) {
          Text(
            text = tx.notes,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = formatMoney(tx.amount, currency),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          textDecoration = if (isVoided) TextDecoration.LineThrough else TextDecoration.None,
          color =
            when {
              isVoided -> MaterialTheme.colorScheme.onSurfaceVariant
              isOnAccount -> StatusExpiring
              tx.type == TransactionType.EXPENSE -> StatusAbsent
              else -> StatusPresent
            },
        )
        if (canEditOrVoid && !isVoided) {
          Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            IconButton(
              onClick = onEdit,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("tx_edit_${tx.transactionId}"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = strings.editActionShort,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
            }
            IconButton(
              onClick = onVoid,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("tx_void_${tx.transactionId}"),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = strings.voidTransactionTitle,
                tint = StatusAbsent,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CollectPaymentDialog(
  subscription: Subscription,
  currency: String,
  onAccountSources: List<FinancialTransaction>,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onConfirm:
    suspend (Int, PaymentMethod, String, String, String?) -> Result<FinancialTransaction>,
) {
  val scope = rememberCoroutineScope()
  var amountText by remember { mutableStateOf(subscription.remainingAmount.toString()) }
  var dateIso by remember { mutableStateOf(RegistrationDateCalculator.todayIso()) }
  var method by remember { mutableStateOf(subscription.paymentMethod) }
  var notes by remember { mutableStateOf("") }
  var selectedSourceId by remember { mutableStateOf<String?>(onAccountSources.firstOrNull()?.transactionId) }
  var submitting by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  SafeFormDialog(
    onDismissRequest = onDismiss,
    title = strings.collectPaymentTitle,
    icon = { Icon(Icons.Rounded.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
    footer = {
      TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
        Text(strings.cancelLabel)
      }
      Button(
        enabled = !submitting,
        onClick = {
          val parsed = amountText.toIntOrNull() ?: 0
          if (parsed <= 0) {
            errorText = strings.errorInvalidAmount
            return@Button
          }
          if (parsed > subscription.remainingAmount) {
            errorText = strings.errorExceedsRemaining
            return@Button
          }
          submitting = true
          errorText = null
          scope.launch {
            val res = onConfirm(parsed, method, dateIso, notes, selectedSourceId)
            submitting = false
            res.onFailure { err -> errorText = subscriptionErrorMessage(err, strings) }
          }
        },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("collect_confirm_button"),
      ) {
        Text(if (submitting) strings.savingLabel else strings.saveLabel, fontWeight = FontWeight.Bold)
      }
    },
  ) {
    Text(
      text = "${strings.remainingLabel}: ${formatMoney(subscription.remainingAmount, currency)}",
      style = MaterialTheme.typography.labelLarge,
      color = StatusExpiring,
      fontWeight = FontWeight.Bold,
    )
    OutlinedTextField(
      value = amountText,
      onValueChange = { amountText = it.filter { c -> c.isDigit() } },
      label = { Text(strings.collectAmountLabel) },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("collect_amount_input"),
    )
    val uiLang = if (strings.languageCode == "AR") AppLanguage.AR else AppLanguage.TR
    UnifiedDateField(
      valueIso = dateIso,
      onDateSelected = { dateIso = it },
      label = strings.receiptDateLabel,
      language = uiLang,
      strings = strings,
      testTag = "collect_date_input",
      modifier = Modifier.fillMaxWidth(),
    )
    PaymentMethodSelectorRow(selected = method, strings = strings, onSelect = { method = it })
    if (onAccountSources.isNotEmpty()) {
      Text(
        text = strings.linkReceivableOptionalLabel,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
      )
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = selectedSourceId == null,
          onClick = { selectedSourceId = null },
          label = { Text(strings.noneLabel) },
        )
        onAccountSources.forEach { src ->
          FilterChip(
            selected = selectedSourceId == src.transactionId,
            onClick = { selectedSourceId = src.transactionId },
            label = { Text("${formatMoney(src.amount, currency)} (${src.transactionId.takeLast(4)})") },
          )
        }
      }
    }
    OutlinedTextField(
      value = notes,
      onValueChange = { notes = it },
      label = { Text(strings.reasonOrNotesLabel) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    errorText?.let { err ->
      Text(
        text = err,
        style = MaterialTheme.typography.bodySmall,
        color = StatusAbsent,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.testTag("collect_error_text"),
      )
    }
  }
}

@Composable
internal fun DebtEquationSummaryBar(
  oldDebt: Int,
  newRemaining: Int,
  currency: String,
  strings: AppStrings,
  modifier: Modifier = Modifier,
) {
  val total = (oldDebt.coerceAtLeast(0)) + (newRemaining.coerceAtLeast(0))
  val tokens = LocalAcademyThemeTokens.current
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    border =
      BorderStroke(
        1.dp,
        if (tokens.isBlackGold) tokens.subtleGoldBorderColor else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
      ),
    modifier = modifier.fillMaxWidth().testTag("debt_equation_summary"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
        Text(
          text = strings.summaryOldDebtLabel,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = formatMoney(oldDebt.coerceAtLeast(0), currency),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
        )
      }
      Text("+", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
      Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
        Text(
          text = strings.summaryNewRemainingLabel,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = formatMoney(newRemaining.coerceAtLeast(0), currency),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = if (newRemaining > 0) StatusExpiring else StatusPresent,
          maxLines = 1,
        )
      }
      Text("=", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
      Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1.1f)) {
        Text(
          text = strings.summaryTotalReceivablesLabel,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = formatMoney(total, currency),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
internal fun RenewSubscriptionDialog(
  subscription: Subscription,
  studentItem: StudentListItem,
  state: AcademyUiState,
  enrolledCourses: List<CourseListItem>,
  existingOldDebt: Int,
  defaultPrice: Int,
  currency: String,
  strings: AppStrings,
  canRecordStandaloneCharge: Boolean,
  onDismiss: () -> Unit,
  onConfirm: suspend (RenewalSubmission) -> Result<Any>,
) {
  val scope = rememberCoroutineScope()
  val uiLang = if (strings.languageCode == "AR") AppLanguage.AR else AppLanguage.TR
  var referenceType by remember { mutableStateOf(ReceivableReferenceType.COURSE) }
  var selectedCourseId by remember {
    mutableStateOf(
      enrolledCourses.firstOrNull { it.id == subscription.courseId }?.id
        ?: enrolledCourses.firstOrNull()?.id,
    )
  }
  var itemDescription by remember { mutableStateOf("") }
  var renewalType by remember { mutableStateOf(RenewalType.PAID) }
  var durationMonths by remember { mutableIntStateOf(1) }
  var customAmountText by remember { mutableStateOf(defaultPrice.toString()) }
  var paidNowText by remember { mutableStateOf("") }
  var confirmOverpayment by remember { mutableStateOf(false) }
  var startDateIso by remember {
    mutableStateOf(
      if (
        subscription.endDateIso.isNotBlank() &&
          RegistrationDateCalculator.calculateDaysBetweenSigned(
            RegistrationDateCalculator.todayIso(),
            subscription.endDateIso,
          ) > 0
      ) {
        subscription.endDateIso
      } else {
        RegistrationDateCalculator.todayIso()
      },
    )
  }
  var method by remember { mutableStateOf<PaymentMethod?>(subscription.paymentMethod) }
  var reasonOrNotes by remember { mutableStateOf("") }

  var showLegacyDebtSection by remember { mutableStateOf(false) }
  var legacyDebtAmountText by remember { mutableStateOf("") }
  var legacyDebtDateIso by remember { mutableStateOf(RegistrationDateCalculator.todayIso()) }
  var legacyDebtReason by remember { mutableStateOf("") }

  var attemptedSubmit by remember { mutableStateOf(false) }
  var submitting by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  val targetSubscription =
    remember(selectedCourseId, state.subscriptions, studentItem, state.activeCenterId, subscription) {
      val cid = selectedCourseId
      if (cid.isNullOrBlank()) {
        subscription
      } else {
        state.subscriptions.firstOrNull {
          it.studentId == studentItem.id && it.courseId == cid && it.centerId == state.activeCenterId
        }
          ?: studentItem.subscriptions.firstOrNull { it.courseId == cid && it.centerId == state.activeCenterId }
          ?: subscription
      }
    }

  val totalAmount = if (renewalType == RenewalType.FREE) 0 else (customAmountText.toIntOrNull() ?: 0)
  val paidNowAmount =
    when (renewalType) {
      RenewalType.PAID -> totalAmount
      RenewalType.PARTIAL -> paidNowText.toIntOrNull() ?: 0
      RenewalType.ON_ACCOUNT, RenewalType.FREE -> 0
    }
  val isOverpaid = renewalType == RenewalType.PARTIAL && paidNowAmount > totalAmount && totalAmount > 0
  val newRemaining =
    when (renewalType) {
      RenewalType.PAID, RenewalType.FREE -> 0
      RenewalType.ON_ACCOUNT -> totalAmount.coerceAtLeast(0)
      RenewalType.PARTIAL -> (totalAmount - paidNowAmount).coerceAtLeast(0)
    }
  val enteredLegacyDebt =
    if (showLegacyDebtSection) (legacyDebtAmountText.toIntOrNull() ?: 0).coerceAtLeast(0) else 0
  val combinedOldDebt = existingOldDebt.coerceAtLeast(0) + enteredLegacyDebt

  val courseError =
    attemptedSubmit && referenceType == ReceivableReferenceType.COURSE && selectedCourseId.isNullOrBlank()
  val itemDescError =
    attemptedSubmit && referenceType == ReceivableReferenceType.GENERAL && itemDescription.isBlank()
  val methodError =
    attemptedSubmit && renewalType != RenewalType.FREE && method == null

  val renewalTypeOptions =
    if (referenceType == ReceivableReferenceType.GENERAL) {
      listOf(RenewalType.PAID, RenewalType.PARTIAL, RenewalType.ON_ACCOUNT)
    } else {
      listOf(RenewalType.PAID, RenewalType.PARTIAL, RenewalType.ON_ACCOUNT, RenewalType.FREE)
    }
  val durationOptions = listOf(1, 3, 6, 12)
  val methodOptions = listOf(PaymentMethod.CASH, PaymentMethod.BANK_TRANSFER, PaymentMethod.CARD)

  SafeFormDialog(
    onDismissRequest = onDismiss,
    title = strings.renewSubscriptionAction,
    icon = { Icon(Icons.Rounded.Autorenew, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
    stickyFooterHeader = {
      DebtEquationSummaryBar(
        oldDebt = combinedOldDebt,
        newRemaining = newRemaining,
        currency = currency,
        strings = strings,
      )
    },
    footer = {
      TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
        Text(strings.cancelLabel)
      }
      Button(
        enabled = !submitting,
        onClick = {
          attemptedSubmit = true
          if (referenceType == ReceivableReferenceType.COURSE && selectedCourseId.isNullOrBlank()) {
            errorText = strings.errorCourseRequired
            return@Button
          }
          if (referenceType == ReceivableReferenceType.GENERAL && itemDescription.isBlank()) {
            errorText = strings.errorItemDescriptionRequired
            return@Button
          }
          if (renewalType != RenewalType.FREE && totalAmount <= 0) {
            errorText = strings.errorInvalidAmount
            return@Button
          }
          if (renewalType == RenewalType.PARTIAL && paidNowAmount < 0) {
            errorText = strings.errorInvalidAmount
            return@Button
          }
          if (isOverpaid && !confirmOverpayment) {
            errorText = strings.errorOverpaymentRequiresConfirmation
            return@Button
          }
          if (renewalType != RenewalType.FREE && method == null) {
            errorText = strings.paymentMethodLabel
            return@Button
          }
          if (renewalType == RenewalType.FREE && reasonOrNotes.isBlank()) {
            errorText = strings.errorReasonRequired
            return@Button
          }
          if (enteredLegacyDebt > 0 && legacyDebtReason.isBlank()) {
            errorText = strings.errorReasonRequired
            return@Button
          }
          submitting = true
          errorText = null
          scope.launch {
            val res =
              onConfirm(
                RenewalSubmission(
                  subscriptionId = targetSubscription.subscriptionId,
                  courseId = if (referenceType == ReceivableReferenceType.COURSE) selectedCourseId else null,
                  referenceType = referenceType,
                  renewalType = renewalType,
                  durationMonths = durationMonths,
                  totalAmount = totalAmount,
                  paidNowAmount = paidNowAmount,
                  allowOverpayment = isOverpaid && confirmOverpayment,
                  startDateIso = startDateIso,
                  paymentMethod = if (renewalType == RenewalType.FREE) null else method,
                  reasonOrNotes = reasonOrNotes,
                  itemDescription = itemDescription.trim(),
                  legacyDebtAmount = enteredLegacyDebt,
                  legacyDebtReason = legacyDebtReason.trim(),
                  legacyDebtDateIso = legacyDebtDateIso,
                ),
              )
            submitting = false
            res.onFailure { err -> errorText = subscriptionErrorMessage(err, strings) }
          }
        },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("renew_confirm_button"),
      ) {
        Text(if (submitting) strings.savingLabel else strings.saveLabel, fontWeight = FontWeight.Bold)
      }
    },
  ) {
    if (canRecordStandaloneCharge) {
      UnifiedGoldDropdownField(
        label = strings.referenceTypeLabel,
        selectedValueText =
          if (referenceType == ReceivableReferenceType.COURSE) strings.referenceCourseOption
          else strings.referenceGeneralOption,
        options = listOf(ReceivableReferenceType.COURSE, ReceivableReferenceType.GENERAL),
        optionLabel = { opt ->
          if (opt == ReceivableReferenceType.COURSE) strings.referenceCourseOption
          else strings.referenceGeneralOption
        },
        isOptionSelected = { it == referenceType },
        onSelect = { next ->
          referenceType = next
          errorText = null
          if (next == ReceivableReferenceType.GENERAL && renewalType == RenewalType.FREE) {
            renewalType = RenewalType.ON_ACCOUNT
          }
        },
        fieldTestTag = "renew_reference_type_dropdown",
        optionTestTagPrefix = "renew_reference_type_option",
      )
    }

    if (referenceType == ReceivableReferenceType.COURSE) {
      val selectedCourse = enrolledCourses.firstOrNull { it.id == selectedCourseId }
      UnifiedGoldDropdownField(
        label = strings.selectCourseLabel,
        selectedValueText = selectedCourse?.course?.title?.get(uiLang).orEmpty(),
        placeholder = strings.selectCoursePlaceholder,
        options = enrolledCourses,
        optionLabel = { it.course.title.get(uiLang) },
        isOptionSelected = { it.id == selectedCourseId },
        onSelect = { picked ->
          selectedCourseId = picked.id
          errorText = null
          if (picked.course.monthlyPrice > 0) {
            customAmountText = picked.course.monthlyPrice.toString()
          }
        },
        isError = courseError,
        errorText = strings.errorCourseRequired,
        emptyStateText = strings.noEnrolledCoursesWarning,
        fieldTestTag = "renew_course_dropdown",
        optionTestTagPrefix = "renew_course_option",
      )
    } else {
      OutlinedTextField(
        value = itemDescription,
        onValueChange = {
          itemDescription = it
          if (errorText != null) errorText = null
        },
        label = { Text(strings.itemDescriptionLabel) },
        placeholder = { Text(strings.itemDescriptionPlaceholder) },
        isError = itemDescError,
        supportingText = if (itemDescError) { { Text(strings.errorItemDescriptionRequired) } } else null,
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().testTag("renew_item_desc_input"),
      )
    }

    if (referenceType == ReceivableReferenceType.COURSE) {
      UnifiedGoldDropdownField(
        label = strings.renewalDurationLabel,
        selectedValueText =
          when (durationMonths) {
            1 -> strings.duration1Month
            3 -> strings.duration3Months
            6 -> strings.duration6Months
            12 -> strings.duration12Months
            else -> "$durationMonths"
          },
        options = durationOptions,
        optionLabel = { months ->
          when (months) {
            1 -> strings.duration1Month
            3 -> strings.duration3Months
            6 -> strings.duration6Months
            12 -> strings.duration12Months
            else -> "$months"
          }
        },
        isOptionSelected = { it == durationMonths },
        onSelect = { durationMonths = it },
        fieldTestTag = "renew_duration_dropdown",
        optionTestTagPrefix = "renew_duration_option",
      )
    }

    UnifiedGoldDropdownField(
      label = strings.renewalTypeLabel,
      selectedValueText =
        when (renewalType) {
          RenewalType.PAID -> strings.renewalTypePaid
          RenewalType.PARTIAL -> strings.renewalTypePartial
          RenewalType.ON_ACCOUNT -> strings.renewalTypeOnAccount
          RenewalType.FREE -> strings.renewalTypeFree
        },
      options = renewalTypeOptions,
      optionLabel = { type ->
        when (type) {
          RenewalType.PAID -> strings.renewalTypePaid
          RenewalType.PARTIAL -> strings.renewalTypePartial
          RenewalType.ON_ACCOUNT -> strings.renewalTypeOnAccount
          RenewalType.FREE -> strings.renewalTypeFree
        }
      },
      isOptionSelected = { it == renewalType },
      onSelect = { next ->
        renewalType = next
        confirmOverpayment = false
        errorText = null
      },
      fieldTestTag = "renew_type_dropdown",
      optionTestTagPrefix = "renew_type_option",
    )

    when (renewalType) {
      RenewalType.FREE -> {
        Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primaryContainer) {
          Text(
            text = strings.freeRenewalNotice,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.fillMaxWidth().padding(10.dp),
          )
        }
      }
      RenewalType.ON_ACCOUNT -> {
        Surface(shape = MaterialTheme.shapes.small, color = StatusExpiringContainer) {
          Text(
            text = strings.onAccountRenewalNotice,
            style = MaterialTheme.typography.bodySmall,
            color = StatusExpiring,
            modifier = Modifier.fillMaxWidth().padding(10.dp),
          )
        }
      }
      RenewalType.PARTIAL -> {
        Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)) {
          Text(
            text = strings.partialRenewalNotice,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth().padding(10.dp),
          )
        }
      }
      RenewalType.PAID -> Unit
    }

    if (renewalType != RenewalType.FREE) {
      OutlinedTextField(
        value = customAmountText,
        onValueChange = {
          customAmountText = it.filter { c -> c.isDigit() }
          confirmOverpayment = false
        },
        label = {
          Text(
            "${if (renewalType == RenewalType.PARTIAL) strings.totalSubscriptionAmountLabel else strings.customRenewalAmountLabel} ($currency)",
          )
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().testTag("renew_amount_input"),
      )

      if (renewalType == RenewalType.PARTIAL) {
        OutlinedTextField(
          value = paidNowText,
          onValueChange = {
            paidNowText = it.filter { c -> c.isDigit() }
            confirmOverpayment = false
          },
          label = { Text("${strings.paidNowAmountLabel} ($currency)") },
          placeholder = { Text("0") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          isError = isOverpaid && !confirmOverpayment,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("renew_paid_now_input"),
        )

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (newRemaining > 0) StatusExpiringContainer else StatusPresentContainer,
          modifier = Modifier.fillMaxWidth().testTag("renew_remaining_preview"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.remainingOnAccountLabel,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
              color = if (newRemaining > 0) StatusExpiring else StatusPresent,
            )
            Text(
              text = formatMoney(newRemaining, currency),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              color = if (newRemaining > 0) StatusExpiring else StatusPresent,
            )
          }
        }

        if (isOverpaid) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = StatusAbsentContainer,
            border = BorderStroke(1.dp, StatusAbsent.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("renew_overpayment_warning"),
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusAbsent, modifier = Modifier.size(18.dp))
                Text(
                  text = strings.overpaymentWarningText,
                  style = MaterialTheme.typography.bodySmall,
                  color = StatusAbsent,
                  fontWeight = FontWeight.SemiBold,
                )
              }
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { confirmOverpayment = !confirmOverpayment }
                    .testTag("renew_overpayment_confirm_checkbox"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Checkbox(
                  checked = confirmOverpayment,
                  onCheckedChange = { confirmOverpayment = it },
                  colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
                )
                Text(
                  text = strings.overpaymentConfirmLabel,
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }
      }

      UnifiedGoldDropdownField(
        label = strings.paymentMethodLabel,
        selectedValueText = method?.let { paymentMethodLabel(it, strings) }.orEmpty(),
        options = methodOptions,
        optionLabel = { paymentMethodLabel(it, strings) },
        isOptionSelected = { it == method },
        onSelect = {
          method = it
          if (errorText != null) errorText = null
        },
        isError = methodError,
        errorText = strings.paymentMethodLabel,
        fieldTestTag = "renew_payment_method_dropdown",
        optionTestTagPrefix = "renew_payment_method_option",
      )
    }

    UnifiedDateField(
      valueIso = startDateIso,
      onDateSelected = { startDateIso = it },
      label = strings.subscriptionStartDateLabel,
      language = uiLang,
      strings = strings,
      testTag = "renew_start_input",
      modifier = Modifier.fillMaxWidth(),
    )

    OutlinedTextField(
      value = reasonOrNotes,
      onValueChange = { reasonOrNotes = it },
      label = {
        Text(
          if (renewalType == RenewalType.FREE) strings.reasonRequiredLabel
          else strings.reasonOrNotesLabel,
        )
      },
      singleLine = true,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth().testTag("renew_reason_input"),
    )

    if (canRecordStandaloneCharge) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { showLegacyDebtSection = !showLegacyDebtSection }
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("renew_legacy_debt_toggle"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.addLegacyDebtOptionalToggle,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            Icon(
              imageVector = if (showLegacyDebtSection) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          AnimatedVisibility(visible = showLegacyDebtSection) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = legacyDebtAmountText,
                onValueChange = { legacyDebtAmountText = it.filter { c -> c.isDigit() } },
                label = { Text("${strings.legacyDebtAmountLabel} ($currency)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("renew_legacy_debt_amount_input"),
              )
              UnifiedDateField(
                valueIso = legacyDebtDateIso,
                onDateSelected = { legacyDebtDateIso = it },
                label = strings.legacyDebtDateLabel,
                language = uiLang,
                strings = strings,
                testTag = "renew_legacy_debt_date_input",
                modifier = Modifier.fillMaxWidth(),
              )
              OutlinedTextField(
                value = legacyDebtReason,
                onValueChange = { legacyDebtReason = it },
                label = { Text(strings.legacyDebtReasonLabel) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("renew_legacy_debt_reason_input"),
              )
            }
          }
        }
      }
    }

    errorText?.let { err ->
      Text(
        text = err,
        style = MaterialTheme.typography.bodySmall,
        color = StatusAbsent,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.testTag("renew_error_text"),
      )
    }
  }
}

@Composable
internal fun RecordStudentDebtDialog(
  studentItem: StudentListItem,
  enrolledCourses: List<CourseListItem>,
  initialCourseId: String? = null,
  existingOldDebt: Int,
  currency: String,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onConfirm:
    suspend (
      referenceType: ReceivableReferenceType,
      courseId: String?,
      description: String,
      totalAmount: Int,
      paidNowAmount: Int,
      allowOverpayment: Boolean,
      paymentMethod: PaymentMethod?,
      dateIso: String,
      reasonOrNotes: String,
      isLegacyDebt: Boolean,
    ) -> Result<FinancialTransaction>,
) {
  val scope = rememberCoroutineScope()
  val uiLang = if (strings.languageCode == "AR") AppLanguage.AR else AppLanguage.TR
  var referenceType by remember {
    mutableStateOf(
      if (!initialCourseId.isNullOrBlank() && enrolledCourses.any { it.id == initialCourseId }) {
        ReceivableReferenceType.COURSE
      } else {
        ReceivableReferenceType.GENERAL
      },
    )
  }
  var selectedCourseId by remember {
    mutableStateOf(
      enrolledCourses.firstOrNull { it.id == initialCourseId }?.id
        ?: enrolledCourses.firstOrNull()?.id,
    )
  }
  var isLegacyDebt by remember { mutableStateOf(true) }
  var description by remember { mutableStateOf("") }
  var totalText by remember { mutableStateOf("") }
  var paidNowText by remember { mutableStateOf("") }
  var confirmOverpayment by remember { mutableStateOf(false) }
  var method by remember { mutableStateOf<PaymentMethod?>(PaymentMethod.CASH) }
  var dateIso by remember { mutableStateOf(RegistrationDateCalculator.todayIso()) }
  var reasonOrNotes by remember { mutableStateOf("") }
  var attemptedSubmit by remember { mutableStateOf(false) }
  var submitting by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  val totalAmount = totalText.toIntOrNull() ?: 0
  val paidNowAmount = paidNowText.toIntOrNull() ?: 0
  val isOverpaid = totalAmount > 0 && paidNowAmount > totalAmount
  val newRemaining = (totalAmount - paidNowAmount).coerceAtLeast(0)

  SafeFormDialog(
    onDismissRequest = onDismiss,
    title = strings.recordLegacyOrGeneralDebtTitle,
    dialogTestTag = "record_student_debt_dialog",
    icon = { Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
    stickyFooterHeader = {
      DebtEquationSummaryBar(
        oldDebt = existingOldDebt,
        newRemaining = newRemaining,
        currency = currency,
        strings = strings,
      )
    },
    footer = {
      TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
        Text(strings.cancelLabel)
      }
      Button(
        enabled = !submitting,
        onClick = {
          attemptedSubmit = true
          if (referenceType == ReceivableReferenceType.COURSE && selectedCourseId.isNullOrBlank()) {
            errorText = strings.errorCourseRequired
            return@Button
          }
          if (description.isBlank() && (!isLegacyDebt || reasonOrNotes.isBlank())) {
            errorText = strings.errorItemDescriptionRequired
            return@Button
          }
          if (totalAmount <= 0 || paidNowAmount < 0) {
            errorText = strings.errorInvalidAmount
            return@Button
          }
          if (isOverpaid && !confirmOverpayment) {
            errorText = strings.errorOverpaymentRequiresConfirmation
            return@Button
          }
          submitting = true
          errorText = null
          scope.launch {
            val res =
              onConfirm(
                referenceType,
                if (referenceType == ReceivableReferenceType.COURSE) selectedCourseId else null,
                description.trim(),
                totalAmount,
                paidNowAmount,
                isOverpaid && confirmOverpayment,
                if (paidNowAmount > 0) method else null,
                dateIso,
                reasonOrNotes.trim(),
                isLegacyDebt,
              )
            submitting = false
            res.onFailure { err -> errorText = subscriptionErrorMessage(err, strings) }
          }
        },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("debt_confirm_button"),
      ) {
        Text(if (submitting) strings.savingLabel else strings.saveLabel, fontWeight = FontWeight.Bold)
      }
    },
  ) {
    UnifiedGoldDropdownField(
      label = strings.referenceTypeLabel,
      selectedValueText =
        if (referenceType == ReceivableReferenceType.COURSE) strings.referenceCourseOption
        else strings.referenceGeneralOption,
      options = listOf(ReceivableReferenceType.COURSE, ReceivableReferenceType.GENERAL),
      optionLabel = { opt ->
        if (opt == ReceivableReferenceType.COURSE) strings.referenceCourseOption
        else strings.referenceGeneralOption
      },
      isOptionSelected = { it == referenceType },
      onSelect = { referenceType = it },
      fieldTestTag = "debt_reference_type_dropdown",
    )

    if (referenceType == ReceivableReferenceType.COURSE) {
      val pickedCourse = enrolledCourses.firstOrNull { it.id == selectedCourseId }
      UnifiedGoldDropdownField(
        label = strings.selectCourseLabel,
        selectedValueText = pickedCourse?.course?.title?.get(uiLang).orEmpty(),
        placeholder = strings.selectCoursePlaceholder,
        options = enrolledCourses,
        optionLabel = { it.course.title.get(uiLang) },
        isOptionSelected = { it.id == selectedCourseId },
        onSelect = { selectedCourseId = it.id },
        isError = attemptedSubmit && selectedCourseId.isNullOrBlank(),
        errorText = strings.errorCourseRequired,
        emptyStateText = strings.noEnrolledCoursesWarning,
        fieldTestTag = "debt_course_dropdown",
      )
    }

    Row(
      modifier =
        Modifier.fillMaxWidth()
          .minimumInteractiveComponentSize()
          .clickable { isLegacyDebt = !isLegacyDebt }
          .testTag("debt_is_legacy_checkbox"),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Checkbox(
        checked = isLegacyDebt,
        onCheckedChange = { isLegacyDebt = it },
        colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
      )
      Text(
        text = strings.markAsLegacyDebtLabel,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
      )
    }

    OutlinedTextField(
      value = description,
      onValueChange = { description = it },
      label = { Text(strings.itemDescriptionLabel) },
      placeholder = { Text(strings.itemDescriptionPlaceholder) },
      singleLine = true,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth().testTag("debt_description_input"),
    )
    OutlinedTextField(
      value = totalText,
      onValueChange = {
        totalText = it.filter { c -> c.isDigit() }
        confirmOverpayment = false
      },
      label = { Text("${strings.totalSubscriptionAmountLabel} ($currency)") },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      singleLine = true,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth().testTag("debt_total_input"),
    )
    OutlinedTextField(
      value = paidNowText,
      onValueChange = {
        paidNowText = it.filter { c -> c.isDigit() }
        confirmOverpayment = false
      },
      label = { Text("${strings.paidNowAmountLabel} ($currency)") },
      placeholder = { Text("0") },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      singleLine = true,
      isError = isOverpaid && !confirmOverpayment,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth().testTag("debt_paid_now_input"),
    )

    if (isOverpaid) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = StatusAbsentContainer,
        border = BorderStroke(1.dp, StatusAbsent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = strings.overpaymentWarningText,
            style = MaterialTheme.typography.bodySmall,
            color = StatusAbsent,
            fontWeight = FontWeight.SemiBold,
          )
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clickable { confirmOverpayment = !confirmOverpayment },
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Checkbox(checked = confirmOverpayment, onCheckedChange = { confirmOverpayment = it })
            Text(text = strings.overpaymentConfirmLabel, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    if (paidNowAmount > 0) {
      UnifiedGoldDropdownField(
        label = strings.paymentMethodLabel,
        selectedValueText = method?.let { paymentMethodLabel(it, strings) }.orEmpty(),
        options = listOf(PaymentMethod.CASH, PaymentMethod.BANK_TRANSFER, PaymentMethod.CARD),
        optionLabel = { paymentMethodLabel(it, strings) },
        isOptionSelected = { it == method },
        onSelect = { method = it },
        fieldTestTag = "debt_payment_method_dropdown",
      )
    }

    UnifiedDateField(
      valueIso = dateIso,
      onDateSelected = { dateIso = it },
      label = strings.legacyDebtDateLabel,
      language = uiLang,
      strings = strings,
      testTag = "debt_date_input",
      modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
      value = reasonOrNotes,
      onValueChange = { reasonOrNotes = it },
      label = { Text(strings.legacyDebtReasonLabel) },
      singleLine = true,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth().testTag("debt_reason_input"),
    )

    errorText?.let { err ->
      Text(
        text = err,
        style = MaterialTheme.typography.bodySmall,
        color = StatusAbsent,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.testTag("debt_error_text"),
      )
    }
  }
}

@Composable
internal fun CollectStandaloneDebtDialog(
  summary: StandaloneReceivableSummary,
  currency: String,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onConfirm: suspend (amount: Int, method: PaymentMethod, receiptDateIso: String, notes: String) -> Result<FinancialTransaction>,
) {
  val scope = rememberCoroutineScope()
  val uiLang = if (strings.languageCode == "AR") AppLanguage.AR else AppLanguage.TR
  var amountText by remember { mutableStateOf(summary.remainingAmount.toString()) }
  var method by remember { mutableStateOf(PaymentMethod.CASH) }
  var dateIso by remember { mutableStateOf(RegistrationDateCalculator.todayIso()) }
  var notes by remember { mutableStateOf("") }
  var submitting by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  SafeFormDialog(
    onDismissRequest = onDismiss,
    title = strings.collectDebtAction,
    dialogTestTag = "collect_standalone_debt_dialog",
    icon = { Icon(Icons.Rounded.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
    footer = {
      TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
        Text(strings.cancelLabel)
      }
      Button(
        enabled = !submitting,
        onClick = {
          val parsed = amountText.toIntOrNull() ?: 0
          if (parsed <= 0) {
            errorText = strings.errorInvalidAmount
            return@Button
          }
          if (parsed > summary.remainingAmount) {
            errorText = strings.errorExceedsRemaining
            return@Button
          }
          submitting = true
          errorText = null
          scope.launch {
            val res = onConfirm(parsed, method, dateIso, notes.trim())
            submitting = false
            res.onFailure { err -> errorText = subscriptionErrorMessage(err, strings) }
          }
        },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("collect_debt_confirm_button"),
      ) {
        Text(if (submitting) strings.savingLabel else strings.saveLabel, fontWeight = FontWeight.Bold)
      }
    },
  ) {
    Text(
      text = summary.transaction.title.get(uiLang),
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = "${strings.remainingOnAccountLabel}: ${formatMoney(summary.remainingAmount, currency)}",
      style = MaterialTheme.typography.bodySmall,
      color = StatusExpiring,
      fontWeight = FontWeight.SemiBold,
    )
    OutlinedTextField(
      value = amountText,
      onValueChange = { amountText = it.filter { c -> c.isDigit() } },
      label = { Text("${strings.paidNowAmountLabel} ($currency)") },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      singleLine = true,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth().testTag("collect_debt_amount_input"),
    )
    UnifiedGoldDropdownField(
      label = strings.paymentMethodLabel,
      selectedValueText = paymentMethodLabel(method, strings),
      options = listOf(PaymentMethod.CASH, PaymentMethod.BANK_TRANSFER, PaymentMethod.CARD),
      optionLabel = { paymentMethodLabel(it, strings) },
      isOptionSelected = { it == method },
      onSelect = { method = it },
      fieldTestTag = "collect_debt_method_dropdown",
    )
    UnifiedDateField(
      valueIso = dateIso,
      onDateSelected = { dateIso = it },
      label = strings.receiptDateLabel,
      language = uiLang,
      strings = strings,
      testTag = "collect_debt_date_input",
      modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
      value = notes,
      onValueChange = { notes = it },
      label = { Text(strings.reasonOrNotesLabel) },
      singleLine = true,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth().testTag("collect_debt_notes_input"),
    )
    errorText?.let { err ->
      Text(
        text = err,
        style = MaterialTheme.typography.bodySmall,
        color = StatusAbsent,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
internal fun FreezeSubscriptionDialog(
  strings: AppStrings,
  onDismiss: () -> Unit,
  initialStartDateIso: String = RegistrationDateCalculator.todayIso(),
  initialEndDateIso: String =
    RegistrationDateCalculator.addDaysToIso(initialStartDateIso, 14) ?: initialStartDateIso,
  onConfirm: suspend (String, String, String) -> Result<Subscription>,
) {
  val scope = rememberCoroutineScope()
  var startDateIso by remember { mutableStateOf(initialStartDateIso) }
  var endDateIso by remember { mutableStateOf(initialEndDateIso) }
  var reason by remember { mutableStateOf("") }
  var submitting by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }
  val isDateRangeValid = isValidIsoDateRange(startDateIso, endDateIso)
  val uiLang = if (strings.languageCode == "AR") AppLanguage.AR else AppLanguage.TR

  SafeFormDialog(
    onDismissRequest = onDismiss,
    title = strings.freezeTitle,
    icon = { Icon(Icons.Rounded.AcUnit, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
    footer = {
      TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
        Text(strings.cancelLabel)
      }
      Button(
        enabled = !submitting && isDateRangeValid,
        onClick = {
          if (!isValidIsoDateRange(startDateIso, endDateIso)) {
            errorText = strings.dateRangeInvalidError
            return@Button
          }
          if (reason.isBlank()) {
            errorText = strings.errorReasonRequired
            return@Button
          }
          submitting = true
          errorText = null
          scope.launch {
            val res = onConfirm(startDateIso, endDateIso, reason)
            submitting = false
            res.onFailure { err -> errorText = subscriptionErrorMessage(err, strings) }
          }
        },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("freeze_confirm_button"),
      ) {
        Text(if (submitting) strings.savingLabel else strings.freezeAction, fontWeight = FontWeight.Bold)
      }
    },
  ) {
    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primaryContainer) {
      Text(
        text = strings.freezeExtensionNotice,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(10.dp),
      )
    }
    UnifiedDateField(
      valueIso = startDateIso,
      onDateSelected = { startDateIso = it },
      label = strings.freezeStartLabel,
      language = uiLang,
      strings = strings,
      testTag = "freeze_start_input",
      modifier = Modifier.fillMaxWidth(),
    )
    UnifiedDateField(
      valueIso = endDateIso,
      onDateSelected = { endDateIso = it },
      label = strings.freezeEndLabel,
      language = uiLang,
      strings = strings,
      isError = !isDateRangeValid,
      supportingText = if (!isDateRangeValid) strings.dateRangeInvalidError else null,
      testTag = "freeze_end_input",
      modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
      value = reason,
      onValueChange = { reason = it },
      label = { Text(strings.reasonRequiredLabel) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("freeze_reason_input"),
    )
    errorText?.let { err ->
      Text(
        text = err,
        style = MaterialTheme.typography.bodySmall,
        color = StatusAbsent,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.testTag("freeze_error_text"),
      )
    }
  }
}

@Composable
private fun SuspendSubscriptionDialog(
  strings: AppStrings,
  onDismiss: () -> Unit,
  onConfirm: suspend (String) -> Result<Subscription>,
) {
  val scope = rememberCoroutineScope()
  var reason by remember { mutableStateOf("") }
  var submitting by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  SafeFormDialog(
    onDismissRequest = onDismiss,
    title = strings.suspendTitle,
    icon = { Icon(Icons.Rounded.Block, contentDescription = null, tint = StatusAbsent) },
    footer = {
      TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
        Text(strings.cancelLabel)
      }
      Button(
        enabled = !submitting,
        colors = ButtonDefaults.buttonColors(containerColor = StatusAbsent),
        onClick = {
          if (reason.isBlank()) {
            errorText = strings.errorReasonRequired
            return@Button
          }
          submitting = true
          errorText = null
          scope.launch {
            val res = onConfirm(reason)
            submitting = false
            res.onFailure { err -> errorText = subscriptionErrorMessage(err, strings) }
          }
        },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("suspend_confirm_button"),
      ) {
        Text(if (submitting) strings.savingLabel else strings.suspendAction, fontWeight = FontWeight.Bold)
      }
    },
  ) {
    Surface(shape = MaterialTheme.shapes.small, color = StatusLateContainer) {
      Text(
        text = strings.suspendNoExtensionNotice,
        style = MaterialTheme.typography.bodySmall,
        color = StatusLate,
        modifier = Modifier.padding(10.dp),
      )
    }
    OutlinedTextField(
      value = reason,
      onValueChange = { reason = it },
      label = { Text(strings.reasonRequiredLabel) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("suspend_reason_input"),
    )
    errorText?.let { err ->
      Text(
        text = err,
        style = MaterialTheme.typography.bodySmall,
        color = StatusAbsent,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.testTag("suspend_error_text"),
      )
    }
  }
}

@Composable
fun EditTransactionDialog(
  tx: FinancialTransaction,
  currency: String,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onConfirm:
    suspend (Int, String, PaymentMethod?, String, String) -> Result<FinancialTransaction>,
) {
  val scope = rememberCoroutineScope()
  var amountText by remember { mutableStateOf(tx.amount.toString()) }
  var dateIso by remember {
    mutableStateOf(
      tx.receivedDateIso.ifBlank { RegistrationDateCalculator.epochMsToIso(tx.occurredAtEpochMs) },
    )
  }
  var method by remember { mutableStateOf(tx.paymentMethod ?: PaymentMethod.CASH) }
  var notes by remember { mutableStateOf(tx.notes) }
  var reason by remember { mutableStateOf("") }
  var submitting by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  SafeFormDialog(
    onDismissRequest = onDismiss,
    title = strings.editTransactionTitle,
    icon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
    footer = {
      TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
        Text(strings.cancelLabel)
      }
      Button(
        enabled = !submitting,
        onClick = {
          val parsed = amountText.toIntOrNull() ?: 0
          if (parsed <= 0) {
            errorText = strings.errorInvalidAmount
            return@Button
          }
          if (reason.isBlank()) {
            errorText = strings.errorReasonRequired
            return@Button
          }
          submitting = true
          errorText = null
          scope.launch {
            val res =
              onConfirm(
                parsed,
                dateIso,
                if (tx.paymentMethod != null) method else null,
                notes,
                reason,
              )
            submitting = false
            res.onFailure { err -> errorText = subscriptionErrorMessage(err, strings) }
          }
        },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_tx_confirm_button"),
      ) {
        Text(if (submitting) strings.savingLabel else strings.saveLabel, fontWeight = FontWeight.Bold)
      }
    },
  ) {
    OutlinedTextField(
      value = amountText,
      onValueChange = { amountText = it.filter { c -> c.isDigit() } },
      label = { Text("${strings.transactionAmountLabel} ($currency)") },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("edit_tx_amount_input"),
    )
    val uiLang = if (strings.languageCode == "AR") AppLanguage.AR else AppLanguage.TR
    UnifiedDateField(
      valueIso = dateIso,
      onDateSelected = { dateIso = it },
      label = strings.receiptDateLabel,
      language = uiLang,
      strings = strings,
      testTag = "edit_tx_date_input",
      modifier = Modifier.fillMaxWidth(),
    )
    if (tx.paymentMethod != null) {
      PaymentMethodSelectorRow(selected = method, strings = strings, onSelect = { method = it })
    }
    OutlinedTextField(
      value = notes,
      onValueChange = { notes = it },
      label = { Text(strings.subscriptionNotesLabel) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
      value = reason,
      onValueChange = { reason = it },
      label = { Text(strings.reasonRequiredLabel) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("edit_tx_reason_input"),
    )
    errorText?.let { err ->
      Text(
        text = err,
        style = MaterialTheme.typography.bodySmall,
        color = StatusAbsent,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.testTag("edit_tx_error_text"),
      )
    }
  }
}

@Composable
fun VoidTransactionDialog(
  tx: FinancialTransaction,
  currency: String,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onConfirm: suspend (String) -> Result<FinancialTransaction>,
) {
  val scope = rememberCoroutineScope()
  var reason by remember { mutableStateOf("") }
  var submitting by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  SafeFormDialog(
    onDismissRequest = onDismiss,
    title = strings.voidTransactionTitle,
    icon = { Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusAbsent) },
    footer = {
      TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
        Text(strings.cancelLabel)
      }
      Button(
        enabled = !submitting,
        colors = ButtonDefaults.buttonColors(containerColor = StatusAbsent),
        onClick = {
          if (reason.isBlank()) {
            errorText = strings.errorReasonRequired
            return@Button
          }
          submitting = true
          errorText = null
          scope.launch {
            val res = onConfirm(reason)
            submitting = false
            res.onFailure { err -> errorText = subscriptionErrorMessage(err, strings) }
          }
        },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("void_tx_confirm_button"),
      ) {
        Text(
          text = if (submitting) strings.savingLabel else strings.confirmVoidAction,
          fontWeight = FontWeight.Bold,
        )
      }
    },
  ) {
    Surface(shape = MaterialTheme.shapes.small, color = StatusAbsentContainer) {
      Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = formatMoney(tx.amount, currency),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = StatusAbsent,
        )
        Text(
          text = strings.voidWarningText,
          style = MaterialTheme.typography.bodySmall,
          color = StatusAbsent,
        )
      }
    }
    OutlinedTextField(
      value = reason,
      onValueChange = { reason = it },
      label = { Text(strings.reasonRequiredLabel) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("void_tx_reason_input"),
    )
    errorText?.let { err ->
      Text(
        text = err,
        style = MaterialTheme.typography.bodySmall,
        color = StatusAbsent,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.testTag("void_tx_error_text"),
      )
    }
  }
}

@Composable
fun EnrollAdditionalCourseDialog(
  studentItem: StudentListItem,
  state: AcademyUiState,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onConfirm:
    suspend (
      courseId: String,
      groupId: String,
      durationMonths: Int,
      customPrice: Int,
      paidNow: Int,
      paymentMethod: PaymentMethod,
      startDateIso: String,
      notes: String,
    ) -> Result<Subscription>,
) {
  val scope = rememberCoroutineScope()
  val lang = state.language
  val cur = state.profile.currencySymbol
  val enrolledCourseIds =
    remember(studentItem.enrollments, studentItem.subscriptions) {
      (studentItem.enrollments.map { it.courseId } +
          studentItem.subscriptions.map { it.courseId })
        .toSet()
    }
  val availableCourses: List<CourseListItem> =
    remember(state.courses, enrolledCourseIds) {
      state.courses.filter { it.id !in enrolledCourseIds }
    }

  var selectedCourseId by remember(availableCourses) {
    mutableStateOf(availableCourses.firstOrNull()?.id.orEmpty())
  }
  val matchingGroups =
    remember(state.groups, selectedCourseId) {
      state.groups.filter { it.courseId == selectedCourseId }
    }
  var selectedGroupId by remember(matchingGroups) {
    mutableStateOf(matchingGroups.firstOrNull()?.groupId.orEmpty())
  }
  var durationMonths by remember { mutableIntStateOf(1) }
  val selectedCourseObj = availableCourses.firstOrNull { it.id == selectedCourseId }
  var priceText by remember(selectedCourseId, durationMonths) {
    mutableStateOf(((selectedCourseObj?.monthlyPrice ?: 1500) * durationMonths).toString())
  }
  var paidText by remember(selectedCourseId, durationMonths) {
    mutableStateOf(((selectedCourseObj?.monthlyPrice ?: 1500) * durationMonths).toString())
  }
  var method by remember { mutableStateOf(PaymentMethod.CASH) }
  var startDateIso by remember { mutableStateOf(RegistrationDateCalculator.todayIso()) }
  var notes by remember { mutableStateOf("") }
  var submitting by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  SafeFormDialog(
    onDismissRequest = onDismiss,
    title = strings.enrollAdditionalCourseLabel,
    icon = { Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
    footer = {
      TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
        Text(strings.cancelLabel)
      }
      if (availableCourses.isNotEmpty()) {
        Button(
          enabled = !submitting && selectedCourseId.isNotBlank() && selectedGroupId.isNotBlank(),
          onClick = {
            val price = priceText.toIntOrNull() ?: 0
            val paid = paidText.toIntOrNull() ?: -1
            if (price <= 0 || paid < 0) {
              errorText = strings.errorInvalidAmount
              return@Button
            }
            if (paid > price) {
              errorText = strings.errorExceedsRemaining
              return@Button
            }
            submitting = true
            errorText = null
            scope.launch {
              val res =
                onConfirm(
                  selectedCourseId,
                  selectedGroupId,
                  durationMonths,
                  price,
                  paid,
                  method,
                  startDateIso,
                  notes,
                )
              submitting = false
              res.onFailure { err -> errorText = subscriptionErrorMessage(err, strings) }
            }
          },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("enroll_confirm_button"),
        ) {
          Text(if (submitting) strings.savingLabel else strings.saveLabel, fontWeight = FontWeight.Bold)
        }
      }
    },
  ) {
    if (availableCourses.isEmpty()) {
      Text(
        text = strings.noAvailableCoursesToEnroll,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    } else {
      Text(
        text = strings.selectCourseRequiredLabel,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
      )
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        availableCourses.forEach { courseItem ->
          FilterChip(
            selected = selectedCourseId == courseItem.id,
            onClick = { selectedCourseId = courseItem.id },
            label = { Text(courseItem.title.get(lang)) },
            modifier = Modifier.testTag("enroll_course_${courseItem.id}"),
          )
        }
      }

      Text(
        text = strings.selectGroupRequiredLabel,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
      )
      if (matchingGroups.isEmpty()) {
        Text(
          text = strings.noGroupsForCourseWarning,
          style = MaterialTheme.typography.bodySmall,
          color = StatusAbsent,
        )
      } else {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          matchingGroups.forEach { grp ->
            FilterChip(
              selected = selectedGroupId == grp.groupId,
              onClick = { selectedGroupId = grp.groupId },
              label = { Text(grp.name.get(lang)) },
            )
          }
        }
      }

      Text(
        text = strings.subscriptionDurationLabel,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
      )
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(
          1 to strings.duration1Month,
          3 to strings.duration3Months,
          6 to strings.duration6Months,
          12 to strings.duration12Months,
        ).forEach { (months, label) ->
          FilterChip(
            selected = durationMonths == months,
            onClick = { durationMonths = months },
            label = { Text(label) },
          )
        }
      }

      OutlinedTextField(
        value = priceText,
        onValueChange = { priceText = it.filter { c -> c.isDigit() } },
        label = { Text("${strings.subscriptionPriceLabel} ($cur)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("enroll_price_input"),
      )
      OutlinedTextField(
        value = paidText,
        onValueChange = { paidText = it.filter { c -> c.isDigit() } },
        label = { Text("${strings.paidAmountLabel} ($cur)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("enroll_paid_input"),
      )
      PaymentMethodSelectorRow(selected = method, strings = strings, onSelect = { method = it })
      UnifiedDateField(
        valueIso = startDateIso,
        onDateSelected = { startDateIso = it },
        label = strings.subscriptionStartDateLabel,
        language = lang,
        strings = strings,
        testTag = "enroll_start_date_input",
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text(strings.subscriptionNotesLabel) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      errorText?.let { err ->
        Text(
          text = err,
          style = MaterialTheme.typography.bodySmall,
          color = StatusAbsent,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.testTag("enroll_error_text"),
        )
      }
    }
  }
}

@Composable
private fun PaymentMethodSelectorRow(
  selected: PaymentMethod,
  strings: AppStrings,
  onSelect: (PaymentMethod) -> Unit,
) {
  @OptIn(ExperimentalLayoutApi::class)
  FlowRow(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    FilterChip(
      selected = selected == PaymentMethod.CASH,
      onClick = { onSelect(PaymentMethod.CASH) },
      label = { Text(strings.paymentCash) },
    )
    FilterChip(
      selected = selected == PaymentMethod.BANK_TRANSFER,
      onClick = { onSelect(PaymentMethod.BANK_TRANSFER) },
      label = { Text(strings.paymentBankTransfer) },
    )
    FilterChip(
      selected = selected == PaymentMethod.CARD,
      onClick = { onSelect(PaymentMethod.CARD) },
      label = { Text(strings.paymentCard) },
    )
  }
}

@Composable
private fun MetricMiniColumn(
  label: String,
  value: String,
  monospace: Boolean = false,
) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    CompositionLocalProvider(
      LocalLayoutDirection provides if (monospace) LayoutDirection.Ltr else LocalLayoutDirection.current,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Bold,
        fontFamily = if (monospace) FontFamily.Monospace else FontFamily.Default,
      )
    }
  }
}

@Composable
private fun FinancialPillBox(
  label: String,
  value: String,
  tint: Color,
  bg: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = bg,
    modifier = modifier.semantics(mergeDescendants = true) {},
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = tint,
        maxLines = 1,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = tint,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
