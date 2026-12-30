package com.sahl.notes.domain

import com.sahl.notes.data.ChecklistItemEntity
import com.sahl.notes.data.LabelEntity
import com.sahl.notes.data.NoteColor
import com.sahl.notes.data.NoteEntity
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.NoteWithDetails
import com.sahl.notes.security.VaultCrypto
import com.sahl.notes.sync.CloudSyncEngine
import com.sahl.notes.sync.FolderSyncEngine
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import javax.crypto.KeyGenerator

class PowerFeaturesV050Test {

    @Before
    fun setupVaultKey() {
        val kg = KeyGenerator.getInstance("AES").apply { init(256) }
        VaultCrypto.setTestKeyForTests(kg.generateKey())
    }

    @After
    fun tearDownVaultKey() {
        VaultCrypto.setTestKeyForTests(null)
    }

    @Test
    fun vaultCrypto_encryptsAndDecryptsAtRest_andPreservesLegacyPlaintext() {
        val secretAr = "كلمة سر الحساب البنكي ١٢٣٤٥"
        val enc = VaultCrypto.encrypt(secretAr)
        assertTrue(VaultCrypto.isEncrypted(enc))
        assertNotEquals(secretAr, enc)
        assertFalse(enc.contains("١٢٣٤٥"))
        assertEquals(secretAr, VaultCrypto.decrypt(enc))

        // Legacy plaintext passes through safely
        assertEquals("legacy plain note", VaultCrypto.decrypt("legacy plain note"))
    }

    @Test
    fun markdownFormatter_appliesAndTogglesFormats() {
        val bold = MarkdownFormatter.applyFormat("Hello world", 6, 11, MarkdownFormatAction.BOLD)
        assertEquals("Hello **world**", bold.text)
        assertEquals(8, bold.selectionStart)
        assertEquals(13, bold.selectionEnd)

        val unbold = MarkdownFormatter.applyFormat(bold.text, bold.selectionStart, bold.selectionEnd, MarkdownFormatAction.BOLD)
        assertEquals("Hello world", unbold.text)

        val quote = MarkdownFormatter.applyFormat("Line 1\nLine 2", 8, 8, MarkdownFormatAction.QUOTE)
        assertEquals("Line 1\n> Line 2", quote.text)

        val task = MarkdownFormatter.applyFormat("Buy milk", 0, 0, MarkdownFormatAction.CHECKLIST)
        assertEquals("- [ ] Buy milk", task.text)

        val stats = MarkdownFormatter.computeWordStats("Title", "one two three four five")
        assertEquals(6, stats.words)
        assertEquals(1, stats.readingMinutes)
    }

    @Test
    fun markdownFormatter_unwrapsWhenMarkersAreInsideSelection() {
        val unboldInside = MarkdownFormatter.applyFormat("Hello **world**", 6, 15, MarkdownFormatAction.BOLD)
        assertEquals("Hello world", unboldInside.text)
        assertEquals(6, unboldInside.selectionStart)
        assertEquals(11, unboldInside.selectionEnd)

        val unwikiInside = MarkdownFormatter.applyFormat("See [[Project]]", 4, 15, MarkdownFormatAction.WIKI_LINK)
        assertEquals("See Project", unwikiInside.text)
        assertEquals(4, unwikiInside.selectionStart)
        assertEquals(11, unwikiInside.selectionEnd)
    }

    @Test
    fun editorUndoManager_tracksUndoAndRedoCleanly() {
        val mgr = EditorUndoManager<String>(maxHistory = 5)
        mgr.reset("v0")
        assertFalse(mgr.canUndo)
        assertFalse(mgr.canUndoWithLive("v0"))
        assertTrue(mgr.canUndoWithLive("v0-typing"))

        // Simulate immediate undo before debounce pushes the live text
        mgr.push("v0-typing")
        assertEquals("v0", mgr.undo())
        assertTrue(mgr.canRedo)
        assertEquals("v0-typing", mgr.redo())

        mgr.push("v1")
        mgr.push("v2")
        assertTrue(mgr.canUndo)
        assertEquals("v1", mgr.undo())
        assertTrue(mgr.canRedo)
        assertEquals("v0-typing", mgr.undo())
        assertEquals("v1", mgr.redo())
        mgr.push("v3")
        assertFalse(mgr.canRedo)
        assertEquals("v1", mgr.undo())
    }

    @Test
    fun editorUndoManager_respectsMaxHistoryBound() {
        val mgr = EditorUndoManager<Int>(maxHistory = 3)
        mgr.reset(0)
        for (i in 1..6) mgr.push(i)
        assertEquals(5, mgr.undo())
        assertEquals(4, mgr.undo())
        assertEquals(3, mgr.undo())
        assertFalse(mgr.canUndo)
    }

