package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.*
import com.example.data.repository.PurchaseItemDraft
import com.example.ui.components.*
import com.example.ui.state.MainAppState
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.viewmodel.AmarHisabViewModel
import com.example.util.Formatters
import com.example.util.LocaleHelper
import java.util.UUID

@Composable
fun ShopListScreen(
    state: MainAppState,
    onShopClick: (Long) -> Unit,
    onSaveShop: (ShopEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = state.settings.language
    val financeColors = LocalFinanceColors.current
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val totalShopDue = remember(state.shops) {
        state.shops.filter { it.duePoisha > 0 }.sumOf { it.duePoisha }
    }

    val filteredShops = remember(state.shops, searchQuery) {
        state.shops.filter { shop ->
            searchQuery.isBlank() ||
                shop.name.contains(searchQuery, ignoreCase = true) ||
                shop.mobile.contains(searchQuery, ignoreCase = true)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                MetricStatTile(
                    title = stringResource(R.string.shop_total_due),
                    value = Formatters.formatPoisha(totalShopDue, lang),
                    icon = Icons.Outlined.Storefront,
                    accentColor = financeColors.warning
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.shop_search_hint)) },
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
                        .testTag("shop_search_input")
                )
            }

            if (filteredShops.isEmpty()) {
                item {
                    FinanceCard {
                        EmptyStateView(
                            message = stringResource(R.string.no_data),
                            icon = Icons.Outlined.Storefront
                        )
                    }
                }
            } else {
                items(filteredShops, key = { it.id }) { shop ->
                    val billCount = state.shopPurchases.count { it.purchase.shopId == shop.id }
                    val dueColor = if (shop.duePoisha > 0) financeColors.warning else financeColors.income

                    FinanceCard(
                        onClick = { onShopClick(shop.id) },
                        modifier = Modifier.testTag("shop_card_${shop.id}")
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
                                    .background(dueColor.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Storefront,
                                    contentDescription = null,
                                    tint = dueColor
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = shop.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val sub = listOfNotNull(
                                    shop.mobile.ifBlank { null },
                                    "${stringResource(R.string.shop_bill_history)}: ${Formatters.localizeDigits(billCount.toString(), lang)}"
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
                                    text = Formatters.formatPoisha(shop.duePoisha, lang),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = dueColor
                                )
                                Text(
                                    text = stringResource(R.string.due),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = dueColor
                                )
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showAddDialog = true },
            icon = { Icon(Icons.Outlined.AddBusiness, contentDescription = null) },
            text = { Text(stringResource(R.string.shop_add)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_shop_fab")
        )
    }

    if (showAddDialog) {
        ShopEditorDialog(
            initial = null,
            onSave = {
                onSaveShop(it)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopDetailScreen(
    shopId: Long,
    state: MainAppState,
    viewModel: AmarHisabViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = state.settings.language
    val financeColors = LocalFinanceColors.current

    val shop by viewModel.observeShop(shopId).collectAsStateWithLifecycle(initialValue = null)
    val purchases by viewModel.observeShopPurchases(shopId).collectAsStateWithLifecycle(initialValue = emptyList())
    val payments by viewModel.observeShopPayments(shopId).collectAsStateWithLifecycle(initialValue = emptyList())

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Bills, 1 = Payments, 2 = Products
    var showEditShop by remember { mutableStateOf(false) }
    var showDeleteShop by remember { mutableStateOf(false) }

    var purchaseDialogMode by remember { mutableStateOf<Pair<Boolean, ShopPurchaseWithItems?>?>(null) } // (isReturn, existing)
    var showPaymentDialog by remember { mutableStateOf(false) }
    var editingPayment by remember { mutableStateOf<ShopPaymentEntity?>(null) }
    var deletingPurchase by remember { mutableStateOf<ShopPurchaseEntity?>(null) }
    var deletingPayment by remember { mutableStateOf<ShopPaymentEntity?>(null) }

    val currentShop = shop

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = currentShop?.name ?: stringResource(R.string.shop_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("shop_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (currentShop != null) {
                        IconButton(onClick = { showEditShop = true }) {
                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.edit))
                        }
                        IconButton(onClick = { showDeleteShop = true }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.delete))
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (currentShop == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateView(message = stringResource(R.string.no_data))
            }
        } else {
            val dueColor = if (currentShop.duePoisha > 0) financeColors.warning else financeColors.income

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Shop Summary Card
                item {
                    FinanceCard(containerColor = dueColor.copy(alpha = 0.08f)) {
                        Text(
                            text = stringResource(R.string.shop_remaining_due),
                            style = MaterialTheme.typography.labelLarge,
                            color = dueColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatPoisha(currentShop.duePoisha, lang),
                            style = MaterialTheme.typography.headlineMedium,
                            color = dueColor
                        )
                        if (currentShop.mobile.isNotBlank() || currentShop.address.isNotBlank() || currentShop.notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = listOfNotNull(
                                    currentShop.mobile.ifBlank { null },
                                    currentShop.address.ifBlank { null },
                                    currentShop.notes.ifBlank { null }
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Action Row: New Purchase, Product Return, Make Payment
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { purchaseDialogMode = false to null },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("new_shop_purchase_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.shop_new_purchase),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        OutlinedButton(
                            onClick = { purchaseDialogMode = true to null },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("new_shop_return_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.shop_new_return),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                editingPayment = null
                                showPaymentDialog = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("shop_payment_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.shop_make_payment),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                // Tabs
                item {
                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text(stringResource(R.string.shop_bill_history), maxLines = 1) }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text(stringResource(R.string.shop_payment_history), maxLines = 1) }
                        )
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            text = { Text(stringResource(R.string.shop_product_history), maxLines = 1) }
                        )
                    }
                }

                when (selectedTab) {
                    0 -> {
                        if (purchases.isEmpty()) {
                            item {
                                FinanceCard { EmptyStateView(message = stringResource(R.string.no_data)) }
                            }
                        } else {
                            items(purchases, key = { it.purchase.id }) { bill ->
                                val p = bill.purchase
                                val accent = if (p.isReturn) financeColors.income else financeColors.warning
                                FinanceCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${stringResource(if (p.isReturn) R.string.shop_return_tag else R.string.shop_purchase_tag)} • ${
                                                    Formatters.formatDateReadable(p.timestamp, lang)
                                                }",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = accent
                                            )
                                            if (p.description.isNotBlank()) {
                                                Text(
                                                    text = p.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Row {
                                            IconButton(
                                                onClick = { purchaseDialogMode = p.isReturn to bill },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.edit), modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(
                                                onClick = { deletingPurchase = p },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    bill.items.forEach { item ->
                                        val qtyStr = Formatters.formatQuantityMilli(item.quantityMilli, lang)
                                        val unitStr = LocaleHelper.unitLabel(context, item.unit)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 2.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${item.productName} – $qtyStr $unitStr",
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = Formatters.formatPoisha(item.totalPricePoisha, lang),
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                        }
                                    }
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${stringResource(R.string.total)}: ${Formatters.formatPoisha(p.totalPoisha, lang)}",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        Text(
                                            text = "${stringResource(R.string.paid)}: ${Formatters.formatPoisha(p.paidPoisha, lang)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = financeColors.income
                                        )
                                        Text(
                                            text = "${stringResource(R.string.due)}: ${Formatters.formatPoisha(p.duePoisha, lang)}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = accent
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (payments.isEmpty()) {
                            item {
                                FinanceCard { EmptyStateView(message = stringResource(R.string.no_data)) }
                            }
                        } else {
                            items(payments, key = { it.id }) { pay ->
                                val acc = pay.accountId?.let { id -> state.accounts.firstOrNull { it.id == id } }
                                val accName = acc?.let { LocaleHelper.accountDisplayName(context, it.name, it.isDefaultCash) } ?: ""
                                FinanceCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(LocaleHelper.shopPaymentTypeLabelRes(pay.paymentType)),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = financeColors.income
                                            )
                                            Text(
                                                text = listOfNotNull(
                                                    Formatters.formatDateReadable(pay.timestamp, lang),
                                                    accName.ifBlank { null },
                                                    pay.description.ifBlank { null }
                                                ).joinToString(" • "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = Formatters.formatPoisha(pay.amountPoisha + pay.discountPoisha, lang),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = financeColors.income
                                            )
                                            Row {
                                                IconButton(
                                                    onClick = {
                                                        editingPayment = pay
                                                        showPaymentDialog = true
                                                    },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.edit), modifier = Modifier.size(18.dp))
                                                }
                                                IconButton(
                                                    onClick = { deletingPayment = pay },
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

                    else -> {
                        val productItems = purchases.flatMap { bill ->
                            bill.items.map { item -> Triple(bill.purchase, item, bill.purchase.isReturn) }
                        }
                        if (productItems.isEmpty()) {
                            item {
                                FinanceCard { EmptyStateView(message = stringResource(R.string.no_data)) }
                            }
                        } else {
                            items(productItems, key = { "${it.first.id}_${it.second.id}" }) { (purchase, item, isReturn) ->
                                val qtyStr = Formatters.formatQuantityMilli(item.quantityMilli, lang)
                                val unitStr = LocaleHelper.unitLabel(context, item.unit)
                                FinanceCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.productName,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                text = "$qtyStr $unitStr × ${Formatters.formatPoisha(item.unitPricePoisha, lang)} • ${
                                                    Formatters.formatDateShort(purchase.timestamp, lang)
                                                }",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = Formatters.formatPoisha(item.totalPricePoisha, lang),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isReturn) financeColors.income else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (isReturn) {
                                                Text(
                                                    text = stringResource(R.string.shop_return_tag),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = financeColors.income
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
    }

    if (showEditShop && currentShop != null) {
        ShopEditorDialog(
            initial = currentShop,
            onSave = {
                viewModel.saveShop(it)
                showEditShop = false
            },
            onDismiss = { showEditShop = false }
        )
    }

    if (showDeleteShop && currentShop != null) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.msg_delete_confirm_title),
            message = stringResource(R.string.msg_delete_shop_confirm),
            onConfirm = {
                viewModel.deleteShop(currentShop)
                showDeleteShop = false
                onBack()
            },
            onDismiss = { showDeleteShop = false }
        )
    }

    purchaseDialogMode?.let { (isReturn, existing) ->
        if (currentShop != null) {
            ShopPurchaseDialog(
                shop = currentShop,
                accounts = state.accounts,
                language = lang,
                isReturn = isReturn,
                existing = existing,
                onSave = { items, discount, paid, accId, desc, ts ->
                    viewModel.saveShopPurchase(
                        purchaseId = existing?.purchase?.id ?: 0L,
                        shopId = currentShop.id,
                        items = items,
                        discountPoisha = discount,
                        paidPoisha = paid,
                        accountId = accId,
                        isReturn = isReturn,
                        description = desc,
                        timestamp = ts
                    )
                    purchaseDialogMode = null
                },
                onDismiss = { purchaseDialogMode = null }
            )
        }
    }

    if (showPaymentDialog && currentShop != null) {
        ShopPaymentDialog(
            shop = currentShop,
            accounts = state.accounts,
            language = lang,
            initial = editingPayment,
            onSave = {
                viewModel.saveShopPayment(it)
                showPaymentDialog = false
            },
            onDismiss = { showPaymentDialog = false }
        )
    }

    deletingPurchase?.let { p ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.msg_delete_confirm_title),
            message = stringResource(R.string.msg_delete_tx_confirm),
            onConfirm = {
                viewModel.deleteShopPurchase(p)
                deletingPurchase = null
            },
            onDismiss = { deletingPurchase = null }
        )
    }

    deletingPayment?.let { pay ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.msg_delete_confirm_title),
            message = stringResource(R.string.msg_delete_tx_confirm),
            onConfirm = {
                viewModel.deleteShopPayment(pay)
                deletingPayment = null
            },
            onDismiss = { deletingPayment = null }
        )
    }
}

@Composable
private fun ShopEditorDialog(
    initial: ShopEntity?,
    onSave: (ShopEntity) -> Unit,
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
            Text(stringResource(if (initial == null) R.string.shop_add else R.string.shop_edit))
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
                    label = { Text(stringResource(R.string.shop_name)) },
                    singleLine = true,
                    isError = errorRes != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_name_input")
                )
                errorRes?.let {
                    Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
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
                            (initial ?: ShopEntity(name = name.trim())).copy(
                                name = name.trim(),
                                mobile = mobile.trim(),
                                address = address.trim(),
                                notes = notes.trim()
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_shop_button")
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

private data class EditableProductRow(
    val key: String = UUID.randomUUID().toString(),
    val name: String = "",
    val quantity: String = "1",
    val unit: String = "KG",
    val unitPrice: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShopPurchaseDialog(
    shop: ShopEntity,
    accounts: List<AccountEntity>,
    language: String,
    isReturn: Boolean,
    existing: ShopPurchaseWithItems?,
    onSave: (List<PurchaseItemDraft>, Long, Long, Long?, String, Long) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val units = listOf("KG", "LITER", "PCS", "PACKET", "GRAM", "DOZEN")

    val rows = remember {
        mutableStateListOf<EditableProductRow>().apply {
            if (existing != null && existing.items.isNotEmpty()) {
                addAll(
                    existing.items.map {
                        EditableProductRow(
                            name = it.productName,
                            quantity = Formatters.formatQuantityForInput(it.quantityMilli),
                            unit = it.unit,
                            unitPrice = Formatters.formatPoishaForInput(it.unitPricePoisha)
                        )
                    }
                )
            } else {
                add(EditableProductRow())
            }
        }
    }

    var discountText by remember {
        mutableStateOf(
            if (existing != null && existing.purchase.discountPoisha > 0) {
                Formatters.formatPoishaForInput(existing.purchase.discountPoisha)
            } else ""
        )
    }
    var paidText by remember {
        mutableStateOf(
            if (existing != null && existing.purchase.paidPoisha > 0) {
                Formatters.formatPoishaForInput(existing.purchase.paidPoisha)
            } else ""
        )
    }
    var selectedAccountId by remember {
        mutableStateOf<Long?>(existing?.purchase?.accountId ?: accounts.firstOrNull()?.id)
    }
    var description by remember { mutableStateOf(existing?.purchase?.description ?: "") }
    var timestamp by remember { mutableLongStateOf(existing?.purchase?.timestamp ?: System.currentTimeMillis()) }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    val parsedDrafts = rows.mapNotNull { row ->
        val qty = Formatters.parseQuantityToMilli(row.quantity)
        val price = Formatters.parseTakaToPoisha(row.unitPrice)
        if (row.name.trim().isNotEmpty() && qty != null && qty > 0L && price != null && price >= 0L) {
            PurchaseItemDraft(row.name.trim(), qty, row.unit, price)
        } else null
    }
    val subtotal = parsedDrafts.sumOf { it.totalPricePoisha }
    val discountPoisha = Formatters.parseTakaToPoisha(discountText) ?: 0L
    val netTotal = (subtotal - discountPoisha).coerceAtLeast(0L)
    val paidPoisha = Formatters.parseTakaToPoisha(paidText) ?: 0L
    val remainingDue = (netTotal - paidPoisha).coerceAtLeast(0L)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "${shop.name} • ${
                    stringResource(if (isReturn) R.string.shop_new_return else R.string.shop_new_purchase)
                }"
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DatePickerField(
                    label = stringResource(R.string.date),
                    timestamp = timestamp,
                    language = language,
                    onDateSelected = { timestamp = it }
                )

                rows.forEachIndexed { idx, row ->
                    var unitExpanded by remember(row.key) { mutableStateOf(false) }
                    FinanceCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${Formatters.localizeDigits((idx + 1).toString(), language)}",
                                style = MaterialTheme.typography.labelMedium
                            )
                            if (rows.size > 1) {
                                IconButton(
                                    onClick = { rows.removeAt(idx) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.delete), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        OutlinedTextField(
                            value = row.name,
                            onValueChange = {
                                rows[idx] = row.copy(name = it)
                                errorRes = null
                            },
                            label = { Text(stringResource(R.string.shop_product_name)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("product_name_$idx")
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = row.quantity,
                                onValueChange = {
                                    rows[idx] = row.copy(quantity = it)
                                    errorRes = null
                                },
                                label = { Text(stringResource(R.string.shop_quantity)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("product_qty_$idx")
                            )
                            ExposedDropdownMenuBox(
                                expanded = unitExpanded,
                                onExpandedChange = { unitExpanded = !unitExpanded },
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = LocaleHelper.unitLabel(context, row.unit),
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(stringResource(R.string.shop_unit)) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitExpanded) },
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth()
                                )
                                ExposedDropdownMenu(
                                    expanded = unitExpanded,
                                    onDismissRequest = { unitExpanded = false }
                                ) {
                                    units.forEach { u ->
                                        DropdownMenuItem(
                                            text = { Text(LocaleHelper.unitLabel(context, u)) },
                                            onClick = {
                                                rows[idx] = row.copy(unit = u)
                                                unitExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = row.unitPrice,
                            onValueChange = {
                                rows[idx] = row.copy(unitPrice = it)
                                errorRes = null
                            },
                            label = { Text(stringResource(R.string.shop_unit_price)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("product_price_$idx")
                        )
                    }
                }

                OutlinedButton(
                    onClick = { rows.add(EditableProductRow()) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_product_row_button")
                ) {
                    Text(stringResource(R.string.shop_add_item))
                }

                if (!isReturn) {
                    AmountTextField(
                        value = discountText,
                        onValueChange = { discountText = it },
                        label = stringResource(R.string.shop_discount),
                        testTag = "purchase_discount_input"
                    )
                }

                AmountTextField(
                    value = paidText,
                    onValueChange = {
                        paidText = it
                        errorRes = null
                    },
                    label = stringResource(if (isReturn) R.string.shop_amount_refunded else R.string.shop_amount_paid),
                    testTag = "purchase_paid_input"
                )

                if (paidPoisha > 0L) {
                    AccountDropdown(
                        label = stringResource(R.string.account),
                        accounts = accounts,
                        selectedAccountId = selectedAccountId,
                        language = language,
                        onSelect = { selectedAccountId = it }
                    )
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.description)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                FinanceCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.shop_subtotal), style = MaterialTheme.typography.bodySmall)
                        Text(Formatters.formatPoisha(subtotal, lang = language), style = MaterialTheme.typography.bodySmall)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.shop_net_total), style = MaterialTheme.typography.titleSmall)
                        Text(Formatters.formatPoisha(netTotal, lang = language), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.shop_remaining_due), style = MaterialTheme.typography.bodySmall)
                        Text(Formatters.formatPoisha(remainingDue, lang = language), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                    }
                }

                errorRes?.let {
                    Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val allValid = rows.all { r ->
                        val q = Formatters.parseQuantityToMilli(r.quantity)
                        val p = Formatters.parseTakaToPoisha(r.unitPrice)
                        r.name.trim().isNotEmpty() && q != null && q > 0L && p != null && p >= 0L
                    }
                    when {
                        rows.isEmpty() -> errorRes = R.string.err_add_one_product
                        !allValid -> errorRes = R.string.err_invalid_product
                        paidPoisha > netTotal -> errorRes = R.string.err_paid_exceeds_total
                        paidPoisha > 0L && selectedAccountId == null -> errorRes = R.string.err_select_account
                        else -> onSave(
                            parsedDrafts,
                            if (isReturn) 0L else discountPoisha,
                            paidPoisha,
                            selectedAccountId,
                            description.trim(),
                            timestamp
                        )
                    }
                },
                modifier = Modifier.testTag("save_shop_purchase_button")
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShopPaymentDialog(
    shop: ShopEntity,
    accounts: List<AccountEntity>,
    language: String,
    initial: ShopPaymentEntity?,
    onSave: (ShopPaymentEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val types = listOf("PARTIAL_PAYMENT", "FULL_PAYMENT", "DISCOUNT", "RETURN_ADJUSTMENT")
    var selectedType by remember { mutableStateOf(initial?.paymentType ?: "PARTIAL_PAYMENT") }
    var typeExpanded by remember { mutableStateOf(false) }

    var amountText by remember {
        mutableStateOf(
            if (initial != null) Formatters.formatPoishaForInput(initial.amountPoisha)
            else if (shop.duePoisha > 0) Formatters.formatPoishaForInput(shop.duePoisha) else ""
        )
    }
    var discountText by remember {
        mutableStateOf(
            if (initial != null && initial.discountPoisha > 0) Formatters.formatPoishaForInput(initial.discountPoisha) else ""
        )
    }
    var selectedAccountId by remember {
        mutableStateOf<Long?>(initial?.accountId ?: accounts.firstOrNull()?.id)
    }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var timestamp by remember { mutableLongStateOf(initial?.timestamp ?: System.currentTimeMillis()) }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    val needsAccount = selectedType == "PARTIAL_PAYMENT" || selectedType == "FULL_PAYMENT"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${shop.name} • ${stringResource(R.string.shop_make_payment)}") },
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
                        value = stringResource(LocaleHelper.shopPaymentTypeLabelRes(selectedType)),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.shop_payment_type)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = typeExpanded,
                        onDismissRequest = { typeExpanded = false }
                    ) {
                        types.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(stringResource(LocaleHelper.shopPaymentTypeLabelRes(t))) },
                                onClick = {
                                    selectedType = t
                                    if (t == "FULL_PAYMENT" && shop.duePoisha > 0) {
                                        amountText = Formatters.formatPoishaForInput(shop.duePoisha)
                                    }
                                    typeExpanded = false
                                }
                            )
                        }
                    }
                }

                if (selectedType != "DISCOUNT") {
                    AmountTextField(
                        value = amountText,
                        onValueChange = {
                            amountText = it
                            errorRes = null
                        },
                        label = stringResource(R.string.amount),
                        testTag = "shop_payment_amount_input"
                    )
                }

                if (selectedType == "DISCOUNT" || selectedType == "FULL_PAYMENT" || selectedType == "PARTIAL_PAYMENT") {
                    AmountTextField(
                        value = discountText,
                        onValueChange = {
                            discountText = it
                            errorRes = null
                        },
                        label = stringResource(R.string.shop_discount),
                        testTag = "shop_payment_discount_input"
                    )
                }

                if (needsAccount) {
                    AccountDropdown(
                        label = stringResource(R.string.account),
                        accounts = accounts,
                        selectedAccountId = selectedAccountId,
                        language = language,
                        onSelect = { selectedAccountId = it }
                    )
                }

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
                    val amt = if (selectedType == "DISCOUNT") 0L else (Formatters.parseTakaToPoisha(amountText) ?: 0L)
                    val disc = Formatters.parseTakaToPoisha(discountText) ?: 0L
                    when {
                        amt + disc <= 0L -> errorRes = R.string.err_invalid_amount
                        needsAccount && amt > 0L && selectedAccountId == null -> errorRes = R.string.err_select_account
                        else -> onSave(
                            (initial ?: ShopPaymentEntity(
                                shopId = shop.id,
                                paymentType = selectedType,
                                amountPoisha = amt
                            )).copy(
                                shopId = shop.id,
                                paymentType = selectedType,
                                amountPoisha = amt,
                                discountPoisha = disc,
                                accountId = if (needsAccount && amt > 0L) selectedAccountId else null,
                                description = description.trim(),
                                timestamp = timestamp
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_shop_payment_button")
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

private fun Formatters.formatPoisha(poisha: Long, lang: String): String {
    return formatPoisha(poisha, lang, showSymbol = true, showPlus = false)
}
