package com.example.core.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import com.example.core.common.DispatcherProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class StoredCallMedia(
    val path: String,
    val isVideo: Boolean
)

/**
 * Safely copies Photo Picker URIs into app-private storage (filesDir/call_media/),
 * downscaling imported images to 1080p WebP with automatic LRU cache pruning.
 */
class CallMediaStorageManager(
    private val context: Context,
    private val dispatchers: DispatcherProvider
) {
    private val mediaDir: File
        get() = File(context.filesDir, MEDIA_DIR_NAME).apply { if (!exists()) mkdirs() }

    suspend fun importMedia(
        uri: Uri,
        prefix: String = "global",
        protectedPaths: Set<String> = emptySet()
    ): Result<StoredCallMedia> = withContext(dispatchers.io) {
        var tempFile: File? = null
        try {
            val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
            val isVideo = mime.startsWith("video/")
            val ext = if (isVideo) "mp4" else "webp"

            val targetName = "${prefix}_${UUID.randomUUID().toString().take(8)}.$ext"
            val targetFile = File(mediaDir, targetName)
            val tmp = File(mediaDir, "$targetName.tmp")
            tempFile = tmp

            if (isVideo) {
                val input = context.contentResolver.openInputStream(uri)
                    ?: return@withContext Result.failure(IllegalStateException("Unable to read video"))
                input.use { stream ->
                    FileOutputStream(tmp).use { out ->
                        stream.copyTo(out, bufferSize = COPY_BUFFER_BYTES)
                        out.fd.sync()
                    }
                }
            } else {
                val decoded = decodeSampledBitmap(uri, MAX_IMAGE_DIM_PX)
                    ?: return@withContext Result.failure(IllegalStateException("Unable to decode image"))
                try {
                    val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        Bitmap.CompressFormat.WEBP_LOSSY
                    } else {
                        @Suppress("DEPRECATION")
                        Bitmap.CompressFormat.WEBP
                    }
                    FileOutputStream(tmp).use { out ->
                        decoded.compress(format, WEBP_QUALITY, out)
                        out.fd.sync()
                    }
                } finally {
                    decoded.recycle()
                }
            }

            if (!tmp.renameTo(targetFile)) {
                tmp.copyTo(targetFile, overwrite = true)
                tmp.delete()
            }
            tempFile = null
            pruneLruCache(protectedPaths + targetFile.absolutePath)
            Result.success(StoredCallMedia(path = targetFile.absolutePath, isVideo = isVideo))
        } catch (e: CancellationException) {
            tempFile?.delete()
            throw e
        } catch (e: Exception) {
            tempFile?.delete()
            Result.failure(e)
        }
    }

    suspend fun deleteMedia(path: String?) = withContext(dispatchers.io) {
        if (path.isNullOrBlank()) return@withContext
        runCatching {
            val file = File(path)
            if (file.exists() && file.canonicalPath.startsWith(mediaDir.canonicalPath)) {
                file.delete()
            }
        }
    }

    suspend fun clearAllMedia() = withContext(dispatchers.io) {
        runCatching {
            mediaDir.listFiles()?.forEach { file ->
                if (file.isFile) file.delete()
            }
        }
    }

    suspend fun pruneLruCache(
        protectedPaths: Set<String> = emptySet(),
        maxTotalBytes: Long = MAX_MEDIA_CACHE_BYTES
    ) = withContext(dispatchers.io) {
        runCatching {
            val dir = mediaDir
            val allFiles = dir.listFiles()?.filter { it.isFile } ?: return@runCatching
            // Always clean stale temporary files
            allFiles.filter { it.name.endsWith(".tmp") }.forEach { it.delete() }

            val activeFiles = dir.listFiles()?.filter { it.isFile } ?: return@runCatching
            var totalBytes = activeFiles.sumOf { it.length() }
            if (totalBytes <= maxTotalBytes) return@runCatching

            val canonicalProtected = protectedPaths.mapNotNull {
                runCatching { File(it).canonicalPath }.getOrNull()
            }.toSet()

            val evictable = activeFiles
                .filter { it.canonicalPath !in canonicalProtected }
                .sortedBy { it.lastModified() }

            for (file in evictable) {
                if (totalBytes <= maxTotalBytes) break
                val size = file.length()
                if (file.delete()) {
                    totalBytes -= size
                }
            }
        }
    }

    private fun decodeSampledBitmap(uri: Uri, maxDim: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        while ((origW / sampleSize) > maxDim || (origH / sampleSize) > maxDim) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val raw = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null

        val maxSide = maxOf(raw.width, raw.height)
        val scaled = if (maxSide <= maxDim) {
            raw
        } else {
            val scale = maxDim.toFloat() / maxSide.toFloat()
            val scaledW = (raw.width * scale).toInt().coerceAtLeast(1)
            val scaledH = (raw.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(raw, scaledW, scaledH, true).also {
                if (it != raw) raw.recycle()
            }
        }

        val orientation = readExifOrientation(uri)
        return applyExifOrientation(scaled, orientation)
    }

    private fun readExifOrientation(uri: Uri): Int {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return runCatching {
            val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (transformed != bitmap) bitmap.recycle()
            transformed
        }.getOrDefault(bitmap)
    }

    companion object {
        private const val MEDIA_DIR_NAME = "call_media"
        private const val COPY_BUFFER_BYTES = 16 * 1024
        private const val MAX_IMAGE_DIM_PX = 1080
        private const val WEBP_QUALITY = 82
        private const val MAX_MEDIA_CACHE_BYTES = 40L * 1024L * 1024L
    }
}
