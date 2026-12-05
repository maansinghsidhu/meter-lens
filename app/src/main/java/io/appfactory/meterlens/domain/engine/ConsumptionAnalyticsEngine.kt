package io.appfactory.meterlens.domain.engine

import io.appfactory.meterlens.domain.model.MeterAnalyticsSnapshot
import io.appfactory.meterlens.domain.model.MeterReading
import io.appfactory.meterlens.domain.model.MonthlyConsumptionBucket
import io.appfactory.meterlens.domain.model.ReadingDeltaInterval
import io.appfactory.meterlens.domain.model.UtilityMeter
import io.appfactory.meterlens.domain.model.UtilityTariff
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.max
import kotlin.math.pow

data class AnalyticsTimeContext(
    val nowMs: Long = System.currentTimeMillis(),
    val zoneId: ZoneId = ZoneId.systemDefault(),
)

object ConsumptionAnalyticsEngine {
    private const val MILLIS_PER_DAY = 86_400_000.0
    private const val MIN_DAYS_SPAN = 1.0 / 24.0
    private const val AVERAGE_MONTH_DAYS = 30.4375
    private const val MAX_BUCKET_LOOKBACK_MONTHS = 23L

    fun analyzeMeter(
        meter: UtilityMeter,
        readings: List<MeterReading>,
        tariff: UtilityTariff?,
        allowProMultiTier: Boolean,
        timeContext: AnalyticsTimeContext = AnalyticsTimeContext(),
    ): MeterAnalyticsSnapshot = analyzeMeterWithContext(
        meter = meter,
        readings = readings,
        tariff = tariff,
        allowProMultiTier = allowProMultiTier,
        timeContext = timeContext,
    )

    private fun analyzeMeterWithContext(
        meter: UtilityMeter,
        readings: List<MeterReading>,
        tariff: UtilityTariff?,
        allowProMultiTier: Boolean,
        timeContext: AnalyticsTimeContext,
    ): MeterAnalyticsSnapshot {
        val sorted = readings.filter { it.meterId == meter.id }.sortedBy { it.recordedAtMs }
        val intervals = buildIntervals(meter, sorted)
        val monthlyBuckets =
            buildMonthlyBuckets(meter, intervals, tariff, allowProMultiTier, timeContext.zoneId)
        val anomaly = AnomalyDetectorEngine.assess(meter, intervals, tariff, timeContext.zoneId)

        val latest = sorted.lastOrNull()
        val previous = if (sorted.size >= 2) sorted[sorted.size - 2] else null
        val latestInterval = intervals.lastOrNull()
        val currentDailyRate = latestInterval?.dailyBurnRate ?: 0.0
        val currentSecondaryDailyRate = latestInterval?.secondaryDailyRate ?: 0.0

        val currentYm = YearMonth.from(Instant.ofEpochMilli(timeContext.nowMs).atZone(timeContext.zoneId))
        val daysInMonth = currentYm.lengthOfMonth().toDouble()
        val projectedMonthlyUnits = currentDailyRate * daysInMonth
        val projectedMonthlyExportUnits = currentSecondaryDailyRate * daysInMonth

        val monthlyForecast =
            tariff?.let { activeTariff ->
                TariffCalculator.calculateBill(
                    usage = TariffUsage(projectedMonthlyUnits, projectedMonthlyExportUnits, daysInMonth),
                    tariff = activeTariff,
                    registerMode = meter.registerMode,
                    allowProMultiTier = allowProMultiTier,
                )
            }

        val currentCycleCostCents =
            computeCurrentCycleCost(meter, intervals, tariff, allowProMultiTier, timeContext)

        return MeterAnalyticsSnapshot(
            meter = meter,
            latestReading = latest,
            previousReading = previous,
            lastDeltaUnits = latestInterval?.deltaUnits ?: 0.0,
            currentDailyBurnRate = currentDailyRate,
            currentSecondaryDailyRate = currentSecondaryDailyRate,
            baselineDailyRate = anomaly.baselineDailyRate,
            projectedMonthlyUnits = projectedMonthlyUnits,
            projectedMonthlyExportUnits = projectedMonthlyExportUnits,
            monthlyForecast = monthlyForecast,
            currentCycleCostCents = currentCycleCostCents,
            intervals = intervals,
            monthlyBuckets = monthlyBuckets,
            anomaly = anomaly,
        )
    }

    fun buildIntervals(meter: UtilityMeter, sortedReadings: List<MeterReading>): List<ReadingDeltaInterval> {
        if (sortedReadings.size < 2) return emptyList()
        val integerDigits = max(1, meter.dialDigits - meter.decimalPlaces)
        val odometerCapacity = 10.0.pow(integerDigits)

        val list = mutableListOf<ReadingDeltaInterval>()
        for (i in 1 until sortedReadings.size) {
            val prev = sortedReadings[i - 1]
            val curr = sortedReadings[i]
            val rawDays = (curr.recordedAtMs - prev.recordedAtMs) / MILLIS_PER_DAY
            val daysSpan = max(MIN_DAYS_SPAN, rawDays)
            val (delta, rolloverAdjusted) =
                computeRegisterDelta(prev.value, curr.value, curr.isResetRollover, odometerCapacity)
            val secDelta =
                if (curr.secondaryValue != null && prev.secondaryValue != null) {
                    computeRegisterDelta(
                        prev.secondaryValue,
                        curr.secondaryValue,
                        curr.isResetRollover,
                        odometerCapacity,
                    ).first
                } else {
                    0.0
                }
            list +=
                ReadingDeltaInterval(
                    startMs = prev.recordedAtMs,
                    endMs = curr.recordedAtMs,
                    fromReadingId = prev.id,
                    toReadingId = curr.id,
                    deltaUnits = delta,
                    secondaryDeltaUnits = secDelta,
                    daysSpan = daysSpan,
                    dailyBurnRate = delta / daysSpan,
                    secondaryDailyRate = secDelta / daysSpan,
                    isRolloverAdjusted = rolloverAdjusted,
                )
        }
        return list
    }

