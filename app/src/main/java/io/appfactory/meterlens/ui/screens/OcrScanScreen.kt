package io.appfactory.meterlens.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.appfactory.meterlens.BuildConfig
import io.appfactory.meterlens.R
import io.appfactory.meterlens.domain.model.MeterDisplayStyle
import io.appfactory.meterlens.domain.model.OcrCaptureResult
import io.appfactory.meterlens.domain.model.UtilityMeter
import io.appfactory.meterlens.platform.AppTier
import io.appfactory.meterlens.ui.components.MeterCameraPreview
import io.appfactory.meterlens.ui.components.OcrDigitCorrectionStrip
import io.appfactory.meterlens.ui.components.SwissHairlineCard
import io.appfactory.meterlens.ui.theme.LocalIsDarkTheme
import io.appfactory.meterlens.ui.theme.MeterLensPalette
import io.appfactory.meterlens.ui.theme.TabularReadoutStyle
import io.appfactory.meterlens.ui.viewmodel.OcrScannerUiState

@Suppress("LongParameterList")
@Composable
fun OcrScanScreen(
    tier: AppTier,
    meters: List<UtilityMeter>,
    initialMeterId: String?,
    pendingSharedUri: Uri?,
    ocrState: OcrScannerUiState,
    onConsumeSharedUri: () -> Unit,
    onBack: () -> Unit,
    onAddMeterFirst: () -> Unit,
    onEnableProPreview: () -> Unit,
    onSwitchToManual: (String?) -> Unit,
    onSetDisplayStyle: (MeterDisplayStyle) -> Unit,
    onToggleTorch: () -> Unit,
    onToggleFreeze: () -> Unit,
    onCameraUnavailable: () -> Unit,
    onLiveFrame: suspend (Bitmap, UtilityMeter?) -> Unit,
    onAnalyzeUri: (Uri, UtilityMeter?) -> Unit,
    onRunSampleDial: (String, UtilityMeter?, Boolean, MeterDisplayStyle?) -> Unit,
    onSelectDigit: (Int) -> Unit,
    onCycleDigit: (Int, Int) -> Unit,
    onStepDigit: (Int, Int, Int) -> Unit,
    onResetScan: () -> Unit,
    onConfirmOcrReading: (meterId: String, value: Double, confidence: Float, bitmap: Bitmap?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var appliedInitialMeterId by rememberSaveable { mutableStateOf(initialMeterId) }
    var selectedMeterId by rememberSaveable {
        mutableStateOf(meters.firstOrNull { it.id == initialMeterId }?.id ?: meters.firstOrNull()?.id)
    }
    LaunchedEffect(initialMeterId, meters) {
        if (initialMeterId != appliedInitialMeterId) {
            appliedInitialMeterId = initialMeterId
            if (initialMeterId != null && meters.any { it.id == initialMeterId }) {
                selectedMeterId = initialMeterId
            }
        }
        if (selectedMeterId == null || meters.none { it.id == selectedMeterId }) {
            selectedMeterId = meters.firstOrNull { it.id == initialMeterId }?.id ?: meters.firstOrNull()?.id
        }
    }
    val activeMeter = meters.firstOrNull { it.id == selectedMeterId } ?: meters.firstOrNull()
    LaunchedEffect(activeMeter?.id) {
        activeMeter?.let { onSetDisplayStyle(it.displayStyle) }
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasCameraPermission = granted
        }
    val photoPickerLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) onAnalyzeUri(uri, activeMeter)
        }

    LaunchedEffect(pendingSharedUri, tier) {
        if (pendingSharedUri != null && tier == AppTier.PRO) {
            onAnalyzeUri(pendingSharedUri, activeMeter)
            onConsumeSharedUri()
        }
    }

    if (tier != AppTier.PRO) {
        OcrProGateView(
            onBack = onBack,
            onEnableProPreview = onEnableProPreview,
            onSwitchToManual = { onSwitchToManual(selectedMeterId) },
            modifier = modifier,
        )
    } else {
        OcrScannerListBody(
            meters = meters,
            activeMeter = activeMeter,
            hasCameraPermission = hasCameraPermission,
            ocrState = ocrState,
            onBack = onBack,
            onAddMeterFirst = onAddMeterFirst,
            onSelectMeter = { selectedMeterId = it },
            onSetDisplayStyle = onSetDisplayStyle,
            onRequestCamera = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            onToggleTorch = onToggleTorch,
            onToggleFreeze = onToggleFreeze,
            onCameraUnavailable = onCameraUnavailable,
            onLiveFrame = onLiveFrame,
            onPickPhoto = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onRunSampleDial = onRunSampleDial,
            onSelectDigit = onSelectDigit,
            onCycleDigit = onCycleDigit,
            onStepDigit = onStepDigit,
            onResetScan = onResetScan,
            onConfirmOcrReading = onConfirmOcrReading,
            modifier = modifier,
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun OcrScannerListBody(
    meters: List<UtilityMeter>,
    activeMeter: UtilityMeter?,
    hasCameraPermission: Boolean,
    ocrState: OcrScannerUiState,
    onBack: () -> Unit,
    onAddMeterFirst: () -> Unit,
    onSelectMeter: (String) -> Unit,
    onSetDisplayStyle: (MeterDisplayStyle) -> Unit,
    onRequestCamera: () -> Unit,
    onToggleTorch: () -> Unit,
    onToggleFreeze: () -> Unit,
    onCameraUnavailable: () -> Unit,
    onLiveFrame: suspend (Bitmap, UtilityMeter?) -> Unit,
    onPickPhoto: () -> Unit,
    onRunSampleDial: (String, UtilityMeter?, Boolean, MeterDisplayStyle?) -> Unit,
    onSelectDigit: (Int) -> Unit,
    onCycleDigit: (Int, Int) -> Unit,
    onStepDigit: (Int, Int, Int) -> Unit,
    onResetScan: () -> Unit,
    onConfirmOcrReading: (meterId: String, value: Double, confidence: Float, bitmap: Bitmap?) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OcrHeaderBar(
                statusNote = ocrState.statusNote,
                glareRiskScore = ocrState.ocrResult?.glareRiskScore ?: 0f,
                onBack = onBack,
            )
        }
        item {
            OcrSelectorChips(
                meters = meters,
                activeMeter = activeMeter,
                selectedStyle = ocrState.displayStyle,
                onSelectMeter = onSelectMeter,
                onSetDisplayStyle = onSetDisplayStyle,
            )
        }
        item {
            OcrViewportCard(
                hasCameraPermission = hasCameraPermission,
                ocrState = ocrState,
                activeMeter = activeMeter,
                onRequestCamera = onRequestCamera,
                onToggleTorch = onToggleTorch,
                onToggleFreeze = onToggleFreeze,
                onCameraUnavailable = onCameraUnavailable,
                onLiveFrame = { bmp -> onLiveFrame(bmp, activeMeter) },
                onPickPhoto = onPickPhoto,
                onSampleSevenSeg = {
                    onRunSampleDial("016514", activeMeter, false, MeterDisplayStyle.SEVEN_SEGMENT_LCD)
                },
                onSampleGlareDrum = {
                    onRunSampleDial("004648", activeMeter, true, MeterDisplayStyle.MECHANICAL_DRUM)
                },
                onAddMeterFirst = onAddMeterFirst,
            )
        }
        val result = ocrState.ocrResult
        if (result != null) {
            item {
                OcrResultVerificationCard(
                    result = result,
                    activeMeter = activeMeter,
                    selectedDigitIndex = ocrState.selectedDigitIndex,
                    capturedBitmap = ocrState.capturedBitmap,
                    onSelectDigit = onSelectDigit,
                    onCycleDigit = onCycleDigit,
                    onStepDigit = onStepDigit,
                    onResetScan = onResetScan,
                    onConfirm = onConfirmOcrReading,
                )
            }
        }
    }
}

