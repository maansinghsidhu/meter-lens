package io.appfactory.meterlens.platform

import android.graphics.Bitmap
import android.os.Build
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import io.appfactory.meterlens.data.media.BitmapLumaExtractor
import io.appfactory.meterlens.domain.engine.SevenSegmentAndDrumClassifier
import io.appfactory.meterlens.domain.model.MeterDisplayStyle
import io.appfactory.meterlens.domain.model.NormalizedRect
import io.appfactory.meterlens.domain.model.OcrCaptureResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Play-flavor Meter OCR engine: runs our glare-compensated pure-Kotlin 7-segment & rolling-drum
 * classifier and augments uncertain digits with optional on-device ML Kit Text Recognition.
 * Falls back cleanly to pure-Kotlin classification under Robolectric or offline environments.
 */
class PlatformMeterOcrEngine : MeterOcrEngine {
    private val isRobolectric: Boolean =
        Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

    override val engineName: String = "Kotlin 7-Seg + ML Kit Assist"

    override suspend fun recognizeBitmap(
        bitmap: Bitmap,
        roiNormalized: NormalizedRect,
        dialDigits: Int,
        decimalPlaces: Int,
        displayStyle: MeterDisplayStyle,
    ): OcrCaptureResult = withContext(Dispatchers.Default) {
        val gray = BitmapLumaExtractor.cropToGrayscale(bitmap, roiNormalized)
        val kotlinResult =
            SevenSegmentAndDrumClassifier.recognize(
                roiImage = gray,
                dialDigits = dialDigits,
                decimalPlaces = decimalPlaces,
                displayStyle = displayStyle,
                engineLabel = "Open-Source 7-Seg/Drum OCR",
            )
        if (isRobolectric) return@withContext kotlinResult

        val mlKitDigits = runMlKitCropAssist(bitmap, roiNormalized) ?: return@withContext kotlinResult
        if (mlKitDigits.length != kotlinResult.digits.size) return@withContext kotlinResult

        val fusedDigits =
            kotlinResult.digits.mapIndexed { idx, kDigit ->
                val mlChar = mlKitDigits[idx]
                when {
                    mlChar == kDigit.digit ->
                        kDigit.copy(confidence = (kDigit.confidence + 0.08f).coerceAtMost(0.99f))
                    displayStyle == MeterDisplayStyle.MECHANICAL_DRUM && kDigit.confidence < 0.78f ->
                        kDigit.copy(
                            digit = mlChar,
                            confidence = 0.84f,
                            alternatives = (listOf(kDigit.digit) + kDigit.alternatives).distinct().take(3),
                        )
                    kDigit.confidence < 0.62f ->
                        kDigit.copy(
                            digit = mlChar,
                            confidence = 0.72f,
                            alternatives = (listOf(kDigit.digit) + kDigit.alternatives).distinct().take(3),
                        )
                    else -> kDigit
                }
            }
        SevenSegmentAndDrumClassifier.assembleResult(
            digits = fusedDigits,
            decimalPlaces = decimalPlaces,
            glareRiskScore = kotlinResult.glareRiskScore,
            engineLabel = engineName,
            displayStyle = displayStyle,
        )
    }

    private suspend fun runMlKitCropAssist(bitmap: Bitmap, roiNormalized: NormalizedRect): String? = try {
        val cropped = BitmapLumaExtractor.cropRegion(bitmap, roiNormalized) ?: return null
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val text = recognizer.process(InputImage.fromBitmap(cropped, 0)).await().text
        if (cropped !== bitmap) cropped.recycle()
        text.filter { it.isDigit() }.takeIf { it.isNotEmpty() }
    } catch (ce: CancellationException) {
        throw ce
    } catch (_: Throwable) {
        null
    }
}
