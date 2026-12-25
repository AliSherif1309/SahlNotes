package com.sahl.notes.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.sahl.notes.R
import com.sahl.notes.data.AppPrefs
import com.sahl.notes.notifications.SahlNotif

/**
 * Slim 1×4 Quick-Capture Home Screen Widget:
 * 4 instant 1-tap actions — New Note, New Checklist, Voice Note, and Camera Document OCR.
 */
class SahlQuickCaptureWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val localized = AppPrefs.wrapContext(context)
        val isRtl = localized.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_quick_capture).apply {
                setInt(
                    R.id.widget_qc_root,
                    "setLayoutDirection",
                    if (isRtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
                )
                setTextViewText(R.id.widget_qc_note_label, localized.getString(R.string.widget_quick_note))
                setTextViewText(R.id.widget_qc_list_label, localized.getString(R.string.widget_quick_checklist))
                setTextViewText(R.id.widget_qc_voice_label, localized.getString(R.string.widget_quick_voice))
                setTextViewText(R.id.widget_qc_ocr_label, localized.getString(R.string.widget_quick_camera_ocr))

                setOnClickPendingIntent(
                    R.id.widget_qc_btn_note,
                    SahlNotif.quickCreatePendingIntent(context, SahlNotif.QUICK_CREATE_NOTE, 95_000 + widgetId)
                )
                setOnClickPendingIntent(
                    R.id.widget_qc_btn_checklist,
                    SahlNotif.quickCreatePendingIntent(context, SahlNotif.QUICK_CREATE_CHECKLIST, 96_000 + widgetId)
                )
                setOnClickPendingIntent(
                    R.id.widget_qc_btn_voice,
                    SahlNotif.quickCreatePendingIntent(context, SahlNotif.QUICK_CREATE_VOICE, 97_000 + widgetId)
                )
                setOnClickPendingIntent(
                    R.id.widget_qc_btn_ocr,
                    SahlNotif.quickCreatePendingIntent(context, SahlNotif.QUICK_CREATE_CAMERA_OCR, 98_000 + widgetId)
                )
            }
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
