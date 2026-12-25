package com.sahl.notes.domain

import com.sahl.notes.data.NoteWithDetails
import java.util.Locale

/**
 * Arabic-aware search normalization and matching across note titles, bodies, checklist items, and labels.
 *
 * Normalization rules:
 * - Strip Arabic tashkeel / harakat (\u064B..\u065F, \u0670, \u06D6..\u06ED) and tatweel (\u0640)
 * - Unify Alef forms: أ / إ / آ / ٱ -> ا
 * - Unify Teh Marbuta: ة -> ه
 * - Unify Alef Maksura: ى -> ي
 * - Lowercase Latin text and normalize whitespace
 */
object ArabicSearchNormalizer {

    fun normalize(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        var lastWasSpace = true
        for (ch in input) {
            if (isArabicDiacriticOrTatweel(ch)) continue
            val mapped = when (ch) {
                '\u0623', // أ
                '\u0625', // إ
                '\u0622', // آ
                '\u0671'  // ٱ
                -> '\u0627' // ا
                '\u0629' -> '\u0647' // ة -> ه
                '\u0649' -> '\u064A' // ى -> ي
                else -> ch
            }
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

    private fun isArabicDiacriticOrTatweel(ch: Char): Boolean {
        val code = ch.code
        return code == 0x0640 || // tatweel ـ
            (code in 0x064B..0x065F) || // standard harakat + maddah/hamza marks
            code == 0x0670 || // superscript alef
            (code in 0x06D6..0x06ED) // Quranic annotation signs
    }

    fun matches(text: String, query: String): Boolean {
        val normalizedQuery = normalize(query)
        if (normalizedQuery.isEmpty()) return true
        val normalizedText = normalize(text)
        val tokens = normalizedQuery.split(' ').filter { it.isNotEmpty() }
        return tokens.all { token -> normalizedText.contains(token) }
    }

    fun matchesNote(note: NoteWithDetails, query: String): Boolean {
        val normalizedQuery = normalize(query)
        if (normalizedQuery.isEmpty()) return true
        val combined = buildString {
            append(note.note.title)
            append(' ')
            append(note.note.body)
            for (item in note.checklistItems) {
                append(' ')
                append(item.text)
            }
            for (label in note.activeLabels) {
                append(' ')
                append(label.name)
            }
        }
        val normalizedCombined = normalize(combined)
        val tokens = normalizedQuery.split(' ').filter { it.isNotEmpty() }
        return tokens.all { token -> normalizedCombined.contains(token) }
    }
}
