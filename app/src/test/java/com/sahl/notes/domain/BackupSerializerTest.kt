package com.sahl.notes.domain

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sahl.notes.data.ChecklistItemEntity
import com.sahl.notes.data.LabelEntity
import com.sahl.notes.data.NoteColor
import com.sahl.notes.data.NoteEntity
import com.sahl.notes.data.NoteLabelCrossRef
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.SahlNotesDatabase
import com.sahl.notes.data.SahlNotesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class BackupSerializerTest {

    @Test
    fun jsonSerializeDeserializeRoundTripPreservesAllFields() {
        val original = BackupPayload(
            schemaVersion = BackupPayload.SCHEMA_VERSION,
            exportedAtMs = 1_750_000_000_000L,
            notes = listOf(
                NoteEntity(
                    id = "note-1",
                    title = "فوائد علمية",
                    body = "قيّدوا العلم بالكتابة https://example.com",
                    type = NoteType.TEXT,
                    colorKey = NoteColor.GOLD.key,
                    isPinned = true,
                    isArchived = false,
                    isTrashed = false,
                    trashedAtMs = null,
                    createdAtMs = 1000L,
                    updatedAtMs = 2000L,
                    deleted = false
                ),
                NoteEntity(
                    id = "note-2",
                    title = "Shopping List",
                    body = "",
                    type = NoteType.CHECKLIST,
                    colorKey = NoteColor.NAVY.key,
                    isPinned = false,
                    isArchived = true,
                    isTrashed = false,
                    trashedAtMs = null,
                    createdAtMs = 1500L,
                    updatedAtMs = 2500L,
                    deleted = false
                ),
                NoteEntity(
                    id = "note-3",
                    title = "",
                    body = "",
                    type = NoteType.TEXT,
                    colorKey = NoteColor.DEFAULT.key,
                    isTrashed = true,
                    trashedAtMs = 1800L,
                    createdAtMs = 1200L,
                    updatedAtMs = 3000L,
                    deleted = true
                )
            ),
            checklistItems = listOf(
                ChecklistItemEntity(id = "item-1", noteId = "note-2", text = "Dates", isChecked = false, position = 0, updatedAtMs = 2400L),
                ChecklistItemEntity(id = "item-2", noteId = "note-2", text = "Coffee", isChecked = true, position = 1, updatedAtMs = 2500L)
            ),
            labels = listOf(
                LabelEntity(id = "lbl-1", name = "مكتبة", updatedAtMs = 1900L, deleted = false),
                LabelEntity(id = "lbl-2", name = "Errands", updatedAtMs = 2100L, deleted = false)
            ),
            noteLabels = listOf(
                NoteLabelCrossRef(noteId = "note-1", labelId = "lbl-1"),
                NoteLabelCrossRef(noteId = "note-2", labelId = "lbl-2")
            )
        )

        val json = BackupSerializer.toJson(original)
        val restored = BackupSerializer.fromJson(json)

        assertEquals(original, restored)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnsupportedSchemaVersion() {
        BackupSerializer.fromJson("""{"schemaVersion": 99, "notes": []}""")
    }

    @Test
    fun repositoryExportAndImportRoundTripAcrossDatabases() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val sourceDb = Room.inMemoryDatabaseBuilder(context, SahlNotesDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        val targetDb = Room.inMemoryDatabaseBuilder(context, SahlNotesDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()

        try {
            val sourceRepo = SahlNotesRepository(sourceDb)
            val targetRepo = SahlNotesRepository(targetDb)

            val label = sourceRepo.createLabel("قراءة", nowMs = 100L)!!
            val note = sourceRepo.createNote(
                type = NoteType.CHECKLIST,
                initialTitle = "كتب الشهر",
                initialLabelIds = setOf(label.id),
                initialPinned = true,
                nowMs = 200L
            )
            sourceRepo.saveNoteDraft(
                noteId = note.id,
                title = "كتب الشهر",
                body = "",
                type = NoteType.CHECKLIST,
                colorKey = NoteColor.MAROON.key,
                isPinned = true,
                isArchived = false,
                checklistItems = listOf(
                    ChecklistItemEntity(id = "ci-1", noteId = note.id, text = "الرسالة", isChecked = false, position = 0, updatedAtMs = 300L),
                    ChecklistItemEntity(id = "ci-2", noteId = note.id, text = "البداية", isChecked = true, position = 1, updatedAtMs = 350L)
                ),
                nowMs = 400L
            )

            val exported = sourceRepo.exportBackupJson(nowMs = 500L)
            assertEquals(1, exported.noteCount)
            assertEquals(1, exported.labelCount)

            val imported = targetRepo.importBackupJson(exported.json)
            assertEquals(1, imported.importedNotes)
            assertEquals(1, imported.importedLabels)

            val activeInTarget = targetRepo.observeActiveNotes().first()
            assertEquals(1, activeInTarget.size)
            val restored = activeInTarget.first()
            assertEquals("كتب الشهر", restored.note.title)
            assertEquals(NoteColor.MAROON, restored.color)
            assertTrue(restored.note.isPinned)
            assertEquals(listOf("قراءة"), restored.activeLabels.map { it.name })
            assertEquals(listOf("الرسالة", "البداية"), restored.orderedChecklistItems.map { it.text })
            assertFalse(restored.orderedChecklistItems[0].isChecked)
            assertTrue(restored.orderedChecklistItems[1].isChecked)
        } finally {
            sourceDb.close()
            targetDb.close()
        }
    }
}
