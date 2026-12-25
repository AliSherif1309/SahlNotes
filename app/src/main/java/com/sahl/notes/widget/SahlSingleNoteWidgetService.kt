package com.sahl.notes.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.sahl.notes.R
import com.sahl.notes.SahlNotesApp
import com.sahl.notes.data.AppPrefs
import com.sahl.notes.data.ChecklistItemEntity
import com.sahl.notes.domain.ChecklistOrdering
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class SahlSingleNoteWidgetService : RemoteViewsService() {

    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val widgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        return SingleChecklistFactory(applicationContext, widgetId)
    }

    private class SingleChecklistFactory(
        private val appContext: Context,
        private val widgetId: Int
    ) : RemoteViewsFactory {
        @Volatile
        private var noteId: String = ""

        @Volatile
        private var items: List<ChecklistItemEntity> = emptyList()

        override fun onCreate() = Unit

        override fun onDataSetChanged() {
            val targetId = AppPrefs.getSingleWidgetNoteId(appContext, widgetId).orEmpty()
            noteId = targetId
            val app = appContext.applicationContext as? SahlNotesApp ?: return
            if (targetId.isEmpty()) {
                items = emptyList()
                return
            }
            items = runCatching {
                runBlocking(Dispatchers.IO) {
                    val entry = app.repository.getRawStoredNoteById(targetId)
                    if (entry == null || entry.note.deleted || entry.note.isLocked) {
                        emptyList()
                    } else {
                        val grouped = ChecklistOrdering.group(entry.checklistItems)
                        (grouped.active + grouped.completed).filter { it.text.isNotBlank() }
                    }
                }
            }.getOrDefault(emptyList())
        }

        override fun onDestroy() {
            items = emptyList()
        }

        override fun getCount(): Int = items.size

        override fun getViewTypeCount(): Int = 1

        override fun hasStableIds(): Boolean = false

        override fun getItemId(position: Int): Long = position.toLong()

        override fun getLoadingView(): RemoteViews? = null

        override fun getViewAt(position: Int): RemoteViews? {
            val item = items.getOrNull(position) ?: return null
            val prefix = if (item.indentLevel > 0) "  " else ""
            val checkSymbol = if (item.isChecked) "☑" else "☐"
            val fillIn = Intent().apply {
                putExtra(SahlSingleNoteWidgetProvider.EXTRA_NOTE_ID, noteId)
                putExtra(SahlSingleNoteWidgetProvider.EXTRA_ITEM_ID, item.id)
            }
            return RemoteViews(appContext.packageName, R.layout.widget_single_checklist_item).apply {
                setTextViewText(R.id.widget_single_item_check, "$prefix$checkSymbol")
                setTextColor(
                    R.id.widget_single_item_check,
                    if (item.isChecked) 0xFF1E8A70.toInt() else 0xFFE2C25B.toInt()
                )
                setTextViewText(R.id.widget_single_item_text, item.text)
                setTextColor(
                    R.id.widget_single_item_text,
                    if (item.isChecked) 0xFF7B8983.toInt() else 0xFFEDEBE4.toInt()
                )
                setInt(
                    R.id.widget_single_item_text,
                    "setPaintFlags",
                    if (item.isChecked) {
                        Paint.ANTI_ALIAS_FLAG or Paint.STRIKE_THRU_TEXT_FLAG
                    } else {
                        Paint.ANTI_ALIAS_FLAG
                    }
                )
                setOnClickFillInIntent(R.id.widget_single_item_row, fillIn)
            }
        }
    }
}
