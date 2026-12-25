package com.sahl.notes.domain

import com.sahl.notes.data.NoteEntity
import com.sahl.notes.data.NoteWithDetails
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RichNoteParserTest {

    @Test
    fun extractsEnglishAndArabicHashtagsWhileIgnoringUrlFragments() {
        val text = "Plan #Travel_2026 and #سفر plus see https://example.com/page#anchor and #travel_2026 again (#ملاحظة)"
        val detected = RichNoteParser.extractHashtags(text)
        assertEquals(listOf("Travel_2026", "سفر", "travel_2026", "ملاحظة"), detected.map { it.tag })

        val unique = RichNoteParser.extractUniqueHashtags(text)
        assertEquals(listOf("Travel_2026", "سفر", "ملاحظة"), unique)
    }

    @Test
    fun extractsWikiLinksAndFindsTargetWithArabicNormalization() {
        val body = "Check [[خطة السفر]] and [[Project Alpha]] before tomorrow."
        val links = RichNoteParser.extractWikiLinks(body)
        assertEquals(listOf("خطة السفر", "Project Alpha"), links.map { it.targetTitle })

        val note1 = NoteWithDetails(
            note = NoteEntity(id = "n1", title = "خطة السفر", body = "Details")
        )
        val note2 = NoteWithDetails(
            note = NoteEntity(id = "n2", title = "Project Alpha", body = "Specs")
        )
        val current = NoteWithDetails(
            note = NoteEntity(id = "n0", title = "Index", body = body)
        )

        // Matches Arabic normalization (ة -> ه)
        val matchedArabic = RichNoteParser.findLinkedNote("خطه السفر", listOf(current, note1, note2), excludeNoteId = "n0")
        assertNotNull(matchedArabic)
        assertEquals("n1", matchedArabic!!.note.id)

        val matchedEn = RichNoteParser.findLinkedNote("project alpha", listOf(current, note1, note2), excludeNoteId = "n0")
        assertNotNull(matchedEn)
        assertEquals("n2", matchedEn!!.note.id)

        assertNull(RichNoteParser.findLinkedNote("Nonexistent", listOf(current, note1, note2)))
    }

    @Test
    fun parsesLightweightMarkdownBlocksAndInlineSpans() {
        val md = """
            ## Meeting Agenda
            - Review **v0.4.0** with *team* and `Room`
            - [x] Ship release
            1. Link to [[Roadmap]] #work
        """.trimIndent()

        val blocks = RichNoteParser.parseBlocks(md)
        assertEquals(4, blocks.size)
        assertTrue(blocks[0] is MarkdownBlock.Heading)
        assertEquals(2, (blocks[0] as MarkdownBlock.Heading).level)
        assertTrue(blocks[1] is MarkdownBlock.BulletItem)
        assertTrue(blocks[2] is MarkdownBlock.TaskItem)
        assertTrue((blocks[2] as MarkdownBlock.TaskItem).checked)
        assertTrue(blocks[3] is MarkdownBlock.NumberedItem)

        val inlineBullet = RichNoteParser.parseInline((blocks[1] as MarkdownBlock.BulletItem).text)
        assertTrue(inlineBullet.any { it is InlineSpan.Bold && it.text == "v0.4.0" })
        assertTrue(inlineBullet.any { it is InlineSpan.Italic && it.text == "team" })
        assertTrue(inlineBullet.any { it is InlineSpan.Code && it.text == "Room" })

        val inlineNum = RichNoteParser.parseInline((blocks[3] as MarkdownBlock.NumberedItem).text)
        assertTrue(inlineNum.any { it is InlineSpan.WikiLink && it.targetTitle == "Roadmap" })
        assertTrue(inlineNum.any { it is InlineSpan.Hashtag && it.tag == "work" })
    }
}
