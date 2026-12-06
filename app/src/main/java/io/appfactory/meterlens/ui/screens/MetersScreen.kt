package io.appfactory.meterlens.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ElectricMeter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.appfactory.meterlens.R
import io.appfactory.meterlens.domain.engine.SevenSegmentAndDrumClassifier
import io.appfactory.meterlens.domain.engine.TariffCalculator
import io.appfactory.meterlens.domain.model.AnomalySeverity
import io.appfactory.meterlens.domain.model.MeterAnalyticsSnapshot
import io.appfactory.meterlens.domain.model.UtilityType
import io.appfactory.meterlens.platform.AppTier
import io.appfactory.meterlens.ui.components.AnomalyStatusPill
import io.appfactory.meterlens.ui.components.RollingCounterDrum
import io.appfactory.meterlens.ui.components.SwissHairlineCard
import io.appfactory.meterlens.ui.components.UtilitySparklineCanvas
import io.appfactory.meterlens.ui.components.UtilityTypeBadge
import io.appfactory.meterlens.ui.theme.LocalIsDarkTheme
import io.appfactory.meterlens.ui.theme.MeterLensPalette
import io.appfactory.meterlens.ui.theme.TabularReadoutStyle
import io.appfactory.meterlens.ui.viewmodel.MeterLensUiState
import java.util.Locale

@Composable
fun MetersScreen(
    state: MeterLensUiState,
    onSelectFilter: (UtilityType?) -> Unit,
    onAddMeter: () -> Unit,
    onLoadSampleHome: () -> Unit,
    onOpenMeter: (String) -> Unit,
    onQuickLog: (String) -> Unit,
    onScanOcr: (String) -> Unit,
    onOpenAnomalies: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visibleSnapshots =
        if (state.selectedUtilityFilter == null) {
            state.snapshots
        } else {
            state.snapshots.filter { it.meter.utilityType == state.selectedUtilityFilter }
        }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            LedgerHeroHeaderCard(
                state = state,
                onAddMeter = onAddMeter,
                onOpenAnomalies = onOpenAnomalies,
            )
        }

        if (state.meters.isNotEmpty()) {
            item {
                UtilityFilterBar(
                    selected = state.selectedUtilityFilter,
                    onSelect = onSelectFilter,
                )
            }
        }

        if (state.meters.isEmpty() && !state.isLoading) {
            item {
                MetersEmptyStateCard(
                    onAddMeter = onAddMeter,
                    onLoadSampleHome = onLoadSampleHome,
                )
            }
        } else if (visibleSnapshots.isEmpty() && state.meters.isNotEmpty()) {
            item {
                SwissHairlineCard {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val filterLabel =
                            state.selectedUtilityFilter?.let { stringResource(it.displayNameRes) }.orEmpty()
                        Text(
                            text = stringResource(R.string.meters_filter_empty_format, filterLabel),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        OutlinedButton(onClick = { onSelectFilter(null) }) {
                            Text(stringResource(R.string.meters_show_all_btn))
                        }
                    }
                }
            }
        } else {
            items(visibleSnapshots, key = { it.meter.id }) { snapshot ->
                MeterLedgerCard(
                    snapshot = snapshot,
                    currencyCode = state.settings.currencyCode,
                    tier = state.tier,
                    onClick = { onOpenMeter(snapshot.meter.id) },
                    onQuickLog = { onQuickLog(snapshot.meter.id) },
                    onScanOcr = { onScanOcr(snapshot.meter.id) },
                )
            }
        }
    }
}

@Composable
private fun LedgerHeroHeaderCard(state: MeterLensUiState, onAddMeter: () -> Unit, onOpenAnomalies: () -> Unit) {
    val totalFormatted =
        TariffCalculator.formatCurrencyCents(
            cents = state.totalMonthlyEstimateCents,
            currencyCode = state.settings.currencyCode,
        )

    SwissHairlineCard(accentStripeColor = MaterialTheme.colorScheme.primary) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LedgerTotalRow(totalFormatted = totalFormatted, onAddMeter = onAddMeter)
            LedgerStatusFooter(state = state, onOpenAnomalies = onOpenAnomalies)
        }
    }
}

@Composable
private fun LedgerTotalRow(totalFormatted: String, onAddMeter: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = stringResource(R.string.meters_hero_label),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = totalFormatted,
                style = TabularReadoutStyle.copy(
                    fontSize = MaterialTheme.typography.displaySmall.fontSize,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
            )
        }
        OutlinedButton(onClick = onAddMeter) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.meters_add_short))
        }
    }
}

