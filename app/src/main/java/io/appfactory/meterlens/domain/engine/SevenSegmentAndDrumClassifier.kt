package io.appfactory.meterlens.domain.engine

import io.appfactory.meterlens.domain.model.MeterDisplayStyle
import io.appfactory.meterlens.domain.model.NormalizedRect
import io.appfactory.meterlens.domain.model.OcrCaptureResult
import io.appfactory.meterlens.domain.model.RecognizedDigit
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sqrt

data class GrayscaleImage(val width: Int, val height: Int, val luma: FloatArray)

object SevenSegmentAndDrumClassifier {
    private val sevenSegmentPatterns: List<Pair<Char, DoubleArray>> =
        listOf(
            '0' to doubleArrayOf(1.0, 1.0, 1.0, 1.0, 1.0, 1.0, -1.0),
            '1' to doubleArrayOf(-1.0, 1.0, 1.0, -1.0, -1.0, -1.0, -1.0),
            '2' to doubleArrayOf(1.0, 1.0, -1.0, 1.0, 1.0, -1.0, 1.0),
            '3' to doubleArrayOf(1.0, 1.0, 1.0, 1.0, -1.0, -1.0, 1.0),
            '4' to doubleArrayOf(-1.0, 1.0, 1.0, -1.0, -1.0, 1.0, 1.0),
            '5' to doubleArrayOf(1.0, -1.0, 1.0, 1.0, -1.0, 1.0, 1.0),
            '6' to doubleArrayOf(1.0, -1.0, 1.0, 1.0, 1.0, 1.0, 1.0),
            '6' to doubleArrayOf(0.15, -1.0, 1.0, 1.0, 1.0, 1.0, 1.0),
            '7' to doubleArrayOf(1.0, 1.0, 1.0, -1.0, -1.0, -1.0, -1.0),
            '7' to doubleArrayOf(1.0, 1.0, 1.0, -1.0, -1.0, 0.7, -1.0),
            '8' to doubleArrayOf(1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0),
            '9' to doubleArrayOf(1.0, 1.0, 1.0, 1.0, -1.0, 1.0, 1.0),
            '9' to doubleArrayOf(1.0, 1.0, 1.0, 0.15, -1.0, 1.0, 1.0),
        )

    private val drumTemplates: Map<Char, IntArray> =
        mapOf(
            '0' to intArrayOf(
                0, 1, 1, 1, 0, 1, 0, 0, 0, 1, 1, 0, 0, 1, 1,
                1, 0, 1, 0, 1, 1, 1, 0, 0, 1, 1, 0, 0, 0, 1, 0, 1, 1, 1, 0,
            ),
            '1' to intArrayOf(
                0, 0, 1, 0, 0, 0, 1, 1, 0, 0, 0, 0, 1, 0, 0,
                0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 1, 1, 1, 0,
            ),
            '2' to intArrayOf(
                0, 1, 1, 1, 0, 1, 0, 0, 0, 1, 0, 0, 0, 0, 1,
                0, 0, 1, 1, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0, 0, 1, 1, 1, 1, 1,
            ),
            '3' to intArrayOf(
                1, 1, 1, 1, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1,
                0, 1, 1, 1, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 1, 1, 1, 1, 0,
            ),
            '4' to intArrayOf(
                0, 0, 0, 1, 0, 0, 0, 1, 1, 0, 0, 1, 0, 1, 0,
                1, 0, 0, 1, 0, 1, 1, 1, 1, 1, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0,
            ),
            '5' to intArrayOf(
                1, 1, 1, 1, 1, 1, 0, 0, 0, 0, 1, 1, 1, 1, 0,
                0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 1, 0, 0, 0, 1, 0, 1, 1, 1, 0,
            ),
            '6' to intArrayOf(
                0, 1, 1, 1, 0, 1, 0, 0, 0, 0, 1, 1, 1, 1, 0,
                1, 0, 0, 0, 1, 1, 0, 0, 0, 1, 1, 0, 0, 0, 1, 0, 1, 1, 1, 0,
            ),
            '7' to intArrayOf(
                1, 1, 1, 1, 1, 0, 0, 0, 0, 1, 0, 0, 0, 1, 0,
                0, 0, 1, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0,
            ),
            '8' to intArrayOf(
                0, 1, 1, 1, 0, 1, 0, 0, 0, 1, 1, 0, 0, 0, 1,
                0, 1, 1, 1, 0, 1, 0, 0, 0, 1, 1, 0, 0, 0, 1, 0, 1, 1, 1, 0,
            ),
            '9' to intArrayOf(
                0, 1, 1, 1, 0, 1, 0, 0, 0, 1, 1, 0, 0, 0, 1,
                0, 1, 1, 1, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 1, 1, 1, 0,
            ),
        )

    internal fun drumTemplateFor(ch: Char): IntArray? = drumTemplates[ch]

