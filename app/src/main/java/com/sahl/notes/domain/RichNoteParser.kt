package com.sahl.notes.domain

import com.sahl.notes.data.NoteWithDetails

data class DetectedHashtag(
    val tag: String,
    val displayText: String,
    val start: Int,
    val end: Int
)

data class DetectedWikiLink(
    val targetTitle: String,
    val rawText: String,
    val start: Int,
    val end: Int
)

sealed class MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock()
    data class BulletItem(val text: String) : MarkdownBlock()
    data class NumberedItem(val number: String, val text: String) : MarkdownBlock()
    data class TaskItem(val checked: Boolean, val text: String) : MarkdownBlock()
    data class Quote(val text: String) : MarkdownBlock()
    data class Paragraph(val text: String) : MarkdownBlock()
}

sealed class InlineSpan {
    data class Plain(val text: String) : InlineSpan()
    data class Bold(val text: String) : InlineSpan()
    data class Italic(val text: String) : InlineSpan()
    data class Code(val text: String) : InlineSpan()
    data class Strike(val text: String) : InlineSpan()
    data class Hashtag(val tag: String, val displayText: String) : InlineSpan()
    data class WikiLink(val targetTitle: String) : InlineSpan()
    data class WebLink(val displayText: String, val url: String) : InlineSpan()
}

/**
 * Pure JVM parser for lightweight Markdown rendering, #hashtags (EN & AR),
 * [[Note Title]] wiki-links, automatic Backlinks, and task line extraction.
 */
object RichNoteParser {
    private val hashtagRegex = Regex("""(^|[\s(\[{،؛])#([\p{L}\p{N}_-]{1,40})""")
    private val wikiLinkRegex = Regex("""\[\[([^\[\]\r\n]{1,120})\]\]""")
    private val headingRegex = Regex("""^(#{1,3})\s+(.+)$""")
    private val taskRegex = Regex("""^[-*•]\s+\[([ xX])\]\s+(.+)$""")
    private val bulletRegex = Regex("""^[-*•]\s+(.+)$""")
    private val numberedRegex = Regex("""^(\d+[.)])\s+(.+)$""")
    private val quoteRegex = Regex("""^>\s*(.+)$""")

    // Inline token priority: code, bold, strikethrough, wiki-link, url, hashtag, italic
    private val inlineRegex = Regex(
        pattern = """(`[^`\r\n]+`)|(\*\*[^*\r\n]+?\*\*)|(__[^_\r\n]+?__)|(~~[^~\r\n]+?~~)|(\[\[[^\[\]\r\n]{1,120}\]\])|((?:https?://|www\.)[^\s<>()\[\]{}"']+)|((?:(?<=^)|(?<=[\s(\[{،؛]))#[\p{L}\p{N}_-]{1,40})|(\*[^*\r\n]+?\*)""",
        option = RegexOption.IGNORE_CASE
    )

    fun extractHashtags(text: String): List<DetectedHashtag> {
        if (text.isBlank()) return emptyList()
        return hashtagRegex.findAll(text).mapNotNull { match ->
            val prefixLen = match.groupValues[1].length
            val rawTag = match.groupValues[2].trimEnd('-', '_')
            if (rawTag.isEmpty()) return@mapNotNull null
            val start = match.range.first + prefixLen
            val end = start + 1 + rawTag.length
            DetectedHashtag(
                tag = rawTag,
                displayText = "#$rawTag",
                start = start,
                end = end
            )
        }.toList()
    }

    fun extractUniqueHashtags(text: String): List<String> {
        val seen = LinkedHashMap<String, String>()
        extractHashtags(text).forEach { h ->
            val key = ArabicSearchNormalizer.normalize(h.tag)
            if (key.isNotEmpty() && !seen.containsKey(key)) {
                seen[key] = h.tag
            }
        }
        return seen.values.toList()
    }

