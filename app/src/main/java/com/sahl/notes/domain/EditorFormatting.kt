package com.sahl.notes.domain

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.ceil

enum class MarkdownFormatAction {
    BOLD,
    ITALIC,
    HEADING,
    BULLET,
    CHECKLIST,
    QUOTE,
    CODE,
    WIKI_LINK
}

data class FormattedTextResult(
    val text: String,
    val selectionStart: Int,
    val selectionEnd: Int
)

data class NoteWordStats(
    val words: Int,
    val characters: Int,
    val readingMinutes: Int
)

data class VoiceTimestampMarker(
    val id: String,
    val positionMs: Long,
    val label: String = ""
)

/**
 * Pure-JVM Markdown toolbar formatter, editor Undo/Redo history stack, word/reading-time stats,
 * and voice note timestamp marker codec.
 */
object MarkdownFormatter {

    fun applyFormat(
        text: String,
        selectionStart: Int,
        selectionEnd: Int,
        action: MarkdownFormatAction
    ): FormattedTextResult {
        val safeStart = selectionStart.coerceIn(0, text.length)
        val safeEnd = selectionEnd.coerceIn(safeStart, text.length)
        return when (action) {
            MarkdownFormatAction.BOLD -> wrapSelection(text, safeStart, safeEnd, "**", "**")
            MarkdownFormatAction.ITALIC -> wrapSelection(text, safeStart, safeEnd, "*", "*")
            MarkdownFormatAction.CODE -> wrapSelection(text, safeStart, safeEnd, "`", "`")
            MarkdownFormatAction.WIKI_LINK -> wrapSelection(text, safeStart, safeEnd, "[[", "]]")
            MarkdownFormatAction.HEADING -> prefixLine(text, safeStart, safeEnd, "## ")
            MarkdownFormatAction.BULLET -> prefixLine(text, safeStart, safeEnd, "- ")
            MarkdownFormatAction.CHECKLIST -> prefixLine(text, safeStart, safeEnd, "- [ ] ")
            MarkdownFormatAction.QUOTE -> prefixLine(text, safeStart, safeEnd, "> ")
        }
    }

    private fun wrapSelection(
        text: String,
        start: Int,
        end: Int,
        prefix: String,
        suffix: String
    ): FormattedTextResult {
        val before = text.substring(0, start)
        val selected = text.substring(start, end)
        val after = text.substring(end)
        // Toggle off if already wrapped (either around or inside selection)
        if (selected.isNotEmpty() && before.endsWith(prefix) && after.startsWith(suffix)) {
            val newText = before.dropLast(prefix.length) + selected + after.drop(suffix.length)
            val newStart = start - prefix.length
            return FormattedTextResult(newText, newStart, newStart + selected.length)
        }
        if (selected.length > prefix.length + suffix.length &&
            selected.startsWith(prefix) &&
            selected.endsWith(suffix)
        ) {
            val inner = selected.substring(prefix.length, selected.length - suffix.length)
            val newText = "$before$inner$after"
            return FormattedTextResult(newText, start, start + inner.length)
        }
        val newText = "$before$prefix$selected$suffix$after"
        val cursorStart = start + prefix.length
        val cursorEnd = cursorStart + selected.length
        return FormattedTextResult(newText, cursorStart, cursorEnd)
    }

    private fun prefixLine(
        text: String,
        start: Int,
        end: Int,
        linePrefix: String
    ): FormattedTextResult {
        val lineStart = text.lastIndexOf('\n', (start - 1).coerceAtLeast(0)).let {
            if (start == 0 || it < 0) 0 else it + 1
        }
        val before = text.substring(0, lineStart)
        val rest = text.substring(lineStart)
        if (rest.startsWith(linePrefix)) {
            val newText = before + rest.removePrefix(linePrefix)
            val delta = -linePrefix.length
            return FormattedTextResult(
                text = newText,
                selectionStart = (start + delta).coerceAtLeast(lineStart),
                selectionEnd = (end + delta).coerceAtLeast(lineStart)
            )
        }
        val newText = before + linePrefix + rest
        return FormattedTextResult(
            text = newText,
            selectionStart = start + linePrefix.length,
            selectionEnd = end + linePrefix.length
        )
    }

    fun computeWordStats(title: String, body: String, checklistTexts: List<String> = emptyList()): NoteWordStats {
        val combined = buildString {
            if (title.isNotBlank()) append(title).append(' ')
            if (body.isNotBlank()) append(body).append(' ')
            checklistTexts.forEach { if (it.isNotBlank()) append(it).append(' ') }
        }.trim()
        if (combined.isEmpty()) return NoteWordStats(words = 0, characters = 0, readingMinutes = 0)
        val words = combined.split(Regex("""\s+""")).count { it.isNotBlank() }
        val chars = combined.count { !it.isWhitespace() }
        val minutes = if (words == 0) 0 else ceil(words / 200.0).toInt().coerceAtLeast(1)
        return NoteWordStats(words = words, characters = chars, readingMinutes = minutes)
    }
}

/**
 * Bounded Undo/Redo stack for in-editor text/title/checklist snapshots.
 */
class EditorUndoManager<T>(private val maxHistory: Int = 50) {
    private val undoStack = ArrayDeque<T>()
    private val redoStack = ArrayDeque<T>()
    private var current: T? = null

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val currentSnapshot: T? get() = current

    fun canUndoWithLive(live: T): Boolean = undoStack.isNotEmpty() || (current != null && current != live)

    fun reset(initial: T) {
        undoStack.clear()
        redoStack.clear()
        current = initial
    }

    fun push(next: T) {
        val cur = current
        if (cur == next) return
        if (cur != null) {
            undoStack.addLast(cur)
            while (undoStack.size > maxHistory) {
                undoStack.removeFirst()
            }
        }
        current = next
        redoStack.clear()
    }

    fun undo(): T? {
        if (undoStack.isEmpty()) return null
        val prev = undoStack.removeLast()
        current?.let { redoStack.addLast(it) }
        current = prev
        return prev
    }

    fun redo(): T? {
        if (redoStack.isEmpty()) return null
        val next = redoStack.removeLast()
        current?.let { undoStack.addLast(it) }
        current = next
        return next
    }
}

object VoiceMarkerCodec {
    fun encode(markers: List<VoiceTimestampMarker>): String {
        val arr = JSONArray()
        markers.sortedBy { it.positionMs }.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("ms", m.positionMs.coerceAtLeast(0L))
                    put("label", m.label)
                }
            )
        }
        return arr.toString()
    }

    fun decode(raw: String?): List<VoiceTimestampMarker> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { "m_$i" }
                    val ms = o.optLong("ms", 0L).coerceAtLeast(0L)
                    val label = o.optString("label", "")
                    add(VoiceTimestampMarker(id = id, positionMs = ms, label = label))
                }
            }.sortedBy { it.positionMs }
        }.getOrDefault(emptyList())
    }
}
