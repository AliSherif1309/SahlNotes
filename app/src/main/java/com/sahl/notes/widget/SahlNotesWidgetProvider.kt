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
import com.sahl.notes.notifications.SahlNotif
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Sleek dark-emerald Sahl home screen widget displaying pinned notes + 3 quick-create buttons
 * (Note, Checklist, Voice) using Sahl's emerald/gold palette and EN/AR strings.
 */
class SahlNotesWidgetProvider : AppWidgetProvider() {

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

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_REFRESH) {
            val pending = goAsync()
            val appContext = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    refreshAllNow(appContext)
                } finally {
                    pending.finish()
                }
            }
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_REFRESH = "com.sahl.notes.widget.ACTION_REFRESH"

        private fun widgetIds(context: Context, manager: AppWidgetManager): IntArray =
            manager.getAppWidgetIds(ComponentName(context, SahlNotesWidgetProvider::class.java))

        fun refreshAll(context: Context) {
            val appContext = context.applicationContext
            val manager = runCatching { AppWidgetManager.getInstance(appContext) }.getOrNull() ?: return
            val ids = widgetIds(appContext, manager)
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { refreshWidgetsNow(appContext, manager, ids) }
            }
        }

        suspend fun refreshAllNow(context: Context) {
            val appContext = context.applicationContext
            val manager = runCatching { AppWidgetManager.getInstance(appContext) }.getOrNull() ?: return
            val ids = widgetIds(appContext, manager)
            if (ids.isEmpty()) return
            refreshWidgetsNow(appContext, manager, ids)
        }

        @Suppress("DEPRECATION")
        private suspend fun refreshWidgetsNow(
            context: Context,
            manager: AppWidgetManager,
            ids: IntArray
        ) {
            if (ids.isEmpty()) return
            val app = context.applicationContext as? SahlNotesApp ?: return
            val pinnedCount = runCatching { app.repository.getActivePinnedNotes().size }.getOrDefault(0)
            val localized = AppPrefs.wrapContext(context)
            ids.forEach { widgetId ->
                manager.updateAppWidget(widgetId, buildRemoteViews(context, localized, widgetId, pinnedCount))
            }
            manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_notes_list)
        }

        @Suppress("DEPRECATION")
        internal fun buildRemoteViews(
            context: Context,
            localized: Context,
            widgetId: Int,
            pinnedCount: Int
        ): RemoteViews {
            val isRtl = localized.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val openAppPi = PendingIntent.getActivity(
                context,
                80_000 + widgetId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notePi = SahlNotif.quickCreatePendingIntent(context, SahlNotif.QUICK_CREATE_NOTE, 81_000 + widgetId)
            val checklistPi = SahlNotif.quickCreatePendingIntent(context, SahlNotif.QUICK_CREATE_CHECKLIST, 82_000 + widgetId)
            val voicePi = SahlNotif.quickCreatePendingIntent(context, SahlNotif.QUICK_CREATE_VOICE, 83_000 + widgetId)

            val rowTemplateIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val mutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            val rowTemplatePi = PendingIntent.getActivity(
                context,
                84_000 + widgetId,
                rowTemplateIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or mutableFlag
            )

            val serviceIntent = Intent(context, SahlNotesWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                data = Uri.parse("sahlnotes://widget/$widgetId")
            }

            return RemoteViews(context.packageName, R.layout.widget_notes).apply {
                setInt(
                    R.id.widget_notes_root,
                    "setLayoutDirection",
                    if (isRtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
                )
                setTextViewText(R.id.widget_title, localized.getString(R.string.app_name))
                setTextViewText(
                    R.id.widget_count,
                    localized.getString(R.string.widget_pinned_count_fmt, pinnedCount)
                )
                setTextViewText(R.id.widget_empty, localized.getString(R.string.widget_empty_pinned))

                setContentDescription(R.id.widget_btn_note, localized.getString(R.string.widget_quick_note))
                setContentDescription(R.id.widget_btn_checklist, localized.getString(R.string.widget_quick_checklist))
                setContentDescription(R.id.widget_btn_voice, localized.getString(R.string.widget_quick_voice))

                setOnClickPendingIntent(R.id.widget_header_open, openAppPi)
                setOnClickPendingIntent(R.id.widget_btn_note, notePi)
                setOnClickPendingIntent(R.id.widget_btn_checklist, checklistPi)
                setOnClickPendingIntent(R.id.widget_btn_voice, voicePi)

                setPendingIntentTemplate(R.id.widget_notes_list, rowTemplatePi)
                setRemoteAdapter(R.id.widget_notes_list, serviceIntent)
                setEmptyView(R.id.widget_notes_list, R.id.widget_empty)
            }
        }
    }
}
