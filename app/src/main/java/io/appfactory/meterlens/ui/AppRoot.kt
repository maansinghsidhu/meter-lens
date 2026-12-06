package io.appfactory.meterlens.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.appfactory.meterlens.AppContainer
import io.appfactory.meterlens.MeterLensApplication
import io.appfactory.meterlens.R
import io.appfactory.meterlens.data.preferences.ThemeMode
import io.appfactory.meterlens.domain.model.CaptureMethod
import io.appfactory.meterlens.domain.model.UtilityMeter
import io.appfactory.meterlens.domain.model.UtilityTariff
import io.appfactory.meterlens.platform.AppTier
import io.appfactory.meterlens.ui.components.MeterEditorDialog
import io.appfactory.meterlens.ui.components.ProFeatureGateDialog
import io.appfactory.meterlens.ui.components.TariffEditorDialog
import io.appfactory.meterlens.ui.screens.AnalyticsScreen
import io.appfactory.meterlens.ui.screens.LogReadingScreen
import io.appfactory.meterlens.ui.screens.MeterDetailScreen
import io.appfactory.meterlens.ui.screens.MetersScreen
import io.appfactory.meterlens.ui.screens.OcrScanScreen
import io.appfactory.meterlens.ui.screens.SettingsScreen
import io.appfactory.meterlens.ui.theme.MeterLensTheme
import io.appfactory.meterlens.ui.viewmodel.MeterLensUiState
import io.appfactory.meterlens.ui.viewmodel.MeterLensViewModel
import io.appfactory.meterlens.ui.viewmodel.OcrDigitAction
import io.appfactory.meterlens.ui.viewmodel.OcrScannerUiState
import io.appfactory.meterlens.ui.viewmodel.OcrScannerViewModel
import java.io.File

