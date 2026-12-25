package com.sahl.notes.domain

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sahl.notes.data.NoteEntity
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.SahlNotesDatabase
import com.sahl.notes.data.SahlNotesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class TrashPurgeTest {

    private lateinit var db: SahlNotesDatabase
    private lateinit var repo: SahlNotesRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            SahlNotesDatabase::class.java
        )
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
    fun trashPolicyCalculatesExpiryAndRemainingDays() {
        val now = 1_750_000_000_000L
        val recent = NoteEntity(
            id = "recent",
            isTrashed = true,
            trashedAtMs = now - (10L * TrashPolicy.DAY_MS)
        )
        val exactCutoff = NoteEntity(
            id = "cutoff",
            isTrashed = true,
            trashedAtMs = now - TrashPolicy.RETENTION_MS
        )
        val older = NoteEntity(
            id = "older",
            isTrashed = true,
            trashedAtMs = now - (45L * TrashPolicy.DAY_MS)
        )
        val active = NoteEntity(id = "active", isTrashed = false, trashedAtMs = null)

        assertFalse(TrashPolicy.isExpired(recent, now))
        assertEquals(20, TrashPolicy.daysRemaining(recent, now))
        assertTrue(TrashPolicy.isExpired(exactCutoff, now))
        assertEquals(0, TrashPolicy.daysRemaining(exactCutoff, now))
        assertTrue(TrashPolicy.isExpired(older, now))
        assertFalse(TrashPolicy.isExpired(active, now))
    }

    @Test
    fun repositoryPurgesOnlyNotesPast30DaysAndSupportsRestore() = runTest {
        val now = 1_750_000_000_000L
        val oldTime = now - (31L * TrashPolicy.DAY_MS)
        val recentTime = now - (5L * TrashPolicy.DAY_MS)

        val expired = repo.createNote(NoteType.TEXT, initialTitle = "Old Trash", nowMs = oldTime)
        val recent = repo.createNote(NoteType.TEXT, initialTitle = "Recent Trash", nowMs = recentTime)
        val active = repo.createNote(NoteType.TEXT, initialTitle = "Active Note", nowMs = recentTime)

        repo.moveToTrash(expired.id, nowMs = oldTime)
        repo.moveToTrash(recent.id, nowMs = recentTime)

        val purgedCount = repo.purgeExpiredTrash(nowMs = now)
        assertEquals(1, purgedCount)

        // Expired note is tombstoned (deleted = true) for Phase 3 Firestore sync, hidden from Trash UI
        val expiredRaw = db.dao().getRawNoteById(expired.id)!!
        assertTrue(expiredRaw.deleted)
        assertEquals(now, expiredRaw.updatedAtMs)

        val trashedList = repo.observeTrashedNotes().first()
        assertEquals(listOf(recent.id), trashedList.map { it.note.id })

        // Restore recent trashed note back to active notes
        repo.restoreFromTrash(recent.id, nowMs = now + 1000L)
        val restored = repo.getNoteById(recent.id)!!
        assertFalse(restored.note.isTrashed)
        assertNull(restored.note.trashedAtMs)
        assertFalse(restored.note.deleted)

        val activeIds = repo.observeActiveNotes().first().map { it.note.id }.toSet()
        assertEquals(setOf(active.id, recent.id), activeIds)
        assertTrue(repo.observeTrashedNotes().first().isEmpty())
    }
}
