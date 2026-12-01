package io.appfactory.meterlens.domain.engine

import io.appfactory.meterlens.domain.model.AnomalyAssessment
import io.appfactory.meterlens.domain.model.AnomalySeverity
import io.appfactory.meterlens.domain.model.ReadingDeltaInterval
import io.appfactory.meterlens.domain.model.UtilityMeter
import io.appfactory.meterlens.domain.model.UtilityTariff
import io.appfactory.meterlens.domain.model.UtilityType
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToLong

object AnomalyDetectorEngine {
    private const val MAD_TO_SIGMA = 1.4826
    private const val DAYS_PER_MONTH = 30.4375

    fun assess(
        meter: UtilityMeter,
        intervals: List<ReadingDeltaInterval>,
        tariff: UtilityTariff?,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): AnomalyAssessment {
        if (intervals.size < 2) {
            val latestRate = intervals.lastOrNull()?.dailyBurnRate ?: 0.0
            return AnomalyAssessment(
                meterId = meter.id,
                meterName = meter.name,
                utilityType = meter.utilityType,
                unit = meter.unit,
                severity = AnomalySeverity.NORMAL,
                headline = "Baseline building",
                explanation = "Log at least 3 readings across separate days to unlock leak & standby baselines.",
                currentDailyRate = latestRate,
                baselineDailyRate = latestRate,
                percentAboveBaseline = 0.0,
                excessUnitsPerDay = 0.0,
                projectedMonthlyWasteCents = 0L,
            )
        }

        val current = intervals.last()
        val history = intervals.dropLast(1)
        val historicalRates = history.map { max(0.0, it.dailyBurnRate) }
        val medianRate = median(historicalRates)
        val seasonalFactor = computeSeasonalFactor(meter.utilityType, current.endMs, zoneId)
        val adjustedBaseline = medianRate * seasonalFactor

        val deviations = historicalRates.map { abs(it - medianRate) }
        val mad = median(deviations)
        val robustSigma = max(mad * MAD_TO_SIGMA, max(adjustedBaseline * 0.08, 0.05))
        val excessPerDay = max(0.0, current.dailyBurnRate - adjustedBaseline)
        val zScore = if (adjustedBaseline > 0.0 || current.dailyBurnRate > 0.0) {
            (current.dailyBurnRate - adjustedBaseline) / robustSigma
        } else {
            0.0
        }
        val pctAbove =
            if (adjustedBaseline > 0.0001) {
                ((current.dailyBurnRate - adjustedBaseline) / adjustedBaseline) * 100.0
            } else if (current.dailyBurnRate > 0.05) {
                100.0
            } else {
                0.0
            }

        val severity = classifySeverity(meter.utilityType, pctAbove, zScore, current.dailyBurnRate)
        val rateCents = tariff?.ratePerUnitCents ?: 0.0
        val monthlyWasteCents =
            if (severity != AnomalySeverity.NORMAL && excessPerDay > 0.0 && rateCents > 0.0) {
                (excessPerDay * DAYS_PER_MONTH * rateCents).roundToLong()
            } else {
                0L
            }

        val (headline, explanation) =
            buildMessages(
                meter = meter,
                severity = severity,
                pctAbove = pctAbove,
                currentRate = current.dailyBurnRate,
                baselineRate = adjustedBaseline,
            )

        return AnomalyAssessment(
            meterId = meter.id,
            meterName = meter.name,
            utilityType = meter.utilityType,
            unit = meter.unit,
            severity = severity,
            headline = headline,
            explanation = explanation,
            currentDailyRate = current.dailyBurnRate,
            baselineDailyRate = adjustedBaseline,
            percentAboveBaseline = pctAbove,
            excessUnitsPerDay = excessPerDay,
            projectedMonthlyWasteCents = monthlyWasteCents,
        )
    }

    private fun classifySeverity(
        utilityType: UtilityType,
        pctAbove: Double,
        zScore: Double,
        currentRate: Double,
    ): AnomalySeverity {
        if (currentRate <= 0.0 || utilityType == UtilityType.SOLAR) {
            return AnomalySeverity.NORMAL
        }
        val watchPct = if (utilityType == UtilityType.WATER) 30.0 else 35.0
        val criticalPct = if (utilityType == UtilityType.WATER) 55.0 else 65.0
        return when {
            (pctAbove >= criticalPct && zScore >= 2.5) || pctAbove >= 90.0 -> AnomalySeverity.CRITICAL
            pctAbove >= watchPct && zScore >= 1.8 -> AnomalySeverity.WATCH
            else -> AnomalySeverity.NORMAL
        }
    }

    private fun buildMessages(
        meter: UtilityMeter,
        severity: AnomalySeverity,
        pctAbove: Double,
        currentRate: Double,
        baselineRate: Double,
    ): Pair<String, String> {
        val formattedCurrent = String.format(Locale.US, "%.2f", currentRate)
        val formattedBaseline = String.format(Locale.US, "%.2f", baselineRate)
        val formattedPct = String.format(Locale.US, "%.0f%%", max(0.0, pctAbove))
        val unitLabel = meter.unit.symbol
        return when (severity) {
            AnomalySeverity.CRITICAL -> {
                val title =
                    when (meter.utilityType) {
                        UtilityType.WATER -> "Possible Water Leak Detected"
                        UtilityType.GAS, UtilityType.HEAT -> "Abnormal Thermal / Pilot Surge"
                        else -> "High Standby / Runaway Load"
                    }
                val detail =
                    "Burn jumped $formattedPct above seasonal baseline " +
                        "($formattedCurrent vs $formattedBaseline $unitLabel/day). " +
                        if (meter.utilityType == UtilityType.WATER) {
                            "Check toilet flappers, outdoor spigots, and pipe pressure relief valves."
                        } else {
                            "Inspect space heaters, HVAC heat strips, or continuously running appliances."
                        }
                title to detail
            }
            AnomalySeverity.WATCH -> {
                val title = "Elevated Baseline Drift (+$formattedPct)"
                val detail =
                    "Current burn ($formattedCurrent $unitLabel/day) exceeds normal " +
                        "$formattedBaseline $unitLabel/day baseline. Log another check in 24h to confirm."
                title to detail
            }
            AnomalySeverity.NORMAL -> {
                "Within Expected Baseline" to
                    "Current $formattedCurrent $unitLabel/day tracks steady against " +
                    "$formattedBaseline $unitLabel/day baseline."
            }
        }
    }

    private fun computeSeasonalFactor(utilityType: UtilityType, epochMs: Long, zoneId: ZoneId): Double {
        if (utilityType == UtilityType.WATER || utilityType == UtilityType.OTHER) {
            return 1.0
        }
        val month = Instant.ofEpochMilli(epochMs).atZone(zoneId).monthValue
        // Peak thermal demand in Jan (month 1), trough in Jul (month 7)
        val seasonalWave = cos((month - 1) * 2.0 * PI / 12.0)
        val amplitude =
            when (utilityType) {
                UtilityType.GAS, UtilityType.HEAT -> 0.22
                UtilityType.ELECTRICITY -> 0.12
                UtilityType.SOLAR -> -0.25
                else -> 0.0
            }
        return max(0.65, 1.0 + amplitude * seasonalWave)
    }

    internal fun median(values: List<Double>): Double {
        if (values.isEmpty()) return 0.0
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 0) {
            (sorted[mid - 1] + sorted[mid]) / 2.0
        } else {
            sorted[mid]
        }
    }
}
