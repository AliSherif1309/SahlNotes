package com.sahl.notes.domain

import com.sahl.notes.data.ChecklistItemEntity
import com.sahl.notes.data.NoteRevisionEntity
import com.sahl.notes.data.NoteType
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.abs

data class NoteContentSnapshot(
    val title: String,
    val body: String,
    val type: NoteType,
    val checklistJson: String
) {
    val isEmpty: Boolean
        get() = title.isBlank() && body.isBlank() && (checklistJson.isBlank() || checklistJson == "[]")

    fun fingerprint(): String = "$type\u0000${title.trim()}\u0000${body.trim()}\u0000$checklistJson"
}

/**
 * Pure JVM helpers for note version history (up to 10 local snapshots per note).
 */
object NoteRevisionHelper {
    const val MAX_REVISIONS_PER_NOTE: Int = 10
    const val MIN_SNAPSHOT_INTERVAL_MS: Long = 30_000L
    const val SIGNIFICANT_CHAR_DELTA: Int = 20

    fun encodeChecklistItems(items: List<ChecklistItemEntity>): String {
        val ordered = ChecklistOrdering.reindexGrouped(items).filter { it.text.isNotBlank() }
        val arr = JSONArray()
        ordered.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("text", item.text)
                    put("isChecked", item.isChecked)
                    put("position", item.position)
                    if (item.indentLevel > 0) put("indentLevel", item.indentLevel)
                }
            )
        }
        return arr.toString()
    }

    fun decodeChecklistItems(
        noteId: String,
        checklistJson: String,
        nowMs: Long = System.currentTimeMillis()
    ): List<ChecklistItemEntity> {
        if (checklistJson.isBlank()) return emptyList()
        val arr = runCatching { JSONArray(checklistJson) }.getOrNull() ?: return emptyList()
        val result = mutableListOf<ChecklistItemEntity>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val text = obj.optString("text", "")
            val id = obj.optString("id").trim().ifEmpty { UUID.randomUUID().toString() }
            val checked = obj.optBoolean("isChecked", false)
            val position = obj.optInt("position", i)
            val indentLevel = obj.optInt("indentLevel", 0).coerceIn(0, ChecklistOrdering.MAX_INDENT_LEVEL)
            result.add(
                ChecklistItemEntity(
                    id = id,
                    noteId = noteId,
                    text = text,
                    isChecked = checked,
                    position = position,
                    updatedAtMs = nowMs,
                    indentLevel = indentLevel
                )
            )
        }
        return ChecklistOrdering.reindexGrouped(result)
    }

    fun fromRevision(revision: NoteRevisionEntity): NoteContentSnapshot = NoteContentSnapshot(
        title = revision.title,
        body = revision.body,
        type = revision.type,
        checklistJson = revision.checklistJson
    )

    fun formatRevisionPreview(revision: NoteRevisionEntity, maxLines: Int = 3): String {
        if (revision.type == NoteType.CHECKLIST) {
            val items = decodeChecklistItems(revision.noteId, revision.checklistJson)
            return items.take(maxLines).joinToString("\n") { item ->
                if (item.isChecked) "[x] ${item.text}" else "[ ] ${item.text}"
            }
        }
        return revision.body
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(maxLines)
            .joinToString("\n")
    }

    /**
     * Decides whether the previous note state should be archived as a local snapshot before
     * applying [incoming]. Avoids flooding history during rapid keystroke auto-saves while
     * capturing every meaningful edit, type conversion, title change, or explicit restore.
     */
    fun shouldCaptureRevision(
        previous: NoteContentSnapshot,
        incoming: NoteContentSnapshot,
        latestRevision: NoteRevisionEntity?,
        nowMs: Long,
        force: Boolean = false
    ): Boolean {
        if (previous.isEmpty) return false
        if (previous.fingerprint() == incoming.fingerprint()) return false
        if (latestRevision != null && fromRevision(latestRevision).fingerprint() == previous.fingerprint()) {
            return false
        }
        if (force || latestRevision == null) return true

        val elapsed = nowMs - latestRevision.createdAtMs
        if (elapsed >= MIN_SNAPSHOT_INTERVAL_MS) return true

        if (previous.type != incoming.type) return true
        if (previous.title.trim() != incoming.title.trim()) return true

        val prevLen = previous.body.length + previous.checklistJson.length
        val nextLen = incoming.body.length + incoming.checklistJson.length
        return abs(nextLen - prevLen) >= SIGNIFICANT_CHAR_DELTA
    }

    enum class DiffLineKind {
        ADDED,
        REMOVED,
        CONTEXT
    }

    data class DiffLine(
        val kind: DiffLineKind,
        val text: String
    )

    data class RevisionDiffSummary(
        val addedCount: Int,
        val removedCount: Int,
        val lines: List<DiffLine>
    )

    /**
     * Computes a clean line-level diff between a historical snapshot ([revisionText]) and the
     * current note text ([currentText]) using LCS alignment.
     */
    fun computeDiff(
        revisionText: String,
        currentText: String,
        maxPreviewLines: Int = 12
    ): RevisionDiffSummary {
        val oldLines = revisionText.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
        val newLines = currentText.lines().map { it.trimEnd() }.filter { it.isNotBlank() }

        val n = oldLines.size
        val m = newLines.size
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) {
            for (j in m - 1 downTo 0) {
                dp[i][j] = if (oldLines[i] == newLines[j]) {
                    dp[i + 1][j + 1] + 1
                } else {
                    maxOf(dp[i + 1][j], dp[i][j + 1])
                }
            }
        }

        val allDiff = mutableListOf<DiffLine>()
        var added = 0
        var removed = 0
        var i = 0
        var j = 0
        while (i < n && j < m) {
            when {
                oldLines[i] == newLines[j] -> {
                    allDiff.add(DiffLine(DiffLineKind.CONTEXT, oldLines[i]))
                    i++
                    j++
                }
                dp[i + 1][j] >= dp[i][j + 1] -> {
                    allDiff.add(DiffLine(DiffLineKind.REMOVED, oldLines[i]))
                    removed++
                    i++
                }
                else -> {
                    allDiff.add(DiffLine(DiffLineKind.ADDED, newLines[j]))
                    added++
                    j++
                }
            }
        }
        while (i < n) {
            allDiff.add(DiffLine(DiffLineKind.REMOVED, oldLines[i]))
            removed++
            i++
        }
        while (j < m) {
            allDiff.add(DiffLine(DiffLineKind.ADDED, newLines[j]))
            added++
            j++
        }

        // Prioritize changed lines in preview so small edits in long notes are always shown
        val changed = allDiff.filter { it.kind != DiffLineKind.CONTEXT }
        val preview = if (changed.isNotEmpty()) {
            changed.take(maxPreviewLines)
        } else {
            allDiff.take(maxPreviewLines)
        }

        return RevisionDiffSummary(
            addedCount = added,
            removedCount = removed,
            lines = preview
        )
    }
}
