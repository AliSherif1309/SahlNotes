package com.sahl.notes.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class StoredMedia(
    val relativePath: String,
    val mimeType: String
)

/**
 * Manages app-private local media attachments (WebP images & AAC/M4A voice recordings).
 */
object MediaStorage {
    const val MEDIA_SUBDIR = "media"
    const val MAX_IMAGE_EDGE_PX = 1600
    const val WEBP_QUALITY = 80

    fun mediaDir(context: Context): File =
        File(context.filesDir, MEDIA_SUBDIR).apply { if (!exists()) mkdirs() }

    fun resolveFile(context: Context, relativePath: String): File =
        File(context.filesDir, relativePath)

    fun createTempCameraCaptureUri(context: Context): Pair<File, Uri> {
        val dir = File(context.cacheDir, "camera").apply { if (!exists()) mkdirs() }
        val file = File(dir, "capture_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return file to uri
    }

    fun newVoiceFile(context: Context): Pair<File, String> {
        val filename = "voice_${UUID.randomUUID()}.m4a"
        val file = File(mediaDir(context), filename)
        return file to "$MEDIA_SUBDIR/$filename"
    }

    fun compressImageToWebP(
        context: Context,
        sourceUri: Uri,
        maxDimension: Int = MAX_IMAGE_EDGE_PX,
        quality: Int = WEBP_QUALITY
    ): StoredMedia? {
        val bitmap = decodeScaledBitmap(context, sourceUri, maxDimension) ?: return null
        return try {
            saveBitmapToWebP(context, bitmap, quality)
        } finally {
            bitmap.recycle()
        }
    }

    fun decodeUriBitmap(
        context: Context,
        sourceUri: Uri,
        maxDimension: Int = MAX_IMAGE_EDGE_PX
    ): Bitmap? = decodeScaledBitmap(context, sourceUri, maxDimension)

    fun saveBitmapToWebP(
        context: Context,
        bitmap: Bitmap,
        quality: Int = WEBP_QUALITY,
        prefix: String = "img"
    ): StoredMedia? {
        val filename = "${prefix}_${UUID.randomUUID()}.webp"
        val outFile = File(mediaDir(context), filename)
        return try {
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            FileOutputStream(outFile).use { stream ->
                val ok = bitmap.compress(format, quality, stream)
                if (!ok) {
                    outFile.delete()
                    return null
                }
            }
            StoredMedia(relativePath = "$MEDIA_SUBDIR/$filename", mimeType = "image/webp")
        } catch (_: Exception) {
            outFile.delete()
            null
        }
    }

    fun decodeFileBitmap(file: File, maxDimension: Int = 480): Bitmap? {
        if (!file.isFile) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    fun deleteRelativePaths(context: Context, relativePaths: List<String>) {
        relativePaths.forEach { rel ->
            runCatching {
                val file = resolveFile(context, rel)
                if (file.exists()) file.delete()
            }
        }
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decoded = runCatching {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val longest = max(w, h)
                    if (longest > maxDimension && longest > 0) {
                        val scale = maxDimension.toFloat() / longest.toFloat()
                        decoder.setTargetSize(
                            (w * scale).roundToInt().coerceAtLeast(1),
                            (h * scale).roundToInt().coerceAtLeast(1)
                        )
                    }
                }
            }.getOrNull()
            if (decoded != null) return decoded
        }

        // Fallback path (API 26-27 or non-ImageDecoder URIs)
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
            }
            val raw = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return@runCatching null

            val longest = max(raw.width, raw.height)
            if (longest <= maxDimension) {
                raw
            } else {
                val scale = maxDimension.toFloat() / longest.toFloat()
                val scaled = Bitmap.createScaledBitmap(
                    raw,
                    (raw.width * scale).roundToInt().coerceAtLeast(1),
                    (raw.height * scale).roundToInt().coerceAtLeast(1),
                    true
                )
                if (scaled !== raw) raw.recycle()
                scaled
            }
        }.getOrNull()
    }

    internal fun computeInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var sample = 1
        var longest = max(width, height)
        while (longest / 2 >= maxDimension) {
            sample *= 2
            longest /= 2
        }
        return sample
    }
}
