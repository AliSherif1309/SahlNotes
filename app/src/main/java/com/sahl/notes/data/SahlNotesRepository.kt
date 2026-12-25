package com.sahl.notes.data

import androidx.room.withTransaction
import com.sahl.notes.domain.BackupPayload
import com.sahl.notes.domain.BackupSerializer
import com.sahl.notes.domain.ChecklistOrdering
import com.sahl.notes.domain.TrashPolicy
import kotlinx.coroutines.flow.Flow
import java.util.UUID

data class BackupExportResult(
    val json: String,
    val noteCount: Int,
    val labelCount: Int
)

data class BackupImportResult(
    val importedNotes: Int,
    val importedLabels: Int
)

class SahlNotesRepository(
    private val database: SahlNotesDatabase,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private val dao: SahlNotesDao = database.dao()

    fun observeActiveNotes(): Flow<List<NoteWithDetails>> = dao.observeActiveNotes()

    fun observeArchivedNotes(): Flow<List<NoteWithDetails>> = dao.observeArchivedNotes()

    fun observeTrashedNotes(): Flow<List<NoteWithDetails>> = dao.observeTrashedNotes()

    fun observeLabels(): Flow<List<LabelEntity>> = dao.observeLabels()

    fun observeNoteById(noteId: String): Flow<NoteWithDetails?> = dao.observeNoteById(noteId)

    suspend fun getNoteById(noteId: String): NoteWithDetails? = dao.getNoteById(noteId)

    suspend fun createNote(
        type: NoteType,
        initialTitle: String = "",
        initialBody: String = "",
        initialLabelIds: Set<String> = emptySet(),
        initialPinned: Boolean = false,
        nowMs: Long = clock()
    ): NoteEntity {
        val note = NoteEntity(
            id = UUID.randomUUID().toString(),
            title = initialTitle,
            body = initialBody,
            type = type,
            colorKey = NoteColor.DEFAULT.key,
            isPinned = initialPinned,
            isArchived = false,
            isTrashed = false,
            trashedAtMs = null,
            createdAtMs = nowMs,
            updatedAtMs = nowMs,
            deleted = false
        )
        database.withTransaction {
            dao.upsertNote(note)
            if (initialLabelIds.isNotEmpty()) {
                dao.replaceNoteLabels(note.id, initialLabelIds)
            }
        }
        return note
    }

    suspend fun saveNoteDraft(
        noteId: String,
        title: String,
        body: String,
        type: NoteType,
        colorKey: String,
        isPinned: Boolean,
        isArchived: Boolean,
        checklistItems: List<ChecklistItemEntity>,
        nowMs: Long = clock()
    ) {
        database.withTransaction {
            val existing = dao.getRawNoteById(noteId) ?: return@withTransaction
            if (existing.deleted) return@withTransaction
            val updatedNote = existing.copy(
                title = title,
                body = body,
                type = type,
                colorKey = NoteColor.fromKey(colorKey).key,
                isPinned = if (isArchived) false else isPinned,
                isArchived = isArchived,
                updatedAtMs = nowMs
            )
            dao.upsertNote(updatedNote)
            if (type == NoteType.CHECKLIST) {
                val normalized = ChecklistOrdering.reindexGrouped(
                    checklistItems.map { it.copy(noteId = noteId) }
                )
                dao.replaceChecklistItems(noteId, normalized)
            } else {
                dao.deleteChecklistItemsForNote(noteId)
            }
        }
    }

    suspend fun deleteEmptyNoteIfUnused(noteId: String): Boolean {
        val full = dao.getNoteById(noteId) ?: return false
        if (full.isEffectivelyEmpty() && !full.note.isTrashed && !full.note.isArchived) {
            dao.hardDeleteNote(noteId)
            return true
        }
        return false
    }

    suspend fun togglePin(noteId: String, nowMs: Long = clock()) {
        val existing = dao.getRawNoteById(noteId) ?: return
        if (existing.deleted || existing.isTrashed) return
        val nextPinned = !existing.isPinned
        dao.upsertNote(
            existing.copy(
                isPinned = nextPinned,
                isArchived = if (nextPinned) false else existing.isArchived,
                updatedAtMs = nowMs
            )
        )
    }

    suspend fun setColor(noteId: String, color: NoteColor, nowMs: Long = clock()) {
        val existing = dao.getRawNoteById(noteId) ?: return
        if (existing.deleted || existing.isTrashed) return
        dao.upsertNote(existing.copy(colorKey = color.key, updatedAtMs = nowMs))
    }

    suspend fun setArchived(noteId: String, archived: Boolean, nowMs: Long = clock()) {
        val existing = dao.getRawNoteById(noteId) ?: return
        if (existing.deleted || existing.isTrashed) return
        dao.upsertNote(
            existing.copy(
                isArchived = archived,
                isPinned = if (archived) false else existing.isPinned,
                updatedAtMs = nowMs
            )
        )
    }

    suspend fun moveToTrash(noteId: String, nowMs: Long = clock()): NoteEntity? {
        val existing = dao.getRawNoteById(noteId) ?: return null
        if (existing.deleted) return null
        dao.upsertNote(
            existing.copy(
                isTrashed = true,
                trashedAtMs = nowMs,
                isPinned = false,
                isArchived = false,
                updatedAtMs = nowMs
            )
        )
        return existing
    }

    suspend fun restoreFromTrash(
        noteId: String,
        restorePinned: Boolean = false,
        restoreArchived: Boolean = false,
        nowMs: Long = clock()
    ) {
        val existing = dao.getRawNoteById(noteId) ?: return
        if (existing.deleted) return
        dao.upsertNote(
            existing.copy(
                isTrashed = false,
                trashedAtMs = null,
                isPinned = if (restoreArchived) false else restorePinned,
                isArchived = restoreArchived,
                updatedAtMs = nowMs
            )
        )
    }

    suspend fun deleteForever(noteId: String, nowMs: Long = clock()) {
        database.withTransaction {
            dao.deleteChecklistItemsForNote(noteId)
            dao.deleteCrossRefsForNote(noteId)
            dao.tombstoneNote(noteId, nowMs)
        }
    }

    suspend fun emptyTrash(nowMs: Long = clock()): Int {
        var count = 0
        database.withTransaction {
            val trashed = dao.getNonDeletedTrashedNotes()
            for (note in trashed) {
                dao.deleteChecklistItemsForNote(note.id)
                dao.deleteCrossRefsForNote(note.id)
                dao.tombstoneNote(note.id, nowMs)
                count++
            }
        }
        return count
    }

    suspend fun purgeExpiredTrash(nowMs: Long = clock()): Int {
        var purged = 0
        database.withTransaction {
            val trashed = dao.getNonDeletedTrashedNotes()
            for (note in trashed) {
                if (TrashPolicy.isExpired(note, nowMs)) {
                    dao.deleteChecklistItemsForNote(note.id)
                    dao.deleteCrossRefsForNote(note.id)
                    dao.tombstoneNote(note.id, nowMs)
                    purged++
                }
            }
        }
        return purged
    }

    suspend fun createLabel(rawName: String, nowMs: Long = clock()): LabelEntity? {
        val name = rawName.trim()
        if (name.isEmpty()) return null
        val existing = dao.findActiveLabelByName(name)
        if (existing != null) return existing
        val created = LabelEntity(
            id = UUID.randomUUID().toString(),
            name = name,
            updatedAtMs = nowMs,
            deleted = false
        )
        dao.upsertLabel(created)
        return created
    }

    suspend fun renameLabel(labelId: String, rawName: String, nowMs: Long = clock()): Boolean {
        val name = rawName.trim()
        if (name.isEmpty()) return false
        val existing = dao.getLabelById(labelId) ?: return false
        if (existing.deleted) return false
        val duplicate = dao.findActiveLabelByName(name)
        if (duplicate != null && duplicate.id != labelId) return false
        dao.upsertLabel(existing.copy(name = name, updatedAtMs = nowMs))
        return true
    }

    suspend fun deleteLabel(labelId: String, nowMs: Long = clock()) {
        database.withTransaction {
            dao.deleteCrossRefsForLabel(labelId)
            dao.tombstoneLabel(labelId, nowMs)
        }
    }

    suspend fun setNoteLabelAttached(
        noteId: String,
        labelId: String,
        attached: Boolean,
        nowMs: Long = clock()
    ) {
        database.withTransaction {
            val note = dao.getRawNoteById(noteId) ?: return@withTransaction
            if (note.deleted) return@withTransaction
            if (attached) {
                dao.insertCrossRef(NoteLabelCrossRef(noteId = noteId, labelId = labelId))
            } else {
                dao.deleteCrossRef(noteId = noteId, labelId = labelId)
            }
            dao.upsertNote(note.copy(updatedAtMs = nowMs))
        }
    }

    suspend fun exportBackupJson(nowMs: Long = clock()): BackupExportResult {
        val notes = dao.getAllNotesRaw()
        val checklistItems = dao.getAllChecklistItemsRaw()
        val labels = dao.getAllLabelsRaw()
        val crossRefs = dao.getAllCrossRefsRaw()
        val payload = BackupPayload(
            exportedAtMs = nowMs,
            notes = notes,
            checklistItems = checklistItems,
            labels = labels,
            noteLabels = crossRefs
        )
        return BackupExportResult(
            json = BackupSerializer.toJson(payload),
            noteCount = notes.count { !it.deleted },
            labelCount = labels.count { !it.deleted }
        )
    }

    suspend fun importBackupJson(rawJson: String): BackupImportResult {
        val payload = BackupSerializer.fromJson(rawJson)
        var importedNotes = 0
        var importedLabels = 0
        database.withTransaction {
            val existingLabels = dao.getAllLabelsRaw().associateBy { it.id }
            val acceptedLabelIds = HashSet<String>(existingLabels.keys)
            for (label in payload.labels) {
                val current = existingLabels[label.id]
                if (current == null || label.updatedAtMs >= current.updatedAtMs) {
                    dao.upsertLabel(label)
                    acceptedLabelIds.add(label.id)
                    if (!label.deleted) importedLabels++
                }
            }

            val existingNotes = dao.getAllNotesRaw().associateBy { it.id }
            val checklistByNote = payload.checklistItems.groupBy { it.noteId }
            val refsByNote = payload.noteLabels.groupBy { it.noteId }

            for (note in payload.notes) {
                val current = existingNotes[note.id]
                if (current == null || note.updatedAtMs >= current.updatedAtMs) {
                    dao.upsertNote(note)
                    val items = checklistByNote[note.id].orEmpty()
                    dao.replaceChecklistItems(note.id, ChecklistOrdering.reindexGrouped(items))
                    val validLabelIds = refsByNote[note.id]
                        .orEmpty()
                        .map { it.labelId }
                        .filter { it in acceptedLabelIds }
                    dao.replaceNoteLabels(note.id, validLabelIds)
                    if (!note.deleted) importedNotes++
                }
            }
        }
        return BackupImportResult(
            importedNotes = importedNotes,
            importedLabels = importedLabels
        )
    }
}
