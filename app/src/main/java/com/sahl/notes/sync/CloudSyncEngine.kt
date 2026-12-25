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
import java.time.Instant
import java.util.UUID

/**
 * Pure-JVM Firestore sync codec & Last-Write-Wins (`updatedAtMs`) merge engine shared between
 * Android `SahlNotes` and the GitHub Pages Web PWA (`docs/app.js`).
 *
 * Firestore layout:
 * - `users/{uid}/notes/{noteId}`:
 *   `{ id, title, body, type, colorKey, isPinned, isArchived, isTrashed, trashedAtMs, createdAtMs,
 *      updatedAtMs, deleted, reminderAtMs, reminderRepeat, isPinnedToShade, labelIds, checklistItems }`
 * - `users/{uid}/labels/{labelId}`:
 *   `{ id, name, updatedAtMs, deleted }`
 */
object CloudSyncEngine {
    const val COLLECTION_USERS = "users"
    const val COLLECTION_NOTES = "notes"
    const val COLLECTION_LABELS = "labels"

    data class LocalNoteBundle(
        val note: NoteEntity,
        val checklistItems: List<ChecklistItemEntity> = emptyList(),
        val labelIds: List<String> = emptyList()
    )

    data class RemoteChecklistItem(
        val id: String,
        val text: String = "",
        val isChecked: Boolean = false,
        val position: Int = 0,
        val updatedAtMs: Long = 0L,
        val indentLevel: Int = 0
    )

    data class RemoteNote(
        val id: String,
        val title: String = "",
        val body: String = "",
        val type: NoteType = NoteType.TEXT,
        val colorKey: String = NoteColor.DEFAULT.key,
        val isPinned: Boolean = false,
        val isArchived: Boolean = false,
        val isTrashed: Boolean = false,
        val trashedAtMs: Long? = null,
        val createdAtMs: Long = 0L,
        val updatedAtMs: Long = 0L,
        val deleted: Boolean = false,
        val reminderAtMs: Long? = null,
        val reminderRepeat: ReminderRepeat = ReminderRepeat.NONE,
        val isPinnedToShade: Boolean = false,
        val isLocked: Boolean = false,
        val labelIds: List<String> = emptyList(),
        val checklistItems: List<RemoteChecklistItem> = emptyList()
    )

    data class RemoteLabel(
        val id: String,
        val name: String = "",
        val updatedAtMs: Long = 0L,
        val deleted: Boolean = false
    )

    data class NoteSyncMergePlan(
        val labelsToSaveLocally: List<LabelEntity> = emptyList(),
        val notesToSaveLocally: List<LocalNoteBundle> = emptyList(),
        val labelsToPush: List<Pair<String, Map<String, Any?>>> = emptyList(),
        val notesToPush: List<Pair<String, Map<String, Any?>>> = emptyList(),
        val conflicts: List<SyncConflictEntity> = emptyList()
    ) {
        val hasLocalChanges: Boolean
            get() = labelsToSaveLocally.isNotEmpty() || notesToSaveLocally.isNotEmpty()

        val hasRemotePushes: Boolean
            get() = labelsToPush.isNotEmpty() || notesToPush.isNotEmpty()
    }

    // ------------------------------------------------------------------ serialization (Local -> Firestore)

