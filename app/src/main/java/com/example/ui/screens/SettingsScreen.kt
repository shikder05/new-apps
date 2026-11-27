package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.export.ExportManager
import com.example.data.repository.BackupPayload
import com.example.ui.components.FinanceCard
import com.example.ui.state.MainAppState
import com.example.ui.viewmodel.AmarHisabViewModel
import com.example.util.AnalyticsHelper
import com.example.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    state: MainAppState,
    viewModel: AmarHisabViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = state.settings
    val lang = settings.language

    var showSetPinDialog by remember { mutableStateOf(false) }
    var showVerifyToDisablePin by remember { mutableStateOf(false) }
    var pendingRestorePayload by remember { mutableStateOf<BackupPayload?>(null) }

    // SAF Launchers
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        val snapshot = viewModel.createBackupSnapshot()
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            ExportManager.writeBackupJson(out, snapshot)
                        }
                        true
                    } catch (_: Exception) {
                        false
                    }
                }
                if (ok) viewModel.emitSuccess(R.string.backup_saved)
                else viewModel.emitError(R.string.export_failed)
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val parsed = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            ExportManager.parseBackupJson(input)
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
                if (parsed != null) {
                    pendingRestorePayload = parsed
                } else {
                    viewModel.emitError(R.string.restore_invalid)
                }
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        val headers = listOf(
                            context.getString(R.string.pdf_col_date),
                            context.getString(R.string.pdf_col_type),
                            context.getString(R.string.pdf_col_title),
                            context.getString(R.string.description),
                            context.getString(R.string.account),
                            context.getString(R.string.pdf_col_amount)
                        )
                        val rows = AnalyticsHelper.buildCsvRows(state, context)
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            ExportManager.writeCsv(out, headers, rows)
                        }
                        true
                    } catch (_: Exception) {
                        false
                    }
                }
                if (ok) viewModel.emitSuccess(R.string.csv_exported)
                else viewModel.emitError(R.string.export_failed)
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Language Section
        item {
            FinanceCard {
                SectionHeader(Icons.Outlined.Translate, stringResource(R.string.sec_language))
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val isBn = lang == "bn"
                    FilterChip(
                        selected = isBn,
                        onClick = { viewModel.selectLanguage("bn") },
                        label = { Text(stringResource(R.string.lang_bengali)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_lang_bn")
                    )
                    FilterChip(
                        selected = !isBn,
                        onClick = { viewModel.selectLanguage("en") },
                        label = { Text(stringResource(R.string.lang_english)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_lang_en")
                    )
                }
            }
        }

        // 2. Appearance Section
        item {
            FinanceCard {
                SectionHeader(Icons.Outlined.Palette, stringResource(R.string.sec_appearance))
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "SYSTEM" to R.string.theme_system,
                        "LIGHT" to R.string.theme_light,
                        "DARK" to R.string.theme_dark
                    ).forEach { (code, res) ->
                        FilterChip(
                            selected = settings.darkMode == code,
                            onClick = { viewModel.updateDarkMode(code) },
                            label = { Text(stringResource(res), maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 3. Security Section
        item {
            FinanceCard {
                SectionHeader(Icons.Outlined.Security, stringResource(R.string.sec_security))
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.pin_lock), style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(R.string.pin_lock_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.pinEnabled,
                        onCheckedChange = { wantEnable ->
                            if (wantEnable) {
                                showSetPinDialog = true
                            } else {
                                showVerifyToDisablePin = true
                            }
                        },
                        modifier = Modifier.testTag("pin_lock_switch")
                    )
                }

                if (settings.pinEnabled) {
                    TextButton(
                        onClick = { showSetPinDialog = true },
                        modifier = Modifier.testTag("change_pin_button")
                    ) {
                        Text(stringResource(R.string.change_pin))
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.biometric_lock), style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(R.string.biometric_lock_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.biometricEnabled,
                        onCheckedChange = { enable ->
                            if (!enable) {
                                viewModel.setBiometricEnabled(false)
                            } else {
                                val canAuth = BiometricManager.from(context).canAuthenticate(
                                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                                        BiometricManager.Authenticators.BIOMETRIC_WEAK
                                )
                                if (canAuth == BiometricManager.BIOMETRIC_SUCCESS) {
                                    viewModel.setBiometricEnabled(true)
                                } else {
                                    viewModel.emitError(R.string.biometric_unavailable)
                                }
                            }
                        },
                        modifier = Modifier.testTag("biometric_lock_switch")
                    )
                }
            }
        }

        // 4. Backup & Restore Section
        item {
            FinanceCard {
                SectionHeader(Icons.Outlined.Backup, stringResource(R.string.sec_backup_restore))
                Spacer(modifier = Modifier.height(8.dp))

                SettingsActionRow(
                    icon = Icons.Outlined.CloudDownload,
                    title = stringResource(R.string.backup_json),
                    subtitle = stringResource(R.string.backup_json_sub),
                    testTag = "export_json_backup_row",
                    onClick = {
                        exportJsonLauncher.launch("amar_hisab_backup_${System.currentTimeMillis()}.json")
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                SettingsActionRow(
                    icon = Icons.Outlined.Restore,
                    title = stringResource(R.string.restore_json),
                    subtitle = stringResource(R.string.restore_json_sub),
                    testTag = "import_json_backup_row",
                    onClick = {
                        importJsonLauncher.launch(arrayOf("application/json", "*/*"))
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                SettingsActionRow(
                    icon = Icons.Outlined.TableChart,
                    title = stringResource(R.string.export_all_csv),
                    subtitle = stringResource(R.string.export_all_csv_sub),
                    testTag = "export_all_csv_row",
                    onClick = {
                        exportCsvLauncher.launch("amar_hisab_ledger_${System.currentTimeMillis()}.csv")
                    }
                )
            }
        }

        // 5. Offline Privacy Card
        item {
            FinanceCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)) {
                SectionHeader(Icons.Outlined.VerifiedUser, stringResource(R.string.sec_about))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.about_offline_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }

    if (showSetPinDialog) {
        SetPinDialog(
            onConfirm = { newPin ->
                viewModel.setAppPin(newPin)
                showSetPinDialog = false
            },
            onDismiss = { showSetPinDialog = false }
        )
    }

    if (showVerifyToDisablePin) {
        VerifyPinDialog(
            onVerify = { pin -> viewModel.unlockWithPin(pin) },
            onSuccess = {
                viewModel.disableAppPin()
                showVerifyToDisablePin = false
            },
            onDismiss = { showVerifyToDisablePin = false }
        )
    }

    pendingRestorePayload?.let { payload ->
        AlertDialog(
            onDismissRequest = { pendingRestorePayload = null },
            icon = { Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(stringResource(R.string.restore_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.restore_confirm_message,
                        payload.people.size,
                        payload.shops.size,
                        payload.accounts.size,
                        payload.totalTransactionsCount
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.restoreBackup(payload)
                        pendingRestorePayload = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_restore_button")
                ) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestorePayload = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .minimumInteractiveComponentSize()
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SetPinDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.set_pin_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        val clean = Formatters.toAsciiDigits(it).filter { ch -> ch.isDigit() }.take(4)
                        pin = clean
                        errorRes = null
                    },
                    label = { Text(stringResource(R.string.new_pin_label)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = {
                        val clean = Formatters.toAsciiDigits(it).filter { ch -> ch.isDigit() }.take(4)
                        confirmPin = clean
                        errorRes = null
                    },
                    label = { Text(stringResource(R.string.confirm_pin_label)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                errorRes?.let {
                    Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                when {
                    pin.length != 4 -> errorRes = R.string.err_pin_length
                    pin != confirmPin -> errorRes = R.string.err_pin_confirm_mismatch
                    else -> onConfirm(pin)
                }
            }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun VerifyPinDialog(
    onVerify: (String) -> Boolean,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.enter_pin_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = Formatters.toAsciiDigits(it).filter { ch -> ch.isDigit() }.take(4)
                        showError = false
                    },
                    label = { Text(stringResource(R.string.current_pin_label)) },
                    singleLine = true,
                    isError = showError,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                if (showError) {
                    Text(
                        stringResource(R.string.err_pin_mismatch),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (onVerify(pin)) onSuccess() else showError = true
            }) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
