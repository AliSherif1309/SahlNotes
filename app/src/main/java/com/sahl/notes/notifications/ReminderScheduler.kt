package com.sahl.notes.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.sahl.notes.data.SahlNotesRepository
import com.sahl.notes.domain.ReminderLogic

/**
 * Schedules and restores per-note AlarmManager reminders and pinned shade notifications.
 */
object ReminderScheduler {
    const val EXTRA_NOTE_ID = "com.sahl.notes.extra.REMINDER_NOTE_ID"

    fun schedule(context: Context, noteId: String, triggerAtMs: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = buildAlarmPendingIntent(context, noteId)
        val safeTrigger = triggerAtMs.coerceAtLeast(System.currentTimeMillis() + 1_000L)
        runCatching {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
            }
        }.onFailure {
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
            }
        }
    }

    fun cancel(context: Context, noteId: String) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(EXTRA_NOTE_ID, noteId)
        }
        val existing = PendingIntent.getBroadcast(
            context,
            ReminderLogic.alarmRequestCode(noteId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
        }
    }

    suspend fun rescheduleAll(context: Context, repository: SahlNotesRepository) {
        SahlNotif.ensureChannels(context)
        val now = System.currentTimeMillis()

        val withReminders = repository.getNotesWithActiveReminders()
        for (entry in withReminders) {
            val reminderAt = entry.note.reminderAtMs ?: continue
            if (reminderAt > now) {
                schedule(context, entry.note.id, reminderAt)
            } else {
                val next = ReminderLogic.computeNextOccurrence(
                    scheduledAtMs = reminderAt,
                    repeat = entry.note.reminderRepeat,
                    nowMs = now
                )
                if (next != null) {
                    repository.setReminder(entry.note.id, next, entry.note.reminderRepeat, nowMs = now)
                    schedule(context, entry.note.id, next)
                } else {
                    // Missed one-time reminder while device was off: deliver calmly and clear
                    SahlNotif.postReminder(context, entry)
                    repository.setReminder(entry.note.id, null, entry.note.reminderRepeat, nowMs = now)
                }
            }
        }

        val pinned = repository.getNotesPinnedToShade()
        for (entry in pinned) {
            SahlNotif.postPinnedToShade(context, entry)
        }

        SahlNotif.refreshStickyQuickAdd(context, repository)
    }

    private fun buildAlarmPendingIntent(context: Context, noteId: String): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(EXTRA_NOTE_ID, noteId)
        }
        return PendingIntent.getBroadcast(
            context,
            ReminderLogic.alarmRequestCode(noteId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
