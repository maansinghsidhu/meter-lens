package io.appfactory.meterlens.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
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
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Entity(tableName = "utility_meters")
data class UtilityMeterEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val utilityType: String,
    val unit: String,
    val dialDigits: Int,
    val decimalPlaces: Int,
    val registerMode: String,
    val displayStyle: String,
    val activeTariffId: String?,
    val pinnedToWidget: Boolean,
    val archived: Boolean,
    val notes: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Entity(
    tableName = "meter_readings",
    foreignKeys = [
        ForeignKey(
            entity = UtilityMeterEntity::class,
            parentColumns = ["id"],
            childColumns = ["meterId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["meterId"]),
        Index(value = ["recordedAtMs"]),
    ],
)
data class MeterReadingEntity(
    @PrimaryKey
    val id: String,
    val meterId: String,
    val value: Double,
    val secondaryValue: Double?,
    val recordedAtMs: Long,
    val captureMethod: String,
    val ocrConfidence: Float?,
    val isResetRollover: Boolean,
    val estimatedCostCents: Long?,
    val photoProofPath: String?,
    val photoCapturedAtMs: Long?,
    val photoSha256: String?,
    val notes: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Entity(tableName = "utility_tariffs")
data class UtilityTariffEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val utilityType: String,
    val unit: String,
    val currencyCode: String,
    val modelType: String,
    val ratePerUnitCents: Double,
    val nightRatePerUnitCents: Double,
    val defaultDayShare: Double,
    val solarExportCreditCents: Double,
    val standingChargePerDayCents: Double,
    val billingCycleStartDay: Int,
    val blocksJson: String,
    val touWindowsJson: String,
    val effectiveFrom: String?,
    val effectiveTo: String?,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

object MeterLensMapper {
    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    fun toDomain(entity: UtilityMeterEntity): UtilityMeter = UtilityMeter(
        id = entity.id,
        name = entity.name,
        utilityType = parseEnum(entity.utilityType, UtilityType.ELECTRICITY),
        unit = parseEnum(entity.unit, MeterUnit.KWH),
        dialDigits = entity.dialDigits,
        decimalPlaces = entity.decimalPlaces,
        registerMode = parseEnum(entity.registerMode, MeterRegisterMode.SINGLE),
        displayStyle = parseEnum(entity.displayStyle, MeterDisplayStyle.SEVEN_SEGMENT_LCD),
        activeTariffId = entity.activeTariffId,
        pinnedToWidget = entity.pinnedToWidget,
        archived = entity.archived,
        notes = entity.notes,
        createdAtMs = entity.createdAtMs,
        updatedAtMs = entity.updatedAtMs,
    )

    fun toEntity(model: UtilityMeter): UtilityMeterEntity = UtilityMeterEntity(
        id = model.id,
        name = model.name,
        utilityType = model.utilityType.name,
        unit = model.unit.name,
        dialDigits = model.dialDigits,
        decimalPlaces = model.decimalPlaces,
        registerMode = model.registerMode.name,
        displayStyle = model.displayStyle.name,
        activeTariffId = model.activeTariffId,
        pinnedToWidget = model.pinnedToWidget,
        archived = model.archived,
        notes = model.notes,
        createdAtMs = model.createdAtMs,
        updatedAtMs = model.updatedAtMs,
    )

    fun toDomain(entity: MeterReadingEntity): MeterReading = MeterReading(
        id = entity.id,
        meterId = entity.meterId,
        value = entity.value,
        secondaryValue = entity.secondaryValue,
        recordedAtMs = entity.recordedAtMs,
        captureMethod = parseEnum(entity.captureMethod, CaptureMethod.MANUAL),
        ocrConfidence = entity.ocrConfidence,
        isResetRollover = entity.isResetRollover,
        estimatedCostCents = entity.estimatedCostCents,
        photoProofPath = entity.photoProofPath,
        photoCapturedAtMs = entity.photoCapturedAtMs,
        photoSha256 = entity.photoSha256,
        notes = entity.notes,
        createdAtMs = entity.createdAtMs,
        updatedAtMs = entity.updatedAtMs,
    )

    fun toEntity(model: MeterReading): MeterReadingEntity = MeterReadingEntity(
        id = model.id,
        meterId = model.meterId,
        value = model.value,
        secondaryValue = model.secondaryValue,
        recordedAtMs = model.recordedAtMs,
        captureMethod = model.captureMethod.name,
        ocrConfidence = model.ocrConfidence,
        isResetRollover = model.isResetRollover,
        estimatedCostCents = model.estimatedCostCents,
        photoProofPath = model.photoProofPath,
        photoCapturedAtMs = model.photoCapturedAtMs,
        photoSha256 = model.photoSha256,
        notes = model.notes,
        createdAtMs = model.createdAtMs,
        updatedAtMs = model.updatedAtMs,
    )

    fun toDomain(entity: UtilityTariffEntity): UtilityTariff = UtilityTariff(
        id = entity.id,
        name = entity.name,
        utilityType = parseEnum(entity.utilityType, UtilityType.ELECTRICITY),
        unit = parseEnum(entity.unit, MeterUnit.KWH),
        currencyCode = entity.currencyCode,
        modelType = parseEnum(entity.modelType, TariffModelType.FLAT),
        ratePerUnitCents = entity.ratePerUnitCents,
        nightRatePerUnitCents = entity.nightRatePerUnitCents,
        defaultDayShare = entity.defaultDayShare,
        solarExportCreditCents = entity.solarExportCreditCents,
        standingChargePerDayCents = entity.standingChargePerDayCents,
        billingCycleStartDay = entity.billingCycleStartDay,
        blocks = decodeList<TariffBlock>(entity.blocksJson),
        touWindows = decodeList<TouWindow>(entity.touWindowsJson),
        effectiveFrom = entity.effectiveFrom,
        effectiveTo = entity.effectiveTo,
        createdAtMs = entity.createdAtMs,
        updatedAtMs = entity.updatedAtMs,
    )

    fun toEntity(model: UtilityTariff): UtilityTariffEntity = UtilityTariffEntity(
        id = model.id,
        name = model.name,
        utilityType = model.utilityType.name,
        unit = model.unit.name,
        currencyCode = model.currencyCode,
        modelType = model.modelType.name,
        ratePerUnitCents = model.ratePerUnitCents,
        nightRatePerUnitCents = model.nightRatePerUnitCents,
        defaultDayShare = model.defaultDayShare,
        solarExportCreditCents = model.solarExportCreditCents,
        standingChargePerDayCents = model.standingChargePerDayCents,
        billingCycleStartDay = model.billingCycleStartDay,
        blocksJson = json.encodeToString(model.blocks),
        touWindowsJson = json.encodeToString(model.touWindows),
        effectiveFrom = model.effectiveFrom,
        effectiveTo = model.effectiveTo,
        createdAtMs = model.createdAtMs,
        updatedAtMs = model.updatedAtMs,
    )

    private inline fun <reified T : Enum<T>> parseEnum(raw: String, default: T): T =
        runCatching { enumValueOf<T>(raw) }.getOrDefault(default)

    private inline fun <reified T> decodeList(rawJson: String): List<T> = if (rawJson.isBlank()) {
        emptyList()
    } else {
        runCatching { json.decodeFromString<List<T>>(rawJson) }.getOrDefault(emptyList())
    }
}
