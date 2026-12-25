package com.sahl.notes.domain

import com.sahl.notes.data.ChecklistItemEntity
import com.sahl.notes.data.LabelEntity
import com.sahl.notes.data.NoteEntity
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.NoteWithDetails
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArabicSearchNormalizerTest {

    @Test
    fun normalizesAlefTehMarbutaAlefMaksuraAndTashkeel() {
        assertEquals("احمد", ArabicSearchNormalizer.normalize("أحمد"))
        assertEquals("اسلام", ArabicSearchNormalizer.normalize("إسلام"))
        assertEquals("امال", ArabicSearchNormalizer.normalize("آمال"))
        assertEquals("مكتبه", ArabicSearchNormalizer.normalize("مكتبة"))
        assertEquals("مستشفي", ArabicSearchNormalizer.normalize("مستشفى"))
        assertEquals(
            "قيدوا العلم بالكتابه",
            ArabicSearchNormalizer.normalize("قَيِّدُوا الْعِلْمَ بِالْكِتَابَةِ")
        )
        assertEquals("كتاب", ArabicSearchNormalizer.normalize("كـتــاب"))
    }

    @Test
    fun matchesArabicVariantsBidirectionally() {
        assertTrue(ArabicSearchNormalizer.matches("زيارة أحمد إلى مكتبة المدينة", "احمد"))
        assertTrue(ArabicSearchNormalizer.matches("زيارة احمد الي مكتبه المدينه", "أحمد"))
        assertTrue(ArabicSearchNormalizer.matches("مكتبة المسجد", "مكتبه"))
        assertTrue(ArabicSearchNormalizer.matches("مكتبه المسجد", "مكتبة"))
        assertTrue(ArabicSearchNormalizer.matches("موعد المستشفى", "مستشفي"))
        assertFalse(ArabicSearchNormalizer.matches("ملاحظة بسيطة", "مكتبة"))
    }

    @Test
    fun matchesNoteAcrossTitleBodyChecklistAndActiveLabelsOnly() {
        val note = NoteWithDetails(
            note = NoteEntity(
                id = "n1",
                title = "اجتماع أحمد",
                body = "مراجعة خطة Project Alpha",
                type = NoteType.CHECKLIST
            ),
            checklistItems = listOf(
                ChecklistItemEntity(id = "c1", noteId = "n1", text = "شراء كتب من المكتبة", position = 0),
                ChecklistItemEntity(id = "c2", noteId = "n1", text = "حجز المستشفى", position = 1)
            ),
            labels = listOf(
                LabelEntity(id = "l1", name = "إدارة", deleted = false),
                LabelEntity(id = "l2", name = "محذوف", deleted = true)
            )
        )

        assertTrue(ArabicSearchNormalizer.matchesNote(note, "احمد مكتبه"))
        assertTrue(ArabicSearchNormalizer.matchesNote(note, "اداره alpha"))
        assertTrue(ArabicSearchNormalizer.matchesNote(note, "مستشفي"))
        assertTrue(ArabicSearchNormalizer.matchesNote(note, "   "))
        // Deleted tombstone labels must not match search
        assertFalse(ArabicSearchNormalizer.matchesNote(note, "محذوف"))
    }
}
