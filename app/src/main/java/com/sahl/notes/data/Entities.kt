package com.sahl.notes.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation
import java.util.UUID

enum class NoteType {
    TEXT,
    CHECKLIST;

    companion object {
        fun fromString(raw: String?): NoteType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TEXT
    }
}

enum class ReminderRepeat {
    NONE,
    DAILY,
    WEEKLY,
    MONTHLY;

    companion object {
        fun fromString(raw: String?): ReminderRepeat =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class AttachmentKind {
    IMAGE,
    VOICE;

    companion object {
        fun fromString(raw: String?): AttachmentKind =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: IMAGE
    }
}

enum class NoteColor(
    val key: String,
    val backgroundHex: Long,
    val borderHex: Long,
    val swatchHex: Long
) {
    DEFAULT("default", 0xFF17201D, 0xFF2A3531, 0xFF1E8A70),
    GOLD("gold", 0xFF2B2614, 0xFF5D5127, 0xFF7B6A2E),
    MAROON("maroon", 0xFF2E161B, 0xFF662E3A, 0xFF8A384A),
    NAVY("navy", 0xFF122333, 0xFF274B6E, 0xFF2E618F),
    OLIVE("olive", 0xFF1B2B1E, 0xFF395D40, 0xFF477850),
    PLUM("plum", 0xFF231B2E, 0xFF4D3B66, 0xFF674C8C);

    companion object {
        fun fromKey(key: String?): NoteColor =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: DEFAULT
    }
}

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val body: String = "",
    val type: NoteType = NoteType.TEXT,
    val colorKey: String = NoteColor.DEFAULT.key,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isTrashed: Boolean = false,
    val trashedAtMs: Long? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = createdAtMs,
    val deleted: Boolean = false,
    val reminderAtMs: Long? = null,
    val reminderRepeat: ReminderRepeat = ReminderRepeat.NONE,
    val isPinnedToShade: Boolean = false,
    val isLocked: Boolean = false
)

@Entity(
    tableName = "note_revisions",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["noteId", "createdAtMs"])]
)
data class NoteRevisionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val noteId: String,
    val title: String = "",
    val body: String = "",
    val type: NoteType = NoteType.TEXT,
    val checklistJson: String = "[]",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "checklist_items",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["noteId"])]
)
data class ChecklistItemEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val noteId: String,
    val text: String = "",
    val isChecked: Boolean = false,
    val position: Int = 0,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "note_attachments",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["noteId"])]
)
data class NoteAttachmentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val noteId: String,
    val kind: AttachmentKind,
    val localPath: String,
    val mimeType: String,
    val durationMs: Long = 0L,
    val transcript: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = createdAtMs
)

@Entity(tableName = "labels")
data class LabelEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val deleted: Boolean = false
)

@Entity(
    tableName = "note_label_cross_ref",
    primaryKeys = ["noteId", "labelId"],
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = LabelEntity::class,
            parentColumns = ["id"],
            childColumns = ["labelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["labelId"])]
)
data class NoteLabelCrossRef(
    val noteId: String,
    val labelId: String
)

data class NoteWithDetails(
    @Embedded val note: NoteEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "noteId"
    )
    val checklistItems: List<ChecklistItemEntity> = emptyList(),
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = NoteLabelCrossRef::class,
            parentColumn = "noteId",
            entityColumn = "labelId"
        )
    )
    val labels: List<LabelEntity> = emptyList(),
    @Relation(
        parentColumn = "id",
        entityColumn = "noteId"
    )
    val attachments: List<NoteAttachmentEntity> = emptyList()
) {
    val activeLabels: List<LabelEntity>
        get() = labels.filter { !it.deleted }.sortedBy { it.name.lowercase() }

    val orderedChecklistItems: List<ChecklistItemEntity>
        get() = checklistItems.sortedBy { it.position }

    val imageAttachments: List<NoteAttachmentEntity>
        get() = attachments.filter { it.kind == AttachmentKind.IMAGE }.sortedBy { it.createdAtMs }

    val voiceAttachments: List<NoteAttachmentEntity>
        get() = attachments.filter { it.kind == AttachmentKind.VOICE }.sortedBy { it.createdAtMs }

    val color: NoteColor
        get() = NoteColor.fromKey(note.colorKey)

    fun isEffectivelyEmpty(): Boolean =
        note.title.isBlank() &&
            note.body.isBlank() &&
            checklistItems.none { it.text.isNotBlank() } &&
            attachments.isEmpty() &&
            note.reminderAtMs == null &&
            !note.isPinnedToShade
}