    fun recognize(
        roiImage: GrayscaleImage,
        dialDigits: Int,
        decimalPlaces: Int,
        displayStyle: MeterDisplayStyle,
        engineLabel: String = "Open-Source 7-Seg/Drum OCR",
    ): OcrCaptureResult {
        val safeDigits = dialDigits.coerceIn(3, 12)
        val safeDecimals = decimalPlaces.coerceIn(0, min(4, safeDigits - 1))
        if (roiImage.width < 12 || roiImage.height < 10 || roiImage.luma.size < roiImage.width * roiImage.height) {
            return emptyFallbackResult(safeDigits, safeDecimals, displayStyle, engineLabel)
        }

        val (binaryMask, glareScore) = MeterRoiSegmenter.binarizeWithGlareCompensation(roiImage)
        val maskBox = BinaryMask(binaryMask, roiImage.width, roiImage.height)
        val slots = MeterRoiSegmenter.segmentDigitSlots(maskBox, safeDigits)
        val recognized =
            slots.mapIndexed { idx, bounds ->
                classifySlot(
                    maskBox = maskBox,
                    slotIndex = idx,
                    bounds = bounds,
                    isDecimal = idx >= (safeDigits - safeDecimals),
                    displayStyle = displayStyle,
                )
            }
        return assembleResult(recognized, safeDecimals, glareScore, engineLabel, displayStyle)
    }

    fun assembleResult(
        digits: List<RecognizedDigit>,
        decimalPlaces: Int,
        glareRiskScore: Float,
        engineLabel: String,
        displayStyle: MeterDisplayStyle,
    ): OcrCaptureResult {
        val intDigits = (digits.size - decimalPlaces).coerceAtLeast(1)
        val rawString = digits.joinToString(separator = "") { it.digit.toString() }
        val formatted =
            if (decimalPlaces > 0 && rawString.length > intDigits) {
                rawString.substring(0, intDigits) + "." + rawString.substring(intDigits)
            } else {
                rawString
            }
        val avgConfidence = if (digits.isNotEmpty()) digits.map { it.confidence }.average().toFloat() else 0f
        return OcrCaptureResult(
            digits = digits,
            parsedValue = formatted.toDoubleOrNull(),
            formattedValue = formatted,
            overallConfidence = avgConfidence,
            glareRiskScore = glareRiskScore,
            engineLabel = engineLabel,
            displayStyle = displayStyle,
        )
    }

    private fun classifySlot(
        maskBox: BinaryMask,
        slotIndex: Int,
        bounds: PixelBox,
        isDecimal: Boolean,
        displayStyle: MeterDisplayStyle,
    ): RecognizedDigit {
        val segScores = scoreSevenSegments(maskBox, bounds)
        val drumScores = scoreDrumTemplates(maskBox, bounds)
        val segWeight = if (displayStyle == MeterDisplayStyle.SEVEN_SEGMENT_LCD) 0.92 else 0.12
        val combined =
            ('0'..'9').associateWith { c ->
                (segScores[c] ?: 0.0) * segWeight + (drumScores[c] ?: 0.0) * (1.0 - segWeight)
            }
        val ranked = combined.entries.sortedByDescending { it.value }
        val top = ranked.first()
        val margin = (top.value - (ranked.getOrNull(1)?.value ?: 0.0)).coerceAtLeast(0.0)
        val confidence =
            (0.42 + 0.36 * top.value.coerceIn(0.0, 1.0) + 0.35 * (1.0 - exp(-margin * 6.5)))
                .toFloat()
                .coerceIn(0.28f, 0.99f)
        return RecognizedDigit(
            index = slotIndex,
            digit = top.key,
            confidence = confidence,
            isDecimal = isDecimal,
            alternatives = ranked.drop(1).take(3).map { it.key },
            box =
            NormalizedRect(
                left = bounds.left.toFloat() / maskBox.width,
                top = bounds.top.toFloat() / maskBox.height,
                right = (bounds.right + 1).toFloat() / maskBox.width,
                bottom = (bounds.bottom + 1).toFloat() / maskBox.height,
            ),
        )
    }

    private fun scoreSevenSegments(maskBox: BinaryMask, box: PixelBox): Map<Char, Double> {
        val w = max(1, box.right - box.left + 1)
        val h = max(1, box.bottom - box.top + 1)
        if (w.toDouble() / h.toDouble() < 0.36 &&
            sampleNormRect(maskBox, box, floatArrayOf(0f, 0f, 1f, 1f)) > 0.32
        ) {
            return ('0'..'9').associateWith { if (it == '1') 0.98 else 0.15 }
        }
        val zones =
            arrayOf(
                floatArrayOf(0.22f, 0.00f, 0.78f, 0.20f),
                floatArrayOf(0.70f, 0.10f, 1.00f, 0.48f),
                floatArrayOf(0.70f, 0.52f, 1.00f, 0.90f),
                floatArrayOf(0.22f, 0.80f, 0.78f, 1.00f),
                floatArrayOf(0.00f, 0.52f, 0.30f, 0.90f),
                floatArrayOf(0.00f, 0.10f, 0.30f, 0.48f),
                floatArrayOf(0.22f, 0.41f, 0.78f, 0.59f),
            )
        val observed = zones.map { if (sampleNormRect(maskBox, box, it) > 0.22) 1.0 else -1.0 }
        val bestPerDigit = mutableMapOf<Char, Double>()
        for ((digit, template) in sevenSegmentPatterns) {
            val dot = (0 until 7).sumOf { observed[it] * template[it] }
            val norm = (0 until 7).sumOf { abs(template[it]) }
            val sim = ((dot / max(1.0, norm)) + 1.0) / 2.0
            if (sim > (bestPerDigit[digit] ?: 0.0)) bestPerDigit[digit] = sim
        }
        return bestPerDigit
    }

