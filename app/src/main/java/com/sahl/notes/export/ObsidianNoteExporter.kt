package com.sahl.notes.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import com.sahl.notes.data.AppPrefs
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.NoteWithDetails
import com.sahl.notes.domain.ChecklistOrdering
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Formats and exports notes to an Obsidian vault folder (via Android SAF
 * `ACTION_OPEN_DOCUMENT_TREE` with persisted URI permission) so BME field notes
 * land cleanly in `Obsidian_Work` with zero reformatting.
 */
object ObsidianNoteExporter {
    const val MIME_MARKDOWN = "text/markdown"
    private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
    private val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val FILE_STAMP_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmm", Locale.US)

    /**
     * Produces Obsidian-ready Markdown.
     * - If the note body already begins with YAML frontmatter (`---`), it is preserved verbatim
     *   so BME Breakdown/PM templates export cleanly with zero reformatting.
     * - Otherwise, generates clean Obsidian YAML frontmatter plus the note title and body/checklist.
     */
    fun formatForObsidian(
        entry: NoteWithDetails,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val rawBody = entry.note.body.trimStart()
        if (entry.note.type == NoteType.TEXT && rawBody.startsWith("---\n") || rawBody.startsWith("---\r\n")) {
            return rawBody.trimEnd() + "\n"
        }

        val zdt = Instant.ofEpochMilli(entry.note.updatedAtMs).atZone(zoneId)
        val dateStr = DATE_FMT.format(zdt)
        val timeStr = TIME_FMT.format(zdt)
        val title = entry.note.title.trim()
        val labels = entry.activeLabels.map { it.name.trim() }.filter { it.isNotEmpty() }
        val tags = (listOf("sahl-notes") + labels.map { toTag(it) }).distinct()

        return buildString {
            appendLine("---")
            if (title.isNotEmpty()) {
                appendLine("title: \"${escapeYaml(title)}\"")
            }
            appendLine("date: $dateStr")
            appendLine("time: \"${escapeYaml(timeStr)}\"")
            appendLine("source: sahl-notes")
            appendLine("tags: [${tags.joinToString(", ")}]")
            appendLine("---")
            appendLine()
            if (title.isNotEmpty()) {
                appendLine("# $title")
                appendLine()
            }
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
                append(entry.note.body.trimEnd())
            }
        }.trimEnd() + "\n"
    }

    fun buildFileName(
        entry: NoteWithDetails,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val zdt = Instant.ofEpochMilli(entry.note.updatedAtMs).atZone(zoneId)
        val stamp = FILE_STAMP_FMT.format(zdt)
        val rawTitle = entry.note.title.trim()
        val slug = sanitizeToken(rawTitle, maxLen = 40).ifBlank {
            "SahlNote_${entry.note.id.take(6)}"
        }
        return "${stamp}_${slug}.md"
    }

    fun hasSavedFolder(context: Context): Boolean =
        !AppPrefs.getObsidianFolderUri(context).isNullOrBlank()

    fun getSavedFolderLabel(context: Context): String =
        AppPrefs.getObsidianFolderLabel(context).ifBlank { "Obsidian Inbox" }

    fun persistFolderUri(context: Context, uri: Uri): Boolean = runCatching {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        context.contentResolver.takePersistableUriPermission(uri, flags)
        val label = runCatching {
            DocumentsContract.getTreeDocumentId(uri)
                .substringAfter(':')
                .substringAfterLast('/')
                .ifBlank { uri.lastPathSegment.orEmpty() }
        }.getOrDefault(uri.lastPathSegment.orEmpty()).ifBlank { "Obsidian Inbox" }
        AppPrefs.setObsidianFolder(context, uri.toString(), label)
        true
    }.getOrDefault(false)

    fun saveToObsidianFolder(context: Context, entry: NoteWithDetails): Result<String> = runCatching {
        require(!entry.note.isLocked) { "Cannot export a locked note" }
        val treeUriStr = AppPrefs.getObsidianFolderUri(context)
        require(!treeUriStr.isNullOrBlank()) { "No Obsidian folder selected" }
        val treeUri = Uri.parse(treeUriStr)
        val treeDocUri = DocumentsContract.buildDocumentUriUsingTree(
            treeUri,
            DocumentsContract.getTreeDocumentId(treeUri)
        )
        val fileName = buildFileName(entry)
        val markdown = formatForObsidian(entry)
        val docUri = DocumentsContract.createDocument(
            context.contentResolver,
            treeDocUri,
            MIME_MARKDOWN,
            fileName
        ) ?: error("Could not create Markdown file")
        val stream = context.contentResolver.openOutputStream(docUri, "wt")
            ?: error("Could not open output stream")
        stream.use { it.write(markdown.toByteArray(Charsets.UTF_8)) }
        fileName
    }

    internal fun sanitizeToken(raw: String, maxLen: Int): String =
        raw.trim()
            .replace(Regex("""[\\/:*?"<>|,\s]+"""), "_")
            .replace(Regex("""[^\p{L}\p{N}_-]"""), "")
            .replace(Regex("""_+"""), "_")
            .trim('_', '-')
            .take(maxLen)
            .trimEnd('_', '-')

    internal fun escapeYaml(raw: String): String =
        raw.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\r", " ")
            .replace("\n", " ")

    private fun toTag(label: String): String =
        label.lowercase(Locale.ROOT)
            .replace(Regex("""\s+"""), "-")
            .replace(Regex("""[^\p{L}\p{N}_-]"""), "")
            .ifBlank { "note" }
}
