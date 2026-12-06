package io.appfactory.meterlens.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.appfactory.meterlens.BuildConfig
import io.appfactory.meterlens.R
import io.appfactory.meterlens.data.preferences.ThemeMode
import io.appfactory.meterlens.platform.AccountState
import io.appfactory.meterlens.platform.AppLocaleManager
import io.appfactory.meterlens.platform.AppTier
import io.appfactory.meterlens.platform.DistributionInfo
import io.appfactory.meterlens.platform.TenantConfig
import io.appfactory.meterlens.ui.components.SwissHairlineCard
import io.appfactory.meterlens.ui.viewmodel.MeterLensUiState

private const val PRIVACY_POLICY_URL =
    "https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#meter-lens"
private const val DELETE_ACCOUNT_PORTAL_URL =
    "https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#meter-lens"

@Composable
fun SettingsScreen(
    state: MeterLensUiState,
    onSetTier: (AppTier) -> Unit,
    onSignIn: (Activity?) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onSyncCloud: () -> Unit,
    onUpdateReminder: (Boolean, Int, Int) -> Unit,
    onSendTestReminder: () -> Unit,
    onImportCsv: (Uri) -> Unit,
    onExportCsv: (Uri) -> Unit,
    onExportJson: (Uri) -> Unit,
    onRestoreJson: (Uri) -> Unit,
    onLoadSampleHome: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onCurrencyChange: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var showPrivacyDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteAccountDialog by rememberSaveable { mutableStateOf(false) }

    val launchers =
        rememberSettingsLaunchers(
            onSendTestReminder = onSendTestReminder,
            onImportCsv = onImportCsv,
            onExportCsv = onExportCsv,
            onExportJson = onExportJson,
            onRestoreJson = onRestoreJson,
        )

    SettingsBodyList(
        state = state,
        activity = activity,
        context = context,
        launchers = launchers,
        onSetTier = onSetTier,
        onSignIn = onSignIn,
        onSignOut = onSignOut,
        onSyncCloud = onSyncCloud,
        onUpdateReminder = onUpdateReminder,
        onSendTestReminder = onSendTestReminder,
        onLoadSampleHome = onLoadSampleHome,
        onThemeChange = onThemeChange,
        onDynamicColorChange = onDynamicColorChange,
        onCurrencyChange = onCurrencyChange,
        onShowMessage = onShowMessage,
        onOpenLanguagePicker = { showLanguageDialog = true },
        onOpenPrivacyDialog = { showPrivacyDialog = true },
        onRequestDeleteAccount = { showDeleteAccountDialog = true },
        modifier = modifier,
    )

    SettingsDialogsHost(
        showLanguageDialog = showLanguageDialog,
        showPrivacyDialog = showPrivacyDialog,
        showDeleteAccountDialog = showDeleteAccountDialog,
        isCloudSyncSupported = state.isCloudSyncSupported,
        onDismissLanguage = { showLanguageDialog = false },
        onDismissPrivacy = { showPrivacyDialog = false },
        onDismissDeleteAccount = { showDeleteAccountDialog = false },
        onConfirmDeleteAccount = {
            showDeleteAccountDialog = false
            onDeleteAccount()
        },
        onOpenWebPolicy = { openExternalUrl(context, PRIVACY_POLICY_URL, onShowMessage) },
        onOpenDeletePortal = { openExternalUrl(context, DELETE_ACCOUNT_PORTAL_URL, onShowMessage) },
    )
}

