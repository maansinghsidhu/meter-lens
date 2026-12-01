package io.appfactory.meterlens.platform

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.meterlens.BuildConfig
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException

private val Context.entitlementDataStore by preferencesDataStore(name = "entitlements")

/**
 * Local DataStore-backed EntitlementRepository for pre-Play-Console builds and FOSS builds.
 * Lets users and QA toggle between FREE and PRO_PREVIEW at runtime with zero billing dependency.
 */
class LocalPreviewEntitlementRepository(
    private val context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : EntitlementRepository {
    private val _tier = MutableStateFlow(AppTier.FREE)
    private val _source = MutableStateFlow(EntitlementSource.DEFAULT_FREE)
    private val _isLoaded = MutableStateFlow(false)

    override val tier: StateFlow<AppTier> = _tier.asStateFlow()
    override val source: StateFlow<EntitlementSource> = _source.asStateFlow()
    override val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()
    override val isBillingLive: Boolean = BuildConfig.BILLING_ENABLED

    private val exceptionHandler = CoroutineExceptionHandler { _, _ ->
        applyTier(AppTier.FREE)
        _isLoaded.value = true
    }

    init {
        scope.launch(exceptionHandler) { refreshEntitlements() }
    }

    override suspend fun setPreviewTier(tier: AppTier) {
        context.entitlementDataStore.edit { prefs ->
            prefs[TIER_KEY] = tier.name
        }
        applyTier(tier)
        _isLoaded.value = true
    }

    override suspend fun refreshEntitlements() {
        val parsed = readSavedTier(context)
        applyTier(parsed)
        _isLoaded.value = true
    }

    private fun applyTier(newTier: AppTier) {
        _tier.value = newTier
        _source.value =
            if (newTier == AppTier.PRO) {
                EntitlementSource.LOCAL_PREVIEW_UNLOCK
            } else {
                EntitlementSource.DEFAULT_FREE
            }
    }

    companion object {
        private val TIER_KEY = stringPreferencesKey("preview_tier")

        suspend fun readSavedTier(context: Context): AppTier {
            val saved =
                runCatching {
                    context.entitlementDataStore.data
                        .catch { err ->
                            if (err is IOException) emit(emptyPreferences()) else throw err
                        }.first()[TIER_KEY]
                }.getOrNull()
            return runCatching { AppTier.valueOf(saved ?: AppTier.FREE.name) }.getOrDefault(AppTier.FREE)
        }
    }
}
