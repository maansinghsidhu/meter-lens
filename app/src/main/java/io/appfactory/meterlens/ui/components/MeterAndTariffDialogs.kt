package io.appfactory.meterlens.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.appfactory.meterlens.R
import io.appfactory.meterlens.domain.model.MeterDisplayStyle
import io.appfactory.meterlens.domain.model.MeterRegisterMode
import io.appfactory.meterlens.domain.model.MeterUnit
import io.appfactory.meterlens.domain.model.TariffBlock
import io.appfactory.meterlens.domain.model.TariffModelType
import io.appfactory.meterlens.domain.model.TouWindow
import io.appfactory.meterlens.domain.model.UtilityMeter
import io.appfactory.meterlens.domain.model.UtilityTariff
import io.appfactory.meterlens.domain.model.UtilityType
import java.util.Locale
import java.util.UUID

private class MeterFormState(initial: UtilityMeter?) {
    var name by mutableStateOf(initial?.name ?: "")
    var utilityType by mutableStateOf(initial?.utilityType ?: UtilityType.ELECTRICITY)
    var unit by mutableStateOf(initial?.unit ?: utilityType.defaultUnit)
    var dialDigits by mutableIntStateOf(initial?.dialDigits ?: 6)
    var decimalPlaces by mutableIntStateOf(initial?.decimalPlaces ?: 1)
    var registerMode by mutableStateOf(initial?.registerMode ?: MeterRegisterMode.SINGLE)
    var displayStyle by mutableStateOf(initial?.displayStyle ?: MeterDisplayStyle.SEVEN_SEGMENT_LCD)
    var selectedTariffId by mutableStateOf(initial?.activeTariffId)
    var pinnedToWidget by mutableStateOf(initial?.pinnedToWidget ?: true)
    var notes by mutableStateOf(initial?.notes ?: "")
    var nameError by mutableStateOf(false)

    companion object {
        val Saver =
            listSaver<MeterFormState, Any?>(
                save = {
                    listOf(
                        it.name,
                        it.utilityType.name,
                        it.unit.name,
                        it.dialDigits,
                        it.decimalPlaces,
                        it.registerMode.name,
                        it.displayStyle.name,
                        it.selectedTariffId,
                        it.pinnedToWidget,
                        it.notes,
                        it.nameError,
                    )
                },
                restore = { saved ->
                    MeterFormState(null).apply {
                        name = saved[0] as String
                        utilityType = UtilityType.valueOf(saved[1] as String)
                        unit = MeterUnit.valueOf(saved[2] as String)
                        dialDigits = saved[3] as Int
                        decimalPlaces = saved[4] as Int
                        registerMode = MeterRegisterMode.valueOf(saved[5] as String)
                        displayStyle = MeterDisplayStyle.valueOf(saved[6] as String)
                        selectedTariffId = saved[7] as String?
                        pinnedToWidget = saved[8] as Boolean
                        notes = saved[9] as String
                        nameError = saved[10] as Boolean
                    }
                },
            )
    }
}

