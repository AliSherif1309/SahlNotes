package com.sahl.notes.data

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.Room
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.sahl.notes.domain.NoteRevisionHelper
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class RoomMigrationAndRevisionTest {

    private lateinit var context: Context
    private lateinit var db: SahlNotesDatabase
    private lateinit var repo: SahlNotesRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, SahlNotesDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        repo = SahlNotesRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun migration2To3PreservesExistingNotesAddsIsLockedAndCreatesRevisionsTable() = runTest {
        val dbName = "migration_2_3_test.db"
        context.deleteDatabase(dbName)
        val dbFile: File = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // Create a real v2 SQLite database with exact v2 schema and seed a note
        val v2Helper = object : SQLiteOpenHelper(context, dbName, null, 2) {
            override fun onCreate(sqldb: SQLiteDatabase) {
                sqldb.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `notes` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `colorKey` TEXT NOT NULL,
                        `isPinned` INTEGER NOT NULL,
                        `isArchived` INTEGER NOT NULL,
                        `isTrashed` INTEGER NOT NULL,
                        `trashedAtMs` INTEGER,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        `deleted` INTEGER NOT NULL,
                        `reminderAtMs` INTEGER,
                        `reminderRepeat` TEXT NOT NULL,
                        `isPinnedToShade` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                sqldb.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `checklist_items` (
                        `id` TEXT NOT NULL,
                        `noteId` TEXT NOT NULL,
                        `text` TEXT NOT NULL,
                        `isChecked` INTEGER NOT NULL,
                        `position` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`noteId`) REFERENCES `notes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                sqldb.execSQL("CREATE INDEX IF NOT EXISTS `index_checklist_items_noteId` ON `checklist_items` (`noteId`)")
                sqldb.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `note_attachments` (
                        `id` TEXT NOT NULL,
                        `noteId` TEXT NOT NULL,
                        `kind` TEXT NOT NULL,
                        `localPath` TEXT NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `transcript` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`noteId`) REFERENCES `notes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                sqldb.execSQL("CREATE INDEX IF NOT EXISTS `index_note_attachments_noteId` ON `note_attachments` (`noteId`)")
                sqldb.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `labels` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        `deleted` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                sqldb.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `note_label_cross_ref` (
                        `noteId` TEXT NOT NULL,
                        `labelId` TEXT NOT NULL,
                        PRIMARY KEY(`noteId`, `labelId`),
                        FOREIGN KEY(`noteId`) REFERENCES `notes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`labelId`) REFERENCES `labels`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                sqldb.execSQL("CREATE INDEX IF NOT EXISTS `index_note_label_cross_ref_labelId` ON `note_label_cross_ref` (`labelId`)")
                sqldb.execSQL(
                    """
                    INSERT INTO `notes` (
                        id, title, body, type, colorKey, isPinned, isArchived, isTrashed,
                        trashedAtMs, createdAtMs, updatedAtMs, deleted, reminderAtMs, reminderRepeat, isPinnedToShade
                    ) VALUES (
                        'legacy-1', 'Existing v2 Note', 'Body preserved', 'TEXT', 'gold', 1, 0, 0,
                        NULL, 1000, 2000, 0, NULL, 'NONE', 0
                    )
                    """.trimIndent()
                )
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        v2Helper.writableDatabase.close()
        v2Helper.close()

        // Open with Room v4 + MIGRATION_2_3 + MIGRATION_3_4 (Room verifies exact schema match on open!)
        val migratedDb = Room.databaseBuilder(context, SahlNotesDatabase::class.java, dbName)
            .openHelperFactory(FrameworkSQLiteOpenHelperFactory())
            .addMigrations(
                SahlNotesDatabase.MIGRATION_1_2,
                SahlNotesDatabase.MIGRATION_2_3,
                SahlNotesDatabase.MIGRATION_3_4
            )
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()

        try {
            val loaded = migratedDb.dao().getNoteById("legacy-1")
            assertNotNull(loaded)
            assertEquals("Existing v2 Note", loaded!!.note.title)
            assertEquals("Body preserved", loaded.note.body)
            assertFalse("Migrated notes default to unlocked", loaded.note.isLocked)

            // Verify note_revisions table works with FK to notes
            migratedDb.dao().insertRevision(
                NoteRevisionEntity(
                    id = "rev-1",
                    noteId = "legacy-1",
                    title = "Old title",
                    body = "Old body",
                    type = NoteType.TEXT,
                    checklistJson = "[]",
                    createdAtMs = 3000L
                )
            )
            val revs = migratedDb.dao().getRevisionsForNote("legacy-1")
            assertEquals(1, revs.size)
            assertEquals("Old body", revs[0].body)

            // Verify toggling isLocked persists cleanly
            val migratedRepo = SahlNotesRepository(migratedDb)
            migratedRepo.setLocked("legacy-1", true, nowMs = 4000L)
            assertTrue(migratedDb.dao().getNoteById("legacy-1")!!.note.isLocked)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun revisionHistoryCapsAtTenSnapshotsAndSupportsOneTapRestore() = runTest {
        val created = repo.createNote(
            type = NoteType.TEXT,
            initialTitle = "Spec",
            initialBody = "Version 0 initial text",
            nowMs = 1_000L
        )

        // Perform 14 meaningful edits spaced 60s apart -> should retain only the latest 10 snapshots
        for (i in 1..14) {
            repo.saveNoteDraft(
                noteId = created.id,
                title = "Spec",
                body = "Version $i content with meaningful changes",
                type = NoteType.TEXT,
                colorKey = NoteColor.DEFAULT.key,
                isPinned = false,
                isArchived = false,
                checklistItems = emptyList(),
                nowMs = 1_000L + i * 60_000L
            )
        }

        val revisions = repo.getRevisions(created.id)
        assertEquals(NoteRevisionHelper.MAX_REVISIONS_PER_NOTE, revisions.size)
        // Newest snapshot is Version 13 (archived right before Version 14 was written)
        assertEquals("Version 13 content with meaningful changes", revisions.first().body)
        // Oldest retained snapshot is Version 4 (Versions 0..3 were trimmed cleanly)
        assertEquals("Version 4 content with meaningful changes", revisions.last().body)

        // 1-tap restore to Version 10
        val targetRev = revisions.first { it.body.startsWith("Version 10 ") }
        val restored = repo.restoreRevision(created.id, targetRev.id, nowMs = 2_000_000L)
        assertNotNull(restored)
        assertEquals("Version 10 content with meaningful changes", restored!!.note.body)

        // Restoring also snapshots the pre-restore live state (Version 14) while still capped at 10
        val afterRestoreRevs = repo.getRevisions(created.id)
        assertEquals(NoteRevisionHelper.MAX_REVISIONS_PER_NOTE, afterRestoreRevs.size)
        assertEquals("Version 14 content with meaningful changes", afterRestoreRevs.first().body)
    }

    @Test
    fun revisionRestoreHandlesChecklistSnapshotsCleanly() = runTest {
        val item1 = ChecklistItemEntity(id = "c1", noteId = "tmp", text = "Passport", isChecked = false, position = 0)
        val item2 = ChecklistItemEntity(id = "c2", noteId = "tmp", text = "Charger", isChecked = true, position = 1)
        val created = repo.createNote(
            type = NoteType.CHECKLIST,
            initialTitle = "Travel",
            initialChecklistItems = listOf(item1, item2),
            nowMs = 1_000L
        )

        // Edit checklist to remove Charger and add Adapter
        val item3 = ChecklistItemEntity(id = "c3", noteId = created.id, text = "Adapter", isChecked = false, position = 1)
        repo.saveNoteDraft(
            noteId = created.id,
            title = "Travel",
            body = "",
            type = NoteType.CHECKLIST,
            colorKey = NoteColor.DEFAULT.key,
            isPinned = false,
            isArchived = false,
            checklistItems = listOf(item1.copy(noteId = created.id), item3),
            nowMs = 120_000L
        )

        val revs = repo.getRevisions(created.id)
        assertEquals(1, revs.size)
        val restored = repo.restoreRevision(created.id, revs.first().id, nowMs = 240_000L)
        assertNotNull(restored)
        assertEquals(NoteType.CHECKLIST, restored!!.note.type)
        assertEquals(listOf("Passport", "Charger"), restored.orderedChecklistItems.map { it.text })
        assertEquals(listOf(false, true), restored.orderedChecklistItems.map { it.isChecked })
    }

    @Test
    fun ftsSearchOcrIndexCustomTemplatesMergeAndConflictResolutionWorkEndToEnd() = runTest {
        val n1 = repo.createNote(type = NoteType.TEXT, initialTitle = "Receipt", initialBody = "Electronics store", nowMs = 1000L)
        repo.appendNoteOcrIndex(n1.id, "Warranty serial W-9090", nowMs = 1500L)

        // Room FTS4 search finds OCR-indexed text immediately
        val ftsHits = repo.searchNoteIdsFts("warranty")
        assertNotNull(ftsHits)
        assertTrue(n1.id in ftsHits!!)

        // Custom template save & instantiate
        val tpl = repo.saveNoteAsCustomTemplate(n1.id, customTitle = "Warranty Receipt Template", nowMs = 2000L)
        assertNotNull(tpl)
        val fromTpl = repo.createNoteFromCustomTemplate(tpl!!.id, nowMs = 2500L)
        assertNotNull(fromTpl)
        assertEquals("Warranty Receipt Template", fromTpl!!.title)

        // Multi-note merge combines notes and moves sources to trash
        val merged = repo.mergeNotes(listOf(n1.id, fromTpl.id), nowMs = 3000L)
        assertNotNull(merged)
        assertTrue(repo.getNoteById(n1.id)!!.note.isTrashed)
        assertTrue(repo.getNoteById(fromTpl.id)!!.note.isTrashed)

        // Conflict resolution Keep Both creates a conflict copy and clears conflict row
        val conflict = SyncConflictEntity(
            id = "c1",
            noteId = merged!!.id,
            source = "folder",
            localTitle = merged.title,
            localBody = "Local body",
            remoteTitle = "Remote Title",
            remoteBody = "Remote body",
            localUpdatedAtMs = 4000L,
            remoteUpdatedAtMs = 4500L
        )
        repo.recordSyncConflicts(listOf(conflict))
        assertEquals(1, db.dao().getSyncConflicts().size)
        val copy = repo.resolveConflictKeepBoth("c1", nowMs = 5000L)
        assertNotNull(copy)
        assertTrue(db.dao().getSyncConflicts().isEmpty())
    }
}