@Composable
private fun OcrHeaderBar(statusNote: String, glareRiskScore: Float, onBack: () -> Unit) {
    val isDark = LocalIsDarkTheme.current
    val glareColor =
        if (glareRiskScore > 0.22f) {
            if (isDark) MeterLensPalette.CopperGasDark else MeterLensPalette.CopperGasTextLight
        } else {
            if (isDark) MeterLensPalette.SolarEmeraldDark else MeterLensPalette.SolarEmeraldTextLight
        }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.ocr_title), style = MaterialTheme.typography.titleLarge)
            Text(text = statusNote, style = MaterialTheme.typography.bodySmall, color = glareColor)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OcrSelectorChips(
    meters: List<UtilityMeter>,
    activeMeter: UtilityMeter?,
    selectedStyle: MeterDisplayStyle,
    onSelectMeter: (String) -> Unit,
    onSetDisplayStyle: (MeterDisplayStyle) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (meters.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                meters.forEach { m ->
                    FilterChip(
                        selected = m.id == activeMeter?.id,
                        onClick = { onSelectMeter(m.id) },
                        label = { Text(m.name) },
                    )
                }
            }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            MeterDisplayStyle.entries.forEach { style ->
                FilterChip(
                    selected = selectedStyle == style,
                    onClick = { onSetDisplayStyle(style) },
                    label = { Text(stringResource(style.labelRes)) },
                )
            }
        }
    }
}

