package com.sahl.notes.domain

import com.sahl.notes.data.ChecklistItemEntity
import com.sahl.notes.data.LabelEntity
import com.sahl.notes.data.NoteEntity
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.NoteWithDetails
import com.sahl.notes.data.SahlTasksHandoff
import com.sahl.notes.sync.CloudSyncEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class StringParityAndVaultTest {

    private fun parseStringsXml(file: File): Map<String, String> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = doc.getElementsByTagName("string")
        val map = linkedMapOf<String, String>()
        for (i in 0 until nodes.length) {
            val el = nodes.item(i)
            val name = el.attributes.getNamedItem("name")?.nodeValue ?: continue
            map[name] = el.textContent ?: ""
        }
        return map
    }

    private fun extractPlaceholders(value: String): List<String> =
        Regex("""%\d+\$[sdfox]""").findAll(value).map { it.value }.sorted().toList()

    @Test
    fun englishAndArabicStringsHaveExactKeyAndPlaceholderParity() {
        val candidates = listOf(
            File("src/main/res"),
            File("app/src/main/res")
        )
        val resDir = candidates.firstOrNull { File(it, "values/strings.xml").isFile }
        assertNotNull("Could not locate app/src/main/res", resDir)

        val en = parseStringsXml(File(resDir!!, "values/strings.xml"))
        val ar = parseStringsXml(File(resDir, "values-ar/strings.xml"))

        val missingInAr = en.keys - ar.keys
        val extraInAr = ar.keys - en.keys
        assertTrue("Missing keys in values-ar/strings.xml: $missingInAr", missingInAr.isEmpty())
        assertTrue("Extra keys in values-ar/strings.xml: $extraInAr", extraInAr.isEmpty())

        for ((key, enVal) in en) {
            val arVal = ar[key]!!
            assertTrue("Arabic value for '$key' must not be blank", arVal.isNotBlank())
            assertEquals(
                "Format placeholder mismatch for key '$key'",
                extractPlaceholders(enVal),
                extractPlaceholders(arVal)
            )
            // Ensure zero emoji UI chrome in strings.xml
            fun hasEmoji(text: String): Boolean = text.codePoints().anyMatch { cp ->
                cp in 0x1F000..0x1FAFF || (cp in 0x2600..0x27BF && cp != 0x2713)
            }
            assertFalse("Emoji found in EN string '$key': $enVal", hasEmoji(enVal))
            assertFalse("Emoji found in AR string '$key': $arVal", hasEmoji(arVal))
        }
    }

    @Test
    fun lockedNoteMasksSearchAndSyncsIsLockedMetadata() {
        val lockedEntry = NoteWithDetails(
            note = NoteEntity(
                id = "vault-1",
                title = "Bank Info",
                body = "Secret PIN 9988 #private",
                isLocked = true,
                createdAtMs = 1_000L,
                updatedAtMs = 2_000L
            ),
            labels = listOf(LabelEntity(id = "l1", name = "Finance"))
        )

        // Title and labels remain searchable; private body & hashtags must NOT leak
        assertTrue(ArabicSearchNormalizer.matchesNote(lockedEntry, "Bank"))
        assertTrue(ArabicSearchNormalizer.matchesNote(lockedEntry, "Finance"))
        assertFalse(ArabicSearchNormalizer.matchesNote(lockedEntry, "9988"))
        assertFalse(ArabicSearchNormalizer.matchesHashtag(lockedEntry, "private"))

        // Firestore CloudSyncEngine round-trip preserves isLocked
        val map = CloudSyncEngine.noteToFirestoreMap(
            CloudSyncEngine.LocalNoteBundle(note = lockedEntry.note)
        )
        assertEquals(true, map["isLocked"])
        val parsed = CloudSyncEngine.parseRemoteNote("vault-1", map)
        assertNotNull(parsed)
        assertTrue(parsed!!.isLocked)

        // BackupSerializer v3 round-trip preserves isLocked
        val payload = BackupPayload(
            exportedAtMs = 5_000L,
            notes = listOf(lockedEntry.note),
            checklistItems = emptyList(),
            labels = emptyList(),
            noteLabels = emptyList()
        )
        val restored = BackupSerializer.fromJson(BackupSerializer.toJson(payload))
        assertEquals(1, restored.notes.size)
        assertTrue(restored.notes[0].isLocked)
    }

    @Test
    fun sahlTasksHandoffFormatsUncheckedChecklistItemsCleanly() {
        val entry = NoteWithDetails(
            note = NoteEntity(id = "cl-1", title = "Groceries", type = NoteType.CHECKLIST),
            checklistItems = listOf(
                ChecklistItemEntity(id = "1", noteId = "cl-1", text = "Dates", isChecked = false, position = 0),
                ChecklistItemEntity(id = "2", noteId = "cl-1", text = "Milk", isChecked = true, position = 1),
                ChecklistItemEntity(id = "3", noteId = "cl-1", text = "Bread", isChecked = false, position = 2)
            )
        )
        val formatted = SahlTasksHandoff.formatPayload(entry)
        assertEquals("Groceries\n- Dates\n- Bread", formatted)
    }
}
