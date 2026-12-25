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
 * Clean 1-tap handoff from SahlNotes checklists/notes to sibling app SahlTasks (`com.sahl.tasks`).
 * Hidden / safe no-op whenever `com.sahl.tasks` is not installed.
 */
object SahlTasksHandoff {
    const val SAHL_TASKS_PACKAGE = "com.sahl.tasks"
    const val EXTRA_QUICK_ADD = "com.sahl.tasks.extra.QUICK_ADD"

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

    fun sendToSahlTasks(context: Context, entry: NoteWithDetails): Boolean {
        if (!isInstalled(context) || entry.note.isLocked) return false
        val launchIntent = context.packageManager.getLaunchIntentForPackage(SAHL_TASKS_PACKAGE) ?: return false
        val payload = formatPayload(entry)
        if (payload.isNotBlank()) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.app_name), payload))
        }
        launchIntent.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(EXTRA_QUICK_ADD, true)
            if (entry.note.title.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, entry.note.title.trim())
            if (payload.isNotBlank()) putExtra(Intent.EXTRA_TEXT, payload)
        }
        return runCatching {
            context.startActivity(launchIntent)
            Toast.makeText(context, context.getString(R.string.sent_to_sahl_tasks_toast), Toast.LENGTH_SHORT).show()
            true
        }.getOrDefault(false)
    }
}
