package io.appfactory.meterlens.ui.viewmodel

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.meterlens.AppContainer
import io.appfactory.meterlens.BuildConfig
import io.appfactory.meterlens.data.preferences.MeterLensSettings
import io.appfactory.meterlens.data.preferences.ThemeMode
import io.appfactory.meterlens.domain.engine.ConsumptionAnalyticsEngine
import io.appfactory.meterlens.domain.model.AnomalySeverity
import io.appfactory.meterlens.domain.model.CaptureMethod
import io.appfactory.meterlens.domain.model.MeterAnalyticsSnapshot
import io.appfactory.meterlens.domain.model.MeterReading
import io.appfactory.meterlens.domain.model.UtilityMeter
import io.appfactory.meterlens.domain.model.UtilityTariff
import io.appfactory.meterlens.domain.model.UtilityType
import io.appfactory.meterlens.platform.AccountState
import io.appfactory.meterlens.platform.AppTier
import io.appfactory.meterlens.platform.EntitlementSource
import io.appfactory.meterlens.platform.MonthlyReminderWorker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

data class ProFeaturePrompt(val title: String, val summary: String)

data class MeterLensUiState(
    val isLoading: Boolean = true,
    val isEntitlementLoaded: Boolean = false,
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val accountState: AccountState = AccountState.SignedOut,
    val isCloudSyncSupported: Boolean = false,
    val isFirebaseConfigured: Boolean = false,
    val settings: MeterLensSettings = MeterLensSettings(),
    val meters: List<UtilityMeter> = emptyList(),
    val snapshots: List<MeterAnalyticsSnapshot> = emptyList(),
    val tariffs: List<UtilityTariff> = emptyList(),
    val readingsByMeter: Map<String, List<MeterReading>> = emptyMap(),
    val totalMonthlyEstimateCents: Long = 0L,
    val alertCount: Int = 0,
    val selectedUtilityFilter: UtilityType? = null,
    val proGatePrompt: ProFeaturePrompt? = null,
    val statusMessage: String? = null,
    val isSyncing: Boolean = false,
    val pendingSharedImageUri: Uri? = null,
)

private data class LocalUiOverlays(
    val selectedUtilityFilter: UtilityType? = null,
    val proGatePrompt: ProFeaturePrompt? = null,
    val statusMessage: String? = null,
    val isSyncing: Boolean = false,
    val pendingSharedImageUri: Uri? = null,
)

@Suppress("TooManyFunctions")
class MeterLensViewModel(private val appContext: Context, private val container: AppContainer) : ViewModel() {
    private val overlays = MutableStateFlow(LocalUiOverlays())

    private val coreDataFlow =
        combine(
            container.repository.metersFlow,
            container.repository.readingsFlow,
            container.repository.tariffsFlow,
            container.preferencesRepository.settingsFlow,
        ) { meters, readings, tariffs, settings ->
            CoreSnapshotInputs(meters, readings, tariffs, settings)
        }

    private val platformFlow =
        combine(
            container.entitlementRepository.tier,
            container.entitlementRepository.source,
            container.entitlementRepository.isLoaded,
            container.authRepository.accountState,
        ) { tier, source, isLoaded, account ->
            PlatformInputs(tier = tier, source = source, isLoaded = isLoaded, account = account)
        }

    private val computedFlow: Flow<ComputedSnapshotState> =
        combine(coreDataFlow, platformFlow) { core, platform ->
            core to platform
        }.distinctUntilChanged()
            .map { (core, platform) -> computeSnapshots(core, platform) }
            .flowOn(Dispatchers.Default)

