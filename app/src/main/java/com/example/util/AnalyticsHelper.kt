package com.example.util

import android.content.Context
import com.example.R
import com.example.data.export.ExportTableRow
import com.example.ui.state.*
import java.util.Calendar

object AnalyticsHelper {

    fun resolveRange(
        preset: DateFilterPreset,
        customStart: Long? = null,
        customEnd: Long? = null
    ): Pair<Long, Long> {
        val nowEnd = Formatters.endOfTodayMillis()
        return when (preset) {
            DateFilterPreset.TODAY -> Formatters.startOfTodayMillis() to nowEnd
            DateFilterPreset.THIS_WEEK -> Formatters.startOfWeekMillis() to nowEnd
            DateFilterPreset.THIS_MONTH -> Formatters.startOfMonthMillis() to nowEnd
            DateFilterPreset.THIS_YEAR -> Formatters.startOfYearMillis() to nowEnd
            DateFilterPreset.CUSTOM -> {
                val start = customStart?.let { Formatters.startOfDayMillis(it) } ?: Formatters.startOfMonthMillis()
                val end = customEnd?.let { Formatters.endOfDayMillis(it) } ?: nowEnd
                start to end
            }
        }
    }

    fun computeDashboardSummary(state: MainAppState): DashboardSummary {
        val accounts = state.accounts
        val totalCash = accounts.filter { it.type == "CASH" }.sumOf { it.currentBalancePoisha }
        val totalBank = accounts.filter { it.type == "BANK" }.sumOf { it.currentBalancePoisha }
        val totalBkash = accounts.filter { it.type == "BKASH" }.sumOf { it.currentBalancePoisha }
        val totalNagad = accounts.filter { it.type == "NAGAD" }.sumOf { it.currentBalancePoisha }
        val totalOther = accounts.filter { it.type == "ROCKET" || it.type == "OTHER" }.sumOf { it.currentBalancePoisha }

        val totalReceivable = state.people.filter { it.balancePoisha > 0 }.sumOf { it.balancePoisha }
        val totalPayable = state.people.filter { it.balancePoisha < 0 }.sumOf { -it.balancePoisha }
        val totalShopDue = state.shops.filter { it.duePoisha > 0 }.sumOf { it.duePoisha }

        val todayStart = Formatters.startOfTodayMillis()
        val todayEnd = Formatters.endOfTodayMillis()
        val monthStart = Formatters.startOfMonthMillis()

        val todayIncome = state.incomeExpenses
            .filter { it.type == "INCOME" && it.timestamp in todayStart..todayEnd }
            .sumOf { it.amountPoisha }
        val todayExpense = state.incomeExpenses
            .filter { it.type == "EXPENSE" && it.timestamp in todayStart..todayEnd }
            .sumOf { it.amountPoisha }

        val monthlyIncome = state.incomeExpenses
            .filter { it.type == "INCOME" && it.timestamp in monthStart..todayEnd }
            .sumOf { it.amountPoisha }
        val monthlyExpense = state.incomeExpenses
            .filter { it.type == "EXPENSE" && it.timestamp in monthStart..todayEnd }
            .sumOf { it.amountPoisha }

        val (filterStart, filterEnd) = resolveRange(
            state.dashboardFilter,
            state.customStartMillis,
            state.customEndMillis
        )
        val filteredIncome = state.incomeExpenses
            .filter { it.type == "INCOME" && it.timestamp in filterStart..filterEnd }
            .sumOf { it.amountPoisha }
        val filteredExpense = state.incomeExpenses
            .filter { it.type == "EXPENSE" && it.timestamp in filterStart..filterEnd }
            .sumOf { it.amountPoisha }

        val totalAccountAssets = accounts.sumOf { it.currentBalancePoisha }
        val totalAssets = totalAccountAssets + totalReceivable
        val totalLiabilities = totalPayable + totalShopDue

        val slices = listOf("CASH", "BANK", "BKASH", "NAGAD", "ROCKET", "OTHER").mapNotNull { code ->
            val sum = accounts.filter { it.type == code }.sumOf { it.currentBalancePoisha }
            if (sum > 0L) AccountTypeSlice(code, sum) else null
        }

        val bars = buildIncomeExpenseBars(state, filterStart, filterEnd)

        return DashboardSummary(
            totalCashPoisha = totalCash,
            totalBankPoisha = totalBank,
            totalBkashPoisha = totalBkash,
            totalNagadPoisha = totalNagad,
            totalOtherAccountsPoisha = totalOther,
            totalReceivablePoisha = totalReceivable,
            totalPayablePoisha = totalPayable,
            totalShopDuePoisha = totalShopDue,
            todayIncomePoisha = todayIncome,
            todayExpensePoisha = todayExpense,
            monthlyIncomePoisha = monthlyIncome,
            monthlyExpensePoisha = monthlyExpense,
            filteredIncomePoisha = filteredIncome,
            filteredExpensePoisha = filteredExpense,
            totalAssetsPoisha = totalAssets,
            totalLiabilitiesPoisha = totalLiabilities,
            accountSlices = slices,
            incomeExpenseBars = bars
        )
    }

