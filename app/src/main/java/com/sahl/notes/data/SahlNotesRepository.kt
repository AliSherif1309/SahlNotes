package com.sahl.notes.data

import androidx.room.withTransaction
import com.sahl.notes.domain.BackupPayload
import com.sahl.notes.domain.BackupSerializer
import com.sahl.notes.domain.ChecklistOrdering
import com.sahl.notes.domain.GoogleKeepImporter
import com.sahl.notes.domain.KeepImportSummary
import com.sahl.notes.domain.NoteContentSnapshot
import com.sahl.notes.domain.NoteRevisionHelper
import com.sahl.notes.domain.ParsedKeepNote
import com.sahl.notes.domain.TrashPolicy
import com.sahl.notes.sync.CloudSyncEngine
import kotlinx.coroutines.flow.Flow
import java.util.Locale
import java.util.UUID
import java.util.concurrent.CopyOnWriteArraySet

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
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val onDeleteMediaPaths: (List<String>) -> Unit = {}
) {
    private val dao: SahlNotesDao = database.dao()
    private val localMutationListeners = CopyOnWriteArraySet<() -> Unit>()
    private val surfaceRefreshListeners = CopyOnWriteArraySet<() -> Unit>()

    fun addLocalMutationListener(listener: () -> Unit) {
        localMutationListeners.add(listener)
    }

    fun removeLocalMutationListener(listener: () -> Unit) {
        localMutationListeners.remove(listener)
    }

    fun addSurfaceRefreshListener(listener: () -> Unit) {
        surfaceRefreshListeners.add(listener)
    }

    fun removeSurfaceRefreshListener(listener: () -> Unit) {
        surfaceRefreshListeners.remove(listener)
    }

    private fun notifyLocalMutation() {
        localMutationListeners.forEach { runCatching { it() } }
        surfaceRefreshListeners.forEach { runCatching { it() } }
    }

    private fun notifySurfaceRefresh() {
        surfaceRefreshListeners.forEach { runCatching { it() } }
    }

    fun observeActiveNotes(): Flow<List<NoteWithDetails>> = dao.observeActiveNotes()

    fun observeArchivedNotes(): Flow<List<NoteWithDetails>> = dao.observeArchivedNotes()

    fun observeTrashedNotes(): Flow<List<NoteWithDetails>> = dao.observeTrashedNotes()

    fun observeLabels(): Flow<List<LabelEntity>> = dao.observeLabels()

    fun observeNoteById(noteId: String): Flow<NoteWithDetails?> = dao.observeNoteById(noteId)

    fun observeRevisions(noteId: String): Flow<List<NoteRevisionEntity>> = dao.observeRevisionsForNote(noteId)

    suspend fun getRevisions(noteId: String): List<NoteRevisionEntity> = dao.getRevisionsForNote(noteId)

    suspend fun getNoteById(noteId: String): NoteWithDetails? = dao.getNoteById(noteId)

    suspend fun getNotesWithActiveReminders(): List<NoteWithDetails> = dao.getNotesWithActiveReminders()

    suspend fun getNotesPinnedToShade(): List<NoteWithDetails> = dao.getNotesPinnedToShade()

    suspend fun getActivePinnedNotes(): List<NoteWithDetails> = dao.getActivePinnedNotes()

    suspend fun getActiveNotesSnapshot(): List<NoteWithDetails> = dao.getActiveNotesSnapshot()

    suspend fun getMostRecentActiveNote(): NoteWithDetails? = dao.getMostRecentActiveNote()

    suspend fun getAllNotesForSync(): List<CloudSyncEngine.LocalNoteBundle> {
        val notes = dao.getAllNotesRaw()
        val itemsByNote = dao.getAllChecklistItemsRaw().groupBy { it.noteId }
        val refsByNote = dao.getAllCrossRefsRaw().groupBy { it.noteId }
        return notes.map { note ->
            CloudSyncEngine.LocalNoteBundle(
                note = note,
                checklistItems = itemsByNote[note.id].orEmpty().sortedBy { it.position },
                labelIds = refsByNote[note.id].orEmpty().map { it.labelId }.distinct().sorted()
            )
        }
    }

    suspend fun getAllLabelsForSync(): List<LabelEntity> = dao.getAllLabelsRaw()

    suspend fun applyCloudMergePlan(
        plan: CloudSyncEngine.NoteSyncMergePlan,
        pendingNoteLabelIds: MutableMap<String, List<String>>? = null
    ) {
        if (!plan.hasLocalChanges) return
        val pathsToDelete = mutableListOf<String>()
        database.withTransaction {
            if (plan.labelsToSaveLocally.isNotEmpty()) {
                dao.upsertLabels(plan.labelsToSaveLocally)
                for (label in plan.labelsToSaveLocally) {
                    if (label.deleted) {
                        dao.deleteCrossRefsForLabel(label.id)
                    }
                }
            }

            val knownLabelIds = dao.getAllLabelsRaw().mapTo(HashSet()) { it.id }

            for (bundle in plan.notesToSaveLocally) {
                val note = bundle.note
                dao.upsertNote(note)
                if (note.deleted) {
                    pathsToDelete.addAll(dao.getAttachmentsForNote(note.id).map { it.localPath })
                    dao.deleteAttachmentsForNote(note.id)
                    dao.deleteChecklistItemsForNote(note.id)
                    dao.deleteCrossRefsForNote(note.id)
                    dao.deleteRevisionsForNote(note.id)
                    pendingNoteLabelIds?.remove(note.id)
                } else {
                    if (note.type == NoteType.CHECKLIST) {
                        dao.replaceChecklistItems(
                            note.id,
                            ChecklistOrdering.reindexGrouped(bundle.checklistItems.map { it.copy(noteId = note.id) })
                        )
                    } else {
                        dao.deleteChecklistItemsForNote(note.id)
                    }
                    val validIds = bundle.labelIds.filter { it in knownLabelIds }
                    dao.replaceNoteLabels(note.id, validIds)
                    if (pendingNoteLabelIds != null) {
                        if (validIds.size < bundle.labelIds.size) {
                            pendingNoteLabelIds[note.id] = bundle.labelIds
                        } else {
                            pendingNoteLabelIds.remove(note.id)
                        }
                    }
                }
            }

            // Reconcile any note labels that arrived before their label docs
            if (plan.labelsToSaveLocally.isNotEmpty() && !pendingNoteLabelIds.isNullOrEmpty()) {
                val resolved = mutableListOf<String>()
                for ((noteId, desiredIds) in pendingNoteLabelIds.entries) {
                    val existingNote = dao.getRawNoteById(noteId)
                    if (existingNote == null || existingNote.deleted) {
                        resolved.add(noteId)
                        continue
                    }
                    val validIds = desiredIds.filter { it in knownLabelIds }
                    if (validIds.isNotEmpty()) {
                        dao.replaceNoteLabels(noteId, validIds)
                    }
                    if (validIds.size == desiredIds.size) {
                        resolved.add(noteId)
                    }
                }
                resolved.forEach { pendingNoteLabelIds.remove(it) }
            }
        }
        if (pathsToDelete.isNotEmpty()) {
            onDeleteMediaPaths(pathsToDelete)
        }
        notifySurfaceRefresh()
    }

    suspend fun createNote(
        type: NoteType,
        initialTitle: String = "",
        initialBody: String = "",
        initialColor: NoteColor = NoteColor.DEFAULT,
        initialLabelIds: Set<String> = emptySet(),
        initialPinned: Boolean = false,
        initialChecklistItems: List<ChecklistItemEntity> = emptyList(),
        initialAttachments: List<NoteAttachmentEntity> = emptyList(),
        nowMs: Long = clock()
    ): NoteEntity {
        val noteId = UUID.randomUUID().toString()
        val note = NoteEntity(
            id = noteId,
            title = initialTitle,
            body = initialBody,
            type = type,
            colorKey = initialColor.key,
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
                dao.replaceNoteLabels(noteId, initialLabelIds)
            }
            if (type == NoteType.CHECKLIST && initialChecklistItems.isNotEmpty()) {
                dao.replaceChecklistItems(
                    noteId,
                    ChecklistOrdering.reindexGrouped(initialChecklistItems.map { it.copy(noteId = noteId) })
                )
            }
            if (initialAttachments.isNotEmpty()) {
                dao.upsertAttachments(initialAttachments.map { it.copy(noteId = noteId) })
            }
        }
        notifyLocalMutation()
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
        nowMs: Long = clock(),
        forceSnapshot: Boolean = false
    ) {
        database.withTransaction {
            val existing = dao.getRawNoteById(noteId) ?: return@withTransaction
            if (existing.deleted) return@withTransaction

            val existingItems = if (existing.type == NoteType.CHECKLIST) {
                dao.getNoteById(noteId)?.orderedChecklistItems.orEmpty()
            } else {
                emptyList()
            }
            val normalizedIncomingItems = if (type == NoteType.CHECKLIST) {
                ChecklistOrdering.reindexGrouped(checklistItems.map { it.copy(noteId = noteId) })
            } else {
                emptyList()
            }

            val prevSnapshot = NoteContentSnapshot(
                title = existing.title,
                body = existing.body,
                type = existing.type,
                checklistJson = if (existing.type == NoteType.CHECKLIST) {
                    NoteRevisionHelper.encodeChecklistItems(existingItems)
                } else {
                    "[]"
                }
            )
            val incomingSnapshot = NoteContentSnapshot(
                title = title,
                body = body,
                type = type,
                checklistJson = if (type == NoteType.CHECKLIST) {
                    NoteRevisionHelper.encodeChecklistItems(normalizedIncomingItems)
                } else {
                    "[]"
                }
            )

            val latestRev = dao.getRevisionsForNote(noteId).firstOrNull()
            if (NoteRevisionHelper.shouldCaptureRevision(
                    previous = prevSnapshot,
                    incoming = incomingSnapshot,
                    latestRevision = latestRev,
                    nowMs = nowMs,
                    force = forceSnapshot
                )
            ) {
                dao.insertRevision(
                    NoteRevisionEntity(
                        id = UUID.randomUUID().toString(),
                        noteId = noteId,
                        title = prevSnapshot.title,
                        body = prevSnapshot.body,
                        type = prevSnapshot.type,
                        checklistJson = prevSnapshot.checklistJson,
                        createdAtMs = nowMs
                    )
                )
                dao.trimRevisionsForNote(noteId, NoteRevisionHelper.MAX_REVISIONS_PER_NOTE)
            }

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
                dao.replaceChecklistItems(noteId, normalizedIncomingItems)
            } else {
                dao.deleteChecklistItemsForNote(noteId)
            }
        }
        notifyLocalMutation()
    }

    suspend fun restoreRevision(
        noteId: String,
        revisionId: String,
        nowMs: Long = clock()
    ): NoteWithDetails? {
        var restored: NoteWithDetails? = null
        database.withTransaction {
            val existing = dao.getNoteById(noteId) ?: return@withTransaction
            if (existing.note.deleted || existing.note.isTrashed) return@withTransaction
            val revision = dao.getRevisionById(revisionId) ?: return@withTransaction
            if (revision.noteId != noteId) return@withTransaction

            // Archive current live version before restoring so even a restore is reversible
            val currentSnapshot = NoteContentSnapshot(
                title = existing.note.title,
                body = existing.note.body,
                type = existing.note.type,
                checklistJson = if (existing.note.type == NoteType.CHECKLIST) {
                    NoteRevisionHelper.encodeChecklistItems(existing.orderedChecklistItems)
                } else {
                    "[]"
                }
            )
            val targetSnapshot = NoteRevisionHelper.fromRevision(revision)
            val latestRev = dao.getRevisionsForNote(noteId).firstOrNull()
            if (NoteRevisionHelper.shouldCaptureRevision(
                    previous = currentSnapshot,
                    incoming = targetSnapshot,
                    latestRevision = latestRev,
                    nowMs = nowMs,
                    force = true
                )
            ) {
                dao.insertRevision(
                    NoteRevisionEntity(
                        id = UUID.randomUUID().toString(),
                        noteId = noteId,
                        title = currentSnapshot.title,
                        body = currentSnapshot.body,
                        type = currentSnapshot.type,
                        checklistJson = currentSnapshot.checklistJson,
                        createdAtMs = nowMs
                    )
                )
                dao.trimRevisionsForNote(noteId, NoteRevisionHelper.MAX_REVISIONS_PER_NOTE)
            }

            dao.upsertNote(
                existing.note.copy(
                    title = revision.title,
                    body = revision.body,
                    type = revision.type,
                    updatedAtMs = nowMs
                )
            )
            if (revision.type == NoteType.CHECKLIST) {
                val restoredItems = NoteRevisionHelper.decodeChecklistItems(
                    noteId = noteId,
                    checklistJson = revision.checklistJson,
                    nowMs = nowMs
                )
                dao.replaceChecklistItems(noteId, restoredItems)
            } else {
                dao.deleteChecklistItemsForNote(noteId)
            }
            restored = dao.getNoteById(noteId)
        }
        if (restored != null) {
            notifyLocalMutation()
        }
        return restored
    }

    suspend fun setLocked(noteId: String, locked: Boolean, nowMs: Long = clock()): NoteWithDetails? {
        val existing = dao.getRawNoteById(noteId) ?: return null
        if (existing.deleted || existing.isTrashed) return null
        dao.upsertNote(existing.copy(isLocked = locked, updatedAtMs = nowMs))
        notifyLocalMutation()
        return dao.getNoteById(noteId)
    }

    suspend fun deleteEmptyNoteIfUnused(noteId: String): Boolean {
        val full = dao.getNoteById(noteId) ?: return false
        if (full.isEffectivelyEmpty() && !full.note.isTrashed && !full.note.isArchived) {
            dao.hardDeleteNote(noteId)
            notifySurfaceRefresh()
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
        notifyLocalMutation()
    }

    suspend fun setColor(noteId: String, color: NoteColor, nowMs: Long = clock()) {
        val existing = dao.getRawNoteById(noteId) ?: return
        if (existing.deleted || existing.isTrashed) return
        dao.upsertNote(existing.copy(colorKey = color.key, updatedAtMs = nowMs))
        notifyLocalMutation()
    }

    suspend fun setReminder(
        noteId: String,
        reminderAtMs: Long?,
        repeat: ReminderRepeat,
        nowMs: Long = clock()
    ): NoteEntity? {
        val existing = dao.getRawNoteById(noteId) ?: return null
        if (existing.deleted || existing.isTrashed) return null
        val updated = existing.copy(
            reminderAtMs = reminderAtMs,
            reminderRepeat = if (reminderAtMs == null) ReminderRepeat.NONE else repeat,
            updatedAtMs = nowMs
        )
        dao.upsertNote(updated)
        notifyLocalMutation()
        return updated
    }

    suspend fun setPinnedToShade(
        noteId: String,
        pinned: Boolean,
        nowMs: Long = clock()
    ): NoteWithDetails? {
        val existing = dao.getRawNoteById(noteId) ?: return null
        if (existing.deleted || existing.isTrashed) return null
        dao.upsertNote(existing.copy(isPinnedToShade = pinned, updatedAtMs = nowMs))
        notifyLocalMutation()
        return dao.getNoteById(noteId)
    }

    suspend fun addAttachment(attachment: NoteAttachmentEntity, nowMs: Long = clock()) {
        database.withTransaction {
            val note = dao.getRawNoteById(attachment.noteId) ?: return@withTransaction
            if (note.deleted || note.isTrashed) return@withTransaction
            dao.upsertAttachment(attachment)
            dao.upsertNote(note.copy(updatedAtMs = nowMs))
        }
        notifyLocalMutation()
    }

    suspend fun updateAttachmentTranscript(
        attachmentId: String,
        transcript: String,
        nowMs: Long = clock()
    ) {
        database.withTransaction {
            val existing = dao.getAttachmentById(attachmentId) ?: return@withTransaction
            dao.upsertAttachment(existing.copy(transcript = transcript.trim(), updatedAtMs = nowMs))
            dao.getRawNoteById(existing.noteId)?.let { note ->
                dao.upsertNote(note.copy(updatedAtMs = nowMs))
            }
        }
        notifyLocalMutation()
    }

    suspend fun deleteAttachment(attachmentId: String, nowMs: Long = clock()): NoteAttachmentEntity? {
        var removed: NoteAttachmentEntity? = null
        database.withTransaction {
            val existing = dao.getAttachmentById(attachmentId) ?: return@withTransaction
            removed = existing
            dao.deleteAttachmentById(attachmentId)
            dao.getRawNoteById(existing.noteId)?.let { note ->
                dao.upsertNote(note.copy(updatedAtMs = nowMs))
            }
        }
        removed?.let {
            onDeleteMediaPaths(listOf(it.localPath))
            notifyLocalMutation()
        }
        return removed
    }

    suspend fun setArchived(noteId: String, archived: Boolean, nowMs: Long = clock()) {
        val existing = dao.getRawNoteById(noteId) ?: return
        if (existing.deleted || existing.isTrashed) return
        dao.upsertNote(
            existing.copy(
                isArchived = archived,
                isPinned = if (archived) false else existing.isPinned,
                reminderAtMs = if (archived) null else existing.reminderAtMs,
                reminderRepeat = if (archived) ReminderRepeat.NONE else existing.reminderRepeat,
                isPinnedToShade = if (archived) false else existing.isPinnedToShade,
                updatedAtMs = nowMs
            )
        )
        notifyLocalMutation()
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
                reminderAtMs = null,
                reminderRepeat = ReminderRepeat.NONE,
                isPinnedToShade = false,
                updatedAtMs = nowMs
            )
        )
        notifyLocalMutation()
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
        notifyLocalMutation()
    }

    suspend fun deleteForever(noteId: String, nowMs: Long = clock()) {
        val paths = mutableListOf<String>()
        database.withTransaction {
            paths.addAll(dao.getAttachmentsForNote(noteId).map { it.localPath })
            dao.deleteAttachmentsForNote(noteId)
            dao.deleteChecklistItemsForNote(noteId)
            dao.deleteCrossRefsForNote(noteId)
            dao.deleteRevisionsForNote(noteId)
            dao.tombstoneNote(noteId, nowMs)
        }
        if (paths.isNotEmpty()) onDeleteMediaPaths(paths)
        notifyLocalMutation()
    }

    suspend fun emptyTrash(nowMs: Long = clock()): Int {
        var count = 0
        val paths = mutableListOf<String>()
        database.withTransaction {
            val trashed = dao.getNonDeletedTrashedNotes()
            for (note in trashed) {
                paths.addAll(dao.getAttachmentsForNote(note.id).map { it.localPath })
                dao.deleteAttachmentsForNote(note.id)
                dao.deleteChecklistItemsForNote(note.id)
                dao.deleteCrossRefsForNote(note.id)
                dao.deleteRevisionsForNote(note.id)
                dao.tombstoneNote(note.id, nowMs)
                count++
            }
        }
        if (paths.isNotEmpty()) onDeleteMediaPaths(paths)
        if (count > 0) notifyLocalMutation()
        return count
    }

    suspend fun purgeExpiredTrash(nowMs: Long = clock()): Int {
        var purged = 0
        val paths = mutableListOf<String>()
        database.withTransaction {
            val trashed = dao.getNonDeletedTrashedNotes()
            for (note in trashed) {
                if (TrashPolicy.isExpired(note, nowMs)) {
                    paths.addAll(dao.getAttachmentsForNote(note.id).map { it.localPath })
                    dao.deleteAttachmentsForNote(note.id)
                    dao.deleteChecklistItemsForNote(note.id)
                    dao.deleteCrossRefsForNote(note.id)
                    dao.deleteRevisionsForNote(note.id)
                    dao.tombstoneNote(note.id, nowMs)
                    purged++
                }
            }
        }
        if (paths.isNotEmpty()) onDeleteMediaPaths(paths)
        if (purged > 0) notifyLocalMutation()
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
        notifyLocalMutation()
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
        notifyLocalMutation()
        return true
    }

    suspend fun deleteLabel(labelId: String, nowMs: Long = clock()) {
        database.withTransaction {
            dao.deleteCrossRefsForLabel(labelId)
            dao.tombstoneLabel(labelId, nowMs)
        }
        notifyLocalMutation()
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
        notifyLocalMutation()
    }

    suspend fun exportBackupJson(nowMs: Long = clock()): BackupExportResult {
        val notes = dao.getAllNotesRaw()
        val checklistItems = dao.getAllChecklistItemsRaw()
        val attachments = dao.getAllAttachmentsRaw()
        val labels = dao.getAllLabelsRaw()
        val crossRefs = dao.getAllCrossRefsRaw()
        val payload = BackupPayload(
            exportedAtMs = nowMs,
            notes = notes,
            checklistItems = checklistItems,
            labels = labels,
            noteLabels = crossRefs,
            attachments = attachments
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
            val attachmentsByNote = payload.attachments.groupBy { it.noteId }
            val refsByNote = payload.noteLabels.groupBy { it.noteId }

            for (note in payload.notes) {
                val current = existingNotes[note.id]
                if (current == null || note.updatedAtMs >= current.updatedAtMs) {
                    dao.upsertNote(note)
                    val items = checklistByNote[note.id].orEmpty()
                    dao.replaceChecklistItems(note.id, ChecklistOrdering.reindexGrouped(items))
                    val noteAttachments = attachmentsByNote[note.id].orEmpty()
                    if (noteAttachments.isNotEmpty()) {
                        dao.replaceAttachments(note.id, noteAttachments)
                    }
                    val validLabelIds = refsByNote[note.id]
                        .orEmpty()
                        .map { it.labelId }
                        .filter { it in acceptedLabelIds }
                    dao.replaceNoteLabels(note.id, validLabelIds)
                    if (!note.deleted) importedNotes++
                }
            }
        }
        if (importedNotes > 0 || importedLabels > 0) {
            notifyLocalMutation()
        }
        return BackupImportResult(
            importedNotes = importedNotes,
            importedLabels = importedLabels
        )
    }

    suspend fun importGoogleKeepNotes(
        parsedNotes: List<ParsedKeepNote>,
        nowMs: Long = clock()
    ): KeepImportSummary {
        var imported = 0
        var skipped = 0
        var createdLabels = 0
        database.withTransaction {
            val existingFingerprints = dao.getAllNonDeletedNotesWithDetails()
                .mapTo(HashSet()) { existing ->
                    GoogleKeepImporter.dedupKeyForExisting(
                        type = existing.note.type,
                        title = existing.note.title,
                        body = existing.note.body,
                        checklistItems = existing.checklistItems,
                        createdAtMs = existing.note.createdAtMs
                    )
                }

            val labelByLowerName = dao.getActiveLabels()
                .associateBy { it.name.trim().lowercase(Locale.ROOT) }
                .toMutableMap()

            for (keepNote in parsedNotes) {
                val fingerprint = keepNote.dedupKey()
                if (!existingFingerprints.add(fingerprint)) {
                    skipped++
                    continue
                }

                val noteId = UUID.randomUUID().toString()
                val entity = NoteEntity(
                    id = noteId,
                    title = keepNote.title,
                    body = keepNote.body,
                    type = keepNote.type,
                    colorKey = keepNote.color.key,
                    isPinned = keepNote.isPinned,
                    isArchived = keepNote.isArchived,
                    isTrashed = keepNote.isTrashed,
                    trashedAtMs = if (keepNote.isTrashed) keepNote.updatedAtMs else null,
                    createdAtMs = keepNote.createdAtMs,
                    updatedAtMs = keepNote.updatedAtMs,
                    deleted = false
                )
                dao.upsertNote(entity)

                if (keepNote.type == NoteType.CHECKLIST && keepNote.checklistItems.isNotEmpty()) {
                    val items = keepNote.checklistItems.mapIndexed { idx, item ->
                        ChecklistItemEntity(
                            id = UUID.randomUUID().toString(),
                            noteId = noteId,
                            text = item.text,
                            isChecked = item.isChecked,
                            position = idx,
                            updatedAtMs = keepNote.updatedAtMs
                        )
                    }
                    dao.replaceChecklistItems(noteId, ChecklistOrdering.reindexGrouped(items))
                }

                val noteLabelIds = mutableListOf<String>()
                for (rawLabel in keepNote.labels) {
                    val key = rawLabel.trim().lowercase(Locale.ROOT)
                    if (key.isEmpty()) continue
                    val label = labelByLowerName[key] ?: LabelEntity(
                        id = UUID.randomUUID().toString(),
                        name = rawLabel.trim(),
                        updatedAtMs = nowMs,
                        deleted = false
                    ).also {
                        dao.upsertLabel(it)
                        labelByLowerName[key] = it
                        createdLabels++
                    }
                    noteLabelIds.add(label.id)
                }
                if (noteLabelIds.isNotEmpty()) {
                    dao.replaceNoteLabels(noteId, noteLabelIds)
                }
                imported++
            }
        }
        if (imported > 0 || createdLabels > 0) {
            notifyLocalMutation()
        }
        return KeepImportSummary(
            importedNotes = imported,
            skippedDuplicates = skipped,
            createdLabels = createdLabels
        )
    }
}