    val uiState: StateFlow<MeterLensUiState> =
        combine(computedFlow, overlays) { computed, ui ->
            MeterLensUiState(
                isLoading = false,
                isEntitlementLoaded = computed.isEntitlementLoaded,
                tier = computed.tier,
                entitlementSource = computed.source,
                accountState = computed.account,
                isCloudSyncSupported = container.cloudSyncRepository.isCloudSyncSupported,
                isFirebaseConfigured = container.authRepository.isFirebaseConfigured,
                settings = computed.settings,
                meters = computed.meters,
                snapshots = computed.snapshots,
                tariffs = computed.tariffs,
                readingsByMeter = computed.readingsByMeter,
                totalMonthlyEstimateCents = computed.totalMonthlyEstimateCents,
                alertCount = computed.alertCount,
                selectedUtilityFilter = ui.selectedUtilityFilter,
                proGatePrompt = ui.proGatePrompt,
                statusMessage = ui.statusMessage,
                isSyncing = ui.isSyncing,
                pendingSharedImageUri = ui.pendingSharedImageUri,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = MeterLensUiState(),
        )

    private fun computeSnapshots(core: CoreSnapshotInputs, platform: PlatformInputs): ComputedSnapshotState {
        val allowPro = platform.tier == AppTier.PRO
        val tariffMap = core.tariffs.associateBy { it.id }
        val activeMeters = core.meters.filter { !it.archived }
        val snapshots =
            activeMeters.map { meter ->
                val tariff = meter.activeTariffId?.let { tariffMap[it] }
                ConsumptionAnalyticsEngine.analyzeMeter(
                    meter = meter,
                    readings = core.readings,
                    tariff = tariff,
                    allowProMultiTier = allowPro,
                )
            }
        val totalBill = snapshots.sumOf { it.monthlyForecast?.totalCents ?: 0L }
        val alerts =
            if (allowPro) {
                snapshots.count { it.anomaly.severity != AnomalySeverity.NORMAL }
            } else {
                0
            }
        return ComputedSnapshotState(
            isEntitlementLoaded = platform.isLoaded,
            tier = platform.tier,
            source = platform.source,
            account = platform.account,
            settings = core.settings,
            meters = activeMeters,
            snapshots = snapshots,
            tariffs = core.tariffs,
            readingsByMeter = core.readings.groupBy { it.meterId },
            totalMonthlyEstimateCents = totalBill,
            alertCount = alerts,
        )
    }

    fun setUtilityFilter(type: UtilityType?) {
        overlays.update { it.copy(selectedUtilityFilter = type) }
    }

    fun clearStatusMessage() {
        overlays.update { it.copy(statusMessage = null) }
    }

    fun showMessage(message: String) {
        overlays.update { it.copy(statusMessage = message) }
    }

    fun requestProFeature(title: String, summary: String) {
        overlays.update { it.copy(proGatePrompt = ProFeaturePrompt(title, summary)) }
    }

    fun dismissProGate() {
        overlays.update { it.copy(proGatePrompt = null) }
    }

    fun setPreviewTier(tier: AppTier) {
        viewModelScope.launch {
            runSafeSuspend { container.entitlementRepository.setPreviewTier(tier) }
                .onSuccess {
                    overlays.update {
                        it.copy(
                            proGatePrompt = null,
                            statusMessage =
                            if (tier == AppTier.PRO) {
                                "Pro Preview enabled: OCR, Leak Radar, TOU Tariffs & PDF Disputes unlocked."
                            } else {
                                "Switched to Free tier."
                            },
                        )
                    }
                }.onFailure { err ->
                    showMessage("Failed updating tier: ${err.message}")
                }
        }
    }

    fun saveMeter(meter: UtilityMeter) {
        viewModelScope.launch {
            runSafeSuspend { container.repository.saveMeter(meter) }
                .onSuccess { showMessage("Saved ${meter.name}") }
                .onFailure { err -> showMessage("Failed saving meter: ${err.message}") }
        }
    }

    fun deleteMeter(meterId: String) {
        viewModelScope.launch {
            runSafeSuspend { container.repository.deleteMeter(meterId) }
                .onSuccess { showMessage("Meter deleted") }
                .onFailure { err -> showMessage("Failed deleting meter: ${err.message}") }
        }
    }

    fun saveTariff(tariff: UtilityTariff) {
        viewModelScope.launch {
            runSafeSuspend { container.repository.saveTariff(tariff) }
                .onSuccess { showMessage("Saved tariff ${tariff.name}") }
                .onFailure { err -> showMessage("Failed saving tariff: ${err.message}") }
        }
    }

    fun deleteTariff(tariffId: String) {
        viewModelScope.launch {
            runSafeSuspend { container.repository.deleteTariff(tariffId) }
                .onSuccess { showMessage("Tariff removed") }
                .onFailure { err -> showMessage("Failed deleting tariff: ${err.message}") }
        }
    }

    @Suppress("LongParameterList")
    fun saveReadingWithOptionalProof(
        meterId: String,
        value: Double,
        secondaryValue: Double?,
        recordedAtMs: Long,
        captureMethod: CaptureMethod,
        ocrConfidence: Float?,
        isResetRollover: Boolean,
        notes: String,
        photoBitmap: Bitmap?,
        photoUri: Uri?,
        existingReadingId: String? = null,
        onSaved: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val readingId = existingReadingId ?: ("read-" + UUID.randomUUID().toString().take(12))
            val now = System.currentTimeMillis()
            val hasPhoto = photoBitmap != null || photoUri != null
            val proofResult =
                when {
                    photoBitmap != null ->
                        container.portabilityService.attachBitmapProof(photoBitmap, meterId, readingId)
                    photoUri != null ->
                        container.portabilityService.attachUriProof(photoUri, meterId, readingId)
                    else -> null
                }
            if (hasPhoto && proofResult?.isFailure == true) {
                val msg = proofResult.exceptionOrNull()?.message ?: "Unable to save photo proof"
                showMessage("Photo proof attachment failed: $msg")
            } else {
                val savedProof = proofResult?.getOrNull()
                val reading =
                    MeterReading(
                        id = readingId,
                        meterId = meterId,
                        value = value,
                        secondaryValue = secondaryValue,
                        recordedAtMs = recordedAtMs,
                        captureMethod = captureMethod,
                        ocrConfidence = ocrConfidence,
                        isResetRollover = isResetRollover,
                        photoProofPath = savedProof?.filePath,
                        photoCapturedAtMs = savedProof?.capturedAtMs,
                        photoSha256 = savedProof?.sha256Hex,
                        notes = notes.trim().take(500),
                        createdAtMs = now,
                        updatedAtMs = now,
                    )
                runSafeSuspend { container.repository.saveReading(reading) }
                    .onSuccess {
                        val suffix = if (savedProof != null) " with timestamped photo proof" else ""
                        showMessage("Reading logged$suffix")
                        onSaved()
                    }.onFailure { err ->
                        showMessage("Failed saving reading: ${err.message}")
                    }
            }
        }
    }

