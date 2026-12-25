package com.sahl.notes.sync

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sahl.notes.data.AttachmentKind
import com.sahl.notes.data.ChecklistItemEntity
import com.sahl.notes.data.LabelEntity
import com.sahl.notes.data.NoteAttachmentEntity
import com.sahl.notes.data.NoteColor
import com.sahl.notes.data.NoteEntity
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.ReminderRepeat
import com.sahl.notes.data.SahlNotesDatabase
import com.sahl.notes.data.SahlNotesRepository
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class CloudSyncEngineTest {

    private lateinit var db: SahlNotesDatabase
    private lateinit var repo: SahlNotesRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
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
    fun roundTripNoteAndLabelFirestoreSerializationPreservesAllFields() {
        val label = LabelEntity(id = "lbl-1", name = "القرآن", updatedAtMs = 5_000L, deleted = false)
        val labelMap = CloudSyncEngine.labelToFirestoreMap(label)
        val parsedLabel = CloudSyncEngine.parseRemoteLabel("lbl-1", labelMap)
        assertNotNull(parsedLabel)
        assertEquals("lbl-1", parsedLabel!!.id)
        assertEquals("القرآن", parsedLabel.name)
        assertEquals(5_000L, parsedLabel.updatedAtMs)
        assertFalse(parsedLabel.deleted)

        val note = NoteEntity(
            id = "note-1",
            title = "Shopping List",
            body = "",
            type = NoteType.CHECKLIST,
            colorKey = NoteColor.GOLD.key,
            isPinned = true,
            isArchived = false,
            isTrashed = false,
            createdAtMs = 1_000L,
            updatedAtMs = 2_000L,
            deleted = false,
            reminderAtMs = 9_999_000L,
            reminderRepeat = ReminderRepeat.WEEKLY,
            isPinnedToShade = true
        )
        val items = listOf(
            ChecklistItemEntity(id = "i-done", noteId = "note-1", text = "Milk", isChecked = true, position = 0, updatedAtMs = 2_000L),
            ChecklistItemEntity(id = "i-open", noteId = "note-1", text = "Dates", isChecked = false, position = 1, updatedAtMs = 2_000L)
        )
        val map = CloudSyncEngine.noteToFirestoreMap(
            CloudSyncEngine.LocalNoteBundle(note = note, checklistItems = items, labelIds = listOf("lbl-1"))
        )
        val remote = CloudSyncEngine.parseRemoteNote("note-1", map)
        assertNotNull(remote)
        assertEquals("Shopping List", remote!!.title)
        assertEquals(NoteType.CHECKLIST, remote.type)
        assertEquals(NoteColor.GOLD.key, remote.colorKey)
        assertTrue(remote.isPinned)
        assertEquals(9_999_000L, remote.reminderAtMs)
        assertEquals(ReminderRepeat.WEEKLY, remote.reminderRepeat)
        assertTrue(remote.isPinnedToShade)
        assertEquals(listOf("lbl-1"), remote.labelIds)
        // Reindexed grouped ordering puts unchecked before checked
        assertEquals(2, remote.checklistItems.size)
        assertEquals("Dates", remote.checklistItems[0].text)
        assertFalse(remote.checklistItems[0].isChecked)
        assertEquals("Milk", remote.checklistItems[1].text)
        assertTrue(remote.checklistItems[1].isChecked)
    }

    @Test
    fun lwwRemoteNewerWinsAndLocalNewerPushes() {
        val localOld = CloudSyncEngine.LocalNoteBundle(
            note = NoteEntity(id = "n-remote-wins", title = "Old Local", body = "v1", createdAtMs = 100L, updatedAtMs = 1_000L)
        )
        val localNew = CloudSyncEngine.LocalNoteBundle(
            note = NoteEntity(id = "n-local-wins", title = "New Local", body = "v2", createdAtMs = 100L, updatedAtMs = 3_000L)
        )
        val localOnly = CloudSyncEngine.LocalNoteBundle(
            note = NoteEntity(id = "n-local-only", title = "Offline Note", body = "hello", createdAtMs = 100L, updatedAtMs = 2_500L)
        )

        val remoteNew = CloudSyncEngine.RemoteNote(
            id = "n-remote-wins",
            title = "Updated From Web",
            body = "v2-web",
            colorKey = NoteColor.NAVY.key,
            isPinned = true,
            createdAtMs = 100L,
            updatedAtMs = 2_000L
        )
        val remoteOld = CloudSyncEngine.RemoteNote(
            id = "n-local-wins",
            title = "Stale Web",
            body = "v1-web",
            createdAtMs = 100L,
            updatedAtMs = 1_500L
        )
        val remoteOnly = CloudSyncEngine.RemoteNote(
            id = "n-remote-only",
            title = "From Desktop PWA",
            body = "synced",
            createdAtMs = 500L,
            updatedAtMs = 4_000L
        )

        val plan = CloudSyncEngine.merge(
            localNotes = listOf(localOld, localNew, localOnly),
            localLabels = emptyList(),
            remoteNotes = listOf(remoteNew, remoteOld, remoteOnly),
            remoteLabels = emptyList(),
            pushAllLocal = true
        )

        val savedIds = plan.notesToSaveLocally.map { it.note.id }.toSet()
        assertEquals(setOf("n-remote-wins", "n-remote-only"), savedIds)
        val mergedRemoteWin = plan.notesToSaveLocally.first { it.note.id == "n-remote-wins" }
        assertEquals("Updated From Web", mergedRemoteWin.note.title)
        assertEquals(NoteColor.NAVY.key, mergedRemoteWin.note.colorKey)
        assertTrue(mergedRemoteWin.note.isPinned)

        val pushedIds = plan.notesToPush.map { it.first }.toSet()
        assertEquals(setOf("n-local-wins", "n-local-only"), pushedIds)
    }

    @Test
    fun lwwEqualTimestampTombstoneAlwaysWinsDeterministically() {
        val localActive = CloudSyncEngine.LocalNoteBundle(
            note = NoteEntity(id = "n-tie-remote-del", title = "Alive", createdAtMs = 1_000L, updatedAtMs = 5_000L, deleted = false)
        )
        val remoteTombstone = CloudSyncEngine.RemoteNote(
            id = "n-tie-remote-del",
            createdAtMs = 1_000L,
            updatedAtMs = 5_000L,
            deleted = true
        )

        val localTombstone = CloudSyncEngine.LocalNoteBundle(
            note = NoteEntity(id = "n-tie-local-del", title = "", createdAtMs = 1_000L, updatedAtMs = 6_000L, deleted = true)
        )
        val remoteActive = CloudSyncEngine.RemoteNote(
            id = "n-tie-local-del",
            title = "Should Not Resurrect",
            createdAtMs = 1_000L,
            updatedAtMs = 6_000L,
            deleted = false
        )

        val localLabel = LabelEntity(id = "lbl-tie", name = "Work", updatedAtMs = 7_000L, deleted = false)
        val remoteLabelTombstone = CloudSyncEngine.RemoteLabel(id = "lbl-tie", name = "", updatedAtMs = 7_000L, deleted = true)

        val plan = CloudSyncEngine.merge(
            localNotes = listOf(localActive, localTombstone),
            localLabels = listOf(localLabel),
            remoteNotes = listOf(remoteTombstone, remoteActive),
            remoteLabels = listOf(remoteLabelTombstone),
            pushAllLocal = true
        )

        assertEquals(1, plan.notesToSaveLocally.size)
        assertEquals("n-tie-remote-del", plan.notesToSaveLocally[0].note.id)
        assertTrue(plan.notesToSaveLocally[0].note.deleted)

        assertEquals(1, plan.notesToPush.size)
        assertEquals("n-tie-local-del", plan.notesToPush[0].first)
        assertEquals(true, plan.notesToPush[0].second["deleted"])

        assertEquals(1, plan.labelsToSaveLocally.size)
        assertEquals("lbl-tie", plan.labelsToSaveLocally[0].id)
        assertTrue(plan.labelsToSaveLocally[0].deleted)
    }

    @Test
    fun incrementalSnapshotMergeDoesNotPushUntouchedLocalNotes() {
        val localOnly = CloudSyncEngine.LocalNoteBundle(
            note = NoteEntity(id = "local-1", title = "Local", updatedAtMs = 1_000L)
        )
        val remote = CloudSyncEngine.RemoteNote(
            id = "remote-1",
            title = "Remote",
            updatedAtMs = 2_000L
        )

        val plan = CloudSyncEngine.merge(
            localNotes = listOf(localOnly),
            localLabels = emptyList(),
            remoteNotes = listOf(remote),
            remoteLabels = emptyList(),
            pushAllLocal = false
        )

        assertEquals(1, plan.notesToSaveLocally.size)
        assertEquals("remote-1", plan.notesToSaveLocally[0].note.id)
        assertFalse(plan.hasRemotePushes)
    }

    @Test
    fun roomApplyCloudMergePlanReconcilesOutOfOrderLabelsAndPreservesLocalMedia() = runTest {
        var localMutationCount = 0
        var surfaceRefreshCount = 0
        repo.addLocalMutationListener { localMutationCount++ }
        repo.addSurfaceRefreshListener { surfaceRefreshCount++ }

        // Local note with a local-only voice attachment
        val created = repo.createNote(type = NoteType.TEXT, initialTitle = "Draft", initialBody = "v1", nowMs = 1_000L)
        repo.addAttachment(
            NoteAttachmentEntity(
                id = "att-1",
                noteId = created.id,
                kind = AttachmentKind.VOICE,
                localPath = "voice/clip.m4a",
                mimeType = "audio/mp4",
                durationMs = 4_200L
            ),
            nowMs = 1_100L
        )
        localMutationCount = 0
        surfaceRefreshCount = 0

        val pendingNoteLabels = mutableMapOf<String, List<String>>()

        // 1) Notes snapshot arrives BEFORE its label doc (must NOT fail SQLite FK constraint!)
        val notePlan = CloudSyncEngine.merge(
            localNotes = repo.getAllNotesForSync(),
            localLabels = repo.getAllLabelsForSync(),
            remoteNotes = listOf(
                CloudSyncEngine.RemoteNote(
                    id = created.id,
                    title = "Edited on Web",
                    body = "v2",
                    colorKey = NoteColor.OLIVE.key,
                    labelIds = listOf("lbl-future"),
                    updatedAtMs = 5_000L
                )
            ),
            remoteLabels = emptyList(),
            pushAllLocal = false
        )
        repo.applyCloudMergePlan(notePlan, pendingNoteLabels)

        // Cloud merge refreshes UI surfaces but does NOT trigger local mutation echo back to Firestore
        assertEquals(0, localMutationCount)
        assertEquals(1, surfaceRefreshCount)
        assertTrue(pendingNoteLabels.containsKey(created.id))

        val afterNote = repo.getNoteById(created.id)
        assertNotNull(afterNote)
        assertEquals("Edited on Web", afterNote!!.note.title)
        assertEquals(NoteColor.OLIVE.key, afterNote.note.colorKey)
        assertEquals(1, afterNote.attachments.size)
        assertEquals("voice/clip.m4a", afterNote.attachments[0].localPath)

        // 2) Labels snapshot arrives later -> reconciles pending cross-ref cleanly!
        val labelPlan = CloudSyncEngine.merge(
            localNotes = repo.getAllNotesForSync(),
            localLabels = repo.getAllLabelsForSync(),
            remoteNotes = emptyList(),
            remoteLabels = listOf(
                CloudSyncEngine.RemoteLabel(id = "lbl-future", name = "Personal", updatedAtMs = 5_100L, deleted = false)
            ),
            pushAllLocal = false
        )
        repo.applyCloudMergePlan(labelPlan, pendingNoteLabels)

        assertTrue(pendingNoteLabels.isEmpty())
        val afterLabel = repo.getNoteById(created.id)
        assertNotNull(afterLabel)
        assertEquals(listOf("Personal"), afterLabel!!.activeLabels.map { it.name })

        // 3) Remote tombstone cleans up note & attachments
        val tombstonePlan = CloudSyncEngine.merge(
            localNotes = repo.getAllNotesForSync(),
            localLabels = repo.getAllLabelsForSync(),
            remoteNotes = listOf(
                CloudSyncEngine.RemoteNote(id = created.id, updatedAtMs = 9_000L, deleted = true)
            ),
            remoteLabels = emptyList(),
            pushAllLocal = false
        )
        repo.applyCloudMergePlan(tombstonePlan, pendingNoteLabels)

        val tombstoned = repo.getNoteById(created.id)
        assertNotNull(tombstoned)
        assertTrue(tombstoned!!.note.deleted)
        assertTrue(tombstoned.attachments.isEmpty())
        assertTrue(tombstoned.labels.isEmpty())
        assertNull(tombstoned.note.reminderAtMs)
    }
}
