package io.appfactory.meterlens.platform

import android.graphics.Bitmap
import io.appfactory.meterlens.data.media.BitmapLumaExtractor
import io.appfactory.meterlens.domain.engine.SevenSegmentAndDrumClassifier
import io.appfactory.meterlens.domain.model.MeterDisplayStyle
import io.appfactory.meterlens.domain.model.NormalizedRect
import io.appfactory.meterlens.domain.model.OcrCaptureResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 100% Open-Source FOSS Meter OCR engine powered purely by Kotlin 7-segment & rolling-drum classification.
 */
class PlatformMeterOcrEngine : MeterOcrEngine {
    override val engineName: String = "Pure-Kotlin 7-Seg & Drum OCR"

    override suspend fun recognizeBitmap(
        bitmap: Bitmap,
        roiNormalized: NormalizedRect,
        dialDigits: Int,
        decimalPlaces: Int,
        displayStyle: MeterDisplayStyle,
    ): OcrCaptureResult = withContext(Dispatchers.Default) {
        val gray = BitmapLumaExtractor.cropToGrayscale(bitmap, roiNormalized)
        SevenSegmentAndDrumClassifier.recognize(
            roiImage = gray,
            dialDigits = dialDigits,
            decimalPlaces = decimalPlaces,
            displayStyle = displayStyle,
            engineLabel = engineName,
        )
    }
}
