package io.appfactory.meterlens.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import io.appfactory.meterlens.domain.engine.GrayscaleImage
import io.appfactory.meterlens.domain.model.MeterDisplayStyle
import io.appfactory.meterlens.domain.model.NormalizedRect
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import kotlin.math.roundToInt

object BitmapLumaExtractor {
    fun cropRegion(bitmap: Bitmap, roiNormalized: NormalizedRect): Bitmap? {
        if (bitmap.isRecycled || bitmap.width < 2 || bitmap.height < 2) return null
        val maxLeft = bitmap.width - 1
        val maxTop = bitmap.height - 1
        val left = (roiNormalized.left.coerceIn(0f, 0.95f) * bitmap.width).roundToInt().coerceIn(0, maxLeft)
        val top = (roiNormalized.top.coerceIn(0f, 0.95f) * bitmap.height).roundToInt().coerceIn(0, maxTop)
        val desiredRight = (roiNormalized.right.coerceIn(0.05f, 1f) * bitmap.width).roundToInt()
        val desiredBottom = (roiNormalized.bottom.coerceIn(0.05f, 1f) * bitmap.height).roundToInt()
        val right = desiredRight.coerceAtLeast(left + 1).coerceAtMost(bitmap.width)
        val bottom = desiredBottom.coerceAtLeast(top + 1).coerceAtMost(bitmap.height)
        val cropW = (right - left).coerceIn(1, bitmap.width - left)
        val cropH = (bottom - top).coerceIn(1, bitmap.height - top)
        return Bitmap.createBitmap(bitmap, left, top, cropW, cropH)
    }

    fun cropToGrayscale(bitmap: Bitmap, roiNormalized: NormalizedRect, targetHeight: Int = 72): GrayscaleImage {
        val cropped = cropRegion(bitmap, roiNormalized)
        if (cropped == null) {
            return GrayscaleImage(width = 48, height = 32, luma = FloatArray(48 * 32))
        }
        val cropW = cropped.width
        val cropH = cropped.height

        val scaledH = targetHeight.coerceIn(32, 120)
        val scaledW = ((cropW.toFloat() / cropH.toFloat()) * scaledH).roundToInt().coerceIn(48, 480)
        val scaled =
            if (cropped.width == scaledW && cropped.height == scaledH) {
                cropped
            } else {
                Bitmap.createScaledBitmap(cropped, scaledW, scaledH, true)
            }

        val pixels = IntArray(scaledW * scaledH)
        scaled.getPixels(pixels, 0, scaledW, 0, 0, scaledW, scaledH)
        val luma =
            FloatArray(pixels.size) { i ->
                val c = pixels[i]
                0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)
            }
        if (scaled !== cropped) scaled.recycle()
        if (cropped !== bitmap) cropped.recycle()
        return GrayscaleImage(width = scaledW, height = scaledH, luma = luma)
    }

    fun grayscaleToBitmap(image: GrayscaleImage): Bitmap {
        val bmp = Bitmap.createBitmap(image.width, image.height, Bitmap.Config.ARGB_8888)
        val pixels =
            IntArray(image.width * image.height) { idx ->
                val g = image.luma[idx].roundToInt().coerceIn(0, 255)
                Color.rgb(g, g, g)
            }
        bmp.setPixels(pixels, 0, image.width, 0, 0, image.width, image.height)
        return bmp
    }

    fun createSampleDialBitmap(digitsText: String, style: MeterDisplayStyle, addGlareBand: Boolean = false): Bitmap {
        val gray =
            io.appfactory.meterlens.domain.engine.SyntheticMeterRenderer
                .renderSyntheticMeterImage(digitsText, style, addGlareBand)
        return grayscaleToBitmap(gray)
    }

    fun decodeScaledBitmapFromUri(
        context: Context,
        sourceUri: Uri,
        maxDim: Int,
        maxBytes: Long = DEFAULT_MAX_INPUT_BYTES,
    ): Result<Bitmap> = runCatching {
        val tempFile = File.createTempFile("ml_img_", ".tmp", context.cacheDir)
        try {
            copyUriToBoundedFile(context, sourceUri, tempFile, maxBytes)
            decodeScaledBitmapFromFile(tempFile.absolutePath, maxDim)
                ?: error("Selected file is not a valid image.")
        } finally {
            tempFile.delete()
        }
    }

    fun decodeScaledBitmapFromFile(path: String, maxDim: Int): Bitmap? = runCatching {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, opts)
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return@runCatching null
        var sample = 1
        while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) {
            sample *= 2
        }
        val raw =
            BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
                ?: return@runCatching null
        rotateBitmapIfNeeded(raw, readExifRotationDegrees(path))
    }.getOrNull()

    fun copyUriToBoundedFile(context: Context, sourceUri: Uri, destFile: File, maxBytes: Long) {
        val stream =
            context.contentResolver.openInputStream(sourceUri)
                ?: error("Could not open selected image.")
        stream.use { input ->
            FileOutputStream(destFile).use { output ->
                streamBounded(input, output, maxBytes)
            }
        }
    }

    private fun streamBounded(input: InputStream, output: OutputStream, maxBytes: Long) {
        val buf = ByteArray(8192)
        var total = 0L
        while (true) {
            val count = input.read(buf)
            if (count <= 0) break
            total += count
            require(total <= maxBytes) { "Selected image exceeds safety size limit." }
            output.write(buf, 0, count)
        }
        require(total > 0L) { "Selected image file is empty." }
    }

    fun rotateBitmapIfNeeded(rawBitmap: Bitmap, degrees: Float): Bitmap = if (degrees != 0f) {
        val matrix = Matrix().apply { postRotate(degrees) }
        Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true).also {
            if (it !== rawBitmap) rawBitmap.recycle()
        }
    } else {
        rawBitmap
    }

    fun readExifRotationDegrees(path: String): Float = runCatching {
        val exif = ExifInterface(path)
        when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    }.getOrDefault(0f)

    private const val DEFAULT_MAX_INPUT_BYTES = 24L * 1024L * 1024L
}
