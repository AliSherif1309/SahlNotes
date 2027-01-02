package com.sahl.notes.domain

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

enum class MarkdownFormatAction {
    BOLD,
    ITALIC,
    STRIKETHROUGH,
    HEADING,
    BULLET,
    CHECKLIST,
    QUOTE,
    CODE,
    CODE_BLOCK,
    DIVIDER,
    TIMESTAMP,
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
        action: MarkdownFormatAction,
        timestampText: String? = null
    ): FormattedTextResult {
        val safeStart = selectionStart.coerceIn(0, text.length)
        val safeEnd = selectionEnd.coerceIn(safeStart, text.length)
        return when (action) {
            MarkdownFormatAction.BOLD -> wrapSelection(text, safeStart, safeEnd, "**", "**")
            MarkdownFormatAction.ITALIC -> wrapSelection(text, safeStart, safeEnd, "*", "*")
            MarkdownFormatAction.STRIKETHROUGH -> wrapSelection(text, safeStart, safeEnd, "~~", "~~")
            MarkdownFormatAction.CODE -> wrapSelection(text, safeStart, safeEnd, "`", "`")
            MarkdownFormatAction.CODE_BLOCK -> insertCodeBlock(text, safeStart, safeEnd)
            MarkdownFormatAction.DIVIDER -> insertBlockToken(text, safeStart, safeEnd, "---")
            MarkdownFormatAction.TIMESTAMP -> {
                val stamp = timestampText?.takeIf { it.isNotBlank() }
                    ?: SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
                val before = text.substring(0, safeStart)
                val after = text.substring(safeEnd)
                val newText = before + stamp + after
                val pos = safeStart + stamp.length
                FormattedTextResult(newText, pos, pos)
            }
            MarkdownFormatAction.WIKI_LINK -> wrapSelection(text, safeStart, safeEnd, "[[", "]]")
            MarkdownFormatAction.HEADING -> prefixLine(text, safeStart, safeEnd, "## ")
            MarkdownFormatAction.BULLET -> prefixLine(text, safeStart, safeEnd, "- ")
            MarkdownFormatAction.CHECKLIST -> prefixLine(text, safeStart, safeEnd, "- [ ] ")
            MarkdownFormatAction.QUOTE -> prefixLine(text, safeStart, safeEnd, "> ")
        }
    }

    private fun insertCodeBlock(text: String, start: Int, end: Int): FormattedTextResult {
        val before = text.substring(0, start)
        val selected = text.substring(start, end)
        val after = text.substring(end)
        val leadingNewline = if (before.isEmpty() || before.endsWith("\n")) "" else "\n"
        val trailingNewline = if (after.isEmpty() || after.startsWith("\n")) "" else "\n"
        val prefix = "$leadingNewline```\n"
        val suffix = "\n```$trailingNewline"
        val newText = before + prefix + selected + suffix + after
        val cursorStart = before.length + prefix.length
        return FormattedTextResult(newText, cursorStart, cursorStart + selected.length)
    }

    private fun insertBlockToken(text: String, start: Int, end: Int, token: String): FormattedTextResult {
        val before = text.substring(0, start)
        val after = text.substring(end)
        val leading = when {
            before.isEmpty() -> ""
            before.endsWith("\n") -> ""
            else -> "\n"
        }
        val trailing = "\n"
        val insertion = "$leading$token$trailing"
        val newText = before + insertion + after
        val pos = before.length + insertion.length
        return FormattedTextResult(newText, pos, pos)
    }

    private val smartTaskRegex = Regex("""^(\s*[-*•]\s+)\[([ xX])]\s*(.*)$""")
    private val smartBulletRegex = Regex("""^(\s*[-*•]\s+)(.*)$""")
    private val smartNumberedRegex = Regex("""^(\s*)(\d+)([.)]\s+)(.*)$""")
    private val smartQuoteRegex = Regex("""^(\s*>\s+)(.*)$""")

    /**
     * Continues Markdown lists/tasks/quotes automatically when pressing Enter, or cleanly exits
     * the list when pressing Enter on an empty list item line.
     */
    fun applySmartNewline(
        previousText: String,
        newText: String,
        newCursor: Int
    ): FormattedTextResult? {
        if (newText.length != previousText.length + 1) return null
        if (newCursor !in 1..newText.length) return null
        if (newText[newCursor - 1] != '\n') return null

        val insertedIndex = newCursor - 1
        val lineStart = newText.lastIndexOf('\n', (insertedIndex - 1).coerceAtLeast(0)).let {
            if (insertedIndex == 0 || it < 0) 0 else it + 1
        }
        val prevLine = newText.substring(lineStart, insertedIndex)

        fun exitEmptyLine(): FormattedTextResult {
            val cleaned = newText.removeRange(lineStart, insertedIndex + 1)
            return FormattedTextResult(cleaned, lineStart, lineStart)
        }

        fun insertContinuation(prefix: String): FormattedTextResult {
            val updated = newText.substring(0, newCursor) + prefix + newText.substring(newCursor)
            val pos = newCursor + prefix.length
            return FormattedTextResult(updated, pos, pos)
        }

        smartTaskRegex.matchEntire(prevLine)?.let { m ->
            val content = m.groupValues[3]
            return if (content.isBlank()) exitEmptyLine()
            else insertContinuation("${m.groupValues[1]}[ ] ")
        }

        smartBulletRegex.matchEntire(prevLine)?.let { m ->
            val content = m.groupValues[2]
            return if (content.isBlank()) exitEmptyLine()
            else insertContinuation(m.groupValues[1])
        }

        smartNumberedRegex.matchEntire(prevLine)?.let { m ->
            val content = m.groupValues[4]
            if (content.isBlank()) return exitEmptyLine()
            val num = m.groupValues[2].toIntOrNull() ?: return null
            val nextPrefix = "${m.groupValues[1]}${num + 1}${m.groupValues[3]}"
            return insertContinuation(nextPrefix)
        }

        smartQuoteRegex.matchEntire(prevLine)?.let { m ->
            val content = m.groupValues[2]
            return if (content.isBlank()) exitEmptyLine()
            else insertContinuation(m.groupValues[1])
        }

        return null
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

/**
 * Pure-JVM detector and inserter for inline `[[Wiki Link]]` and `#hashtag` autocomplete chips.
 */
object InlineAutocomplete {
    enum class TriggerKind {
        WIKI_LINK,
        HASHTAG
    }

    data class AutocompleteTrigger(
        val kind: TriggerKind,
        val query: String,
        val replaceStart: Int,
        val replaceEnd: Int
    )

    private val hashtagCharsRegex = Regex("""^[\p{L}\p{N}_-]{0,40}$""")
    private val boundaryChars = setOf('(', '[', '{', '،', '؛')

    fun detectTrigger(text: String, cursor: Int): AutocompleteTrigger? {
        if (text.isEmpty() || cursor <= 0) return null
        val safeCursor = cursor.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', safeCursor - 1).let { if (it < 0) 0 else it + 1 }
        val lineBeforeCursor = text.substring(lineStart, safeCursor)

        // Check unclosed `[[` on the current line first
        val lastOpenBracket = lineBeforeCursor.lastIndexOf("[[")
        if (lastOpenBracket >= 0) {
            val afterOpen = lineBeforeCursor.substring(lastOpenBracket + 2)
            if (!afterOpen.contains("]]") && !afterOpen.contains(']')) {
                return AutocompleteTrigger(
                    kind = TriggerKind.WIKI_LINK,
                    query = afterOpen,
                    replaceStart = lineStart + lastOpenBracket,
                    replaceEnd = safeCursor
                )
            }
        }

        // Check `#` hashtag trigger on the current line
        val lastHash = lineBeforeCursor.lastIndexOf('#')
        if (lastHash >= 0) {
            val precededOk = lastHash == 0 ||
                lineBeforeCursor[lastHash - 1].isWhitespace() ||
                lineBeforeCursor[lastHash - 1] in boundaryChars
            if (precededOk) {
                val query = lineBeforeCursor.substring(lastHash + 1)
                if (hashtagCharsRegex.matches(query)) {
                    return AutocompleteTrigger(
                        kind = TriggerKind.HASHTAG,
                        query = query,
                        replaceStart = lineStart + lastHash,
                        replaceEnd = safeCursor
                    )
                }
            }
        }

        return null
    }

    fun applySuggestion(
        text: String,
        trigger: AutocompleteTrigger,
        suggestion: String
    ): FormattedTextResult {
        val safeStart = trigger.replaceStart.coerceIn(0, text.length)
        val safeEnd = trigger.replaceEnd.coerceIn(safeStart, text.length)
        val before = text.substring(0, safeStart)
        val after = text.substring(safeEnd)
        val cleanSuggestion = suggestion.trim().removePrefix("#")

        val replacement = when (trigger.kind) {
            TriggerKind.WIKI_LINK -> {
                val trimmedAfter = if (after.startsWith("]]")) after.removePrefix("]]") else after
                val needsSpace = trimmedAfter.isEmpty() || !trimmedAfter.first().isWhitespace()
                val inserted = "[[$cleanSuggestion]]" + if (needsSpace) " " else ""
                val newText = before + inserted + trimmedAfter
                val pos = before.length + inserted.length
                return FormattedTextResult(newText, pos, pos)
            }
            TriggerKind.HASHTAG -> {
                val needsSpace = after.isEmpty() || !after.first().isWhitespace()
                "#$cleanSuggestion" + if (needsSpace) " " else ""
            }
        }

        val newText = before + replacement + after
        val pos = before.length + replacement.length
        return FormattedTextResult(newText, pos, pos)
    }
}