    private fun buildIncomeExpenseBars(
        state: MainAppState,
        startMillis: Long,
        endMillis: Long
    ): List<ChartPeriodBar> {
        val lang = state.settings.language
        val spanDays = ((endMillis - startMillis) / 86_400_000L).coerceAtLeast(1L)
        return if (spanDays <= 14L) {
            // Daily buckets up to 7 recent days inside range
            val days = spanDays.toInt().coerceIn(1, 7)
            val cal = Calendar.getInstance()
            (days - 1 downTo 0).map { offset ->
                cal.timeInMillis = endMillis
                cal.add(Calendar.DAY_OF_YEAR, -offset)
                val dStart = Formatters.startOfDayMillis(cal.timeInMillis)
                val dEnd = Formatters.endOfDayMillis(cal.timeInMillis)
                val inc = state.incomeExpenses
                    .filter { it.type == "INCOME" && it.timestamp in dStart..dEnd }
                    .sumOf { it.amountPoisha }
                val exp = state.incomeExpenses
                    .filter { it.type == "EXPENSE" && it.timestamp in dStart..dEnd }
                    .sumOf { it.amountPoisha }
                val dayNum = cal.get(Calendar.DAY_OF_MONTH).toString()
                ChartPeriodBar(
                    label = Formatters.localizeDigits(dayNum, lang),
                    incomePoisha = inc,
                    expensePoisha = exp
                )
            }
        } else {
            // Last 6 months bars
            val bnMonths = arrayOf("জানু", "ফেব্রু", "মার্চ", "এপ্রি", "মে", "জুন", "জুলা", "আগ", "সেপ্টে", "অক্টো", "নভে", "ডিসে")
            val enMonths = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
            val cal = Calendar.getInstance()
            (5 downTo 0).map { offset ->
                cal.timeInMillis = endMillis
                cal.add(Calendar.MONTH, -offset)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val mStart = Formatters.startOfDayMillis(cal.timeInMillis)
                cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
                val mEnd = Formatters.endOfDayMillis(cal.timeInMillis)
                val inc = state.incomeExpenses
                    .filter { it.type == "INCOME" && it.timestamp in mStart..mEnd }
                    .sumOf { it.amountPoisha }
                val exp = state.incomeExpenses
                    .filter { it.type == "EXPENSE" && it.timestamp in mStart..mEnd }
                    .sumOf { it.amountPoisha }
                val mIdx = cal.get(Calendar.MONTH)
                ChartPeriodBar(
                    label = if (lang == "bn") bnMonths[mIdx] else enMonths[mIdx],
                    incomePoisha = inc,
                    expensePoisha = exp
                )
            }
        }
    }