@Composable
private fun OcrResultVerificationCard(
    result: OcrCaptureResult,
    activeMeter: UtilityMeter?,
    selectedDigitIndex: Int,
    capturedBitmap: Bitmap?,
    onSelectDigit: (Int) -> Unit,
    onCycleDigit: (Int, Int) -> Unit,
    onStepDigit: (Int, Int, Int) -> Unit,
    onResetScan: () -> Unit,
    onConfirm: (String, Double, Float, Bitmap?) -> Unit,
) {
    val decimals = activeMeter?.decimalPlaces ?: 1
    val haptic = LocalHapticFeedback.current
    SwissHairlineCard(accentStripeColor = MaterialTheme.colorScheme.primary) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text =
                    stringResource(
                        R.string.ocr_detected_format,
                        result.formattedValue,
                        activeMeter?.unit?.symbol.orEmpty(),
                    ),
                    style = MaterialTheme.typography.titleMedium.merge(TabularReadoutStyle),
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Text(
                    text = stringResource(R.string.ocr_confidence_format, (result.overallConfidence * 100).toInt()),
                    style = MaterialTheme.typography.labelMedium.merge(TabularReadoutStyle),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            OcrDigitCorrectionStrip(
                digits = result.digits,
                selectedIndex = selectedDigitIndex,
                onSelectIndex = onSelectDigit,
                onCycleDigit = { idx -> onCycleDigit(idx, decimals) },
                onStepDigit = { idx, delta -> onStepDigit(idx, delta, decimals) },
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onResetScan, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.ocr_rescan_btn))
                }
                Button(
                    onClick = {
                        val targetId = activeMeter?.id ?: return@Button
                        val parsed = result.parsedValue ?: return@Button
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onConfirm(targetId, parsed, result.overallConfidence, capturedBitmap)
                    },
                    enabled = activeMeter != null && result.parsedValue != null,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.ocr_save_proof_btn))
                }
            }
        }
    }
}

@Composable
private fun OcrViewportCard(
    hasCameraPermission: Boolean,
    ocrState: OcrScannerUiState,
    activeMeter: UtilityMeter?,
    onRequestCamera: () -> Unit,
    onToggleTorch: () -> Unit,
    onToggleFreeze: () -> Unit,
    onCameraUnavailable: () -> Unit,
    onLiveFrame: suspend (Bitmap) -> Unit,
    onPickPhoto: () -> Unit,
    onSampleSevenSeg: () -> Unit,
    onSampleGlareDrum: () -> Unit,
    onAddMeterFirst: () -> Unit,
) {
    SwissHairlineCard {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OcrCameraBox(
                hasCameraPermission = hasCameraPermission,
                ocrState = ocrState,
                onRequestCamera = onRequestCamera,
                onCameraUnavailable = onCameraUnavailable,
                onLiveFrame = onLiveFrame,
            )
            OcrViewportActionButtons(
                torchEnabled = ocrState.torchEnabled,
                isFrozen = ocrState.isFrozen,
                onToggleTorch = onToggleTorch,
                onToggleFreeze = onToggleFreeze,
                onPickPhoto = onPickPhoto,
                onSampleSevenSeg = onSampleSevenSeg,
                onSampleGlareDrum = onSampleGlareDrum,
            )
            if (activeMeter == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.ocr_add_meter_first_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    )
                    OutlinedButton(onClick = onAddMeterFirst) { Text(stringResource(R.string.meters_add_btn)) }
                }
            }
        }
    }
}

