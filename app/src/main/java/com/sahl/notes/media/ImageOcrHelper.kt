package com.sahl.notes.media

import android.content.Context
import android.net.Uri
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

sealed class OcrResult {
    data class Success(val text: String) : OcrResult()
    data object Empty : OcrResult()
    data class Error(val reason: String) : OcrResult()
}

/**
 * Offline on-device Image OCR powered by unbundled Google Play Services ML Kit Text Recognition.
 * Keeps the SahlNotes APK slim while extracting text from attached note images directly on-device.
 */
object ImageOcrHelper {

    suspend fun extractText(context: Context, imageFile: File): OcrResult = withContext(Dispatchers.IO) {
        if (!imageFile.isFile) {
            return@withContext OcrResult.Error("Image file not found")
        }
        val recognizer = runCatching {
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        }.getOrElse { err ->
            return@withContext OcrResult.Error(err.localizedMessage ?: "OCR unavailable")
        }
        try {
            val image = InputImage.fromFilePath(context, Uri.fromFile(imageFile))
            val visionText = Tasks.await(recognizer.process(image))
            val cleaned = visionText.text
                .lines()
                .map { it.trimEnd() }
                .dropWhile { it.isBlank() }
                .dropLastWhile { it.isBlank() }
                .joinToString("\n")
                .trim()
            if (cleaned.isEmpty()) OcrResult.Empty else OcrResult.Success(cleaned)
        } catch (err: Exception) {
            OcrResult.Error(err.localizedMessage ?: "OCR failed")
        } finally {
            runCatching { recognizer.close() }
        }
    }
}
