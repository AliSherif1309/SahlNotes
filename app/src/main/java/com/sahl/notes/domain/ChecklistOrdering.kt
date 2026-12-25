package com.sahl.notes.domain

import com.sahl.notes.data.ChecklistItemEntity

data class GroupedChecklist(
    val active: List<ChecklistItemEntity>,
    val completed: List<ChecklistItemEntity>
)

data class ChecklistProgress(
    val completed: Int,
    val total: Int,
    val fraction: Float
)

/**
 * Pure domain helpers for checklist completion grouping, progress calculation, and deterministic ordering.
 */
object ChecklistOrdering {

    fun progress(items: List<ChecklistItemEntity>): ChecklistProgress {
        val meaningful = items.filter { it.text.isNotBlank() }
        val total = meaningful.size
        if (total == 0) return ChecklistProgress(completed = 0, total = 0, fraction = 0f)
        val completed = meaningful.count { it.isChecked }
        return ChecklistProgress(
            completed = completed,
            total = total,
            fraction = (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        )
    }

    fun group(items: List<ChecklistItemEntity>): GroupedChecklist {
        val sorted = items.sortedWith(compareBy<ChecklistItemEntity> { it.position }.thenBy { it.id })
        val active = sorted.filter { !it.isChecked }
        val completed = sorted.filter { it.isChecked }
        return GroupedChecklist(active = active, completed = completed)
    }

    fun toggleItem(
        items: List<ChecklistItemEntity>,
        itemId: String,
        nowMs: Long = System.currentTimeMillis()
    ): List<ChecklistItemEntity> {
        val updated = items.map { item ->
            if (item.id == itemId) {
                item.copy(isChecked = !item.isChecked, updatedAtMs = nowMs)
            } else {
                item
            }
        }
        return reindexGrouped(updated)
    }

    fun moveActiveItem(
        items: List<ChecklistItemEntity>,
        itemId: String,
        delta: Int,
        nowMs: Long = System.currentTimeMillis()
    ): List<ChecklistItemEntity> {
        if (delta == 0) return items
        val grouped = group(items)
        val active = grouped.active.toMutableList()
        val index = active.indexOfFirst { it.id == itemId }
        if (index < 0) return items
        val targetIndex = (index + delta).coerceIn(0, active.lastIndex)
        if (targetIndex == index) return items
        val moved = active.removeAt(index)
        active.add(targetIndex, moved.copy(updatedAtMs = nowMs))
        val reindexedActive = active.mapIndexed { pos, item ->
            if (item.position == pos) item else item.copy(position = pos, updatedAtMs = nowMs)
        }
        val reindexedCompleted = grouped.completed.mapIndexed { idx, item ->
            val pos = reindexedActive.size + idx
            if (item.position == pos) item else item.copy(position = pos)
        }
        return reindexedActive + reindexedCompleted
    }

    fun reindexGrouped(items: List<ChecklistItemEntity>): List<ChecklistItemEntity> {
        val grouped = group(items)
        val combined = grouped.active + grouped.completed
        return combined.mapIndexed { index, item ->
            if (item.position == index) item else item.copy(position = index)
        }
    }

    fun uncheckAll(
        items: List<ChecklistItemEntity>,
        nowMs: Long = System.currentTimeMillis()
    ): List<ChecklistItemEntity> =
        reindexGrouped(items.map { if (it.isChecked) it.copy(isChecked = false, updatedAtMs = nowMs) else it })

    fun deleteCompleted(items: List<ChecklistItemEntity>): List<ChecklistItemEntity> =
        reindexGrouped(items.filter { !it.isChecked })

    fun bodyToChecklistItems(
        noteId: String,
        body: String,
        nowMs: Long = System.currentTimeMillis()
    ): List<ChecklistItemEntity> {
        val lines = body.lines().map { it.trim() }.filter { it.isNotEmpty() }
        return lines.mapIndexed { index, raw ->
            val checked = raw.startsWith("[x] ", ignoreCase = true) || raw.startsWith("✓ ")
            val cleaned = raw
                .removePrefix("[x] ")
                .removePrefix("[X] ")
                .removePrefix("[ ] ")
                .removePrefix("- ")
                .removePrefix("• ")
                .removePrefix("✓ ")
                .trim()
            ChecklistItemEntity(
                noteId = noteId,
                text = cleaned,
                isChecked = checked,
                position = index,
                updatedAtMs = nowMs
            )
        }
    }

    fun checklistItemsToBody(items: List<ChecklistItemEntity>): String {
        val grouped = group(items)
        return (grouped.active + grouped.completed)
            .filter { it.text.isNotBlank() }
            .joinToString("\n") { item ->
                if (item.isChecked) "[x] ${item.text}" else item.text
            }
    }
}