@Composable
fun AppRoot(
    initialDestination: AppNavDestination = AppNavDestination.METERS,
    sharedImageUri: Uri? = null,
    onConsumeLaunchRequest: () -> Unit = {},
    overrideDarkTheme: Boolean? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val container =
        remember(appContext) { (appContext as? MeterLensApplication)?.container ?: AppContainer(appContext) }
    val mainVm: MeterLensViewModel = viewModel(factory = MeterLensViewModel.Factory(appContext, container))
    val ocrVm: OcrScannerViewModel = viewModel(factory = OcrScannerViewModel.Factory(appContext, container))

    val state by mainVm.uiState.collectAsStateWithLifecycle()
    val ocrState by ocrVm.state.collectAsStateWithLifecycle()
    val isDark =
        overrideDarkTheme
            ?: when (state.settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

    MeterLensTheme(darkTheme = isDark, dynamicColor = state.settings.dynamicColor) {
        AppRootHost(
            context = context,
            state = state,
            ocrVm = ocrVm,
            ocrState = ocrState,
            mainVm = mainVm,
            initialDestination = initialDestination,
            sharedImageUri = sharedImageUri,
            onConsumeLaunchRequest = onConsumeLaunchRequest,
            modifier = modifier,
        )
    }
}

@Composable
private fun AppRootHost(
    context: Context,
    state: MeterLensUiState,
    ocrVm: OcrScannerViewModel,
    ocrState: OcrScannerUiState,
    mainVm: MeterLensViewModel,
    initialDestination: AppNavDestination,
    sharedImageUri: Uri?,
    onConsumeLaunchRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeDest by rememberSaveable { mutableStateOf(initialDestination) }
    var previousDest by rememberSaveable { mutableStateOf(AppNavDestination.METERS) }
    var activeMeterId by rememberSaveable { mutableStateOf<String?>(null) }
    var showCreateMeter by rememberSaveable { mutableStateOf(false) }
    var editMeterId by rememberSaveable { mutableStateOf<String?>(null) }
    var showCreateTariff by rememberSaveable { mutableStateOf(false) }
    var editTariffId by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val navigateTo: (AppNavDestination) -> Unit = { next ->
        if (activeDest != next) {
            previousDest = activeDest
            activeDest = next
        }
    }

    LaunchedEffect(initialDestination, sharedImageUri, state.isEntitlementLoaded) {
        if (sharedImageUri != null && state.isEntitlementLoaded) {
            mainVm.setPendingSharedImage(sharedImageUri)
            activeDest =
                if (state.tier == AppTier.PRO) AppNavDestination.OCR_SCAN else AppNavDestination.LOG_READING
            onConsumeLaunchRequest()
        } else if (sharedImageUri == null && initialDestination != AppNavDestination.METERS) {
            activeDest = initialDestination
            onConsumeLaunchRequest()
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        mainVm.clearStatusMessage()
    }

    val isTopLevel = activeDest in TOP_LEVEL_TABS.map { it.dest }
    BackHandler(enabled = !isTopLevel) {
        activeDest = resolveBackTarget(activeDest, previousDest, activeMeterId)
    }

    val callbacks =
        rememberAppNavCallbacks(
            context = context,
            state = state,
            mainVm = mainVm,
            navigateTo = navigateTo,
            onNavigateBack = { activeDest = resolveBackTarget(activeDest, previousDest, activeMeterId) },
            onSelectMeterId = { activeMeterId = it },
            onShowCreateMeter = { showCreateMeter = true },
            onEditMeterId = { editMeterId = it },
            onShowCreateTariff = { showCreateTariff = true },
            onEditTariffId = { editTariffId = it },
        )

    AppScaffoldLayout(
        context = context,
        activeDest = activeDest,
        isTopLevel = isTopLevel,
        activeMeterId = activeMeterId,
        state = state,
        ocrState = ocrState,
        mainVm = mainVm,
        ocrVm = ocrVm,
        snackbarHostState = snackbarHostState,
        callbacks = callbacks,
        modifier = modifier,
    )

    AppRootDialogs(
        state = state,
        mainVm = mainVm,
        showCreateMeter = showCreateMeter,
        editMeterId = editMeterId,
        showCreateTariff = showCreateTariff,
        editTariffId = editTariffId,
        onDismissMeter = {
            showCreateMeter = false
            editMeterId = null
        },
        onDismissTariff = {
            showCreateTariff = false
            editTariffId = null
        },
    )
}

@Suppress("LongParameterList")
private fun rememberAppNavCallbacks(
    context: Context,
    state: MeterLensUiState,
    mainVm: MeterLensViewModel,
    navigateTo: (AppNavDestination) -> Unit,
    onNavigateBack: () -> Unit,
    onSelectMeterId: (String?) -> Unit,
    onShowCreateMeter: () -> Unit,
    onEditMeterId: (String?) -> Unit,
    onShowCreateTariff: () -> Unit,
    onEditTariffId: (String?) -> Unit,
): AppNavCallbacks = AppNavCallbacks(
    onNavigate = navigateTo,
    onNavigateBack = onNavigateBack,
    onSelectMeter = { id ->
        onSelectMeterId(id)
        navigateTo(AppNavDestination.METER_DETAIL)
    },
    onQuickLog = { id ->
        onSelectMeterId(id)
        navigateTo(AppNavDestination.LOG_READING)
    },
    onNavigateOcr = { mId ->
        onSelectMeterId(mId)
        if (state.tier == AppTier.PRO) {
            navigateTo(AppNavDestination.OCR_SCAN)
        } else {
            mainVm.requestProFeature(
                title = context.getString(R.string.pro_ocr_title),
                summary = context.getString(R.string.pro_ocr_summary),
            )
        }
    },
    onCreateMeter = onShowCreateMeter,
    onEditMeter = { onEditMeterId(it.id) },
    onCreateTariff = onShowCreateTariff,
    onEditTariff = { onEditTariffId(it.id) },
)

private fun resolveBackTarget(
    activeDest: AppNavDestination,
    previousDest: AppNavDestination,
    activeMeterId: String?,
): AppNavDestination = when {
    activeDest == AppNavDestination.METER_DETAIL -> AppNavDestination.METERS
    previousDest == AppNavDestination.METER_DETAIL && activeMeterId != null -> AppNavDestination.METER_DETAIL
    else -> AppNavDestination.METERS
}

private data class AppNavCallbacks(
    val onNavigate: (AppNavDestination) -> Unit,
    val onNavigateBack: () -> Unit,
    val onSelectMeter: (String) -> Unit,
    val onQuickLog: (String) -> Unit,
    val onNavigateOcr: (String?) -> Unit,
    val onCreateMeter: () -> Unit,
    val onEditMeter: (UtilityMeter) -> Unit,
    val onCreateTariff: () -> Unit,
    val onEditTariff: (UtilityTariff) -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppScaffoldLayout(
    context: Context,
    activeDest: AppNavDestination,
    isTopLevel: Boolean,
    activeMeterId: String?,
    state: MeterLensUiState,
    ocrState: OcrScannerUiState,
    mainVm: MeterLensViewModel,
    ocrVm: OcrScannerViewModel,
    snackbarHostState: SnackbarHostState,
    callbacks: AppNavCallbacks,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp
        val showRail = isWide && isTopLevel
        val baseInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime)
        val scaffoldInsets =
            if (showRail) {
                baseInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Bottom + WindowInsetsSides.End)
            } else {
                baseInsets
            }
        Row(modifier = Modifier.fillMaxSize()) {
            if (showRail) {
                AppRail(activeDest = activeDest, onSelect = callbacks.onNavigate)
            }
            Scaffold(
                modifier = Modifier.weight(1f),
                contentWindowInsets = scaffoldInsets,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = { if (isTopLevel) AppTopBar() },
                bottomBar = {
                    if (!isWide && isTopLevel) {
                        AppBottomNav(activeDest = activeDest, onSelect = callbacks.onNavigate)
                    }
                },
                floatingActionButton = {
                    if (activeDest == AppNavDestination.METERS && state.meters.isNotEmpty()) {
                        HomeFab(tier = state.tier) {
                            val firstId = state.meters.firstOrNull()?.id
                            if (state.tier == AppTier.PRO) {
                                callbacks.onNavigateOcr(firstId)
                            } else if (firstId != null) {
                                callbacks.onQuickLog(firstId)
                            }
                        }
                    }
                },
            ) { innerPadding ->
                AnimatedContent(
                    targetState = activeDest,
                    transitionSpec = {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                    },
                    label = "app_route_transition",
                    modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding),
                ) { dest ->
                    AppScreenRouter(
                        context = context,
                        activeDest = dest,
                        activeMeterId = activeMeterId,
                        state = state,
                        ocrState = ocrState,
                        mainVm = mainVm,
                        ocrVm = ocrVm,
                        callbacks = callbacks,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppTopBar() {
    CenterAlignedTopAppBar(
        title = { Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge) },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.background),
    )
}

@Composable
private fun AppBottomNav(activeDest: AppNavDestination, onSelect: (AppNavDestination) -> Unit) {
    NavigationBar {
        TOP_LEVEL_TABS.forEach { tab ->
            val label = stringResource(tab.labelRes)
            NavigationBarItem(
                selected = activeDest == tab.dest,
                onClick = { onSelect(tab.dest) },
                icon = { Icon(tab.icon, contentDescription = label) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
private fun AppRail(activeDest: AppNavDestination, onSelect: (AppNavDestination) -> Unit) {
    NavigationRail {
        TOP_LEVEL_TABS.forEach { tab ->
            val label = stringResource(tab.labelRes)
            NavigationRailItem(
                selected = activeDest == tab.dest,
                onClick = { onSelect(tab.dest) },
                icon = { Icon(tab.icon, contentDescription = label) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
private fun HomeFab(tier: AppTier, onClick: () -> Unit) {
    FloatingActionButton(onClick = onClick) {
        Icon(
            imageVector = if (tier == AppTier.PRO) Icons.Default.CameraAlt else Icons.Default.Add,
            contentDescription = stringResource(
                if (tier == AppTier.PRO) R.string.fab_scan_ocr else R.string.fab_log_reading,
            ),
        )
    }
}

@Composable
private fun AppScreenRouter(
    context: Context,
    activeDest: AppNavDestination,
    activeMeterId: String?,
    state: MeterLensUiState,
    ocrState: OcrScannerUiState,
    mainVm: MeterLensViewModel,
    ocrVm: OcrScannerViewModel,
    callbacks: AppNavCallbacks,
    modifier: Modifier = Modifier,
) {
    when (activeDest) {
        AppNavDestination.METERS ->
            MetersScreen(
                state = state,
                onSelectFilter = mainVm::setUtilityFilter,
                onAddMeter = callbacks.onCreateMeter,
                onLoadSampleHome = mainVm::loadSampleHome,
                onOpenMeter = callbacks.onSelectMeter,
                onQuickLog = callbacks.onQuickLog,
                onScanOcr = { id -> callbacks.onNavigateOcr(id) },
                onOpenAnomalies = { callbacks.onNavigate(AppNavDestination.ANALYTICS) },
                modifier = modifier,
            )

        AppNavDestination.METER_DETAIL ->
            RenderMeterDetail(context, activeMeterId, state, mainVm, callbacks, modifier)

        AppNavDestination.ANALYTICS ->
            AnalyticsScreen(
                state = state,
                onOpenMeter = callbacks.onSelectMeter,
                onCreateTariff = callbacks.onCreateTariff,
                onEditTariff = callbacks.onEditTariff,
                onDeleteTariff = mainVm::deleteTariff,
                onUnlockProPreview = { mainVm.setPreviewTier(AppTier.PRO) },
                modifier = modifier,
            )

        AppNavDestination.LOG_READING ->
            RenderLogReading(activeMeterId, state, mainVm, callbacks, modifier)

        AppNavDestination.OCR_SCAN ->
            RenderOcrScan(activeMeterId, state, ocrState, mainVm, ocrVm, callbacks, modifier)

        AppNavDestination.SETTINGS ->
            SettingsScreen(
                state = state,
                onSetTier = mainVm::setPreviewTier,
                onSignIn = mainVm::signIn,
                onSignOut = mainVm::signOut,
                onDeleteAccount = mainVm::deleteAccount,
                onSyncCloud = mainVm::syncTenantCloud,
                onUpdateReminder = mainVm::updateReminder,
                onSendTestReminder = mainVm::sendTestReminder,
                onImportCsv = mainVm::importCsvFromUri,
                onExportCsv = mainVm::exportCsvToUri,
                onExportJson = mainVm::exportJsonBackupToUri,
                onRestoreJson = mainVm::restoreJsonBackupFromUri,
                onLoadSampleHome = mainVm::loadSampleHome,
                onThemeChange = mainVm::updateThemeMode,
                onDynamicColorChange = mainVm::updateDynamicColor,
                onCurrencyChange = mainVm::updateCurrencyCode,
                onShowMessage = mainVm::showMessage,
                modifier = modifier,
            )
    }
}

@Composable
private fun RenderMeterDetail(
    context: Context,
    activeMeterId: String?,
    state: MeterLensUiState,
    mainVm: MeterLensViewModel,
    callbacks: AppNavCallbacks,
    modifier: Modifier = Modifier,
) {
    val snap = state.snapshots.firstOrNull { it.meter.id == activeMeterId }
    val reads = activeMeterId?.let { state.readingsByMeter[it] }.orEmpty()
    MeterDetailScreen(
        snapshot = snap,
        readings = reads,
        currencyCode = state.settings.currencyCode,
        tier = state.tier,
        onBack = { callbacks.onNavigate(AppNavDestination.METERS) },
        onEditMeter = callbacks.onEditMeter,
        onDeleteMeter = mainVm::deleteMeter,
        onLogReading = callbacks.onQuickLog,
        onScanOcr = { id -> callbacks.onNavigateOcr(id) },
        onExportPdf = { s ->
            if (state.tier == AppTier.PRO) {
                mainVm.exportDisputePdf(s) { pdfFile -> sharePdfFile(context, pdfFile) }
            } else {
                mainVm.requestProFeature(
                    title = context.getString(R.string.pro_pdf_title),
                    summary = context.getString(R.string.pro_pdf_summary),
                )
            }
        },
        onDeleteReading = mainVm::deleteReading,
        modifier = modifier,
    )
}

@Composable
private fun RenderLogReading(
    activeMeterId: String?,
    state: MeterLensUiState,
    mainVm: MeterLensViewModel,
    callbacks: AppNavCallbacks,
    modifier: Modifier = Modifier,
) {
    val latestMap = state.snapshots.mapNotNull { s -> s.latestReading?.let { s.meter.id to it.value } }.toMap()
    LogReadingScreen(
        meters = state.meters,
        initialMeterId = activeMeterId,
        latestValuesByMeter = latestMap,
        onBack = callbacks.onNavigateBack,
        onAddMeterFirst = {
            callbacks.onNavigate(AppNavDestination.METERS)
            callbacks.onCreateMeter()
        },
        onOpenOcrInstead = callbacks.onNavigateOcr,
        onSaveReading = { meterId, value, sec, rollover, notes, photoUri ->
            val effectiveUri = photoUri ?: state.pendingSharedImageUri
            mainVm.setPendingSharedImage(null)
            mainVm.saveReadingWithOptionalProof(
                meterId = meterId,
                value = value,
                secondaryValue = sec,
                recordedAtMs = System.currentTimeMillis(),
                captureMethod = CaptureMethod.MANUAL,
                ocrConfidence = null,
                isResetRollover = rollover,
                notes = notes,
                photoBitmap = null,
                photoUri = effectiveUri,
            ) { callbacks.onSelectMeter(meterId) }
        },
        modifier = modifier,
    )
}

@Composable
private fun RenderOcrScan(
    activeMeterId: String?,
    state: MeterLensUiState,
    ocrState: OcrScannerUiState,
    mainVm: MeterLensViewModel,
    ocrVm: OcrScannerViewModel,
    callbacks: AppNavCallbacks,
    modifier: Modifier = Modifier,
) {
    val capturedNote = stringResource(R.string.ocr_captured_note)
    OcrScanScreen(
        tier = state.tier,
        meters = state.meters,
        initialMeterId = activeMeterId,
        pendingSharedUri = state.pendingSharedImageUri,
        ocrState = ocrState,
        onConsumeSharedUri = { mainVm.setPendingSharedImage(null) },
        onBack = callbacks.onNavigateBack,
        onAddMeterFirst = {
            callbacks.onNavigate(AppNavDestination.METERS)
            callbacks.onCreateMeter()
        },
        onEnableProPreview = { mainVm.setPreviewTier(AppTier.PRO) },
        onSwitchToManual = { mId -> callbacks.onQuickLog(mId ?: state.meters.firstOrNull()?.id.orEmpty()) },
        onSetDisplayStyle = ocrVm::setDisplayStyle,
        onToggleTorch = ocrVm::toggleTorch,
        onToggleFreeze = ocrVm::toggleFreeze,
        onCameraUnavailable = ocrVm::markCameraUnavailable,
        onLiveFrame = ocrVm::processLiveFrame,
        onAnalyzeUri = ocrVm::analyzeImageUri,
        onRunSampleDial = ocrVm::runSampleDialDemo,
        onSelectDigit = { idx -> ocrVm.handleDigitAction(OcrDigitAction.Select(idx)) },
        onCycleDigit = { idx, dec -> ocrVm.handleDigitAction(OcrDigitAction.Cycle(idx, dec)) },
        onStepDigit = { idx, delta, dec -> ocrVm.handleDigitAction(OcrDigitAction.Step(idx, delta, dec)) },
        onResetScan = ocrVm::resetScan,
        onConfirmOcrReading = { meterId, value, conf, bmp ->
            mainVm.saveReadingWithOptionalProof(
                meterId = meterId,
                value = value,
                secondaryValue = null,
                recordedAtMs = System.currentTimeMillis(),
                captureMethod = CaptureMethod.OCR_CAMERA,
                ocrConfidence = conf,
                isResetRollover = false,
                notes = capturedNote,
                photoBitmap = bmp,
                photoUri = null,
            ) {
                ocrVm.resetScan()
                callbacks.onSelectMeter(meterId)
            }
        },
        modifier = modifier,
    )
}

@Suppress("LongParameterList")
@Composable
private fun AppRootDialogs(
    state: MeterLensUiState,
    mainVm: MeterLensViewModel,
    showCreateMeter: Boolean,
    editMeterId: String?,
    showCreateTariff: Boolean,
    editTariffId: String?,
    onDismissMeter: () -> Unit,
    onDismissTariff: () -> Unit,
) {
    val meterTarget = editMeterId?.let { id -> state.meters.firstOrNull { it.id == id } }
    val tariffTarget = editTariffId?.let { id -> state.tariffs.firstOrNull { it.id == id } }

    val context = LocalContext.current
    if (showCreateMeter || meterTarget != null) {
        MeterEditorDialog(
            initialMeter = meterTarget,
            tariffs = state.tariffs,
            onDismiss = onDismissMeter,
            onSave = { meter ->
                mainVm.saveMeter(meter)
                onDismissMeter()
            },
        )
    }

    if (showCreateTariff || tariffTarget != null) {
        TariffEditorDialog(
            initialTariff = tariffTarget,
            currencyCode = state.settings.currencyCode,
            isProUnlocked = state.tier == AppTier.PRO,
            onRequirePro = {
                mainVm.requestProFeature(
                    title = context.getString(R.string.pro_tou_title),
                    summary = context.getString(R.string.pro_tou_summary),
                )
            },
            onDismiss = onDismissTariff,
            onSave = { tariff ->
                mainVm.saveTariff(tariff)
                onDismissTariff()
            },
        )
    }

    state.proGatePrompt?.let { prompt ->
        ProFeatureGateDialog(
            featureTitle = prompt.title,
            featureSummary = prompt.summary,
            onDismiss = mainVm::dismissProGate,
            onEnableProPreview = { mainVm.setPreviewTier(AppTier.PRO) },
        )
    }
}

private fun sharePdfFile(context: Context, pdfFile: File) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
        val shareIntent =
            Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        context.startActivity(
            Intent.createChooser(shareIntent, context.getString(R.string.share_dispute_report_chooser)),
        )
    }
}