    fun extractUniqueHashtags(entry: NoteWithDetails): List<String> {
        if (entry.note.isLocked) {
            return extractUniqueHashtags(entry.note.title)
        }
        val combined = buildString {
            append(entry.note.title)
            append('\n')
            append(entry.note.body)
            entry.checklistItems.forEach {
                append('\n')
                append(it.text)
            }
        }
        return extractUniqueHashtags(combined)
    }

    fun extractWikiLinks(text: String): List<DetectedWikiLink> {
        if (text.isBlank()) return emptyList()
        return wikiLinkRegex.findAll(text).mapNotNull { match ->
            val target = match.groupValues[1].trim()
            if (target.isEmpty()) return@mapNotNull null
            DetectedWikiLink(
                targetTitle = target,
                rawText = match.value,
                start = match.range.first,
                end = match.range.last + 1
            )
        }.toList()
    }

    fun findLinkedNote(
        targetTitle: String,
        candidates: List<NoteWithDetails>,
        excludeNoteId: String? = null
    ): NoteWithDetails? {
        val normalizedTarget = ArabicSearchNormalizer.normalize(targetTitle)
        if (normalizedTarget.isEmpty()) return null
        val pool = candidates.filter {
            !it.note.deleted && !it.note.isTrashed && it.note.id != excludeNoteId && it.note.title.isNotBlank()
        }
        pool.firstOrNull { ArabicSearchNormalizer.normalize(it.note.title) == normalizedTarget }
            ?.let { return it }
        return pool.firstOrNull {
            ArabicSearchNormalizer.normalize(it.note.title).startsWith(normalizedTarget)
        }
    }

    /**
     * Finds all unlocked, non-trashed notes that contain a `[[Wiki Link]]` pointing to [targetTitle].
     */
    fun findBacklinks(
        targetNoteId: String,
        targetTitle: String,
        candidates: List<NoteWithDetails>
    ): List<NoteWithDetails> {
        val normalizedTitle = ArabicSearchNormalizer.normalize(targetTitle)
        if (normalizedTitle.isEmpty()) return emptyList()
        return candidates.filter { candidate ->
            val n = candidate.note
            if (n.id == targetNoteId || n.deleted || n.isTrashed || n.isLocked) return@filter false
            val textToScan = buildString {
                append(n.body)
                candidate.checklistItems.forEach {
                    append('\n')
                    append(it.text)
                }
            }
            extractWikiLinks(textToScan).any { link ->
                ArabicSearchNormalizer.normalize(link.targetTitle) == normalizedTitle
            }
        }.sortedByDescending { it.note.updatedAtMs }
    }

    fun extractUncheckedTaskLines(body: String): List<String> =
        body.lines().mapNotNull { line ->
            val match = taskRegex.matchEntire(line.trim()) ?: return@mapNotNull null
            if (match.groupValues[1].equals("x", ignoreCase = true)) null
            else match.groupValues[2].trim().takeIf { it.isNotEmpty() }
        }