    fun buildUnifiedLedger(
        state: MainAppState,
        context: Context,
        startMillis: Long? = null,
        endMillis: Long? = null
    ): List<UnifiedLedgerItem> {
        val accountMap = state.accounts.associateBy { it.id }
        val categoryMap = state.categories.associateBy { it.id }
        val personMap = state.people.associateBy { it.id }
        val shopMap = state.shops.associateBy { it.id }

        fun inRange(ts: Long): Boolean {
            if (startMillis != null && ts < startMillis) return false
            if (endMillis != null && ts > endMillis) return false
            return true
        }

        val items = mutableListOf<UnifiedLedgerItem>()

        state.incomeExpenses.filter { inRange(it.timestamp) }.forEach { ie ->
            val cat = categoryMap[ie.categoryId]
            val catLabel = if (cat != null) {
                LocaleHelper.categoryLabel(context, cat.code, cat.customName, cat.isCustom)
            } else {
                ""
            }
            val acc = accountMap[ie.accountId]
            val accName = acc?.let { LocaleHelper.accountDisplayName(context, it.name, it.isDefaultCash) } ?: ""
            val isInc = ie.type == "INCOME"
            items.add(
                UnifiedLedgerItem(
                    uid = "ie_${ie.transactionUid}",
                    kind = if (isInc) LedgerKind.INCOME else LedgerKind.EXPENSE,
                    timestamp = ie.timestamp,
                    title = ie.description.ifBlank { catLabel },
                    subtitle = "$catLabel • $accName",
                    amountPoisha = ie.amountPoisha,
                    isPositiveEffect = isInc,
                    accountName = accName
                )
            )
        }

        state.personTransactions.filter { inRange(it.timestamp) }.forEach { pt ->
            val personName = personMap[pt.personId]?.name ?: ""
            val typeLabel = context.getString(LocaleHelper.personTxTypeLabelRes(pt.type))
            val acc = pt.accountId?.let { accountMap[it] }
            val accName = acc?.let { LocaleHelper.accountDisplayName(context, it.name, it.isDefaultCash) } ?: ""
            val detail = listOfNotNull(typeLabel, accName.ifBlank { null }, pt.description.ifBlank { null }).joinToString(" • ")
            items.add(
                UnifiedLedgerItem(
                    uid = "pt_${pt.transactionUid}",
                    kind = LedgerKind.PEOPLE,
                    timestamp = pt.timestamp,
                    title = personName,
                    subtitle = detail,
                    amountPoisha = pt.amountPoisha,
                    isPositiveEffect = pt.direction == -1,
                    accountName = accName
                )
            )
        }

        state.shopPurchases.filter { inRange(it.purchase.timestamp) }.forEach { sp ->
            val p = sp.purchase
            val shopName = shopMap[p.shopId]?.name ?: ""
            val tag = context.getString(if (p.isReturn) R.string.shop_return_tag else R.string.shop_purchase_tag)
            val acc = p.accountId?.let { accountMap[it] }
            val accName = acc?.let { LocaleHelper.accountDisplayName(context, it.name, it.isDefaultCash) } ?: ""
            items.add(
                UnifiedLedgerItem(
                    uid = "sp_${p.transactionUid}",
                    kind = LedgerKind.SHOP_PURCHASE,
                    timestamp = p.timestamp,
                    title = "$shopName ($tag)",
                    subtitle = "${context.getString(R.string.paid)}: ${
                        Formatters.formatPoisha(p.paidPoisha, state.settings.language)
                    } • ${context.getString(R.string.due)}: ${
                        Formatters.formatPoisha(p.duePoisha, state.settings.language)
                    }",
                    amountPoisha = p.totalPoisha,
                    isPositiveEffect = if (p.isReturn) true else false,
                    accountName = accName
                )
            )
        }

