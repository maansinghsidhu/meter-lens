package io.appfactory.meterlens.domain.engine

import io.appfactory.meterlens.domain.model.BillForecastResult
import io.appfactory.meterlens.domain.model.MeterRegisterMode
import io.appfactory.meterlens.domain.model.TariffBlock
import io.appfactory.meterlens.domain.model.TariffBreakdownLine
import io.appfactory.meterlens.domain.model.TariffModelType
import io.appfactory.meterlens.domain.model.UtilityTariff
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToLong

data class TariffUsage(val units: Double, val secondaryUnits: Double = 0.0, val days: Double)

object TariffCalculator {
    private fun safeNonNegative(value: Double): Double = if (value.isFinite() && value > 0.0) value else 0.0

    fun calculateBill(
        usage: TariffUsage,
        tariff: UtilityTariff,
        registerMode: MeterRegisterMode,
        allowProMultiTier: Boolean,
    ): BillForecastResult {
        val safeUnits = safeNonNegative(usage.units)
        val safeSecondary = safeNonNegative(usage.secondaryUnits)
        val safeDays = safeNonNegative(usage.days)
        val safeStandingRate = safeNonNegative(tariff.standingChargePerDayCents)
        val safeExportRate = safeNonNegative(tariff.solarExportCreditCents)
        val standingCents = (safeDays * safeStandingRate).roundToLong()

        val lines = mutableListOf<TariffBreakdownLine>()
        val usageCents =
            when (tariff.modelType) {
                TariffModelType.FLAT -> computeFlat(safeUnits, tariff, lines)
                TariffModelType.DUAL_DAY_NIGHT ->
                    computeDual(safeUnits, safeSecondary, tariff, registerMode, lines)
                TariffModelType.MULTI_TIER_TOU ->
                    if (allowProMultiTier) {
                        computeMultiTierTou(safeUnits, tariff, lines)
                    } else {
                        computeFlat(safeUnits, tariff, lines)
                    }
            }

        if (standingCents > 0L) {
            lines +=
                TariffBreakdownLine(
                    label = "Standing Charge (${formatDays(safeDays)}d)",
                    units = safeDays,
                    rateCentsPerUnit = safeStandingRate,
                    amountCents = standingCents,
                )
        }

        val exportCreditCents =
            if (registerMode == MeterRegisterMode.SOLAR_NET && safeSecondary > 0.0 && safeExportRate > 0.0) {
                val credit = (safeSecondary * safeExportRate).roundToLong()
                lines +=
                    TariffBreakdownLine(
                        label = "Solar Export Credit",
                        units = safeSecondary,
                        rateCentsPerUnit = -safeExportRate,
                        amountCents = -credit,
                    )
                credit
            } else {
                0L
            }

        val totalCents = usageCents + standingCents - exportCreditCents
        val dailyCostCents =
            if (safeDays > 0.0) {
                (totalCents / safeDays).roundToLong()
            } else {
                0L
            }

        return BillForecastResult(
            currencyCode = tariff.currencyCode,
            usageCostCents = usageCents,
            standingChargeCents = standingCents,
            exportCreditCents = exportCreditCents,
            totalCents = totalCents,
            dailyCostCents = dailyCostCents,
            lines = lines,
        )
    }

    private fun computeFlat(units: Double, tariff: UtilityTariff, lines: MutableList<TariffBreakdownLine>): Long {
        val rate = safeNonNegative(tariff.ratePerUnitCents)
        val cents = (units * rate).roundToLong()
        lines +=
            TariffBreakdownLine(
                label = "Standard Rate",
                units = units,
                rateCentsPerUnit = rate,
                amountCents = cents,
            )
        return cents
    }

