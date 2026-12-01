package io.appfactory.meterlens.domain.engine

import io.appfactory.meterlens.domain.model.MeterReading
import io.appfactory.meterlens.domain.model.UtilityMeter
import io.appfactory.meterlens.domain.model.UtilityTariff
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class MeterLensBackupSnapshot(
    val schemaVersion: Int = 1,
    val appTenantId: String = "meter-lens",
    val exportedAtMs: Long,
    val meters: List<UtilityMeter>,
    val readings: List<MeterReading>,
    val tariffs: List<UtilityTariff>,
)

object JsonBackupCodec {
    private val json =
        Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    fun encode(
        meters: List<UtilityMeter>,
        readings: List<MeterReading>,
        tariffs: List<UtilityTariff>,
        exportedAtMs: Long = System.currentTimeMillis(),
    ): String = json.encodeToString(
        MeterLensBackupSnapshot(
            exportedAtMs = exportedAtMs,
            meters = meters,
            readings = readings,
            tariffs = tariffs,
        ),
    )

    fun decode(rawJson: String): Result<MeterLensBackupSnapshot> = runCatching {
        val parsed = json.decodeFromString<MeterLensBackupSnapshot>(rawJson)
        require(parsed.schemaVersion >= 1) { "Unsupported backup schema version." }
        parsed
    }
}
