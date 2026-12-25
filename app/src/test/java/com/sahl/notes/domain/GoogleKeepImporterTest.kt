package com.sahl.notes.domain

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sahl.notes.data.NoteColor
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.SahlNotesDatabase
import com.sahl.notes.data.SahlNotesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class GoogleKeepImporterTest {

    @Test
    fun mapsGoogleKeepColorsToSahlSixDarkModeColors() {
        assertEquals(NoteColor.DEFAULT, GoogleKeepImporter.mapKeepColor("DEFAULT"))
        assertEquals(NoteColor.DEFAULT, GoogleKeepImporter.mapKeepColor("WHITE"))
        assertEquals(NoteColor.GOLD, GoogleKeepImporter.mapKeepColor("YELLOW"))
        assertEquals(NoteColor.GOLD, GoogleKeepImporter.mapKeepColor("ORANGE"))
        assertEquals(NoteColor.MAROON, GoogleKeepImporter.mapKeepColor("RED"))
        assertEquals(NoteColor.MAROON, GoogleKeepImporter.mapKeepColor("PINK"))
        assertEquals(NoteColor.NAVY, GoogleKeepImporter.mapKeepColor("BLUE"))
        assertEquals(NoteColor.NAVY, GoogleKeepImporter.mapKeepColor("CERULEAN"))
        assertEquals(NoteColor.OLIVE, GoogleKeepImporter.mapKeepColor("GREEN"))
        assertEquals(NoteColor.PLUM, GoogleKeepImporter.mapKeepColor("PURPLE"))
    }

    @Test
    fun parsesSingleKeepTextAndChecklistJson() {
        val textJson = """
            {
              "color": "YELLOW",
              "isTrashed": false,
              "isPinned": true,
              "isArchived": false,
              "textContent": "قيّدوا العلم بالكتابة",
              "title": "فائدة",
              "createdTimestampUsec": 1700000000000000,
              "userEditedTimestampUsec": 1700000500000000,
              "labels": [{"name": "علم"}, {"name": "مكتبة"}]
            }
        """.trimIndent()

        val parsedText = GoogleKeepImporter.parseSingleJson(textJson)
        assertNotNull(parsedText)
        assertEquals(NoteType.TEXT, parsedText!!.type)
        assertEquals("فائدة", parsedText.title)
        assertEquals("قيّدوا العلم بالكتابة", parsedText.body)
        assertEquals(NoteColor.GOLD, parsedText.color)
        assertTrue(parsedText.isPinned)
        assertFalse(parsedText.isArchived)
        assertEquals(1_700_000_000_000L, parsedText.createdAtMs)
        assertEquals(1_700_000_500_000L, parsedText.updatedAtMs)
        assertEquals(listOf("علم", "مكتبة"), parsedText.labels)

        val checklistJson = """
            {
              "color": "BLUE",
              "isTrashed": false,
              "isPinned": false,
              "isArchived": true,
              "listContent": [
                {"text": "Dates", "isChecked": false},
                {"text": "Coffee", "isChecked": true}
              ],
              "title": "Groceries",
              "createdTimestampUsec": 1700001000000000,
              "userEditedTimestampUsec": 1700002000000000,
              "labels": [{"name": "Home"}]
            }
        """.trimIndent()

        val parsedList = GoogleKeepImporter.parseSingleJson(checklistJson)!!
        assertEquals(NoteType.CHECKLIST, parsedList.type)
        assertEquals(NoteColor.NAVY, parsedList.color)
        assertTrue(parsedList.isArchived)
        assertEquals(2, parsedList.checklistItems.size)
        assertFalse(parsedList.checklistItems[0].isChecked)
        assertTrue(parsedList.checklistItems[1].isChecked)
    }

    @Test
    fun parsesZipArchiveAndSkipsDuplicatesOnReimport() = runTest {
        val zipBytes = ByteArrayOutputStream().use { baos ->
            ZipOutputStream(baos).use { zos ->
                zos.putNextEntry(ZipEntry("Takeout/Keep/Note1.json"))
                zos.write(
                    """
                    {
                      "color": "RED",
                      "title": "Urgent",
                      "textContent": "Call clinic",
                      "isPinned": true,
                      "createdTimestampUsec": 1710000000000000,
                      "userEditedTimestampUsec": 1710000100000000,
                      "labels": [{"name": "Health"}]
                    }
                    """.trimIndent().toByteArray(Charsets.UTF_8)
                )
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("Takeout/Keep/Checklist.json"))
                zos.write(
                    """
                    {
                      "color": "GREEN",
                      "title": "Travel",
                      "listContent": [
                        {"text": "Passport", "isChecked": true},
                        {"text": "Charger", "isChecked": false}
                      ],
                      "createdTimestampUsec": 1710000200000000,
                      "userEditedTimestampUsec": 1710000300000000,
                      "labels": [{"name": "Trips"}]
                    }
                    """.trimIndent().toByteArray(Charsets.UTF_8)
                )
                zos.closeEntry()

                // Non-Keep metadata file must be ignored safely
                zos.putNextEntry(ZipEntry("Takeout/archive_browser.html"))
                zos.write("<html></html>".toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            baos.toByteArray()
        }

        val parsed = GoogleKeepImporter.parseStreamAuto(zipBytes)
        assertEquals(2, parsed.size)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, SahlNotesDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        try {
            val repo = SahlNotesRepository(db)
            val first = repo.importGoogleKeepNotes(parsed, nowMs = 1_720_000_000_000L)
            assertEquals(2, first.importedNotes)
            assertEquals(0, first.skippedDuplicates)
            assertEquals(2, first.createdLabels)

            val active = repo.observeActiveNotes().first()
            assertEquals(2, active.size)

            // Re-importing same ZIP must skip both notes without creating duplicates
            val second = repo.importGoogleKeepNotes(parsed, nowMs = 1_720_000_001_000L)
            assertEquals(0, second.importedNotes)
            assertEquals(2, second.skippedDuplicates)
            assertEquals(0, second.createdLabels)
            assertEquals(2, repo.observeActiveNotes().first().size)
        } finally {
            db.close()
        }
    }
}
