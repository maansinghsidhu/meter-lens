package io.appfactory.meterlens.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.appfactory.meterlens.R
import io.appfactory.meterlens.domain.engine.SevenSegmentAndDrumClassifier
import io.appfactory.meterlens.domain.engine.TariffCalculator
import io.appfactory.meterlens.domain.model.AnomalySeverity
import io.appfactory.meterlens.domain.model.ChartBarPoint
import io.appfactory.meterlens.domain.model.MeterAnalyticsSnapshot
import io.appfactory.meterlens.domain.model.MeterReading
import io.appfactory.meterlens.domain.model.UtilityMeter
import io.appfactory.meterlens.platform.AppTier
import io.appfactory.meterlens.ui.components.AnomalyStatusPill
import io.appfactory.meterlens.ui.components.PhotoProofViewerDialog
import io.appfactory.meterlens.ui.components.RollingCounterDrum
import io.appfactory.meterlens.ui.components.SwissHairlineCard
import io.appfactory.meterlens.ui.components.UtilityConsumptionChartCanvas
import io.appfactory.meterlens.ui.components.UtilityTypeBadge
import io.appfactory.meterlens.ui.components.localizedAnomalyExplanation
import io.appfactory.meterlens.ui.components.localizedAnomalyHeadline
import io.appfactory.meterlens.ui.components.localizedTariffLineLabel
import io.appfactory.meterlens.ui.theme.LocalIsDarkTheme
import io.appfactory.meterlens.ui.theme.MeterLensPalette
import io.appfactory.meterlens.ui.theme.TabularReadoutStyle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class ChartGranularity { DAILY_RATE, MONTHLY_TOTAL }

