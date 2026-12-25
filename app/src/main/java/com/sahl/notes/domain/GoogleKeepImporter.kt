package com.sahl.notes.domain

import com.sahl.notes.data.ChecklistItemEntity
import com.sahl.notes.data.NoteColor
import com.sahl.notes.data.NoteType
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.Locale
import java.util.zip.ZipInputStream

data class ParsedKeepChecklistItem(
    val text: String,
    val isChecked: Boolean
)

data class ParsedKeepNote(
    val title: String,
    val body: String,
    val type: NoteType,
    val checklistItems: List<ParsedKeepChecklistItem>,
    val labels: List<String>,
    val color: NoteColor,
    val isPinned: Boolean,
    val isArchived: Boolean,
    val isTrashed: Boolean,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    /** Deterministic dedup key so re-importing the same Google Takeout skips duplicates cleanly. */
    fun dedupKey(): String {
        val listFingerprint = checklistItems
            .map { it.isChecked to it.text.trim() }
            .sortedWith(compareBy<Pair<Boolean, String>>({ it.first }, { it.second }))
            .joinToString("|") { "${if (it.first) 1 else 0}:${it.second}" }
        return listOf(
            type.name,
            title.trim(),
            body.trim(),
            listFingerprint,
            createdAtMs.toString()
        ).joinToString("\u001F")
    }
}

data class KeepImportSummary(
    val importedNotes: Int,
    val skippedDuplicates: Int,
    val createdLabels: Int
)

/**
 * Parses Google Keep Takeout JSON files and Takeout .zip archives.
 */
object GoogleKeepImporter {

    private const val MAX_JSON_BYTES = 4 * 1024 * 1024

    fun mapKeepColor(rawColor: String?): NoteColor {
        val normalized = rawColor?.trim()?.uppercase(Locale.ROOT).orEmpty()
        return when (normalized) {
            "YELLOW", "ORANGE", "BROWN" -> NoteColor.GOLD
            "RED", "PINK", "CORAL" -> NoteColor.MAROON
            "BLUE", "CERULEAN", "DARK_BLUE" -> NoteColor.NAVY
            "GREEN", "SAGE" -> NoteColor.OLIVE
            "PURPLE", "DUSK", "STORM" -> NoteColor.PLUM
            else -> NoteColor.DEFAULT
        }
    }

    fun parseSingleJson(rawJson: String, fallbackNowMs: Long = System.currentTimeMillis()): ParsedKeepNote? {
        val obj = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null

        // Verify this JSON resembles a Google Keep note rather than an unrelated Takeout metadata file.
        val hasKeepMarkers = obj.has("title") ||
            obj.has("textContent") ||
            obj.has("listContent") ||
            obj.has("userEditedTimestampUsec") ||
            obj.has("createdTimestampUsec")
        if (!hasKeepMarkers) return null

        val title = obj.optString("title", "").trim()
        val textContent = obj.optString("textContent", "").trim()
        val listArray = obj.optJSONArray("listContent")
        val checklistItems = mutableListOf<ParsedKeepChecklistItem>()
        if (listArray != null) {
            for (i in 0 until listArray.length()) {
                val itemObj = listArray.optJSONObject(i) ?: continue
                val itemText = itemObj.optString("text", "").trim()
                if (itemText.isEmpty()) continue
                checklistItems.add(
                    ParsedKeepChecklistItem(
                        text = itemText,
                        isChecked = itemObj.optBoolean("isChecked", false)
                    )
                )
            }
        }

        val type = if (listArray != null && checklistItems.isNotEmpty()) NoteType.CHECKLIST else NoteType.TEXT
        if (title.isEmpty() && textContent.isEmpty() && checklistItems.isEmpty()) return null

        val labels = mutableListOf<String>()
        val labelsArray = obj.optJSONArray("labels")
        if (labelsArray != null) {
            for (i in 0 until labelsArray.length()) {
                val labelObj = labelsArray.optJSONObject(i)
                val name = labelObj?.optString("name", "")?.trim().orEmpty()
                if (name.isNotEmpty()) labels.add(name)
            }
        }

        val createdUsec = obj.optLong("createdTimestampUsec", 0L)
        val editedUsec = obj.optLong("userEditedTimestampUsec", 0L)
        val createdMs = when {
            createdUsec > 0L -> createdUsec / 1000L
            editedUsec > 0L -> editedUsec / 1000L
            else -> fallbackNowMs
        }
        val updatedMs = when {
            editedUsec > 0L -> editedUsec / 1000L
            else -> createdMs
        }

        val isTrashed = obj.optBoolean("isTrashed", false)
        val isArchived = !isTrashed && obj.optBoolean("isArchived", false)
        val isPinned = !isTrashed && !isArchived && obj.optBoolean("isPinned", false)

        return ParsedKeepNote(
            title = title,
            body = if (type == NoteType.TEXT) textContent else "",
            type = type,
            checklistItems = checklistItems,
            labels = labels.distinctBy { it.lowercase(Locale.ROOT) },
            color = mapKeepColor(obj.optString("color", "DEFAULT")),
            isPinned = isPinned,
            isArchived = isArchived,
            isTrashed = isTrashed,
            createdAtMs = createdMs,
            updatedAtMs = updatedMs
        )
    }

    fun parseZipStream(input: InputStream, fallbackNowMs: Long = System.currentTimeMillis()): List<ParsedKeepNote> {
        val results = mutableListOf<ParsedKeepNote>()
        ZipInputStream(input).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                try {
                    val lowerName = entry.name.lowercase(Locale.ROOT)
                    if (!entry.isDirectory && lowerName.endsWith(".json") && !lowerName.contains("__macosx")) {
                        val raw = readEntryText(zis)
                        if (raw != null) {
                            parseSingleJson(raw, fallbackNowMs)?.let { results.add(it) }
                        }
                    }
                } finally {
                    zis.closeEntry()
                }
            }
        }
        return results
    }

    fun parseStreamAuto(
        bytes: ByteArray,
        fallbackNowMs: Long = System.currentTimeMillis()
    ): List<ParsedKeepNote> {
        // ZIP magic header: PK\x03\x04 or PK\x05\x06
        val isZip = bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() &&
            bytes[1] == 0x4B.toByte() &&
            (bytes[2] == 0x03.toByte() || bytes[2] == 0x05.toByte())
        return if (isZip) {
            parseZipStream(bytes.inputStream(), fallbackNowMs)
        } else {
            val raw = String(bytes, Charsets.UTF_8)
            listOfNotNull(parseSingleJson(raw, fallbackNowMs))
        }
    }

    fun dedupKeyForExisting(
        type: NoteType,
        title: String,
        body: String,
        checklistItems: List<ChecklistItemEntity>,
        createdAtMs: Long
    ): String {
        val listFingerprint = checklistItems
            .map { it.isChecked to it.text.trim() }
            .sortedWith(compareBy<Pair<Boolean, String>>({ it.first }, { it.second }))
            .joinToString("|") { "${if (it.first) 1 else 0}:${it.second}" }
        return listOf(
            type.name,
            title.trim(),
            body.trim(),
            listFingerprint,
            createdAtMs.toString()
        ).joinToString("\u001F")
    }

    private fun readEntryText(stream: InputStream): String? {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val read = stream.read(buf)
            if (read < 0) break
            total += read
            if (total > MAX_JSON_BYTES) return null
            out.write(buf, 0, read)
        }
        return out.toString(Charsets.UTF_8.name())
    }
}
