package com.sahl.notes

import android.app.Application
import com.sahl.notes.data.SahlNotesDatabase
import com.sahl.notes.data.SahlNotesRepository
import com.sahl.notes.ui.theme.ThmanyahFonts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SahlNotesApp : Application() {
    val database: SahlNotesDatabase by lazy { SahlNotesDatabase.getInstance(this) }
    val repository: SahlNotesRepository by lazy { SahlNotesRepository(database) }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            runCatching { ThmanyahFonts.warmUp(this@SahlNotesApp) }
            runCatching { repository.purgeExpiredTrash() }
        }
    }
}
