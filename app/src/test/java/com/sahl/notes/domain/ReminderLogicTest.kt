package com.sahl.notes.domain

import com.sahl.notes.data.ChecklistItemEntity
import com.sahl.notes.data.NoteEntity
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.NoteWithDetails
import com.sahl.notes.data.ReminderRepeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset
import java.time.ZonedDateTime

class ReminderLogicTest {

    private val utc = ZoneOffset.UTC

    @Test
    fun oneTimeReminderDoesNotRepeat() {
        val scheduled = ZonedDateTime.of(2026, 6, 15, 9, 0, 0, 0, utc).toInstant().toEpochMilli()
        assertNull(ReminderLogic.computeNextOccurrence(scheduled, ReminderRepeat.NONE, scheduled, utc))
    }

    @Test
    fun dailyWeeklyAndMonthlyRecurrencesAdvancePastNow() {
        val start = ZonedDateTime.of(2026, 1, 31, 8, 30, 0, 0, utc).toInstant().toEpochMilli()

        val nextDaily = ReminderLogic.computeNextOccurrence(start, ReminderRepeat.DAILY, start, utc)!!
        assertEquals(
            ZonedDateTime.of(2026, 2, 1, 8, 30, 0, 0, utc).toInstant().toEpochMilli(),
            nextDaily
        )

        val nextWeekly = ReminderLogic.computeNextOccurrence(start, ReminderRepeat.WEEKLY, start, utc)!!
        assertEquals(
            ZonedDateTime.of(2026, 2, 7, 8, 30, 0, 0, utc).toInstant().toEpochMilli(),
            nextWeekly
        )

        // Monthly from Jan 31 lands cleanly on Feb 28
        val nextMonthly = ReminderLogic.computeNextOccurrence(start, ReminderRepeat.MONTHLY, start, utc)!!
        assertEquals(
            ZonedDateTime.of(2026, 2, 28, 8, 30, 0, 0, utc).toInstant().toEpochMilli(),
            nextMonthly
        )

        // Missed 3 days while powered off -> jumps straight to future occurrence
        val threeDaysLater = ZonedDateTime.of(2026, 2, 3, 12, 0, 0, 0, utc).toInstant().toEpochMilli()
        val caughtUp = ReminderLogic.computeNextOccurrence(start, ReminderRepeat.DAILY, threeDaysLater, utc)!!
        assertEquals(
            ZonedDateTime.of(2026, 2, 4, 8, 30, 0, 0, utc).toInstant().toEpochMilli(),
            caughtUp
        )
    }

    @Test
    fun snoozeAddsThirtyMinutesAndIdsDoNotCollide() {
        val now = 1_750_000_000_000L
        assertEquals(now + 30L * 60_000L, ReminderLogic.computeSnoozeTrigger(now))

        val reminderId = ReminderLogic.reminderNotificationId("note-abc")
        val pinnedId = ReminderLogic.pinnedNotificationId("note-abc")
        val alarmCode = ReminderLogic.alarmRequestCode("note-abc")
        assertNotEquals(reminderId, pinnedId)
        assertNotEquals(reminderId, alarmCode)
        assertNotEquals(pinnedId, alarmCode)
        assertTrue(reminderId > 0 && pinnedId > 0 && alarmCode > 0)
    }

    @Test
    fun formatPreviewLinesHandlesTextAndChecklistNotes() {
        val textNote = NoteWithDetails(
            note = NoteEntity(id = "t1", title = "Plan", body = "Line 1\n\nLine 2\nLine 3", type = NoteType.TEXT)
        )
        assertEquals("Line 1\nLine 2", ReminderLogic.formatPreviewLines(textNote, maxLines = 2))

        val checklistNote = NoteWithDetails(
            note = NoteEntity(id = "c1", title = "Groceries", type = NoteType.CHECKLIST),
            checklistItems = listOf(
                ChecklistItemEntity(id = "i1", noteId = "c1", text = "Milk", isChecked = false, position = 0),
                ChecklistItemEntity(id = "i2", noteId = "c1", text = "Dates", isChecked = true, position = 1),
                ChecklistItemEntity(id = "i3", noteId = "c1", text = "Bread", isChecked = false, position = 2)
            )
        )
        assertEquals("[ ] Milk\n[ ] Bread", ReminderLogic.formatPreviewLines(checklistNote, maxLines = 2))
    }
}