@Composable
fun MeterEditorDialog(
    initialMeter: UtilityMeter?,
    tariffs: List<UtilityTariff>,
    onDismiss: () -> Unit,
    onSave: (UtilityMeter) -> Unit,
) {
    val form = rememberSaveable(initialMeter?.id, saver = MeterFormState.Saver) { MeterFormState(initialMeter) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 520.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(
                        if (initialMeter == null) R.string.dialog_add_meter_title else R.string.dialog_edit_meter_title,
                    ),
                    style = MaterialTheme.typography.titleLarge,
                )
                MeterBasicFields(form = form, isNew = initialMeter == null)
                MeterHardwareConfigFields(form = form, tariffs = tariffs)
                MeterDialogActions(
                    onDismiss = onDismiss,
                    onSave = {
                        val trimmed = form.name.trim()
                        if (trimmed.isEmpty()) {
                            form.nameError = true
                            return@MeterDialogActions
                        }
                        val now = System.currentTimeMillis()
                        val safeDecimals = form.decimalPlaces.coerceIn(0, minOf(4, form.dialDigits - 1))
                        onSave(
                            UtilityMeter(
                                id = initialMeter?.id ?: ("meter-" + UUID.randomUUID().toString().take(12)),
                                name = trimmed,
                                utilityType = form.utilityType,
                                unit = form.unit,
                                dialDigits = form.dialDigits.coerceIn(3, 12),
                                decimalPlaces = safeDecimals,
                                registerMode = form.registerMode,
                                displayStyle = form.displayStyle,
                                activeTariffId = form.selectedTariffId,
                                pinnedToWidget = form.pinnedToWidget,
                                archived = initialMeter?.archived ?: false,
                                notes = form.notes.trim(),
                                createdAtMs = initialMeter?.createdAtMs ?: now,
                                updatedAtMs = now,
                            ),
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun MeterBasicFields(form: MeterFormState, isNew: Boolean) {
    OutlinedTextField(
        value = form.name,
        onValueChange = {
            form.name = it.take(80)
            form.nameError = false
        },
        label = { Text(stringResource(R.string.dialog_meter_label_hint)) },
        isError = form.nameError,
        supportingText = if (form.nameError) ({ Text(stringResource(R.string.dialog_meter_name_error)) }) else null,
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Text(stringResource(R.string.dialog_utility_type_label), style = MaterialTheme.typography.labelLarge)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        UtilityType.entries.forEach { type ->
            FilterChip(
                selected = form.utilityType == type,
                onClick = {
                    form.utilityType = type
                    if (isNew) {
                        form.unit = type.defaultUnit
                        form.registerMode =
                            if (type == UtilityType.SOLAR) MeterRegisterMode.SOLAR_NET else MeterRegisterMode.SINGLE
                    }
                },
                label = { Text(stringResource(type.displayNameRes)) },
            )
        }
    }
    Text(stringResource(R.string.dialog_measurement_unit_label), style = MaterialTheme.typography.labelLarge)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        MeterUnit.entries.forEach { u ->
            FilterChip(
                selected = form.unit == u,
                onClick = { form.unit = u },
                label = { Text(u.symbol) },
            )
        }
    }
}

@Composable
private fun MeterHardwareConfigFields(form: MeterFormState, tariffs: List<UtilityTariff>) {
    MeterStyleAndRegisterSelectors(form = form)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        DialCounterChipGroup(
            title = stringResource(R.string.dialog_total_digits_format, form.dialDigits),
            minusContentDescription = stringResource(R.string.dialog_digits_decrease_cd),
            plusContentDescription = stringResource(R.string.dialog_digits_increase_cd),
            onMinus = { form.dialDigits = (form.dialDigits - 1).coerceIn(3, 12) },
            onPlus = { form.dialDigits = (form.dialDigits + 1).coerceIn(3, 12) },
            modifier = Modifier.weight(1f),
        )
        DialCounterChipGroup(
            title = stringResource(R.string.dialog_decimals_format, form.decimalPlaces),
            minusContentDescription = stringResource(R.string.dialog_decimals_decrease_cd),
            plusContentDescription = stringResource(R.string.dialog_decimals_increase_cd),
            onMinus = { form.decimalPlaces = (form.decimalPlaces - 1).coerceIn(0, minOf(4, form.dialDigits - 1)) },
            onPlus = { form.decimalPlaces = (form.decimalPlaces + 1).coerceIn(0, minOf(4, form.dialDigits - 1)) },
            modifier = Modifier.weight(1f),
        )
    }
    MeterTariffPickerRow(form = form, tariffs = tariffs)
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = form.pinnedToWidget,
                role = Role.Switch,
                onValueChange = { form.pinnedToWidget = it },
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.dialog_pin_widget_label), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = form.pinnedToWidget, onCheckedChange = null)
    }
    OutlinedTextField(
        value = form.notes,
        onValueChange = { form.notes = it.take(500) },
        label = { Text(stringResource(R.string.dialog_meter_notes_hint)) },
        maxLines = 2,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun MeterStyleAndRegisterSelectors(form: MeterFormState) {
    Text(stringResource(R.string.dialog_display_style_label), style = MaterialTheme.typography.labelLarge)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        MeterDisplayStyle.entries.forEach { style ->
            FilterChip(
                selected = form.displayStyle == style,
                onClick = { form.displayStyle = style },
                label = { Text(stringResource(style.labelRes)) },
            )
        }
    }
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        MeterRegisterMode.entries.forEach { mode ->
            FilterChip(
                selected = form.registerMode == mode,
                onClick = { form.registerMode = mode },
                label = { Text(stringResource(mode.labelRes)) },
            )
        }
    }
}

