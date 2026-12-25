package com.sahl.notes

import android.app.Application
import com.sahl.notes.data.SahlNotesDatabase
import com.sahl.notes.data.SahlNotesRepository
import com.sahl.notes.media.MediaStorage
import com.sahl.notes.notifications.ReminderScheduler
import com.sahl.notes.notifications.SahlNotif
import com.sahl.notes.ui.theme.ThmanyahFonts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SahlNotesApp : Application() {
    val database: SahlNotesDatabase by lazy { SahlNotesDatabase.getInstance(this) }
    val repository: SahlNotesRepository by lazy {
        SahlNotesRepository(
            database = database,
            onDeleteMediaPaths = { paths -> MediaStorage.deleteRelativePaths(this, paths) }
        )
    }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        runCatching { SahlNotif.ensureChannels(this) }
        appScope.launch {
            runCatching { ThmanyahFonts.warmUp(this@SahlNotesApp) }
            runCatching { repository.purgeExpiredTrash() }
            runCatching { ReminderScheduler.rescheduleAll(this@SahlNotesApp, repository) }
        }
    }
}