@Composable
private fun LedgerStatusFooter(state: MeterLensUiState, onOpenAnomalies: () -> Unit) {
    val isDark = LocalIsDarkTheme.current
    val alertColor = if (isDark) MeterLensPalette.AlertCrimsonDark else MeterLensPalette.AlertCrimsonTextLight
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.meters_status_footer_format, state.meters.size, state.tier.name),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (state.alertCount > 0) {
            Box(
                modifier =
                Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clickable(onClick = onOpenAnomalies),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = alertColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, alertColor.copy(alpha = 0.5f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = alertColor,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.meters_alerts_badge_format, state.alertCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = alertColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UtilityFilterBar(selected: UtilityType?, onSelect: (UtilityType?) -> Unit) {
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text(stringResource(R.string.meters_filter_all)) },
        )
        listOf(
            UtilityType.ELECTRICITY,
            UtilityType.WATER,
            UtilityType.GAS,
            UtilityType.HEAT,
            UtilityType.SOLAR,
        ).forEach { type ->
            FilterChip(
                selected = selected == type,
                onClick = { onSelect(if (selected == type) null else type) },
                label = { Text(stringResource(type.displayNameRes)) },
            )
        }
    }
}

@Composable
private fun MetersEmptyStateCard(onAddMeter: () -> Unit, onLoadSampleHome: () -> Unit) {
    SwissHairlineCard {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Icon(
                imageVector = Icons.Default.ElectricMeter,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            )
            Text(
                text = stringResource(R.string.meters_empty_title),
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = stringResource(R.string.meters_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onAddMeter,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.meters_add_btn), textAlign = TextAlign.Center, maxLines = 2)
                }
                OutlinedButton(
                    onClick = onLoadSampleHome,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.meters_sample_home_btn), textAlign = TextAlign.Center, maxLines = 2)
                }
            }
        }
    }
}

@Composable
private fun MeterLedgerCard(
    snapshot: MeterAnalyticsSnapshot,
    currencyCode: String,
    tier: AppTier,
    onClick: () -> Unit,
    onQuickLog: () -> Unit,
    onScanOcr: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val meter = snapshot.meter
    val accent = MeterLensPalette.utilityAccent(meter.utilityType, isDark)
    val accentText = MeterLensPalette.utilityTextAccent(meter.utilityType, isDark)
    val latestVal = snapshot.latestReading?.value ?: 0.0
    val formattedReading =
        SevenSegmentAndDrumClassifier.formatValueForDisplay(
            value = latestVal,
            dialDigits = meter.dialDigits,
            decimalPlaces = meter.decimalPlaces,
        )

    SwissHairlineCard(
        modifier = Modifier.clickable(onClick = onClick),
        accentStripeColor = accent,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MeterCardHeaderRow(
                snapshot = snapshot,
                accent = accent,
                tier = tier,
            )
            RollingCounterDrum(
                formattedValue = formattedReading,
                accentColor = accentText,
                unitLabel = meter.unit.symbol,
                compact = true,
            )
            MeterCardMetricsRow(
                snapshot = snapshot,
                currencyCode = currencyCode,
                accentText = accentText,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onQuickLog,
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
                    Text(
                        text = stringResource(
                            if (tier == AppTier.PRO) R.string.meters_scan_ocr_btn else R.string.meters_ocr_pro_btn,
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                }
            }
        }
    }
}

@Composable
private fun MeterCardHeaderRow(
    snapshot: MeterAnalyticsSnapshot,
    accent: androidx.compose.ui.graphics.Color,
    tier: AppTier,
) {
    val meter = snapshot.meter
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = meter.name, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                UtilityTypeBadge(meter.utilityType)
                if (tier == AppTier.PRO && snapshot.anomaly.severity != AnomalySeverity.NORMAL) {
                    AnomalyStatusPill(
                        severity = snapshot.anomaly.severity,
                        text = stringResource(snapshot.anomaly.severity.labelRes),
                    )
                }
            }
        }
        Box(modifier = Modifier.width(82.dp).height(34.dp)) {
            UtilitySparklineCanvas(
                values = snapshot.intervals.map { it.dailyBurnRate },
                baseline = snapshot.baselineDailyRate,
                accentColor = accent,
                hasAnomaly = tier == AppTier.PRO && snapshot.anomaly.severity != AnomalySeverity.NORMAL,
            )
        }
    }
}

@Composable
private fun MeterCardMetricsRow(
    snapshot: MeterAnalyticsSnapshot,
    currencyCode: String,
    accentText: androidx.compose.ui.graphics.Color,
) {
    val meter = snapshot.meter
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        val burnStr =
            if (snapshot.intervals.isEmpty()) {
                stringResource(R.string.meters_no_burn_rate)
            } else {
                val rateFormatted = String.format(Locale.US, "%.2f", snapshot.currentDailyBurnRate)
                stringResource(R.string.meters_burn_rate_format, rateFormatted, meter.unit.symbol)
            }
        val estStr =
            snapshot.monthlyForecast?.let {
                stringResource(
                    R.string.meters_est_bill_format,
                    TariffCalculator.formatCurrencyCents(it.totalCents, currencyCode),
                )
            } ?: stringResource(R.string.meters_no_tariff)
        Text(
            text = burnStr,
            style = MaterialTheme.typography.labelMedium.merge(TabularReadoutStyle),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = estStr,
            style = MaterialTheme.typography.labelMedium.merge(TabularReadoutStyle),
            color = accentText,
        )
    }
}
