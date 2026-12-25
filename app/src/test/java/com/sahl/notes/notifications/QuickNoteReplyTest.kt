package com.sahl.notes.notifications

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sahl.notes.data.AppPrefs
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.SahlNotesDatabase
import com.sahl.notes.data.SahlNotesRepository
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class QuickNoteReplyTest {

    private lateinit var context: Context
    private lateinit var db: SahlNotesDatabase
    private lateinit var repo: SahlNotesRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, SahlNotesDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        repo = SahlNotesRepository(db)
        AppPrefs.setStickyQuickAddEnabled(context, true)
    }

    @After
    fun tearDown() {
        AppPrefs.setStickyQuickAddEnabled(context, false)
        db.close()
    }

    private fun buildDirectReplyIntent(replyText: String): Intent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_QUICK_NOTE_REPLY
        }
        val remoteInput = RemoteInput.Builder(SahlNotif.KEY_QUICK_NOTE_REPLY).build()
        val bundle = Bundle().apply {
            putCharSequence(SahlNotif.KEY_QUICK_NOTE_REPLY, replyText)
        }
        RemoteInput.addResultsToIntent(arrayOf(remoteInput), intent, bundle)
        return intent
    }

    @Test
    fun parseQuickNoteHandlesSingleLineMultiLineAndBlank() {
        assertNull(QuickNoteReplyHandler.parseQuickNoteText(null))
        assertNull(QuickNoteReplyHandler.parseQuickNoteText("   \n  "))

        val single = QuickNoteReplyHandler.parseQuickNoteText("  شراء تمر ولبن  ")
        assertNotNull(single)
        assertEquals("", single!!.title)
        assertEquals("شراء تمر ولبن", single.body)

        val multi = QuickNoteReplyHandler.parseQuickNoteText("Meeting Notes\nReview v0.3.0\nShip release")
        assertNotNull(multi)
        assertEquals("Meeting Notes", multi!!.title)
        assertEquals("Review v0.3.0\nShip release", multi.body)
    }

    @Test
    fun directReplySavesNoteToRoomTriggersSyncListenerAndRefreshesStickyShadeCard() = runTest {
        var mutationTriggered = false
        repo.addLocalMutationListener { mutationTriggered = true }

        val replyIntent = buildDirectReplyIntent("Quick Idea\nCall Ahmad after Maghrib")
        val saved = QuickNoteReplyHandler.handleReply(
            context = context,
            repository = repo,
            intent = replyIntent,
            refreshNotification = true,
            nowMs = 123_456L
        )

        assertNotNull(saved)
        assertEquals(NoteType.TEXT, saved!!.type)
        assertEquals("Quick Idea", saved.title)
        assertEquals("Call Ahmad after Maghrib", saved.body)
        assertTrue("Direct-reply quick note must notify sync listeners", mutationTriggered)

        val stored = repo.getNoteById(saved.id)
        assertNotNull(stored)
        assertEquals("Quick Idea", stored!!.note.title)
        assertEquals("Call Ahmad after Maghrib", stored.note.body)

        // Verify sticky notification was refreshed on the silent pinned channel with RemoteInput
        val nm = context.getSystemService(NotificationManager::class.java)
        val shadowNm = Shadows.shadowOf(nm)
        val notif = shadowNm.getNotification(SahlNotif.STICKY_QUICK_ADD_ID)
        assertNotNull(notif)
        assertEquals(SahlNotif.CHANNEL_PINNED, notif!!.channelId)
        assertTrue((notif.flags and Notification.FLAG_ONGOING_EVENT) != 0)
        assertEquals(3, notif.actions.size)

        val quickNoteAction = notif.actions[0]
        assertNotNull(quickNoteAction.remoteInputs)
        assertEquals(1, quickNoteAction.remoteInputs.size)
        assertEquals(SahlNotif.KEY_QUICK_NOTE_REPLY, quickNoteAction.remoteInputs[0].resultKey)
    }

    @Test
    fun blankDirectReplyDoesNotInsertEmptyNote() = runTest {
        val replyIntent = buildDirectReplyIntent("   \t  ")
        val saved = QuickNoteReplyHandler.handleReply(
            context = context,
            repository = repo,
            intent = replyIntent,
            refreshNotification = true
        )

        assertNull(saved)
        assertTrue(repo.getActiveNotesSnapshot().isEmpty())

        // Notification still gets refreshed so inline reply spinner clears cleanly
        val nm = context.getSystemService(NotificationManager::class.java)
        val notif = Shadows.shadowOf(nm).getNotification(SahlNotif.STICKY_QUICK_ADD_ID)
        assertNotNull(notif)
    }
}