@Composable
fun MeterDetailScreen(
    snapshot: MeterAnalyticsSnapshot?,
    readings: List<MeterReading>,
    currencyCode: String,
    tier: AppTier,
    onBack: () -> Unit,
    onEditMeter: (UtilityMeter) -> Unit,
    onDeleteMeter: (String) -> Unit,
    onLogReading: (String) -> Unit,
    onScanOcr: (String) -> Unit,
    onExportPdf: (MeterAnalyticsSnapshot) -> Unit,
    onDeleteReading: (MeterReading) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (snapshot == null) {
        Column(
            modifier = modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.detail_meter_not_found), style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = onBack) { Text(stringResource(R.string.detail_back_to_ledger)) }
        }
        return
    }

    var granularity by rememberSaveable { mutableStateOf(ChartGranularity.DAILY_RATE) }
    var confirmDeleteMeter by rememberSaveable { mutableStateOf(false) }
    var viewedProofReadingId by rememberSaveable { mutableStateOf<String?>(null) }

    val meter = snapshot.meter
    val sortedReadings = remember(readings) { readings.sortedByDescending { it.recordedAtMs } }
    val viewedProofReading = viewedProofReadingId?.let { id -> sortedReadings.firstOrNull { it.id == id } }

    MeterDetailBodyList(
        snapshot = snapshot,
        sortedReadings = sortedReadings,
        granularity = granularity,
        onGranularityChange = { granularity = it },
        currencyCode = currencyCode,
        tier = tier,
        onBack = onBack,
        onEditMeter = onEditMeter,
        onConfirmDeleteMeter = { confirmDeleteMeter = true },
        onLogReading = onLogReading,
        onScanOcr = onScanOcr,
        onExportPdf = onExportPdf,
        onViewProof = { viewedProofReadingId = it.id },
        onDeleteReading = onDeleteReading,
        modifier = modifier,
    )

    if (confirmDeleteMeter) {
        AlertDialog(
            onDismissRequest = { confirmDeleteMeter = false },
            title = { Text(stringResource(R.string.detail_delete_title_format, meter.name)) },
            text = { Text(stringResource(R.string.detail_delete_body_format, sortedReadings.size)) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteMeter = false
                        onDeleteMeter(meter.id)
                        onBack()
                    },
                ) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteMeter = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    viewedProofReading?.let { proof ->
        val path = proof.photoProofPath
        if (!path.isNullOrBlank()) {
            val formattedVal =
                SevenSegmentAndDrumClassifier.formatValueForDisplay(proof.value, meter.dialDigits, meter.decimalPlaces)
            PhotoProofViewerDialog(
                filePath = path,
                readingLabel = "$formattedVal ${meter.unit.symbol}",
                capturedAtMs = proof.photoCapturedAtMs ?: proof.recordedAtMs,
                sha256 = proof.photoSha256,
                onDismiss = { viewedProofReadingId = null },
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun MeterDetailBodyList(
    snapshot: MeterAnalyticsSnapshot,
    sortedReadings: List<MeterReading>,
    granularity: ChartGranularity,
    onGranularityChange: (ChartGranularity) -> Unit,
    currencyCode: String,
    tier: AppTier,
    onBack: () -> Unit,
    onEditMeter: (UtilityMeter) -> Unit,
    onConfirmDeleteMeter: () -> Unit,
    onLogReading: (String) -> Unit,
    onScanOcr: (String) -> Unit,
    onExportPdf: (MeterAnalyticsSnapshot) -> Unit,
    onViewProof: (MeterReading) -> Unit,
    onDeleteReading: (MeterReading) -> Unit,
    modifier: Modifier = Modifier,
) {
    val meter = snapshot.meter
    val isDark = LocalIsDarkTheme.current
    val accent = MeterLensPalette.utilityAccent(meter.utilityType, isDark)
    val accentText = MeterLensPalette.utilityTextAccent(meter.utilityType, isDark)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            MeterDetailTopBar(
                meter = meter,
                onBack = onBack,
                onEdit = { onEditMeter(meter) },
                onDelete = onConfirmDeleteMeter,
            )
        }
        item {
            HeroMeterDrumCard(
                snapshot = snapshot,
                accent = accent,
                accentText = accentText,
                onLogReading = { onLogReading(meter.id) },
                onScanOcr = { onScanOcr(meter.id) },
            )
        }
        item {
            ConsumptionChartCard(snapshot, granularity, onGranularityChange, accentText)
        }
        item {
            ForecastAndDisputeCard(snapshot, currencyCode, tier) { onExportPdf(snapshot) }
        }
        if (tier == AppTier.PRO) {
            item { AnomalyDetailCard(snapshot = snapshot, currencyCode = currencyCode) }
        }
        item {
            Text(
                text = stringResource(R.string.detail_reading_ledger_format, sortedReadings.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        items(sortedReadings, key = { it.id }) { reading ->
            ReadingLedgerRow(
                meter = meter,
                reading = reading,
                onViewProof = { onViewProof(reading) },
                onDelete = { onDeleteReading(reading) },
            )
        }
    }
}

@Composable
private fun MeterDetailTopBar(meter: UtilityMeter, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(meter.name, style = MaterialTheme.typography.titleLarge)
            UtilityTypeBadge(meter.utilityType)
        }
        IconButton(onClick = onEdit) {
            Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.detail_edit_meter_cd))
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.detail_delete_meter_cd))
        }
    }
}

@Composable
private fun HeroMeterDrumCard(
    snapshot: MeterAnalyticsSnapshot,
    accent: androidx.compose.ui.graphics.Color,
    accentText: androidx.compose.ui.graphics.Color,
    onLogReading: () -> Unit,
    onScanOcr: () -> Unit,
) {
    val meter = snapshot.meter
    val latestVal = snapshot.latestReading?.value ?: 0.0
    val formatted =
        SevenSegmentAndDrumClassifier.formatValueForDisplay(
            latestVal,
            meter.dialDigits,
            meter.decimalPlaces,
        )
    SwissHairlineCard(accentStripeColor = accent) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val styleLabel = stringResource(meter.displayStyle.labelRes).uppercase(Locale.getDefault())
            Text(
                text = stringResource(R.string.detail_current_register_format, styleLabel),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            RollingCounterDrum(
                formattedValue = formatted,
                accentColor = accentText,
                unitLabel = meter.unit.symbol,
            )
            snapshot.latestReading?.secondaryValue?.let { sec ->
                val secStr =
                    SevenSegmentAndDrumClassifier.formatValueForDisplay(
                        sec,
                        meter.dialDigits,
                        meter.decimalPlaces,
                    )
                Text(
                    text = stringResource(R.string.detail_secondary_register_format, secStr, meter.unit.symbol),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onLogReading,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.meters_log_reading_btn), textAlign = TextAlign.Center, maxLines = 2)
                }
                Button(
                    onClick = onScanOcr,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.meters_scan_ocr_btn), textAlign = TextAlign.Center, maxLines = 2)
                }
            }
        }
    }
}

