package com.sahl.notes.sync

import com.sahl.notes.data.ChecklistItemEntity
import com.sahl.notes.data.LabelEntity
import com.sahl.notes.data.NoteColor
import com.sahl.notes.data.NoteEntity
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.ReminderRepeat
import com.sahl.notes.data.SyncConflictEntity
import com.sahl.notes.domain.ChecklistOrdering
import com.sahl.notes.domain.NoteRevisionHelper
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Pure-JVM per-device folder-sync core mirroring `SahlTasks/FolderSyncEngine.kt`.
 *
 * Each device writes ONLY its own `sahl_notes_<deviceId>.json` snapshot into a shared SAF folder
 * (Syncthing, Nextcloud, Sahl Sync, USB, etc.). To sync, a device reads every peer snapshot in the
 * folder, merges deterministically with LWW, and records a [SyncConflictEntity] whenever both the
 * local device and a remote device modified the same active unlocked note independently after
 * [lastSyncAtMs] with differing content.
 */
object FolderSyncEngine {
    const val APP_ID = "com.sahl.notes"
    const val SCHEMA_VERSION = 1
    const val FILE_PREFIX = "sahl_notes_"
    const val FILE_SUFFIX = ".json"
    private val FILE_RE = Regex("^sahl_notes_([A-Za-z0-9_-]{1,64})\\.json$")

    fun fileNameFor(deviceId: String): String = "$FILE_PREFIX$deviceId$FILE_SUFFIX"

    fun deviceIdFromFileName(name: String): String? = FILE_RE.matchEntire(name)?.groupValues?.get(1)

    data class Snapshot(
        val deviceId: String,
        val exportedAtMs: Long,
        val labels: List<LabelEntity>,
        val notes: List<CloudSyncEngine.LocalNoteBundle>,
        val schemaVersion: Int = SCHEMA_VERSION,
        val appId: String = APP_ID
    )

    data class MergeResult(
        val merged: Snapshot,
        val changedLabels: List<LabelEntity>,
        val changedNotes: List<CloudSyncEngine.LocalNoteBundle>,
        val conflicts: List<SyncConflictEntity>
    ) {
        val changed: Boolean get() = changedLabels.isNotEmpty() || changedNotes.isNotEmpty()
    }

    class InvalidSnapshot(msg: String) : Exception(msg)