@Suppress("LongParameterList")
@Composable
private fun SettingsBodyList(
    state: MeterLensUiState,
    activity: Activity?,
    context: Context,
    launchers: SettingsActivityLaunchers,
    onSetTier: (AppTier) -> Unit,
    onSignIn: (Activity?) -> Unit,
    onSignOut: () -> Unit,
    onSyncCloud: () -> Unit,
    onUpdateReminder: (Boolean, Int, Int) -> Unit,
    onSendTestReminder: () -> Unit,
    onLoadSampleHome: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onCurrencyChange: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onOpenPrivacyDialog: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("settings_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (BuildConfig.DEBUG) {
            item { TierSwitcherCard(state = state, onSetTier = onSetTier) }
        }
        item {
            AccountAndTenantCard(
                state = state,
                onSignIn = { onSignIn(activity) },
                onSignOut = onSignOut,
                onSyncCloud = onSyncCloud,
                onRequestDeleteAccount = onRequestDeleteAccount,
            )
        }
        item {
            ReminderSettingsCard(
                state = state,
                onUpdateReminder = onUpdateReminder,
                onTestReminder = { triggerTestReminder(context, launchers, onSendTestReminder) },
            )
        }
        item {
            DataPortabilityCard(
                onImportCsv = { launchers.importCsv.launch(arrayOf("text/*", "application/csv")) },
                onExportCsv = { launchers.exportCsv.launch("meterlens-readings.csv") },
                onExportJson = { launchers.exportJson.launch("meterlens-backup.json") },
                onRestoreJson = { launchers.restoreJson.launch(arrayOf("application/json", "text/*")) },
                onLoadSampleHome = onLoadSampleHome,
            )
        }
        item { LanguageSettingsCard(onOpenLanguagePicker = onOpenLanguagePicker) }
        item {
            AppearanceSettingsCard(
                state = state,
                onThemeChange = onThemeChange,
                onDynamicColorChange = onDynamicColorChange,
                onCurrencyChange = onCurrencyChange,
            )
        }
        item {
            PrivacyPolicyCard(
                isCloudSyncSupported = state.isCloudSyncSupported,
                onOpenPrivacyDialog = onOpenPrivacyDialog,
                onOpenDeletePortal = { openExternalUrl(context, DELETE_ACCOUNT_PORTAL_URL, onShowMessage) },
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun SettingsDialogsHost(
    showLanguageDialog: Boolean,
    showPrivacyDialog: Boolean,
    showDeleteAccountDialog: Boolean,
    isCloudSyncSupported: Boolean,
    onDismissLanguage: () -> Unit,
    onDismissPrivacy: () -> Unit,
    onDismissDeleteAccount: () -> Unit,
    onConfirmDeleteAccount: () -> Unit,
    onOpenWebPolicy: () -> Unit,
    onOpenDeletePortal: () -> Unit,
) {
    if (showLanguageDialog) {
        LanguagePickerDialog(onDismiss = onDismissLanguage)
    }
    if (showPrivacyDialog) {
        PrivacyPolicyDialog(
            isCloudSyncSupported = isCloudSyncSupported,
            onOpenWebPolicy = onOpenWebPolicy,
            onOpenDeletePortal = onOpenDeletePortal,
            onDismiss = onDismissPrivacy,
        )
    }
    if (showDeleteAccountDialog) {
        DeleteAccountConfirmationDialog(
            onConfirmDelete = onConfirmDeleteAccount,
            onOpenDeletePortal = onOpenDeletePortal,
            onDismiss = onDismissDeleteAccount,
        )
    }
}

private fun triggerTestReminder(
    context: Context,
    launchers: SettingsActivityLaunchers,
    onSendTestReminder: () -> Unit,
) {
    val hasPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    if (hasPerm) {
        onSendTestReminder()
    } else {
        launchers.notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

private class SettingsActivityLaunchers(
    val notifPermission: ManagedActivityResultLauncher<String, Boolean>,
    val importCsv: ManagedActivityResultLauncher<Array<String>, Uri?>,
    val exportCsv: ManagedActivityResultLauncher<String, Uri?>,
    val exportJson: ManagedActivityResultLauncher<String, Uri?>,
    val restoreJson: ManagedActivityResultLauncher<Array<String>, Uri?>,
)

@Composable
private fun rememberSettingsLaunchers(
    onSendTestReminder: () -> Unit,
    onImportCsv: (Uri) -> Unit,
    onExportCsv: (Uri) -> Unit,
    onExportJson: (Uri) -> Unit,
    onRestoreJson: (Uri) -> Unit,
): SettingsActivityLaunchers {
    val notif =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) onSendTestReminder()
        }
    val importCsv =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) onImportCsv(uri)
        }
    val exportCsv =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
            if (uri != null) onExportCsv(uri)
        }
    val exportJson =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) onExportJson(uri)
        }
    val restoreJson =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) onRestoreJson(uri)
        }
    return SettingsActivityLaunchers(notif, importCsv, exportCsv, exportJson, restoreJson)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TierSwitcherCard(state: MeterLensUiState, onSetTier: (AppTier) -> Unit) {
    SwissHairlineCard(accentStripeColor = MaterialTheme.colorScheme.primary) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.settings_tier_title), style = MaterialTheme.typography.titleMedium)
            Text(
                text =
                stringResource(
                    R.string.settings_tier_status_format,
                    state.tier.name,
                    state.entitlementSource.name,
                    BuildConfig.BILLING_ENABLED.toString(),
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FilterChip(
                    selected = state.tier == AppTier.FREE,
                    onClick = { onSetTier(AppTier.FREE) },
                    label = { Text(stringResource(R.string.settings_tier_free_chip)) },
                )
                FilterChip(
                    selected = state.tier == AppTier.PRO,
                    onClick = { onSetTier(AppTier.PRO) },
                    label = { Text(stringResource(R.string.settings_tier_pro_chip)) },
                )
            }
        }
    }
}

