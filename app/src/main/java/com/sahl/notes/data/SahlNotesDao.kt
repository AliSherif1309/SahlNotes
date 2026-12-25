package com.sahl.notes.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SahlNotesDao {

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE deleted = 0 AND isTrashed = 0 AND isArchived = 0
        ORDER BY isPinned DESC, updatedAtMs DESC
        """
    )
    fun observeActiveNotes(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE deleted = 0 AND isTrashed = 0 AND isArchived = 1
        ORDER BY updatedAtMs DESC
        """
    )
    fun observeArchivedNotes(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE deleted = 0 AND isTrashed = 1
        ORDER BY COALESCE(trashedAtMs, updatedAtMs) DESC
        """
    )
    fun observeTrashedNotes(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query("SELECT * FROM notes WHERE deleted = 0")
    suspend fun getAllNonDeletedNotesWithDetails(): List<NoteWithDetails>

    @Transaction
    @Query("SELECT * FROM notes WHERE deleted = 0 AND isTrashed = 0 AND reminderAtMs IS NOT NULL")
    suspend fun getNotesWithActiveReminders(): List<NoteWithDetails>

    @Transaction
    @Query("SELECT * FROM notes WHERE deleted = 0 AND isTrashed = 0 AND isPinnedToShade = 1")
    suspend fun getNotesPinnedToShade(): List<NoteWithDetails>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE deleted = 0 AND isTrashed = 0 AND isArchived = 0 AND isPinned = 1
        ORDER BY updatedAtMs DESC
        """
    )
    suspend fun getActivePinnedNotes(): List<NoteWithDetails>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE deleted = 0 AND isTrashed = 0 AND isArchived = 0
        ORDER BY isPinned DESC, updatedAtMs DESC
        """
    )
    suspend fun getActiveNotesSnapshot(): List<NoteWithDetails>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE deleted = 0 AND isTrashed = 0 AND isArchived = 0
        ORDER BY updatedAtMs DESC
        LIMIT 1
        """
    )
    suspend fun getMostRecentActiveNote(): NoteWithDetails?

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :noteId AND deleted = 0 LIMIT 1")
    fun observeNoteById(noteId: String): Flow<NoteWithDetails?>

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :noteId LIMIT 1")
    suspend fun getNoteById(noteId: String): NoteWithDetails?

    @Query("SELECT * FROM notes WHERE id = :noteId LIMIT 1")
    suspend fun getRawNoteById(noteId: String): NoteEntity?

    @Query("SELECT * FROM labels WHERE deleted = 0 ORDER BY LOWER(name) ASC")
    fun observeLabels(): Flow<List<LabelEntity>>

    @Query("SELECT * FROM labels WHERE deleted = 0 ORDER BY LOWER(name) ASC")
    suspend fun getActiveLabels(): List<LabelEntity>

    @Query("SELECT * FROM labels WHERE id = :labelId LIMIT 1")
    suspend fun getLabelById(labelId: String): LabelEntity?

    @Query("SELECT * FROM labels WHERE deleted = 0 AND LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun findActiveLabelByName(name: String): LabelEntity?

    @Upsert
    suspend fun upsertNote(note: NoteEntity)

    @Upsert
    suspend fun upsertNotes(notes: List<NoteEntity>)

    @Upsert
    suspend fun upsertChecklistItems(items: List<ChecklistItemEntity>)

    @Query("DELETE FROM checklist_items WHERE noteId = :noteId")
    suspend fun deleteChecklistItemsForNote(noteId: String)

    @Upsert
    suspend fun upsertAttachment(attachment: NoteAttachmentEntity)

    @Upsert
    suspend fun upsertAttachments(attachments: List<NoteAttachmentEntity>)

    @Query("SELECT * FROM note_attachments WHERE id = :attachmentId LIMIT 1")
    suspend fun getAttachmentById(attachmentId: String): NoteAttachmentEntity?

    @Query("SELECT * FROM note_attachments WHERE noteId = :noteId ORDER BY createdAtMs ASC")
    suspend fun getAttachmentsForNote(noteId: String): List<NoteAttachmentEntity>

    @Query("DELETE FROM note_attachments WHERE id = :attachmentId")
    suspend fun deleteAttachmentById(attachmentId: String)

    @Query("DELETE FROM note_attachments WHERE noteId = :noteId")
    suspend fun deleteAttachmentsForNote(noteId: String)

    @Upsert
    suspend fun upsertLabel(label: LabelEntity)

    @Upsert
    suspend fun upsertLabels(labels: List<LabelEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRef(ref: NoteLabelCrossRef)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRefs(refs: List<NoteLabelCrossRef>)

    @Query("DELETE FROM note_label_cross_ref WHERE noteId = :noteId AND labelId = :labelId")
    suspend fun deleteCrossRef(noteId: String, labelId: String)

    @Query("DELETE FROM note_label_cross_ref WHERE noteId = :noteId")
    suspend fun deleteCrossRefsForNote(noteId: String)

    @Query("DELETE FROM note_label_cross_ref WHERE labelId = :labelId")
    suspend fun deleteCrossRefsForLabel(labelId: String)

    @Query("SELECT * FROM notes WHERE deleted = 0 AND isTrashed = 1")
    suspend fun getNonDeletedTrashedNotes(): List<NoteEntity>

    @Query(
        """
        UPDATE notes
        SET deleted = 1, isPinned = 0, isArchived = 0, isTrashed = 1,
            reminderAtMs = NULL, reminderRepeat = 'NONE', isPinnedToShade = 0,
            isLocked = 0, updatedAtMs = :nowMs
        WHERE id = :noteId
        """
    )
    suspend fun tombstoneNote(noteId: String, nowMs: Long)

    @Query("DELETE FROM notes WHERE id = :noteId")
    suspend fun hardDeleteNote(noteId: String)

    @Query("UPDATE labels SET deleted = 1, updatedAtMs = :nowMs WHERE id = :labelId")
    suspend fun tombstoneLabel(labelId: String, nowMs: Long)

    @Query("SELECT * FROM notes")
    suspend fun getAllNotesRaw(): List<NoteEntity>

    @Query("SELECT * FROM checklist_items ORDER BY noteId ASC, position ASC")
    suspend fun getAllChecklistItemsRaw(): List<ChecklistItemEntity>

    @Query("SELECT * FROM note_attachments ORDER BY noteId ASC, createdAtMs ASC")
    suspend fun getAllAttachmentsRaw(): List<NoteAttachmentEntity>

    @Query("SELECT * FROM labels")
    suspend fun getAllLabelsRaw(): List<LabelEntity>

    @Query("SELECT * FROM note_label_cross_ref")
    suspend fun getAllCrossRefsRaw(): List<NoteLabelCrossRef>

    @Query("SELECT * FROM note_revisions WHERE noteId = :noteId ORDER BY createdAtMs DESC")
    fun observeRevisionsForNote(noteId: String): Flow<List<NoteRevisionEntity>>

    @Query("SELECT * FROM note_revisions WHERE noteId = :noteId ORDER BY createdAtMs DESC")
    suspend fun getRevisionsForNote(noteId: String): List<NoteRevisionEntity>

    @Query("SELECT * FROM note_revisions WHERE id = :revisionId LIMIT 1")
    suspend fun getRevisionById(revisionId: String): NoteRevisionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRevision(revision: NoteRevisionEntity)

    @Query(
        """
        DELETE FROM note_revisions
        WHERE noteId = :noteId
          AND id NOT IN (
              SELECT id FROM note_revisions
              WHERE noteId = :noteId
              ORDER BY createdAtMs DESC
              LIMIT :keepCount
          )
        """
    )
    suspend fun trimRevisionsForNote(noteId: String, keepCount: Int = 10)

    @Query("DELETE FROM note_revisions WHERE noteId = :noteId")
    suspend fun deleteRevisionsForNote(noteId: String)

    @Transaction
    suspend fun replaceChecklistItems(noteId: String, items: List<ChecklistItemEntity>) {
        deleteChecklistItemsForNote(noteId)
        if (items.isNotEmpty()) {
            upsertChecklistItems(items)
        }
    }

    @Transaction
    suspend fun replaceAttachments(noteId: String, attachments: List<NoteAttachmentEntity>) {
        deleteAttachmentsForNote(noteId)
        if (attachments.isNotEmpty()) {
            upsertAttachments(attachments)
        }
    }

    @Transaction
    suspend fun replaceNoteLabels(noteId: String, labelIds: Collection<String>) {
        deleteCrossRefsForNote(noteId)
        if (labelIds.isNotEmpty()) {
            insertCrossRefs(labelIds.distinct().map { NoteLabelCrossRef(noteId = noteId, labelId = it) })
        }
    }
}