    fun noteToFirestoreMap(bundle: LocalNoteBundle): Map<String, Any?> {
        val note = bundle.note
        val effectiveUpdated = effectiveUpdatedAt(note.updatedAtMs, note.createdAtMs).coerceAtLeast(1L)
        val orderedItems = if (note.deleted || note.type != NoteType.CHECKLIST) {
            emptyList()
        } else {
            ChecklistOrdering.reindexGrouped(bundle.checklistItems).map { item ->
                linkedMapOf<String, Any?>(
                    "id" to item.id,
                    "text" to item.text,
                    "isChecked" to item.isChecked,
                    "position" to item.position,
                    "updatedAtMs" to item.updatedAtMs.coerceAtLeast(effectiveUpdated),
                    "indentLevel" to item.indentLevel
                )
            }
        }
        val cleanLabelIds = if (note.deleted) emptyList() else bundle.labelIds.distinct().sorted()
        return linkedMapOf(
            "id" to note.id,
            "title" to if (note.deleted) "" else note.title,
            "body" to if (note.deleted) "" else note.body,
            "type" to note.type.name,
            "colorKey" to NoteColor.fromKey(note.colorKey).key,
            "isPinned" to (!note.deleted && !note.isArchived && !note.isTrashed && note.isPinned),
            "isArchived" to (!note.deleted && !note.isTrashed && note.isArchived),
            "isTrashed" to (note.deleted || note.isTrashed),
            "trashedAtMs" to if (note.isTrashed && !note.deleted) note.trashedAtMs else null,
            "createdAtMs" to note.createdAtMs.coerceAtLeast(1L),
            "updatedAtMs" to effectiveUpdated,
            "deleted" to note.deleted,
            "reminderAtMs" to if (note.deleted || note.isTrashed || note.isArchived) null else note.reminderAtMs,
            "reminderRepeat" to if (note.deleted || note.isTrashed || note.isArchived || note.reminderAtMs == null) {
                ReminderRepeat.NONE.name
            } else {
                note.reminderRepeat.name
            },
            "isPinnedToShade" to (!note.deleted && !note.isTrashed && !note.isArchived && note.isPinnedToShade),
            "isLocked" to (!note.deleted && note.isLocked),
            "labelIds" to cleanLabelIds,
            "checklistItems" to orderedItems
        )
    }

    fun labelToFirestoreMap(label: LabelEntity): Map<String, Any?> = linkedMapOf(
        "id" to label.id,
        "name" to label.name.trim(),
        "updatedAtMs" to label.updatedAtMs.coerceAtLeast(1L),
        "deleted" to label.deleted
    )

    // ------------------------------------------------------------------ deserialization (Firestore -> Remote)

