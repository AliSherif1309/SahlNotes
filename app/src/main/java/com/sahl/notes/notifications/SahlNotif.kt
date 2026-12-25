package com.sahl.notes.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.view.View
import android.widget.RemoteViews
import com.sahl.notes.MainActivity
import com.sahl.notes.R
import com.sahl.notes.data.NoteWithDetails
import com.sahl.notes.domain.ReminderLogic
import java.text.DateFormat
import java.util.Date

/**
 * SahlAdhan-style custom notifications for SahlNotes:
 * - Channel 1: sahl_notes_reminders (IMPORTANCE_HIGH, default sound + subtle vibration)
 * - Channel 2: sahl_notes_pinned (IMPORTANCE_LOW, completely silent for pinned shade notes)
 * Uses 78x78 ic_sahl_notif seal + DecoratedCustomViewStyle emerald/gold card + native action pills.
 */
object SahlNotif {
    const val CHANNEL_REMINDERS = "sahl_notes_reminders"
    const val CHANNEL_PINNED = "sahl_notes_pinned"
    const val EMERALD_COLOR = 0xFF0B5D4B.toInt()
    const val EXTRA_OPEN_NOTE_ID = "com.sahl.notes.extra.OPEN_NOTE_ID"

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            context.getString(R.string.notif_channel_reminders_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_reminders_desc)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 140L, 90L, 140L)
            val defaultSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            setSound(defaultSound, attrs)
        }

        val pinnedChannel = NotificationChannel(
            CHANNEL_PINNED,
            context.getString(R.string.notif_channel_pinned_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notif_channel_pinned_desc)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }

        nm.createNotificationChannel(reminderChannel)
        nm.createNotificationChannel(pinnedChannel)
    }

    fun postReminder(context: Context, entry: NoteWithDetails) {
        ensureChannels(context)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val noteId = entry.note.id
        val notifId = ReminderLogic.reminderNotificationId(noteId)
        val title = entry.note.title.ifBlank { context.getString(R.string.untitled_note) }
        val compactBody = ReminderLogic.formatPreviewLines(entry, maxLines = 2)
        val expandedBody = ReminderLogic.formatPreviewLines(entry, maxLines = 4)
        val badge = context.getString(R.string.notif_badge_reminder)
        val timeText = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date())

        val openIntent = openNotePendingIntent(context, noteId, notifId)
        val archiveAction = Notification.Action.Builder(
            null,
            context.getString(R.string.notif_action_done_archive),
            actionPendingIntent(context, NotificationActionReceiver.ACTION_ARCHIVE, noteId, notifId + 1)
        ).build()
        val snoozeAction = Notification.Action.Builder(
            null,
            context.getString(R.string.notif_action_snooze_30m),
            actionPendingIntent(context, NotificationActionReceiver.ACTION_SNOOZE_30M, noteId, notifId + 2)
        ).build()
        val pinAction = Notification.Action.Builder(
            null,
            context.getString(R.string.notif_action_pin_to_shade),
            actionPendingIntent(context, NotificationActionReceiver.ACTION_PIN_TO_SHADE, noteId, notifId + 3)
        ).build()

        fun baseBuilder(): Notification.Builder =
            Notification.Builder(context, CHANNEL_REMINDERS)
                .setSmallIcon(R.drawable.ic_sahl_notif)
                .setColor(EMERALD_COLOR)
                .setContentTitle(title)
                .setContentText(compactBody.ifBlank { badge })
                .setContentIntent(openIntent)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_REMINDER)
                .addAction(archiveAction)
                .addAction(snoozeAction)
                .addAction(pinAction)

        notifySafe(
            nm = nm,
            id = notifId,
            decorated = {
                baseBuilder()
                    .setStyle(Notification.DecoratedCustomViewStyle())
                    .setCustomContentView(
                        buildRemoteViews(context, R.layout.sahl_notif_note_compact, badge, timeText, title, compactBody)
                    )
                    .setCustomBigContentView(
                        buildRemoteViews(context, R.layout.sahl_notif_note_expanded, badge, timeText, title, expandedBody)
                    )
                    .build()
            },
            fallback = {
                baseBuilder()
                    .setStyle(Notification.BigTextStyle().bigText(expandedBody.ifBlank { title }))
                    .build()
            }
        )
    }

    fun postPinnedToShade(context: Context, entry: NoteWithDetails) {
        ensureChannels(context)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val noteId = entry.note.id
        val notifId = ReminderLogic.pinnedNotificationId(noteId)
        val title = entry.note.title.ifBlank { context.getString(R.string.untitled_note) }
        val compactBody = ReminderLogic.formatPreviewLines(entry, maxLines = 2)
        val expandedBody = ReminderLogic.formatPreviewLines(entry, maxLines = 4)
        val badge = context.getString(R.string.notif_badge_pinned)

        val openIntent = openNotePendingIntent(context, noteId, notifId)
        val archiveAction = Notification.Action.Builder(
            null,
            context.getString(R.string.notif_action_done_archive),
            actionPendingIntent(context, NotificationActionReceiver.ACTION_ARCHIVE, noteId, notifId + 1)
        ).build()
        val unpinAction = Notification.Action.Builder(
            null,
            context.getString(R.string.notif_action_unpin_shade),
            actionPendingIntent(context, NotificationActionReceiver.ACTION_UNPIN_SHADE, noteId, notifId + 2)
        ).build()

        fun baseBuilder(): Notification.Builder =
            Notification.Builder(context, CHANNEL_PINNED)
                .setSmallIcon(R.drawable.ic_sahl_notif)
                .setColor(EMERALD_COLOR)
                .setContentTitle(title)
                .setContentText(compactBody.ifBlank { badge })
                .setContentIntent(openIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .addAction(archiveAction)
                .addAction(unpinAction)

        notifySafe(
            nm = nm,
            id = notifId,
            decorated = {
                baseBuilder()
                    .setStyle(Notification.DecoratedCustomViewStyle())
                    .setCustomContentView(
                        buildRemoteViews(context, R.layout.sahl_notif_note_compact, badge, "", title, compactBody)
                    )
                    .setCustomBigContentView(
                        buildRemoteViews(context, R.layout.sahl_notif_note_expanded, badge, "", title, expandedBody)
                    )
                    .build()
            },
            fallback = {
                baseBuilder()
                    .setStyle(Notification.BigTextStyle().bigText(expandedBody.ifBlank { title }))
                    .build()
            }
        )
    }

    fun cancelReminder(context: Context, noteId: String) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.cancel(ReminderLogic.reminderNotificationId(noteId))
    }

    fun cancelPinnedToShade(context: Context, noteId: String) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.cancel(ReminderLogic.pinnedNotificationId(noteId))
    }

    fun cancelAllForNote(context: Context, noteId: String) {
        cancelReminder(context, noteId)
        cancelPinnedToShade(context, noteId)
    }

    private fun buildRemoteViews(
        context: Context,
        layoutRes: Int,
        badge: String,
        meta: String,
        title: String,
        body: String
    ): RemoteViews {
        val rv = RemoteViews(context.packageName, layoutRes)
        rv.setTextViewText(R.id.notif_badge, badge)
        rv.setTextViewText(R.id.notif_meta, meta)
        rv.setViewVisibility(R.id.notif_meta, if (meta.isBlank()) View.GONE else View.VISIBLE)
        rv.setTextViewText(R.id.notif_title, title)
        if (body.isBlank()) {
            rv.setViewVisibility(R.id.notif_body, View.GONE)
        } else {
            rv.setViewVisibility(R.id.notif_body, View.VISIBLE)
            rv.setTextViewText(R.id.notif_body, body)
        }
        return rv
    }

    private fun openNotePendingIntent(context: Context, noteId: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_NOTE_ID, noteId)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun actionPendingIntent(
        context: Context,
        action: String,
        noteId: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            putExtra(NotificationActionReceiver.EXTRA_NOTE_ID, noteId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun notifySafe(
        nm: NotificationManager,
        id: Int,
        decorated: () -> Notification,
        fallback: () -> Notification
    ) {
        val posted = runCatching { nm.notify(id, decorated()) }
        if (posted.isFailure) {
            runCatching { nm.notify(id, fallback()) }
        }
    }
}
