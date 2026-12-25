package com.sahl.notes.widget

import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.sahl.notes.R
import com.sahl.notes.SahlNotesApp
import com.sahl.notes.data.AppPrefs
import com.sahl.notes.data.NoteColor
import com.sahl.notes.data.NoteWithDetails
import com.sahl.notes.domain.ReminderLogic
import com.sahl.notes.notifications.SahlNotif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class SahlNotesWidgetService : RemoteViewsService() {

    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        PinnedNotesFactory(applicationContext)

    private class PinnedNotesFactory(private val appContext: Context) : RemoteViewsFactory {
        @Volatile
        private var pinnedNotes: List<NoteWithDetails> = emptyList()
        private var localized: Context = AppPrefs.wrapContext(appContext)

        override fun onCreate() = Unit

        override fun onDataSetChanged() {
            localized = AppPrefs.wrapContext(appContext)
            val app = appContext.applicationContext as? SahlNotesApp ?: return
            pinnedNotes = runCatching {
                runBlocking(Dispatchers.IO) {
                    app.repository.getActivePinnedNotes()
                }
            }.getOrDefault(emptyList())
        }

        override fun onDestroy() {
            pinnedNotes = emptyList()
        }

        override fun getCount(): Int = pinnedNotes.size

        override fun getViewTypeCount(): Int = 1

        override fun hasStableIds(): Boolean = false

        override fun getItemId(position: Int): Long = position.toLong()

        override fun getLoadingView(): RemoteViews? = null

        override fun getViewAt(position: Int): RemoteViews? {
            val entry = pinnedNotes.getOrNull(position) ?: return null
            val rawTitle = entry.note.title.trim()
            val displayTitle: String
            val displayPreview: String
            if (entry.note.isLocked) {
                displayTitle = rawTitle.ifEmpty { localized.getString(R.string.locked_note_title_fallback) }
                displayPreview = localized.getString(R.string.locked_note_hidden_preview)
            } else {
                val preview = ReminderLogic.formatPreviewLines(entry, maxLines = 2)
                if (rawTitle.isNotEmpty()) {
                    displayTitle = rawTitle
                    displayPreview = preview
                } else {
                    val lines = preview.lines().filter { it.isNotBlank() }
                    displayTitle = lines.firstOrNull() ?: localized.getString(R.string.untitled_note)
                    displayPreview = lines.drop(1).joinToString("\n")
                }
            }

            val dotColor = when (val color = NoteColor.fromKey(entry.note.colorKey)) {
                NoteColor.DEFAULT -> 0xFFE5BC54.toInt()
                else -> color.swatchHex.toInt()
            }

            val fillIn = Intent().putExtra(SahlNotif.EXTRA_OPEN_NOTE_ID, entry.note.id)

            return RemoteViews(appContext.packageName, R.layout.widget_note_item).apply {
                setTextViewText(R.id.widget_note_title, displayTitle)
                if (displayPreview.isBlank()) {
                    setViewVisibility(R.id.widget_note_preview, View.GONE)
                } else {
                    setViewVisibility(R.id.widget_note_preview, View.VISIBLE)
                    setTextViewText(R.id.widget_note_preview, displayPreview)
                }
                setInt(R.id.widget_note_color_dot, "setColorFilter", dotColor)
                setOnClickFillInIntent(R.id.widget_note_row, fillIn)
            }
        }
    }
}
