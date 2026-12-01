package io.appfactory.meterlens.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.appfactory.meterlens.domain.engine.TariffCalculator
import io.appfactory.meterlens.domain.model.AnomalySeverity
import io.appfactory.meterlens.domain.model.ChartBarPoint
import io.appfactory.meterlens.domain.model.UtilityTariff
import io.appfactory.meterlens.platform.AppTier
import io.appfactory.meterlens.ui.components.AnomalyStatusPill
import io.appfactory.meterlens.ui.components.SwissHairlineCard
import io.appfactory.meterlens.ui.components.UtilityConsumptionChartCanvas
import io.appfactory.meterlens.ui.components.UtilityTypeBadge
import io.appfactory.meterlens.ui.theme.TabularReadoutStyle
import io.appfactory.meterlens.ui.viewmodel.MeterLensUiState
import java.util.Locale

@Composable
fun AnalyticsScreen(
    state: MeterLensUiState,
    onOpenMeter: (String) -> Unit,
    onCreateTariff: () -> Unit,
    onEditTariff: (UtilityTariff) -> Unit,
    onDeleteTariff: (String) -> Unit,
    onUnlockProPreview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currency = state.settings.currencyCode
    val costPoints = remember(state.snapshots, currency, state.tier) { buildCostPoints(state, currency) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { AnomalyRadarSection(state = state, onOpenMeter = onOpenMeter, onUnlockProPreview = onUnlockProPreview) }
        if (costPoints.isNotEmpty()) {
            item { CostDistributionCard(costPoints = costPoints, currency = currency) }
        }
        item { TariffStudioHeader(tariffCount = state.tariffs.size, onCreateTariff = onCreateTariff) }
        if (state.tariffs.isEmpty()) {
            item {
                SwissHairlineCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "No tariffs configured yet. Create a Flat, Dual Day/Night, or Multi-Tier TOU plan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(onClick = onCreateTariff) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Create Tariff")
                        }
                    }
                }
            }
        } else {
            items(state.tariffs, key = { it.id }) { tariff ->
                TariffPlanCard(
                    tariff = tariff,
                    currencyCode = currency,
                    onEdit = { onEditTariff(tariff) },
                    onDelete = { onDeleteTariff(tariff.id) },
                )
            }
        }
    }
}

private fun buildCostPoints(state: MeterLensUiState, currency: String): List<ChartBarPoint> =
    state.snapshots.map { snap ->
        val est = snap.monthlyForecast?.totalCents ?: 0L
        ChartBarPoint(
            label = snap.meter.name.take(8),
            value = est / 100.0,
            secondaryLabel = TariffCalculator.formatCurrencyCents(est, currency) + "/mo",
            isAnomaly = state.tier == AppTier.PRO && snap.anomaly.severity != AnomalySeverity.NORMAL,
        )
    }

@Composable
private fun CostDistributionCard(costPoints: List<ChartBarPoint>, currency: String) {
    SwissHairlineCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Monthly Bill Distribution by Meter", style = MaterialTheme.typography.titleMedium)
            UtilityConsumptionChartCanvas(
                points = costPoints,
                baselineValue = null,
                unitLabel = currency,
                accentColor = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun TariffStudioHeader(tariffCount: Int, onCreateTariff: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Tariff Studio ($tariffCount)",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        OutlinedButton(onClick = onCreateTariff) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("New Tariff")
        }
    }
}

@Composable
private fun AnomalyRadarSection(
    state: MeterLensUiState,
    onOpenMeter: (String) -> Unit,
    onUnlockProPreview: () -> Unit,
) {
    SwissHairlineCard(accentStripeColor = MaterialTheme.colorScheme.secondary) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Water Leak & Standby Anomaly Radar", style = MaterialTheme.typography.titleMedium)
            if (state.tier != AppTier.PRO) {
                Text(
                    text =
                    "Pro rolling-baseline & seasonal MAD anomaly detector catches silent toilet leaks, " +
                        "stuck heaters, and runaway standby loads automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = onUnlockProPreview) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Enable Pro Preview to Scan")
                }
            } else if (state.snapshots.isEmpty()) {
                Text(
                    text = "Add meters or load Sample Home to monitor baseline vs burn anomalies.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val ranked =
                    state.snapshots.sortedByDescending {
                        when (it.anomaly.severity) {
                            AnomalySeverity.CRITICAL -> 2
                            AnomalySeverity.WATCH -> 1
                            AnomalySeverity.NORMAL -> 0
                        }
                    }
                ranked.forEach { snap ->
                    AnomalyRadarCardItem(
                        anomaly = snap.anomaly,
                        onClick = { onOpenMeter(snap.meter.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AnomalyRadarCardItem(
    anomaly: io.appfactory.meterlens.domain.model.AnomalyAssessment,
    onClick: () -> Unit,
) {
    Surface(
        modifier =
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = anomaly.meterName,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                AnomalyStatusPill(anomaly.severity, anomaly.severity.label)
            }
            Text(anomaly.headline, style = MaterialTheme.typography.labelMedium)
            Text(
                text =
                String.format(
                    Locale.US,
                    "Now: %.2f %s/d · Baseline: %.2f %s/d",
                    anomaly.currentDailyRate,
                    anomaly.unit.symbol,
                    anomaly.baselineDailyRate,
                    anomaly.unit.symbol,
                ),
                style = MaterialTheme.typography.labelSmall.merge(TabularReadoutStyle),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TariffPlanCard(tariff: UtilityTariff, currencyCode: String, onEdit: () -> Unit, onDelete: () -> Unit) {
    SwissHairlineCard {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(tariff.name, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UtilityTypeBadge(tariff.utilityType)
                    Text(
                        text = tariff.modelType.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val rateLabel = TariffCalculator.formatUnitRateCents(tariff.ratePerUnitCents, currencyCode)
                val standingLabel =
                    TariffCalculator.formatUnitRateCents(tariff.standingChargePerDayCents, currencyCode)
                Text(
                    text = "Base $rateLabel/${tariff.unit.symbol} · Standing $standingLabel/day",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Edit tariff")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete tariff")
            }
        }
    }
}
