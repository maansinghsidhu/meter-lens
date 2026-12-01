package io.appfactory.meterlens

import android.app.Application
import io.appfactory.meterlens.platform.MonthlyReminderWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MeterLensApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            val settings = runCatching { container.preferencesRepository.getSettingsSync() }.getOrNull()
            MonthlyReminderWorker.schedulePeriodicReminder(
                context = this@MeterLensApplication,
                enabled = settings?.reminderEnabled ?: true,
            )
        }
    }
}
