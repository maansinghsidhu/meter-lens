package io.appfactory.meterlens.platform

import android.content.Context

object PlatformFactory {
    fun createAuthRepository(@Suppress("UNUSED_PARAMETER") context: Context): AccountAuthRepository =
        PlatformAccountAuthRepository()

    fun createCloudSyncRepository(@Suppress("UNUSED_PARAMETER") context: Context): CloudSyncRepository =
        PlatformCloudSyncRepository()

    fun createMeterOcrEngine(): MeterOcrEngine = PlatformMeterOcrEngine()

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()
}