    private fun computeDual(
        units: Double,
        secondaryUnits: Double,
        tariff: UtilityTariff,
        registerMode: MeterRegisterMode,
        lines: MutableList<TariffBreakdownLine>,
    ): Long {
        val dayUnits: Double
        val nightUnits: Double
        if (registerMode == MeterRegisterMode.DUAL_DAY_NIGHT && secondaryUnits > 0.0) {
            dayUnits = units
            nightUnits = secondaryUnits
        } else {
            val rawShare = tariff.defaultDayShare
            val dayShare = if (rawShare.isFinite()) rawShare.coerceIn(0.0, 1.0) else 0.65
            dayUnits = units * dayShare
            nightUnits = units * (1.0 - dayShare)
        }
        val dayRate = safeNonNegative(tariff.ratePerUnitCents)
        val nightRate = safeNonNegative(tariff.nightRatePerUnitCents)
        val dayCents = (dayUnits * dayRate).roundToLong()
        val nightCents = (nightUnits * nightRate).roundToLong()
        lines += TariffBreakdownLine("Day / Peak", dayUnits, dayRate, dayCents)
        lines += TariffBreakdownLine("Night / Off-Peak", nightUnits, nightRate, nightCents)
        return dayCents + nightCents
    }

    private fun computeMultiTierTou(
        units: Double,
        tariff: UtilityTariff,
        lines: MutableList<TariffBreakdownLine>,
    ): Long = when {
        tariff.blocks.isNotEmpty() ->
            computeBlocks(units, tariff.blocks, tariff.ratePerUnitCents, lines)
        tariff.touWindows.isNotEmpty() -> {
            val totalShare = tariff.touWindows.sumOf { safeNonNegative(it.estimatedShare) }
            val normalizer = if (totalShare > 0.0) totalShare else tariff.touWindows.size.toDouble()
            var sumCents = 0L
            for (window in tariff.touWindows) {
                val share =
                    if (totalShare > 0.0) {
                        safeNonNegative(window.estimatedShare) / normalizer
                    } else {
                        1.0 / normalizer
                    }
                val sliceUnits = units * share
                val rate = safeNonNegative(window.ratePerUnitCents)
                val sliceCents = (sliceUnits * rate).roundToLong()
                lines += TariffBreakdownLine(window.label, sliceUnits, rate, sliceCents)
                sumCents += sliceCents
            }
            sumCents
        }
        else -> computeFlat(units, tariff, lines)
    }

    private fun computeBlocks(
        totalUnits: Double,
        blocks: List<TariffBlock>,
        fallbackRateCents: Double,
        lines: MutableList<TariffBreakdownLine>,
    ): Long {
        var remaining = totalUnits
        var sumCents = 0L
        for (block in blocks) {
            if (remaining <= 0.0) break
            val capacity = block.limitUnits?.let { safeNonNegative(it) } ?: remaining
            val slice = min(remaining, capacity)
            val rate = safeNonNegative(block.ratePerUnitCents)
            val sliceCents = (slice * rate).roundToLong()
            lines += TariffBreakdownLine(block.label, slice, rate, sliceCents)
            sumCents += sliceCents
            remaining -= slice
        }
        if (remaining > 0.0) {
            val rate = safeNonNegative(blocks.lastOrNull()?.ratePerUnitCents ?: fallbackRateCents)
            val extraCents = (remaining * rate).roundToLong()
            lines += TariffBreakdownLine("Overflow Tier", remaining, rate, extraCents)
            sumCents += extraCents
        }
        return sumCents
    }

    private fun formatDays(days: Double): String = if (days % 1.0 == 0.0) {
        days.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", days)
    }

    fun formatCurrencyCents(cents: Long, currencyCode: String): String {
        val formatter = NumberFormat.getCurrencyInstance(Locale.US)
        runCatching {
            formatter.currency = Currency.getInstance(currencyCode.uppercase(Locale.US))
        }
        return formatter.format(cents / 100.0)
    }

    fun formatUnitRateCents(centsPerUnit: Double, currencyCode: String): String {
        val symbol =
            runCatching { Currency.getInstance(currencyCode.uppercase(Locale.US)).symbol }
                .getOrDefault("$")
        val safeRate = safeNonNegative(centsPerUnit)
        return String.format(Locale.US, "%s%.3f", symbol, safeRate / 100.0)
    }
}
