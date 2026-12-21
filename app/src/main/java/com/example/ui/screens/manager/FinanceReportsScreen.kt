package com.example.ui.screens.manager

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.localization.AppStrings
import com.example.model.FinancialTransaction
import com.example.model.PaymentMethod
import com.example.model.TransactionStatus
import com.example.model.TransactionType
import com.example.ui.components.CurrencyRowLegend
import com.example.ui.components.IncomeExpenseChart
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SafeFormDialog
import com.example.ui.components.WeeklyAttendanceChart
import com.example.ui.components.formatMoney
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentContainer
import com.example.ui.theme.StatusExpiring
import com.example.ui.theme.StatusExpiringContainer
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentContainer
import com.example.ui.viewmodel.AcademyUiState

@Composable
fun FinanceScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onAddTransaction: (String, Int, TransactionType) -> Unit,
  onEditTransaction:
    suspend (
      transactionId: String,
      newAmount: Int,
      newDateIso: String,
      newMethod: PaymentMethod?,
      newNotes: String,
      reason: String,
    ) -> Result<FinancialTransaction> = { _, _, _, _, _, _ ->
    Result.failure(IllegalStateException("Edit transaction handler unavailable"))
  },
  onVoidTransaction: suspend (transactionId: String, reason: String) -> Result<FinancialTransaction> =
    { _, _ ->
      Result.failure(IllegalStateException("Void transaction handler unavailable"))
    },
  modifier: Modifier = Modifier,
) {
  var filterType by remember { mutableStateOf<TransactionType?>(null) }
  var filterStatus by remember { mutableStateOf<TransactionStatus?>(null) }
  var showAddDialog by remember { mutableStateOf(false) }
  var editingTx by remember { mutableStateOf<FinancialTransaction?>(null) }
  var voidingTx by remember { mutableStateOf<FinancialTransaction?>(null) }
  var feedbackNotice by remember { mutableStateOf<String?>(null) }
  val currency = state.profile.currencySymbol

  val filteredTransactions =
    remember(state.transactions, filterType, filterStatus) {
      state.transactions.filter { tx ->
        val matchesType = filterType == null || tx.type == filterType
        val matchesStatus = filterStatus == null || tx.status == filterStatus
        matchesType && matchesStatus
      }
    }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    floatingActionButton = {
      if (state.permissions.canManageFinance) {
        FloatingActionButton(
          onClick = { showAddDialog = true },
          containerColor = MaterialTheme.colorScheme.secondary,
          contentColor = MaterialTheme.colorScheme.onSecondary,
          modifier = Modifier.testTag("add_transaction_fab"),
        ) {
          Icon(imageVector = Icons.Rounded.Add, contentDescription = strings.addTransactionTitle)
        }
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("finance_lazy_list"),
      contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        AnimatedVisibility(visible = feedbackNotice != null) {
          feedbackNotice?.let { msg ->
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = StatusPresentContainer,
              border = BorderStroke(1.dp, StatusPresent.copy(alpha = 0.4f)),
              modifier = Modifier.fillMaxWidth().testTag("finance_feedback_banner"),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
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
      }

      // Cash-Basis Income & Expenses KPIs
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          KpiMetricCard(
            title = strings.actualIncomeLabel,
            value = formatMoney(state.totalIncome, currency),
            icon = Icons.Rounded.ArrowDownward,
            accentColor = StatusPresent,
            containerColor = StatusPresentContainer,
            modifier = Modifier.weight(1f).testTag("finance_actual_income_card"),
          )
          KpiMetricCard(
            title = strings.actualExpensesLabel,
            value = formatMoney(state.totalExpenses, currency),
            icon = Icons.Rounded.ArrowUpward,
            accentColor = StatusAbsent,
            containerColor = StatusAbsentContainer,
            modifier = Modifier.weight(1f).testTag("finance_actual_expenses_card"),
          )
        }
      }

      // Net Cash Balance + Outstanding Receivables Cards
      item {
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.AccountBalanceWallet,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Text(
                text = strings.netBalanceLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
            Text(
              text = formatMoney(state.netBalance, currency),
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.testTag("finance_net_balance_value"),
            )
          }
        }
      }

      item {
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = StatusExpiringContainer),
          border = BorderStroke(1.dp, StatusExpiring.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth().testTag("finance_receivables_card"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(
                  imageVector = Icons.Rounded.PendingActions,
                  contentDescription = null,
                  tint = StatusExpiring,
                )
                Text(
                  text = strings.outstandingReceivablesLabel,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = StatusExpiring,
                )
              }
              Text(
                text = formatMoney(state.totalReceivables, currency),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = StatusExpiring,
                modifier = Modifier.testTag("finance_receivables_value"),
              )
            }
            Text(
              text = strings.receivablesExcludedNotice,
              style = MaterialTheme.typography.labelSmall,
              color = StatusExpiring.copy(alpha = 0.9f),
            )
          }
        }
      }

      // Separated Course vs Store / General Reports Card
      item {
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth().testTag("finance_course_vs_general_card"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Storefront,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = strings.courseVsGeneralReportTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = StatusPresentContainer,
                modifier = Modifier.weight(1f),
              ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = strings.courseIncomeReportLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusPresent,
                  )
                  Text(
                    text = formatMoney(state.courseIncome, currency),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = StatusPresent,
                    modifier = Modifier.testTag("finance_course_income_value"),
                  )
                }
              }
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.weight(1f),
              ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = strings.generalIncomeReportLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                  Text(
                    text = formatMoney(state.generalIncome, currency),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.testTag("finance_general_income_value"),
                  )
                }
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = StatusExpiringContainer,
                modifier = Modifier.weight(1f),
              ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = strings.courseReceivablesReportLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusExpiring,
                  )
                  Text(
                    text = formatMoney(state.courseReceivables, currency),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = StatusExpiring,
                    modifier = Modifier.testTag("finance_course_receivables_value"),
                  )
                }
              }
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.weight(1f),
              ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = strings.generalReceivablesReportLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = formatMoney(state.generalReceivables, currency),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("finance_general_receivables_value"),
                  )
                }
              }
            }
          }
        }
      }

      item {
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = strings.monthlyCashflowTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
              CurrencyRowLegend(strings.incomeLabel, "", StatusPresent)
              CurrencyRowLegend(strings.expenseLabel, "", MaterialTheme.colorScheme.secondary)
            }
            IncomeExpenseChart(
              points = state.monthlyFinance,
              language = state.language,
              incomeColor = StatusPresent,
              expenseColor = MaterialTheme.colorScheme.secondary,
            )
          }
        }
      }

      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("finance_filter_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChip(
              selected = filterType == null && filterStatus == null,
              onClick = {
                filterType = null
                filterStatus = null
              },
              label = { Text(strings.allLabel) },
              modifier = Modifier.testTag("finance_filter_all"),
            )
            FilterChip(
              selected = filterType == TransactionType.INCOME,
              onClick = {
                filterType = if (filterType == TransactionType.INCOME) null else TransactionType.INCOME
              },
              label = { Text(strings.incomeLabel) },
              modifier = Modifier.testTag("finance_filter_income"),
            )
            FilterChip(
              selected = filterType == TransactionType.EXPENSE,
              onClick = {
                filterType =
                  if (filterType == TransactionType.EXPENSE) null else TransactionType.EXPENSE
              },
              label = { Text(strings.expenseLabel) },
              modifier = Modifier.testTag("finance_filter_expense"),
            )
            FilterChip(
              selected = filterStatus == TransactionStatus.RECEIVED,
              onClick = {
                filterStatus =
                  if (filterStatus == TransactionStatus.RECEIVED) null
                  else TransactionStatus.RECEIVED
              },
              label = { Text(strings.statusReceivedLabel) },
              modifier = Modifier.testTag("finance_filter_received"),
            )
            FilterChip(
              selected = filterStatus == TransactionStatus.ON_ACCOUNT,
              onClick = {
                filterStatus =
                  if (filterStatus == TransactionStatus.ON_ACCOUNT) null
                  else TransactionStatus.ON_ACCOUNT
              },
              label = { Text(strings.statusOnAccountLabel) },
              modifier = Modifier.testTag("finance_filter_on_account"),
            )
            FilterChip(
              selected = filterStatus == TransactionStatus.VOIDED,
              onClick = {
                filterStatus =
                  if (filterStatus == TransactionStatus.VOIDED) null else TransactionStatus.VOIDED
              },
              label = { Text(strings.statusVoidedLabel) },
              modifier = Modifier.testTag("finance_filter_voided"),
            )
          }
        }
      }

      items(filteredTransactions, key = { it.transactionId }) { tx ->
        LedgerTransactionRow(
          tx = tx,
          language = state.language,
          currency = currency,
          strings = strings,
          canEditOrVoid = state.permissions.canEditOrVoidTransactions,
          onEdit = { editingTx = tx },
          onVoid = { voidingTx = tx },
        )
      }
    }
  }

  if (showAddDialog) {
    AddTransactionDialog(
      strings = strings,
      onDismiss = { showAddDialog = false },
      onConfirm = { title, amount, type ->
        onAddTransaction(title, amount, type)
        showAddDialog = false
      },
    )
  }

  editingTx?.let { tx ->
    EditTransactionDialog(
      tx = tx,
      currency = currency,
      strings = strings,
      onDismiss = { editingTx = null },
      onConfirm = { newAmount, newDate, newMethod, newNotes, reason ->
        val res = onEditTransaction(tx.transactionId, newAmount, newDate, newMethod, newNotes, reason)
        if (res.isSuccess) {
          editingTx = null
          feedbackNotice = strings.subscriptionOperationSaved
        }
        res
      },
    )
  }

  voidingTx?.let { tx ->
    VoidTransactionDialog(
      tx = tx,
      currency = currency,
      strings = strings,
      onDismiss = { voidingTx = null },
      onConfirm = { reason ->
        val res = onVoidTransaction(tx.transactionId, reason)
        if (res.isSuccess) {
          voidingTx = null
          feedbackNotice = strings.subscriptionOperationSaved
        }
        res
      },
    )
  }
}

