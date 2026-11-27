package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.AccountEntity
import com.example.data.local.AccountTransactionEntity
import com.example.ui.components.*
import com.example.ui.state.MainAppState
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.viewmodel.AmarHisabViewModel
import com.example.util.Formatters
import com.example.util.LocaleHelper

@Composable
fun AccountsListScreen(
    state: MainAppState,
    onAccountClick: (Long) -> Unit,
    onSaveAccount: (AccountEntity) -> Unit,
    onSaveAccountTx: (AccountTransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = state.settings.language
    val financeColors = LocalFinanceColors.current

    var showAddAccount by remember { mutableStateOf(false) }
    var opDialogType by remember { mutableStateOf<String?>(null) } // DEPOSIT, WITHDRAW, TRANSFER, ADD_MONEY, REMOVE_MONEY

    val totalBalance = remember(state.accounts) {
        state.accounts.sumOf { it.currentBalancePoisha }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                MetricStatTile(
                    title = stringResource(R.string.dash_total_assets),
                    value = Formatters.formatPoisha(totalBalance, lang),
                    icon = Icons.Outlined.AccountBalanceWallet,
                    accentColor = financeColors.income
                )
            }

            // Account Operations Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val ops = listOf(
                        "TRANSFER" to R.string.acc_op_transfer,
                        "DEPOSIT" to R.string.acc_op_deposit,
                        "WITHDRAW" to R.string.acc_op_withdraw,
                        "ADD_MONEY" to R.string.acc_op_add_money,
                        "REMOVE_MONEY" to R.string.acc_op_remove_money
                    )
                    ops.forEach { (code, res) ->
                        FilledTonalButton(
                            onClick = { opDialogType = code },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("acc_op_${code.lowercase()}")
                        ) {
                            Text(stringResource(res))
                        }
                    }
                }
            }

            items(state.accounts, key = { it.id }) { acc ->
                val displayName = LocaleHelper.accountDisplayName(context, acc.name, acc.isDefaultCash)
                val typeColor = accountTypeColor(acc.type)
                val typeLabel = stringResource(LocaleHelper.accountTypeLabelRes(acc.type))

                FinanceCard(
                    onClick = { onAccountClick(acc.id) },
                    modifier = Modifier.testTag("account_card_${acc.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(typeColor.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (acc.type) {
                                    "CASH" -> Icons.Outlined.Payments
                                    "BANK" -> Icons.Outlined.AccountBalance
                                    "BKASH", "NAGAD", "ROCKET" -> Icons.Outlined.Smartphone
                                    else -> Icons.Outlined.Wallet
                                },
                                contentDescription = null,
                                tint = typeColor
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val sub = listOfNotNull(
                                typeLabel,
                                acc.providerName.ifBlank { null },
                                acc.accountNumber.ifBlank { null }
                            ).joinToString(" • ")
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = Formatters.formatPoisha(acc.currentBalancePoisha, lang),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = typeColor
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showAddAccount = true },
            icon = { Icon(Icons.Outlined.AddCard, contentDescription = null) },
            text = { Text(stringResource(R.string.accounts_add)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_account_fab")
        )
    }

    if (showAddAccount) {
        AccountEditorDialog(
            initial = null,
            language = lang,
            onSave = {
                onSaveAccount(it)
                showAddAccount = false
            },
            onDismiss = { showAddAccount = false }
        )
    }

    opDialogType?.let { opType ->
        AccountOperationDialog(
            operationType = opType,
            accounts = state.accounts,
            language = lang,
            initial = null,
            defaultAccountId = state.accounts.firstOrNull()?.id,
            onSave = {
                onSaveAccountTx(it)
                opDialogType = null
            },
            onDismiss = { opDialogType = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountDetailScreen(
    accountId: Long,
    state: MainAppState,
    viewModel: AmarHisabViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = state.settings.language
    val financeColors = LocalFinanceColors.current

    val account by viewModel.observeAccount(accountId).collectAsStateWithLifecycle(initialValue = null)
    val accountTxs by viewModel.observeAccountTransactions(accountId).collectAsStateWithLifecycle(initialValue = emptyList())

    var showEditAccount by remember { mutableStateOf(false) }
    var showDeleteAccount by remember { mutableStateOf(false) }
    var opDialogType by remember { mutableStateOf<String?>(null) }
    var editingTx by remember { mutableStateOf<AccountTransactionEntity?>(null) }
    var deletingTx by remember { mutableStateOf<AccountTransactionEntity?>(null) }

    val currentAccount = account

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val title = if (currentAccount != null) {
                        LocaleHelper.accountDisplayName(context, currentAccount.name, currentAccount.isDefaultCash)
                    } else stringResource(R.string.accounts_title)
                    Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("account_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (currentAccount != null) {
                        IconButton(onClick = { showEditAccount = true }) {
                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.edit))
                        }
                        if (!currentAccount.isDefaultCash) {
                            IconButton(onClick = { showDeleteAccount = true }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.delete))
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (currentAccount == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateView(message = stringResource(R.string.no_data))
            }
        } else {
            val typeColor = accountTypeColor(currentAccount.type)
            val statementRows = remember(state, accountId, lang) {
                buildAccountStatement(state, accountId, context)
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    FinanceCard(containerColor = typeColor.copy(alpha = 0.08f)) {
                        Text(
                            text = stringResource(R.string.current_balance),
                            style = MaterialTheme.typography.labelLarge,
                            color = typeColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatPoisha(currentAccount.currentBalancePoisha, lang),
                            style = MaterialTheme.typography.headlineMedium,
                            color = typeColor
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${stringResource(R.string.opening_balance)}: ${
                                Formatters.formatPoisha(currentAccount.openingBalancePoisha, lang)
                            }",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "DEPOSIT" to R.string.acc_op_deposit,
                            "WITHDRAW" to R.string.acc_op_withdraw,
                            "TRANSFER" to R.string.acc_op_transfer,
                            "ADD_MONEY" to R.string.acc_op_add_money,
                            "REMOVE_MONEY" to R.string.acc_op_remove_money
                        ).forEach { (code, res) ->
                            FilledTonalButton(
                                onClick = {
                                    editingTx = null
                                    opDialogType = code
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(stringResource(res))
                            }
                        }
                    }
                }

                if (accountTxs.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.history),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    items(accountTxs, key = { "at_${it.id}" }) { tx ->
                        val isIncomingTransfer = tx.type == "TRANSFER" && tx.relatedAccountId == accountId
                        val isPositive = tx.type == "DEPOSIT" || tx.type == "ADD_MONEY" || isIncomingTransfer
                        val accent = when {
                            tx.type == "TRANSFER" -> financeColors.transfer
                            isPositive -> financeColors.income
                            else -> financeColors.expense
                        }
                        val otherId = if (tx.accountId == accountId) tx.relatedAccountId else tx.accountId
                        val otherAcc = otherId?.let { id -> state.accounts.firstOrNull { it.id == id } }
                        val otherName = otherAcc?.let { LocaleHelper.accountDisplayName(context, it.name, it.isDefaultCash) } ?: ""

                        FinanceCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(LocaleHelper.accountTxTypeLabelRes(tx.type)) +
                                            if (otherName.isNotBlank()) " ($otherName)" else "",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = accent
                                    )
                                    Text(
                                        text = listOfNotNull(
                                            Formatters.formatDateReadable(tx.timestamp, lang),
                                            tx.description.ifBlank { null }
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${if (isPositive) "+" else "-"}${Formatters.formatPoisha(tx.amountPoisha, lang)}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = accent
                                    )
                                    Row {
                                        IconButton(
                                            onClick = {
                                                editingTx = tx
                                                opDialogType = tx.type
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.edit), modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = { deletingTx = tx },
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

                item {
                    Text(
                        text = stringResource(R.string.acc_statement),
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                if (statementRows.isEmpty()) {
                    item {
                        FinanceCard { EmptyStateView(message = stringResource(R.string.no_data)) }
                    }
                } else {
                    items(statementRows, key = { it.uid }) { row ->
                        val accent = if (row.isCredit) financeColors.income else financeColors.expense
                        FinanceCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(row.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${Formatters.formatDateReadable(row.timestamp, lang)} • ${row.subtitle}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${if (row.isCredit) "+" else "-"}${Formatters.formatPoisha(row.amountPoisha, lang)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accent
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditAccount && currentAccount != null) {
        AccountEditorDialog(
            initial = currentAccount,
            language = lang,
            onSave = {
                viewModel.saveAccount(it)
                showEditAccount = false
            },
            onDismiss = { showEditAccount = false }
        )
    }

    if (showDeleteAccount && currentAccount != null) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.msg_delete_confirm_title),
            message = stringResource(R.string.msg_delete_account_confirm),
            onConfirm = {
                viewModel.deleteAccount(currentAccount)
                showDeleteAccount = false
                onBack()
            },
            onDismiss = { showDeleteAccount = false }
        )
    }

    opDialogType?.let { opType ->
        if (currentAccount != null) {
            AccountOperationDialog(
                operationType = opType,
                accounts = state.accounts,
                language = lang,
                initial = editingTx,
                defaultAccountId = currentAccount.id,
                onSave = {
                    viewModel.saveAccountTransaction(it)
                    opDialogType = null
                    editingTx = null
                },
                onDismiss = {
                    opDialogType = null
                    editingTx = null
                }
            )
        }
    }

    deletingTx?.let { tx ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.msg_delete_confirm_title),
            message = stringResource(R.string.msg_delete_tx_confirm),
            onConfirm = {
                viewModel.deleteAccountTransaction(tx)
                deletingTx = null
            },
            onDismiss = { deletingTx = null }
        )
    }
}

private data class StatementLine(
    val uid: String,
    val timestamp: Long,
    val title: String,
    val subtitle: String,
    val amountPoisha: Long,
    val isCredit: Boolean
)

private fun buildAccountStatement(
    state: MainAppState,
    accountId: Long,
    context: android.content.Context
): List<StatementLine> {
    val lines = mutableListOf<StatementLine>()
    val catMap = state.categories.associateBy { it.id }
    val personMap = state.people.associateBy { it.id }
    val shopMap = state.shops.associateBy { it.id }
    val accMap = state.accounts.associateBy { it.id }

    state.accountTransactions
        .filter { it.accountId == accountId || it.relatedAccountId == accountId }
        .forEach { at ->
            val isCredit = at.type == "DEPOSIT" || at.type == "ADD_MONEY" ||
                (at.type == "TRANSFER" && at.relatedAccountId == accountId)
            lines.add(
                StatementLine(
                    uid = "at_${at.id}",
                    timestamp = at.timestamp,
                    title = context.getString(LocaleHelper.accountTxTypeLabelRes(at.type)),
                    subtitle = at.description.ifBlank {
                        val otherId = if (at.accountId == accountId) at.relatedAccountId else at.accountId
                        otherId?.let { accMap[it]?.let { a -> LocaleHelper.accountDisplayName(context, a.name, a.isDefaultCash) } } ?: ""
                    },
                    amountPoisha = at.amountPoisha,
                    isCredit = isCredit
                )
            )
        }

    state.incomeExpenses.filter { it.accountId == accountId }.forEach { ie ->
        val cat = catMap[ie.categoryId]
        val catLabel = cat?.let { LocaleHelper.categoryLabel(context, it.code, it.customName, it.isCustom) } ?: ""
        lines.add(
            StatementLine(
                uid = "ie_${ie.id}",
                timestamp = ie.timestamp,
                title = ie.description.ifBlank { catLabel },
                subtitle = catLabel,
                amountPoisha = ie.amountPoisha,
                isCredit = ie.type == "INCOME"
            )
        )
    }

    state.personTransactions.filter { it.accountId == accountId }.forEach { pt ->
        val pName = personMap[pt.personId]?.name ?: ""
        lines.add(
            StatementLine(
                uid = "pt_${pt.id}",
                timestamp = pt.timestamp,
                title = pName,
                subtitle = context.getString(LocaleHelper.personTxTypeLabelRes(pt.type)),
                amountPoisha = pt.amountPoisha,
                isCredit = pt.direction == -1
            )
        )
    }

    state.shopPurchases.filter { it.purchase.accountId == accountId && it.purchase.paidPoisha > 0 }.forEach { sp ->
        val p = sp.purchase
        val sName = shopMap[p.shopId]?.name ?: ""
        lines.add(
            StatementLine(
                uid = "sp_${p.id}",
                timestamp = p.timestamp,
                title = sName,
                subtitle = context.getString(if (p.isReturn) R.string.shop_return_tag else R.string.shop_purchase_tag),
                amountPoisha = p.paidPoisha,
                isCredit = p.isReturn
            )
        )
    }

    state.shopPayments.filter { it.accountId == accountId && it.amountPoisha > 0 }.forEach { pay ->
        val sName = shopMap[pay.shopId]?.name ?: ""
        lines.add(
            StatementLine(
                uid = "spay_${pay.id}",
                timestamp = pay.timestamp,
                title = sName,
                subtitle = context.getString(LocaleHelper.shopPaymentTypeLabelRes(pay.paymentType)),
                amountPoisha = pay.amountPoisha,
                isCredit = false
            )
        )
    }

    return lines.sortedByDescending { it.timestamp }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountEditorDialog(
    initial: AccountEntity?,
    language: String,
    onSave: (AccountEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val accountTypes = listOf("CASH", "BANK", "BKASH", "NAGAD", "ROCKET", "OTHER")

    val initName = if (initial != null && initial.isDefaultCash && initial.name == LocaleHelper.DEFAULT_CASH_SENTINEL) {
        context.getString(R.string.default_cash_account_name)
    } else {
        initial?.name ?: ""
    }

    var name by remember { mutableStateOf(initName) }
    var selectedType by remember { mutableStateOf(initial?.type ?: "BANK") }
    var typeExpanded by remember { mutableStateOf(false) }
    var provider by remember { mutableStateOf(initial?.providerName ?: "") }
    var accountNumber by remember { mutableStateOf(initial?.accountNumber ?: "") }
    var openingText by remember {
        mutableStateOf(
            if (initial != null) Formatters.formatPoishaForInput(initial.openingBalancePoisha) else "0"
        )
    }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) R.string.accounts_add else R.string.accounts_edit)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorRes = null
                    },
                    label = { Text(stringResource(R.string.account_name)) },
                    singleLine = true,
                    isError = errorRes != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_name_input")
                )

                ExposedDropdownMenuBox(
                    expanded = typeExpanded,
                    onExpandedChange = { typeExpanded = !typeExpanded }
                ) {
                    OutlinedTextField(
                        value = stringResource(LocaleHelper.accountTypeLabelRes(selectedType)),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.account_type)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = typeExpanded,
                        onDismissRequest = { typeExpanded = false }
                    ) {
                        accountTypes.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(stringResource(LocaleHelper.accountTypeLabelRes(t))) },
                                onClick = {
                                    selectedType = t
                                    typeExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = provider,
                    onValueChange = { provider = it },
                    label = { Text(stringResource(R.string.account_provider)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = accountNumber,
                    onValueChange = { accountNumber = it },
                    label = { Text(stringResource(R.string.account_number)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                AmountTextField(
                    value = openingText,
                    onValueChange = { openingText = it },
                    label = stringResource(R.string.opening_balance),
                    testTag = "account_opening_input"
                )

                errorRes?.let {
                    Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        errorRes = R.string.err_name_required
                    } else {
                        val opening = Formatters.parseTakaToPoisha(openingText) ?: 0L
                        onSave(
                            (initial ?: AccountEntity(name = trimmed, type = selectedType)).copy(
                                name = trimmed,
                                type = selectedType,
                                providerName = provider.trim(),
                                accountNumber = accountNumber.trim(),
                                openingBalancePoisha = opening
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_account_button")
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun AccountOperationDialog(
    operationType: String,
    accounts: List<AccountEntity>,
    language: String,
    initial: AccountTransactionEntity?,
    defaultAccountId: Long?,
    onSave: (AccountTransactionEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var fromId by remember { mutableStateOf(initial?.accountId ?: defaultAccountId ?: accounts.firstOrNull()?.id) }
    var toId by remember {
        mutableStateOf(
            initial?.relatedAccountId ?: accounts.firstOrNull { it.id != fromId }?.id
        )
    }
    var amountText by remember {
        mutableStateOf(if (initial != null) Formatters.formatPoishaForInput(initial.amountPoisha) else "")
    }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var timestamp by remember { mutableLongStateOf(initial?.timestamp ?: System.currentTimeMillis()) }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    val isTransfer = operationType == "TRANSFER"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(LocaleHelper.accountTxTypeLabelRes(operationType))) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AccountDropdown(
                    label = stringResource(if (isTransfer) R.string.acc_from else R.string.account),
                    accounts = accounts,
                    selectedAccountId = fromId,
                    language = language,
                    onSelect = { fromId = it }
                )

                if (isTransfer) {
                    AccountDropdown(
                        label = stringResource(R.string.acc_to),
                        accounts = accounts,
                        selectedAccountId = toId,
                        language = language,
                        onSelect = { toId = it }
                    )
                    Text(
                        text = stringResource(R.string.acc_transfer_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AmountTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorRes = null
                    },
                    label = stringResource(R.string.amount),
                    isError = errorRes != null,
                    testTag = "account_op_amount_input"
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
                        fromId == null -> errorRes = R.string.err_select_account
                        isTransfer && (toId == null || toId == fromId) -> errorRes = R.string.err_same_account
                        poisha == null || poisha <= 0L -> errorRes = R.string.err_invalid_amount
                        else -> onSave(
                            (initial ?: AccountTransactionEntity(
                                accountId = fromId!!,
                                type = operationType,
                                amountPoisha = poisha
                            )).copy(
                                accountId = fromId!!,
                                relatedAccountId = if (isTransfer) toId else null,
                                type = operationType,
                                amountPoisha = poisha,
                                description = description.trim(),
                                timestamp = timestamp
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_account_op_button")
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
