package io.appfactory.meterlens.domain.engine

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

internal data class PixelBox(val left: Int, val top: Int, val right: Int, val bottom: Int)

internal class BinaryMask(val pixels: BooleanArray, val width: Int, val height: Int)

internal object MeterRoiSegmenter {
    fun binarizeWithGlareCompensation(image: GrayscaleImage): Pair<BooleanArray, Float> {
        val w = image.width
        val h = image.height
        val total = w * h
        val (integral, glareScore) = buildIntegralImage(image)
        val radius = max(3, min(w, h) / 4)
        val darkDiffs = FloatArray(total)
        val brightDiffs = FloatArray(total)
        var darkCount = 0
        var brightCount = 0

        for (y in 0 until h) {
            val y0 = max(0, y - radius)
            val y1 = min(h - 1, y + radius)
            for (x in 0 until w) {
                val box = PixelBox(max(0, x - radius), y0, min(w - 1, x + radius), y1)
                val mean = regionMean(integral, w, box)
                val luma = image.luma[y * w + x]
                val dDark = mean - luma
                val dBright = luma - mean
                darkDiffs[y * w + x] = dDark
                brightDiffs[y * w + x] = dBright
                if (dDark > 14f) darkCount++
                if (dBright > 14f) brightCount++
            }
        }

        val useBright =
            isLightOnDarkPolarity(image) &&
                (brightCount.toFloat() / total) in 0.05f..0.48f
        val diffs = if (useBright) brightDiffs else darkDiffs
        val threshold = if (glareScore > 0.2f) 10f else 13f
        return BooleanArray(total) { diffs[it] > threshold } to glareScore
    }

    private fun isLightOnDarkPolarity(image: GrayscaleImage): Boolean {
        val w = image.width
        val h = image.height
        var borderSum = 0.0
        var borderCount = 0
        var interiorSum = 0.0
        var interiorCount = 0
        for (y in 0 until h) {
            for (x in 0 until w) {
                val luma = image.luma[y * w + x]
                val isBorder = y < 2 || y >= h - 2 || x < 2 || x >= w - 2
                if (isBorder) {
                    borderSum += luma
                    borderCount++
                } else if (x in (w / 8)..(7 * w / 8) && y in (h / 5)..(4 * h / 5)) {
                    interiorSum += luma
                    interiorCount++
                }
            }
        }
        val borderMean = if (borderCount > 0) borderSum / borderCount else 128.0
        val interiorMean = if (interiorCount > 0) interiorSum / interiorCount else borderMean
        return interiorMean > borderMean + 3.0
    }

