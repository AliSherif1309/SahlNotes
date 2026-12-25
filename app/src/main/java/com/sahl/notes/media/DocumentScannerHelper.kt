package com.sahl.notes.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.net.Uri
import kotlin.math.abs

enum class DocumentEnhanceMode {
    ORIGINAL,
    CRISP_COLOR,
    BLACK_AND_WHITE
}

/**
 * Offline on-device document scanner enhancement utility:
 * auto-trims uniform outer margins and applies crisp document contrast / B&W enhancement
 * for receipts, book pages, and whiteboards before saving + auto-indexing with OCR.
 */
object DocumentScannerHelper {

    fun processBitmap(
        source: Bitmap,
        autoTrimMargins: Boolean = true,
        mode: DocumentEnhanceMode = DocumentEnhanceMode.CRISP_COLOR
    ): Bitmap {
        val trimmed = if (autoTrimMargins) trimUniformMargins(source) else source
        val enhanced = when (mode) {
            DocumentEnhanceMode.ORIGINAL -> trimmed.copy(Bitmap.Config.ARGB_8888, false)
            DocumentEnhanceMode.CRISP_COLOR -> applyColorMatrix(
                trimmed,
                buildContrastMatrix(contrast = 1.32f, brightness = 10f, saturation = 1.08f)
            )
            DocumentEnhanceMode.BLACK_AND_WHITE -> applyColorMatrix(
                trimmed,
                buildContrastMatrix(contrast = 1.65f, brightness = 18f, saturation = 0f)
            )
        }
        if (trimmed !== source) trimmed.recycle()
        return enhanced
    }

    fun scanAndSaveDocument(
        context: Context,
        sourceUri: Uri,
        mode: DocumentEnhanceMode = DocumentEnhanceMode.CRISP_COLOR
    ): StoredMedia? {
        val decoded = MediaStorage.decodeUriBitmap(context, sourceUri, MediaStorage.MAX_IMAGE_EDGE_PX)
            ?: return null
        return try {
            val processed = processBitmap(decoded, autoTrimMargins = true, mode = mode)
            try {
                MediaStorage.saveBitmapToWebP(context, processed, quality = 86)
            } finally {
                if (processed !== decoded) processed.recycle()
            }
        } finally {
            decoded.recycle()
        }
    }

    private fun trimUniformMargins(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        if (w < 80 || h < 80) return src
        val step = maxOf(2, minOf(w, h) / 120)

        // Sample 4 corners to estimate background luminance
        val cornerSamples = listOf(
            luma(src.getPixel(2, 2)),
            luma(src.getPixel(w - 3, 2)),
            luma(src.getPixel(2, h - 3)),
            luma(src.getPixel(w - 3, h - 3))
        )
        val bgLuma = cornerSamples.average().toInt()
        val threshold = 28

        fun rowHasContent(y: Int): Boolean {
            var diffCount = 0
            var samples = 0
            var x = 0
            while (x < w) {
                if (abs(luma(src.getPixel(x, y)) - bgLuma) > threshold) diffCount++
                samples++
                x += step
            }
            return samples > 0 && diffCount * 100 / samples >= 8
        }

        fun colHasContent(x: Int, top: Int, bottom: Int): Boolean {
            var diffCount = 0
            var samples = 0
            var y = top
            while (y <= bottom) {
                if (abs(luma(src.getPixel(x, y)) - bgLuma) > threshold) diffCount++
                samples++
                y += step
            }
            return samples > 0 && diffCount * 100 / samples >= 8
        }

        var top = 0
        while (top < h / 3 && !rowHasContent(top)) top += step
        var bottom = h - 1
        while (bottom > h * 2 / 3 && !rowHasContent(bottom)) bottom -= step
        var left = 0
        while (left < w / 3 && !colHasContent(left, top, bottom)) left += step
        var right = w - 1
        while (right > w * 2 / 3 && !colHasContent(right, top, bottom)) right -= step

        // Add small breathing margin
        val pad = maxOf(6, minOf(w, h) / 60)
        val cropLeft = (left - pad).coerceAtLeast(0)
        val cropTop = (top - pad).coerceAtLeast(0)
        val cropRight = (right + pad).coerceAtMost(w - 1)
        val cropBottom = (bottom + pad).coerceAtMost(h - 1)
        val cropW = cropRight - cropLeft + 1
        val cropH = cropBottom - cropTop + 1

        // Only crop if we removed meaningful border while keeping >= 45% of image
        if (cropW < w * 0.45 || cropH < h * 0.45 || (cropW >= w - 16 && cropH >= h - 16)) {
            return src
        }
        return Bitmap.createBitmap(src, cropLeft, cropTop, cropW, cropH)
    }

    private fun luma(pixel: Int): Int {
        val r = (pixel shr 16) and 0xFF
        val g = (pixel shr 8) and 0xFF
        val b = pixel and 0xFF
        return (299 * r + 587 * g + 114 * b) / 1000
    }

    private fun buildContrastMatrix(contrast: Float, brightness: Float, saturation: Float): ColorMatrix {
        val sat = ColorMatrix().apply { setSaturation(saturation) }
        val translate = (-.5f * contrast + .5f) * 255f + brightness
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        sat.postConcat(contrastMatrix)
        return sat
    }

    private fun applyColorMatrix(src: Bitmap, matrix: ColorMatrix): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }
}
