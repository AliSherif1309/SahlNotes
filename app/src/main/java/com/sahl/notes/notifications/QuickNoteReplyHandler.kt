package com.sahl.notes.notifications

import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import com.sahl.notes.R
import com.sahl.notes.data.AppPrefs
import com.sahl.notes.data.NoteEntity
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.SahlNotesRepository

/**
 * Pure + Robolectric-testable handler for `RemoteInput` direct-reply quick notes
 * triggered from the sticky quick-add notification in the notification shade.
 */
object QuickNoteReplyHandler {

    data class ParsedQuickNote(
        val title: String,
        val body: String
    )

    fun extractReplyText(intent: Intent): String? =
        RemoteInput.getResultsFromIntent(intent)
            ?.getCharSequence(SahlNotif.KEY_QUICK_NOTE_REPLY)
            ?.toString()

    fun parseQuickNoteText(rawText: String?): ParsedQuickNote? {
        val trimmed = rawText?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val lines = trimmed.lines().map { it.trimEnd() }
        val nonBlankCount = lines.count { it.isNotBlank() }
        return if (nonBlankCount >= 2) {
            val firstIdx = lines.indexOfFirst { it.isNotBlank() }
            val title = lines[firstIdx].trim()
            val body = lines.drop(firstIdx + 1).joinToString("\n").trim()
            ParsedQuickNote(title = title, body = body)
        } else {
            ParsedQuickNote(title = "", body = trimmed)
        }
    }

    /**
     * Persists the direct-reply text into Room (triggering Firestore cloud sync & widget refresh
     * via repository mutation listeners) and refreshes the sticky shade notification so Android
     * immediately clears the inline reply spinner and displays the newly saved note.
     */
    suspend fun handleReply(
        context: Context,
        repository: SahlNotesRepository,
        intent: Intent,
        refreshNotification: Boolean = true,
        nowMs: Long = System.currentTimeMillis()
    ): NoteEntity? {
        val parsed = parseQuickNoteText(extractReplyText(intent))
        val created = if (parsed != null) {
            repository.createNote(
                type = NoteType.TEXT,
                initialTitle = parsed.title,
                initialBody = parsed.body,
                nowMs = nowMs
            )
        } else {
            null
        }
        if (refreshNotification && AppPrefs.isStickyQuickAddEnabled(context)) {
            val localized = AppPrefs.wrapContext(context)
            val savedLabel = if (created != null) localized.getString(R.string.notif_sticky_saved) else null
            SahlNotif.refreshStickyQuickAdd(context, repository, justSavedMessage = savedLabel)
        }
        return created
    }
}
