package io.appfactory.meterlens.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.appfactory.meterlens.R
import io.appfactory.meterlens.domain.model.AnomalyAssessment
import io.appfactory.meterlens.domain.model.AnomalySeverity
import io.appfactory.meterlens.domain.model.UtilityType
import java.util.Locale
import kotlin.math.max

@Composable
fun localizedAnomalyHeadline(anomaly: AnomalyAssessment): String {
    if (anomaly.headline == "Baseline building") {
        return stringResource(R.string.anomaly_baseline_building_title)
    }
    return when (anomaly.severity) {
        AnomalySeverity.CRITICAL ->
            when (anomaly.utilityType) {
                UtilityType.WATER -> stringResource(R.string.anomaly_water_leak_title)
                UtilityType.GAS, UtilityType.HEAT -> stringResource(R.string.anomaly_thermal_surge_title)
                else -> stringResource(R.string.anomaly_standby_load_title)
            }
        AnomalySeverity.WATCH -> {
            val pctStr = String.format(Locale.US, "%.0f%%", max(0.0, anomaly.percentAboveBaseline))
            stringResource(R.string.anomaly_watch_title_format, pctStr)
        }
        AnomalySeverity.NORMAL -> stringResource(R.string.anomaly_normal_title)
    }
}

@Composable
fun localizedAnomalyExplanation(anomaly: AnomalyAssessment): String {
    if (anomaly.headline == "Baseline building") {
        return stringResource(R.string.anomaly_baseline_building_body)
    }
    val curStr = String.format(Locale.US, "%.2f", anomaly.currentDailyRate)
    val baseStr = String.format(Locale.US, "%.2f", anomaly.baselineDailyRate)
    val pctStr = String.format(Locale.US, "%.0f%%", max(0.0, anomaly.percentAboveBaseline))
    val unit = anomaly.unit.symbol
    return when (anomaly.severity) {
        AnomalySeverity.CRITICAL ->
            if (anomaly.utilityType == UtilityType.WATER) {
                stringResource(R.string.anomaly_critical_water_body_format, pctStr, curStr, baseStr, unit)
            } else {
                stringResource(R.string.anomaly_critical_other_body_format, pctStr, curStr, baseStr, unit)
            }
        AnomalySeverity.WATCH -> stringResource(R.string.anomaly_watch_body_format, curStr, unit, baseStr)
        AnomalySeverity.NORMAL -> stringResource(R.string.anomaly_normal_body_format, curStr, unit, baseStr)
    }
}

@Composable
fun localizedTariffLineLabel(rawLabel: String): String = when {
    rawLabel == "Standard Rate" -> stringResource(R.string.tariff_line_standard_rate)
    rawLabel == "Day / Peak" -> stringResource(R.string.tariff_line_day_peak)
    rawLabel == "Night / Off-Peak" -> stringResource(R.string.tariff_line_night_offpeak)
    rawLabel == "Solar Export Credit" -> stringResource(R.string.tariff_line_solar_export)
    rawLabel == "Overflow Tier" -> stringResource(R.string.tariff_line_overflow_tier)
    rawLabel.startsWith("Standing Charge (") && rawLabel.endsWith("d)") -> {
        val days = rawLabel.removePrefix("Standing Charge (").removeSuffix("d)")
        stringResource(R.string.tariff_line_standing_charge_format, days)
    }
    else -> rawLabel
}