@Composable
private fun AccountAndTenantCard(
    state: MeterLensUiState,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onSyncCloud: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
) {
    SwissHairlineCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.settings_dist_title), style = MaterialTheme.typography.titleMedium)
            Text(
                text =
                stringResource(
                    R.string.settings_dist_channel_format,
                    DistributionInfo.CHANNEL,
                    TenantConfig.APP_TENANT_ID,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!state.isCloudSyncSupported) {
                Text(
                    text = stringResource(R.string.settings_dist_foss_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                PlayAccountSection(
                    state = state,
                    onSignIn = onSignIn,
                    onSignOut = onSignOut,
                    onSyncCloud = onSyncCloud,
                    onRequestDeleteAccount = onRequestDeleteAccount,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayAccountSection(
    state: MeterLensUiState,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onSyncCloud: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
) {
    when (val acct = state.accountState) {
        is AccountState.SignedOut -> {
            Text(
                text = stringResource(R.string.settings_dist_play_note, TenantConfig.APP_TENANT_ID),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onSignIn) {
                Text(stringResource(R.string.settings_sign_in_google_btn))
            }
        }
        is AccountState.SignedIn -> {
            Text(
                text = stringResource(R.string.settings_account_format, acct.displayName, acct.provider),
                style = MaterialTheme.typography.labelLarge,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Button(onClick = onSyncCloud, enabled = !state.isSyncing) {
                    Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        stringResource(
                            if (state.isSyncing) R.string.settings_syncing_btn else R.string.settings_sync_tenant_btn,
                        ),
                    )
                }
                TextButton(onClick = onSignOut, enabled = !state.isSyncing) {
                    Text(stringResource(R.string.settings_sign_out_btn))
                }
                TextButton(
                    onClick = onRequestDeleteAccount,
                    enabled = !state.isSyncing,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(stringResource(R.string.settings_delete_account_btn))
                }
            }
        }
    }
    if (state.settings.lastCloudSyncSummary.isNotBlank()) {
        Text(
            text = state.settings.lastCloudSyncSummary,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun ReminderSettingsCard(
    state: MeterLensUiState,
    onUpdateReminder: (Boolean, Int, Int) -> Unit,
    onTestReminder: () -> Unit,
) {
    val s = state.settings
    SwissHairlineCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(
                        value = s.reminderEnabled,
                        role = Role.Switch,
                        onValueChange = { onUpdateReminder(it, s.reminderDayOfMonth, s.reminderHour) },
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(stringResource(R.string.settings_reminder_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = stringResource(R.string.settings_reminder_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = s.reminderEnabled, onCheckedChange = null)
            }
            ReminderCycleDayRow(
                reminderDayOfMonth = s.reminderDayOfMonth,
                onStepDay = { delta ->
                    onUpdateReminder(
                        s.reminderEnabled,
                        (s.reminderDayOfMonth + delta).coerceIn(1, 28),
                        s.reminderHour,
                    )
                },
                onTestReminder = onTestReminder,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderCycleDayRow(reminderDayOfMonth: Int, onStepDay: (Int) -> Unit, onTestReminder: () -> Unit) {
    val decreaseCd = stringResource(R.string.settings_decrease_day_cd)
    val increaseCd = stringResource(R.string.settings_increase_day_cd)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_cycle_day_format, reminderDayOfMonth),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.align(Alignment.CenterVertically),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = { onStepDay(-1) },
                modifier =
                Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .semantics { contentDescription = decreaseCd },
            ) {
                Text("-")
            }
            TextButton(
                onClick = { onStepDay(1) },
                modifier =
                Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .semantics { contentDescription = increaseCd },
            ) {
                Text("+")
            }
        }
        OutlinedButton(onClick = onTestReminder) {
            Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.settings_test_alert_btn))
        }
    }
}

@Composable
private fun DataPortabilityCard(
    onImportCsv: () -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onRestoreJson: () -> Unit,
    onLoadSampleHome: () -> Unit,
) {
    SwissHairlineCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.settings_data_title), style = MaterialTheme.typography.titleMedium)
            val btnPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onImportCsv,
                    contentPadding = btnPadding,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.settings_import_csv_btn), textAlign = TextAlign.Center, maxLines = 2)
                }
                OutlinedButton(
                    onClick = onExportCsv,
                    contentPadding = btnPadding,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.settings_export_csv_btn), textAlign = TextAlign.Center, maxLines = 2)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onExportJson,
                    contentPadding = btnPadding,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.settings_backup_json_btn), textAlign = TextAlign.Center, maxLines = 2)
                }
                OutlinedButton(
                    onClick = onRestoreJson,
                    contentPadding = btnPadding,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.settings_restore_json_btn), textAlign = TextAlign.Center, maxLines = 2)
                }
            }
            TextButton(onClick = onLoadSampleHome) {
                Text(stringResource(R.string.settings_load_sample_btn))
            }
        }
    }
}