    @Test
    fun arabicSearchNormalizer_matchesOcrIndexAndFindsHighlightRanges() {
        val receipt = NoteWithDetails(
            note = NoteEntity(
                id = "n1",
                title = "Purchase Photo",
                body = "",
                ocrIndex = "Warranty valid until 2028 · فاتورة إلكترونية"
            )
        )
        assertTrue(ArabicSearchNormalizer.matchesNote(receipt, "warranty"))
        assertTrue(ArabicSearchNormalizer.matchesNote(receipt, "فاتوره الكترونيه"))
        assertEquals("warranty* 2028*", ArabicSearchNormalizer.buildFtsMatchQuery("Warranty 2028"))

        val ranges = ArabicSearchNormalizer.findHighlightRanges("فَاتُورَةُ إِلكترونية", "فاتوره")
        assertEquals(1, ranges.size)
        assertEquals(0, ranges.first().first)
    }

    @Test
    fun richNoteParser_parsesQuotesAndFindsBacklinks() {
        val blocks = RichNoteParser.parseBlocks("> Knowledge is preserved by writing\n- [ ] Call supplier")
        assertTrue(blocks[0] is MarkdownBlock.Quote)
        assertEquals("Knowledge is preserved by writing", (blocks[0] as MarkdownBlock.Quote).text)
        assertEquals(listOf("Call supplier"), RichNoteParser.extractUncheckedTaskLines("- [ ] Call supplier\n- [x] Done"))

        val target = NoteWithDetails(note = NoteEntity(id = "target", title = "Project Plan"))
        val linker = NoteWithDetails(note = NoteEntity(id = "src1", title = "Meeting", body = "See [[Project Plan]] for details"))
        val lockedLinker = NoteWithDetails(note = NoteEntity(id = "src2", title = "Secret", body = "[[Project Plan]]", isLocked = true))
        val backlinks = RichNoteParser.findBacklinks("target", "Project Plan", listOf(target, linker, lockedLinker))
        assertEquals(listOf("src1"), backlinks.map { it.note.id })
    }

    @Test
    fun checklistOrdering_supportsIndentAndDragReorder() {
        val items = listOf(
            ChecklistItemEntity(id = "a", noteId = "n1", text = "First", position = 0),
            ChecklistItemEntity(id = "b", noteId = "n1", text = "Second", position = 1),
            ChecklistItemEntity(id = "c", noteId = "n1", text = "Third", position = 2)
        )
        val indented = ChecklistOrdering.setIndent(items, "b", 1)
        assertEquals(1, indented.first { it.id == "b" }.indentLevel)

        val moved = ChecklistOrdering.moveActiveItemToIndex(indented, 0, 2)
        assertEquals(listOf("b", "c", "a"), ChecklistOrdering.group(moved).active.map { it.id })

        val asBody = ChecklistOrdering.checklistItemsToBody(indented)
        assertTrue(asBody.contains("  Second"))
        val parsedBack = ChecklistOrdering.bodyToChecklistItems("n1", asBody)
        assertEquals(1, parsedBack.first { it.text == "Second" }.indentLevel)
    }

    @Test
    fun voiceMarkerCodec_roundTripsSortedMarkers() {
        val encoded = VoiceMarkerCodec.encode(
            listOf(
                VoiceTimestampMarker("m2", 42_000L, "Decision"),
                VoiceTimestampMarker("m1", 5_000L, "Intro")
            )
        )
        val decoded = VoiceMarkerCodec.decode(encoded)
        assertEquals(listOf(5_000L, 42_000L), decoded.map { it.positionMs })
    }

    @Test
    fun folderSyncEngine_roundTripsAndDetectsDivergentConflicts() {
        val localNote = NoteEntity(id = "n1", title = "Shopping", body = "Local edit", updatedAtMs = 2000L)
        val remoteNote = NoteEntity(id = "n1", title = "Shopping", body = "Remote edit", updatedAtMs = 2500L)
        val localSnap = FolderSyncEngine.Snapshot(
            deviceId = "dev_a",
            exportedAtMs = 2000L,
            labels = listOf(LabelEntity(id = "l1", name = "Work", updatedAtMs = 1000L)),
            notes = listOf(CloudSyncEngine.LocalNoteBundle(localNote, labelIds = listOf("l1")))
        )
        val remoteSnap = FolderSyncEngine.Snapshot(
            deviceId = "dev_b",
            exportedAtMs = 2500L,
            labels = emptyList(),
            notes = listOf(CloudSyncEngine.LocalNoteBundle(remoteNote))
        )

        val json = FolderSyncEngine.toJson(remoteSnap)
        val parsed = FolderSyncEngine.parseStrict(json)
        assertEquals("dev_b", parsed.deviceId)
        assertEquals("Remote edit", parsed.notes.first().note.body)

        // Both edited after lastSyncAtMs = 1500L -> conflict detected instead of silent overwrite
        val merged = FolderSyncEngine.merge(localSnap, listOf(parsed), lastSyncAtMs = 1500L, nowMs = 3000L)
        assertEquals(1, merged.conflicts.size)
        assertEquals("Local edit", merged.conflicts.first().localBody)
        assertEquals("Remote edit", merged.conflicts.first().remoteBody)
    }

    @Test
    fun noteColor_lightAndDarkHexesAreDistinct() {
        NoteColor.entries.forEach { color ->
            assertNotEquals(color.backgroundHex, color.lightBackgroundHex)
            assertNotEquals(color.borderHex, color.lightBorderHex)
        }
    }
}
