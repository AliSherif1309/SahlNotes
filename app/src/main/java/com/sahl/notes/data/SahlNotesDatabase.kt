package com.sahl.notes.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

class NoteTypeConverters {
    @TypeConverter
    fun fromNoteType(type: NoteType): String = type.name

    @TypeConverter
    fun toNoteType(raw: String?): NoteType = NoteType.fromString(raw)

    @TypeConverter
    fun fromReminderRepeat(repeat: ReminderRepeat): String = repeat.name

    @TypeConverter
    fun toReminderRepeat(raw: String?): ReminderRepeat = ReminderRepeat.fromString(raw)

    @TypeConverter
    fun fromAttachmentKind(kind: AttachmentKind): String = kind.name

    @TypeConverter
    fun toAttachmentKind(raw: String?): AttachmentKind = AttachmentKind.fromString(raw)
}

@Database(
    entities = [
        NoteEntity::class,
        ChecklistItemEntity::class,
        NoteAttachmentEntity::class,
        LabelEntity::class,
        NoteLabelCrossRef::class,
        NoteRevisionEntity::class,
        CustomTemplateEntity::class,
        SyncConflictEntity::class,
        NoteSearchFtsEntity::class
    ],
    version = 4,
    exportSchema = false
)
@TypeConverters(NoteTypeConverters::class)
abstract class SahlNotesDatabase : RoomDatabase() {
    abstract fun dao(): SahlNotesDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN reminderAtMs INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE notes ADD COLUMN reminderRepeat TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE notes ADD COLUMN isPinnedToShade INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `note_attachments` (
                        `id` TEXT NOT NULL,
                        `noteId` TEXT NOT NULL,
                        `kind` TEXT NOT NULL,
                        `localPath` TEXT NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `transcript` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`noteId`) REFERENCES `notes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_attachments_noteId` ON `note_attachments` (`noteId`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN isLocked INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `note_revisions` (
                        `id` TEXT NOT NULL,
                        `noteId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `checklistJson` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`noteId`) REFERENCES `notes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_note_revisions_noteId_createdAtMs` ON `note_revisions` (`noteId`, `createdAtMs`)"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN ocrIndex TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE checklist_items ADD COLUMN indentLevel INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE note_attachments ADD COLUMN markersJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_templates` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `colorKey` TEXT NOT NULL,
                        `checklistJson` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sync_conflicts` (
                        `id` TEXT NOT NULL,
                        `noteId` TEXT NOT NULL,
                        `source` TEXT NOT NULL,
                        `localTitle` TEXT NOT NULL,
                        `localBody` TEXT NOT NULL,
                        `localType` TEXT NOT NULL,
                        `localChecklistJson` TEXT NOT NULL,
                        `localUpdatedAtMs` INTEGER NOT NULL,
                        `remoteTitle` TEXT NOT NULL,
                        `remoteBody` TEXT NOT NULL,
                        `remoteType` TEXT NOT NULL,
                        `remoteChecklistJson` TEXT NOT NULL,
                        `remoteColorKey` TEXT NOT NULL,
                        `remoteUpdatedAtMs` INTEGER NOT NULL,
                        `detectedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sync_conflicts_noteId` ON `sync_conflicts` (`noteId`)")
                db.execSQL(
                    """
                    CREATE VIRTUAL TABLE IF NOT EXISTS `note_search_fts` USING FTS4(
                        `noteId` TEXT NOT NULL,
                        `normalizedText` TEXT NOT NULL,
                        tokenize=unicode61
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var instance: SahlNotesDatabase? = null

        fun getInstance(context: Context): SahlNotesDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SahlNotesDatabase::class.java,
                    "sahl_notes.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { instance = it }
            }
    }
}
