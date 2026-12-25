package com.sahl.notes.domain

import com.sahl.notes.data.AttachmentKind
import com.sahl.notes.data.ChecklistItemEntity
import com.sahl.notes.data.CustomTemplateEntity
import com.sahl.notes.data.LabelEntity
import com.sahl.notes.data.NoteAttachmentEntity
import com.sahl.notes.data.NoteColor
import com.sahl.notes.data.NoteEntity
import com.sahl.notes.data.NoteLabelCrossRef
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.ReminderRepeat
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val schemaVersion: Int = SCHEMA_VERSION,
    val exportedAtMs: Long,
    val notes: List<NoteEntity>,
    val checklistItems: List<ChecklistItemEntity>,
    val labels: List<LabelEntity>,
    val noteLabels: List<NoteLabelCrossRef>,
    val attachments: List<NoteAttachmentEntity> = emptyList(),
    val customTemplates: List<CustomTemplateEntity> = emptyList()
) {
    companion object {
        const val SCHEMA_VERSION = 4
        const val APP_ID = "com.sahl.notes"
    }
}

/**
 * Portable JSON backup serializer/deserializer for SahlNotes (schema v1..v4).
 */
object BackupSerializer {

    fun toJson(payload: BackupPayload): String {
        val root = JSONObject()
        root.put("app", BackupPayload.APP_ID)
        root.put("schemaVersion", payload.schemaVersion)
        root.put("exportedAtMs", payload.exportedAtMs)

        val notesArr = JSONArray()
        payload.notes.forEach { n ->
            notesArr.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("title", n.title)
                    put("body", n.body)
                    put("type", n.type.name)
                    put("colorKey", n.colorKey)
                    put("isPinned", n.isPinned)
                    put("isArchived", n.isArchived)
                    put("isTrashed", n.isTrashed)
                    if (n.trashedAtMs != null) put("trashedAtMs", n.trashedAtMs) else put("trashedAtMs", JSONObject.NULL)
                    put("createdAtMs", n.createdAtMs)
                    put("updatedAtMs", n.updatedAtMs)
                    put("deleted", n.deleted)
                    if (n.reminderAtMs != null) put("reminderAtMs", n.reminderAtMs) else put("reminderAtMs", JSONObject.NULL)
                    put("reminderRepeat", n.reminderRepeat.name)
                    put("isPinnedToShade", n.isPinnedToShade)
                    put("isLocked", n.isLocked)
                    if (n.ocrIndex.isNotEmpty()) put("ocrIndex", n.ocrIndex)
                }
            )
        }
        root.put("notes", notesArr)

        val checklistArr = JSONArray()
        payload.checklistItems.forEach { item ->
            checklistArr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("noteId", item.noteId)
                    put("text", item.text)
                    put("isChecked", item.isChecked)
                    put("position", item.position)
                    put("updatedAtMs", item.updatedAtMs)
                    if (item.indentLevel > 0) put("indentLevel", item.indentLevel)
                }
            )
        }
        root.put("checklistItems", checklistArr)

        val attachmentsArr = JSONArray()
        payload.attachments.forEach { a ->
            attachmentsArr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("noteId", a.noteId)
                    put("kind", a.kind.name)
                    put("localPath", a.localPath)
                    put("mimeType", a.mimeType)
                    put("durationMs", a.durationMs)
                    put("transcript", a.transcript)
                    put("createdAtMs", a.createdAtMs)
                    put("updatedAtMs", a.updatedAtMs)
                    if (a.markersJson != "[]") put("markersJson", a.markersJson)
                }
            )
        }
        root.put("attachments", attachmentsArr)

        val labelsArr = JSONArray()
        payload.labels.forEach { l ->
            labelsArr.put(
                JSONObject().apply {
                    put("id", l.id)
                    put("name", l.name)
                    put("updatedAtMs", l.updatedAtMs)
                    put("deleted", l.deleted)
                }
            )
        }
        root.put("labels", labelsArr)

        val refsArr = JSONArray()
        payload.noteLabels.forEach { ref ->
            refsArr.put(
                JSONObject().apply {
                    put("noteId", ref.noteId)
                    put("labelId", ref.labelId)
                }
            )
        }
        root.put("noteLabels", refsArr)

        val templatesArr = JSONArray()
        payload.customTemplates.forEach { t ->
            templatesArr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("body", t.body)
                    put("type", t.type.name)
                    put("colorKey", t.colorKey)
                    put("checklistJson", t.checklistJson)
                    put("createdAtMs", t.createdAtMs)
                    put("updatedAtMs", t.updatedAtMs)
                }
            )
        }
        root.put("customTemplates", templatesArr)

        return root.toString(2)
    }

    fun fromJson(raw: String): BackupPayload {
        val root = JSONObject(raw)
        val schemaVersion = root.optInt("schemaVersion", 0)
        require(schemaVersion in 1..BackupPayload.SCHEMA_VERSION) {
            "Unsupported backup schema version: $schemaVersion"
        }
        val exportedAtMs = root.optLong("exportedAtMs", System.currentTimeMillis())

        val notes = mutableListOf<NoteEntity>()
        val notesArr = root.optJSONArray("notes") ?: JSONArray()
        for (i in 0 until notesArr.length()) {
            val o = notesArr.getJSONObject(i)
            val id = o.optString("id").trim()
            if (id.isEmpty()) continue
            val createdAt = o.optLong("createdAtMs", exportedAtMs)
            val updatedAt = o.optLong("updatedAtMs", createdAt)
            val trashedAt = if (o.isNull("trashedAtMs")) null else o.optLong("trashedAtMs")
            val reminderAt = if (o.isNull("reminderAtMs") || !o.has("reminderAtMs")) null else o.optLong("reminderAtMs")
            notes.add(
                NoteEntity(
                    id = id,
                    title = o.optString("title", ""),
                    body = o.optString("body", ""),
                    type = NoteType.fromString(o.optString("type", NoteType.TEXT.name)),
                    colorKey = NoteColor.fromKey(o.optString("colorKey", NoteColor.DEFAULT.key)).key,
                    isPinned = o.optBoolean("isPinned", false),
                    isArchived = o.optBoolean("isArchived", false),
                    isTrashed = o.optBoolean("isTrashed", false),
                    trashedAtMs = trashedAt,
                    createdAtMs = createdAt,
                    updatedAtMs = updatedAt,
                    deleted = o.optBoolean("deleted", false),
                    reminderAtMs = reminderAt,
                    reminderRepeat = ReminderRepeat.fromString(o.optString("reminderRepeat", ReminderRepeat.NONE.name)),
                    isPinnedToShade = o.optBoolean("isPinnedToShade", false),
                    isLocked = o.optBoolean("isLocked", false),
                    ocrIndex = o.optString("ocrIndex", "")
                )
            )
        }

        val noteIds = notes.mapTo(HashSet()) { it.id }

        val checklistItems = mutableListOf<ChecklistItemEntity>()
        val checklistArr = root.optJSONArray("checklistItems") ?: JSONArray()
        for (i in 0 until checklistArr.length()) {
            val o = checklistArr.getJSONObject(i)
            val id = o.optString("id").trim()
            val noteId = o.optString("noteId").trim()
            if (id.isEmpty() || noteId !in noteIds) continue
            checklistItems.add(
                ChecklistItemEntity(
                    id = id,
                    noteId = noteId,
                    text = o.optString("text", ""),
                    isChecked = o.optBoolean("isChecked", false),
                    position = o.optInt("position", i),
                    updatedAtMs = o.optLong("updatedAtMs", exportedAtMs),
                    indentLevel = o.optInt("indentLevel", 0).coerceIn(0, ChecklistOrdering.MAX_INDENT_LEVEL)
                )
            )
        }

        val attachments = mutableListOf<NoteAttachmentEntity>()
        val attachmentsArr = root.optJSONArray("attachments") ?: JSONArray()
        for (i in 0 until attachmentsArr.length()) {
            val o = attachmentsArr.getJSONObject(i)
            val id = o.optString("id").trim()
            val noteId = o.optString("noteId").trim()
            val localPath = o.optString("localPath").trim()
            if (id.isEmpty() || noteId !in noteIds || localPath.isEmpty()) continue
            attachments.add(
                NoteAttachmentEntity(
                    id = id,
                    noteId = noteId,
                    kind = AttachmentKind.fromString(o.optString("kind", AttachmentKind.IMAGE.name)),
                    localPath = localPath,
                    mimeType = o.optString("mimeType", "application/octet-stream"),
                    durationMs = o.optLong("durationMs", 0L),
                    transcript = o.optString("transcript", ""),
                    createdAtMs = o.optLong("createdAtMs", exportedAtMs),
                    updatedAtMs = o.optLong("updatedAtMs", exportedAtMs),
                    markersJson = o.optString("markersJson", "[]")
                )
            )
        }

        val labels = mutableListOf<LabelEntity>()
        val labelsArr = root.optJSONArray("labels") ?: JSONArray()
        for (i in 0 until labelsArr.length()) {
            val o = labelsArr.getJSONObject(i)
            val id = o.optString("id").trim()
            val name = o.optString("name", "").trim()
            if (id.isEmpty() || name.isEmpty()) continue
            labels.add(
                LabelEntity(
                    id = id,
                    name = name,
                    updatedAtMs = o.optLong("updatedAtMs", exportedAtMs),
                    deleted = o.optBoolean("deleted", false)
                )
            )
        }

        val labelIds = labels.mapTo(HashSet()) { it.id }

        val noteLabels = mutableListOf<NoteLabelCrossRef>()
        val refsArr = root.optJSONArray("noteLabels") ?: JSONArray()
        for (i in 0 until refsArr.length()) {
            val o = refsArr.getJSONObject(i)
            val noteId = o.optString("noteId").trim()
            val labelId = o.optString("labelId").trim()
            if (noteId in noteIds && labelId in labelIds) {
                noteLabels.add(NoteLabelCrossRef(noteId = noteId, labelId = labelId))
            }
        }

        val customTemplates = mutableListOf<CustomTemplateEntity>()
        val templatesArr = root.optJSONArray("customTemplates") ?: JSONArray()
        for (i in 0 until templatesArr.length()) {
            val o = templatesArr.getJSONObject(i)
            val id = o.optString("id").trim()
            val title = o.optString("title", "").trim()
            if (id.isEmpty() || title.isEmpty()) continue
            customTemplates.add(
                CustomTemplateEntity(
                    id = id,
                    title = title,
                    body = o.optString("body", ""),
                    type = NoteType.fromString(o.optString("type", NoteType.TEXT.name)),
                    colorKey = NoteColor.fromKey(o.optString("colorKey", NoteColor.DEFAULT.key)).key,
                    checklistJson = o.optString("checklistJson", "[]"),
                    createdAtMs = o.optLong("createdAtMs", exportedAtMs),
                    updatedAtMs = o.optLong("updatedAtMs", exportedAtMs)
                )
            )
        }

        return BackupPayload(
            schemaVersion = schemaVersion,
            exportedAtMs = exportedAtMs,
            notes = notes,
            checklistItems = checklistItems,
            labels = labels,
            noteLabels = noteLabels.distinct(),
            attachments = attachments,
            customTemplates = customTemplates
        )
    }
}