    fun parseBlocks(body: String): List<MarkdownBlock> {
        if (body.isBlank()) return emptyList()
        val blocks = mutableListOf<MarkdownBlock>()
        for (rawLine in body.lines()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) continue
            val heading = headingRegex.matchEntire(trimmed)
            if (heading != null) {
                blocks.add(MarkdownBlock.Heading(level = heading.groupValues[1].length, text = heading.groupValues[2].trim()))
                continue
            }
            val quote = quoteRegex.matchEntire(trimmed)
            if (quote != null) {
                blocks.add(MarkdownBlock.Quote(text = quote.groupValues[1].trim()))
                continue
            }
            val task = taskRegex.matchEntire(trimmed)
            if (task != null) {
                blocks.add(
                    MarkdownBlock.TaskItem(
                        checked = task.groupValues[1].equals("x", ignoreCase = true),
                        text = task.groupValues[2].trim()
                    )
                )
                continue
            }
            val bullet = bulletRegex.matchEntire(trimmed)
            if (bullet != null) {
                blocks.add(MarkdownBlock.BulletItem(text = bullet.groupValues[1].trim()))
                continue
            }
            val numbered = numberedRegex.matchEntire(trimmed)
            if (numbered != null) {
                blocks.add(
                    MarkdownBlock.NumberedItem(
                        number = numbered.groupValues[1],
                        text = numbered.groupValues[2].trim()
                    )
                )
                continue
            }
            blocks.add(MarkdownBlock.Paragraph(text = rawLine.trimEnd()))
        }
        return blocks
    }

    fun parseInline(text: String): List<InlineSpan> {
        if (text.isEmpty()) return emptyList()
        val spans = mutableListOf<InlineSpan>()
        var cursor = 0
        for (match in inlineRegex.findAll(text)) {
            if (match.range.first > cursor) {
                spans.add(InlineSpan.Plain(text.substring(cursor, match.range.first)))
            }
            val token = match.value
            val span = when {
                match.groupValues[1].isNotEmpty() -> InlineSpan.Code(token.removeSurrounding("`"))
                match.groupValues[2].isNotEmpty() -> InlineSpan.Bold(token.removeSurrounding("**"))
                match.groupValues[3].isNotEmpty() -> InlineSpan.Bold(token.removeSurrounding("__"))
                match.groupValues[4].isNotEmpty() -> InlineSpan.Strike(token.removeSurrounding("~~"))
                match.groupValues[5].isNotEmpty() -> InlineSpan.WikiLink(token.removeSurrounding("[[", "]]").trim())
                match.groupValues[6].isNotEmpty() -> {
                    var cleanUrl = token
                    while (cleanUrl.isNotEmpty() && cleanUrl.last() in listOf('.', ',', ';', ':', '!', '?', ')', ']', '،', '؛')) {
                        cleanUrl = cleanUrl.dropLast(1)
                    }
                    val normalized = if (cleanUrl.startsWith("http://", true) || cleanUrl.startsWith("https://", true)) {
                        cleanUrl
                    } else {
                        "https://$cleanUrl"
                    }
                    InlineSpan.WebLink(displayText = cleanUrl, url = normalized)
                }
                match.groupValues[7].isNotEmpty() -> {
                    val cleanTag = token.removePrefix("#").trimEnd('-', '_')
                    InlineSpan.Hashtag(tag = cleanTag, displayText = "#$cleanTag")
                }
                match.groupValues[8].isNotEmpty() -> InlineSpan.Italic(token.removeSurrounding("*"))
                else -> InlineSpan.Plain(token)
            }
            spans.add(span)
            cursor = match.range.last + 1
        }
        if (cursor < text.length) {
            spans.add(InlineSpan.Plain(text.substring(cursor)))
        }
        return spans
    }

    fun stripMarkdownForPreview(text: String): String {
        if (text.isBlank()) return ""
        return text.lines().joinToString("\n") { line ->
            val t = line.trim()
            val noPrefix = t
                .replace(Regex("""^#{1,3}\s+"""), "")
                .replace(Regex("""^>\s*"""), "")
            noPrefix
                .replace(Regex("""\*\*(.+?)\*\*"""), "$1")
                .replace(Regex("""__(.+?)__"""), "$1")
                .replace(Regex("""~~(.+?)~~"""), "$1")
                .replace(Regex("""`([^`]+)`"""), "$1")
                .replace(Regex("""\[\[([^\[\]\r\n]+)\]\]"""), "$1")
        }
    }

    fun hasRichMarkdown(text: String): Boolean =
        text.contains("**") ||
            text.contains("`") ||
            text.contains("[[") ||
            text.lines().any { line ->
                val t = line.trim()
                t.startsWith("# ") || t.startsWith("## ") || t.startsWith("- ") || t.startsWith("* ") || t.startsWith("> ")
            }
}
