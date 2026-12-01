package io.appfactory.meterlens.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.appfactory.meterlens.BuildConfig
import io.appfactory.meterlens.data.preferences.ThemeMode
import io.appfactory.meterlens.platform.AccountState
import io.appfactory.meterlens.platform.AppTier
import io.appfactory.meterlens.platform.DistributionInfo
import io.appfactory.meterlens.platform.TenantConfig
import io.appfactory.meterlens.ui.components.SwissHairlineCard
import io.appfactory.meterlens.ui.viewmodel.MeterLensUiState

@Composable
fun SettingsScreen(
    state: MeterLensUiState,
    onSetTier: (AppTier) -> Unit,
    onSignIn: (Activity?) -> Unit,
    onSignOut: () -> Unit,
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
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? Activity

    val notifPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) onSendTestReminder()
        }
    val importCsvLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) onImportCsv(uri)
        }
    val exportCsvLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
            if (uri != null) onExportCsv(uri)
        }
    val exportJsonLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) onExportJson(uri)
        }
    val restoreJsonLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) onRestoreJson(uri)
        }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            TierSwitcherCard(state = state, onSetTier = onSetTier)
        }
        item {
            AccountAndTenantCard(
                state = state,
                onSignIn = { onSignIn(activity) },
                onSignOut = onSignOut,
                onSyncCloud = onSyncCloud,
            )
        }
        item {
            ReminderSettingsCard(
                state = state,
                onUpdateReminder = onUpdateReminder,
                onTestReminder = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onSendTestReminder()
                    }
                },
            )
        }
        item {
            DataPortabilityCard(
                onImportCsv = { importCsvLauncher.launch(arrayOf("text/*", "application/csv")) },
                onExportCsv = { exportCsvLauncher.launch("meterlens-readings.csv") },
                onExportJson = { exportJsonLauncher.launch("meterlens-backup.json") },
                onRestoreJson = { restoreJsonLauncher.launch(arrayOf("application/json", "text/*")) },
                onLoadSampleHome = onLoadSampleHome,
            )
        }
        item {
            AppearanceSettingsCard(
                state = state,
                onThemeChange = onThemeChange,
                onDynamicColorChange = onDynamicColorChange,
                onCurrencyChange = onCurrencyChange,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TierSwitcherCard(state: MeterLensUiState, onSetTier: (AppTier) -> Unit) {
    SwissHairlineCard(accentStripeColor = MaterialTheme.colorScheme.primary) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Tier & Billing Architecture", style = MaterialTheme.typography.titleMedium)
            Text(
                text =
                "Active Tier: ${state.tier.name} · Source: ${state.entitlementSource.name} · " +
                    "Live Play Billing: ${BuildConfig.BILLING_ENABLED}",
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
                    label = { Text("Free Core") },
                )
                FilterChip(
                    selected = state.tier == AppTier.PRO,
                    onClick = { onSetTier(AppTier.PRO) },
                    label = { Text("Pro Preview") },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountAndTenantCard(
    state: MeterLensUiState,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onSyncCloud: () -> Unit,
) {
    SwissHairlineCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Distribution & Tenant Isolation", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Channel: ${DistributionInfo.CHANNEL} · Tenant ID: ${TenantConfig.APP_TENANT_ID}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!state.isCloudSyncSupported) {
                Text(
                    text =
                    "100% Open-Source FOSS build: zero GMS, zero Firebase, zero trackers, and zero " +
                        "INTERNET permission. All readings, tariffs, and photo proofs stay strictly on-device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                when (val acct = state.accountState) {
                    is AccountState.SignedOut -> {
                        Text(
                            text =
                            "Optional Google OAuth sync under /tenants/" +
                                "${TenantConfig.APP_TENANT_ID}/users/{uid}/... " +
                                "(never uploads photo proofs or PII).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(onClick = onSignIn) {
                            Text("Sign in with Google (Optional)")
                        }
                    }
                    is AccountState.SignedIn -> {
                        Text(
                            text = "${acct.displayName} (${acct.provider})",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Button(
                                onClick = onSyncCloud,
                                enabled = !state.isSyncing,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudSync,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (state.isSyncing) "Syncing..." else "Sync Tenant Data")
                            }
                            TextButton(onClick = onSignOut) { Text("Sign Out") }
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
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("1st-of-Month Reading Reminder", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "WorkManager notification with Scan OCR & Quick Log actions",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = s.reminderEnabled,
                    onCheckedChange = { onUpdateReminder(it, s.reminderDayOfMonth, s.reminderHour) },
                )
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Cycle Day: ${s.reminderDayOfMonth}",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.align(Alignment.CenterVertically),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = {
                            onUpdateReminder(
                                s.reminderEnabled,
                                (s.reminderDayOfMonth - 1).coerceIn(1, 28),
                                s.reminderHour,
                            )
                        },
                        modifier =
                        Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics { contentDescription = "Decrease reminder cycle day" },
                    ) {
                        Text("-")
                    }
                    TextButton(
                        onClick = {
                            onUpdateReminder(
                                s.reminderEnabled,
                                (s.reminderDayOfMonth + 1).coerceIn(1, 28),
                                s.reminderHour,
                            )
                        },
                        modifier =
                        Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics { contentDescription = "Increase reminder cycle day" },
                    ) {
                        Text("+")
                    }
                }
                OutlinedButton(onClick = onTestReminder) {
                    Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Test Alert")
                }
            }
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
            Text("ECAS CSV & Local Backup", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = onImportCsv, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Import ECAS CSV")
                }
                OutlinedButton(onClick = onExportCsv, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Export CSV")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = onExportJson, modifier = Modifier.weight(1f)) {
                    Text("Backup JSON")
                }
                OutlinedButton(onClick = onRestoreJson, modifier = Modifier.weight(1f)) {
                    Text("Restore JSON")
                }
            }
            TextButton(onClick = onLoadSampleHome) {
                Text("Load / Refresh 4 Sample Home Meters")
            }
        }
    }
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
            Text("Drafting Theme & Currency", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.settings.themeMode == mode,
                        onClick = { onThemeChange(mode) },
                        label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Material You Dynamic Color", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = state.settings.dynamicColor, onCheckedChange = onDynamicColorChange)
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
