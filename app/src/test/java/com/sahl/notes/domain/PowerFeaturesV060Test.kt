package com.sahl.notes.domain

import com.sahl.notes.data.ChecklistItemEntity
import com.sahl.notes.data.LabelEntity
import com.sahl.notes.data.NoteEntity
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.NoteWithDetails
import com.sahl.notes.export.NoteMarkdownExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PowerFeaturesV060Test {

    @Test
    fun formatActions_strikethroughCodeBlockDividerTimestamp() {
        val strike = MarkdownFormatter.applyFormat("hello world", 6, 11, MarkdownFormatAction.STRIKETHROUGH)
        assertEquals("hello ~~world~~", strike.text)

        val unstrike = MarkdownFormatter.applyFormat("hello ~~world~~", 8, 13, MarkdownFormatAction.STRIKETHROUGH)
        assertEquals("hello world", unstrike.text)

        val codeBlock = MarkdownFormatter.applyFormat("print(1)", 0, 8, MarkdownFormatAction.CODE_BLOCK)
        assertEquals("```\nprint(1)\n```", codeBlock.text)

        val divider = MarkdownFormatter.applyFormat("above", 5, 5, MarkdownFormatAction.DIVIDER)
        assertEquals("above\n---\n", divider.text)

        val stamp = MarkdownFormatter.applyFormat(
            text = "Log: ",
            selectionStart = 5,
            selectionEnd = 5,
            action = MarkdownFormatAction.TIMESTAMP,
            timestampText = "2027-01-02 09:30"
        )
        assertEquals("Log: 2027-01-02 09:30", stamp.text)
    }

    @Test
    fun smartNewline_continuesAndExitsListsAndQuotes() {
        // Bullet continuation
        val b = MarkdownFormatter.applySmartNewline("- milk", "- milk\n", 7)
        assertNotNull(b)
        assertEquals("- milk\n- ", b!!.text)
        assertEquals(9, b.selectionStart)

        // Empty bullet exits list
        val bExit = MarkdownFormatter.applySmartNewline("- ", "- \n", 3)
        assertNotNull(bExit)
        assertEquals("", bExit!!.text)
        assertEquals(0, bExit.selectionStart)

        // Numbered list auto-increments
        val num = MarkdownFormatter.applySmartNewline("3. step", "3. step\n", 8)
        assertNotNull(num)
        assertEquals("3. step\n4. ", num!!.text)

        // Task item continuation
        val task = MarkdownFormatter.applySmartNewline("- [x] done", "- [x] done\n", 11)
        assertNotNull(task)
        assertEquals("- [x] done\n- [ ] ", task!!.text)

        // Quote continuation
        val quote = MarkdownFormatter.applySmartNewline("> wise words", "> wise words\n", 13)
        assertNotNull(quote)
        assertEquals("> wise words\n> ", quote!!.text)

        // Normal line returns null
        assertNull(MarkdownFormatter.applySmartNewline("plain line", "plain line\n", 11))
    }

    @Test
    fun inlineAutocomplete_detectsAndInsertsWikiLinksAndHashtags() {
        val wikiText = "See [[Meet"
        val wikiTrigger = InlineAutocomplete.detectTrigger(wikiText, wikiText.length)
        assertNotNull(wikiTrigger)
        assertEquals(InlineAutocomplete.TriggerKind.WIKI_LINK, wikiTrigger!!.kind)
        assertEquals("Meet", wikiTrigger.query)

        val appliedWiki = InlineAutocomplete.applySuggestion(wikiText, wikiTrigger, "Meeting Notes")
        assertEquals("See [[Meeting Notes]] ", appliedWiki.text)

        val arTagText = "فكرة مهمة #بر"
        val arTrigger = InlineAutocomplete.detectTrigger(arTagText, arTagText.length)
        assertNotNull(arTrigger)
        assertEquals(InlineAutocomplete.TriggerKind.HASHTAG, arTrigger!!.kind)
        assertEquals("بر", arTrigger.query)

        val appliedAr = InlineAutocomplete.applySuggestion(arTagText, arTrigger, "برمجة")
        assertEquals("فكرة مهمة #برمجة ", appliedAr.text)
    }

    @Test
    fun richNoteParser_parsesCodeBlockDividerTableAndTogglesTaskLine() {
        val md = """
            # Plan
            - [ ] Buy tea
            ---
            ```kotlin
            val x = 1
            ```
            | Item | Qty |
            | --- | --- |
            | Dates | 2 |
        """.trimIndent()

        val blocks = RichNoteParser.parseBlocks(md)
        assertTrue(blocks.any { it is MarkdownBlock.Heading })
        val task = blocks.filterIsInstance<MarkdownBlock.TaskItem>().single()
        assertEquals(1, task.lineIndex)
        assertEquals(false, task.checked)
        assertTrue(blocks.any { it is MarkdownBlock.Divider })
        val code = blocks.filterIsInstance<MarkdownBlock.CodeBlock>().single()
        assertEquals("kotlin", code.language)
        assertEquals("val x = 1", code.code)
        val table = blocks.filterIsInstance<MarkdownBlock.Table>().single()
        assertEquals(listOf("Item", "Qty"), table.headers)
        assertEquals(listOf(listOf("Dates", "2")), table.rows)

        val toggled = RichNoteParser.toggleTaskAtLine(md, 1)
        assertTrue(toggled.contains("- [x] Buy tea"))
        val untoggled = RichNoteParser.toggleTaskAtLine(toggled, 1)
        assertTrue(untoggled.contains("- [ ] Buy tea"))
    }

    @Test
    fun arabicSearchNormalizer_buildContextSnippetCentersDeepMatch() {
        val padding = "كلمة ".repeat(40)
        val body = "${padding}الإدارة المالية المهمة ${padding}"
        val snippet = ArabicSearchNormalizer.buildContextSnippet(body, "اداره", maxChars = 100)
        assertTrue(snippet.startsWith("…"))
        assertTrue(snippet.endsWith("…"))
        assertTrue(snippet.contains("الإدارة"))
    }

    @Test
    fun checklistOrdering_checkAllAndSortActiveAlphabetically() {
        val items = listOf(
            ChecklistItemEntity(id = "1", noteId = "n", text = "Zebra", isChecked = false, position = 0),
            ChecklistItemEntity(id = "2", noteId = "n", text = "Apple", isChecked = false, position = 1),
            ChecklistItemEntity(id = "3", noteId = "n", text = "Done", isChecked = true, position = 2)
        )
        val sorted = ChecklistOrdering.sortActiveAlphabetically(items)
        assertEquals(listOf("Apple", "Zebra", "Done"), sorted.map { it.text })

        val checked = ChecklistOrdering.checkAll(items)
        assertTrue(checked.all { it.isChecked })
    }

    @Test
    fun noteRevisionHelper_computeDiffCountsAddedAndRemoved() {
        val oldText = "line one\nline two\nline three"
        val newText = "line one\nline TWO\nline three\nline four"
        val diff = NoteRevisionHelper.computeDiff(oldText, newText)
        assertEquals(2, diff.addedCount)
        assertEquals(1, diff.removedCount)
        assertTrue(diff.lines.any { it.kind == NoteRevisionHelper.DiffLineKind.ADDED && it.text == "line four" })
        assertTrue(diff.lines.any { it.kind == NoteRevisionHelper.DiffLineKind.REMOVED && it.text == "line two" })
    }

    @Test
    fun markdownExporter_formatsTitleLabelsAndChecklist() {
        val entry = NoteWithDetails(
            note = NoteEntity(
                id = "n1",
                title = "Trip Prep",
                type = NoteType.CHECKLIST,
                updatedAtMs = 1_700_000_000_000L
            ),
            checklistItems = listOf(
                ChecklistItemEntity(id = "c1", noteId = "n1", text = "Passport", isChecked = false, position = 0),
                ChecklistItemEntity(id = "c2", noteId = "n1", text = "Charger", isChecked = true, position = 1, indentLevel = 1)
            ),
            labels = listOf(LabelEntity(id = "l1", name = "Travel"))
        )
        val md = NoteMarkdownExporter.formatAsMarkdown(entry)
        assertTrue(md.startsWith("# Trip Prep"))
        assertTrue(md.contains("labels: Travel"))
        assertTrue(md.contains("- [ ] Passport"))
        assertTrue(md.contains("  - [x] Charger"))
    }
}
