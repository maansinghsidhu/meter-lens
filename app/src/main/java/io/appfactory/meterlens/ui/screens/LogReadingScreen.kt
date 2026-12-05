package io.appfactory.meterlens.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.appfactory.meterlens.R
import io.appfactory.meterlens.domain.engine.SevenSegmentAndDrumClassifier
import io.appfactory.meterlens.domain.model.MeterRegisterMode
import io.appfactory.meterlens.domain.model.UtilityMeter
import io.appfactory.meterlens.ui.components.RollingCounterDrum
import io.appfactory.meterlens.ui.components.SwissHairlineCard
import io.appfactory.meterlens.ui.theme.LocalIsDarkTheme
import io.appfactory.meterlens.ui.theme.MeterLensPalette
import java.util.Locale

@Suppress("LongParameterList")
@Composable
fun LogReadingScreen(
    meters: List<UtilityMeter>,
    initialMeterId: String?,
    latestValuesByMeter: Map<String, Double>,
    onBack: () -> Unit,
    onAddMeterFirst: () -> Unit,
    onOpenOcrInstead: (String) -> Unit,
    onSaveReading: (
        meterId: String,
        value: Double,
        secondaryValue: Double?,
        isResetRollover: Boolean,
        notes: String,
        photoUri: Uri?,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (meters.isEmpty()) {
        LogNoMetersFallback(onBack = onBack, onAddMeterFirst = onAddMeterFirst, modifier = modifier)
    } else {
        LogReadingFormContent(
            meters = meters,
            initialMeterId = initialMeterId,
            latestValuesByMeter = latestValuesByMeter,
            onBack = onBack,
            onOpenOcrInstead = onOpenOcrInstead,
            onSaveReading = onSaveReading,
            modifier = modifier,
        )
    }
}

@Stable
private class LogFormDraftState(
    valueTextInit: String,
    secondaryInit: String,
    rolloverInit: Boolean,
    notesInit: String,
    photoUriInit: String?,
) {
    var valueText by mutableStateOf(valueTextInit)
    var secondaryText by mutableStateOf(secondaryInit)
    var isResetRollover by mutableStateOf(rolloverInit)
    var notes by mutableStateOf(notesInit)
    var attachedPhotoUriStr by mutableStateOf(photoUriInit)
    var valueError by mutableStateOf(false)
}

@Suppress("LongParameterList")
@Composable
private fun LogReadingFormContent(
    meters: List<UtilityMeter>,
    initialMeterId: String?,
    latestValuesByMeter: Map<String, Double>,
    onBack: () -> Unit,
    onOpenOcrInstead: (String) -> Unit,
    onSaveReading: (
        meterId: String,
        value: Double,
        secondaryValue: Double?,
        isResetRollover: Boolean,
        notes: String,
        photoUri: Uri?,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    var appliedInitialMeterId by rememberSaveable { mutableStateOf(initialMeterId) }
    var selectedMeterId by rememberSaveable {
        mutableStateOf(meters.firstOrNull { it.id == initialMeterId }?.id ?: meters.first().id)
    }
    LaunchedEffect(initialMeterId, meters) {
        if (initialMeterId != appliedInitialMeterId) {
            appliedInitialMeterId = initialMeterId
            if (initialMeterId != null && meters.any { it.id == initialMeterId }) {
                selectedMeterId = initialMeterId
            }
        }
        if (meters.none { it.id == selectedMeterId }) {
            selectedMeterId = meters.firstOrNull { it.id == initialMeterId }?.id ?: meters.first().id
        }
    }

    val activeMeter = meters.firstOrNull { it.id == selectedMeterId } ?: meters.first()
    val previousValue = latestValuesByMeter[activeMeter.id]
    val draft = rememberLogFormDraft(activeMeter = activeMeter, previousValue = previousValue)
    val photoPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) draft.attachedPhotoUriStr = uri.toString()
        }
    val haptic = LocalHapticFeedback.current
    val isDark = LocalIsDarkTheme.current
    val accent = MeterLensPalette.utilityAccent(activeMeter.utilityType, isDark)
    val accentText = MeterLensPalette.utilityTextAccent(activeMeter.utilityType, isDark)
    val drumPreview =
        SevenSegmentAndDrumClassifier.formatValueForDisplay(
            value = parseValidReading(draft.valueText) ?: previousValue ?: 0.0,
            dialDigits = activeMeter.dialDigits,
            decimalPlaces = activeMeter.decimalPlaces,
        )

    LogReadingBodyList(
        form = LogFormViewBinding(
            meters = meters,
            activeMeter = activeMeter,
            previousValue = previousValue,
            drumPreview = drumPreview,
            accent = accent,
            accentText = accentText,
            draft = draft,
        ),
        actions = LogFormActions(
            onBack = onBack,
            onOpenOcrInstead = { onOpenOcrInstead(activeMeter.id) },
            onSelectMeter = { selectedMeterId = it },
            onPickPhoto = {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onSubmit = {
                val parsed = parseValidReading(draft.valueText)
                if (parsed == null) {
                    draft.valueError = true
                } else {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val photoUri = draft.attachedPhotoUriStr?.let { runCatching { Uri.parse(it) }.getOrNull() }
                    onSaveReading(
                        activeMeter.id,
                        parsed,
                        parseValidReading(draft.secondaryText),
                        draft.isResetRollover,
                        draft.notes,
                        photoUri,
                    )
                }
            },
        ),
        modifier = modifier,
    )
}

@Composable
private fun rememberLogFormDraft(activeMeter: UtilityMeter, previousValue: Double?): LogFormDraftState {
    var lastInitMeterId by rememberSaveable { mutableStateOf<String?>(null) }
    var valueText by rememberSaveable { mutableStateOf("") }
    var secondaryText by rememberSaveable { mutableStateOf("") }
    var rollover by rememberSaveable { mutableStateOf(false) }
    var notes by rememberSaveable { mutableStateOf("") }
    var photoStr by rememberSaveable { mutableStateOf<String?>(null) }
    val draft = remember { LogFormDraftState(valueText, secondaryText, rollover, notes, photoStr) }
    LaunchedEffect(activeMeter.id, previousValue) {
        if (lastInitMeterId != activeMeter.id) {
            lastInitMeterId = activeMeter.id
            draft.valueText =
                previousValue?.let { String.format(Locale.US, "%.${activeMeter.decimalPlaces}f", it) }.orEmpty()
            draft.secondaryText = ""
            draft.valueError = false
        }
    }
    LaunchedEffect(
        draft.valueText,
        draft.secondaryText,
        draft.isResetRollover,
        draft.notes,
        draft.attachedPhotoUriStr,
    ) {
        valueText = draft.valueText
        secondaryText = draft.secondaryText
        rollover = draft.isResetRollover
        notes = draft.notes
        photoStr = draft.attachedPhotoUriStr
    }
    return draft
}

private data class LogFormViewBinding(
    val meters: List<UtilityMeter>,
    val activeMeter: UtilityMeter,
    val previousValue: Double?,
    val drumPreview: String,
    val accent: androidx.compose.ui.graphics.Color,
    val accentText: androidx.compose.ui.graphics.Color,
    val draft: LogFormDraftState,
)

private data class LogFormActions(
    val onBack: () -> Unit,
    val onOpenOcrInstead: () -> Unit,
    val onSelectMeter: (String) -> Unit,
    val onPickPhoto: () -> Unit,
    val onSubmit: () -> Unit,
)

@Composable
private fun LogReadingBodyList(form: LogFormViewBinding, actions: LogFormActions, modifier: Modifier = Modifier) {
    val draft = form.draft
    LazyColumn(
        modifier = modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { LogHeaderBar(onBack = actions.onBack, onOpenOcr = actions.onOpenOcrInstead) }
        item { LogMeterChipsRow(meters = form.meters, activeMeterId = form.activeMeter.id, actions.onSelectMeter) }
        item {
            LogDrumPreviewCard(
                accent = form.accent,
                accentText = form.accentText,
                drumPreview = form.drumPreview,
                unitSymbol = form.activeMeter.unit.symbol,
                previousValue = form.previousValue,
            )
        }
        item {
            LogInputFormCard(
                activeMeter = form.activeMeter,
                valueText = draft.valueText,
                onValueChange = {
                    draft.valueText = it
                    draft.valueError = false
                },
                valueError = draft.valueError,
                secondaryText = draft.secondaryText,
                onSecondaryChange = { draft.secondaryText = it },
                isResetRollover = draft.isResetRollover,
                onRolloverChange = { draft.isResetRollover = it },
                hasPhoto = draft.attachedPhotoUriStr != null,
                onPickPhoto = actions.onPickPhoto,
                notes = draft.notes,
                onNotesChange = { draft.notes = it.take(500) },
                onSubmit = actions.onSubmit,
            )
        }
    }
}

private fun parseValidReading(raw: String): Double? =
    raw.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }

