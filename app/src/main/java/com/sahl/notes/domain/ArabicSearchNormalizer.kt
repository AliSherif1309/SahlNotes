package com.sahl.notes.domain

import com.sahl.notes.data.NoteWithDetails
import java.util.Locale

/**
 * Arabic-aware search normalization, FTS index building, match highlighting, and matching across
 * note titles, bodies, checklist items, voice transcripts, auto-indexed photo OCR, and active labels.
 */
object ArabicSearchNormalizer {

    fun normalize(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        var lastWasSpace = true
        for (ch in input) {
            if (isArabicDiacriticOrTatweel(ch)) continue
            val mapped = normalizeChar(ch)
            if (mapped.isWhitespace()) {
                if (!lastWasSpace) {
                    sb.append(' ')
                    lastWasSpace = true
                }
            } else {
                sb.append(mapped.lowercaseChar())
                lastWasSpace = false
            }
        }
        return sb.toString().trim().lowercase(Locale.ROOT)
    }

    private fun normalizeChar(ch: Char): Char = when (ch) {
        '\u0623', // أ
        '\u0625', // إ
        '\u0622', // آ
        '\u0671'  // ٱ
        -> '\u0627' // ا
        '\u0629' -> '\u0647' // ة -> ه
        '\u0649' -> '\u064A' // ى -> ي
        else -> ch
    }

    private fun isArabicDiacriticOrTatweel(ch: Char): Boolean {
        val code = ch.code
        return code == 0x0640 ||
            (code in 0x064B..0x065F) ||
            code == 0x0670 ||
            (code in 0x06D6..0x06ED)
    }

    fun matches(text: String, query: String): Boolean {
        val normalizedQuery = normalize(query)
        if (normalizedQuery.isEmpty()) return true
        val normalizedText = normalize(text)
        val tokens = normalizedQuery.split(' ').filter { it.isNotEmpty() }
        return tokens.all { token -> normalizedText.contains(token) }
    }

    fun buildSearchableText(note: NoteWithDetails): String = buildString {
        append(note.note.title)
        if (!note.note.isLocked) {
            append(' ')
            append(note.note.body)
            if (note.note.ocrIndex.isNotBlank()) {
                append(' ')
                append(note.note.ocrIndex)
            }
            for (item in note.checklistItems) {
                append(' ')
                append(item.text)
            }
            for (attachment in note.attachments) {
                if (attachment.transcript.isNotBlank()) {
                    append(' ')
                    append(attachment.transcript)
                }
            }
        }
        for (label in note.activeLabels) {
            append(' ')
            append(label.name)
        }
    }

    fun buildNormalizedFtsContent(note: NoteWithDetails): String =
        normalize(buildSearchableText(note))

    /**
     * Converts a user search string into a safe SQLite FTS4 MATCH expression using prefix tokens.
     * Returns null when the query contains no valid FTS tokens.
     */
    fun buildFtsMatchQuery(query: String): String? {
        val normalized = normalize(query)
        if (normalized.isEmpty()) return null
        val tokens = normalized
            .split(Regex("""[^\p{L}\p{N}]+"""))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return null
        return tokens.joinToString(" ") { "$it*" }
    }

    fun matchesNote(note: NoteWithDetails, query: String): Boolean {
        val normalizedQuery = normalize(query)
        if (normalizedQuery.isEmpty()) return true
        val normalizedCombined = normalize(buildSearchableText(note))
        val tokens = normalizedQuery.split(' ').filter { it.isNotEmpty() }
        return tokens.all { token -> normalizedCombined.contains(token) }
    }

    fun matchesHashtag(note: NoteWithDetails, tag: String): Boolean {
        val normalizedTag = normalize(tag.removePrefix("#"))
        if (normalizedTag.isEmpty()) return true
        val tags = RichNoteParser.extractUniqueHashtags(note)
        return tags.any { normalize(it) == normalizedTag }
    }

    /**
     * Finds all character ranges in [original] that match any token of [query] using Arabic-aware
     * normalization (diacritics, alef/ta-marbuta/alef-maqsura variants, case-insensitive).
     * Used for search match highlighting on Home cards and Find-in-Note inside the editor.
     */
    fun findHighlightRanges(original: String, query: String): List<IntRange> {
        val normalizedQuery = normalize(query)
        if (original.isEmpty() || normalizedQuery.isEmpty()) return emptyList()
        val tokens = normalizedQuery.split(' ').filter { it.isNotEmpty() }.distinct()
        if (tokens.isEmpty()) return emptyList()

        // Map each normalized character back to its original index in `original`
        val normChars = StringBuilder(original.length)
        val indexMap = IntArray(original.length)
        var normLen = 0
        for (i in original.indices) {
            val ch = original[i]
            if (isArabicDiacriticOrTatweel(ch)) continue
            val mapped = normalizeChar(ch).lowercaseChar()
            normChars.append(mapped)
            indexMap[normLen] = i
            normLen++
        }
        val normText = normChars.toString()
        if (normText.isEmpty()) return emptyList()

        val rawRanges = mutableListOf<IntRange>()
        for (token in tokens) {
            var searchFrom = 0
            while (searchFrom < normText.length) {
                val found = normText.indexOf(token, startIndex = searchFrom)
                if (found < 0) break
                val origStart = indexMap[found]
                val lastNormIdx = (found + token.length - 1).coerceAtMost(normLen - 1)
                var origEnd = indexMap[lastNormIdx]
                // Include trailing diacritics attached to the final matched character
                while (origEnd + 1 < original.length && isArabicDiacriticOrTatweel(original[origEnd + 1])) {
                    origEnd++
                }
                rawRanges.add(origStart..origEnd)
                searchFrom = found + token.length.coerceAtLeast(1)
            }
        }
        if (rawRanges.isEmpty()) return emptyList()

        // Sort & merge overlapping ranges
        rawRanges.sortWith(compareBy<IntRange> { it.first }.thenBy { it.last })
        val merged = mutableListOf<IntRange>()
        for (r in rawRanges) {
            val last = merged.lastOrNull()
            if (last == null || r.first > last.last + 1) {
                merged.add(r)
            } else {
                merged[merged.lastIndex] = last.first..maxOf(last.last, r.last)
            }
        }
        return merged
    }

    /**
     * Extracts a compact context snippet centered around the first Arabic-normalized match so
     * search results deep inside long notes are immediately visible on Home cards.
     */
    fun buildContextSnippet(text: String, query: String, maxChars: Int = 150): String {
        if (query.isBlank() || text.length <= maxChars) return text
        val firstMatch = findHighlightRanges(text, query).firstOrNull() ?: return text
        if (firstMatch.first < maxChars / 2) return text

        var start = (firstMatch.first - maxChars / 3).coerceAtLeast(0)
        if (start > 0) {
            val prevSpace = text.lastIndexOf(' ', start)
            if (prevSpace in (start - 20).coerceAtLeast(0)..start) {
                start = prevSpace + 1
            }
        }
        val end = (start + maxChars).coerceAtMost(text.length)
        val snippet = text.substring(start, end).trim()
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < text.length) "…" else ""
        return "$prefix$snippet$suffix"
    }
}
