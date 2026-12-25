package com.sahl.notes.domain

data class DetectedLink(
    val displayText: String,
    val url: String,
    val start: Int,
    val end: Int
)

/**
 * Extracts clickable HTTP/HTTPS and www URLs from plain note text.
 */
object LinkExtractor {
    private val urlRegex = Regex(
        pattern = """((?:https?://|www\.)[^\s<>()\[\]{}"']+)""",
        option = RegexOption.IGNORE_CASE
    )

    fun extract(text: String): List<DetectedLink> {
        if (text.isBlank()) return emptyList()
        return urlRegex.findAll(text).mapNotNull { match ->
            var raw = match.value
            while (raw.isNotEmpty() && raw.last() in listOf('.', ',', ';', ':', '!', '?', ')', ']', '،', '؛')) {
                raw = raw.dropLast(1)
            }
            if (raw.length < 4) return@mapNotNull null
            val normalizedUrl = if (raw.startsWith("http://", ignoreCase = true) ||
                raw.startsWith("https://", ignoreCase = true)
            ) {
                raw
            } else {
                "https://$raw"
            }
            DetectedLink(
                displayText = raw,
                url = normalizedUrl,
                start = match.range.first,
                end = match.range.first + raw.length
            )
        }.toList()
    }
}
