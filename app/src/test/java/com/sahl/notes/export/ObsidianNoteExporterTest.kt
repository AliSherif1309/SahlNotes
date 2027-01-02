package com.sahl.notes.export

import com.sahl.notes.data.ChecklistItemEntity
import com.sahl.notes.data.LabelEntity
import com.sahl.notes.data.NoteEntity
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.NoteWithDetails
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class ObsidianNoteExporterTest {

    private val fixedMs: Long = LocalDateTime.of(2026, 5, 14, 15, 25)
        .toInstant(ZoneOffset.UTC)
        .toEpochMilli()

    @Test
    fun formatForObsidian_preservesExistingYamlFrontmatterVerbatim() {
        val yamlBody = """
            ---
            type: breakdown-fix
            date: 2026-05-14
            time: "15:25"
            site: "HMC"
            vendor: "DiaSorin"
            equipment: "DiaSorin LIAISON XL"
            serial_number: "SN-44"
            error_code: "E99"
            status: Open
            tags: [bme-os, field-note]
            ---

            ## Asset & Call Details
            - Checked pump
        """.trimIndent()
        val entry = NoteWithDetails(
            note = NoteEntity(
                id = "bme-1",
                title = "BME Breakdown / PM",
                body = yamlBody,
                type = NoteType.TEXT,
                updatedAtMs = fixedMs
            )
        )

        val md = ObsidianNoteExporter.formatForObsidian(entry, ZoneOffset.UTC)
        assertTrue(md.startsWith("---\ntype: breakdown-fix\n"))
        assertTrue(md.contains("equipment: \"DiaSorin LIAISON XL\""))
        assertEquals(yamlBody + "\n", md)
    }

    @Test
    fun formatForObsidian_wrapsPlainNoteWithYamlAndLabels() {
        val entry = NoteWithDetails(
            note = NoteEntity(
                id = "note-1",
                title = "Lab \"A\" Follow-Up",
                body = "Order replacement sensor.",
                type = NoteType.TEXT,
                updatedAtMs = fixedMs
            ),
            labels = listOf(LabelEntity(id = "l1", name = "Field Work"))
        )

        val md = ObsidianNoteExporter.formatForObsidian(entry, ZoneOffset.UTC)
        assertTrue(md.startsWith("---\n"))
        assertTrue(md.contains("title: \"Lab \\\"A\\\" Follow-Up\""))
        assertTrue(md.contains("date: 2026-05-14"))
        assertTrue(md.contains("time: \"15:25\""))
        assertTrue(md.contains("source: sahl-notes"))
        assertTrue(md.contains("tags: [sahl-notes, field-work]"))
        assertTrue(md.contains("# Lab \"A\" Follow-Up"))
        assertTrue(md.contains("Order replacement sensor."))
    }

    @Test
    fun formatForObsidian_exportsChecklistItemsWithIndents() {
        val entry = NoteWithDetails(
            note = NoteEntity(
                id = "cl-1",
                title = "PM Checklist",
                type = NoteType.CHECKLIST,
                updatedAtMs = fixedMs
            ),
            checklistItems = listOf(
                ChecklistItemEntity(id = "i1", noteId = "cl-1", text = "Clean probe", isChecked = true, position = 0),
                ChecklistItemEntity(id = "i2", noteId = "cl-1", text = "Run QC", isChecked = false, position = 1, indentLevel = 1)
            )
        )

        val md = ObsidianNoteExporter.formatForObsidian(entry, ZoneOffset.UTC)
        assertTrue(md.contains("  - [ ] Run QC"))
        assertTrue(md.contains("- [x] Clean probe"))
    }

    @Test
    fun buildFileName_sanitizesTitleAndIncludesTimestamp() {
        val entry = NoteWithDetails(
            note = NoteEntity(
                id = "abc12345",
                title = "DiaSorin / LIAISON XL: E-104",
                updatedAtMs = fixedMs
            )
        )
        assertEquals("2026-05-14_1525_DiaSorin_LIAISON_XL_E-104.md", ObsidianNoteExporter.buildFileName(entry, ZoneOffset.UTC))

        val untitled = NoteWithDetails(
            note = NoteEntity(id = "xyz98765", title = "   ", updatedAtMs = fixedMs)
        )
        assertEquals("2026-05-14_1525_SahlNote_xyz987.md", ObsidianNoteExporter.buildFileName(untitled, ZoneOffset.UTC))
    }
}
