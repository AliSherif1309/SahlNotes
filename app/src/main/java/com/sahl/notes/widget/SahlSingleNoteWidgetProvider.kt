package com.sahl.notes.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.sahl.notes.MainActivity
import com.sahl.notes.R
import com.sahl.notes.SahlNotesApp
import com.sahl.notes.data.AppPrefs
import com.sahl.notes.data.NoteType
import com.sahl.notes.domain.RichNoteParser
import com.sahl.notes.notifications.SahlNotif
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Interactive Single-Note Home Screen Widget: pins one chosen note or checklist to the launcher
 * with live checkable checkboxes directly on the home screen.
 */
class SahlSingleNoteWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                refreshWidgetsNow(appContext, appWidgetManager, appWidgetIds)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { AppPrefs.clearSingleWidgetNoteId(context, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE_ITEM) {
            val noteId = intent.getStringExtra(EXTRA_NOTE_ID).orEmpty()
            val itemId = intent.getStringExtra(EXTRA_ITEM_ID).orEmpty()
            if (noteId.isNotEmpty() && itemId.isNotEmpty()) {
                val pending = goAsync()
                val appContext = context.applicationContext
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val app = appContext as? SahlNotesApp
                        app?.repository?.toggleChecklistItem(noteId, itemId)
                        refreshAllNow(appContext)
                        SahlNotesWidgetProvider.refreshAllNow(appContext)
                    } finally {
                        pending.finish()
                    }
                }
            }
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_TOGGLE_ITEM = "com.sahl.notes.widget.SINGLE_TOGGLE_ITEM"
        const val EXTRA_NOTE_ID = "extra_note_id"
        const val EXTRA_ITEM_ID = "extra_item_id"

        private fun widgetIds(context: Context, manager: AppWidgetManager): IntArray =
            manager.getAppWidgetIds(ComponentName(context, SahlSingleNoteWidgetProvider::class.java))

        suspend fun refreshAllNow(context: Context) {
            val appContext = context.applicationContext
            val manager = runCatching { AppWidgetManager.getInstance(appContext) }.getOrNull() ?: return
            val ids = widgetIds(appContext, manager)
            if (ids.isEmpty()) return
            refreshWidgetsNow(appContext, manager, ids)
        }

        @Suppress("DEPRECATION")
        suspend fun refreshWidgetNow(context: Context, widgetId: Int) {
            val appContext = context.applicationContext
            val manager = runCatching { AppWidgetManager.getInstance(appContext) }.getOrNull() ?: return
            refreshWidgetsNow(appContext, manager, intArrayOf(widgetId))
        }

        @Suppress("DEPRECATION")
        private suspend fun refreshWidgetsNow(
            context: Context,
            manager: AppWidgetManager,
            ids: IntArray
        ) {
            if (ids.isEmpty()) return
            val app = context.applicationContext as? SahlNotesApp ?: return
            val localized = AppPrefs.wrapContext(context)
            ids.forEach { widgetId ->
                val noteId = AppPrefs.getSingleWidgetNoteId(context, widgetId)
                val entry = if (noteId != null) {
                    runCatching { app.repository.getRawStoredNoteById(noteId) }.getOrNull()
                } else {
                    null
                }
                val isRtl = localized.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
                val openIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    if (entry != null && !entry.note.deleted) {
                        putExtra(SahlNotif.EXTRA_OPEN_NOTE_ID, entry.note.id)
                    }
                }
                val openPi = PendingIntent.getActivity(
                    context,
                    90_000 + widgetId,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val views = RemoteViews(context.packageName, R.layout.widget_single_note).apply {
                    setInt(
                        R.id.widget_single_root,
                        "setLayoutDirection",
                        if (isRtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
                    )
                    setOnClickPendingIntent(R.id.widget_single_header, openPi)

                    if (entry == null || entry.note.deleted || entry.note.isTrashed) {
                        setTextViewText(R.id.widget_single_title, localized.getString(R.string.app_name))
                        setViewVisibility(R.id.widget_single_checklist, View.GONE)
                        setViewVisibility(R.id.widget_single_body, View.VISIBLE)
                        setTextViewText(R.id.widget_single_body, localized.getString(R.string.widget_single_not_found))
                        setOnClickPendingIntent(R.id.widget_single_body, openPi)
                    } else if (entry.note.isLocked) {
                        setTextViewText(
                            R.id.widget_single_title,
                            entry.note.title.ifBlank { localized.getString(R.string.locked_note_title_fallback) }
                        )
                        setViewVisibility(R.id.widget_single_checklist, View.GONE)
                        setViewVisibility(R.id.widget_single_body, View.VISIBLE)
                        setTextViewText(R.id.widget_single_body, localized.getString(R.string.locked_note_hidden_preview))
                        setOnClickPendingIntent(R.id.widget_single_body, openPi)
                    } else if (entry.note.type == NoteType.CHECKLIST) {
                        setTextViewText(
                            R.id.widget_single_title,
                            entry.note.title.ifBlank { localized.getString(R.string.new_checklist) }
                        )
                        setViewVisibility(R.id.widget_single_body, View.GONE)
                        setViewVisibility(R.id.widget_single_checklist, View.VISIBLE)

                        val toggleTemplate = Intent(context, SahlSingleNoteWidgetProvider::class.java).apply {
                            action = ACTION_TOGGLE_ITEM
                        }
                        val mutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                        val togglePi = PendingIntent.getBroadcast(
                            context,
                            92_000 + widgetId,
                            toggleTemplate,
                            PendingIntent.FLAG_UPDATE_CURRENT or mutableFlag
                        )
                        setPendingIntentTemplate(R.id.widget_single_checklist, togglePi)

                        val serviceIntent = Intent(context, SahlSingleNoteWidgetService::class.java).apply {
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                            data = Uri.parse("sahlnotes://singlewidget/$widgetId")
                        }
                        setRemoteAdapter(R.id.widget_single_checklist, serviceIntent)
                    } else {
                        setTextViewText(
                            R.id.widget_single_title,
                            entry.note.title.ifBlank { localized.getString(R.string.untitled_note) }
                        )
                        setViewVisibility(R.id.widget_single_checklist, View.GONE)
                        setViewVisibility(R.id.widget_single_body, View.VISIBLE)
                        val bodyPreview = RichNoteParser.stripMarkdownForPreview(entry.note.body)
                        setTextViewText(
                            R.id.widget_single_body,
                            bodyPreview.ifBlank { localized.getString(R.string.body_placeholder) }
                        )
                        setOnClickPendingIntent(R.id.widget_single_body, openPi)
                    }
                }
                manager.updateAppWidget(widgetId, views)
            }
            manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_single_checklist)
        }
    }
}
