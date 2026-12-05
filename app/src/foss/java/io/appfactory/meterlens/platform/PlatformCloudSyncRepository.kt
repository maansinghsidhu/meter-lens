package io.appfactory.meterlens.platform

/**
 * 100% offline FOSS stub: zero network calls, zero Firebase SDK dependencies.
 */
class PlatformCloudSyncRepository : CloudSyncRepository {
    override val isCloudSyncSupported: Boolean = false

    override suspend fun syncTenantData(
        accountState: AccountState,
        bundle: TenantSyncBundle,
        appVersion: String,
    ): Result<CloudSyncOutcome> = Result.success(
        CloudSyncOutcome(
            syncedAtMs = System.currentTimeMillis(),
            destinationPath = "Local Device Only (FOSS)",
            metersSynced = bundle.meters.size,
            readingsSynced = bundle.readings.size,
            tariffsSynced = bundle.tariffs.size,
            summary =
            "FOSS builds keep all ${bundle.meters.size} meter(s) and " +
                "${bundle.readings.size} reading(s) 100% offline.",
        ),
    )

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> = Result.success(Unit)
}
