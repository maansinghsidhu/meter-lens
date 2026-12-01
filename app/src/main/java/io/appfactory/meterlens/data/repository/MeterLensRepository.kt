package io.appfactory.meterlens.data.repository

import android.content.Context
import androidx.room.withTransaction
import io.appfactory.meterlens.data.local.MeterLensDatabase
import io.appfactory.meterlens.data.local.MeterLensMapper
import io.appfactory.meterlens.data.media.PhotoProofStore
import io.appfactory.meterlens.data.preferences.UserPreferencesRepository
import io.appfactory.meterlens.domain.model.CaptureMethod
import io.appfactory.meterlens.domain.model.MeterReading
import io.appfactory.meterlens.domain.model.UtilityMeter
import io.appfactory.meterlens.domain.model.UtilityTariff
import io.appfactory.meterlens.domain.sample.SampleHomeGenerator
import io.appfactory.meterlens.platform.MeterLensGlanceWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class MeterLensRepository(
    private val context: Context,
    private val database: MeterLensDatabase,
    private val prefs: UserPreferencesRepository,
    private val photoProofStore: PhotoProofStore,
) {
    private val meterDao = database.meterDao()
    private val readingDao = database.readingDao()
    private val tariffDao = database.tariffDao()
    val metersFlow: Flow<List<UtilityMeter>> =
        meterDao.observeMeters().map { rows -> rows.map(MeterLensMapper::toDomain) }

    val readingsFlow: Flow<List<MeterReading>> =
        readingDao.observeReadings().map { rows -> rows.map(MeterLensMapper::toDomain) }

    val tariffsFlow: Flow<List<UtilityTariff>> =
        tariffDao.observeTariffs().map { rows -> rows.map(MeterLensMapper::toDomain) }

    suspend fun saveMeter(meter: UtilityMeter) {
        withContext(Dispatchers.IO) {
            meterDao.upsertMeters(listOf(MeterLensMapper.toEntity(meter)))
            MeterLensGlanceWidget.refreshAll(context)
        }
    }

    suspend fun deleteMeter(meterId: String) {
        withContext(Dispatchers.IO) {
            val meterReadings = readingDao.getReadingsForMeterSync(meterId)
            meterReadings.forEach { photoProofStore.deleteProof(it.photoProofPath) }
            meterDao.deleteMeterById(meterId)
            MeterLensGlanceWidget.refreshAll(context)
        }
    }

    suspend fun saveReading(reading: MeterReading) {
        withContext(Dispatchers.IO) {
            readingDao.upsertReadings(listOf(MeterLensMapper.toEntity(reading)))
            if (reading.captureMethod == CaptureMethod.OCR_CAMERA) {
                prefs.incrementOcrScans()
            }
            MeterLensGlanceWidget.refreshAll(context)
        }
    }

    suspend fun deleteReading(reading: MeterReading) {
        withContext(Dispatchers.IO) {
            photoProofStore.deleteProof(reading.photoProofPath)
            readingDao.deleteReadingById(reading.id)
            MeterLensGlanceWidget.refreshAll(context)
        }
    }

    suspend fun saveTariff(tariff: UtilityTariff) {
        withContext(Dispatchers.IO) {
            tariffDao.upsertTariffs(listOf(MeterLensMapper.toEntity(tariff)))
            MeterLensGlanceWidget.refreshAll(context)
        }
    }

    suspend fun deleteTariff(tariffId: String) {
        withContext(Dispatchers.IO) {
            tariffDao.deleteTariffById(tariffId)
            MeterLensGlanceWidget.refreshAll(context)
        }
    }

    suspend fun loadSampleHomeDataset() {
        withContext(Dispatchers.IO) {
            val currency = prefs.getSettingsSync().currencyCode
            val sample = SampleHomeGenerator.buildSampleDataset(currencyCode = currency)
            database.withTransaction {
                tariffDao.upsertTariffs(sample.tariffs.map(MeterLensMapper::toEntity))
                meterDao.upsertMeters(sample.meters.map(MeterLensMapper::toEntity))
                readingDao.upsertReadings(sample.readings.map(MeterLensMapper::toEntity))
            }
            MeterLensGlanceWidget.refreshAll(context)
        }
    }
}
