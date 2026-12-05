package io.appfactory.meterlens.platform

import android.content.Context
import android.os.Build
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import io.appfactory.meterlens.BuildConfig
import io.appfactory.meterlens.domain.model.MeterReading
import io.appfactory.meterlens.domain.model.MeterTelemetrySummary
import io.appfactory.meterlens.domain.model.TariffBlock
import io.appfactory.meterlens.domain.model.TariffModelType
import io.appfactory.meterlens.domain.model.TouWindow
import io.appfactory.meterlens.domain.model.UtilityMeter
import io.appfactory.meterlens.domain.model.UtilityTariff
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Date
import java.util.Locale

@Serializable
private data class TariffTiersPayload(
    val modelType: TariffModelType,
    val nightRatePerUnitCents: Double,
    val defaultDayShare: Double,
    val solarExportCreditCents: Double,
    val billingCycleStartDay: Int,
    val blocks: List<TariffBlock>,
    val touWindows: List<TouWindow>,
)

/**
 * Play-flavor tenant-isolated Firestore sync strictly matching `firebase/wave-3/firestore.rules`.
 * All documents live exclusively under `/tenants/meter-lens/users/{uid}/...` with immutable
 * `tenantId = "meter-lens"` and `ownerUid = uid`, and zero photo proofs, PII, or entitlement fields.
 */
class PlatformCloudSyncRepository(private val context: Context) : CloudSyncRepository {
    private val isRobolectric: Boolean =
        Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

    private val json = Json { encodeDefaults = true }
    private val dateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    override val isCloudSyncSupported: Boolean = true

    private fun hasLiveFirebase(): Boolean = !isRobolectric &&
        runCatching {
            FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
        }.getOrDefault(false)

    private fun tenantFirestore(): FirebaseFirestore {
        val dbId = BuildConfig.FIRESTORE_DATABASE_ID.trim()
        return if (dbId.isNotEmpty()) {
            FirebaseFirestore.getInstance(FirebaseApp.getInstance(), dbId)
        } else {
            FirebaseFirestore.getInstance()
        }
    }

