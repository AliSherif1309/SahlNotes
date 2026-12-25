package com.sahl.notes.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.sahl.notes.MainActivity
import com.sahl.notes.R
import com.sahl.notes.data.AppPrefs
import com.sahl.notes.data.NoteWithDetails
import com.sahl.notes.data.SahlNotesRepository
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
    const val EXTRA_QUICK_CREATE = "com.sahl.notes.extra.QUICK_CREATE"
    const val QUICK_CREATE_NOTE = "note"
    const val QUICK_CREATE_CHECKLIST = "checklist"
    const val QUICK_CREATE_VOICE = "voice"
    const val QUICK_CREATE_CAMERA_OCR = "camera_ocr"
    const val KEY_QUICK_NOTE_REPLY = "com.sahl.notes.key.QUICK_NOTE_REPLY"
    const val STICKY_QUICK_ADD_ID = 59_999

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
        val localized = AppPrefs.wrapContext(context)
        val title = entry.note.title.ifBlank { localized.getString(R.string.untitled_note) }
        val lockedPlaceholder = localized.getString(R.string.locked_note_notif_preview)
        val compactBody = if (entry.note.isLocked) lockedPlaceholder else ReminderLogic.formatPreviewLines(entry, maxLines = 2)
        val expandedBody = if (entry.note.isLocked) lockedPlaceholder else ReminderLogic.formatPreviewLines(entry, maxLines = 4)
        val badge = localized.getString(R.string.notif_badge_reminder)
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
        val localized = AppPrefs.wrapContext(context)
        val title = entry.note.title.ifBlank { localized.getString(R.string.untitled_note) }
        val lockedPlaceholder = localized.getString(R.string.locked_note_notif_preview)
        val compactBody = if (entry.note.isLocked) lockedPlaceholder else ReminderLogic.formatPreviewLines(entry, maxLines = 2)
        val expandedBody = if (entry.note.isLocked) lockedPlaceholder else ReminderLogic.formatPreviewLines(entry, maxLines = 4)
        val badge = localized.getString(R.string.notif_badge_pinned)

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

    fun cancelStickyQuickAdd(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.cancel(STICKY_QUICK_ADD_ID)
    }

    suspend fun refreshStickyQuickAdd(
        context: Context,
        repository: SahlNotesRepository,
        justSavedMessage: String? = null
    ) {
        if (!AppPrefs.isStickyQuickAddEnabled(context)) {
            cancelStickyQuickAdd(context)
            return
        }
        val active = repository.getActiveNotesSnapshot()
        val latest = active.maxByOrNull { it.note.updatedAtMs }
        val pinnedCount = active.count { it.note.isPinned }
        postStickyQuickAdd(
            context = context,
            latestNote = latest,
            activeCount = active.size,
            pinnedCount = pinnedCount,
            justSavedMessage = justSavedMessage
        )
    }

    fun postStickyQuickAdd(
        context: Context,
        latestNote: NoteWithDetails?,
        activeCount: Int,
        pinnedCount: Int,
        justSavedMessage: String? = null
    ) {
        ensureChannels(context)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val localized = AppPrefs.wrapContext(context)
        val badge = localized.getString(R.string.notif_sticky_badge)
        val meta = when {
            !justSavedMessage.isNullOrBlank() -> justSavedMessage
            pinnedCount > 0 -> localized.getString(R.string.notif_sticky_summary_pinned_fmt, pinnedCount, activeCount)
            activeCount > 0 -> localized.getString(R.string.notif_sticky_summary_notes_fmt, activeCount)
            else -> localized.getString(R.string.app_name)
        }

        val title: String
        val compactBody: String
        val expandedBody: String
        if (latestNote != null) {
            val rawTitle = latestNote.note.title.trim()
            if (latestNote.note.isLocked) {
                title = rawTitle.ifEmpty { localized.getString(R.string.locked_note_title_fallback) }
                compactBody = localized.getString(R.string.locked_note_notif_preview)
                expandedBody = compactBody
            } else {
                val preview2 = ReminderLogic.formatPreviewLines(latestNote, maxLines = 2)
                val preview4 = ReminderLogic.formatPreviewLines(latestNote, maxLines = 4)
                if (rawTitle.isNotEmpty()) {
                    title = rawTitle
                    compactBody = preview2
                    expandedBody = preview4
                } else {
                    val lines = preview4.lines().filter { it.isNotBlank() }
                    title = lines.firstOrNull() ?: localized.getString(R.string.untitled_note)
                    compactBody = lines.drop(1).take(1).joinToString("\n")
                    expandedBody = lines.drop(1).take(3).joinToString("\n")
                }
            }
        } else {
            title = localized.getString(R.string.notif_sticky_empty_title)
            compactBody = localized.getString(R.string.notif_sticky_empty_body)
            expandedBody = compactBody
        }

        val remoteInput = RemoteInput.Builder(KEY_QUICK_NOTE_REPLY)
            .setLabel(localized.getString(R.string.notif_quick_note_hint))
            .build()
        val quickNoteAction = Notification.Action.Builder(
            null,
            localized.getString(R.string.notif_action_quick_note),
            quickNoteReplyPendingIntent(context)
        )
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(false)
            .build()

        val checklistAction = Notification.Action.Builder(
            null,
            localized.getString(R.string.notif_action_quick_checklist),
            quickCreatePendingIntent(context, QUICK_CREATE_CHECKLIST, STICKY_QUICK_ADD_ID + 2)
        ).build()

        val openAction = Notification.Action.Builder(
            null,
            localized.getString(R.string.notif_action_open_app),
            openAppPendingIntent(context, STICKY_QUICK_ADD_ID + 3)
        ).build()

        val tapIntent = if (latestNote != null) {
            openNotePendingIntent(context, latestNote.note.id, STICKY_QUICK_ADD_ID)
        } else {
            openAppPendingIntent(context, STICKY_QUICK_ADD_ID)
        }

        fun baseBuilder(): Notification.Builder =
            Notification.Builder(context, CHANNEL_PINNED)
                .setSmallIcon(R.drawable.ic_sahl_notif)
                .setColor(EMERALD_COLOR)
                .setContentTitle(title)
                .setContentText(compactBody.ifBlank { meta })
                .setContentIntent(tapIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setCategory(Notification.CATEGORY_STATUS)
                .addAction(quickNoteAction)
                .addAction(checklistAction)
                .addAction(openAction)

        notifySafe(
            nm = nm,
            id = STICKY_QUICK_ADD_ID,
            decorated = {
                baseBuilder()
                    .setStyle(Notification.DecoratedCustomViewStyle())
                    .setCustomContentView(
                        buildRemoteViews(localized, R.layout.sahl_notif_note_compact, badge, meta, title, compactBody)
                    )
                    .setCustomBigContentView(
                        buildRemoteViews(localized, R.layout.sahl_notif_note_expanded, badge, meta, title, expandedBody)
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

    private fun openAppPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun quickCreatePendingIntent(context: Context, mode: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_QUICK_CREATE, mode)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun quickNoteReplyPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_QUICK_NOTE_REPLY
        }
        val mutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        return PendingIntent.getBroadcast(
            context,
            STICKY_QUICK_ADD_ID + 1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or mutableFlag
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