    fun parseRemoteLabel(docId: String, data: Map<String, Any?>): RemoteLabel? {
        val id = (data["id"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: docId.trim()
        if (id.isEmpty()) return null
        val deleted = (data["deleted"] as? Boolean) ?: false
        val name = (data["name"] as? String)?.trim().orEmpty()
        if (!deleted && name.isEmpty()) return null
        val updatedAtMs = maxOf(
            parseEpochMs(data["updatedAtMs"]),
            parseEpochMs(data["updatedAt"])
        )
        return RemoteLabel(
            id = id,
            name = name,
            updatedAtMs = updatedAtMs,
            deleted = deleted
        )
    }

    fun parseRemoteNote(docId: String, data: Map<String, Any?>): RemoteNote? {
        val id = (data["id"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: docId.trim()
        if (id.isEmpty()) return null
        val deleted = (data["deleted"] as? Boolean) ?: false
        val createdAtMs = maxOf(parseEpochMs(data["createdAtMs"]), parseEpochMs(data["createdAt"]))
        val updatedAtMs = maxOf(
            parseEpochMs(data["updatedAtMs"]),
            parseEpochMs(data["updatedAt"]),
            createdAtMs
        )
        val type = NoteType.fromString(data["type"] as? String)
        val colorKey = NoteColor.fromKey((data["colorKey"] ?: data["color"]) as? String).key
        val isTrashed = deleted || ((data["isTrashed"] as? Boolean) ?: false)
        val isArchived = !deleted && !isTrashed && ((data["isArchived"] as? Boolean) ?: false)
        val isPinned = !deleted && !isTrashed && !isArchived && ((data["isPinned"] as? Boolean) ?: false)
        val trashedAtMs = parseNullableEpochMs(data["trashedAtMs"])
        val reminderAtMs = if (deleted || isTrashed || isArchived) null else parseNullableEpochMs(data["reminderAtMs"])
        val reminderRepeat = if (reminderAtMs == null) {
            ReminderRepeat.NONE
        } else {
            ReminderRepeat.fromString(data["reminderRepeat"] as? String)
        }
        val isPinnedToShade = !deleted && !isTrashed && !isArchived && ((data["isPinnedToShade"] as? Boolean) ?: false)
        val isLocked = !deleted && ((data["isLocked"] as? Boolean) ?: false)

        val labelIds = (data["labelIds"] as? List<*>)
            .orEmpty()
            .mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }
            .distinct()

        val rawItems = (data["checklistItems"] as? List<*>).orEmpty()
        val checklistItems = rawItems.mapIndexedNotNull { idx, item ->
            val map = item as? Map<*, *> ?: return@mapIndexedNotNull null
            val itemId = (map["id"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
                ?: UUID.nameUUIDFromBytes("$id:item:$idx".toByteArray(Charsets.UTF_8)).toString()
            val text = (map["text"] as? String) ?: ""
            val checked = (map["isChecked"] as? Boolean) ?: (map["checked"] as? Boolean) ?: false
            val pos = (map["position"] as? Number)?.toInt() ?: idx
            val itemUpd = maxOf(parseEpochMs(map["updatedAtMs"]), updatedAtMs)
            val indent = ((map["indentLevel"] as? Number)?.toInt() ?: 0).coerceIn(0, ChecklistOrdering.MAX_INDENT_LEVEL)
            RemoteChecklistItem(
                id = itemId,
                text = text,
                isChecked = checked,
                position = pos,
                updatedAtMs = itemUpd,
                indentLevel = indent
            )
        }

        return RemoteNote(
            id = id,
            title = (data["title"] as? String) ?: "",
            body = (data["body"] as? String) ?: "",
            type = type,
            colorKey = colorKey,
            isPinned = isPinned,
            isArchived = isArchived,
            isTrashed = isTrashed,
            trashedAtMs = if (isTrashed && !deleted) (trashedAtMs ?: updatedAtMs) else null,
            createdAtMs = if (createdAtMs > 0L) createdAtMs else updatedAtMs.coerceAtLeast(1L),
            updatedAtMs = updatedAtMs,
            deleted = deleted,
            reminderAtMs = reminderAtMs,
            reminderRepeat = reminderRepeat,
            isPinnedToShade = isPinnedToShade,
            isLocked = isLocked,
            labelIds = if (deleted) emptyList() else labelIds,
            checklistItems = if (deleted) emptyList() else checklistItems
        )
    }

    fun parseEpochMs(raw: Any?): Long = when (raw) {
        null -> 0L
        is Number -> raw.toLong().coerceAtLeast(0L)
        is String -> {
            val s = raw.trim()
            s.toLongOrNull()?.coerceAtLeast(0L)
                ?: runCatching { Instant.parse(s).toEpochMilli().coerceAtLeast(0L) }.getOrDefault(0L)
        }
        else -> 0L
    }

    fun parseNullableEpochMs(raw: Any?): Long? {
        val v = parseEpochMs(raw)
        return if (v > 0L) v else null
    }

    internal fun effectiveUpdatedAt(updatedAtMs: Long, createdAtMs: Long = 0L): Long =
        maxOf(updatedAtMs, createdAtMs)

    // ------------------------------------------------------------------ Last-Write-Wins merge

    private enum class Winner { LOCAL, REMOTE, EQUAL }

    /**
     * Deterministic Last-Write-Wins conflict resolver:
     * 1. Higher `updatedAtMs` always wins.
     * 2. On exact timestamp tie, a tombstone (`deleted = true`) wins so deletions never resurrect.
     */
    private fun resolveLww(
        localUpdatedAtMs: Long,
        localDeleted: Boolean,
        remoteUpdatedAtMs: Long,
        remoteDeleted: Boolean
    ): Winner {
        if (remoteUpdatedAtMs > localUpdatedAtMs) return Winner.REMOTE
        if (localUpdatedAtMs > remoteUpdatedAtMs) return Winner.LOCAL
        if (remoteDeleted && !localDeleted) return Winner.REMOTE
        if (localDeleted && !remoteDeleted) return Winner.LOCAL
        return Winner.EQUAL
    }

    /**
     * Merges local Room state with remote Firestore documents.
     *
     * @param pushAllLocal `true` on initial sign-in / manual full sync (pushes local-only active
     *   items and local-winning conflicts). `false` on incremental snapshot listener batches
     *   (applies remote winners locally without re-pushing untouched local items).
     */
    fun merge(
        localNotes: List<LocalNoteBundle>,
        localLabels: List<LabelEntity>,
        remoteNotes: List<RemoteNote> = emptyList(),
        remoteLabels: List<RemoteLabel> = emptyList(),
        pushAllLocal: Boolean = true,
        lastSyncedAtMs: Long = 0L,
        nowMs: Long = System.currentTimeMillis()
    ): NoteSyncMergePlan {
        // ---- Labels merge ----
        val localLabelById = localLabels.associateBy { it.id }
        val remoteLabelById = remoteLabels.associateBy { it.id }
        val labelsToSave = mutableListOf<LabelEntity>()
        val labelsToPush = mutableListOf<Pair<String, Map<String, Any?>>>()

        val allLabelIds = linkedSetOf<String>().apply {
            addAll(remoteLabelById.keys)
            if (pushAllLocal) addAll(localLabelById.keys)
        }
        for (id in allLabelIds) {
            val local = localLabelById[id]
            val remote = remoteLabelById[id]
            when {
                local != null && remote != null -> {
                    when (resolveLww(local.updatedAtMs, local.deleted, remote.updatedAtMs, remote.deleted)) {
                        Winner.REMOTE -> {
                            val merged = toLocalLabel(remote, local)
                            if (merged != local) labelsToSave.add(merged)
                        }
                        Winner.LOCAL -> {
                            if (pushAllLocal) {
                                labelsToPush.add(local.id to labelToFirestoreMap(local))
                            }
                        }
                        Winner.EQUAL -> Unit
                    }
                }
                local == null && remote != null -> {
                    labelsToSave.add(toLocalLabel(remote, null))
                }
                local != null && remote == null -> {
                    if (pushAllLocal && !local.deleted) {
                        labelsToPush.add(local.id to labelToFirestoreMap(local))
                    }
                }
            }
        }

        // ---- Notes merge ----
        val localNoteById = localNotes.associateBy { it.note.id }
        val remoteNoteById = remoteNotes.associateBy { it.id }
        val notesToSave = mutableListOf<LocalNoteBundle>()
        val notesToPush = mutableListOf<Pair<String, Map<String, Any?>>>()
        val conflicts = mutableListOf<SyncConflictEntity>()

        val allNoteIds = linkedSetOf<String>().apply {
            addAll(remoteNoteById.keys)
            if (pushAllLocal) addAll(localNoteById.keys)
        }
        for (id in allNoteIds) {
            val local = localNoteById[id]
            val remote = remoteNoteById[id]
            when {
                local != null && remote != null -> {
                    val localUpd = effectiveUpdatedAt(local.note.updatedAtMs, local.note.createdAtMs)
                    val mergedRemote = toLocalNoteBundle(remote, local)
                    // Detect true divergent edit when both sides changed after lastSyncedAtMs
                    val isDivergentConflict = lastSyncedAtMs > 0L &&
                        !local.note.deleted &&
                        !remote.deleted &&
                        !local.note.isLocked &&
                        !remote.isLocked &&
                        localUpd > lastSyncedAtMs &&
                        remote.updatedAtMs > lastSyncedAtMs &&
                        contentDiffers(local, mergedRemote)
                    if (isDivergentConflict) {
                        conflicts.add(
                            SyncConflictEntity(
                                id = "cloud_${local.note.id}",
                                noteId = local.note.id,
                                source = "cloud",
                                localTitle = local.note.title,
                                localBody = local.note.body,
                                localType = local.note.type,
                                localChecklistJson = NoteRevisionHelper.encodeChecklistItems(local.checklistItems),
                                localUpdatedAtMs = localUpd,
                                remoteTitle = mergedRemote.note.title,
                                remoteBody = mergedRemote.note.body,
                                remoteType = mergedRemote.note.type,
                                remoteChecklistJson = NoteRevisionHelper.encodeChecklistItems(mergedRemote.checklistItems),
                                remoteColorKey = mergedRemote.note.colorKey,
                                remoteUpdatedAtMs = remote.updatedAtMs,
                                detectedAtMs = nowMs
                            )
                        )
                    } else when (resolveLww(localUpd, local.note.deleted, remote.updatedAtMs, remote.deleted)) {
                        Winner.REMOTE -> {
                            if (!bundlesEquivalent(mergedRemote, local)) {
                                notesToSave.add(mergedRemote)
                            }
                        }
                        Winner.LOCAL -> {
                            if (pushAllLocal) {
                                notesToPush.add(local.note.id to noteToFirestoreMap(local))
                            }
                        }
                        Winner.EQUAL -> Unit
                    }
                }
                local == null && remote != null -> {
                    notesToSave.add(toLocalNoteBundle(remote, null))
                }
                local != null && remote == null -> {
                    if (pushAllLocal && !local.note.deleted) {
                        notesToPush.add(local.note.id to noteToFirestoreMap(local))
                    }
                }
            }
        }

        return NoteSyncMergePlan(
            labelsToSaveLocally = labelsToSave,
            notesToSaveLocally = notesToSave,
            labelsToPush = labelsToPush,
            notesToPush = notesToPush,
            conflicts = conflicts
        )
    }

    private fun contentDiffers(a: LocalNoteBundle, b: LocalNoteBundle): Boolean {
        if (a.note.title != b.note.title || a.note.body != b.note.body || a.note.type != b.note.type) return true
        val itemsA = ChecklistOrdering.reindexGrouped(a.checklistItems).map { Triple(it.text, it.isChecked, it.indentLevel) }
        val itemsB = ChecklistOrdering.reindexGrouped(b.checklistItems).map { Triple(it.text, it.isChecked, it.indentLevel) }
        return itemsA != itemsB
    }

    private fun toLocalLabel(remote: RemoteLabel, existing: LabelEntity?): LabelEntity = LabelEntity(
        id = remote.id,
        name = remote.name.ifBlank { existing?.name.orEmpty() },
        updatedAtMs = remote.updatedAtMs.coerceAtLeast(1L),
        deleted = remote.deleted
    )

    private fun toLocalNoteBundle(remote: RemoteNote, existing: LocalNoteBundle?): LocalNoteBundle {
        val note = NoteEntity(
            id = remote.id,
            title = if (remote.deleted) "" else remote.title,
            body = if (remote.deleted) "" else remote.body,
            type = remote.type,
            colorKey = NoteColor.fromKey(remote.colorKey).key,
            isPinned = !remote.deleted && !remote.isArchived && !remote.isTrashed && remote.isPinned,
            isArchived = !remote.deleted && !remote.isTrashed && remote.isArchived,
            isTrashed = remote.deleted || remote.isTrashed,
            trashedAtMs = if (remote.isTrashed && !remote.deleted) remote.trashedAtMs else null,
            createdAtMs = if (remote.createdAtMs > 0L) {
                remote.createdAtMs
            } else {
                existing?.note?.createdAtMs ?: remote.updatedAtMs.coerceAtLeast(1L)
            },
            updatedAtMs = remote.updatedAtMs.coerceAtLeast(1L),
            deleted = remote.deleted,
            reminderAtMs = if (remote.deleted || remote.isTrashed || remote.isArchived) null else remote.reminderAtMs,
            reminderRepeat = if (remote.deleted || remote.isTrashed || remote.isArchived || remote.reminderAtMs == null) {
                ReminderRepeat.NONE
            } else {
                remote.reminderRepeat
            },
            isPinnedToShade = !remote.deleted && !remote.isTrashed && !remote.isArchived && remote.isPinnedToShade,
            isLocked = !remote.deleted && remote.isLocked
        )
        val items = if (remote.deleted || remote.type != NoteType.CHECKLIST) {
            emptyList()
        } else {
            ChecklistOrdering.reindexGrouped(
                remote.checklistItems.map { item ->
                    ChecklistItemEntity(
                        id = item.id,
                        noteId = remote.id,
                        text = item.text,
                        isChecked = item.isChecked,
                        position = item.position,
                        updatedAtMs = item.updatedAtMs.coerceAtLeast(remote.updatedAtMs),
                        indentLevel = item.indentLevel
                    )
                }
            )
        }
        val labelIds = if (remote.deleted) emptyList() else remote.labelIds.distinct().sorted()
        return LocalNoteBundle(note = note, checklistItems = items, labelIds = labelIds)
    }

    private fun bundlesEquivalent(a: LocalNoteBundle, b: LocalNoteBundle): Boolean {
        if (a.note != b.note) return false
        if (a.labelIds.distinct().sorted() != b.labelIds.distinct().sorted()) return false
        val itemsA = a.checklistItems.sortedBy { it.position }
        val itemsB = b.checklistItems.sortedBy { it.position }
        return itemsA == itemsB
    }
}