@Composable
private fun MeterTariffPickerRow(form: MeterFormState, tariffs: List<UtilityTariff>) {
    if (tariffs.isEmpty()) return
    Text(stringResource(R.string.dialog_linked_tariff_label), style = MaterialTheme.typography.labelLarge)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FilterChip(
            selected = form.selectedTariffId == null,
            onClick = { form.selectedTariffId = null },
            label = { Text(stringResource(R.string.dialog_linked_tariff_none)) },
        )
        tariffs.forEach { t ->
            FilterChip(
                selected = form.selectedTariffId == t.id,
                onClick = { form.selectedTariffId = t.id },
                label = { Text(t.name) },
            )
        }
    }
}

@Composable
private fun MeterDialogActions(onDismiss: () -> Unit, onSave: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
        Button(onClick = onSave) { Text(stringResource(R.string.dialog_save_meter_btn)) }
    }
}

@Composable
private fun DialCounterChipGroup(
    title: String,
    minusContentDescription: String,
    plusContentDescription: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = onMinus,
                    modifier =
                    Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .semantics { contentDescription = minusContentDescription },
                ) {
                    Text("-")
                }
                TextButton(
                    onClick = onPlus,
                    modifier =
                    Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .semantics { contentDescription = plusContentDescription },
                ) {
                    Text("+")
                }
            }
        }
    }
}

private class TariffFormState(initial: UtilityTariff?) {
    var name by mutableStateOf(initial?.name ?: "")
    var utilityType by mutableStateOf(initial?.utilityType ?: UtilityType.ELECTRICITY)
    var modelType by mutableStateOf(initial?.modelType ?: TariffModelType.FLAT)
    var rateText by mutableStateOf(String.format(Locale.US, "%.2f", (initial?.ratePerUnitCents ?: 18.5) / 100.0))
    var nightText by mutableStateOf(
        String.format(Locale.US, "%.2f", (initial?.nightRatePerUnitCents ?: 11.0) / 100.0),
    )
    var standingText by mutableStateOf(
        String.format(Locale.US, "%.2f", (initial?.standingChargePerDayCents ?: 35.0) / 100.0),
    )
    var solarText by mutableStateOf(
        String.format(Locale.US, "%.2f", (initial?.solarExportCreditCents ?: 9.0) / 100.0),
    )
    var cycleDay by mutableIntStateOf(initial?.billingCycleStartDay ?: 1)
    var tier1LimitText by mutableStateOf((initial?.blocks?.firstOrNull()?.limitUnits ?: 300.0).toInt().toString())
    var tier2RateText by mutableStateOf(
        String.format(Locale.US, "%.2f", (initial?.blocks?.getOrNull(1)?.ratePerUnitCents ?: 26.0) / 100.0),
    )
    var peakRateText by mutableStateOf(
        String.format(Locale.US, "%.2f", (initial?.touWindows?.firstOrNull()?.ratePerUnitCents ?: 31.0) / 100.0),
    )

