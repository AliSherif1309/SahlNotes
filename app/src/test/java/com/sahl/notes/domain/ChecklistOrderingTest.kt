package com.sahl.notes.domain

import com.sahl.notes.data.ChecklistItemEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChecklistOrderingTest {

    private fun sampleItems(): List<ChecklistItemEntity> = listOf(
        ChecklistItemEntity(id = "a", noteId = "n1", text = "First", isChecked = false, position = 0),
        ChecklistItemEntity(id = "b", noteId = "n1", text = "Second", isChecked = true, position = 1),
        ChecklistItemEntity(id = "c", noteId = "n1", text = "Third", isChecked = false, position = 2),
        ChecklistItemEntity(id = "d", noteId = "n1", text = "Fourth", isChecked = false, position = 3)
    )

    @Test
    fun groupsUncheckedBeforeCompletedPreservingPositionOrder() {
        val grouped = ChecklistOrdering.group(sampleItems())
        assertEquals(listOf("a", "c", "d"), grouped.active.map { it.id })
        assertEquals(listOf("b"), grouped.completed.map { it.id })
    }

    @Test
    fun togglingItemMovesBetweenActiveAndCompletedWithContiguousPositions() {
        val afterCheck = ChecklistOrdering.toggleItem(sampleItems(), "a", nowMs = 1000L)
        val groupedAfterCheck = ChecklistOrdering.group(afterCheck)

        assertEquals(listOf("c", "d"), groupedAfterCheck.active.map { it.id })
        assertEquals(listOf("a", "b"), groupedAfterCheck.completed.map { it.id })
        assertEquals(listOf(0, 1, 2, 3), afterCheck.map { it.position })
        assertTrue(afterCheck.first { it.id == "a" }.isChecked)

        val afterUncheck = ChecklistOrdering.toggleItem(afterCheck, "b", nowMs = 2000L)
        val groupedAfterUncheck = ChecklistOrdering.group(afterUncheck)
        assertEquals(listOf("c", "d", "b"), groupedAfterUncheck.active.map { it.id })
        assertEquals(listOf("a"), groupedAfterUncheck.completed.map { it.id })
        assertFalse(afterUncheck.first { it.id == "b" }.isChecked)
    }

    @Test
    fun moveActiveItemReordersAndRespectsBoundaries() {
        val initial = sampleItems()
        val movedUp = ChecklistOrdering.moveActiveItem(initial, "d", delta = -1, nowMs = 5000L)
        assertEquals(listOf("a", "d", "c"), ChecklistOrdering.group(movedUp).active.map { it.id })
        assertEquals(listOf("b"), ChecklistOrdering.group(movedUp).completed.map { it.id })
        assertEquals(listOf(0, 1, 2, 3), movedUp.map { it.position })

        val movedDown = ChecklistOrdering.moveActiveItem(movedUp, "a", delta = +1, nowMs = 6000L)
        assertEquals(listOf("d", "a", "c"), ChecklistOrdering.group(movedDown).active.map { it.id })

        // Boundary move does not throw or alter order
        val boundary = ChecklistOrdering.moveActiveItem(movedDown, "d", delta = -1, nowMs = 7000L)
        assertEquals(listOf("d", "a", "c"), ChecklistOrdering.group(boundary).active.map { it.id })
    }

    @Test
    fun uncheckAllAndDeleteCompletedWorkCleanly() {
        val unchecked = ChecklistOrdering.uncheckAll(sampleItems(), nowMs = 9000L)
        assertTrue(unchecked.none { it.isChecked })
        assertEquals(4, ChecklistOrdering.group(unchecked).active.size)

        val trimmed = ChecklistOrdering.deleteCompleted(sampleItems())
        assertEquals(listOf("a", "c", "d"), trimmed.map { it.id })
        assertEquals(listOf(0, 1, 2), trimmed.map { it.position })
    }

    @Test
    fun calculatesChecklistProgressIgnoringBlankItemsAndResetsOnUncheckAll() {
        val withBlank = sampleItems() + ChecklistItemEntity(
            id = "blank",
            noteId = "n1",
            text = "   ",
            isChecked = true,
            position = 4
        )
        val prog = ChecklistOrdering.progress(withBlank)
        assertEquals(1, prog.completed)
        assertEquals(4, prog.total)
        assertEquals(0.25f, prog.fraction, 0.0001f)

        val reset = ChecklistOrdering.uncheckAll(withBlank, nowMs = 9999L)
        val afterReset = ChecklistOrdering.progress(reset)
        assertEquals(0, afterReset.completed)
        assertEquals(4, afterReset.total)
        assertEquals(0f, afterReset.fraction, 0.0001f)
    }
}
