package com.sahl.notes.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class NoteTypeConverters {
    @TypeConverter
    fun fromNoteType(type: NoteType): String = type.name

    @TypeConverter
    fun toNoteType(raw: String?): NoteType = NoteType.fromString(raw)
}

@Database(
    entities = [
        NoteEntity::class,
        ChecklistItemEntity::class,
        LabelEntity::class,
        NoteLabelCrossRef::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(NoteTypeConverters::class)
abstract class SahlNotesDatabase : RoomDatabase() {
    abstract fun dao(): SahlNotesDao

    companion object {
        @Volatile
        private var instance: SahlNotesDatabase? = null

        fun getInstance(context: Context): SahlNotesDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SahlNotesDatabase::class.java,
                    "sahl_notes.db"
                ).build().also { instance = it }
            }
    }
}
