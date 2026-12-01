package io.appfactory.meterlens.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MeterDao {
    @Query("SELECT * FROM utility_meters ORDER BY pinnedToWidget DESC, createdAtMs ASC")
    fun observeMeters(): Flow<List<UtilityMeterEntity>>

    @Query("SELECT * FROM utility_meters ORDER BY pinnedToWidget DESC, createdAtMs ASC")
    suspend fun getMetersSync(): List<UtilityMeterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeters(meters: List<UtilityMeterEntity>)

    @Query("DELETE FROM utility_meters WHERE id = :id")
    suspend fun deleteMeterById(id: String)
}

@Dao
interface ReadingDao {
    @Query("SELECT * FROM meter_readings ORDER BY recordedAtMs DESC")
    fun observeReadings(): Flow<List<MeterReadingEntity>>

    @Query("SELECT * FROM meter_readings WHERE meterId = :meterId ORDER BY recordedAtMs DESC")
    fun observeReadingsForMeter(meterId: String): Flow<List<MeterReadingEntity>>

    @Query("SELECT * FROM meter_readings WHERE meterId = :meterId ORDER BY recordedAtMs DESC")
    suspend fun getReadingsForMeterSync(meterId: String): List<MeterReadingEntity>

    @Query("SELECT * FROM meter_readings ORDER BY recordedAtMs DESC")
    suspend fun getReadingsSync(): List<MeterReadingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReadings(readings: List<MeterReadingEntity>)

    @Query("DELETE FROM meter_readings WHERE id = :id")
    suspend fun deleteReadingById(id: String)
}

@Dao
interface TariffDao {
    @Query("SELECT * FROM utility_tariffs ORDER BY createdAtMs ASC")
    fun observeTariffs(): Flow<List<UtilityTariffEntity>>

    @Query("SELECT * FROM utility_tariffs ORDER BY createdAtMs ASC")
    suspend fun getTariffsSync(): List<UtilityTariffEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTariffs(tariffs: List<UtilityTariffEntity>)

    @Query("DELETE FROM utility_tariffs WHERE id = :id")
    suspend fun deleteTariffById(id: String)
}
