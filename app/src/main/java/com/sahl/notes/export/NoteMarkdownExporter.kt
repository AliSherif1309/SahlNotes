package com.sahl.notes.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.NoteWithDetails
import com.sahl.notes.domain.ChecklistOrdering
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Exports unlocked notes as clean UTF-8 Markdown (`.md`) files for sharing or archiving.
 */
object NoteMarkdownExporter {

    fun formatAsMarkdown(entry: NoteWithDetails): String = buildString {
        val title = entry.note.title.trim()
        if (title.isNotEmpty()) {
            append("# ")
            appendLine(title)
            appendLine()
        }

        val labels = entry.activeLabels.map { it.name.trim() }.filter { it.isNotEmpty() }
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(entry.note.updatedAtMs))
        append("<!-- updated: ")
        append(dateStr)
        if (labels.isNotEmpty()) {
            append(" | labels: ")
            append(labels.joinToString(", "))
        }
        appendLine(" -->")
        appendLine()

        if (entry.note.type == NoteType.CHECKLIST) {
            val grouped = ChecklistOrdering.group(entry.checklistItems)
            (grouped.active + grouped.completed)
                .filter { it.text.isNotBlank() }
                .forEach { item ->
                    val indent = if (item.indentLevel > 0) "  " else ""
                    val mark = if (item.isChecked) "x" else " "
                    appendLine("$indent- [$mark] ${item.text}")
                }
        } else {
            append(entry.note.body)
        }
    }.trimEnd() + "\n"

    fun exportToMarkdownFile(context: Context, entry: NoteWithDetails): File? {
        if (entry.note.isLocked) return null
        return runCatching {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = entry.note.title
                .replace(Regex("""[^\p{L}\p{N}\-_ ]"""), "")
                .trim()
                .replace(Regex("""\s+"""), "_")
                .take(40)
                .ifBlank { "sahl_note" }
            val file = File(dir, "${safeName}_${entry.note.id.take(6)}.md")
            file.writeText(formatAsMarkdown(entry), Charsets.UTF_8)
            file
        }.getOrNull()
    }

    fun shareMarkdown(context: Context, entry: NoteWithDetails): Boolean {
        val file = exportToMarkdownFile(context, entry) ?: return false
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/markdown"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, entry.note.title.ifBlank { file.name })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, file.name))
            true
        }.getOrDefault(false)
    }
}
