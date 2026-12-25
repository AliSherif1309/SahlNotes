package com.sahl.notes.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sahl.notes.SahlNotesApp
import com.sahl.notes.data.ReminderRepeat
import com.sahl.notes.domain.ReminderLogic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val noteId = intent.getStringExtra(ReminderScheduler.EXTRA_NOTE_ID)?.trim().orEmpty()
        if (noteId.isEmpty()) return
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = (appContext as SahlNotesApp).repository
                val entry = repo.getNoteById(noteId) ?: return@launch
                if (entry.note.deleted || entry.note.isTrashed || entry.note.isArchived) return@launch

                SahlNotif.postReminder(appContext, entry)

                val now = System.currentTimeMillis()
                val scheduledAt = entry.note.reminderAtMs ?: now
                val next = ReminderLogic.computeNextOccurrence(
                    scheduledAtMs = scheduledAt,
                    repeat = entry.note.reminderRepeat,
                    nowMs = now
                )
                if (next != null) {
                    repo.setReminder(noteId, next, entry.note.reminderRepeat, nowMs = now)
                    ReminderScheduler.schedule(appContext, noteId, next)
                } else {
                    repo.setReminder(noteId, null, ReminderRepeat.NONE, nowMs = now)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