@Composable
private fun ConsumptionChartCard(
    snapshot: MeterAnalyticsSnapshot,
    granularity: ChartGranularity,
    onGranularityChange: (ChartGranularity) -> Unit,
    accent: androidx.compose.ui.graphics.Color,
) {
    val zone = ZoneId.systemDefault()
    val locale = Locale.getDefault()
    val shortDate = remember(locale) { DateTimeFormatter.ofPattern("MMM d", locale) }
    val dailyTemplate = stringResource(R.string.detail_chart_secondary_daily_format)
    val monthlyTemplate = stringResource(R.string.detail_chart_secondary_monthly_format)
    val points =
        remember(snapshot, granularity, dailyTemplate, monthlyTemplate, locale) {
            buildMeterChartPoints(snapshot, granularity, shortDate, zone, dailyTemplate, monthlyTemplate)
        }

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
                Text(
                    text = stringResource(R.string.detail_chart_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = granularity == ChartGranularity.DAILY_RATE,
                        onClick = { onGranularityChange(ChartGranularity.DAILY_RATE) },
                        label = { Text(stringResource(R.string.detail_chart_daily)) },
                    )
                    FilterChip(
                        selected = granularity == ChartGranularity.MONTHLY_TOTAL,
                        onClick = { onGranularityChange(ChartGranularity.MONTHLY_TOTAL) },
                        label = { Text(stringResource(R.string.detail_chart_monthly)) },
                    )
                }
            }
            UtilityConsumptionChartCanvas(
                points = points,
                baselineValue =
                if (granularity == ChartGranularity.DAILY_RATE && snapshot.baselineDailyRate > 0.0) {
                    snapshot.baselineDailyRate
                } else {
                    null
                },
                unitLabel =
                if (granularity == ChartGranularity.DAILY_RATE) {
                    stringResource(R.string.detail_chart_unit_per_day_format, snapshot.meter.unit.symbol)
                } else {
                    snapshot.meter.unit.symbol
                },
                accentColor = accent,
            )
        }
    }
}

@Suppress("LongParameterList")
private fun buildMeterChartPoints(
    snapshot: MeterAnalyticsSnapshot,
    granularity: ChartGranularity,
    shortDate: DateTimeFormatter,
    zone: ZoneId,
    dailyTemplate: String,
    monthlyTemplate: String,
): List<ChartBarPoint> = if (granularity == ChartGranularity.DAILY_RATE) {
    val recent = snapshot.intervals.takeLast(10)
    recent.mapIndexed { idx, interval ->
        val label = Instant.ofEpochMilli(interval.endMs).atZone(zone).format(shortDate)
        val isAnomaly = idx == recent.lastIndex && snapshot.anomaly.severity != AnomalySeverity.NORMAL
        val deltaStr = String.format(Locale.US, "%.1f", interval.deltaUnits)
        val daysStr = String.format(Locale.US, "%.0f", interval.daysSpan)
        ChartBarPoint(
            label = label,
            value = interval.dailyBurnRate,
            secondaryLabel =
            String.format(Locale.getDefault(), dailyTemplate, deltaStr, snapshot.meter.unit.symbol, daysStr),
            isAnomaly = isAnomaly,
        )
    }
} else {
    snapshot.monthlyBuckets.map { bucket ->
        val covered = String.format(Locale.US, "%.0f", bucket.daysCovered)
        ChartBarPoint(
            label = bucket.label,
            value = bucket.totalUnits,
            secondaryLabel = String.format(Locale.getDefault(), monthlyTemplate, bucket.yearMonth, covered),
        )
    }
}

