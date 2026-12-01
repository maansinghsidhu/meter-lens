package io.appfactory.meterlens.platform

import android.graphics.Bitmap
import io.appfactory.meterlens.domain.model.MeterDisplayStyle
import io.appfactory.meterlens.domain.model.NormalizedRect
import io.appfactory.meterlens.domain.model.OcrCaptureResult

/**
 * Dual-flavor on-device meter OCR adapter.
 * `foss` uses our pure-Kotlin 7-segment & rolling-drum classifier with zero proprietary dependencies.
 * `play` runs our pure-Kotlin classifier fused with optional on-device ML Kit Text Recognition assist.
 */
interface MeterOcrEngine {
    val engineName: String

    suspend fun recognizeBitmap(
        bitmap: Bitmap,
        roiNormalized: NormalizedRect,
        dialDigits: Int,
        decimalPlaces: Int,
        displayStyle: MeterDisplayStyle,
    ): OcrCaptureResult
}
