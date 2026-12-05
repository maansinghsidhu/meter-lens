package io.appfactory.meterlens.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.room.withTransaction
import io.appfactory.meterlens.R
import io.appfactory.meterlens.data.local.MeterLensDatabase
import io.appfactory.meterlens.data.local.MeterLensMapper
import io.appfactory.meterlens.data.media.PhotoProofStore
import io.appfactory.meterlens.data.media.SavedPhotoProof
import io.appfactory.meterlens.data.preferences.UserPreferencesRepository
import io.appfactory.meterlens.domain.engine.CsvImportReport
import io.appfactory.meterlens.domain.engine.EcasCsvCodec
import io.appfactory.meterlens.domain.engine.JsonBackupCodec
import io.appfactory.meterlens.domain.engine.MeterLensBackupSnapshot
import io.appfactory.meterlens.domain.model.MeterReading
import io.appfactory.meterlens.domain.model.MeterTelemetrySummary
import io.appfactory.meterlens.domain.model.TariffBlock
import io.appfactory.meterlens.domain.model.TouWindow
import io.appfactory.meterlens.domain.model.UtilityMeter
import io.appfactory.meterlens.domain.model.UtilityTariff
import io.appfactory.meterlens.platform.AppLocaleManager
import io.appfactory.meterlens.platform.MeterLensGlanceWidget
import io.appfactory.meterlens.platform.TenantSyncBundle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MeterPortabilityService(
    private val context: Context,
    private val database: MeterLensDatabase,
    private val prefs: UserPreferencesRepository,
    private val photoProofStore: PhotoProofStore,
) {
    private val meterDao = database.meterDao()
    private val readingDao = database.readingDao()
    private val tariffDao = database.tariffDao()
    suspend fun attachBitmapProof(bitmap: Bitmap, meterId: String, readingId: String): Result<SavedPhotoProof> =
        photoProofStore.saveBitmapProof(bitmap, meterId, readingId)

    suspend fun attachUriProof(uri: Uri, meterId: String, readingId: String): Result<SavedPhotoProof> =
        photoProofStore.saveUriProof(uri, meterId, readingId)

    suspend fun importEcasCsv(csvContent: String): CsvImportReport = withContext(Dispatchers.IO) {
        val existing = meterDao.getMetersSync().map(MeterLensMapper::toDomain)
        val report = EcasCsvCodec.parseEcasCsv(csvContent, existing)
        database.withTransaction {
            if (report.newMeters.isNotEmpty()) {
                meterDao.upsertMeters(report.newMeters.map(MeterLensMapper::toEntity))
            }
            if (report.importedReadings.isNotEmpty()) {
                readingDao.upsertReadings(report.importedReadings.map(MeterLensMapper::toEntity))
            }
        }
        MeterLensGlanceWidget.refreshAll(context)
        report
    }

    suspend fun exportAllCsv(): String = withContext(Dispatchers.IO) {
        val meters = meterDao.getMetersSync().map(MeterLensMapper::toDomain)
        val readings = readingDao.getReadingsSync().map(MeterLensMapper::toDomain)
        EcasCsvCodec.exportCsv(meters, readings)
    }

    suspend fun exportJsonBackup(): String = withContext(Dispatchers.IO) {
        val meters = meterDao.getMetersSync().map(MeterLensMapper::toDomain)
        val readings = readingDao.getReadingsSync().map(MeterLensMapper::toDomain)
        val tariffs = tariffDao.getTariffsSync().map(MeterLensMapper::toDomain)
        JsonBackupCodec.encode(meters, readings, tariffs)
    }

    suspend fun restoreJsonBackup(rawJson: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val decoded = JsonBackupCodec.decode(rawJson).getOrThrow()
            var restoredMeters = 0
            var restoredReadings = 0
            var restoredTariffs = 0
            database.withTransaction {
                val existingMeterIds = meterDao.getMetersSync().map { it.id }.toSet()
                val sanitized = BackupSanitizer.sanitize(decoded, existingMeterIds, photoProofStore)
                tariffDao.upsertTariffs(sanitized.tariffs.map(MeterLensMapper::toEntity))
                meterDao.upsertMeters(sanitized.meters.map(MeterLensMapper::toEntity))
                readingDao.upsertReadings(sanitized.readings.map(MeterLensMapper::toEntity))
                restoredMeters = sanitized.meters.size
                restoredReadings = sanitized.readings.size
                restoredTariffs = sanitized.tariffs.size
            }
            MeterLensGlanceWidget.refreshAll(context)
            AppLocaleManager
                .wrapContext(context)
                .getString(R.string.msg_restored_backup_format, restoredMeters, restoredReadings, restoredTariffs)
        }
    }

    suspend fun getSyncBundle(): TenantSyncBundle = withContext(Dispatchers.IO) {
        val meters = meterDao.getMetersSync().map(MeterLensMapper::toDomain)
        val readings = readingDao.getReadingsSync().map(MeterLensMapper::toDomain)
        val tariffs = tariffDao.getTariffsSync().map(MeterLensMapper::toDomain)
        val settings = prefs.getSettingsSync()
        val telemetry =
            MeterTelemetrySummary(
                totalMeters = meters.size,
                totalReadings = readings.size,
                totalOcrScans = settings.totalOcrScans,
                lastReadingAtMs = readings.maxOfOrNull { it.recordedAtMs },
            )
        TenantSyncBundle(meters = meters, readings = readings, tariffs = tariffs, telemetry = telemetry)
    }
}