    fun deleteReading(reading: MeterReading) {
        viewModelScope.launch {
            runSafeSuspend { container.repository.deleteReading(reading) }
                .onSuccess { showMessage("Reading deleted") }
                .onFailure { err -> showMessage("Failed deleting reading: ${err.message}") }
        }
    }

    fun loadSampleHome() {
        viewModelScope.launch {
            runSafeSuspend { container.repository.loadSampleHomeDataset() }
                .onSuccess { showMessage("Loaded 4 sample home meters with leak anomaly demo") }
                .onFailure { err -> showMessage("Failed loading sample home: ${err.message}") }
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { container.preferencesRepository.setThemeMode(mode) }
    }

    fun updateDynamicColor(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setDynamicColor(enabled) }
    }

    fun updateCurrencyCode(code: String) {
        viewModelScope.launch { container.preferencesRepository.setCurrencyCode(code) }
    }

    fun updateReminder(enabled: Boolean, dayOfMonth: Int, hour: Int) {
        viewModelScope.launch {
            container.preferencesRepository.setReminderConfig(enabled, dayOfMonth, hour)
            MonthlyReminderWorker.schedulePeriodicReminder(appContext, enabled)
            showMessage(
                if (enabled) {
                    "Monthly reminder set for day $dayOfMonth"
                } else {
                    "Monthly reminders paused"
                },
            )
        }
    }

    fun sendTestReminder() {
        MonthlyReminderWorker.triggerTestReminder(appContext)
        showMessage("Scheduled test reminder notification")
    }

    fun importCsvFromUri(uri: Uri) {
        viewModelScope.launch {
            readBoundedTextFromUri(uri)
                .onFailure { err ->
                    showMessage(err.message ?: "Unable to read selected CSV file")
                }.onSuccess { content ->
                    if (content.isBlank()) {
                        showMessage("Selected CSV file is empty")
                    } else {
                        runSafeSuspend { container.portabilityService.importEcasCsv(content) }
                            .onSuccess { report ->
                                showMessage(
                                    "Imported ${report.importedReadings.size} reading(s) across " +
                                        "${report.newMeters.size} new meter(s) (skipped ${report.skippedRows})",
                                )
                            }.onFailure { err ->
                                showMessage("CSV import failed: ${err.message}")
                            }
                    }
                }
        }
    }

    fun exportCsvToUri(uri: Uri) {
        viewModelScope.launch {
            runSafeSuspend {
                val csv = container.portabilityService.exportAllCsv()
                writeTextToUri(uri, csv)
            }.onSuccess { ok ->
                showMessage(if (ok) "Exported CSV ledger" else "Failed exporting CSV")
            }.onFailure { err ->
                showMessage("Failed exporting CSV: ${err.message}")
            }
        }
    }

    fun exportJsonBackupToUri(uri: Uri) {
        viewModelScope.launch {
            runSafeSuspend {
                val json = container.portabilityService.exportJsonBackup()
                writeTextToUri(uri, json)
            }.onSuccess { ok ->
                showMessage(if (ok) "Saved JSON backup snapshot" else "Failed saving JSON backup")
            }.onFailure { err ->
                showMessage("Failed saving JSON backup: ${err.message}")
            }
        }
    }

