package com.sahl.notes.domain

import com.sahl.notes.data.NoteEntity
import kotlin.math.ceil

/**
 * 30-day Trash retention policy with tombstone auto-purge support.
 */
object TrashPolicy {
    const val RETENTION_DAYS: Int = 30
    const val DAY_MS: Long = 24L * 60L * 60L * 1000L
    const val RETENTION_MS: Long = RETENTION_DAYS * DAY_MS

    fun isExpired(note: NoteEntity, nowMs: Long): Boolean {
        if (!note.isTrashed || note.deleted) return false
        val trashedAt = note.trashedAtMs ?: return false
        return nowMs - trashedAt >= RETENTION_MS
    }

    fun daysRemaining(note: NoteEntity, nowMs: Long): Int {
        if (!note.isTrashed || note.deleted) return 0
        val trashedAt = note.trashedAtMs ?: return RETENTION_DAYS
        val elapsed = (nowMs - trashedAt).coerceAtLeast(0L)
        val remainingMs = (RETENTION_MS - elapsed).coerceAtLeast(0L)
        return ceil(remainingMs.toDouble() / DAY_MS.toDouble()).toInt().coerceIn(0, RETENTION_DAYS)
    }
}