    companion object {
        val Saver =
            listSaver<TariffFormState, Any?>(
                save = {
                    listOf(
                        it.name,
                        it.utilityType.name,
                        it.modelType.name,
                        it.rateText,
                        it.nightText,
                        it.standingText,
                        it.solarText,
                        it.cycleDay,
                        it.tier1LimitText,
                        it.tier2RateText,
                        it.peakRateText,
                    )
                },
                restore = { saved ->
                    TariffFormState(null).apply {
                        name = saved[0] as String
                        utilityType = UtilityType.valueOf(saved[1] as String)
                        modelType = TariffModelType.valueOf(saved[2] as String)
                        rateText = saved[3] as String
                        nightText = saved[4] as String
                        standingText = saved[5] as String
                        solarText = saved[6] as String
                        cycleDay = saved[7] as Int
                        tier1LimitText = saved[8] as String
                        tier2RateText = saved[9] as String
                        peakRateText = saved[10] as String
                    }
                },
            )
    }
}

@Composable
fun TariffEditorDialog(
    initialTariff: UtilityTariff?,
    currencyCode: String,
    isProUnlocked: Boolean,
    onRequirePro: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (UtilityTariff) -> Unit,
) {
    val form = rememberSaveable(initialTariff?.id, saver = TariffFormState.Saver) { TariffFormState(initialTariff) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 520.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(
                        if (initialTariff == null) {
                            R.string.dialog_create_tariff_title
                        } else {
                            R.string.dialog_edit_tariff_title
                        },
                    ),
                    style = MaterialTheme.typography.titleLarge,
                )
                TariffSelectorFields(form = form, isProUnlocked = isProUnlocked, onRequirePro = onRequirePro)
                TariffNumericFields(form = form, currencyCode = currencyCode)
                val fallbackName =
                    "${stringResource(form.utilityType.displayNameRes)} ${stringResource(form.modelType.labelRes)}"
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
                    Button(onClick = { onSave(buildTariffFromForm(initialTariff, form, currencyCode, fallbackName)) }) {
                        Text(stringResource(R.string.dialog_save_tariff_btn))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TariffSelectorFields(form: TariffFormState, isProUnlocked: Boolean, onRequirePro: () -> Unit) {
    OutlinedTextField(
        value = form.name,
        onValueChange = { form.name = it.take(80) },
        label = { Text(stringResource(R.string.dialog_tariff_name_hint)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        UtilityType.entries.forEach { type ->
            FilterChip(
                selected = form.utilityType == type,
                onClick = { form.utilityType = type },
                label = { Text(stringResource(type.displayNameRes)) },
            )
        }
    }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TariffModelType.entries.forEach { m ->
            val locked = m == TariffModelType.MULTI_TIER_TOU && !isProUnlocked
            val baseLabel = stringResource(m.labelRes)
            FilterChip(
                selected = form.modelType == m,
                onClick = { if (locked) onRequirePro() else form.modelType = m },
                label = {
                    Text(if (locked) stringResource(R.string.dialog_tariff_pro_option_format, baseLabel) else baseLabel)
                },
            )
        }
    }
}

@Composable
private fun TariffNumericFields(form: TariffFormState, currencyCode: String) {
    OutlinedTextField(
        value = form.rateText,
        onValueChange = { form.rateText = it },
        label = {
            Text(
                stringResource(
                    R.string.dialog_tariff_primary_rate_format,
                    currencyCode,
                    form.utilityType.defaultUnit.symbol,
                ),
            )
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    if (form.modelType == TariffModelType.DUAL_DAY_NIGHT) {
        OutlinedTextField(
            value = form.nightText,
            onValueChange = { form.nightText = it },
            label = { Text(stringResource(R.string.dialog_tariff_night_rate_format, currencyCode)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (form.modelType == TariffModelType.MULTI_TIER_TOU) {
        TariffMultiTierFields(form = form, currencyCode = currencyCode)
    }
    OutlinedTextField(
        value = form.standingText,
        onValueChange = { form.standingText = it },
        label = { Text(stringResource(R.string.dialog_tariff_standing_charge_format, currencyCode)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    if (form.utilityType == UtilityType.SOLAR) {
        OutlinedTextField(
            value = form.solarText,
            onValueChange = { form.solarText = it },
            label = { Text(stringResource(R.string.dialog_tariff_solar_credit_format, currencyCode)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    DialCounterChipGroup(
        title = stringResource(R.string.dialog_tariff_cycle_day_format, form.cycleDay),
        minusContentDescription = stringResource(R.string.dialog_cycle_day_decrease_cd),
        plusContentDescription = stringResource(R.string.dialog_cycle_day_increase_cd),
        onMinus = { form.cycleDay = (form.cycleDay - 1).coerceIn(1, 28) },
        onPlus = { form.cycleDay = (form.cycleDay + 1).coerceIn(1, 28) },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun TariffMultiTierFields(form: TariffFormState, currencyCode: String) {
    OutlinedTextField(
        value = form.tier1LimitText,
        onValueChange = { form.tier1LimitText = it },
        label = {
            Text(stringResource(R.string.dialog_tariff_tier1_allowance_format, form.utilityType.defaultUnit.symbol))
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = form.tier2RateText,
        onValueChange = { form.tier2RateText = it },
        label = { Text(stringResource(R.string.dialog_tariff_tier2_rate_format, currencyCode)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = form.peakRateText,
        onValueChange = { form.peakRateText = it },
        label = { Text(stringResource(R.string.dialog_tariff_peak_rate_format, currencyCode)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

private fun parseSafeDecimal(raw: String, fallback: Double): Double {
    val trimmed = raw.trim()
    val normalized =
        if (trimmed.contains(',') && !trimmed.contains('.')) {
            trimmed.replace(',', '.')
        } else {
            trimmed.replace(",", "")
        }
    val parsed = normalized.toDoubleOrNull()
    return if (parsed != null && parsed.isFinite() && parsed >= 0.0) parsed else fallback
}

private fun buildTariffFromForm(
    initial: UtilityTariff?,
    form: TariffFormState,
    currencyCode: String,
    fallbackName: String,
): UtilityTariff {
    val now = System.currentTimeMillis()
    val primaryCents = (parseSafeDecimal(form.rateText, 0.18) * 100.0).coerceAtLeast(0.0)
    val nightCents = (parseSafeDecimal(form.nightText, 0.11) * 100.0).coerceAtLeast(0.0)
    val standingCents = (parseSafeDecimal(form.standingText, 0.35) * 100.0).coerceAtLeast(0.0)
    val solarCents = (parseSafeDecimal(form.solarText, 0.0) * 100.0).coerceAtLeast(0.0)
    val t1Limit = parseSafeDecimal(form.tier1LimitText, 300.0).coerceIn(1.0, 1_000_000.0)
    val t2Cents = (parseSafeDecimal(form.tier2RateText, 0.25) * 100.0).coerceAtLeast(0.0)
    val peakCents = (parseSafeDecimal(form.peakRateText, 0.31) * 100.0).coerceAtLeast(0.0)
    val blocks =
        if (form.modelType == TariffModelType.MULTI_TIER_TOU) {
            listOf(
                TariffBlock("Tier 1 (0–${t1Limit.toInt()})", t1Limit, primaryCents),
                TariffBlock("Tier 2 (>${t1Limit.toInt()})", null, t2Cents),
            )
        } else {
            emptyList()
        }
    val tous =
        if (form.modelType == TariffModelType.MULTI_TIER_TOU) {
            listOf(
                TouWindow("Peak (16:00–21:00)", 16, 21, true, peakCents, 0.30),
                TouWindow("Off-Peak", 21, 16, false, nightCents, 0.70),
            )
        } else {
            emptyList()
        }
    return UtilityTariff(
        id = initial?.id ?: ("tariff-" + UUID.randomUUID().toString().take(12)),
        name = form.name.trim().ifEmpty { fallbackName },
        utilityType = form.utilityType,
        unit = form.utilityType.defaultUnit,
        currencyCode = currencyCode,
        modelType = form.modelType,
        ratePerUnitCents = primaryCents,
        nightRatePerUnitCents = nightCents,
        solarExportCreditCents = solarCents,
        standingChargePerDayCents = standingCents,
        billingCycleStartDay = form.cycleDay,
        blocks = blocks,
        touWindows = tous,
        createdAtMs = initial?.createdAtMs ?: now,
        updatedAtMs = now,
    )
}
