package com.sahl.notes.domain

import android.content.Intent
import android.net.Uri
import android.os.Build

data class SharedNotePayload(
    val title: String,
    val body: String,
    val imageUri: Uri?
) {
    val isEmpty: Boolean
        get() = title.isBlank() && body.isBlank() && imageUri == null
}

/**
 * Pure extractor for Android ACTION_SEND intents (text/plain, text/asterisk, image/asterisk).
 */
object ShareIntentParser {

    fun extract(intent: Intent?): SharedNotePayload? {
        if (intent == null || intent.action != Intent.ACTION_SEND) return null
        val subject = intent.getCharSequenceExtra(Intent.EXTRA_SUBJECT)?.toString()?.trim().orEmpty()
        val text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val imageUri = extractStreamUri(intent)

        val payload = SharedNotePayload(
            title = subject,
            body = text,
            imageUri = imageUri
        )
        return if (payload.isEmpty) null else payload
    }

    private fun extractStreamUri(intent: Intent): Uri? {
        val type = intent.type.orEmpty()
        val isImageMime = type.startsWith("image/", ignoreCase = true) || type == "*/*" || type.isEmpty()
        if (!isImageMime && !intent.hasExtra(Intent.EXTRA_STREAM)) return null
        val fromExtra = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java) }.getOrNull()
        } else {
            @Suppress("DEPRECATION")
            runCatching { intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM) }.getOrNull()
        }
        if (fromExtra != null) return fromExtra
        val clip = intent.clipData
        if (clip != null && clip.itemCount > 0) {
            return clip.getItemAt(0)?.uri
        }
        return null
    }
}