    fun toJson(snapshot: Snapshot): String = JSONObject().apply {
        put("appId", snapshot.appId)
        put("schemaVersion", snapshot.schemaVersion)
        put("deviceId", snapshot.deviceId)
        put("exportedAtMs", snapshot.exportedAtMs)
        put("labels", JSONArray().apply {
            snapshot.labels.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id)
                    put("name", l.name)
                    put("updatedAtMs", l.updatedAtMs)
                    put("deleted", l.deleted)
                })
            }
        })
        put("notes", JSONArray().apply {
            snapshot.notes.forEach { b ->
                val n = b.note
                put(JSONObject().apply {
                    put("id", n.id)
                    put("title", if (n.deleted) "" else n.title)
                    put("body", if (n.deleted) "" else n.body)
                    put("type", n.type.name)
                    put("colorKey", n.colorKey)
                    put("isPinned", !n.deleted && n.isPinned)
                    put("isArchived", !n.deleted && n.isArchived)
                    put("isTrashed", n.deleted || n.isTrashed)
                    put("trashedAtMs", if (n.isTrashed && !n.deleted && n.trashedAtMs != null) n.trashedAtMs else JSONObject.NULL)
                    put("createdAtMs", n.createdAtMs)
                    put("updatedAtMs", n.updatedAtMs)
                    put("deleted", n.deleted)
                    put("reminderAtMs", if (!n.deleted && n.reminderAtMs != null) n.reminderAtMs else JSONObject.NULL)
                    put("reminderRepeat", n.reminderRepeat.name)
                    put("isPinnedToShade", !n.deleted && n.isPinnedToShade)
                    put("isLocked", !n.deleted && n.isLocked)
                    put("ocrIndex", if (n.deleted) "" else n.ocrIndex)
                    put("labelIds", JSONArray(if (n.deleted) emptyList<String>() else b.labelIds.distinct().sorted()))
                    put("checklistItems", JSONArray().apply {
                        if (!n.deleted && n.type == NoteType.CHECKLIST) {
                            ChecklistOrdering.reindexGrouped(b.checklistItems).forEach { item ->
                                put(JSONObject().apply {
                                    put("id", item.id)
                                    put("text", item.text)
                                    put("isChecked", item.isChecked)
                                    put("position", item.position)
                                    put("updatedAtMs", item.updatedAtMs)
                                    put("indentLevel", item.indentLevel)
                                })
                            }
                        }
                    })
                })
            }
        })
    }.toString()

    fun parseStrict(raw: String): Snapshot {
        val o = try {
            JSONObject(raw)
        } catch (e: Exception) {
            throw InvalidSnapshot("Not JSON: ${e.message}")
        }
        val appId = o.optString("appId")
        if (appId != APP_ID) throw InvalidSnapshot("Wrong appId: $appId")
        val schema = o.optInt("schemaVersion", -1)
        if (schema !in 1..SCHEMA_VERSION) throw InvalidSnapshot("Unsupported schemaVersion: $schema")

        val deviceId = o.optString("deviceId", "").trim()
        val exportedAtMs = o.optLong("exportedAtMs", 0L)

        val labels = mutableListOf<LabelEntity>()
        val labelsArr = o.optJSONArray("labels") ?: JSONArray()
        for (i in 0 until labelsArr.length()) {
            val j = labelsArr.getJSONObject(i)
            val id = j.optString("id").trim()
            if (id.isEmpty()) continue
            labels.add(
                LabelEntity(
                    id = id,
                    name = j.optString("name", ""),
                    updatedAtMs = j.optLong("updatedAtMs", 0L),
                    deleted = j.optBoolean("deleted", false)
                )
            )
        }

        val notes = mutableListOf<CloudSyncEngine.LocalNoteBundle>()
        val notesArr = o.optJSONArray("notes") ?: JSONArray()
        for (i in 0 until notesArr.length()) {
            val j = notesArr.getJSONObject(i)
            val id = j.optString("id").trim()
            if (id.isEmpty()) continue
            val createdAt = j.optLong("createdAtMs", exportedAtMs)
            val updatedAt = j.optLong("updatedAtMs", createdAt)
            val deleted = j.optBoolean("deleted", false)
            val note = NoteEntity(
                id = id,
                title = if (deleted) "" else j.optString("title", ""),
                body = if (deleted) "" else j.optString("body", ""),
                type = NoteType.fromString(j.optString("type", NoteType.TEXT.name)),
                colorKey = NoteColor.fromKey(j.optString("colorKey", NoteColor.DEFAULT.key)).key,
                isPinned = !deleted && j.optBoolean("isPinned", false),
                isArchived = !deleted && j.optBoolean("isArchived", false),
                isTrashed = deleted || j.optBoolean("isTrashed", false),
                trashedAtMs = if (j.isNull("trashedAtMs")) null else j.optLong("trashedAtMs"),
                createdAtMs = createdAt,
                updatedAtMs = updatedAt,
                deleted = deleted,
                reminderAtMs = if (j.isNull("reminderAtMs")) null else j.optLong("reminderAtMs"),
                reminderRepeat = ReminderRepeat.fromString(j.optString("reminderRepeat", ReminderRepeat.NONE.name)),
                isPinnedToShade = !deleted && j.optBoolean("isPinnedToShade", false),
                isLocked = !deleted && j.optBoolean("isLocked", false),
                ocrIndex = if (deleted) "" else j.optString("ocrIndex", "")
            )
            val labelIds = mutableListOf<String>()
            val lidArr = j.optJSONArray("labelIds") ?: JSONArray()
            for (k in 0 until lidArr.length()) {
                val lid = lidArr.optString(k).trim()
                if (lid.isNotEmpty()) labelIds.add(lid)
            }
            val items = mutableListOf<ChecklistItemEntity>()
            val itemArr = j.optJSONArray("checklistItems") ?: JSONArray()
            for (k in 0 until itemArr.length()) {
                val ij = itemArr.getJSONObject(k)
                val itemId = ij.optString("id").trim().ifEmpty { UUID.randomUUID().toString() }
                items.add(
                    ChecklistItemEntity(
                        id = itemId,
                        noteId = id,
                        text = ij.optString("text", ""),
                        isChecked = ij.optBoolean("isChecked", false),
                        position = ij.optInt("position", k),
                        updatedAtMs = ij.optLong("updatedAtMs", updatedAt),
                        indentLevel = ij.optInt("indentLevel", 0).coerceIn(0, ChecklistOrdering.MAX_INDENT_LEVEL)
                    )
                )
            }
            notes.add(
                CloudSyncEngine.LocalNoteBundle(
                    note = note,
                    checklistItems = if (deleted || note.type != NoteType.CHECKLIST) emptyList() else items,
                    labelIds = if (deleted) emptyList() else labelIds.distinct().sorted()
                )
            )
        }

        return Snapshot(
            deviceId = deviceId,
            exportedAtMs = exportedAtMs,
            labels = labels,
            notes = notes
        )
    }

    fun parseOrNull(raw: String): Snapshot? = runCatching { parseStrict(raw) }.getOrNull()

    fun merge(
        local: Snapshot,
        remotes: List<Snapshot>,
        lastSyncAtMs: Long = 0L,
        nowMs: Long = System.currentTimeMillis()
    ): MergeResult {
        val validRemotes = remotes.filter {
            it.appId == APP_ID && it.schemaVersion in 1..SCHEMA_VERSION && it.deviceId != local.deviceId
        }

        // ---- Merge Labels ----
        val labelWinners = LinkedHashMap<String, Pair<LabelEntity, String>>()
        fun offerLabel(l: LabelEntity, dev: String) {
            val prev = labelWinners[l.id]
            if (prev == null) {
                labelWinners[l.id] = l to dev
            } else {
                val (pl, pdev) = prev
                val takeNew = when {
                    l.updatedAtMs != pl.updatedAtMs -> l.updatedAtMs > pl.updatedAtMs
                    l.deleted != pl.deleted -> l.deleted
                    else -> dev > pdev
                }
                if (takeNew) labelWinners[l.id] = l to dev
            }
        }
        local.labels.forEach { offerLabel(it, local.deviceId) }
        validRemotes.forEach { r -> r.labels.forEach { offerLabel(it, r.deviceId) } }

        val localLabelById = local.labels.associateBy { it.id }
        val mergedLabels = labelWinners.values.map { it.first }.sortedBy { it.id }
        val changedLabels = mergedLabels.filter { localLabelById[it.id] != it }

        // ---- Merge Notes + Detect Divergent Conflicts ----
        val localNoteById = local.notes.associateBy { it.note.id }
        val noteWinners = LinkedHashMap<String, Pair<CloudSyncEngine.LocalNoteBundle, String>>()
        val detectedConflicts = LinkedHashMap<String, SyncConflictEntity>()

        fun contentDiffers(a: CloudSyncEngine.LocalNoteBundle, b: CloudSyncEngine.LocalNoteBundle): Boolean {
            if (a.note.title != b.note.title || a.note.body != b.note.body || a.note.type != b.note.type) return true
            val itemsA = ChecklistOrdering.reindexGrouped(a.checklistItems).map { Triple(it.text, it.isChecked, it.indentLevel) }
            val itemsB = ChecklistOrdering.reindexGrouped(b.checklistItems).map { Triple(it.text, it.isChecked, it.indentLevel) }
            return itemsA != itemsB
        }

        fun offerNote(b: CloudSyncEngine.LocalNoteBundle, dev: String) {
            val prev = noteWinners[b.note.id]
            if (prev == null) {
                noteWinners[b.note.id] = b to dev
            } else {
                val (pb, pdev) = prev
                val localCopy = localNoteById[b.note.id]
                // Detect true divergent edit: both local and remote changed after lastSyncAtMs
                if (localCopy != null &&
                    dev != local.deviceId &&
                    lastSyncAtMs > 0L &&
                    !localCopy.note.deleted &&
                    !b.note.deleted &&
                    !localCopy.note.isLocked &&
                    !b.note.isLocked &&
                    localCopy.note.updatedAtMs > lastSyncAtMs &&
                    b.note.updatedAtMs > lastSyncAtMs &&
                    contentDiffers(localCopy, b)
                ) {
                    detectedConflicts[b.note.id] = SyncConflictEntity(
                        id = "folder_${b.note.id}",
                        noteId = b.note.id,
                        source = "folder",
                        localTitle = localCopy.note.title,
                        localBody = localCopy.note.body,
                        localType = localCopy.note.type,
                        localChecklistJson = NoteRevisionHelper.encodeChecklistItems(localCopy.checklistItems),
                        localUpdatedAtMs = localCopy.note.updatedAtMs,
                        remoteTitle = b.note.title,
                        remoteBody = b.note.body,
                        remoteType = b.note.type,
                        remoteChecklistJson = NoteRevisionHelper.encodeChecklistItems(b.checklistItems),
                        remoteColorKey = b.note.colorKey,
                        remoteUpdatedAtMs = b.note.updatedAtMs,
                        detectedAtMs = nowMs
                    )
                    // Keep local intact until user resolves conflict
                    return
                }
                val takeNew = when {
                    b.note.updatedAtMs != pb.note.updatedAtMs -> b.note.updatedAtMs > pb.note.updatedAtMs
                    b.note.deleted != pb.note.deleted -> b.note.deleted
                    else -> dev > pdev
                }
                if (takeNew) noteWinners[b.note.id] = b to dev
            }
        }

        local.notes.forEach { offerNote(it, local.deviceId) }
        validRemotes.forEach { r -> r.notes.forEach { offerNote(it, r.deviceId) } }

        val mergedNotes = noteWinners.values.map { it.first }.sortedBy { it.note.id }
        val changedNotes = mergedNotes.filter { merged ->
            val loc = localNoteById[merged.note.id] ?: return@filter true
            loc.note != merged.note ||
                loc.labelIds.sorted() != merged.labelIds.sorted() ||
                loc.checklistItems.sortedBy { it.position } != merged.checklistItems.sortedBy { it.position }
        }

        val mergedSnapshot = Snapshot(
            deviceId = local.deviceId,
            exportedAtMs = nowMs,
            labels = mergedLabels,
            notes = mergedNotes
        )
        return MergeResult(
            merged = mergedSnapshot,
            changedLabels = changedLabels,
            changedNotes = changedNotes,
            conflicts = detectedConflicts.values.toList()
        )
    }
}
