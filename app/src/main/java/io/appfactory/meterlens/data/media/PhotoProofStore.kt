package io.appfactory.meterlens.data.media

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

data class SavedPhotoProof(val filePath: String, val capturedAtMs: Long, val sha256Hex: String)

/**
 * Stores timestamped local photo-proof images strictly on-device under `filesDir/photo_proofs/`
 * with SHA-256 integrity checksums for billing dispute evidence. Never synced to cloud.
 */
class PhotoProofStore(private val context: Context) {
    private val rootDir: File
        get() = File(context.filesDir, "photo_proofs").apply { mkdirs() }

    suspend fun saveBitmapProof(
        bitmap: Bitmap,
        meterId: String,
        readingId: String,
        capturedAtMs: Long = System.currentTimeMillis(),
    ): Result<SavedPhotoProof> = withContext(Dispatchers.IO) {
        runCatching {
            val meterDir = File(rootDir, sanitizePathSegment(meterId)).apply { mkdirs() }
            val outFile = File(meterDir, "${sanitizePathSegment(readingId)}.jpg")
            val scaled = downscaleIfNeeded(bitmap, maxDim = 1600)
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            if (scaled !== bitmap) scaled.recycle()
            val sha = computeSha256(outFile)
            SavedPhotoProof(
                filePath = outFile.absolutePath,
                capturedAtMs = capturedAtMs,
                sha256Hex = sha,
            )
        }
    }

    suspend fun saveUriProof(
        sourceUri: Uri,
        meterId: String,
        readingId: String,
        capturedAtMs: Long = System.currentTimeMillis(),
    ): Result<SavedPhotoProof> = withContext(Dispatchers.IO) {
        runCatching {
            val oriented = BitmapLumaExtractor.decodeScaledBitmapFromUri(context, sourceUri, maxDim = 1600).getOrThrow()
            try {
                saveBitmapProof(oriented, meterId, readingId, capturedAtMs).getOrThrow()
            } finally {
                oriented.recycle()
            }
        }
    }

    fun isProofPathInsideRoot(filePath: String?): Boolean {
        if (filePath.isNullOrBlank()) return false
        return runCatching {
            val rootPrefix = rootDir.canonicalPath + File.separator
            File(filePath).canonicalPath.startsWith(rootPrefix)
        }.getOrDefault(false)
    }

    suspend fun deleteProof(filePath: String?) {
        if (filePath.isNullOrBlank()) return
        withContext(Dispatchers.IO) {
            runCatching {
                val target = File(filePath)
                val rootPrefix = rootDir.canonicalPath + File.separator
                if (target.canonicalPath.startsWith(rootPrefix) && target.exists()) {
                    target.delete()
                }
            }
        }
    }

    private fun downscaleIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val w = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    private fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun sanitizePathSegment(raw: String): String =
        raw.replace(Regex("[^A-Za-z0-9_-]"), "_").ifEmpty { "item" }.take(64)
}
