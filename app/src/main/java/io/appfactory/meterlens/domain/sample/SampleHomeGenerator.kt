package io.appfactory.meterlens.domain.sample

import io.appfactory.meterlens.domain.model.CaptureMethod
import io.appfactory.meterlens.domain.model.MeterDisplayStyle
import io.appfactory.meterlens.domain.model.MeterReading
import io.appfactory.meterlens.domain.model.MeterRegisterMode
import io.appfactory.meterlens.domain.model.MeterUnit
import io.appfactory.meterlens.domain.model.TariffBlock
import io.appfactory.meterlens.domain.model.TariffModelType
import io.appfactory.meterlens.domain.model.TouWindow
import io.appfactory.meterlens.domain.model.UtilityMeter
import io.appfactory.meterlens.domain.model.UtilityTariff
import io.appfactory.meterlens.domain.model.UtilityType

data class SampleHomeDataset(
    val tariffs: List<UtilityTariff>,
    val meters: List<UtilityMeter>,
    val readings: List<MeterReading>,
)

object SampleHomeGenerator {
    private const val DAY_MS = 86_400_000L

    fun buildSampleDataset(nowMs: Long = System.currentTimeMillis(), currencyCode: String = "USD"): SampleHomeDataset {
        val tariffs = buildTariffs(nowMs, currencyCode)
        val meters = buildMeters(nowMs)
        val readings = buildReadings(nowMs)
        return SampleHomeDataset(tariffs = tariffs, meters = meters, readings = readings)
    }

    private fun buildTariffs(nowMs: Long, currencyCode: String): List<UtilityTariff> = listOf(
        UtilityTariff(
            id = "tariff-elec-tou",
            name = "Residential TOU Electric",
            utilityType = UtilityType.ELECTRICITY,
            unit = MeterUnit.KWH,
            currencyCode = currencyCode,
            modelType = TariffModelType.MULTI_TIER_TOU,
            ratePerUnitCents = 19.5,
            nightRatePerUnitCents = 11.0,
            defaultDayShare = 0.62,
            standingChargePerDayCents = 42.0,
            billingCycleStartDay = 1,
            touWindows =
            listOf(
                TouWindow("Peak (16:00–21:00)", 16, 21, true, 29.5, 0.28),
                TouWindow("Mid-Peak (07:00–16:00)", 7, 16, true, 18.0, 0.42),
                TouWindow("Off-Peak (21:00–07:00)", 21, 7, false, 11.2, 0.30),
            ),
            createdAtMs = nowMs - 150 * DAY_MS,
            updatedAtMs = nowMs,
        ),
        UtilityTariff(
            id = "tariff-water-tiered",
            name = "Municipal Tiered Water",
            utilityType = UtilityType.WATER,
            unit = MeterUnit.M3,
            currencyCode = currencyCode,
            modelType = TariffModelType.MULTI_TIER_TOU,
            ratePerUnitCents = 240.0,
            standingChargePerDayCents = 38.0,
            billingCycleStartDay = 1,
            blocks =
            listOf(
                TariffBlock("Tier 1 Baseline (0–12 m³)", 12.0, 215.0),
                TariffBlock("Tier 2 Standard (12–24 m³)", 12.0, 310.0),
                TariffBlock("Tier 3 Conservation (>24 m³)", null, 460.0),
            ),
            createdAtMs = nowMs - 150 * DAY_MS,
            updatedAtMs = nowMs,
        ),
        UtilityTariff(
            id = "tariff-gas-flat",
            name = "Standard Heating Gas",
            utilityType = UtilityType.GAS,
            unit = MeterUnit.M3,
            currencyCode = currencyCode,
            modelType = TariffModelType.FLAT,
            ratePerUnitCents = 94.0,
            standingChargePerDayCents = 30.0,
            billingCycleStartDay = 1,
            createdAtMs = nowMs - 150 * DAY_MS,
            updatedAtMs = nowMs,
        ),
        UtilityTariff(
            id = "tariff-solar-net",
            name = "Net-Metering Solar Feed-In",
            utilityType = UtilityType.SOLAR,
            unit = MeterUnit.KWH,
            currencyCode = currencyCode,
            modelType = TariffModelType.DUAL_DAY_NIGHT,
            ratePerUnitCents = 17.5,
            nightRatePerUnitCents = 12.0,
            defaultDayShare = 0.70,
            solarExportCreditCents = 10.5,
            standingChargePerDayCents = 28.0,
            billingCycleStartDay = 1,
            createdAtMs = nowMs - 150 * DAY_MS,
            updatedAtMs = nowMs,
        ),
    )

