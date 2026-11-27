package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AccountEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.IncomeExpenseEntity
import com.example.ui.components.*
import com.example.ui.state.MainAppState
import com.example.ui.theme.LocalFinanceColors
import com.example.util.Formatters
import com.example.util.LocaleHelper

@Composable
fun IncomeExpenseScreen(
    state: MainAppState,
    initialDialogType: String? = null,
    onConsumeInitialDialog: () -> Unit = {},
    onSaveTransaction: (IncomeExpenseEntity) -> Unit,
    onDeleteTransaction: (IncomeExpenseEntity) -> Unit,
    onAddCustomCategory: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = state.settings.language
    val financeColors = LocalFinanceColors.current

    var filterType by remember { mutableStateOf("ALL") } // ALL, INCOME, EXPENSE
    var dialogType by remember { mutableStateOf<String?>(null) }
    var editingItem by remember { mutableStateOf<IncomeExpenseEntity?>(null) }
    var deletingItem by remember { mutableStateOf<IncomeExpenseEntity?>(null) }

    LaunchedEffect(initialDialogType) {
        if (initialDialogType != null) {
            editingItem = null
            dialogType = initialDialogType
            onConsumeInitialDialog()
        }
    }

    val totalIncome = remember(state.incomeExpenses) {
        state.incomeExpenses.filter { it.type == "INCOME" }.sumOf { it.amountPoisha }
    }
    val totalExpense = remember(state.incomeExpenses) {
        state.incomeExpenses.filter { it.type == "EXPENSE" }.sumOf { it.amountPoisha }
    }
    val netSavings = totalIncome - totalExpense

    val filtered = remember(state.incomeExpenses, filterType) {
        when (filterType) {
            "INCOME" -> state.incomeExpenses.filter { it.type == "INCOME" }
            "EXPENSE" -> state.incomeExpenses.filter { it.type == "EXPENSE" }
            else -> state.incomeExpenses
        }
    }

    val categoryMap = remember(state.categories) { state.categories.associateBy { it.id } }
    val accountMap = remember(state.accounts) { state.accounts.associateBy { it.id } }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatTile(
                        title = stringResource(R.string.ie_total_income),
                        value = Formatters.formatPoisha(totalIncome, lang),
                        icon = Icons.Outlined.TrendingUp,
                        accentColor = financeColors.income,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatTile(
                        title = stringResource(R.string.ie_total_expense),
                        value = Formatters.formatPoisha(totalExpense, lang),
                        icon = Icons.Outlined.TrendingDown,
                        accentColor = financeColors.expense,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                MetricStatTile(
                    title = stringResource(R.string.ie_net_balance),
                    value = Formatters.formatPoisha(netSavings, lang),
                    icon = Icons.Outlined.Savings,
                    accentColor = if (netSavings >= 0) financeColors.income else financeColors.expense
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            editingItem = null
                            dialogType = "INCOME"
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = financeColors.income),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_income_button")
                    ) {
                        Text(stringResource(R.string.ie_add_income), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = {
                            editingItem = null
                            dialogType = "EXPENSE"
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = financeColors.expense),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_expense_button")
                    ) {
                        Text(stringResource(R.string.ie_add_expense), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = filterType == "ALL",
                        onClick = { filterType = "ALL" },
                        label = { Text(stringResource(R.string.all)) }
                    )
                    FilterChip(
                        selected = filterType == "INCOME",
                        onClick = { filterType = "INCOME" },
                        label = { Text(stringResource(R.string.ie_income)) }
                    )
                    FilterChip(
                        selected = filterType == "EXPENSE",
                        onClick = { filterType = "EXPENSE" },
                        label = { Text(stringResource(R.string.ie_expense)) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                item {
                    FinanceCard {
                        EmptyStateView(message = stringResource(R.string.no_data))
                    }
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    val isIncome = item.type == "INCOME"
                    val accent = if (isIncome) financeColors.income else financeColors.expense
                    val cat = categoryMap[item.categoryId]
                    val catLabel = cat?.let { LocaleHelper.categoryLabel(context, it.code, it.customName, it.isCustom) } ?: ""
                    val acc = accountMap[item.accountId]
                    val accName = acc?.let { LocaleHelper.accountDisplayName(context, it.name, it.isDefaultCash) } ?: ""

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
                                    imageVector = if (isIncome) Icons.Outlined.ArrowDownward else Icons.Outlined.ArrowUpward,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.description.ifBlank { catLabel },
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$catLabel • $accName • ${Formatters.formatDateReadable(item.timestamp, lang)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.notes.isNotBlank()) {
                                    Text(
                                        text = item.notes,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${if (isIncome) "+" else "-"}${Formatters.formatPoisha(item.amountPoisha, lang)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accent
                                )
                                Row {
                                    IconButton(
                                        onClick = {
                                            editingItem = item
                                            dialogType = item.type
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.edit), modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { deletingItem = item },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    dialogType?.let { type ->
        IncomeExpenseDialog(
            type = type,
            categories = state.categories.filter { it.type == type },
            accounts = state.accounts,
            language = lang,
            initial = editingItem,
            onAddCustomCategory = { name -> onAddCustomCategory(name, type) },
            onSave = {
                onSaveTransaction(it)
                dialogType = null
                editingItem = null
            },
            onDismiss = {
                dialogType = null
                editingItem = null
            }
        )
    }

    deletingItem?.let { item ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.msg_delete_confirm_title),
            message = stringResource(R.string.msg_delete_tx_confirm),
            onConfirm = {
                onDeleteTransaction(item)
                deletingItem = null
            },
            onDismiss = { deletingItem = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IncomeExpenseDialog(
    type: String,
    categories: List<CategoryEntity>,
    accounts: List<AccountEntity>,
    language: String,
    initial: IncomeExpenseEntity?,
    onAddCustomCategory: (String) -> Unit,
    onSave: (IncomeExpenseEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedCategoryId by remember(categories) {
        mutableStateOf(
            initial?.categoryId?.takeIf { id -> categories.any { it.id == id } }
                ?: categories.firstOrNull()?.id
        )
    }
    var catExpanded by remember { mutableStateOf(false) }
    var selectedAccountId by remember {
        mutableStateOf(initial?.accountId ?: accounts.firstOrNull()?.id)
    }
    var amountText by remember {
        mutableStateOf(if (initial != null) Formatters.formatPoishaForInput(initial.amountPoisha) else "")
    }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var timestamp by remember { mutableLongStateOf(initial?.timestamp ?: System.currentTimeMillis()) }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    var showCustomCatDialog by remember { mutableStateOf(false) }
    var customCatName by remember { mutableStateOf("") }

    val selectedCatLabel = categories.firstOrNull { it.id == selectedCategoryId }?.let {
        LocaleHelper.categoryLabel(context, it.code, it.customName, it.isCustom)
    } ?: ""

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    when {
                        initial != null -> R.string.ie_edit_tx
                        type == "INCOME" -> R.string.ie_add_income
                        else -> R.string.ie_add_expense
                    }
                )
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = !catExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedCatLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.ie_category)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("ie_category_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = catExpanded,
                        onDismissRequest = { catExpanded = false }
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(LocaleHelper.categoryLabel(context, cat.code, cat.customName, cat.isCustom)) },
                                onClick = {
                                    selectedCategoryId = cat.id
                                    catExpanded = false
                                }
                            )
                        }
                    }
                }

                TextButton(
                    onClick = { showCustomCatDialog = true },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(stringResource(R.string.ie_add_category))
                }

                AmountTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorRes = null
                    },
                    label = stringResource(R.string.amount),
                    isError = errorRes != null,
                    testTag = "ie_amount_input"
                )

                AccountDropdown(
                    label = stringResource(R.string.account),
                    accounts = accounts,
                    selectedAccountId = selectedAccountId,
                    language = language,
                    onSelect = { selectedAccountId = it }
                )

                DatePickerField(
                    label = stringResource(R.string.date),
                    timestamp = timestamp,
                    language = language,
                    onDateSelected = { timestamp = it }
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.description)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.notes)) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                errorRes?.let {
                    Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val poisha = Formatters.parseTakaToPoisha(amountText)
                    when {
                        selectedCategoryId == null -> errorRes = R.string.err_select_category
                        selectedAccountId == null -> errorRes = R.string.err_select_account
                        poisha == null || poisha <= 0L -> errorRes = R.string.err_invalid_amount
                        else -> onSave(
                            (initial ?: IncomeExpenseEntity(
                                type = type,
                                categoryId = selectedCategoryId!!,
                                accountId = selectedAccountId!!,
                                amountPoisha = poisha
                            )).copy(
                                type = type,
                                categoryId = selectedCategoryId!!,
                                accountId = selectedAccountId!!,
                                amountPoisha = poisha,
                                description = description.trim(),
                                notes = notes.trim(),
                                timestamp = timestamp
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_ie_button")
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )

    if (showCustomCatDialog) {
        AlertDialog(
            onDismissRequest = { showCustomCatDialog = false },
            title = { Text(stringResource(R.string.ie_add_category)) },
            text = {
                OutlinedTextField(
                    value = customCatName,
                    onValueChange = { customCatName = it },
                    label = { Text(stringResource(R.string.ie_category_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (customCatName.trim().isNotEmpty()) {
                        onAddCustomCategory(customCatName.trim())
                        customCatName = ""
                        showCustomCatDialog = false
                    }
                }) {
                    Text(stringResource(R.string.add))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomCatDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