private object BackupSanitizer {
    private const val MIN_EPOCH_MS = 0L
    private const val MAX_EPOCH_MS = 4_102_444_800_000L

    fun sanitize(
        snapshot: MeterLensBackupSnapshot,
        existingMeterIds: Set<String>,
        photoProofStore: PhotoProofStore,
    ): MeterLensBackupSnapshot {
        require(snapshot.meters.none { it.id.isBlank() }) { "Backup contains a meter with a blank ID." }
        require(snapshot.tariffs.none { it.id.isBlank() }) { "Backup contains a tariff with a blank ID." }
        require(snapshot.readings.none { it.id.isBlank() }) { "Backup contains a reading with a blank ID." }

        val cleanTariffs = snapshot.tariffs.map(::sanitizeTariff)
        val cleanMeters = snapshot.meters.map(::sanitizeMeter)
        val validMeterIds = existingMeterIds + cleanMeters.map { it.id }
        val cleanReadings = snapshot.readings.map { sanitizeReading(it, validMeterIds, photoProofStore) }
        return snapshot.copy(meters = cleanMeters, readings = cleanReadings, tariffs = cleanTariffs)
    }

    private fun sanitizeMeter(meter: UtilityMeter): UtilityMeter = meter.copy(
        name = meter.name.trim().ifEmpty { "Utility Meter" }.take(80),
        notes = meter.notes.trim().take(500),
        dialDigits = meter.dialDigits.coerceIn(4, 12),
        decimalPlaces = meter.decimalPlaces.coerceIn(0, 4),
        createdAtMs = meter.createdAtMs.coerceIn(MIN_EPOCH_MS, MAX_EPOCH_MS),
        updatedAtMs = meter.updatedAtMs.coerceIn(MIN_EPOCH_MS, MAX_EPOCH_MS),
    )

    private fun sanitizeTariff(tariff: UtilityTariff): UtilityTariff = tariff.copy(
        name = tariff.name.trim().ifEmpty { "Utility Tariff" }.take(80),
        currencyCode = tariff.currencyCode.trim().ifEmpty { "USD" }.take(6),
        ratePerUnitCents = finiteNonNeg(tariff.ratePerUnitCents),
        nightRatePerUnitCents = finiteNonNeg(tariff.nightRatePerUnitCents),
        standingChargePerDayCents = finiteNonNeg(tariff.standingChargePerDayCents),
        solarExportCreditCents = finiteNonNeg(tariff.solarExportCreditCents),
        defaultDayShare = if (tariff.defaultDayShare.isFinite()) tariff.defaultDayShare.coerceIn(0.0, 1.0) else 0.65,
        blocks = tariff.blocks.map(::sanitizeBlock),
        touWindows = tariff.touWindows.map(::sanitizeTouWindow),
        createdAtMs = tariff.createdAtMs.coerceIn(MIN_EPOCH_MS, MAX_EPOCH_MS),
        updatedAtMs = tariff.updatedAtMs.coerceIn(MIN_EPOCH_MS, MAX_EPOCH_MS),
    )

    private fun sanitizeBlock(block: TariffBlock): TariffBlock = block.copy(
        limitUnits = block.limitUnits?.takeIf { it.isFinite() && it >= 0.0 },
        ratePerUnitCents = finiteNonNeg(block.ratePerUnitCents),
    )

    private fun sanitizeTouWindow(window: TouWindow): TouWindow = window.copy(
        ratePerUnitCents = finiteNonNeg(window.ratePerUnitCents),
        estimatedShare = if (window.estimatedShare.isFinite()) window.estimatedShare.coerceIn(0.0, 1.0) else 0.33,
    )

    private fun sanitizeReading(
        reading: MeterReading,
        validMeterIds: Set<String>,
        photoProofStore: PhotoProofStore,
    ): MeterReading {
        require(reading.meterId in validMeterIds) {
            "Backup reading references unknown meter ID '${reading.meterId}'."
        }
        require(reading.value.isFinite() && reading.value >= 0.0) {
            "Backup reading '${reading.id}' contains a non-finite or negative value."
        }
        val cleanSecondary = reading.secondaryValue?.takeIf { it.isFinite() && it >= 0.0 }
        val trustedProofPath = reading.photoProofPath?.takeIf { photoProofStore.isProofPathInsideRoot(it) }
        return reading.copy(
            value = reading.value,
            secondaryValue = cleanSecondary,
            recordedAtMs = reading.recordedAtMs.coerceIn(MIN_EPOCH_MS, MAX_EPOCH_MS),
            photoProofPath = trustedProofPath,
            photoCapturedAtMs =
            if (trustedProofPath != null) {
                reading.photoCapturedAtMs?.coerceIn(MIN_EPOCH_MS, MAX_EPOCH_MS)
            } else {
                null
            },
            photoSha256 = if (trustedProofPath != null) reading.photoSha256?.take(128) else null,
            notes = reading.notes.take(500),
            createdAtMs = reading.createdAtMs.coerceIn(MIN_EPOCH_MS, MAX_EPOCH_MS),
            updatedAtMs = reading.updatedAtMs.coerceIn(MIN_EPOCH_MS, MAX_EPOCH_MS),
        )
    }

    private fun finiteNonNeg(value: Double): Double = if (value.isFinite() && value >= 0.0) value else 0.0
}
