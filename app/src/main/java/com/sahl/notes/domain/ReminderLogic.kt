package com.sahl.notes.domain

import com.sahl.notes.data.NoteType
import com.sahl.notes.data.NoteWithDetails
import com.sahl.notes.data.ReminderRepeat
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs

/**
 * Pure domain logic for note reminders, recurrence advancement, snooze calculation,
 * and deterministic notification IDs.
 */
object ReminderLogic {
    const val SNOOZE_MINUTES: Int = 30
    const val SNOOZE_MS: Long = SNOOZE_MINUTES * 60_000L

    fun computeSnoozeTrigger(nowMs: Long, minutes: Int = SNOOZE_MINUTES): Long =
        nowMs + minutes.coerceAtLeast(1) * 60_000L

    /**
     * Computes the next trigger timestamp strictly after [nowMs] for a repeating reminder,
     * or null when [repeat] is [ReminderRepeat.NONE].
     */
    fun computeNextOccurrence(
        scheduledAtMs: Long,
        repeat: ReminderRepeat,
        nowMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        if (repeat == ReminderRepeat.NONE) return null
        var candidate = Instant.ofEpochMilli(scheduledAtMs).atZone(zoneId)
        val reference = Instant.ofEpochMilli(nowMs).atZone(zoneId)
        var guard = 0
        while (!candidate.isAfter(reference) && guard < 10_000) {
            candidate = when (repeat) {
                ReminderRepeat.DAILY -> candidate.plusDays(1)
                ReminderRepeat.WEEKLY -> candidate.plusWeeks(1)
                ReminderRepeat.MONTHLY -> candidate.plusMonths(1)
                ReminderRepeat.NONE -> return null
            }
            guard++
        }
        return candidate.toInstant().toEpochMilli()
    }

    /** Deterministic non-colliding notification ID for reminder channel. */
    fun reminderNotificationId(noteId: String): Int =
        10_000 + (abs(noteId.hashCode().toLong()) % 40_000L).toInt()

    /** Deterministic non-colliding notification ID for silent pinned-to-shade channel. */
    fun pinnedNotificationId(noteId: String): Int =
        60_000 + (abs(noteId.hashCode().toLong()) % 40_000L).toInt()

    /** Deterministic PendingIntent request code for AlarmManager. */
    fun alarmRequestCode(noteId: String): Int =
        110_000 + (abs(noteId.hashCode().toLong()) % 40_000L).toInt()

    fun formatPreviewLines(entry: NoteWithDetails, maxLines: Int = 2): String {
        val lines = if (entry.note.type == NoteType.CHECKLIST) {
            val grouped = ChecklistOrdering.group(entry.checklistItems)
            val ordered = (grouped.active + grouped.completed)
                .filter { it.text.isNotBlank() }
                .take(maxLines)
            ordered.map { item ->
                if (item.isChecked) "[x] ${item.text.trim()}" else "[ ] ${item.text.trim()}"
            }
        } else {
            entry.note.body
                .lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .take(maxLines)
                .toList()
        }
        return lines.joinToString("\n")
    }
}
