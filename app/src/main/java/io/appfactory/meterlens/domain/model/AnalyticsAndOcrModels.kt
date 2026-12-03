package io.appfactory.meterlens.domain.model

import androidx.annotation.StringRes
import io.appfactory.meterlens.R

data class ReadingDeltaInterval(
    val startMs: Long,
    val endMs: Long,
    val fromReadingId: String,
    val toReadingId: String,
    val deltaUnits: Double,
    val secondaryDeltaUnits: Double,
    val daysSpan: Double,
    val dailyBurnRate: Double,
    val secondaryDailyRate: Double,
    val isRolloverAdjusted: Boolean,
)

data class MonthlyConsumptionBucket(
    val yearMonth: String,
    val label: String,
    val totalUnits: Double,
    val secondaryUnits: Double,
    val estimatedCostCents: Long,
    val daysCovered: Double,
)

data class TariffBreakdownLine(
    val label: String,
    val units: Double,
    val rateCentsPerUnit: Double,
    val amountCents: Long,
)

data class BillForecastResult(
    val currencyCode: String,
    val usageCostCents: Long,
    val standingChargeCents: Long,
    val exportCreditCents: Long,
    val totalCents: Long,
    val dailyCostCents: Long,
    val lines: List<TariffBreakdownLine>,
)

enum class AnomalySeverity(val label: String) {
    NORMAL("Nominal"),
    WATCH("Elevated"),
    CRITICAL("Anomaly Alert"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                NORMAL -> R.string.anomaly_severity_normal
                WATCH -> R.string.anomaly_severity_watch
                CRITICAL -> R.string.anomaly_severity_critical
            }
}

data class AnomalyAssessment(
    val meterId: String,
    val meterName: String,
    val utilityType: UtilityType,
    val unit: MeterUnit,
    val severity: AnomalySeverity,
    val headline: String,
    val explanation: String,
    val currentDailyRate: Double,
    val baselineDailyRate: Double,
    val percentAboveBaseline: Double,
    val excessUnitsPerDay: Double,
    val projectedMonthlyWasteCents: Long,
)

data class MeterAnalyticsSnapshot(
    val meter: UtilityMeter,
    val latestReading: MeterReading?,
    val previousReading: MeterReading?,
    val lastDeltaUnits: Double,
    val currentDailyBurnRate: Double,
    val currentSecondaryDailyRate: Double,
    val baselineDailyRate: Double,
    val projectedMonthlyUnits: Double,
    val projectedMonthlyExportUnits: Double,
    val monthlyForecast: BillForecastResult?,
    val currentCycleCostCents: Long,
    val intervals: List<ReadingDeltaInterval>,
    val monthlyBuckets: List<MonthlyConsumptionBucket>,
    val anomaly: AnomalyAssessment,
)

data class NormalizedRect(val left: Float, val top: Float, val right: Float, val bottom: Float)

data class RecognizedDigit(
    val index: Int,
    val digit: Char,
    val confidence: Float,
    val isDecimal: Boolean,
    val alternatives: List<Char>,
    val box: NormalizedRect,
)

data class OcrCaptureResult(
    val digits: List<RecognizedDigit>,
    val parsedValue: Double?,
    val formattedValue: String,
    val overallConfidence: Float,
    val glareRiskScore: Float,
    val engineLabel: String,
    val displayStyle: MeterDisplayStyle,
)

data class ChartBarPoint(
    val label: String,
    val value: Double,
    val secondaryLabel: String = "",
    val isAnomaly: Boolean = false,
)
