package com.sahl.notes.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import com.sahl.notes.R
import com.sahl.notes.domain.ChecklistOrdering

/**
 * Deep 2-way handoff between SahlNotes checklists/task lines and sibling app SahlTasks (`com.sahl.tasks`).
 * Hidden / safe no-op whenever `com.sahl.tasks` is not installed.
 */
object SahlTasksHandoff {
    const val SAHL_TASKS_PACKAGE = "com.sahl.tasks"
    const val EXTRA_QUICK_ADD = "com.sahl.tasks.extra.QUICK_ADD"
    const val EXTRA_DUE_EPOCH_MS = "com.sahl.tasks.extra.DUE_EPOCH_MS"
    const val EXTRA_SOURCE_APP = "com.sahl.tasks.extra.SOURCE_APP"
    const val EXTRA_SOURCE_NOTE_ID = "com.sahl.tasks.extra.SOURCE_NOTE_ID"

    fun isInstalled(context: Context): Boolean {
        val pm = context.packageManager
        val hasPkg = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(SAHL_TASKS_PACKAGE, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(SAHL_TASKS_PACKAGE, 0)
            }
            true
        }.getOrDefault(false)
        return hasPkg && pm.getLaunchIntentForPackage(SAHL_TASKS_PACKAGE) != null
    }

    fun formatPayload(entry: NoteWithDetails): String = buildString {
        val title = entry.note.title.trim()
        if (entry.note.type == NoteType.CHECKLIST) {
            val grouped = ChecklistOrdering.group(entry.checklistItems)
            val unchecked = grouped.active.map { it.text.trim() }.filter { it.isNotEmpty() }
            if (title.isNotEmpty()) append(title)
            if (unchecked.isNotEmpty()) {
                if (isNotEmpty()) append("\n")
                append(unchecked.joinToString("\n") { "- $it" })
            }
        } else {
            if (title.isNotEmpty()) append(title)
            val body = entry.note.body.trim()
            if (body.isNotEmpty()) {
                if (isNotEmpty()) append("\n")
                append(body)
            }
        }
    }

    fun buildTaskIntent(
        baseLaunchIntent: Intent,
        subject: String,
        text: String,
        dueAtMs: Long? = null,
        sourceNoteId: String? = null
    ): Intent = baseLaunchIntent.apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        putExtra(EXTRA_QUICK_ADD, true)
        putExtra(EXTRA_SOURCE_APP, "com.sahl.notes")
        if (!sourceNoteId.isNullOrBlank()) putExtra(EXTRA_SOURCE_NOTE_ID, sourceNoteId)
        if (subject.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, subject.trim())
        if (text.isNotBlank()) putExtra(Intent.EXTRA_TEXT, text.trim())
        if (dueAtMs != null && dueAtMs > 0L) putExtra(EXTRA_DUE_EPOCH_MS, dueAtMs)
    }

    fun sendToSahlTasks(context: Context, entry: NoteWithDetails): Boolean {
        if (!isInstalled(context) || entry.note.isLocked) return false
        val launchIntent = context.packageManager.getLaunchIntentForPackage(SAHL_TASKS_PACKAGE) ?: return false
        val payload = formatPayload(entry)
        if (payload.isNotBlank()) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.app_name), payload))
        }
        val intent = buildTaskIntent(
            baseLaunchIntent = launchIntent,
            subject = entry.note.title,
            text = payload,
            dueAtMs = entry.note.reminderAtMs,
            sourceNoteId = entry.note.id
        )
        return runCatching {
            context.startActivity(intent)
            Toast.makeText(context, context.getString(R.string.sent_to_sahl_tasks_toast), Toast.LENGTH_SHORT).show()
            true
        }.getOrDefault(false)
    }

    /**
     * 1-tap conversion of a single checklist item or `- [ ]` task line into a SahlTasks task.
     */
    fun sendSingleItemToSahlTasks(
        context: Context,
        itemText: String,
        noteTitle: String = "",
        reminderAtMs: Long? = null,
        sourceNoteId: String? = null
    ): Boolean {
        val cleaned = itemText.trim()
        if (cleaned.isEmpty() || !isInstalled(context)) return false
        val launchIntent = context.packageManager.getLaunchIntentForPackage(SAHL_TASKS_PACKAGE) ?: return false
        val payload = if (noteTitle.isNotBlank()) "$cleaned\n($noteTitle)" else cleaned
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.app_name), cleaned))
        val intent = buildTaskIntent(
            baseLaunchIntent = launchIntent,
            subject = cleaned,
            text = payload,
            dueAtMs = reminderAtMs,
            sourceNoteId = sourceNoteId
        )
        return runCatching {
            context.startActivity(intent)
            Toast.makeText(context, context.getString(R.string.sent_to_sahl_tasks_toast), Toast.LENGTH_SHORT).show()
            true
        }.getOrDefault(false)
    }
}