    private fun scoreDrumTemplates(maskBox: BinaryMask, box: PixelBox): Map<Char, Double> {
        val w = max(1, box.right - box.left + 1)
        val h = max(1, box.bottom - box.top + 1)
        val aspect = w.toDouble() / h.toDouble()
        val paddedBox =
            if (aspect < 0.46) {
                val targetW = (h * 0.63).roundToInt()
                val padSide = ((targetW - w) / 2).coerceAtLeast(0)
                PixelBox(
                    left = (box.left - padSide).coerceAtLeast(0),
                    top = box.top,
                    right = (box.right + padSide).coerceAtMost(maskBox.width - 1),
                    bottom = box.bottom,
                )
            } else {
                box
            }
        val grid = DoubleArray(35)
        for (idx in 0 until 35) {
            val gx = idx % 5
            val gy = idx / 5
            val rect = floatArrayOf(gx / 5f, gy / 7f, (gx + 1) / 5f, (gy + 1) / 7f)
            grid[idx] = sampleNormRect(maskBox, paddedBox, rect)
        }
        val gridNorm = sqrt(grid.sumOf { it * it }).coerceAtLeast(1e-5)
        return drumTemplates.mapValues { (_, tpl) ->
            var dot = 0.0
            var tplNormSq = 0.0
            for (i in 0 until 35) {
                val t = if (tpl[i] == 1) 1.0 else -0.45
                dot += grid[i] * t
                tplNormSq += t * t
            }
            (((dot / (gridNorm * sqrt(tplNormSq))) + 1.0) / 2.0).coerceIn(0.0, 1.0)
        }
    }

    private fun sampleNormRect(maskBox: BinaryMask, box: PixelBox, r: FloatArray): Double {
        val w = box.right - box.left + 1
        val h = box.bottom - box.top + 1
        val x0 = (box.left + (w * r[0]).roundToInt()).coerceIn(box.left, box.right)
        val x1 = (box.left + (w * r[2]).roundToInt()).coerceIn(x0 + 1, box.right + 1)
        val y0 = (box.top + (h * r[1]).roundToInt()).coerceIn(box.top, box.bottom)
        val y1 = (box.top + (h * r[3]).roundToInt()).coerceIn(y0 + 1, box.bottom + 1)
        var hits = 0
        var count = 0
        for (y in y0 until y1) {
            for (x in x0 until x1) {
                if (maskBox.pixels[y * maskBox.width + x]) hits++
                count++
            }
        }
        return if (count == 0) 0.0 else hits.toDouble() / count.toDouble()
    }

    private fun emptyFallbackResult(
        digitCount: Int,
        decimalPlaces: Int,
        style: MeterDisplayStyle,
        engineLabel: String,
    ): OcrCaptureResult {
        val digits =
            (0 until digitCount).map { idx ->
                RecognizedDigit(
                    index = idx,
                    digit = '0',
                    confidence = 0.3f,
                    isDecimal = idx >= digitCount - decimalPlaces,
                    alternatives = listOf('8', '6', '9'),
                    box = NormalizedRect(0f, 0f, 1f, 1f),
                )
            }
        return assembleResult(digits, decimalPlaces, 0f, engineLabel, style)
    }

    fun formatValueForDisplay(value: Double, dialDigits: Int, decimalPlaces: Int): String {
        val safeValue = if (value.isFinite() && value >= 0.0) value else 0.0
        val safeDecimals = decimalPlaces.coerceIn(0, 6)
        val safeDialDigits = dialDigits.coerceIn(1, 16)
        val factor = 10.0.pow(safeDecimals)
        val scaledRaw = safeValue * factor
        val scaled =
            if (scaledRaw.isFinite()) {
                scaledRaw.coerceAtMost(Long.MAX_VALUE.toDouble() / 2.0).roundToLong().coerceAtLeast(0L)
            } else {
                0L
            }
        val raw = scaled.toString().padStart(safeDialDigits, '0')
        val intDigits = (raw.length - safeDecimals).coerceAtLeast(1)
        return if (safeDecimals > 0 && raw.length > intDigits) {
            raw.substring(0, intDigits) + "." + raw.substring(intDigits)
        } else {
            raw
        }
    }
}
