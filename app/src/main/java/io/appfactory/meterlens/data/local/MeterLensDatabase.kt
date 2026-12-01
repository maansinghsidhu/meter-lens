package io.appfactory.meterlens.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UtilityMeterEntity::class,
        MeterReadingEntity::class,
        UtilityTariffEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class MeterLensDatabase : RoomDatabase() {
    abstract fun meterDao(): MeterDao

    abstract fun readingDao(): ReadingDao

    abstract fun tariffDao(): TariffDao

    companion object {
        @Volatile
        private var instance: MeterLensDatabase? = null

        fun getInstance(context: Context): MeterLensDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                MeterLensDatabase::class.java,
                "meter_lens.db",
            ).build().also { instance = it }
        }

        internal fun resetInstanceForTesting() {
            synchronized(this) {
                runCatching { instance?.close() }
                instance = null
            }
        }
    }
}
