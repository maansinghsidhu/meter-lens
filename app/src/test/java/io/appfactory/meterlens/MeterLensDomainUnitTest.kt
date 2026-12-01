package io.appfactory.meterlens

import io.appfactory.meterlens.domain.engine.AnalyticsTimeContext
import io.appfactory.meterlens.domain.engine.AnomalyDetectorEngine
import io.appfactory.meterlens.domain.engine.ConsumptionAnalyticsEngine
import io.appfactory.meterlens.domain.engine.EcasCsvCodec
import io.appfactory.meterlens.domain.engine.JsonBackupCodec
import io.appfactory.meterlens.domain.engine.SevenSegmentAndDrumClassifier
import io.appfactory.meterlens.domain.engine.SyntheticMeterRenderer
import io.appfactory.meterlens.domain.engine.TariffCalculator
import io.appfactory.meterlens.domain.engine.TariffUsage
import io.appfactory.meterlens.domain.model.AnomalySeverity
import io.appfactory.meterlens.domain.model.CaptureMethod
import io.appfactory.meterlens.domain.model.MeterDisplayStyle
import io.appfactory.meterlens.domain.model.MeterReading
import io.appfactory.meterlens.domain.model.MeterRegisterMode
import io.appfactory.meterlens.domain.model.MeterUnit
import io.appfactory.meterlens.domain.model.ReadingDeltaInterval
import io.appfactory.meterlens.domain.model.TariffBlock
import io.appfactory.meterlens.domain.model.TariffModelType
import io.appfactory.meterlens.domain.model.TouWindow
import io.appfactory.meterlens.domain.model.UtilityMeter
import io.appfactory.meterlens.domain.model.UtilityTariff
import io.appfactory.meterlens.domain.model.UtilityType
import io.appfactory.meterlens.domain.sample.SampleHomeGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class MeterLensDomainUnitTest {
    private val utc = ZoneOffset.UTC

    @Test
    fun consumptionAnalytics_irregularIntervalsAndMonthlyProrationAcrossBoundary() {
        val meter = sampleMeter(id = "m-elec", utilityType = UtilityType.ELECTRICITY, unit = MeterUnit.KWH)
        val tariff = sampleTariff(id = "t-elec", modelType = TariffModelType.FLAT, rateCents = 20.0)
        val t1 = utcMillis(2026, 1, 21, 0)
        val t2 = utcMillis(2026, 2, 10, 0) // 20 days: 11 days in Jan, 9 days in Feb
        val t3 = utcMillis(2026, 2, 15, 0) // 5 days in Feb
        val readings =
            listOf(
                sampleReading("r1", meter.id, 100.0, t1),
                sampleReading("r2", meter.id, 300.0, t2),
                sampleReading("r3", meter.id, 375.0, t3),
            )

        val snapshot =
            ConsumptionAnalyticsEngine.analyzeMeter(
                meter = meter,
                readings = readings,
                tariff = tariff,
                allowProMultiTier = true,
                timeContext = AnalyticsTimeContext(nowMs = t3, zoneId = utc),
            )

        assertEquals(2, snapshot.intervals.size)
        assertEquals(20.0, snapshot.intervals[0].daysSpan, 0.001)
        assertEquals(10.0, snapshot.intervals[0].dailyBurnRate, 0.001)
        assertEquals(5.0, snapshot.intervals[1].daysSpan, 0.001)
        assertEquals(15.0, snapshot.intervals[1].dailyBurnRate, 0.001)

        val jan = snapshot.monthlyBuckets.first { it.yearMonth == "2026-01" }
        val feb = snapshot.monthlyBuckets.first { it.yearMonth == "2026-02" }
        assertEquals(110.0, jan.totalUnits, 0.01)
        assertEquals(165.0, feb.totalUnits, 0.01)
        assertEquals(2200L, jan.estimatedCostCents)
        assertEquals(3300L, feb.estimatedCostCents)
    }

    @Test
    fun consumptionAnalytics_rolloverResetAndOdometerWrap() {
        val meter =
            sampleMeter(
                id = "m-water",
                utilityType = UtilityType.WATER,
                unit = MeterUnit.M3,
            ).copy(dialDigits = 5, decimalPlaces = 0)
        val t1 = utcMillis(2026, 3, 1, 8)
        val t2 = utcMillis(2026, 3, 11, 8)
        val t3 = utcMillis(2026, 3, 21, 8)

        // Odometer wrap from 99,850 to 45 on a 100,000-capacity 5-digit dial => 195.0 units
        val wrapIntervals =
            ConsumptionAnalyticsEngine.buildIntervals(
                meter = meter,
                sortedReadings =
                listOf(
                    sampleReading("w1", meter.id, 99_850.0, t1),
                    sampleReading("w2", meter.id, 45.0, t2),
                ),
            )
        assertEquals(195.0, wrapIntervals.single().deltaUnits, 0.001)
        assertTrue(wrapIntervals.single().isRolloverAdjusted)

        // Explicit meter replacement/reset rollover from 4500 to 120 => 120.0 units
        val resetIntervals =
            ConsumptionAnalyticsEngine.buildIntervals(
                meter = meter,
                sortedReadings =
                listOf(
                    sampleReading("r1", meter.id, 4_500.0, t2),
                    sampleReading("r2", meter.id, 120.0, t3).copy(isResetRollover = true),
                ),
            )
        assertEquals(120.0, resetIntervals.single().deltaUnits, 0.001)
        assertTrue(resetIntervals.single().isRolloverAdjusted)
    }

    @Test
    fun consumptionAnalytics_solarBidirectionalExportRate() {
        val solarMeter =
            sampleMeter(
                id = "m-solar",
                utilityType = UtilityType.SOLAR,
                unit = MeterUnit.KWH,
                registerMode = MeterRegisterMode.SOLAR_NET,
            )
        val solarTariff =
            sampleTariff(
                id = "t-solar",
                utilityType = UtilityType.SOLAR,
                modelType = TariffModelType.FLAT,
                rateCents = 20.0,
            ).copy(solarExportCreditCents = 10.0)
        val t1 = utcMillis(2026, 4, 1, 0)
        val t2 = utcMillis(2026, 4, 11, 0) // 10 days
        val readings =
            listOf(
                sampleReading("s1", solarMeter.id, 100.0, t1, secondaryValue = 200.0),
                sampleReading("s2", solarMeter.id, 150.0, t2, secondaryValue = 320.0),
            )

        val snapshot =
            ConsumptionAnalyticsEngine.analyzeMeter(
                meter = solarMeter,
                readings = readings,
                tariff = solarTariff,
                allowProMultiTier = true,
                timeContext = AnalyticsTimeContext(nowMs = t2, zoneId = utc),
            )

        assertEquals(5.0, snapshot.currentDailyBurnRate, 0.001)
        assertEquals(12.0, snapshot.currentSecondaryDailyRate, 0.001)
        assertEquals(360.0, snapshot.projectedMonthlyExportUnits, 0.01)
        assertEquals(3600L, snapshot.monthlyForecast?.exportCreditCents)
    }

    @Test
    fun tariffCalculator_flatAndDualDayNight() {
        val flatTariff =
            sampleTariff(
                id = "t-flat",
                modelType = TariffModelType.FLAT,
                rateCents = 25.0,
            ).copy(standingChargePerDayCents = 40.0)
        val flatBill =
            TariffCalculator.calculateBill(
                usage = TariffUsage(units = 100.0, days = 10.0),
                tariff = flatTariff,
                registerMode = MeterRegisterMode.SINGLE,
                allowProMultiTier = false,
            )
        assertEquals(2500L, flatBill.usageCostCents)
        assertEquals(400L, flatBill.standingChargeCents)
        assertEquals(2900L, flatBill.totalCents)

        val dualTariff =
            sampleTariff(
                id = "t-dual",
                modelType = TariffModelType.DUAL_DAY_NIGHT,
                rateCents = 30.0,
            ).copy(nightRatePerUnitCents = 10.0, defaultDayShare = 0.6)
        val dualExplicit =
            TariffCalculator.calculateBill(
                usage = TariffUsage(units = 80.0, secondaryUnits = 40.0, days = 10.0),
                tariff = dualTariff,
                registerMode = MeterRegisterMode.DUAL_DAY_NIGHT,
                allowProMultiTier = false,
            )
        assertEquals(2800L, dualExplicit.totalCents) // 80*30 + 40*10

        val dualSplit =
            TariffCalculator.calculateBill(
                usage = TariffUsage(units = 100.0, days = 10.0),
                tariff = dualTariff,
                registerMode = MeterRegisterMode.SINGLE,
                allowProMultiTier = false,
            )
        assertEquals(2200L, dualSplit.totalCents) // 60*30 + 40*10
    }

    @Test
    fun tariffCalculator_multiTierBlocksAndProOffFallback() {
        val blockTariff =
            sampleTariff(
                id = "t-blocks",
                modelType = TariffModelType.MULTI_TIER_TOU,
                rateCents = 200.0,
            ).copy(
                blocks =
                listOf(
                    TariffBlock("Tier 1", 10.0, 100.0),
                    TariffBlock("Tier 2", 10.0, 200.0),
                    TariffBlock("Tier 3", null, 400.0),
                ),
            )
        val proBlocks =
            TariffCalculator.calculateBill(
                usage = TariffUsage(units = 25.0, days = 30.0),
                tariff = blockTariff,
                registerMode = MeterRegisterMode.SINGLE,
                allowProMultiTier = true,
            )
        assertEquals(5000L, proBlocks.totalCents) // 10*100 + 10*200 + 5*400

        val proOffFallback =
            TariffCalculator.calculateBill(
                usage = TariffUsage(units = 25.0, days = 30.0),
                tariff = blockTariff,
                registerMode = MeterRegisterMode.SINGLE,
                allowProMultiTier = false,
            )
        assertEquals(5000L, proOffFallback.usageCostCents)
        assertEquals("Standard Rate", proOffFallback.lines.first().label)
    }

    @Test
    fun tariffCalculator_touWindowsAndSolarExportCredit() {
        val touTariff =
            sampleTariff(
                id = "t-tou",
                modelType = TariffModelType.MULTI_TIER_TOU,
                rateCents = 20.0,
            ).copy(
                standingChargePerDayCents = 50.0,
                solarExportCreditCents = 10.0,
                touWindows =
                listOf(
                    TouWindow("Peak", 16, 21, true, 30.0, 0.5),
                    TouWindow("Off-Peak", 21, 16, false, 10.0, 0.5),
                ),
            )
        val bill =
            TariffCalculator.calculateBill(
                usage = TariffUsage(units = 100.0, secondaryUnits = 40.0, days = 10.0),
                tariff = touTariff,
                registerMode = MeterRegisterMode.SOLAR_NET,
                allowProMultiTier = true,
            )
        assertEquals(2000L, bill.usageCostCents) // 50*30 + 50*10
        assertEquals(500L, bill.standingChargeCents) // 10*50
        assertEquals(400L, bill.exportCreditCents) // 40*10
        assertEquals(2100L, bill.totalCents)
        assertTrue(bill.lines.any { it.label == "Solar Export Credit" && it.amountCents == -400L })
    }

    @Test
    fun anomalyDetector_steadyVsWaterLeakCritical() {
        val waterMeter = sampleMeter(id = "m-water", utilityType = UtilityType.WATER, unit = MeterUnit.M3)
        val waterTariff =
            sampleTariff(
                id = "t-water",
                utilityType = UtilityType.WATER,
                unit = MeterUnit.M3,
                modelType = TariffModelType.FLAT,
                rateCents = 250.0,
            )
        val steadyIntervals =
            listOf(0.41, 0.43, 0.42, 0.42, 0.43).mapIndexed { idx, rate ->
                ReadingDeltaInterval(
                    startMs = idx * 86_400_000L,
                    endMs = (idx + 1) * 86_400_000L,
                    fromReadingId = "r$idx",
                    toReadingId = "r${idx + 1}",
                    deltaUnits = rate,
                    secondaryDeltaUnits = 0.0,
                    daysSpan = 1.0,
                    dailyBurnRate = rate,
                    secondaryDailyRate = 0.0,
                    isRolloverAdjusted = false,
                )
            }
        val normalResult = AnomalyDetectorEngine.assess(waterMeter, steadyIntervals, waterTariff, utc)
        assertEquals(AnomalySeverity.NORMAL, normalResult.severity)
        assertEquals(0L, normalResult.projectedMonthlyWasteCents)

        val sample = SampleHomeGenerator.buildSampleDataset(nowMs = utcMillis(2026, 5, 1, 9))
        val sampleWaterMeter = sample.meters.first { it.utilityType == UtilityType.WATER }
        val sampleWaterTariff = sample.tariffs.first { it.id == sampleWaterMeter.activeTariffId }
        val sampleWaterReadings = sample.readings.filter { it.meterId == sampleWaterMeter.id }
        val leakSnapshot =
            ConsumptionAnalyticsEngine.analyzeMeter(
                meter = sampleWaterMeter,
                readings = sampleWaterReadings,
                tariff = sampleWaterTariff,
                allowProMultiTier = true,
                timeContext = AnalyticsTimeContext(zoneId = utc),
            )

        assertEquals(AnomalySeverity.CRITICAL, leakSnapshot.anomaly.severity)
        assertEquals("Possible Water Leak Detected", leakSnapshot.anomaly.headline)
        assertTrue(leakSnapshot.anomaly.projectedMonthlyWasteCents > 0L)
    }

    @Test
    fun sevenSegmentAndDrumClassifier_recognizesLcdAndDrumWithAndWithoutGlare() {
        val lcdClean =
            SyntheticMeterRenderer.renderSyntheticMeterImage(
                digitsText = "148290",
                style = MeterDisplayStyle.SEVEN_SEGMENT_LCD,
                addGlareBand = false,
            )
        val lcdCleanResult =
            SevenSegmentAndDrumClassifier.recognize(
                roiImage = lcdClean,
                dialDigits = 6,
                decimalPlaces = 1,
                displayStyle = MeterDisplayStyle.SEVEN_SEGMENT_LCD,
            )
        assertEquals("14829.0", lcdCleanResult.formattedValue)
        assertEquals(14829.0, lcdCleanResult.parsedValue!!, 0.001)
        assertTrue(lcdCleanResult.overallConfidence > 0.70f)

        val lcdGlare =
            SyntheticMeterRenderer.renderSyntheticMeterImage(
                digitsText = "148290",
                style = MeterDisplayStyle.SEVEN_SEGMENT_LCD,
                addGlareBand = true,
            )
        val lcdGlareResult =
            SevenSegmentAndDrumClassifier.recognize(
                roiImage = lcdGlare,
                dialDigits = 6,
                decimalPlaces = 1,
                displayStyle = MeterDisplayStyle.SEVEN_SEGMENT_LCD,
            )
        assertEquals("14829.0", lcdGlareResult.formattedValue)
        assertTrue(lcdGlareResult.overallConfidence > 0.70f)
        assertTrue(lcdGlareResult.glareRiskScore > 0f)

        val drumClean =
            SyntheticMeterRenderer.renderSyntheticMeterImage(
                digitsText = "035714",
                style = MeterDisplayStyle.MECHANICAL_DRUM,
                addGlareBand = false,
            )
        val drumCleanResult =
            SevenSegmentAndDrumClassifier.recognize(
                roiImage = drumClean,
                dialDigits = 6,
                decimalPlaces = 2,
                displayStyle = MeterDisplayStyle.MECHANICAL_DRUM,
            )
        assertEquals("0357.14", drumCleanResult.formattedValue)
        assertEquals(357.14, drumCleanResult.parsedValue!!, 0.001)
        assertTrue(drumCleanResult.overallConfidence > 0.70f)

        val drumGlare =
            SyntheticMeterRenderer.renderSyntheticMeterImage(
                digitsText = "035714",
                style = MeterDisplayStyle.MECHANICAL_DRUM,
                addGlareBand = true,
            )
        val drumGlareResult =
            SevenSegmentAndDrumClassifier.recognize(
                roiImage = drumGlare,
                dialDigits = 6,
                decimalPlaces = 2,
                displayStyle = MeterDisplayStyle.MECHANICAL_DRUM,
            )
        assertEquals("0357.14", drumGlareResult.formattedValue)
        assertTrue(drumGlareResult.overallConfidence > 0.70f)
        assertTrue(drumGlareResult.glareRiskScore > 0f)
    }

    @Test
    fun ecasCsvCodec_parsesSemicolonCommaSkipsMalformedAndRoundTrips() {
        val semiCsv =
            """
            Date;Meter;Utility;Reading;SecondaryReading;Unit;Rollover;Notes
            2026-01-15T09:00:00;Garage Electric;electricity;1234,5;;kWh;false;Valid row
            not-a-date;Garage Electric;electricity;999;;kWh;false;Bad date
            2026-01-20T09:00:00;Garage Electric;electricity;-12.0;;kWh;false;Negative reading
            2026-02-01;Garden Water;water;450.25;;m3;true;Reset valve
            """.trimIndent()

        val report =
            EcasCsvCodec.parseEcasCsv(
                csvContent = semiCsv,
                existingMeters = emptyList(),
                nowMs = utcMillis(2026, 2, 2, 0),
                zoneId = utc,
            )
        assertEquals(2, report.newMeters.size)
        assertEquals(2, report.importedReadings.size)
        assertEquals(2, report.skippedRows)
        assertEquals(2, report.warnings.size)
        assertEquals(1234.5, report.importedReadings[0].value, 0.001)
        assertTrue(report.importedReadings[1].isResetRollover)

        val exported =
            EcasCsvCodec.exportCsv(
                meters = report.newMeters,
                readings = report.importedReadings,
                zoneId = utc,
            )
        val roundTrip =
            EcasCsvCodec.parseEcasCsv(
                csvContent = exported,
                existingMeters = report.newMeters,
                zoneId = utc,
            )
        assertEquals(0, roundTrip.newMeters.size)
        assertEquals(0, roundTrip.skippedRows)
        assertEquals(2, roundTrip.importedReadings.size)
        assertEquals(450.25, roundTrip.importedReadings[1].value, 0.001)
        assertEquals("Reset valve", roundTrip.importedReadings[1].notes)
    }

    @Test
    fun jsonBackupCodec_roundTripAndInvalidJsonFailure() {
        val dataset = SampleHomeGenerator.buildSampleDataset(nowMs = utcMillis(2026, 5, 1, 9))
        val encoded =
            JsonBackupCodec.encode(
                meters = dataset.meters,
                readings = dataset.readings,
                tariffs = dataset.tariffs,
                exportedAtMs = 1_777_000_000_000L,
            )
        val decoded = JsonBackupCodec.decode(encoded)
        assertTrue(decoded.isSuccess)
        val snapshot = decoded.getOrThrow()
        assertEquals("meter-lens", snapshot.appTenantId)
        assertEquals(dataset.meters.size, snapshot.meters.size)
        assertEquals(dataset.readings.size, snapshot.readings.size)
        assertEquals(dataset.tariffs.size, snapshot.tariffs.size)

        val invalid = JsonBackupCodec.decode("{ not valid json }")
        assertFalse(invalid.isSuccess)

        val badVersion =
            JsonBackupCodec.decode(
                """{"schemaVersion":0,"exportedAtMs":1,"meters":[],"readings":[],"tariffs":[]}""",
            )
        assertFalse(badVersion.isSuccess)
    }

    @Test
    fun formatValueForDisplay_handlesSpecialDoublesAndLargeTenToTwelveDigitMeters() {
        assertEquals("00000.0", SevenSegmentAndDrumClassifier.formatValueForDisplay(Double.NaN, 6, 1))
        assertEquals(
            "00000.0",
            SevenSegmentAndDrumClassifier.formatValueForDisplay(Double.POSITIVE_INFINITY, 6, 1),
        )
        assertEquals(
            "00000.0",
            SevenSegmentAndDrumClassifier.formatValueForDisplay(Double.NEGATIVE_INFINITY, 6, 1),
        )
        assertEquals("00000.0", SevenSegmentAndDrumClassifier.formatValueForDisplay(-42.5, 6, 1))
        assertEquals("123456789.5", SevenSegmentAndDrumClassifier.formatValueForDisplay(123_456_789.5, 10, 1))
        assertEquals("1234567890.12", SevenSegmentAndDrumClassifier.formatValueForDisplay(1_234_567_890.12, 12, 2))
        assertEquals("009876543210", SevenSegmentAndDrumClassifier.formatValueForDisplay(9_876_543_210.0, 12, 0))
    }

    @Test
    fun ecasCsvCodec_skipsNonFiniteAndNegativeAndRoundTripsMultilineNotes() {
        val csv =
            listOf(
                "Date,Meter,Utility,Reading,SecondaryReading,Unit,Rollover,Notes",
                "2026-03-01T08:00:00,Main Electric,electricity,NaN,,kWh,false,NaN row",
                "2026-03-02T08:00:00,Main Electric,electricity,Infinity,,kWh,false,Inf row",
                "2026-03-03T08:00:00,Main Electric,electricity,-15.2,,kWh,false,Neg row",
                "2026-03-04T08:00:00,Main Electric,electricity,2450.5,,kWh,false,\"Line one\nLine two, detail\"",
            ).joinToString("\n")

        val report =
            EcasCsvCodec.parseEcasCsv(
                csvContent = csv,
                existingMeters = emptyList(),
                nowMs = utcMillis(2026, 3, 5, 0),
                zoneId = utc,
            )
        assertEquals(3, report.skippedRows)
        assertEquals(1, report.importedReadings.size)
        assertEquals("Line one\nLine two, detail", report.importedReadings.single().notes)

        val exported = EcasCsvCodec.exportCsv(report.newMeters, report.importedReadings, zoneId = utc)
        val roundTrip = EcasCsvCodec.parseEcasCsv(exported, report.newMeters, zoneId = utc)
        assertEquals(0, roundTrip.skippedRows)
        assertEquals(1, roundTrip.importedReadings.size)
        assertEquals(2450.5, roundTrip.importedReadings.single().value, 0.001)
        assertEquals("Line one\nLine two, detail", roundTrip.importedReadings.single().notes)
    }

    @Test
    fun tariffCalculator_guardsNonFiniteUsageAndRatesSafely() {
        val badUsage = TariffUsage(units = Double.NaN, secondaryUnits = Double.POSITIVE_INFINITY, days = Double.NaN)
        val badTariff =
            sampleTariff(
                id = "t-bad",
                modelType = TariffModelType.MULTI_TIER_TOU,
                rateCents = Double.NaN,
            ).copy(
                nightRatePerUnitCents = Double.POSITIVE_INFINITY,
                defaultDayShare = Double.NaN,
                solarExportCreditCents = Double.NEGATIVE_INFINITY,
                standingChargePerDayCents = Double.NaN,
                blocks =
                listOf(
                    TariffBlock("T1", Double.NaN, Double.POSITIVE_INFINITY),
                    TariffBlock("T2", null, Double.NaN),
                ),
                touWindows = listOf(TouWindow("Peak", 16, 21, true, Double.NaN, Double.POSITIVE_INFINITY)),
            )

        val modes = listOf(TariffModelType.FLAT, TariffModelType.DUAL_DAY_NIGHT, TariffModelType.MULTI_TIER_TOU)
        modes.forEach { model ->
            val bill =
                TariffCalculator.calculateBill(
                    usage = badUsage,
                    tariff = badTariff.copy(modelType = model),
                    registerMode = MeterRegisterMode.SOLAR_NET,
                    allowProMultiTier = true,
                )
            assertEquals(0L, bill.usageCostCents)
            assertEquals(0L, bill.standingChargeCents)
            assertEquals(0L, bill.exportCreditCents)
            assertEquals(0L, bill.totalCents)
            assertEquals(0L, bill.dailyCostCents)
        }
    }
}