    override suspend fun syncTenantData(
        accountState: AccountState,
        bundle: TenantSyncBundle,
        appVersion: String,
    ): Result<CloudSyncOutcome> = withContext(Dispatchers.IO) {
        try {
            val signedIn = accountState as? AccountState.SignedIn
            val nowMs = System.currentTimeMillis()
            if (hasLiveFirebase() && signedIn != null && !signedIn.isPreviewSession) {
                val userRoot =
                    tenantFirestore()
                        .collection("tenants")
                        .document(TenantConfig.APP_TENANT_ID)
                        .collection("users")
                        .document(signedIn.uid)
                syncUserProfileDoc(userRoot, signedIn.uid, appVersion, nowMs)
                val syncedTariffs = syncTariffs(userRoot, signedIn.uid, bundle.tariffs, nowMs)
                val syncedMeters = syncMeters(userRoot, signedIn.uid, bundle.meters, nowMs)
                val syncedReadings = syncReadings(userRoot, signedIn.uid, bundle.readings, nowMs)
                syncStatsDoc(userRoot, signedIn.uid, bundle.telemetry, nowMs)
                val summary =
                    "Synced $syncedMeters meter(s), $syncedReadings reading(s) & " +
                        "$syncedTariffs tariff(s) to tenant '${TenantConfig.APP_TENANT_ID}'."
                Result.success(
                    CloudSyncOutcome(
                        syncedAtMs = nowMs,
                        destinationPath = "tenants/${TenantConfig.APP_TENANT_ID}/users/${signedIn.uid}",
                        metersSynced = syncedMeters,
                        readingsSynced = syncedReadings,
                        tariffsSynced = syncedTariffs,
                        summary = summary,
                    ),
                )
            } else {
                writeLocalPreviewSnapshot(
                    signedIn,
                    bundle.meters,
                    bundle.readings,
                    bundle.tariffs,
                    bundle.telemetry,
                    nowMs,
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val previewFile =
                File(File(context.filesDir, "tenant_preview"), "${TenantConfig.APP_TENANT_ID}-sync-preview.txt")
            if (previewFile.exists()) {
                previewFile.delete()
            }
            val trimmedUid = uid.trim()
            if (!hasLiveFirebase() || trimmedUid.isEmpty() || trimmedUid.startsWith("preview-")) {
                return@withContext Result.success(Unit)
            }
            val firestore = tenantFirestore()
            val userRoot =
                firestore
                    .collection("tenants")
                    .document(TenantConfig.APP_TENANT_ID)
                    .collection("users")
                    .document(trimmedUid)
            for (sub in listOf("readings", "meters", "tariffs", "stats")) {
                val docs = userRoot.collection(sub).get().await().documents
                for (chunk in docs.chunked(400)) {
                    val batch = firestore.batch()
                    chunk.forEach { doc -> batch.delete(doc.reference) }
                    batch.commit().await()
                }
            }
            userRoot.delete().await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun syncUserProfileDoc(userRoot: DocumentReference, uid: String, appVersion: String, nowMs: Long) {
        val existingCreatedAt =
            runCatching { userRoot.get().await().getTimestamp("createdAt") }.getOrNull()
        val nowTs = Timestamp(Date(nowMs))
        val safeVersion = appVersion.trim().ifEmpty { "1.0.0" }.take(32)
        val deviceLabel = Build.MODEL.orEmpty().trim().ifEmpty { "Android" }.take(64)
        val payload =
            mapOf(
                "tenantId" to TenantConfig.APP_TENANT_ID,
                "ownerUid" to uid,
                "schemaVersion" to TenantConfig.SCHEMA_VERSION,
                "syncEnabled" to true,
                "appVersion" to safeVersion,
                "lastDeviceLabel" to deviceLabel,
                "createdAt" to (existingCreatedAt ?: nowTs),
                "updatedAt" to nowTs,
            )
        userRoot.set(payload).await()
    }

    private suspend fun syncMeters(
        userRoot: DocumentReference,
        uid: String,
        meters: List<UtilityMeter>,
        nowMs: Long,
    ): Int {
        val col = userRoot.collection("meters")
        val nowTs = Timestamp(Date(nowMs))
        var count = 0
        for (meter in meters) {
            val docId = meter.id.trim().take(128)
            if (docId.isEmpty()) continue
            val docRef = col.document(docId)
            val existingCreatedAt =
                runCatching { docRef.get().await().getTimestamp("createdAt") }.getOrNull()
            val payload =
                mutableMapOf<String, Any>(
                    "tenantId" to TenantConfig.APP_TENANT_ID,
                    "ownerUid" to uid,
                    "meterId" to docId,
                    "name" to meter.name.trim().ifEmpty { "Meter" }.take(80),
                    "utilityType" to meter.utilityType.firestoreValue,
                    "unit" to meter.unit.firestoreValue,
                    "dialDigits" to meter.dialDigits.coerceIn(3, 12),
                    "decimalPlaces" to meter.decimalPlaces.coerceIn(0, 4),
                    "archived" to meter.archived,
                    "notes" to meter.notes.take(1000),
                    "createdAt" to (existingCreatedAt ?: Timestamp(Date(meter.createdAtMs.coerceAtLeast(1L)))),
                    "updatedAt" to nowTs,
                )
            meter.activeTariffId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                payload["activeTariffId"] = it.take(128)
            }
            docRef.set(payload).await()
            count++
        }
        return count
    }

    private suspend fun syncReadings(
        userRoot: DocumentReference,
        uid: String,
        readings: List<MeterReading>,
        nowMs: Long,
    ): Int {
        val col = userRoot.collection("readings")
        val nowTs = Timestamp(Date(nowMs))
        var count = 0
        for (reading in readings) {
            val docId = reading.id.trim().take(128)
            val meterId = reading.meterId.trim().take(128)
            if (docId.isEmpty() || meterId.isEmpty()) continue
            val docRef = col.document(docId)
            val existingCreatedAt =
                runCatching { docRef.get().await().getTimestamp("createdAt") }.getOrNull()
            val payload =
                mutableMapOf<String, Any>(
                    "tenantId" to TenantConfig.APP_TENANT_ID,
                    "ownerUid" to uid,
                    "readingId" to docId,
                    "meterId" to meterId,
                    "value" to reading.value.coerceIn(0.0, 1_000_000_000.0),
                    "recordedAt" to Timestamp(Date(reading.recordedAtMs.coerceAtLeast(1L))),
                    "captureMethod" to reading.captureMethod.firestoreValue,
                    "isResetRollover" to reading.isResetRollover,
                    "notes" to reading.notes.take(500),
                    "createdAt" to (existingCreatedAt ?: Timestamp(Date(reading.createdAtMs.coerceAtLeast(1L)))),
                    "updatedAt" to nowTs,
                )
            reading.ocrConfidence?.let { conf ->
                payload["ocrConfidence"] = conf.coerceIn(0f, 1f).toDouble()
            }
            reading.estimatedCostCents?.let { cost ->
                payload["estimatedCostCents"] = cost.coerceIn(0L, 1_000_000_000L).toInt()
            }
            docRef.set(payload).await()
            count++
        }
        return count
    }

    private suspend fun syncTariffs(
        userRoot: DocumentReference,
        uid: String,
        tariffs: List<UtilityTariff>,
        nowMs: Long,
    ): Int {
        val col = userRoot.collection("tariffs")
        val nowTs = Timestamp(Date(nowMs))
        var count = 0
        for (tariff in tariffs) {
            val docId = tariff.id.trim().take(128)
            if (docId.isEmpty()) continue
            val docRef = col.document(docId)
            val existingCreatedAt =
                runCatching { docRef.get().await().getTimestamp("createdAt") }.getOrNull()
            val safeCurrency =
                tariff.currencyCode.uppercase(Locale.US).filter { it in 'A'..'Z' }.let {
                    if (it.length == 3) it else "USD"
                }
            val tiersJson =
                json.encodeToString(
                    TariffTiersPayload(
                        modelType = tariff.modelType,
                        nightRatePerUnitCents = tariff.nightRatePerUnitCents,
                        defaultDayShare = tariff.defaultDayShare,
                        solarExportCreditCents = tariff.solarExportCreditCents,
                        billingCycleStartDay = tariff.billingCycleStartDay,
                        blocks = tariff.blocks,
                        touWindows = tariff.touWindows,
                    ),
                ).take(16_384)
            val payload =
                mutableMapOf<String, Any>(
                    "tenantId" to TenantConfig.APP_TENANT_ID,
                    "ownerUid" to uid,
                    "tariffId" to docId,
                    "name" to tariff.name.trim().ifEmpty { "Tariff" }.take(80),
                    "utilityType" to tariff.utilityType.firestoreValue,
                    "unit" to tariff.unit.firestoreValue,
                    "currencyCode" to safeCurrency,
                    "ratePerUnitCents" to tariff.ratePerUnitCents.coerceIn(0.0, 1_000_000.0),
                    "standingChargePerDayCents" to tariff.standingChargePerDayCents.coerceIn(0.0, 1_000_000.0),
                    "tiersJson" to tiersJson,
                    "createdAt" to (existingCreatedAt ?: Timestamp(Date(tariff.createdAtMs.coerceAtLeast(1L)))),
                    "updatedAt" to nowTs,
                )
            tariff.effectiveFrom?.takeIf { dateRegex.matches(it) }?.let { payload["effectiveFrom"] = it }
            tariff.effectiveTo?.takeIf { dateRegex.matches(it) }?.let { payload["effectiveTo"] = it }
            docRef.set(payload).await()
            count++
        }
        return count
    }

    private suspend fun syncStatsDoc(
        userRoot: DocumentReference,
        uid: String,
        telemetry: MeterTelemetrySummary,
        nowMs: Long,
    ) {
        val statsRef = userRoot.collection("stats").document("summary")
        val existingCreatedAt =
            runCatching { statsRef.get().await().getTimestamp("createdAt") }.getOrNull()
        val nowTs = Timestamp(Date(nowMs))
        val payload =
            mutableMapOf<String, Any>(
                "tenantId" to TenantConfig.APP_TENANT_ID,
                "ownerUid" to uid,
                "totalMeters" to telemetry.totalMeters.coerceIn(0, 500),
                "totalReadings" to telemetry.totalReadings.coerceIn(0, 1_000_000),
                "totalOcrScans" to telemetry.totalOcrScans.coerceIn(0, 1_000_000),
                "createdAt" to (existingCreatedAt ?: nowTs),
                "updatedAt" to nowTs,
            )
        telemetry.lastReadingAtMs?.takeIf { it > 0L }?.let {
            payload["lastReadingAt"] = Timestamp(Date(it))
        }
        statsRef.set(payload).await()
    }

    private fun writeLocalPreviewSnapshot(
        signedIn: AccountState.SignedIn?,
        meters: List<UtilityMeter>,
        readings: List<MeterReading>,
        tariffs: List<UtilityTariff>,
        telemetry: MeterTelemetrySummary,
        nowMs: Long,
    ): Result<CloudSyncOutcome> {
        val dir = File(context.filesDir, "tenant_preview").apply { mkdirs() }
        val file = File(dir, "${TenantConfig.APP_TENANT_ID}-sync-preview.txt")
        val uid = signedIn?.uid ?: "local-preview"
        file.writeText(
            "tenant=${TenantConfig.APP_TENANT_ID}\n" +
                "uid=$uid\n" +
                "meters=${meters.size}\n" +
                "readings=${readings.size}\n" +
                "tariffs=${tariffs.size}\n" +
                "ocrScans=${telemetry.totalOcrScans}\n",
            Charsets.UTF_8,
        )
        val path = "tenants/${TenantConfig.APP_TENANT_ID}/users/$uid (Preview)"
        return Result.success(
            CloudSyncOutcome(
                syncedAtMs = nowMs,
                destinationPath = path,
                metersSynced = meters.size,
                readingsSynced = readings.size,
                tariffsSynced = tariffs.size,
                summary =
                "Local Preview synced ${meters.size} meter(s) & ${readings.size} reading(s) " +
                    "for tenant '${TenantConfig.APP_TENANT_ID}'.",
            ),
        )
    }
}