@Composable
private fun AddTransactionDialog(
  strings: AppStrings,
  onDismiss: () -> Unit,
  onConfirm: (String, Int, TransactionType) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var amountText by remember { mutableStateOf("") }
  var txType by remember { mutableStateOf(TransactionType.INCOME) }

  SafeFormDialog(
    onDismissRequest = onDismiss,
    title = strings.addTransactionTitle,
    footer = {
      TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
        Text(strings.cancelLabel)
      }
      Button(
        onClick = { onConfirm(title, amountText.toIntOrNull() ?: 0, txType) },
        enabled = title.isNotBlank() && (amountText.toIntOrNull() ?: 0) > 0,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Text(strings.saveLabel)
      }
    },
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(
        selected = txType == TransactionType.INCOME,
        onClick = { txType = TransactionType.INCOME },
        label = { Text(strings.incomeLabel) },
      )
      FilterChip(
        selected = txType == TransactionType.EXPENSE,
        onClick = { txType = TransactionType.EXPENSE },
        label = { Text(strings.expenseLabel) },
      )
    }
    OutlinedTextField(
      value = title,
      onValueChange = { title = it },
      label = { Text(strings.transactionTitleLabel) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
      value = amountText,
      onValueChange = { amountText = it.filter { c -> c.isDigit() } },
      label = { Text(strings.transactionAmountLabel) },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
  }
}

