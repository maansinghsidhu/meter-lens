package io.appfactory.meterlens.domain.engine

import io.appfactory.meterlens.domain.model.MeterDisplayStyle
import kotlin.math.abs
import kotlin.math.exp

object SyntheticMeterRenderer {
    private val sevenSegmentMaskMap: Map<Char, BooleanArray> =
        mapOf(
            '0' to booleanArrayOf(true, true, true, true, true, true, false),
            '1' to booleanArrayOf(false, true, true, false, false, false, false),
            '2' to booleanArrayOf(true, true, false, true, true, false, true),
            '3' to booleanArrayOf(true, true, true, true, false, false, true),
            '4' to booleanArrayOf(false, true, true, false, false, true, true),
            '5' to booleanArrayOf(true, false, true, true, false, true, true),
            '6' to booleanArrayOf(true, false, true, true, true, true, true),
            '7' to booleanArrayOf(true, true, true, false, false, false, false),
            '8' to booleanArrayOf(true, true, true, true, true, true, true),
            '9' to booleanArrayOf(true, true, true, true, false, true, true),
        )

    private data class GlyphBounds(val ox: Int, val oy: Int, val dw: Int, val dh: Int)

    fun renderSyntheticMeterImage(
        digitsText: String,
        style: MeterDisplayStyle,
        addGlareBand: Boolean = false,
    ): GrayscaleImage {
        val clean = digitsText.filter { it.isDigit() }.ifEmpty { "014825" }
        val digitW = 28
        val gap = 8
        val pad = 12
        val width = pad * 2 + clean.length * digitW + (clean.length - 1) * gap
        val height = 64
        val luma = FloatArray(width * height) { 228f }

        clean.forEachIndexed { idx, ch ->
            val bounds = GlyphBounds(ox = pad + idx * (digitW + gap), oy = 10, dw = digitW, dh = 44)
            if (style == MeterDisplayStyle.SEVEN_SEGMENT_LCD) {
                drawSevenSegGlyph(luma, width, bounds, ch)
            } else {
                drawDrumGlyph(luma, width, bounds, ch)
            }
        }

        if (addGlareBand) {
            applySyntheticGlare(luma, width, height)
        }
        return GrayscaleImage(width, height, luma)
    }

    private fun applySyntheticGlare(luma: FloatArray, width: Int, height: Int) {
        for (y in 0 until height) {
            for (x in 0 until width) {
                val dist = abs(x - width * 0.42f) / 14f
                val boost = (90.0 * exp((-dist * dist).toDouble())).toFloat()
                luma[y * width + x] = (luma[y * width + x] + boost).coerceAtMost(254f)
            }
        }
    }

    private fun drawSevenSegGlyph(luma: FloatArray, imgW: Int, b: GlyphBounds, ch: Char) {
        val segs = sevenSegmentMaskMap[ch] ?: return
        val t = 4
        val segmentRects =
            arrayOf(
                intArrayOf(b.ox + t, b.oy, b.ox + b.dw - t, b.oy + t),
                intArrayOf(b.ox + b.dw - t, b.oy + 2, b.ox + b.dw, b.oy + b.dh / 2 - 1),
                intArrayOf(b.ox + b.dw - t, b.oy + b.dh / 2 + 1, b.ox + b.dw, b.oy + b.dh - 2),
                intArrayOf(b.ox + t, b.oy + b.dh - t, b.ox + b.dw - t, b.oy + b.dh),
                intArrayOf(b.ox, b.oy + b.dh / 2 + 1, b.ox + t, b.oy + b.dh - 2),
                intArrayOf(b.ox, b.oy + 2, b.ox + t, b.oy + b.dh / 2 - 1),
                intArrayOf(b.ox + t, b.oy + b.dh / 2 - 2, b.ox + b.dw - t, b.oy + b.dh / 2 + 2),
            )
        segmentRects.forEachIndexed { segIdx, r ->
            if (segs[segIdx]) {
                fillRect(luma, imgW, r)
            }
        }
    }

    private fun drawDrumGlyph(luma: FloatArray, imgW: Int, b: GlyphBounds, ch: Char) {
        val tpl = SevenSegmentAndDrumClassifier.drumTemplateFor(ch) ?: return
        val cellW = b.dw / 5f
        val cellH = b.dh / 7f
        for (gy in 0 until 7) {
            for (gx in 0 until 5) {
                if (tpl[gy * 5 + gx] == 1) {
                    val rect =
                        intArrayOf(
                            b.ox + (gx * cellW).toInt(),
                            b.oy + (gy * cellH).toInt(),
                            b.ox + ((gx + 1) * cellW).toInt(),
                            b.oy + ((gy + 1) * cellH).toInt(),
                        )
                    fillRect(luma, imgW, rect)
                }
            }
        }
    }

    private fun fillRect(luma: FloatArray, imgW: Int, rect: IntArray) {
        for (y in rect[1] until rect[3]) {
            for (x in rect[0] until rect[2]) {
                luma[y * imgW + x] = 28f
            }
        }
    }
}