        state.shopPayments.filter { inRange(it.timestamp) }.forEach { pay ->
            val shopName = shopMap[pay.shopId]?.name ?: ""
            val typeLabel = context.getString(LocaleHelper.shopPaymentTypeLabelRes(pay.paymentType))
            val acc = pay.accountId?.let { accountMap[it] }
            val accName = acc?.let { LocaleHelper.accountDisplayName(context, it.name, it.isDefaultCash) } ?: ""
            items.add(
                UnifiedLedgerItem(
                    uid = "spay_${pay.transactionUid}",
                    kind = LedgerKind.SHOP_PAYMENT,
                    timestamp = pay.timestamp,
                    title = shopName,
                    subtitle = listOfNotNull(typeLabel, accName.ifBlank { null }).joinToString(" • "),
                    amountPoisha = pay.amountPoisha + pay.discountPoisha,
                    isPositiveEffect = false,
                    accountName = accName
                )
            )
        }

        state.accountTransactions.filter { inRange(it.timestamp) }.forEach { at ->
            val acc = accountMap[at.accountId]
            val accName = acc?.let { LocaleHelper.accountDisplayName(context, it.name, it.isDefaultCash) } ?: ""
            val relAcc = at.relatedAccountId?.let { accountMap[it] }
            val relName = relAcc?.let { LocaleHelper.accountDisplayName(context, it.name, it.isDefaultCash) } ?: ""
            val typeLabel = context.getString(LocaleHelper.accountTxTypeLabelRes(at.type))
            val title = if (at.type == "TRANSFER" && relName.isNotBlank()) {
                "$accName → $relName"
            } else {
                accName
            }
            val effect = when (at.type) {
                "DEPOSIT", "ADD_MONEY" -> true
                "WITHDRAW", "REMOVE_MONEY" -> false
                else -> null
            }
            items.add(
                UnifiedLedgerItem(
                    uid = "at_${at.transactionUid}",
                    kind = LedgerKind.ACCOUNT_TX,
                    timestamp = at.timestamp,
                    title = title,
                    subtitle = listOfNotNull(typeLabel, at.description.ifBlank { null }).joinToString(" • "),
                    amountPoisha = at.amountPoisha,
                    isPositiveEffect = effect,
                    accountName = accName
                )
            )
        }

        return items.sortedByDescending { it.timestamp }
    }

    fun buildCsvRows(
        state: MainAppState,
        context: Context,
        startMillis: Long? = null,
        endMillis: Long? = null
    ): List<List<String>> {
        val ledger = buildUnifiedLedger(state, context, startMillis, endMillis)
        return ledger.map { item ->
            val kindStr = when (item.kind) {
                LedgerKind.INCOME -> context.getString(R.string.ie_income)
                LedgerKind.EXPENSE -> context.getString(R.string.ie_expense)
                LedgerKind.PEOPLE -> context.getString(R.string.menu_people)
                LedgerKind.SHOP_PURCHASE -> context.getString(R.string.shop_purchase_tag)
                LedgerKind.SHOP_PAYMENT -> context.getString(R.string.shop_make_payment)
                LedgerKind.ACCOUNT_TX -> context.getString(R.string.menu_accounts)
            }
            listOf(
                Formatters.formatCsvDate(item.timestamp),
                kindStr,
                item.title,
                item.subtitle,
                item.accountName,
                Formatters.formatPoishaForInput(item.amountPoisha)
            )
        }
    }

    fun ledgerToPdfRows(items: List<UnifiedLedgerItem>, context: Context, language: String): List<ExportTableRow> {
        return items.map { item ->
            val typeStr = when (item.kind) {
                LedgerKind.INCOME -> context.getString(R.string.ie_income)
                LedgerKind.EXPENSE -> context.getString(R.string.ie_expense)
                LedgerKind.PEOPLE -> context.getString(R.string.menu_people)
                LedgerKind.SHOP_PURCHASE -> context.getString(R.string.shop_purchase_tag)
                LedgerKind.SHOP_PAYMENT -> context.getString(R.string.shop_make_payment)
                LedgerKind.ACCOUNT_TX -> context.getString(R.string.menu_accounts)
            }
            ExportTableRow(
                date = Formatters.formatDateShort(item.timestamp, language),
                details = "${item.title} (${item.subtitle})",
                typeLabel = typeStr,
                amount = Formatters.formatPoisha(item.amountPoisha, language)
            )
        }
    }
}
