package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.export.ExportManager
import com.example.data.export.ExportSummaryItem
import com.example.data.export.ExportTableRow
import com.example.ui.components.*
import com.example.ui.state.*
import com.example.ui.theme.LocalFinanceColors
import com.example.util.AnalyticsHelper
import com.example.util.Formatters
import com.example.util.LocaleHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

@Composable
fun ReportsScreen(
    state: MainAppState,
    onFeedback: (Boolean, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = state.settings.language
    val scope = rememberCoroutineScope()
    val financeColors = LocalFinanceColors.current

    var selectedPeriod by remember { mutableStateOf(DateFilterPreset.THIS_MONTH) }
    var customStart by remember { mutableLongStateOf(Formatters.startOfMonthMillis()) }
    var customEnd by remember { mutableLongStateOf(Formatters.endOfTodayMillis()) }
    var showCustomDialog by remember { mutableStateOf(false) }

    var selectedType by remember { mutableStateOf(ReportType.SUMMARY) }

    val (startMillis, endMillis) = remember(selectedPeriod, customStart, customEnd) {
        AnalyticsHelper.resolveRange(selectedPeriod, customStart, customEnd)
    }

    val periodLabel = when (selectedPeriod) {
        DateFilterPreset.TODAY -> stringResource(R.string.rep_daily)
        DateFilterPreset.THIS_WEEK -> stringResource(R.string.rep_weekly)
        DateFilterPreset.THIS_MONTH -> stringResource(R.string.rep_monthly)
        DateFilterPreset.THIS_YEAR -> stringResource(R.string.rep_yearly)
        DateFilterPreset.CUSTOM -> "${Formatters.formatDateShort(startMillis, lang)} - ${Formatters.formatDateShort(endMillis, lang)}"
    }

    val reportTypeLabel = when (selectedType) {
        ReportType.SUMMARY -> stringResource(R.string.rep_summary)
        ReportType.PEOPLE -> stringResource(R.string.rep_people)
        ReportType.SHOP -> stringResource(R.string.rep_shop)
        ReportType.ACCOUNT -> stringResource(R.string.rep_account)
        ReportType.INCOME -> stringResource(R.string.rep_income)
        ReportType.EXPENSE -> stringResource(R.string.rep_expense)
        ReportType.RECEIVABLE -> stringResource(R.string.rep_receivable)
        ReportType.PAYABLE -> stringResource(R.string.rep_payable)
    }

    val ledger = remember(state, startMillis, endMillis, lang) {
        AnalyticsHelper.buildUnifiedLedger(state, context, startMillis, endMillis)
    }

    val summaryData = remember(state, startMillis, endMillis) {
        val inc = state.incomeExpenses.filter { it.type == "INCOME" && it.timestamp in startMillis..endMillis }.sumOf { it.amountPoisha }
        val exp = state.incomeExpenses.filter { it.type == "EXPENSE" && it.timestamp in startMillis..endMillis }.sumOf { it.amountPoisha }
        val recv = state.people.filter { it.balancePoisha > 0 }.sumOf { it.balancePoisha }
        val pay = state.people.filter { it.balancePoisha < 0 }.sumOf { -it.balancePoisha }
        val shopDue = state.shops.filter { it.duePoisha > 0 }.sumOf { it.duePoisha }
        val accBal = state.accounts.sumOf { it.currentBalancePoisha }
        Triple(inc to exp, recv to pay, shopDue to accBal)
    }

    val summaryItemsForExport = remember(summaryData, lang) {
        val (incExp, recvPay, shopAcc) = summaryData
        listOf(
            ExportSummaryItem(context.getString(R.string.ie_total_income), Formatters.formatPoisha(incExp.first, lang)),
            ExportSummaryItem(context.getString(R.string.ie_total_expense), Formatters.formatPoisha(incExp.second, lang)),
            ExportSummaryItem(context.getString(R.string.people_total_receivable), Formatters.formatPoisha(recvPay.first, lang)),
            ExportSummaryItem(context.getString(R.string.people_total_payable), Formatters.formatPoisha(recvPay.second, lang)),
            ExportSummaryItem(context.getString(R.string.shop_total_due), Formatters.formatPoisha(shopAcc.first, lang)),
            ExportSummaryItem(context.getString(R.string.dash_total_assets), Formatters.formatPoisha(shopAcc.second + recvPay.first, lang))
        )
    }

    val exportRows: List<ExportTableRow> = remember(selectedType, state, ledger, lang) {
        when (selectedType) {
            ReportType.SUMMARY -> AnalyticsHelper.ledgerToPdfRows(ledger, context, lang)
            ReportType.INCOME -> AnalyticsHelper.ledgerToPdfRows(ledger.filter { it.kind == LedgerKind.INCOME }, context, lang)
            ReportType.EXPENSE -> AnalyticsHelper.ledgerToPdfRows(ledger.filter { it.kind == LedgerKind.EXPENSE }, context, lang)
            ReportType.PEOPLE -> state.people.map { p ->
                val lbl = when {
                    p.balancePoisha > 0 -> context.getString(R.string.people_will_receive)
                    p.balancePoisha < 0 -> context.getString(R.string.people_i_owe)
                    else -> context.getString(R.string.people_settled)
                }
                ExportTableRow(
                    date = Formatters.formatDateShort(p.updatedAt, lang),
                    details = p.name,
                    typeLabel = lbl,
                    amount = Formatters.formatPoisha(abs(p.balancePoisha), lang)
                )
            }
            ReportType.SHOP -> state.shops.map { s ->
                ExportTableRow(
                    date = Formatters.formatDateShort(s.updatedAt, lang),
                    details = s.name,
                    typeLabel = context.getString(R.string.due),
                    amount = Formatters.formatPoisha(s.duePoisha, lang)
                )
            }
            ReportType.ACCOUNT -> state.accounts.map { a ->
                ExportTableRow(
                    date = Formatters.formatDateShort(a.updatedAt, lang),
                    details = LocaleHelper.accountDisplayName(context, a.name, a.isDefaultCash),
                    typeLabel = context.getString(LocaleHelper.accountTypeLabelRes(a.type)),
                    amount = Formatters.formatPoisha(a.currentBalancePoisha, lang)
                )
            }
            ReportType.RECEIVABLE -> state.people.filter { it.balancePoisha > 0 }.map { p ->
                ExportTableRow(
                    date = Formatters.formatDateShort(p.updatedAt, lang),
                    details = p.name,
                    typeLabel = context.getString(R.string.people_will_receive),
                    amount = Formatters.formatPoisha(p.balancePoisha, lang)
                )
            }
            ReportType.PAYABLE -> {
                val pRows = state.people.filter { it.balancePoisha < 0 }.map { p ->
                    ExportTableRow(
                        date = Formatters.formatDateShort(p.updatedAt, lang),
                        details = p.name,
                        typeLabel = context.getString(R.string.people_i_owe),
                        amount = Formatters.formatPoisha(-p.balancePoisha, lang)
                    )
                }
                val sRows = state.shops.filter { it.duePoisha > 0 }.map { s ->
                    ExportTableRow(
                        date = Formatters.formatDateShort(s.updatedAt, lang),
                        details = s.name,
                        typeLabel = context.getString(R.string.menu_shop_baki),
                        amount = Formatters.formatPoisha(s.duePoisha, lang)
                    )
                }
                pRows + sRows
            }
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            ExportManager.writeReportPdf(
                                outputStream = out,
                                context = context,
                                language = lang,
                                reportTitle = reportTypeLabel,
                                periodLabel = periodLabel,
                                summaryItems = summaryItemsForExport,
                                rows = exportRows
                            )
                        }
                        true
                    } catch (_: Exception) {
                        false
                    }
                }
                onFeedback(ok, if (ok) R.string.pdf_exported else R.string.export_failed)
            }
        }
    }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            val headers = listOf(
                                context.getString(R.string.pdf_col_date),
                                context.getString(R.string.pdf_col_title),
                                context.getString(R.string.pdf_col_type),
                                context.getString(R.string.pdf_col_amount)
                            )
                            val rows = exportRows.map { listOf(it.date, it.details, it.typeLabel, it.amount) }
                            ExportManager.writeCsv(out, headers, rows)
                        }
                        true
                    } catch (_: Exception) {
                        false
                    }
                }
                onFeedback(ok, if (ok) R.string.csv_exported else R.string.export_failed)
            }
        }
    }

    val dashSummary = remember(state) { AnalyticsHelper.computeDashboardSummary(state) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Export Action Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { pdfLauncher.launch("amar_hisab_report_${System.currentTimeMillis()}.pdf") },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_pdf_button")
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.export_pdf))
                }
                OutlinedButton(
                    onClick = { csvLauncher.launch("amar_hisab_report_${System.currentTimeMillis()}.csv") },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_csv_button")
                ) {
                    Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.export_csv))
                }
            }
        }

        // Period Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.rep_period), style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        DateFilterPreset.TODAY to R.string.rep_daily,
                        DateFilterPreset.THIS_WEEK to R.string.rep_weekly,
                        DateFilterPreset.THIS_MONTH to R.string.rep_monthly,
                        DateFilterPreset.THIS_YEAR to R.string.rep_yearly,
                        DateFilterPreset.CUSTOM to R.string.rep_custom
                    ).forEach { (p, res) ->
                        FilterChip(
                            selected = selectedPeriod == p,
                            onClick = {
                                if (p == DateFilterPreset.CUSTOM) {
                                    showCustomDialog = true
                                } else {
                                    selectedPeriod = p
                                }
                            },
                            label = { Text(stringResource(res)) }
                        )
                    }
                }
            }
        }

        // Report Category Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.rep_type), style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        ReportType.SUMMARY to R.string.rep_summary,
                        ReportType.INCOME to R.string.rep_income,
                        ReportType.EXPENSE to R.string.rep_expense,
                        ReportType.PEOPLE to R.string.rep_people,
                        ReportType.SHOP to R.string.rep_shop,
                        ReportType.ACCOUNT to R.string.rep_account,
                        ReportType.RECEIVABLE to R.string.rep_receivable,
                        ReportType.PAYABLE to R.string.rep_payable
                    ).forEach { (t, res) ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(stringResource(res)) }
                        )
                    }
                }
            }
        }

        // Summary Stats for Period
        item {
            val (incExp, recvPay, shopAcc) = summaryData
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatTile(
                        title = stringResource(R.string.ie_total_income),
                        value = Formatters.formatPoisha(incExp.first, lang),
                        icon = Icons.Outlined.Description,
                        accentColor = financeColors.income,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatTile(
                        title = stringResource(R.string.ie_total_expense),
                        value = Formatters.formatPoisha(incExp.second, lang),
                        icon = Icons.Outlined.Description,
                        accentColor = financeColors.expense,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatTile(
                        title = stringResource(R.string.people_total_receivable),
                        value = Formatters.formatPoisha(recvPay.first, lang),
                        icon = Icons.Outlined.Description,
                        accentColor = financeColors.income,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatTile(
                        title = stringResource(R.string.shop_total_due),
                        value = Formatters.formatPoisha(shopAcc.first + recvPay.second, lang),
                        icon = Icons.Outlined.Description,
                        accentColor = financeColors.warning,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Chart inside Reports
        item {
            FinanceCard {
                Text(
                    text = stringResource(R.string.dash_income_vs_expense),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                IncomeExpenseBarChart(
                    bars = dashSummary.incomeExpenseBars,
                    language = lang
                )
            }
        }

        // Report Rows
        if (exportRows.isEmpty()) {
            item {
                FinanceCard {
                    EmptyStateView(message = stringResource(R.string.no_data))
                }
            }
        } else {
            items(exportRows) { row ->
                FinanceCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(row.details, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${row.date} • ${row.typeLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = row.amount,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }

    if (showCustomDialog) {
        var s by remember { mutableLongStateOf(customStart) }
        var e by remember { mutableLongStateOf(customEnd) }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text(stringResource(R.string.rep_custom)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DatePickerField(
                        label = stringResource(R.string.from_date),
                        timestamp = s,
                        language = lang,
                        onDateSelected = { s = it }
                    )
                    DatePickerField(
                        label = stringResource(R.string.to_date),
                        timestamp = e,
                        language = lang,
                        onDateSelected = { e = it }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    customStart = minOf(s, e)
                    customEnd = maxOf(s, e)
                    selectedPeriod = DateFilterPreset.CUSTOM
                    showCustomDialog = false
                }) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