@Composable
private fun ForecastAndDisputeCard(
    snapshot: MeterAnalyticsSnapshot,
    currencyCode: String,
    tier: AppTier,
    onExportPdf: () -> Unit,
) {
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
                Text(
                    text = stringResource(R.string.detail_forecast_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                OutlinedButton(onClick = onExportPdf) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        stringResource(
                            if (tier == AppTier.PRO) R.string.detail_pdf_report_btn else R.string.detail_pdf_pro_btn,
                        ),
                    )
                }
            }
            val forecast = snapshot.monthlyForecast
            if (forecast == null) {
                Text(
                    text = stringResource(R.string.detail_link_tariff_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val projStr = TariffCalculator.formatCurrencyCents(forecast.totalCents, currencyCode)
                val cycleStr = TariffCalculator.formatCurrencyCents(snapshot.currentCycleCostCents, currencyCode)
                Text(
                    text = stringResource(R.string.detail_projected_cycle_format, projStr, cycleStr),
                    style = MaterialTheme.typography.labelLarge.merge(TabularReadoutStyle),
                    color = MaterialTheme.colorScheme.primary,
                )
                forecast.lines.forEach { line ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = localizedTariffLineLabel(line.label),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = TariffCalculator.formatCurrencyCents(line.amountCents, currencyCode),
                            style = MaterialTheme.typography.labelMedium.merge(TabularReadoutStyle),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnomalyDetailCard(snapshot: MeterAnalyticsSnapshot, currencyCode: String) {
    val anomaly = snapshot.anomaly
    SwissHairlineCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.detail_anomaly_card_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                AnomalyStatusPill(severity = anomaly.severity, text = stringResource(anomaly.severity.labelRes))
            }
            Text(localizedAnomalyHeadline(anomaly), style = MaterialTheme.typography.titleSmall)
            Text(
                localizedAnomalyExplanation(anomaly),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (anomaly.projectedMonthlyWasteCents > 0L) {
                val waste = TariffCalculator.formatCurrencyCents(anomaly.projectedMonthlyWasteCents, currencyCode)
                Text(
                    text = stringResource(R.string.detail_excess_waste_format, waste),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun ReadingLedgerRow(
    meter: UtilityMeter,
    reading: MeterReading,
    onViewProof: () -> Unit,
    onDelete: () -> Unit,
) {
    val ts =
        remember(reading.recordedAtMs) {
            Instant
                .ofEpochMilli(reading.recordedAtMs)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US))
        }
    val formattedVal =
        SevenSegmentAndDrumClassifier.formatValueForDisplay(
            reading.value,
            meter.dialDigits,
            meter.decimalPlaces,
        )
    val accentText = MeterLensPalette.utilityTextAccent(meter.utilityType, LocalIsDarkTheme.current)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ReadingLedgerTextColumn(meter, reading, formattedVal, ts, accentText, Modifier.weight(1f))
            if (!reading.photoProofPath.isNullOrBlank()) {
                ProofEvidenceChip(onViewProof = onViewProof)
                Spacer(modifier = Modifier.width(4.dp))
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = stringResource(R.string.detail_delete_reading_cd_format, ts),
                )
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun ReadingLedgerTextColumn(
    meter: UtilityMeter,
    reading: MeterReading,
    formattedVal: String,
    ts: String,
    accentText: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "$formattedVal ${meter.unit.symbol}",
            style = MaterialTheme.typography.titleMedium.merge(TabularReadoutStyle),
            color = accentText,
        )
        val methodLabel = stringResource(reading.captureMethod.displayNameRes)
        val rolloverTag = if (reading.isResetRollover) stringResource(R.string.detail_rollover_tag) else ""
        Text(
            text = "$ts · $methodLabel$rolloverTag",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (reading.notes.isNotBlank()) {
            Text(
                text = reading.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ProofEvidenceChip(onViewProof: () -> Unit) {
    Box(
        modifier =
        Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(onClick = onViewProof),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoCamera,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.detail_proof_chip),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}