private fun utcMillis(year: Int, month: Int, day: Int, hour: Int): Long =
    LocalDateTime.of(year, month, day, hour, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

private fun sampleMeter(
    id: String,
    utilityType: UtilityType,
    unit: MeterUnit,
    registerMode: MeterRegisterMode = MeterRegisterMode.SINGLE,
): UtilityMeter = UtilityMeter(
    id = id,
    name = "Meter $id",
    utilityType = utilityType,
    unit = unit,
    dialDigits = 6,
    decimalPlaces = 1,
    registerMode = registerMode,
    createdAtMs = 1_000L,
    updatedAtMs = 1_000L,
)

private fun sampleReading(
    id: String,
    meterId: String,
    value: Double,
    recordedAtMs: Long,
    secondaryValue: Double? = null,
): MeterReading = MeterReading(
    id = id,
    meterId = meterId,
    value = value,
    secondaryValue = secondaryValue,
    recordedAtMs = recordedAtMs,
    captureMethod = CaptureMethod.MANUAL,
    isResetRollover = false,
    createdAtMs = recordedAtMs,
    updatedAtMs = recordedAtMs,
)

private fun sampleTariff(
    id: String,
    utilityType: UtilityType = UtilityType.ELECTRICITY,
    unit: MeterUnit = MeterUnit.KWH,
    modelType: TariffModelType,
    rateCents: Double,
): UtilityTariff = UtilityTariff(
    id = id,
    name = "Tariff $id",
    utilityType = utilityType,
    unit = unit,
    modelType = modelType,
    ratePerUnitCents = rateCents,
    createdAtMs = 1_000L,
    updatedAtMs = 1_000L,
)
