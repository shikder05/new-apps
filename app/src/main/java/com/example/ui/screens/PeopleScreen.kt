package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.example.data.local.PersonEntity
import com.example.data.local.PersonTransactionEntity
import com.example.ui.components.*
import com.example.ui.state.MainAppState
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.viewmodel.AmarHisabViewModel
import com.example.util.Formatters
import com.example.util.LocaleHelper
import kotlin.math.abs

@Composable
fun PeopleListScreen(
    state: MainAppState,
    onPersonClick: (Long) -> Unit,
    onSavePerson: (PersonEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = state.settings.language
    val financeColors = LocalFinanceColors.current
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") } // ALL, RECEIVABLE, PAYABLE
    var showAddDialog by remember { mutableStateOf(false) }

    val totalReceivable = remember(state.people) {
        state.people.filter { it.balancePoisha > 0 }.sumOf { it.balancePoisha }
    }
    val totalPayable = remember(state.people) {
        state.people.filter { it.balancePoisha < 0 }.sumOf { -it.balancePoisha }
    }

    val filteredPeople = remember(state.people, searchQuery, filterMode) {
        state.people.filter { person ->
            val matchesQuery = searchQuery.isBlank() ||
                person.name.contains(searchQuery, ignoreCase = true) ||
                person.mobile.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (filterMode) {
                "RECEIVABLE" -> person.balancePoisha > 0
                "PAYABLE" -> person.balancePoisha < 0
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatTile(
                        title = stringResource(R.string.people_total_receivable),
                        value = Formatters.formatPoisha(totalReceivable, lang),
                        icon = Icons.Outlined.ArrowDownward,
                        accentColor = financeColors.income,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatTile(
                        title = stringResource(R.string.people_total_payable),
                        value = Formatters.formatPoisha(totalPayable, lang),
                        icon = Icons.Outlined.ArrowUpward,
                        accentColor = financeColors.expense,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.people_search_hint)) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close))
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("people_search_input")
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = filterMode == "ALL",
                        onClick = { filterMode = "ALL" },
                        label = { Text(stringResource(R.string.all)) }
                    )
                    FilterChip(
                        selected = filterMode == "RECEIVABLE",
                        onClick = { filterMode = "RECEIVABLE" },
                        label = { Text(stringResource(R.string.people_will_receive)) }
                    )
                    FilterChip(
                        selected = filterMode == "PAYABLE",
                        onClick = { filterMode = "PAYABLE" },
                        label = { Text(stringResource(R.string.people_i_owe)) }
                    )
                }
            }

            if (filteredPeople.isEmpty()) {
                item {
                    FinanceCard {
                        EmptyStateView(
                            message = stringResource(R.string.no_data),
                            icon = Icons.Outlined.PeopleOutline
                        )
                    }
                }
            } else {
                items(filteredPeople, key = { it.id }) { person ->
                    val statusColor = when {
                        person.balancePoisha > 0 -> financeColors.income
                        person.balancePoisha < 0 -> financeColors.expense
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val statusLabel = when {
                        person.balancePoisha > 0 -> stringResource(R.string.people_will_receive)
                        person.balancePoisha < 0 -> stringResource(R.string.people_i_owe)
                        else -> stringResource(R.string.people_settled)
                    }
                    val txCount = state.personTransactions.count { it.personId == person.id }

                    FinanceCard(
                        onClick = { onPersonClick(person.id) },
                        modifier = Modifier.testTag("person_card_${person.id}")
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
                                    .background(statusColor.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = person.name.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = statusColor
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = person.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val sub = listOfNotNull(
                                    person.mobile.ifBlank { null },
                                    "${stringResource(R.string.people_total_tx)}: ${Formatters.localizeDigits(txCount.toString(), lang)}"
                                ).joinToString(" • ")
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = Formatters.formatPoisha(abs(person.balancePoisha), lang),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = statusColor
                                )
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor
                                )
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showAddDialog = true },
            icon = { Icon(Icons.Outlined.PersonAdd, contentDescription = null) },
            text = { Text(stringResource(R.string.people_add)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_person_fab")
        )
    }

    if (showAddDialog) {
        PersonEditorDialog(
            initial = null,
            onSave = {
                onSavePerson(it)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonDetailScreen(
    personId: Long,
    state: MainAppState,
    viewModel: AmarHisabViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = state.settings.language
    val financeColors = LocalFinanceColors.current
    val person by viewModel.observePerson(personId).collectAsStateWithLifecycle(initialValue = null)
    val transactions by viewModel.observePersonTransactions(personId).collectAsStateWithLifecycle(initialValue = emptyList())

    var showEditPerson by remember { mutableStateOf(false) }
    var showDeletePerson by remember { mutableStateOf(false) }
    var showTxDialog by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<PersonTransactionEntity?>(null) }
    var deletingTx by remember { mutableStateOf<PersonTransactionEntity?>(null) }

    val currentPerson = person

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = currentPerson?.name ?: stringResource(R.string.people_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("person_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (currentPerson != null) {
                        IconButton(onClick = { showEditPerson = true }, modifier = Modifier.testTag("edit_person_button")) {
                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.edit))
                        }
                        IconButton(onClick = { showDeletePerson = true }, modifier = Modifier.testTag("delete_person_button")) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.delete))
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (currentPerson != null) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingTx = null
                        showTxDialog = true
                    },
                    icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.people_new_tx)) },
                    modifier = Modifier.testTag("add_person_tx_fab")
                )
            }
        }
    ) { innerPadding ->
        if (currentPerson == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateView(message = stringResource(R.string.no_data))
            }
        } else {
            val statusColor = when {
                currentPerson.balancePoisha > 0 -> financeColors.income
                currentPerson.balancePoisha < 0 -> financeColors.expense
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            val statusTitle = when {
                currentPerson.balancePoisha > 0 -> stringResource(R.string.people_will_receive)
                currentPerson.balancePoisha < 0 -> stringResource(R.string.people_i_owe)
                else -> stringResource(R.string.people_settled)
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    FinanceCard(containerColor = statusColor.copy(alpha = 0.08f)) {
                        Text(
                            text = statusTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = statusColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatPoisha(abs(currentPerson.balancePoisha), lang),
                            style = MaterialTheme.typography.headlineMedium,
                            color = statusColor
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${stringResource(R.string.people_total_tx)}: ${Formatters.localizeDigits(transactions.size.toString(), lang)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (currentPerson.mobile.isNotBlank()) {
                                Text(
                                    text = currentPerson.mobile,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (currentPerson.address.isNotBlank() || currentPerson.notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = listOfNotNull(
                                    currentPerson.address.ifBlank { null },
                                    currentPerson.notes.ifBlank { null }
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = stringResource(R.string.history),
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                if (transactions.isEmpty()) {
                    item {
                        FinanceCard {
                            EmptyStateView(message = stringResource(R.string.no_data))
                        }
                    }
                } else {
                    items(transactions, key = { it.id }) { tx ->
                        val isOut = tx.direction == 1
                        val accent = if (isOut) financeColors.income else financeColors.expense
                        val typeLabel = stringResource(LocaleHelper.personTxTypeLabelRes(tx.type))
                        val acc = tx.accountId?.let { id -> state.accounts.firstOrNull { it.id == id } }
                        val accName = acc?.let { LocaleHelper.accountDisplayName(context, it.name, it.isDefaultCash) } ?: ""

                        FinanceCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = typeLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = accent
                                    )
                                    val sub = listOfNotNull(
                                        Formatters.formatDateReadable(tx.timestamp, lang),
                                        accName.ifBlank { null },
                                        tx.description.ifBlank { null }
                                    ).joinToString(" • ")
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = Formatters.formatPoisha(tx.amountPoisha, lang),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = accent
                                    )
                                    Row {
                                        IconButton(
                                            onClick = {
                                                editingTx = tx
                                                showTxDialog = true
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.Edit,
                                                contentDescription = stringResource(R.string.edit),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { deletingTx = tx },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = stringResource(R.string.delete),
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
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

    if (showEditPerson && currentPerson != null) {
        PersonEditorDialog(
            initial = currentPerson,
            onSave = {
                viewModel.savePerson(it)
                showEditPerson = false
            },
            onDismiss = { showEditPerson = false }
        )
    }

    if (showDeletePerson && currentPerson != null) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.msg_delete_confirm_title),
            message = stringResource(R.string.msg_delete_person_confirm),
            onConfirm = {
                viewModel.deletePerson(currentPerson)
                showDeletePerson = false
                onBack()
            },
            onDismiss = { showDeletePerson = false }
        )
    }

    if (showTxDialog && currentPerson != null) {
        PersonTransactionDialog(
            person = currentPerson,
            accounts = state.accounts,
            language = lang,
            initial = editingTx,
            onSave = {
                viewModel.savePersonTransaction(it)
                showTxDialog = false
            },
            onDismiss = { showTxDialog = false }
        )
    }

    deletingTx?.let { tx ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.msg_delete_confirm_title),
            message = stringResource(R.string.msg_delete_tx_confirm),
            onConfirm = {
                viewModel.deletePersonTransaction(tx)
                deletingTx = null
            },
            onDismiss = { deletingTx = null }
        )
    }
}

@Composable
private fun PersonEditorDialog(
    initial: PersonEntity?,
    onSave: (PersonEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var mobile by remember { mutableStateOf(initial?.mobile ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (initial == null) R.string.people_add else R.string.people_edit
                )
            )
        },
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
                    label = { Text(stringResource(R.string.name)) },
                    singleLine = true,
                    isError = errorRes != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("person_name_input")
                )
                errorRes?.let {
                    Text(
                        text = stringResource(it),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it },
                    label = { Text(stringResource(R.string.mobile_number)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(stringResource(R.string.address)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.notes)) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        errorRes = R.string.err_name_required
                    } else {
                        onSave(
                            (initial ?: PersonEntity(name = name.trim())).copy(
                                name = name.trim(),
                                mobile = mobile.trim(),
                                address = address.trim(),
                                notes = notes.trim()
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_person_button")
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PersonTransactionDialog(
    person: PersonEntity,
    accounts: List<com.example.data.local.AccountEntity>,
    language: String,
    initial: PersonTransactionEntity?,
    onSave: (PersonTransactionEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val txTypes = listOf(
        "MONEY_GIVEN",
        "MONEY_RECEIVED",
        "LENT_MONEY",
        "BORROWED_MONEY",
        "PARTIAL_PAYMENT",
        "FULL_PAYMENT",
        "ADJUSTMENT"
    )
    var selectedType by remember { mutableStateOf(initial?.type ?: "MONEY_GIVEN") }
    var typeExpanded by remember { mutableStateOf(false) }

    val defaultDirection = when {
        initial != null -> initial.direction
        person.balancePoisha < 0 -> 1 // I owe them -> paying them
        else -> -1 // They owe me -> they paid me
    }
    var direction by remember { mutableIntStateOf(defaultDirection) }
    var amountText by remember {
        mutableStateOf(
            if (initial != null) Formatters.formatPoishaForInput(initial.amountPoisha) else ""
        )
    }
    var selectedAccountId by remember {
        mutableStateOf<Long?>(
            if (initial != null) initial.accountId else accounts.firstOrNull()?.id
        )
    }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var timestamp by remember { mutableLongStateOf(initial?.timestamp ?: System.currentTimeMillis()) }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    fun effectiveDirection(): Int = when (selectedType) {
        "MONEY_GIVEN", "LENT_MONEY" -> 1
        "MONEY_RECEIVED", "BORROWED_MONEY" -> -1
        else -> direction
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (initial == null) R.string.people_new_tx else R.string.people_edit_tx
                )
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = typeExpanded,
                    onExpandedChange = { typeExpanded = !typeExpanded }
                ) {
                    OutlinedTextField(
                        value = stringResource(LocaleHelper.personTxTypeLabelRes(selectedType)),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.people_tx_type)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("person_tx_type_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = typeExpanded,
                        onDismissRequest = { typeExpanded = false }
                    ) {
                        txTypes.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(stringResource(LocaleHelper.personTxTypeLabelRes(t))) },
                                onClick = {
                                    selectedType = t
                                    if (t == "FULL_PAYMENT" && person.balancePoisha != 0L) {
                                        amountText = Formatters.formatPoishaForInput(abs(person.balancePoisha))
                                        direction = if (person.balancePoisha > 0) -1 else 1
                                    }
                                    if (t == "ADJUSTMENT") {
                                        selectedAccountId = null
                                    } else if (selectedAccountId == null) {
                                        selectedAccountId = accounts.firstOrNull()?.id
                                    }
                                    typeExpanded = false
                                }
                            )
                        }
                    }
                }

                if (selectedType in listOf("PARTIAL_PAYMENT", "FULL_PAYMENT", "ADJUSTMENT")) {
                    val opt1Label = if (selectedType == "ADJUSTMENT") {
                        stringResource(R.string.pt_adj_increase)
                    } else {
                        stringResource(R.string.pt_dir_they_paid_me)
                    }
                    val opt2Label = if (selectedType == "ADJUSTMENT") {
                        stringResource(R.string.pt_adj_decrease)
                    } else {
                        stringResource(R.string.pt_dir_i_paid_them)
                    }
                    val opt1Dir = if (selectedType == "ADJUSTMENT") 1 else -1
                    val opt2Dir = if (selectedType == "ADJUSTMENT") -1 else 1

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.pt_direction_label),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = direction == opt1Dir,
                                onClick = { direction = opt1Dir }
                            )
                            Text(opt1Label, style = MaterialTheme.typography.bodySmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = direction == opt2Dir,
                                onClick = { direction = opt2Dir }
                            )
                            Text(opt2Label, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                AmountTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorRes = null
                    },
                    label = stringResource(R.string.amount),
                    isError = errorRes != null,
                    testTag = "person_tx_amount_input"
                )

                AccountDropdown(
                    label = stringResource(R.string.account),
                    accounts = accounts,
                    selectedAccountId = selectedAccountId,
                    language = language,
                    allowNone = true,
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

                errorRes?.let {
                    Text(
                        text = stringResource(it),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val poisha = Formatters.parseTakaToPoisha(amountText)
                    if (poisha == null || poisha <= 0L) {
                        errorRes = R.string.err_invalid_amount
                    } else {
                        val tx = (initial ?: PersonTransactionEntity(
                            personId = person.id,
                            type = selectedType,
                            direction = effectiveDirection(),
                            amountPoisha = poisha
                        )).copy(
                            personId = person.id,
                            type = selectedType,
                            direction = effectiveDirection(),
                            amountPoisha = poisha,
                            accountId = selectedAccountId,
                            description = description.trim(),
                            timestamp = timestamp
                        )
                        onSave(tx)
                    }
                },
                modifier = Modifier.testTag("save_person_tx_button")
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
