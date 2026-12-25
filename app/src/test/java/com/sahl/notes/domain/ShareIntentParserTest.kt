package com.sahl.notes.domain

import android.app.Application
import android.content.Intent
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ShareIntentParserTest {

    @Test
    fun extractsTextAndSubjectFromActionSend() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Useful Link")
            putExtra(Intent.EXTRA_TEXT, "https://example.com/article")
        }
        val payload = ShareIntentParser.extract(intent)
        assertNotNull(payload)
        assertEquals("Useful Link", payload!!.title)
        assertEquals("https://example.com/article", payload.body)
        assertNull(payload.imageUri)
    }

    @Test
    fun extractsImageUriAndCaptionFromImageActionSend() {
        val uri = Uri.parse("content://com.example.provider/images/photo.jpg")
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Whiteboard notes")
        }
        val payload = ShareIntentParser.extract(intent)
        assertNotNull(payload)
        assertEquals("Whiteboard notes", payload!!.body)
        assertEquals(uri, payload.imageUri)
    }

    @Test
    fun ignoresNonSendAndEmptyIntents() {
        assertNull(ShareIntentParser.extract(null))
        assertNull(ShareIntentParser.extract(Intent(Intent.ACTION_VIEW)))
        assertNull(
            ShareIntentParser.extract(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "   ")
                }
            )
        )
    }
}