    private fun computeRegisterDelta(
        prevValue: Double,
        currValue: Double,
        isResetRollover: Boolean,
        odometerCapacity: Double,
    ): Pair<Double, Boolean> {
        val looksLikeWrap =
            odometerCapacity > 10.0 &&
                prevValue >= odometerCapacity * 0.7 &&
                currValue <= odometerCapacity * 0.3
        return when {
            currValue >= prevValue -> (currValue - prevValue) to false
            isResetRollover -> max(0.0, currValue) to true
            looksLikeWrap -> ((odometerCapacity - prevValue) + currValue) to true
            else -> 0.0 to false
        }
    }

    private fun buildMonthlyBuckets(
        meter: UtilityMeter,
        intervals: List<ReadingDeltaInterval>,
        tariff: UtilityTariff?,
        allowProMultiTier: Boolean,
        zoneId: ZoneId,
    ): List<MonthlyConsumptionBucket> {
        if (intervals.isEmpty()) return emptyList()
        val unitAccumulator = sortedMapOf<YearMonth, Triple<Double, Double, Double>>()
        val latestEndMs = intervals.maxOf { it.endMs }
        val latestYm = YearMonth.from(Instant.ofEpochMilli(latestEndMs).atZone(zoneId))
        val minWindowStartMs =
            latestYm
                .minusMonths(MAX_BUCKET_LOOKBACK_MONTHS)
                .atDay(1)
                .atStartOfDay(zoneId)
                .toInstant()
                .toEpochMilli()

        for (interval in intervals) {
            if (interval.endMs <= minWindowStartMs) continue
            val totalMillis = max(1L, interval.endMs - interval.startMs).toDouble()
            var cursorMs = maxOf(interval.startMs, minWindowStartMs)
            while (cursorMs < interval.endMs) {
                val ym = YearMonth.from(Instant.ofEpochMilli(cursorMs).atZone(zoneId))
                val nextMonthStartMs = ym.plusMonths(1).atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
                val sliceEndMs = minOf(interval.endMs, nextMonthStartMs)
                val sliceFraction = (sliceEndMs - cursorMs) / totalMillis
                val existing = unitAccumulator[ym] ?: Triple(0.0, 0.0, 0.0)
                unitAccumulator[ym] =
                    Triple(
                        existing.first + interval.deltaUnits * sliceFraction,
                        existing.second + interval.secondaryDeltaUnits * sliceFraction,
                        existing.third + interval.daysSpan * sliceFraction,
                    )
                if (sliceEndMs <= cursorMs) break
                cursorMs = sliceEndMs
            }
        }

        return unitAccumulator.entries.toList().takeLast(12).map { (ym, totals) ->
            val costCents =
                tariff?.let { activeTariff ->
                    TariffCalculator.calculateBill(
                        usage = TariffUsage(totals.first, totals.second, totals.third),
                        tariff = activeTariff,
                        registerMode = meter.registerMode,
                        allowProMultiTier = allowProMultiTier,
                    ).totalCents
                } ?: 0L
            MonthlyConsumptionBucket(
                yearMonth = ym.toString(),
                label = ym.month.getDisplayName(TextStyle.SHORT, Locale.US),
                totalUnits = totals.first,
                secondaryUnits = totals.second,
                estimatedCostCents = costCents,
                daysCovered = totals.third,
            )
        }
    }

    private fun computeCurrentCycleCost(
        meter: UtilityMeter,
        intervals: List<ReadingDeltaInterval>,
        tariff: UtilityTariff?,
        allowProMultiTier: Boolean,
        timeContext: AnalyticsTimeContext,
    ): Long {
        if (tariff == null || intervals.isEmpty()) return 0L
        val cycleDay = tariff.billingCycleStartDay.coerceIn(1, 28)
        val today = Instant.ofEpochMilli(timeContext.nowMs).atZone(timeContext.zoneId).toLocalDate()
        val cycleStartDate =
            if (today.dayOfMonth >= cycleDay) {
                today.withDayOfMonth(cycleDay)
            } else {
                today.minusMonths(1).withDayOfMonth(cycleDay)
            }
        val cycleStartMs = cycleStartDate.atStartOfDay(timeContext.zoneId).toInstant().toEpochMilli()

        var cycleUnits = 0.0
        var cycleSecondary = 0.0
        var cycleDays = 0.0
        intervals
            .filter { it.endMs > cycleStartMs }
            .forEach { interval ->
                val overlapStart = maxOf(interval.startMs, cycleStartMs)
                val overlapEnd = minOf(interval.endMs, timeContext.nowMs)
                if (overlapEnd > overlapStart) {
                    val totalMillis = max(1L, interval.endMs - interval.startMs).toDouble()
                    val fraction = (overlapEnd - overlapStart) / totalMillis
                    cycleUnits += interval.deltaUnits * fraction
                    cycleSecondary += interval.secondaryDeltaUnits * fraction
                    cycleDays += interval.daysSpan * fraction
                }
            }
        val effectiveDays =
            max(cycleDays, (timeContext.nowMs - cycleStartMs) / MILLIS_PER_DAY).coerceAtMost(AVERAGE_MONTH_DAYS)
        return TariffCalculator.calculateBill(
            usage = TariffUsage(cycleUnits, cycleSecondary, effectiveDays),
            tariff = tariff,
            registerMode = meter.registerMode,
            allowProMultiTier = allowProMultiTier,
        ).totalCents
    }
}