    private fun buildIntegralImage(image: GrayscaleImage): Pair<DoubleArray, Float> {
        val w = image.width
        val h = image.height
        val total = w * h
        val integral = DoubleArray(total)
        var glarePixels = 0
        for (y in 0 until h) {
            var rowSum = 0.0
            for (x in 0 until w) {
                val px = image.luma[y * w + x].coerceIn(0f, 255f)
                if (px >= 246f) glarePixels++
                rowSum += px
                val above = if (y > 0) integral[(y - 1) * w + x] else 0.0
                integral[y * w + x] = above + rowSum
            }
        }
        return integral to (glarePixels.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }

    private fun regionMean(integral: DoubleArray, w: Int, box: PixelBox): Float {
        val area = ((box.right - box.left + 1) * (box.bottom - box.top + 1)).toDouble()
        val topLeft = if (box.left > 0 && box.top > 0) integral[(box.top - 1) * w + (box.left - 1)] else 0.0
        val left = if (box.left > 0) integral[box.bottom * w + (box.left - 1)] else 0.0
        val top = if (box.top > 0) integral[(box.top - 1) * w + box.right] else 0.0
        return ((integral[box.bottom * w + box.right] - left - top + topLeft) / area).toFloat()
    }

    fun segmentDigitSlots(maskBox: BinaryMask, digitCount: Int): List<PixelBox> {
        val (top, bottom) = findVerticalInkBounds(maskBox)
        val colCounts =
            IntArray(maskBox.width) { x ->
                (top..bottom).count { y -> maskBox.pixels[y * maskBox.width + x] }
            }
        val minColInk = max(1, (bottom - top + 1) / 12)
        val runs = extractInkRuns(colCounts, minColInk)
        val balanced = rebalanceRuns(runs, colCounts, maskBox.width, digitCount)
        return balanced.map { run ->
            refineSlotBox(maskBox, PixelBox(run.first, top, run.last, bottom))
        }
    }

    private fun extractInkRuns(colCounts: IntArray, minColInk: Int): MutableList<IntRange> {
        val runs = mutableListOf<IntRange>()
        var start = -1
        for (x in colCounts.indices) {
            val active = colCounts[x] >= minColInk
            if (active && start < 0) {
                start = x
            } else if (!active && start >= 0) {
                runs += start until x
                start = -1
            }
        }
        if (start >= 0) runs += start until colCounts.size
        return runs
    }

    private fun rebalanceRuns(
        runs: MutableList<IntRange>,
        colCounts: IntArray,
        imgWidth: Int,
        digitCount: Int,
    ): List<IntRange> {
        if (runs.isEmpty()) {
            val slotW = imgWidth.toFloat() / digitCount
            return (0 until digitCount).map { i ->
                val l = (i * slotW).roundToInt().coerceIn(0, imgWidth - 2)
                val r = ((i + 1) * slotW).roundToInt().minus(1).coerceIn(l + 1, imgWidth - 1)
                l..r
            }
        }
        while (runs.size > digitCount && runs.size >= 2) {
            val mergeIdx =
                (0 until runs.lastIndex).minByOrNull { i -> runs[i + 1].first - runs[i].last } ?: 0
            val merged = runs[mergeIdx].first..runs[mergeIdx + 1].last
            runs[mergeIdx] = merged
            runs.removeAt(mergeIdx + 1)
        }
        while (runs.size < digitCount) {
            val wideIdx = runs.indices.maxByOrNull { runs[it].last - runs[it].first } ?: 0
            val target = runs[wideIdx]
            val span = target.last - target.first + 1
            if (span < 4) break
            val mid = (target.first + target.last) / 2
            val searchStart = (mid - span / 4).coerceAtLeast(target.first + 1)
            val searchEnd = (mid + span / 4).coerceAtMost(target.last - 1)
            val splitX = (searchStart..max(searchStart, searchEnd)).minByOrNull { colCounts[it] } ?: mid
            runs[wideIdx] = target.first until splitX
            runs.add(wideIdx + 1, splitX..target.last)
        }
        return runs
    }

    private fun findVerticalInkBounds(maskBox: BinaryMask): Pair<Int, Int> {
        val rowCounts =
            IntArray(maskBox.height) { y ->
                (0 until maskBox.width).count { x -> maskBox.pixels[y * maskBox.width + x] }
            }
        val minRowInk = max(2, maskBox.width / 40)
        val firstHit = rowCounts.indexOfFirst { it >= minRowInk }.takeIf { it >= 0 } ?: 0
        val lastHit = rowCounts.indexOfLast { it >= minRowInk }.takeIf { it >= firstHit + 2 } ?: (maskBox.height - 1)
        return if (lastHit - firstHit < 4) 0 to (maskBox.height - 1) else firstHit to lastHit
    }

    private fun refineSlotBox(maskBox: BinaryMask, raw: PixelBox): PixelBox {
        var minX = raw.right
        var maxX = raw.left
        var minY = raw.bottom
        var maxY = raw.top
        var hits = 0
        for (y in raw.top..raw.bottom) {
            for (x in raw.left..raw.right) {
                if (maskBox.pixels[y * maskBox.width + x]) {
                    hits++
                    minX = min(minX, x)
                    maxX = max(maxX, x)
                    minY = min(minY, y)
                    maxY = max(maxY, y)
                }
            }
        }
        return if (hits < 4) raw else PixelBox(minX, minY, maxX, maxY)
    }
}
