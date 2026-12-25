package com.sahl.notes

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.sahl.notes.data.AppPrefs
import com.sahl.notes.data.NoteType
import com.sahl.notes.media.VoicePlayerController
import com.sahl.notes.notifications.SahlNotif
import com.sahl.notes.ui.NotesViewModel
import com.sahl.notes.ui.SahlNotesRoot
import com.sahl.notes.ui.theme.SahlNotesTheme

class MainActivity : ComponentActivity() {

    private val viewModel: NotesViewModel by viewModels {
        val app = application as SahlNotesApp
        NotesViewModel.Factory(application, app.repository, app.cloudSyncManager)
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppPrefs.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val bgInt = 0xFF091E18.toInt()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(bgInt),
            navigationBarStyle = SystemBarStyle.dark(bgInt)
        )

        handleDeepLinkIntent(intent)

        setContent {
            SahlNotesTheme {
                SahlNotesRoot(
                    viewModel = viewModel,
                    onLanguageChanged = { lang ->
                        viewModel.setLanguage(lang)
                        recreate()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLinkIntent(intent)
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            VoicePlayerController.stop()
        }
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val openNoteId = intent?.getStringExtra(SahlNotif.EXTRA_OPEN_NOTE_ID)?.trim().orEmpty()
        if (openNoteId.isNotEmpty()) {
            viewModel.openNote(openNoteId)
            intent?.removeExtra(SahlNotif.EXTRA_OPEN_NOTE_ID)
            return
        }
        val quickCreate = intent?.getStringExtra(SahlNotif.EXTRA_QUICK_CREATE)?.trim().orEmpty()
        if (quickCreate.isNotEmpty()) {
            intent?.removeExtra(SahlNotif.EXTRA_QUICK_CREATE)
            when (quickCreate) {
                SahlNotif.QUICK_CREATE_NOTE -> viewModel.createAndOpenNote(NoteType.TEXT)
                SahlNotif.QUICK_CREATE_CHECKLIST -> viewModel.createAndOpenNote(NoteType.CHECKLIST)
                SahlNotif.QUICK_CREATE_VOICE -> viewModel.createAndOpenNote(NoteType.TEXT, autoStartVoice = true)
            }
        }
    }
}