    fun restoreJsonBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            readBoundedTextFromUri(uri)
                .onFailure { err ->
                    showMessage(err.message ?: "Could not read JSON backup file")
                }.onSuccess { raw ->
                    if (raw.isBlank()) {
                        showMessage("Selected JSON backup file is empty")
                    } else {
                        container.portabilityService
                            .restoreJsonBackup(raw)
                            .onSuccess { showMessage(it) }
                            .onFailure { showMessage("Invalid backup file: ${it.message}") }
                    }
                }
        }
    }

    fun exportDisputePdf(snapshot: MeterAnalyticsSnapshot, onPdfReady: (File) -> Unit) {
        viewModelScope.launch {
            val readings = uiState.value.readingsByMeter[snapshot.meter.id].orEmpty()
            val tariff = uiState.value.tariffs.firstOrNull { it.id == snapshot.meter.activeTariffId }
            container.disputePdfExporter
                .exportDisputeReport(
                    snapshot = snapshot,
                    readings = readings,
                    tariff = tariff,
                    currencyCode = uiState.value.settings.currencyCode,
                ).onSuccess { file ->
                    showMessage("Generated PDF Dispute Report (${file.name})")
                    onPdfReady(file)
                }.onFailure { err ->
                    showMessage("PDF export failed: ${err.message}")
                }
        }
    }

    fun signIn(activity: Activity?) {
        viewModelScope.launch {
            container.authRepository.signIn(activity)
                .onSuccess { signedIn ->
                    showMessage("Signed in as ${signedIn.displayName} (${signedIn.provider})")
                }.onFailure { err ->
                    showMessage("Sign-in cancelled or unavailable: ${err.message}")
                }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            container.authRepository.signOut()
            showMessage("Signed out")
        }
    }

    fun syncTenantCloud() {
        viewModelScope.launch {
            overlays.update { it.copy(isSyncing = true) }
            runSafeSuspend {
                val bundle = container.portabilityService.getSyncBundle()
                container.cloudSyncRepository.syncTenantData(
                    accountState = uiState.value.accountState,
                    bundle = bundle,
                    appVersion = BuildConfig.VERSION_NAME,
                ).getOrThrow()
            }.onSuccess { outcome ->
                runSafeSuspend {
                    container.preferencesRepository.recordCloudSync(outcome.syncedAtMs, outcome.summary)
                }
                overlays.update { it.copy(isSyncing = false, statusMessage = outcome.summary) }
            }.onFailure { err ->
                overlays.update { it.copy(isSyncing = false, statusMessage = "Sync failed: ${err.message}") }
            }
        }
    }

    fun setPendingSharedImage(uri: Uri?) {
        overlays.update { it.copy(pendingSharedImageUri = uri) }
    }

    private suspend fun readBoundedTextFromUri(uri: Uri, maxBytes: Long = 15L * 1024L * 1024L): Result<String> =
        withContext(Dispatchers.IO) {
            runSafeSuspend {
                val input =
                    appContext.contentResolver.openInputStream(uri)
                        ?: error("Could not open selected file.")
                input.use { stream ->
                    val baos = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val read = stream.read(buffer)
                        if (read <= 0) break
                        total += read
                        require(total <= maxBytes) { "Selected file exceeds 15 MB import safety limit." }
                        baos.write(buffer, 0, read)
                    }
                    baos.toString(Charsets.UTF_8.name())
                }
            }
        }

    private suspend inline fun <T> runSafeSuspend(crossinline block: suspend () -> T): Result<T> =
        runCatching { block() }.onFailure { if (it is CancellationException) throw it }

    private suspend fun writeTextToUri(uri: Uri, text: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            appContext.contentResolver.openOutputStream(uri)?.use { os ->
                os.write(text.toByteArray(Charsets.UTF_8))
            } ?: error("Null output stream")
        }.isSuccess
    }

    private data class CoreSnapshotInputs(
        val meters: List<UtilityMeter>,
        val readings: List<MeterReading>,
        val tariffs: List<UtilityTariff>,
        val settings: MeterLensSettings,
    )

    private data class PlatformInputs(
        val tier: AppTier,
        val source: EntitlementSource,
        val isLoaded: Boolean,
        val account: AccountState,
    )

    private data class ComputedSnapshotState(
        val isEntitlementLoaded: Boolean,
        val tier: AppTier,
        val source: EntitlementSource,
        val account: AccountState,
        val settings: MeterLensSettings,
        val meters: List<UtilityMeter>,
        val snapshots: List<MeterAnalyticsSnapshot>,
        val tariffs: List<UtilityTariff>,
        val readingsByMeter: Map<String, List<MeterReading>>,
        val totalMonthlyEstimateCents: Long,
        val alertCount: Int,
    )

    class Factory(private val appContext: Context, private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = MeterLensViewModel(appContext, container) as T
    }
}
