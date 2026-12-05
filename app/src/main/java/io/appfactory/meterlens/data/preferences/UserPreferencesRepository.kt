package io.appfactory.meterlens.data.preferences

import android.content.Context
import androidx.annotation.StringRes
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.meterlens.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.meterLensPrefsDataStore by preferencesDataStore(name = "meter_lens_prefs")

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                SYSTEM -> R.string.theme_system
                LIGHT -> R.string.theme_light
                DARK -> R.string.theme_dark
            }
}

data class MeterLensSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val currencyCode: String = "USD",
    val reminderEnabled: Boolean = true,
    val reminderDayOfMonth: Int = 1,
    val reminderHour: Int = 9,
    val totalOcrScans: Int = 0,
    val lastCloudSyncAtMs: Long? = null,
    val lastCloudSyncSummary: String = "",
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val themeMode = stringPreferencesKey("theme_mode")
        val dynamicColor = booleanPreferencesKey("dynamic_color")
        val currencyCode = stringPreferencesKey("currency_code")
        val reminderEnabled = booleanPreferencesKey("reminder_enabled")
        val reminderDayOfMonth = intPreferencesKey("reminder_day_of_month")
        val reminderHour = intPreferencesKey("reminder_hour")
        val totalOcrScans = intPreferencesKey("total_ocr_scans")
        val lastCloudSyncAtMs = longPreferencesKey("last_cloud_sync_at_ms")
        val lastCloudSyncSummary = stringPreferencesKey("last_cloud_sync_summary")
    }

    val settingsFlow: Flow<MeterLensSettings> =
        context.meterLensPrefsDataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }.map(::mapSettings)

    suspend fun getSettingsSync(): MeterLensSettings = settingsFlow.first()

    suspend fun setThemeMode(themeMode: ThemeMode) {
        context.meterLensPrefsDataStore.edit { prefs ->
            prefs[Keys.themeMode] = themeMode.name
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.meterLensPrefsDataStore.edit { prefs ->
            prefs[Keys.dynamicColor] = enabled
        }
    }

    suspend fun setCurrencyCode(currencyCode: String) {
        context.meterLensPrefsDataStore.edit { prefs ->
            prefs[Keys.currencyCode] = currencyCode
        }
    }

    suspend fun setReminderConfig(enabled: Boolean, dayOfMonth: Int, hour: Int) {
        context.meterLensPrefsDataStore.edit { prefs ->
            prefs[Keys.reminderEnabled] = enabled
            prefs[Keys.reminderDayOfMonth] = dayOfMonth.coerceIn(1, 28)
            prefs[Keys.reminderHour] = hour.coerceIn(0, 23)
        }
    }

    suspend fun incrementOcrScans() {
        context.meterLensPrefsDataStore.edit { prefs ->
            val current = prefs[Keys.totalOcrScans] ?: 0
            prefs[Keys.totalOcrScans] = current + 1
        }
    }

    suspend fun recordCloudSync(atMs: Long, summary: String) {
        context.meterLensPrefsDataStore.edit { prefs ->
            prefs[Keys.lastCloudSyncAtMs] = atMs
            prefs[Keys.lastCloudSyncSummary] = summary
        }
    }

    suspend fun clearCloudSync() {
        context.meterLensPrefsDataStore.edit { prefs ->
            prefs.remove(Keys.lastCloudSyncAtMs)
            prefs.remove(Keys.lastCloudSyncSummary)
        }
    }

    private fun mapSettings(prefs: Preferences): MeterLensSettings {
        val rawTheme = prefs[Keys.themeMode] ?: ThemeMode.SYSTEM.name
        val themeMode = runCatching { ThemeMode.valueOf(rawTheme) }.getOrDefault(ThemeMode.SYSTEM)
        return MeterLensSettings(
            themeMode = themeMode,
            dynamicColor = prefs[Keys.dynamicColor] ?: false,
            currencyCode = prefs[Keys.currencyCode] ?: "USD",
            reminderEnabled = prefs[Keys.reminderEnabled] ?: true,
            reminderDayOfMonth = prefs[Keys.reminderDayOfMonth] ?: 1,
            reminderHour = prefs[Keys.reminderHour] ?: 9,
            totalOcrScans = prefs[Keys.totalOcrScans] ?: 0,
            lastCloudSyncAtMs = prefs[Keys.lastCloudSyncAtMs],
            lastCloudSyncSummary = prefs[Keys.lastCloudSyncSummary] ?: "",
        )
    }
}
