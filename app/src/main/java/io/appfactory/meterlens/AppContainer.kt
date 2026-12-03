package io.appfactory.meterlens

import android.content.Context
import io.appfactory.meterlens.data.export.DisputePdfExporter
import io.appfactory.meterlens.data.local.MeterLensDatabase
import io.appfactory.meterlens.data.media.PhotoProofStore
import io.appfactory.meterlens.data.preferences.UserPreferencesRepository
import io.appfactory.meterlens.data.repository.MeterLensRepository
import io.appfactory.meterlens.data.repository.MeterPortabilityService
import io.appfactory.meterlens.platform.AccountAuthRepository
import io.appfactory.meterlens.platform.CloudSyncRepository
import io.appfactory.meterlens.platform.EntitlementRepository
import io.appfactory.meterlens.platform.InAppReviewHelper
import io.appfactory.meterlens.platform.LocalPreviewEntitlementRepository
import io.appfactory.meterlens.platform.MeterOcrEngine
import io.appfactory.meterlens.platform.PlatformFactory

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: MeterLensDatabase by lazy { MeterLensDatabase.getInstance(appContext) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(appContext) }
    val photoProofStore: PhotoProofStore by lazy { PhotoProofStore(appContext) }
    val disputePdfExporter: DisputePdfExporter by lazy { DisputePdfExporter(appContext) }

    val repository: MeterLensRepository by lazy {
        MeterLensRepository(
            context = appContext,
            database = database,
            prefs = preferencesRepository,
            photoProofStore = photoProofStore,
        )
    }

    val portabilityService: MeterPortabilityService by lazy {
        MeterPortabilityService(
            context = appContext,
            database = database,
            prefs = preferencesRepository,
            photoProofStore = photoProofStore,
        )
    }

    val entitlementRepository: EntitlementRepository by lazy {
        LocalPreviewEntitlementRepository(appContext)
    }

    val authRepository: AccountAuthRepository by lazy {
        PlatformFactory.createAuthRepository(appContext)
    }

    val cloudSyncRepository: CloudSyncRepository by lazy {
        PlatformFactory.createCloudSyncRepository(appContext)
    }

    val meterOcrEngine: MeterOcrEngine by lazy {
        PlatformFactory.createMeterOcrEngine()
    }

    val inAppReviewHelper: InAppReviewHelper by lazy {
        PlatformFactory.createInAppReviewHelper()
    }
}
