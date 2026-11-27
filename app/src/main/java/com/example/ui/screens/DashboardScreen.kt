package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CallMade
import androidx.compose.material.icons.automirrored.outlined.CallReceived
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.*
import com.example.ui.state.DateFilterPreset
import com.example.ui.state.LedgerKind
import com.example.ui.state.MainAppState
import com.example.ui.state.UnifiedLedgerItem
import com.example.ui.theme.*
import com.example.util.AnalyticsHelper
import com.example.util.Formatters

@Composable
fun DashboardScreen(
    state: MainAppState,
    onSelectFilter: (DateFilterPreset, Long?, Long?) -> Unit,
    onQuickAddIncome: () -> Unit,
    onQuickAddExpense: () -> Unit,
    onNavigatePeople: () -> Unit,
    onNavigateShopBaki: () -> Unit,
    onNavigateAccounts: () -> Unit,
    onNavigateReports: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = state.settings.language
    val financeColors = LocalFinanceColors.current

    val summary = remember(state) {
        AnalyticsHelper.computeDashboardSummary(state)
    }
    val recentTransactions = remember(state, lang) {
        val (s, e) = AnalyticsHelper.resolveRange(
            state.dashboardFilter,
            state.customStartMillis,
            state.customEndMillis
        )
        val filtered = AnalyticsHelper.buildUnifiedLedger(state, context, s, e)
        if (filtered.isNotEmpty()) filtered.take(8)
        else AnalyticsHelper.buildUnifiedLedger(state, context).take(8)
    }

    var showCustomRangeDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Net Worth Hero Card
        item {
            val netWorth = summary.totalAssetsPoisha - summary.totalLiabilitiesPoisha
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(financeColors.navyHero, financeColors.navyHeroSecondary)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.dash_net_worth),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PureWhite.copy(alpha = 0.75f)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = Formatters.formatPoisha(netWorth, lang),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = PureWhite
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = EmeraldBright.copy(alpha = 0.22f),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = EmeraldBright
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = PureWhite.copy(alpha = 0.14f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.dash_total_assets),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = Formatters.formatPoisha(summary.totalAssetsPoisha, lang),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldBright
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.dash_total_liabilities),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = Formatters.formatPoisha(summary.totalLiabilitiesPoisha, lang),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFFCA5A5)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Date Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val filterItems = listOf(
                    DateFilterPreset.TODAY to R.string.today,
                    DateFilterPreset.THIS_WEEK to R.string.this_week,
                    DateFilterPreset.THIS_MONTH to R.string.this_month,
                    DateFilterPreset.THIS_YEAR to R.string.this_year,
                    DateFilterPreset.CUSTOM to R.string.custom_range
                )
                filterItems.forEach { (preset, labelRes) ->
                    FilterChip(
                        selected = state.dashboardFilter == preset,
                        onClick = {
                            if (preset == DateFilterPreset.CUSTOM) {
                                showCustomRangeDialog = true
                            } else {
                                onSelectFilter(preset, null, null)
                            }
                        },
                        label = { Text(stringResource(labelRes)) },
                        modifier = Modifier.testTag("dash_filter_${preset.name.lowercase()}")
                    )
                }
            }
        }

        // 3. Quick Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.dash_quick_actions),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionPill(
                        label = stringResource(R.string.qa_add_income),
                        icon = Icons.Outlined.AddCircleOutline,
                        containerColor = financeColors.income.copy(alpha = 0.14f),
                        contentColor = financeColors.income,
                        testTag = "qa_income_button",
                        onClick = onQuickAddIncome
                    )
                    QuickActionPill(
                        label = stringResource(R.string.qa_add_expense),
                        icon = Icons.Outlined.RemoveCircleOutline,
                        containerColor = financeColors.expense.copy(alpha = 0.14f),
                        contentColor = financeColors.expense,
                        testTag = "qa_expense_button",
                        onClick = onQuickAddExpense
                    )
                    QuickActionPill(
                        label = stringResource(R.string.qa_people_tx),
                        icon = Icons.Outlined.PeopleOutline,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        testTag = "qa_people_button",
                        onClick = onNavigatePeople
                    )
                    QuickActionPill(
                        label = stringResource(R.string.qa_shop_purchase),
                        icon = Icons.Outlined.Storefront,
                        containerColor = financeColors.warning.copy(alpha = 0.14f),
                        contentColor = financeColors.warning,
                        testTag = "qa_shop_button",
                        onClick = onNavigateShopBaki
                    )
                    QuickActionPill(
                        label = stringResource(R.string.qa_transfer),
                        icon = Icons.AutoMirrored.Outlined.CompareArrows,
                        containerColor = financeColors.transfer.copy(alpha = 0.14f),
                        contentColor = financeColors.transfer,
                        testTag = "qa_transfer_button",
                        onClick = onNavigateAccounts
                    )
                }
            }
        }

        // 4. Today & Monthly Income/Expense Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatTile(
                        title = stringResource(R.string.dash_today_income),
                        value = Formatters.formatPoisha(summary.todayIncomePoisha, lang),
                        icon = Icons.Outlined.TrendingUp,
                        accentColor = financeColors.income,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatTile(
                        title = stringResource(R.string.dash_today_expense),
                        value = Formatters.formatPoisha(summary.todayExpensePoisha, lang),
                        icon = Icons.Outlined.TrendingDown,
                        accentColor = financeColors.expense,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatTile(
                        title = stringResource(R.string.dash_monthly_income),
                        value = Formatters.formatPoisha(summary.monthlyIncomePoisha, lang),
                        icon = Icons.Outlined.Savings,
                        accentColor = financeColors.income,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatTile(
                        title = stringResource(R.string.dash_monthly_expense),
                        value = Formatters.formatPoisha(summary.monthlyExpensePoisha, lang),
                        icon = Icons.Outlined.ShoppingCart,
                        accentColor = financeColors.expense,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 5. Cash, Bank, bKash, Nagad & Other Accounts Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.menu_accounts),
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(onClick = onNavigateAccounts) {
                        Text(stringResource(R.string.view_all))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatTile(
                        title = stringResource(R.string.dash_total_cash),
                        value = Formatters.formatPoisha(summary.totalCashPoisha, lang),
                        icon = Icons.Outlined.Payments,
                        accentColor = ChartCash,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateAccounts
                    )
                    MetricStatTile(
                        title = stringResource(R.string.dash_total_bank),
                        value = Formatters.formatPoisha(summary.totalBankPoisha, lang),
                        icon = Icons.Outlined.AccountBalance,
                        accentColor = ChartBank,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateAccounts
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatTile(
                        title = stringResource(R.string.dash_bkash),
                        value = Formatters.formatPoisha(summary.totalBkashPoisha, lang),
                        icon = Icons.Outlined.Smartphone,
                        accentColor = ChartBkash,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateAccounts
                    )
                    MetricStatTile(
                        title = stringResource(R.string.dash_nagad),
                        value = Formatters.formatPoisha(summary.totalNagadPoisha, lang),
                        icon = Icons.Outlined.Smartphone,
                        accentColor = ChartNagad,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateAccounts
                    )
                }
                MetricStatTile(
                    title = stringResource(R.string.dash_other_accounts),
                    value = Formatters.formatPoisha(summary.totalOtherAccountsPoisha, lang),
                    icon = Icons.Outlined.Wallet,
                    accentColor = ChartRocket,
                    onClick = onNavigateAccounts
                )
            }
        }

        // 6. People Receivable / Payable & Shop Due
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatTile(
                        title = stringResource(R.string.dash_receivable),
                        value = Formatters.formatPoisha(summary.totalReceivablePoisha, lang),
                        icon = Icons.AutoMirrored.Outlined.CallReceived,
                        accentColor = financeColors.income,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigatePeople
                    )
                    MetricStatTile(
                        title = stringResource(R.string.dash_payable),
                        value = Formatters.formatPoisha(summary.totalPayablePoisha, lang),
                        icon = Icons.AutoMirrored.Outlined.CallMade,
                        accentColor = financeColors.expense,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigatePeople
                    )
                }
                MetricStatTile(
                    title = stringResource(R.string.dash_shop_due),
                    value = Formatters.formatPoisha(summary.totalShopDuePoisha, lang),
                    icon = Icons.Outlined.Storefront,
                    accentColor = financeColors.warning,
                    onClick = onNavigateShopBaki
                )
            }
        }

        // 7. Charts: Income vs Expense & Account Balance Chart
        item {
            FinanceCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.dash_income_vs_expense),
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(onClick = onNavigateReports) {
                        Text(stringResource(R.string.menu_reports))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                IncomeExpenseBarChart(
                    bars = summary.incomeExpenseBars,
                    language = lang
                )
            }
        }

        item {
            FinanceCard {
                Text(
                    text = stringResource(R.string.dash_account_balances),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(14.dp))
                AccountBalanceBreakdownChart(
                    slices = summary.accountSlices,
                    language = lang
                )
            }
        }

        // 8. Recent Transactions Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.dash_recent_transactions),
                    style = MaterialTheme.typography.titleMedium
                )
                TextButton(onClick = onNavigateReports) {
                    Text(stringResource(R.string.view_all))
                }
            }
        }

        if (recentTransactions.isEmpty()) {
            item {
                FinanceCard {
                    EmptyStateView(message = stringResource(R.string.no_data))
                }
            }
        } else {
            items(recentTransactions, key = { it.uid }) { item ->
                LedgerTransactionRow(item = item, language = lang)
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showCustomRangeDialog) {
        var start by remember {
            mutableStateOf(state.customStartMillis ?: Formatters.startOfMonthMillis())
        }
        var end by remember {
            mutableStateOf(state.customEndMillis ?: Formatters.endOfTodayMillis())
        }
        AlertDialog(
            onDismissRequest = { showCustomRangeDialog = false },
            title = { Text(stringResource(R.string.custom_range)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DatePickerField(
                        label = stringResource(R.string.from_date),
                        timestamp = start,
                        language = lang,
                        onDateSelected = { start = it }
                    )
                    DatePickerField(
                        label = stringResource(R.string.to_date),
                        timestamp = end,
                        language = lang,
                        onDateSelected = { end = it }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val s = minOf(start, end)
                    val e = maxOf(start, end)
                    onSelectFilter(DateFilterPreset.CUSTOM, s, e)
                    showCustomRangeDialog = false
                }) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomRangeDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor
            )
        }
    }
}

@Composable
fun LedgerTransactionRow(
    item: UnifiedLedgerItem,
    language: String
) {
    val financeColors = LocalFinanceColors.current
    val (accent, icon) = when (item.kind) {
        LedgerKind.INCOME -> financeColors.income to Icons.Outlined.ArrowDownward
        LedgerKind.EXPENSE -> financeColors.expense to Icons.Outlined.ArrowUpward
        LedgerKind.PEOPLE -> (if (item.isPositiveEffect == true) financeColors.income else financeColors.expense) to Icons.Outlined.PersonOutline
        LedgerKind.SHOP_PURCHASE -> financeColors.warning to Icons.Outlined.Storefront
        LedgerKind.SHOP_PAYMENT -> financeColors.transfer to Icons.Outlined.ReceiptLong
        LedgerKind.ACCOUNT_TX -> financeColors.transfer to Icons.AutoMirrored.Outlined.CompareArrows
    }

    val amountPrefix = when (item.isPositiveEffect) {
        true -> "+"
        false -> "-"
        null -> ""
    }

    FinanceCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = Formatters.formatDateReadable(item.timestamp, language),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "$amountPrefix${Formatters.formatPoisha(item.amountPoisha, language)}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
    }
}
