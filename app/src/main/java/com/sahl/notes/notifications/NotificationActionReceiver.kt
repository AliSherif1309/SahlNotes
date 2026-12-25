package com.sahl.notes.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sahl.notes.SahlNotesApp
import com.sahl.notes.domain.ReminderLogic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val appContext = context.applicationContext

        if (action == ACTION_QUICK_NOTE_REPLY) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = (appContext as SahlNotesApp).repository
                    QuickNoteReplyHandler.handleReply(appContext, repo, intent)
                } finally {
                    pending.finish()
                }
            }
            return
        }

        val noteId = intent.getStringExtra(EXTRA_NOTE_ID)?.trim().orEmpty()
        if (noteId.isEmpty()) return
        val pending = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = (appContext as SahlNotesApp).repository
                when (action) {
                    ACTION_ARCHIVE -> {
                        ReminderScheduler.cancel(appContext, noteId)
                        SahlNotif.cancelAllForNote(appContext, noteId)
                        repo.setArchived(noteId, archived = true)
                    }
                    ACTION_SNOOZE_30M -> {
                        SahlNotif.cancelReminder(appContext, noteId)
                        val existing = repo.getNoteById(noteId)
                        val repeat = existing?.note?.reminderRepeat
                            ?: com.sahl.notes.data.ReminderRepeat.NONE
                        val nextMs = ReminderLogic.computeSnoozeTrigger(System.currentTimeMillis())
                        repo.setReminder(noteId, nextMs, repeat)
                        ReminderScheduler.schedule(appContext, noteId, nextMs)
                    }
                    ACTION_PIN_TO_SHADE -> {
                        SahlNotif.cancelReminder(appContext, noteId)
                        val updated = repo.setPinnedToShade(noteId, pinned = true)
                        if (updated != null) {
                            SahlNotif.postPinnedToShade(appContext, updated)
                        }
                    }
                    ACTION_UNPIN_SHADE -> {
                        SahlNotif.cancelPinnedToShade(appContext, noteId)
                        repo.setPinnedToShade(noteId, pinned = false)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val EXTRA_NOTE_ID = "com.sahl.notes.extra.ACTION_NOTE_ID"
        const val ACTION_ARCHIVE = "com.sahl.notes.action.NOTIF_ARCHIVE"
        const val ACTION_SNOOZE_30M = "com.sahl.notes.action.NOTIF_SNOOZE_30M"
        const val ACTION_PIN_TO_SHADE = "com.sahl.notes.action.NOTIF_PIN_TO_SHADE"
        const val ACTION_UNPIN_SHADE = "com.sahl.notes.action.NOTIF_UNPIN_SHADE"
        const val ACTION_QUICK_NOTE_REPLY = "com.sahl.notes.action.QUICK_NOTE_REPLY"
    }
}
