package io.appfactory.meterlens.domain.model

import androidx.annotation.StringRes
import io.appfactory.meterlens.R
import kotlinx.serialization.Serializable

@Serializable
enum class UtilityType(val firestoreValue: String, val displayName: String, val defaultUnit: MeterUnit) {
    ELECTRICITY("electricity", "Electric", MeterUnit.KWH),
    GAS("gas", "Gas", MeterUnit.M3),
    WATER("water", "Water", MeterUnit.M3),
    HEAT("heat", "Heating", MeterUnit.MWH),
    SOLAR("solar", "Solar Net", MeterUnit.KWH),
    OTHER("other", "Other", MeterUnit.KWH),
    ;

    @get:StringRes
    val displayNameRes: Int
        get() =
            when (this) {
                ELECTRICITY -> R.string.utility_electricity
                GAS -> R.string.utility_gas
                WATER -> R.string.utility_water
                HEAT -> R.string.utility_heat
                SOLAR -> R.string.utility_solar
                OTHER -> R.string.utility_other
            }

    companion object {
        fun fromFirestore(value: String?): UtilityType = entries.firstOrNull {
            it.firestoreValue.equals(value, ignoreCase = true) ||
                it.name.equals(value, ignoreCase = true)
        } ?: ELECTRICITY
    }
}

@Serializable
enum class MeterUnit(val firestoreValue: String, val symbol: String) {
    KWH("kWh", "kWh"),
    M3("m3", "m³"),
    FT3("ft3", "ft³"),
    GAL("gal", "gal"),
    THERMS("therms", "therms"),
    LITERS("L", "L"),
    MWH("MWh", "MWh"),
    ;

    companion object {
        fun fromString(value: String?): MeterUnit {
            val cleaned = value?.trim().orEmpty()
            return entries.firstOrNull {
                it.firestoreValue.equals(cleaned, ignoreCase = true) ||
                    it.symbol.equals(cleaned, ignoreCase = true) ||
                    it.name.equals(cleaned, ignoreCase = true)
            } ?: KWH
        }
    }
}

@Serializable
enum class MeterRegisterMode(val label: String) {
    SINGLE("Single Register"),
    DUAL_DAY_NIGHT("Dual Day / Night"),
    SOLAR_NET("Solar Import / Export"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                SINGLE -> R.string.register_single
                DUAL_DAY_NIGHT -> R.string.register_dual_day_night
                SOLAR_NET -> R.string.register_solar_net
            }
}

@Serializable
enum class MeterDisplayStyle(val label: String) {
    SEVEN_SEGMENT_LCD("7-Segment LCD"),
    MECHANICAL_DRUM("Rolling Drum"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                SEVEN_SEGMENT_LCD -> R.string.display_seven_segment_lcd
                MECHANICAL_DRUM -> R.string.display_mechanical_drum
            }
}

@Serializable
enum class CaptureMethod(val firestoreValue: String, val displayName: String) {
    OCR_CAMERA("ocr_camera", "Camera OCR"),
    MANUAL("manual", "Manual"),
    IMPORT("import", "ECAS CSV"),
    ;

    @get:StringRes
    val displayNameRes: Int
        get() =
            when (this) {
                OCR_CAMERA -> R.string.capture_ocr_camera
                MANUAL -> R.string.capture_manual
                IMPORT -> R.string.capture_import
            }

    companion object {
        fun fromFirestore(value: String?): CaptureMethod = entries.firstOrNull {
            it.firestoreValue.equals(value, ignoreCase = true) ||
                it.name.equals(value, ignoreCase = true)
        } ?: MANUAL
    }
}

@Serializable
data class UtilityMeter(
    val id: String,
    val name: String,
    val utilityType: UtilityType,
    val unit: MeterUnit,
    val dialDigits: Int = 6,
    val decimalPlaces: Int = 1,
    val registerMode: MeterRegisterMode = MeterRegisterMode.SINGLE,
    val displayStyle: MeterDisplayStyle = MeterDisplayStyle.SEVEN_SEGMENT_LCD,
    val activeTariffId: String? = null,
    val pinnedToWidget: Boolean = true,
    val archived: Boolean = false,
    val notes: String = "",
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Serializable
data class MeterReading(
    val id: String,
    val meterId: String,
    val value: Double,
    val secondaryValue: Double? = null,
    val recordedAtMs: Long,
    val captureMethod: CaptureMethod = CaptureMethod.MANUAL,
    val ocrConfidence: Float? = null,
    val isResetRollover: Boolean = false,
    val estimatedCostCents: Long? = null,
    val photoProofPath: String? = null,
    val photoCapturedAtMs: Long? = null,
    val photoSha256: String? = null,
    val notes: String = "",
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Serializable
enum class TariffModelType(val label: String) {
    FLAT("Flat Rate"),
    DUAL_DAY_NIGHT("Dual Day / Night"),
    MULTI_TIER_TOU("Multi-Tier & TOU"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                FLAT -> R.string.tariff_model_flat
                DUAL_DAY_NIGHT -> R.string.tariff_model_dual
                MULTI_TIER_TOU -> R.string.tariff_model_multi_tier_tou
            }
}

@Serializable
data class TariffBlock(val label: String, val limitUnits: Double? = null, val ratePerUnitCents: Double)

@Serializable
data class TouWindow(
    val label: String,
    val startHour: Int,
    val endHour: Int,
    val weekdaysOnly: Boolean = true,
    val ratePerUnitCents: Double,
    val estimatedShare: Double,
)

@Serializable
data class UtilityTariff(
    val id: String,
    val name: String,
    val utilityType: UtilityType,
    val unit: MeterUnit,
    val currencyCode: String = "USD",
    val modelType: TariffModelType = TariffModelType.FLAT,
    val ratePerUnitCents: Double,
    val nightRatePerUnitCents: Double = 0.0,
    val defaultDayShare: Double = 0.65,
    val solarExportCreditCents: Double = 0.0,
    val standingChargePerDayCents: Double = 0.0,
    val billingCycleStartDay: Int = 1,
    val blocks: List<TariffBlock> = emptyList(),
    val touWindows: List<TouWindow> = emptyList(),
    val effectiveFrom: String? = null,
    val effectiveTo: String? = null,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Serializable
data class MeterTelemetrySummary(
    val totalMeters: Int,
    val totalReadings: Int,
    val totalOcrScans: Int,
    val lastReadingAtMs: Long? = null,
)
