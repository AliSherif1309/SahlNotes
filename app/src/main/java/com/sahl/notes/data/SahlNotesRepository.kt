package com.sahl.notes.data

import androidx.room.withTransaction
import com.sahl.notes.domain.ArabicSearchNormalizer
import com.sahl.notes.domain.BackupPayload
import com.sahl.notes.domain.BackupSerializer
import com.sahl.notes.domain.ChecklistOrdering
import com.sahl.notes.domain.GoogleKeepImporter
import com.sahl.notes.domain.KeepImportSummary
import com.sahl.notes.domain.NoteContentSnapshot
import com.sahl.notes.domain.NoteRevisionHelper
import com.sahl.notes.domain.ParsedKeepNote
import com.sahl.notes.domain.TrashPolicy
import com.sahl.notes.security.VaultCrypto
import com.sahl.notes.sync.CloudSyncEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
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

    private suspend fun reindexNoteFts(noteId: String) {
        val full = dao.getNoteById(noteId)
        if (full == null || full.note.deleted) {
            dao.deleteFtsEntry(noteId)
            return
        }
        val normalized = ArabicSearchNormalizer.buildNormalizedFtsContent(full)
        dao.replaceFtsEntry(noteId, normalized)
    }

    suspend fun ensureFtsIndexPopulated() {
        val count = runCatching { dao.countFtsEntries() }.getOrDefault(0)
        if (count > 0) return
        rebuildFullFtsIndex()
    }

    suspend fun rebuildFullFtsIndex() {
        val all = dao.getAllNonDeletedNotesWithDetails()
        database.withTransaction {
            dao.clearFtsIndex()
            for (entry in all) {
                val normalized = ArabicSearchNormalizer.buildNormalizedFtsContent(entry)
                if (normalized.isNotBlank()) {
                    dao.insertFtsEntry(NoteSearchFtsEntity(noteId = entry.note.id, normalizedText = normalized))
                }
            }
        }
    }

    suspend fun searchNoteIdsFts(query: String): Set<String>? {
        val ftsQuery = ArabicSearchNormalizer.buildFtsMatchQuery(query) ?: return null
        return runCatching {
            dao.searchNoteIdsFts(ftsQuery).toHashSet()
        }.getOrNull()
    }

    fun observeActiveNotes(): Flow<List<NoteWithDetails>> = dao.observeActiveNotes()

    fun observeArchivedNotes(): Flow<List<NoteWithDetails>> = dao.observeArchivedNotes()

    fun observeTrashedNotes(): Flow<List<NoteWithDetails>> = dao.observeTrashedNotes()

    fun observeLabels(): Flow<List<LabelEntity>> = dao.observeLabels()

    fun observeCustomTemplates(): Flow<List<CustomTemplateEntity>> = dao.observeCustomTemplates()

    fun observeSyncConflicts(): Flow<List<SyncConflictEntity>> = dao.observeSyncConflicts()

    /** Transparently decrypts locked note fields in memory for authenticated editor sessions. */
    fun observeNoteById(noteId: String): Flow<NoteWithDetails?> =
        dao.observeNoteById(noteId).map { entry -> entry?.let { VaultCrypto.decryptNoteWithDetails(it) } }

    fun observeRevisions(noteId: String): Flow<List<NoteRevisionEntity>> = dao.observeRevisionsForNote(noteId)

    suspend fun getRevisions(noteId: String): List<NoteRevisionEntity> = dao.getRevisionsForNote(noteId)

    /** Returns decrypted snapshot for UI/editor/notifications when authorized. */
    suspend fun getNoteById(noteId: String): NoteWithDetails? =
        dao.getNoteById(noteId)?.let { VaultCrypto.decryptNoteWithDetails(it) }

    /** Returns raw stored note (locked fields remain AES-GCM encrypted). */
    suspend fun getRawStoredNoteById(noteId: String): NoteWithDetails? = dao.getNoteById(noteId)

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

    suspend fun recordSyncConflicts(conflicts: List<SyncConflictEntity>) {
        if (conflicts.isEmpty()) return
        database.withTransaction {
            conflicts.forEach { dao.upsertSyncConflict(it) }
        }
        notifySurfaceRefresh()
    }

    suspend fun resolveConflictKeepLocal(conflictId: String, nowMs: Long = clock()) {
        val conflict = dao.getSyncConflictById(conflictId) ?: return
        database.withTransaction {
            val existing = dao.getRawNoteById(conflict.noteId)
            if (existing != null && !existing.deleted) {
                dao.upsertNote(existing.copy(updatedAtMs = maxOf(nowMs, conflict.remoteUpdatedAtMs + 1L)))
            }
            dao.deleteSyncConflict(conflictId)
        }
        notifyLocalMutation()
    }

    suspend fun resolveConflictKeepRemote(conflictId: String, nowMs: Long = clock()) {
        val conflict = dao.getSyncConflictById(conflictId) ?: return
        database.withTransaction {
            val existing = dao.getRawNoteById(conflict.noteId)
            if (existing != null && !existing.deleted) {
                val updated = existing.copy(
                    title = conflict.remoteTitle,
                    body = conflict.remoteBody,
                    type = conflict.remoteType,
                    colorKey = NoteColor.fromKey(conflict.remoteColorKey).key,
                    updatedAtMs = maxOf(nowMs, conflict.remoteUpdatedAtMs + 1L)
                )
                dao.upsertNote(VaultCrypto.encryptNoteForStorage(updated))
                if (conflict.remoteType == NoteType.CHECKLIST) {
                    val items = NoteRevisionHelper.decodeChecklistItems(conflict.noteId, conflict.remoteChecklistJson, nowMs)
                    dao.replaceChecklistItems(conflict.noteId, VaultCrypto.encryptChecklistForStorage(updated.isLocked, items))
                } else {
                    dao.deleteChecklistItemsForNote(conflict.noteId)
                }
                reindexNoteFts(conflict.noteId)
            }
            dao.deleteSyncConflict(conflictId)
        }
        notifyLocalMutation()
    }

    suspend fun resolveConflictKeepBoth(conflictId: String, copySuffix: String = " (Conflict Copy)", nowMs: Long = clock()): NoteEntity? {
        val conflict = dao.getSyncConflictById(conflictId) ?: return null
        val copyId = UUID.randomUUID().toString()
        val copyNote = NoteEntity(
            id = copyId,
            title = (conflict.remoteTitle.ifBlank { conflict.localTitle } + copySuffix).trim(),
            body = conflict.remoteBody,
            type = conflict.remoteType,
            colorKey = NoteColor.fromKey(conflict.remoteColorKey).key,
            createdAtMs = nowMs,
            updatedAtMs = nowMs
        )
        database.withTransaction {
            dao.upsertNote(copyNote)
            if (conflict.remoteType == NoteType.CHECKLIST) {
                val items = NoteRevisionHelper.decodeChecklistItems(copyId, conflict.remoteChecklistJson, nowMs)
                dao.replaceChecklistItems(copyId, items)
            }
            val existing = dao.getRawNoteById(conflict.noteId)
            if (existing != null && !existing.deleted) {
                dao.upsertNote(existing.copy(updatedAtMs = maxOf(nowMs, conflict.remoteUpdatedAtMs + 1L)))
            }
            dao.deleteSyncConflict(conflictId)
            reindexNoteFts(copyId)
        }
        notifyLocalMutation()
        return copyNote
    }

    suspend fun applyCloudMergePlan(
        plan: CloudSyncEngine.NoteSyncMergePlan,
        pendingNoteLabelIds: MutableMap<String, List<String>>? = null
    ) {
        if (!plan.hasLocalChanges && plan.conflicts.isEmpty()) return
        val pathsToDelete = mutableListOf<String>()
        database.withTransaction {
            if (plan.conflicts.isNotEmpty()) {
                plan.conflicts.forEach { dao.upsertSyncConflict(it) }
            }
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
                val note = VaultCrypto.encryptNoteForStorage(bundle.note)
                dao.upsertNote(note)
                if (note.deleted) {
                    pathsToDelete.addAll(dao.getAttachmentsForNote(note.id).map { it.localPath })
                    dao.deleteAttachmentsForNote(note.id)
                    dao.deleteChecklistItemsForNote(note.id)
                    dao.deleteCrossRefsForNote(note.id)
                    dao.deleteRevisionsForNote(note.id)
                    dao.deleteFtsEntry(note.id)
                    dao.deleteSyncConflictsForNote(note.id)
                    pendingNoteLabelIds?.remove(note.id)
                } else {
                    if (note.type == NoteType.CHECKLIST) {
                        val normalized = ChecklistOrdering.reindexGrouped(bundle.checklistItems.map { it.copy(noteId = note.id) })
                        dao.replaceChecklistItems(note.id, VaultCrypto.encryptChecklistForStorage(note.isLocked, normalized))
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
                    reindexNoteFts(note.id)
                }
            }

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
                        reindexNoteFts(noteId)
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
            reindexNoteFts(noteId)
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
            val rawExisting = dao.getRawNoteById(noteId) ?: return@withTransaction
            if (rawExisting.deleted) return@withTransaction
            val existing = VaultCrypto.decryptNoteForRead(rawExisting)

            val existingItems = if (existing.type == NoteType.CHECKLIST) {
                VaultCrypto.decryptChecklistForRead(dao.getNoteById(noteId)?.orderedChecklistItems.orEmpty())
            } else {
                emptyList()
            }
            val normalizedIncomingItems = if (type == NoteType.CHECKLIST) {
                ChecklistOrdering.reindexGrouped(checklistItems.map { it.copy(noteId = noteId) })
            } else {
                emptyList()
            }

            // Only store plaintext revisions for unlocked notes; locked notes never expose plaintext in revisions
            if (!existing.isLocked) {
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
            }

            val updatedPlain = existing.copy(
                title = title,
                body = body,
                type = type,
                colorKey = NoteColor.fromKey(colorKey).key,
                isPinned = if (isArchived) false else isPinned,
                isArchived = isArchived,
                updatedAtMs = nowMs
            )
            dao.upsertNote(VaultCrypto.encryptNoteForStorage(updatedPlain))
            if (type == NoteType.CHECKLIST) {
                dao.replaceChecklistItems(
                    noteId,
                    VaultCrypto.encryptChecklistForStorage(updatedPlain.isLocked, normalizedIncomingItems)
                )
            } else {
                dao.deleteChecklistItemsForNote(noteId)
            }
            reindexNoteFts(noteId)
        }
        notifyLocalMutation()
    }

    /** Interactive 1-tap checklist item toggle used from Home cards & Single-Note Home Widget. */
    suspend fun toggleChecklistItem(noteId: String, itemId: String, nowMs: Long = clock()): NoteWithDetails? {
        var updated: NoteWithDetails? = null
        database.withTransaction {
            val full = dao.getNoteById(noteId) ?: return@withTransaction
            if (full.note.deleted || full.note.isTrashed || full.note.isLocked) return@withTransaction
            if (full.note.type != NoteType.CHECKLIST) return@withTransaction
            val toggled = ChecklistOrdering.toggleItem(full.checklistItems, itemId, nowMs)
            dao.replaceChecklistItems(noteId, toggled)
            dao.upsertNote(full.note.copy(updatedAtMs = nowMs))
            reindexNoteFts(noteId)
            updated = dao.getNoteById(noteId)
        }
        if (updated != null) notifyLocalMutation()
        return updated
    }

    /** Appends auto-extracted photo OCR text into the note's hidden searchable OCR index & FTS. */
    suspend fun appendNoteOcrIndex(noteId: String, extractedText: String, nowMs: Long = clock()) {
        val cleaned = extractedText.trim()
        if (cleaned.isEmpty()) return
        database.withTransaction {
            val raw = dao.getRawNoteById(noteId) ?: return@withTransaction
            if (raw.deleted || raw.isTrashed) return@withTransaction
            val plain = VaultCrypto.decryptNoteForRead(raw)
            if (ArabicSearchNormalizer.normalize(plain.ocrIndex).contains(ArabicSearchNormalizer.normalize(cleaned))) {
                return@withTransaction
            }
            val nextOcr = if (plain.ocrIndex.isBlank()) cleaned else "${plain.ocrIndex}\n$cleaned"
            val updated = plain.copy(ocrIndex = nextOcr, updatedAtMs = nowMs)
            dao.upsertNote(VaultCrypto.encryptNoteForStorage(updated))
            reindexNoteFts(noteId)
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
            val rawFull = dao.getNoteById(noteId) ?: return@withTransaction
            val existing = VaultCrypto.decryptNoteWithDetails(rawFull)
            if (existing.note.deleted || existing.note.isTrashed) return@withTransaction
            val revision = dao.getRevisionById(revisionId) ?: return@withTransaction
            if (revision.noteId != noteId) return@withTransaction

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
            if (!existing.note.isLocked && NoteRevisionHelper.shouldCaptureRevision(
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

            val updatedPlain = existing.note.copy(
                title = revision.title,
                body = revision.body,
                type = revision.type,
                updatedAtMs = nowMs
            )
            dao.upsertNote(VaultCrypto.encryptNoteForStorage(updatedPlain))
            if (revision.type == NoteType.CHECKLIST) {
                val restoredItems = NoteRevisionHelper.decodeChecklistItems(
                    noteId = noteId,
                    checklistJson = revision.checklistJson,
                    nowMs = nowMs
                )
                dao.replaceChecklistItems(
                    noteId,
                    VaultCrypto.encryptChecklistForStorage(updatedPlain.isLocked, restoredItems)
                )
            } else {
                dao.deleteChecklistItemsForNote(noteId)
            }
            reindexNoteFts(noteId)
            restored = dao.getNoteById(noteId)?.let { VaultCrypto.decryptNoteWithDetails(it) }
        }
        if (restored != null) {
            notifyLocalMutation()
        }
        return restored
    }

    /**
     * Toggles vault lock and immediately encrypts (on lock) or decrypts (on unlock) the note body,
     * OCR index, and checklist items at rest using Android Keystore AES-256-GCM.
     */
    suspend fun setLocked(noteId: String, locked: Boolean, nowMs: Long = clock()): NoteWithDetails? {
        var result: NoteWithDetails? = null
        database.withTransaction {
            val rawFull = dao.getNoteById(noteId) ?: return@withTransaction
            if (rawFull.note.deleted || rawFull.note.isTrashed) return@withTransaction
            val plainFull = VaultCrypto.decryptNoteWithDetails(rawFull)
            val nextNotePlain = plainFull.note.copy(isLocked = locked, updatedAtMs = nowMs)
            val storedNote = if (locked) VaultCrypto.encryptNoteForStorage(nextNotePlain) else nextNotePlain
            dao.upsertNote(storedNote)
            if (plainFull.note.type == NoteType.CHECKLIST) {
                val storedItems = if (locked) {
                    VaultCrypto.encryptChecklistForStorage(true, plainFull.checklistItems)
                } else {
                    plainFull.checklistItems
                }
                dao.replaceChecklistItems(noteId, storedItems)
            }
            if (locked) {
                // Purge plaintext revisions so locked note history doesn't linger unencrypted
                dao.deleteRevisionsForNote(noteId)
            }
            reindexNoteFts(noteId)
            result = dao.getNoteById(noteId)?.let { VaultCrypto.decryptNoteWithDetails(it) }
        }
        if (result != null) notifyLocalMutation()
        return result
    }

    // ---- Custom User Templates ----

    suspend fun saveNoteAsCustomTemplate(noteId: String, customTitle: String? = null, nowMs: Long = clock()): CustomTemplateEntity? {
        val full = getNoteById(noteId) ?: return null
        if (full.note.deleted || full.note.isLocked) return null
        val title = (customTitle?.trim()?.takeIf { it.isNotEmpty() } ?: full.note.title.trim()).ifEmpty { "Template" }
        val checklistJson = if (full.note.type == NoteType.CHECKLIST) {
            NoteRevisionHelper.encodeChecklistItems(full.orderedChecklistItems.map { it.copy(isChecked = false) })
        } else {
            "[]"
        }
        val entity = CustomTemplateEntity(
            id = UUID.randomUUID().toString(),
            title = title,
            body = full.note.body,
            type = full.note.type,
            colorKey = full.note.colorKey,
            checklistJson = checklistJson,
            createdAtMs = nowMs,
            updatedAtMs = nowMs
        )
        dao.upsertCustomTemplate(entity)
        return entity
    }

    suspend fun createNoteFromCustomTemplate(templateId: String, nowMs: Long = clock()): NoteEntity? {
        val tpl = dao.getCustomTemplateById(templateId) ?: return null
        val items = if (tpl.type == NoteType.CHECKLIST) {
            NoteRevisionHelper.decodeChecklistItems("", tpl.checklistJson, nowMs).map {
                it.copy(id = UUID.randomUUID().toString(), isChecked = false)
            }
        } else {
            emptyList()
        }
        return createNote(
            type = tpl.type,
            initialTitle = tpl.title,
            initialBody = tpl.body,
            initialColor = NoteColor.fromKey(tpl.colorKey),
            initialChecklistItems = items,
            nowMs = nowMs
        )
    }

    suspend fun deleteCustomTemplate(templateId: String) {
        dao.deleteCustomTemplate(templateId)
    }

    // ---- Multi-Select Batch Operations & Merge ----

    suspend fun batchSetPinned(noteIds: Collection<String>, pinned: Boolean, nowMs: Long = clock()) {
        if (noteIds.isEmpty()) return
        database.withTransaction {
            for (id in noteIds) {
                val existing = dao.getRawNoteById(id) ?: continue
                if (existing.deleted || existing.isTrashed) continue
                dao.upsertNote(
                    existing.copy(
                        isPinned = pinned,
                        isArchived = if (pinned) false else existing.isArchived,
                        updatedAtMs = nowMs
                    )
                )
            }
        }
        notifyLocalMutation()
    }

    suspend fun batchSetColor(noteIds: Collection<String>, color: NoteColor, nowMs: Long = clock()) {
        if (noteIds.isEmpty()) return
        database.withTransaction {
            for (id in noteIds) {
                val existing = dao.getRawNoteById(id) ?: continue
                if (existing.deleted || existing.isTrashed) continue
                dao.upsertNote(existing.copy(colorKey = color.key, updatedAtMs = nowMs))
            }
        }
        notifyLocalMutation()
    }

    suspend fun batchAddLabel(noteIds: Collection<String>, labelId: String, nowMs: Long = clock()) {
        if (noteIds.isEmpty()) return
        database.withTransaction {
            for (id in noteIds) {
                val existing = dao.getRawNoteById(id) ?: continue
                if (existing.deleted) continue
                dao.insertCrossRef(NoteLabelCrossRef(noteId = id, labelId = labelId))
                dao.upsertNote(existing.copy(updatedAtMs = nowMs))
                reindexNoteFts(id)
            }
        }
        notifyLocalMutation()
    }

    suspend fun batchSetArchived(noteIds: Collection<String>, archived: Boolean, nowMs: Long = clock()) {
        if (noteIds.isEmpty()) return
        database.withTransaction {
            for (id in noteIds) {
                val existing = dao.getRawNoteById(id) ?: continue
                if (existing.deleted || existing.isTrashed) continue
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
            }
        }
        notifyLocalMutation()
    }

    suspend fun batchMoveToTrash(noteIds: Collection<String>, nowMs: Long = clock()): List<NoteEntity> {
        if (noteIds.isEmpty()) return emptyList()
        val moved = mutableListOf<NoteEntity>()
        database.withTransaction {
            for (id in noteIds) {
                val existing = dao.getRawNoteById(id) ?: continue
                if (existing.deleted || existing.isTrashed) continue
                moved.add(existing)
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
            }
        }
        if (moved.isNotEmpty()) notifyLocalMutation()
        return moved
    }

    /**
     * Merges 2+ unlocked notes into one combined note (preserving titles, bodies, checklists, and
     * labels) and moves the original notes to Trash so the operation is safe and reversible.
     */
    suspend fun mergeNotes(noteIds: List<String>, nowMs: Long = clock()): NoteEntity? {
        if (noteIds.size < 2) return null
        var created: NoteEntity? = null
        database.withTransaction {
            val entries = noteIds.mapNotNull { dao.getNoteById(it) }
                .filter { !it.note.deleted && !it.note.isTrashed && !it.note.isLocked }
            if (entries.size < 2) return@withTransaction

            val allChecklists = entries.all { it.note.type == NoteType.CHECKLIST }
            val mergedTitle = entries.map { it.note.title.trim() }.filter { it.isNotEmpty() }.joinToString(" + ")
            val mergedLabelIds = entries.flatMap { it.activeLabels.map { l -> l.id } }.distinct()
            val mergedColor = entries.first().note.colorKey
            val mergedPinned = entries.any { it.note.isPinned }
            val newId = UUID.randomUUID().toString()

            val mergedNote: NoteEntity
            val mergedItems: List<ChecklistItemEntity>
            if (allChecklists) {
                mergedNote = NoteEntity(
                    id = newId,
                    title = mergedTitle,
                    body = "",
                    type = NoteType.CHECKLIST,
                    colorKey = mergedColor,
                    isPinned = mergedPinned,
                    createdAtMs = nowMs,
                    updatedAtMs = nowMs
                )
                mergedItems = ChecklistOrdering.reindexGrouped(
                    entries.flatMap { it.orderedChecklistItems }.map { item ->
                        item.copy(id = UUID.randomUUID().toString(), noteId = newId, updatedAtMs = nowMs)
                    }
                )
            } else {
                val combinedBody = entries.joinToString("\n\n---\n\n") { entry ->
                    buildString {
                        if (entry.note.title.isNotBlank()) {
                            append("## ").append(entry.note.title.trim()).append('\n')
                        }
                        if (entry.note.type == NoteType.CHECKLIST) {
                            append(ChecklistOrdering.checklistItemsToBody(entry.orderedChecklistItems))
                        } else {
                            append(entry.note.body.trim())
                        }
                    }.trim()
                }
                mergedNote = NoteEntity(
                    id = newId,
                    title = mergedTitle,
                    body = combinedBody,
                    type = NoteType.TEXT,
                    colorKey = mergedColor,
                    isPinned = mergedPinned,
                    createdAtMs = nowMs,
                    updatedAtMs = nowMs
                )
                mergedItems = emptyList()
            }

            dao.upsertNote(mergedNote)
            if (mergedItems.isNotEmpty()) {
                dao.replaceChecklistItems(newId, mergedItems)
            }
            if (mergedLabelIds.isNotEmpty()) {
                dao.replaceNoteLabels(newId, mergedLabelIds)
            }
            reindexNoteFts(newId)

            // Move source notes to Trash
            entries.forEach { src ->
                dao.upsertNote(
                    src.note.copy(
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
            }
            created = mergedNote
        }
        if (created != null) notifyLocalMutation()
        return created
    }

    suspend fun deleteEmptyNoteIfUnused(noteId: String): Boolean {
        val full = dao.getNoteById(noteId) ?: return false
        if (full.isEffectivelyEmpty() && !full.note.isTrashed && !full.note.isArchived) {
            dao.deleteFtsEntry(noteId)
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
            reindexNoteFts(attachment.noteId)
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
                reindexNoteFts(existing.noteId)
            }
        }
        notifyLocalMutation()
    }

    suspend fun updateAttachmentMarkers(
        attachmentId: String,
        markersJson: String,
        nowMs: Long = clock()
    ) {
        database.withTransaction {
            val existing = dao.getAttachmentById(attachmentId) ?: return@withTransaction
            dao.upsertAttachment(existing.copy(markersJson = markersJson, updatedAtMs = nowMs))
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
                reindexNoteFts(existing.noteId)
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
            dao.deleteFtsEntry(noteId)
            dao.deleteSyncConflictsForNote(noteId)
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
                dao.deleteFtsEntry(note.id)
                dao.deleteSyncConflictsForNote(note.id)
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
                    dao.deleteFtsEntry(note.id)
                    dao.deleteSyncConflictsForNote(note.id)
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
        rebuildFullFtsIndex()
        notifyLocalMutation()
        return true
    }

    suspend fun deleteLabel(labelId: String, nowMs: Long = clock()) {
        database.withTransaction {
            dao.deleteCrossRefsForLabel(labelId)
            dao.tombstoneLabel(labelId, nowMs)
        }
        rebuildFullFtsIndex()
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
            reindexNoteFts(noteId)
        }
        notifyLocalMutation()
    }

    suspend fun exportBackupJson(nowMs: Long = clock()): BackupExportResult {
        val notes = dao.getAllNotesRaw()
        val checklistItems = dao.getAllChecklistItemsRaw()
        val attachments = dao.getAllAttachmentsRaw()
        val labels = dao.getAllLabelsRaw()
        val crossRefs = dao.getAllCrossRefsRaw()
        val customTemplates = dao.getCustomTemplates()
        val payload = BackupPayload(
            exportedAtMs = nowMs,
            notes = notes,
            checklistItems = checklistItems,
            labels = labels,
            noteLabels = crossRefs,
            attachments = attachments,
            customTemplates = customTemplates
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
                    val stored = VaultCrypto.encryptNoteForStorage(note)
                    dao.upsertNote(stored)
                    val items = ChecklistOrdering.reindexGrouped(checklistByNote[note.id].orEmpty())
                    dao.replaceChecklistItems(note.id, VaultCrypto.encryptChecklistForStorage(stored.isLocked, items))
                    val noteAttachments = attachmentsByNote[note.id].orEmpty()
                    if (noteAttachments.isNotEmpty()) {
                        dao.replaceAttachments(note.id, noteAttachments)
                    }
                    val validLabelIds = refsByNote[note.id]
                        .orEmpty()
                        .map { it.labelId }
                        .filter { it in acceptedLabelIds }
                    dao.replaceNoteLabels(note.id, validLabelIds)
                    reindexNoteFts(note.id)
                    if (!note.deleted) importedNotes++
                }
            }

            if (payload.customTemplates.isNotEmpty()) {
                dao.upsertCustomTemplates(payload.customTemplates)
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
                reindexNoteFts(noteId)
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

    /**
     * Duplicates an unlocked, active/archived note into a brand-new note copying its content,
     * color, checklist items, and active labels.
     */
    suspend fun duplicateNote(
        noteId: String,
        copySuffix: String,
        nowMs: Long = clock()
    ): NoteEntity? {
        var created: NoteEntity? = null
        database.withTransaction {
            val orig = dao.getNoteById(noteId) ?: return@withTransaction
            if (orig.note.deleted || orig.note.isTrashed || orig.note.isLocked) return@withTransaction

            val newId = UUID.randomUUID().toString()
            val newTitle = if (orig.note.title.isBlank()) {
                copySuffix.trim()
            } else {
                "${orig.note.title.trim()} $copySuffix".trim()
            }
            val copy = NoteEntity(
                id = newId,
                title = newTitle,
                body = orig.note.body,
                type = orig.note.type,
                colorKey = orig.note.colorKey,
                isPinned = false,
                isArchived = false,
                createdAtMs = nowMs,
                updatedAtMs = nowMs
            )
            dao.upsertNote(copy)

            if (orig.note.type == NoteType.CHECKLIST && orig.checklistItems.isNotEmpty()) {
                val copiedItems = orig.orderedChecklistItems.mapIndexed { idx, item ->
                    ChecklistItemEntity(
                        id = UUID.randomUUID().toString(),
                        noteId = newId,
                        text = item.text,
                        isChecked = item.isChecked,
                        position = idx,
                        updatedAtMs = nowMs,
                        indentLevel = item.indentLevel
                    )
                }
                dao.replaceChecklistItems(newId, copiedItems)
            }

            val labelIds = orig.activeLabels.map { it.id }
            if (labelIds.isNotEmpty()) {
                dao.replaceNoteLabels(newId, labelIds)
            }
            reindexNoteFts(newId)
            created = copy
        }
        if (created != null) notifyLocalMutation()
        return created
    }

    /**
     * Finds an unlocked active daily note matching `#daily-yyyy-MM-dd` or the given localized title.
     */
    suspend fun findDailyNoteByTag(isoDateTag: String, fallbackTitle: String? = null): NoteWithDetails? {
        val normalizedTag = isoDateTag.removePrefix("#").trim()
        val normalizedTitle = fallbackTitle?.let { ArabicSearchNormalizer.normalize(it) }?.takeIf { it.isNotEmpty() }
        val active = dao.getActiveNotesSnapshot()
        return active.firstOrNull { entry ->
            if (entry.note.isLocked) return@firstOrNull false
            val matchesTag = normalizedTag.isNotEmpty() && ArabicSearchNormalizer.matchesHashtag(entry, normalizedTag)
            val matchesTitle = normalizedTitle != null &&
                ArabicSearchNormalizer.normalize(entry.note.title) == normalizedTitle
            matchesTag || matchesTitle
        }
    }
}