    private fun buildMeters(nowMs: Long): List<UtilityMeter> = listOf(
        UtilityMeter(
            id = "meter-main-elec",
            name = "Main Panel Electric",
            utilityType = UtilityType.ELECTRICITY,
            unit = MeterUnit.KWH,
            dialDigits = 6,
            decimalPlaces = 1,
            registerMode = MeterRegisterMode.SINGLE,
            displayStyle = MeterDisplayStyle.SEVEN_SEGMENT_LCD,
            activeTariffId = "tariff-elec-tou",
            pinnedToWidget = true,
            notes = "Smart 7-segment LCD panel in garage vestibule",
            createdAtMs = nowMs - 120 * DAY_MS,
            updatedAtMs = nowMs,
        ),
        UtilityMeter(
            id = "meter-basement-water",
            name = "Basement Water Main",
            utilityType = UtilityType.WATER,
            unit = MeterUnit.M3,
            dialDigits = 6,
            decimalPlaces = 2,
            registerMode = MeterRegisterMode.SINGLE,
            displayStyle = MeterDisplayStyle.MECHANICAL_DRUM,
            activeTariffId = "tariff-water-tiered",
            pinnedToWidget = true,
            notes = "Mechanical drum counter near street shutoff valve",
            createdAtMs = nowMs - 120 * DAY_MS,
            updatedAtMs = nowMs,
        ),
        UtilityMeter(
            id = "meter-boiler-gas",
            name = "Boiler Gas Supply",
            utilityType = UtilityType.GAS,
            unit = MeterUnit.M3,
            dialDigits = 6,
            decimalPlaces = 1,
            registerMode = MeterRegisterMode.SINGLE,
            displayStyle = MeterDisplayStyle.MECHANICAL_DRUM,
            activeTariffId = "tariff-gas-flat",
            pinnedToWidget = true,
            notes = "Exterior side-wall diaphragm gas meter",
            createdAtMs = nowMs - 120 * DAY_MS,
            updatedAtMs = nowMs,
        ),
        UtilityMeter(
            id = "meter-rooftop-solar",
            name = "Rooftop Solar Bidirectional",
            utilityType = UtilityType.SOLAR,
            unit = MeterUnit.KWH,
            dialDigits = 6,
            decimalPlaces = 1,
            registerMode = MeterRegisterMode.SOLAR_NET,
            displayStyle = MeterDisplayStyle.SEVEN_SEGMENT_LCD,
            activeTariffId = "tariff-solar-net",
            pinnedToWidget = false,
            notes = "Primary = grid import, Secondary = solar export feed-in",
            createdAtMs = nowMs - 120 * DAY_MS,
            updatedAtMs = nowMs,
        ),
    )

    private fun buildReadings(nowMs: Long): List<MeterReading> {
        val list = mutableListOf<MeterReading>()
        val elecSeries = listOf(120 to 14820.0, 90 to 15242.0, 60 to 15678.0, 30 to 16110.0, 2 to 16514.6)
        elecSeries.forEachIndexed { idx, (daysAgo, value) ->
            list += sampleReading(nowMs, SamplePoint("elec-$idx", "meter-main-elec", value, null, daysAgo, idx))
        }

        val waterSeries = listOf(120 to 412.10, 90 to 424.70, 60 to 437.30, 30 to 449.90, 6 to 459.98, 1 to 464.78)
        waterSeries.forEachIndexed { idx, (daysAgo, value) ->
            list += sampleReading(nowMs, SamplePoint("water-$idx", "meter-basement-water", value, null, daysAgo, idx))
        }

        val gasSeries = listOf(120 to 3180.0, 90 to 3255.0, 60 to 3331.0, 30 to 3412.5, 3 to 3485.2)
        gasSeries.forEachIndexed { idx, (daysAgo, value) ->
            list += sampleReading(nowMs, SamplePoint("gas-$idx", "meter-boiler-gas", value, null, daysAgo, idx))
        }

        val solarSeries =
            listOf(
                Triple(120, 4120.0, 2890.0),
                Triple(90, 4295.0, 3210.0),
                Triple(60, 4478.0, 3538.0),
                Triple(30, 4660.0, 3840.0),
                Triple(2, 4832.4, 4125.8),
            )
        solarSeries.forEachIndexed { idx, (daysAgo, imp, exp) ->
            list += sampleReading(nowMs, SamplePoint("solar-$idx", "meter-rooftop-solar", imp, exp, daysAgo, idx))
        }
        return list
    }

    private data class SamplePoint(
        val id: String,
        val meterId: String,
        val value: Double,
        val secondaryValue: Double?,
        val daysAgo: Int,
        val index: Int,
    )

    private fun sampleReading(nowMs: Long, pt: SamplePoint): MeterReading {
        val ts = nowMs - pt.daysAgo * DAY_MS
        return MeterReading(
            id = "read-${pt.id}",
            meterId = pt.meterId,
            value = pt.value,
            secondaryValue = pt.secondaryValue,
            recordedAtMs = ts,
            captureMethod = if (pt.index % 2 == 0) CaptureMethod.OCR_CAMERA else CaptureMethod.MANUAL,
            ocrConfidence = if (pt.index % 2 == 0) 0.94f else null,
            notes = if (pt.index == 0) "Initial commissioning baseline" else "",
            createdAtMs = ts,
            updatedAtMs = ts,
        )
    }
}