@Composable
private fun OcrCameraBox(
    hasCameraPermission: Boolean,
    ocrState: OcrScannerUiState,
    onRequestCamera: () -> Unit,
    onCameraUnavailable: () -> Unit,
    onLiveFrame: suspend (Bitmap) -> Unit,
) {
    Box(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 190.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MeterLensPalette.SubstationBg),
        contentAlignment = Alignment.Center,
    ) {
        val frozenBmp = ocrState.capturedBitmap
        when {
            ocrState.isFrozen && frozenBmp != null ->
                Image(
                    bitmap = frozenBmp.asImageBitmap(),
                    contentDescription = stringResource(R.string.ocr_frozen_capture_cd),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 190.dp, max = 260.dp),
                    contentScale = ContentScale.Fit,
                )
            hasCameraPermission && !ocrState.cameraUnavailable ->
                MeterCameraPreview(
                    torchEnabled = ocrState.torchEnabled,
                    isFrozen = ocrState.isFrozen,
                    onFrameBitmap = onLiveFrame,
                    onCameraUnavailable = onCameraUnavailable,
                    modifier = Modifier.fillMaxWidth().height(210.dp),
                )
            else ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = MeterLensPalette.CobaltElectricDark,
                        modifier = Modifier.size(32.dp),
                    )
                    Text(
                        text =
                        stringResource(
                            if (!hasCameraPermission) {
                                R.string.ocr_grant_camera_hint
                            } else {
                                R.string.ocr_camera_unavailable_hint
                            },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MeterLensPalette.PhosphorChalk,
                    )
                    if (!hasCameraPermission && !ocrState.cameraUnavailable) {
                        Button(onClick = onRequestCamera) { Text(stringResource(R.string.ocr_grant_camera_btn)) }
                    }
                }
        }
        Box(
            modifier =
            Modifier
                .fillMaxWidth(0.84f)
                .height(64.dp)
                .border(2.dp, MeterLensPalette.SolarEmeraldDark, MaterialTheme.shapes.small),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OcrViewportActionButtons(
    torchEnabled: Boolean,
    isFrozen: Boolean,
    onToggleTorch: () -> Unit,
    onToggleFreeze: () -> Unit,
    onPickPhoto: () -> Unit,
    onSampleSevenSeg: () -> Unit,
    onSampleGlareDrum: () -> Unit,
) {
    val compactPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        OutlinedButton(
            onClick = onToggleTorch,
            contentPadding = compactPadding,
            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(
                imageVector = if (torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.ocr_torch_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onToggleFreeze,
            contentPadding = compactPadding,
            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(
                imageVector = if (isFrozen) Icons.Default.PlayArrow else Icons.Default.Pause,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                stringResource(if (isFrozen) R.string.ocr_live_btn else R.string.ocr_freeze_btn),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(
            onClick = onPickPhoto,
            contentPadding = compactPadding,
            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.ocr_photo_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        OutlinedButton(
            onClick = onSampleSevenSeg,
            contentPadding = compactPadding,
            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
        ) {
            Text(stringResource(R.string.ocr_test_seven_seg_btn), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onSampleGlareDrum,
            contentPadding = compactPadding,
            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
        ) {
            Text(stringResource(R.string.ocr_test_drum_glare_btn), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun OcrProGateView(
    onBack: () -> Unit,
    onEnableProPreview: () -> Unit,
    onSwitchToManual: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
        }
        SwissHairlineCard(accentStripeColor = MaterialTheme.colorScheme.primary) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(stringResource(R.string.ocr_pro_badge), style = MaterialTheme.typography.labelMedium)
                    }
                }
                Text(stringResource(R.string.ocr_pro_headline), style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = stringResource(R.string.ocr_pro_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (BuildConfig.DEBUG) {
                    Button(onClick = onEnableProPreview, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.ocr_enable_pro_now_btn))
                    }
                }
                OutlinedButton(onClick = onSwitchToManual, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.ocr_switch_manual_btn))
                }
            }
        }
    }
}
