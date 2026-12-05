package io.appfactory.meterlens.platform

import io.appfactory.meterlens.domain.model.MeterReading
import io.appfactory.meterlens.domain.model.MeterTelemetrySummary
import io.appfactory.meterlens.domain.model.UtilityMeter
import io.appfactory.meterlens.domain.model.UtilityTariff

data class CloudSyncOutcome(
    val syncedAtMs: Long,
    val destinationPath: String,
    val metersSynced: Int,
    val readingsSynced: Int,
    val tariffsSynced: Int,
    val summary: String,
)

data class TenantSyncBundle(
    val meters: List<UtilityMeter>,
    val readings: List<MeterReading>,
    val tariffs: List<UtilityTariff>,
    val telemetry: MeterTelemetrySummary,
)

/**
 * Optional tenant-isolated cloud sync strictly scoped under `/tenants/meter-lens/users/{uid}/...`
 * in Play builds, and strictly local-only in FOSS builds. Never syncs photo proofs or PII.
 */
interface CloudSyncRepository {
    val isCloudSyncSupported: Boolean

    suspend fun syncTenantData(
        accountState: AccountState,
        bundle: TenantSyncBundle,
        appVersion: String,
    ): Result<CloudSyncOutcome>

    suspend fun deleteUserCloudData(uid: String): Result<Unit>
}
