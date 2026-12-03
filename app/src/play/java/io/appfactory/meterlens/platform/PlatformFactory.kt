package io.appfactory.meterlens.platform

import android.content.Context

object PlatformFactory {
    fun createAuthRepository(context: Context): AccountAuthRepository = PlatformAccountAuthRepository(context)

    fun createCloudSyncRepository(context: Context): CloudSyncRepository = PlatformCloudSyncRepository(context)

    fun createMeterOcrEngine(): MeterOcrEngine = PlatformMeterOcrEngine()

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()
}