@Composable
fun ReportsScreen(
  state: AcademyUiState,
  strings: AppStrings,
  modifier: Modifier = Modifier,
) {
  val totalEnrolled = state.courses.sumOf { it.activeEnrolledCount }.coerceAtLeast(1)
  val avgAttendance =
    if (state.students.isEmpty()) 0 else state.students.sumOf { it.attendanceRate } / state.students.size

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        KpiMetricCard(
          title = strings.avgAttendanceTitle,
          value = "$avgAttendance%",
          icon = Icons.Rounded.TrendingUp,
          accentColor = StatusPresent,
          containerColor = StatusPresentContainer,
          modifier = Modifier.weight(1f),
        )
        KpiMetricCard(
          title = strings.retentionRateTitle,
          value = "91%",
          icon = Icons.Rounded.Insights,
          accentColor = MaterialTheme.colorScheme.primary,
          containerColor = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.weight(1f),
        )
      }
    }

    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = strings.attendanceTrendTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          WeeklyAttendanceChart(
            points = state.weeklyTrend.map { (day, pct) -> day.get(state.language) to pct },
            barColor = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }

    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = strings.courseDistributionTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          state.courses.forEach { course ->
            val ratio = (course.activeEnrolledCount.toFloat() / totalEnrolled).coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = course.title.get(state.language),
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = "${course.activeEnrolledCount} ${strings.studentsCountLabel}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Bold,
                )
              }
              LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}