@Composable
private fun LogMeterChipsRow(meters: List<UtilityMeter>, activeMeterId: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        meters.forEach { m ->
            FilterChip(
                selected = m.id == activeMeterId,
                onClick = { onSelect(m.id) },
                label = { Text(m.name) },
            )
        }
    }
}

@Composable
private fun LogNoMetersFallback(onBack: () -> Unit, onAddMeterFirst: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.log_no_meters_title), style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.padding(6.dp))
        Button(onClick = onAddMeterFirst) { Text(stringResource(R.string.log_add_utility_meter_btn)) }
        Spacer(modifier = Modifier.padding(4.dp))
        OutlinedButton(onClick = onBack) { Text(stringResource(R.string.detail_back_to_ledger)) }
    }
}

@Composable
private fun LogHeaderBar(onBack: () -> Unit, onOpenOcr: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
        }
        Text(
            stringResource(R.string.log_screen_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
        )
        OutlinedButton(onClick = onOpenOcr) {
            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.log_ocr_short_btn))
        }
    }
}

@Composable
private fun LogDrumPreviewCard(
    accent: androidx.compose.ui.graphics.Color,
    accentText: androidx.compose.ui.graphics.Color,
    drumPreview: String,
    unitSymbol: String,
    previousValue: Double?,
) {
    SwissHairlineCard(accentStripeColor = accent) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.log_register_preview), style = MaterialTheme.typography.labelSmall)
            RollingCounterDrum(formattedValue = drumPreview, accentColor = accentText, unitLabel = unitSymbol)
            if (previousValue != null) {
                Text(
                    text = stringResource(R.string.log_previous_logged_format, previousValue.toString(), unitSymbol),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun LogInputFormCard(
    activeMeter: UtilityMeter,
    valueText: String,
    onValueChange: (String) -> Unit,
    valueError: Boolean,
    secondaryText: String,
    onSecondaryChange: (String) -> Unit,
    isResetRollover: Boolean,
    onRolloverChange: (Boolean) -> Unit,
    hasPhoto: Boolean,
    onPickPhoto: () -> Unit,
    notes: String,
    onNotesChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    SwissHairlineCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = valueText,
                onValueChange = onValueChange,
                label = {
                    Text(
                        stringResource(
                            when (activeMeter.registerMode) {
                                MeterRegisterMode.DUAL_DAY_NIGHT -> R.string.log_label_day_peak_format
                                MeterRegisterMode.SOLAR_NET -> R.string.log_label_grid_import_format
                                MeterRegisterMode.SINGLE -> R.string.log_label_counter_format
                            },
                            activeMeter.unit.symbol,
                        ),
                    )
                },
                isError = valueError,
                supportingText =
                if (valueError) ({ Text(stringResource(R.string.log_invalid_reading_error)) }) else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (activeMeter.registerMode != MeterRegisterMode.SINGLE) {
                OutlinedTextField(
                    value = secondaryText,
                    onValueChange = onSecondaryChange,
                    label = {
                        val resId =
                            if (activeMeter.registerMode == MeterRegisterMode.SOLAR_NET) {
                                R.string.log_label_solar_export_format
                            } else {
                                R.string.log_label_night_offpeak_format
                            }
                        Text(stringResource(resId, activeMeter.unit.symbol))
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            LogRolloverToggleRow(checked = isResetRollover, onCheckedChange = onRolloverChange)
            OutlinedButton(onClick = onPickPhoto, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(if (hasPhoto) R.string.log_photo_replace_btn else R.string.log_photo_attach_btn))
            }
            OutlinedTextField(
                value = notes,
                onValueChange = onNotesChange,
                label = { Text(stringResource(R.string.log_notes_label)) },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = onSubmit, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.log_save_reading_btn))
            }
        }
    }
}

@Composable
private fun LogRolloverToggleRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(stringResource(R.string.log_rollover_title), style = MaterialTheme.typography.bodyMedium)
            Text(
                text = stringResource(R.string.log_rollover_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}