@Composable
private fun LanguageSettingsCard(onOpenLanguagePicker: () -> Unit) {
    val context = LocalContext.current
    val currentLanguage =
        AppLocaleManager.displayNameForTag(
            AppLocaleManager.getSelectedLocaleTag(context),
            stringResource(R.string.language_system_default),
        )
    SwissHairlineCard {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.settings_language_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = currentLanguage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            OutlinedButton(onClick = onOpenLanguagePicker) {
                Text(stringResource(R.string.settings_language_change))
            }
        }
    }
}

@Composable
private fun LanguagePickerDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val currentTag = AppLocaleManager.getSelectedLocaleTag(context)
    val options =
        listOf(AppLocaleManager.SYSTEM_DEFAULT_TAG to stringResource(R.string.language_system_default)) +
            AppLocaleManager.supportedLocales.map { it.languageTag to it.nativeName }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_language_dialog_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                for ((tag, label) in options) {
                    val selected = currentTag.equals(tag, ignoreCase = true)
                    Row(
                        modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = {
                                    onDismiss()
                                    context.findActivity()?.let { activity ->
                                        AppLocaleManager.setApplicationLocale(activity, tag)
                                    }
                                },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSettingsCard(
    state: MeterLensUiState,
    onThemeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onCurrencyChange: (String) -> Unit,
) {
    SwissHairlineCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.settings_appearance_title), style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.settings.themeMode == mode,
                        onClick = { onThemeChange(mode) },
                        label = { Text(stringResource(mode.labelRes)) },
                    )
                }
            }
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(
                        value = state.settings.dynamicColor,
                        role = Role.Switch,
                        onValueChange = onDynamicColorChange,
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.settings_dynamic_color), style = MaterialTheme.typography.bodyMedium)
                Switch(checked = state.settings.dynamicColor, onCheckedChange = null)
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("USD", "EUR", "GBP", "CAD", "AUD", "CHF", "INR").forEach { code ->
                    FilterChip(
                        selected = state.settings.currencyCode == code,
                        onClick = { onCurrencyChange(code) },
                        label = { Text(code) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrivacyPolicyCard(
    isCloudSyncSupported: Boolean,
    onOpenPrivacyDialog: () -> Unit,
    onOpenDeletePortal: () -> Unit,
) {
    SwissHairlineCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Default.PrivacyTip, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.settings_privacy_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = stringResource(R.string.settings_privacy_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                OutlinedButton(onClick = onOpenPrivacyDialog) {
                    Text(stringResource(R.string.settings_privacy_policy_btn))
                }
                if (isCloudSyncSupported) {
                    TextButton(onClick = onOpenDeletePortal) {
                        Text(stringResource(R.string.settings_delete_portal_btn))
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacyPolicyDialog(
    isCloudSyncSupported: Boolean,
    onOpenWebPolicy: () -> Unit,
    onOpenDeletePortal: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_privacy_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_privacy_dialog_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedButton(onClick = onOpenWebPolicy, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.settings_privacy_open_web_btn))
                }
                if (isCloudSyncSupported) {
                    TextButton(onClick = onOpenDeletePortal, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.settings_delete_portal_btn))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}

@Composable
private fun DeleteAccountConfirmationDialog(
    onConfirmDelete: () -> Unit,
    onOpenDeletePortal: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_delete_account_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_delete_account_dialog_body, TenantConfig.APP_TENANT_ID),
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(onClick = onOpenDeletePortal) {
                    Text(stringResource(R.string.settings_delete_portal_btn))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            ) {
                Text(stringResource(R.string.settings_delete_account_confirm_btn))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

private fun openExternalUrl(context: Context, url: String, onShowMessage: (String) -> Unit) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        onShowMessage(context.getString(R.string.msg_open_link_failed_format, url))
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
