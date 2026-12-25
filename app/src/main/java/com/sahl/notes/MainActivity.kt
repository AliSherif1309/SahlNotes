package com.sahl.notes

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.sahl.notes.data.AppPrefs
import com.sahl.notes.data.AppThemeMode
import com.sahl.notes.data.NoteType
import com.sahl.notes.media.VoicePlayerController
import com.sahl.notes.notifications.SahlNotif
import com.sahl.notes.security.BiometricVault
import com.sahl.notes.ui.NotesViewModel
import com.sahl.notes.ui.SahlNotesRoot
import com.sahl.notes.ui.theme.SahlNotesTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : FragmentActivity() {

    private val viewModel: NotesViewModel by viewModels {
        val app = application as SahlNotesApp
        NotesViewModel.Factory(application, app.repository, app.cloudSyncManager, app.folderSyncManager)
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppPrefs.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        applyEdgeToEdgeForTheme(AppPrefs.isDarkTheme(this))
        handleDeepLinkIntent(intent)

        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (themeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.SYSTEM -> systemDark
            }
            LaunchedEffect(isDark) {
                applyEdgeToEdgeForTheme(isDark)
            }
            SahlNotesTheme(themeMode = themeMode) {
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

    private fun applyEdgeToEdgeForTheme(isDark: Boolean) {
        if (isDark) {
            val bg = 0xFF0E1513.toInt()
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(bg),
                navigationBarStyle = SystemBarStyle.dark(bg)
            )
        } else {
            val bg = 0xFFF4F1EA.toInt()
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.light(bg, 0xFF0E1513.toInt()),
                navigationBarStyle = SystemBarStyle.light(bg, 0xFF0E1513.toInt())
            )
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
            viewModel.lockVaultSession()
        }
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val openNoteId = intent?.getStringExtra(SahlNotif.EXTRA_OPEN_NOTE_ID)?.trim().orEmpty()
        if (openNoteId.isNotEmpty()) {
            intent?.removeExtra(SahlNotif.EXTRA_OPEN_NOTE_ID)
            openNoteRespectingLock(openNoteId)
            return
        }
        val quickCreate = intent?.getStringExtra(SahlNotif.EXTRA_QUICK_CREATE)?.trim().orEmpty()
        if (quickCreate.isNotEmpty()) {
            intent?.removeExtra(SahlNotif.EXTRA_QUICK_CREATE)
            when (quickCreate) {
                SahlNotif.QUICK_CREATE_NOTE -> viewModel.createAndOpenNote(NoteType.TEXT)
                SahlNotif.QUICK_CREATE_CHECKLIST -> viewModel.createAndOpenNote(NoteType.CHECKLIST)
                SahlNotif.QUICK_CREATE_VOICE -> viewModel.createAndOpenNote(NoteType.TEXT, autoStartVoice = true)
                SahlNotif.QUICK_CREATE_CAMERA_OCR -> viewModel.createAndOpenNote(NoteType.TEXT, autoStartCameraOcr = true)
            }
        }
    }

    private fun openNoteRespectingLock(noteId: String) {
        lifecycleScope.launch {
            val target = withContext(Dispatchers.IO) { viewModel.getNoteSnapshot(noteId) }
            if (target == null) return@launch
            if (target.note.isLocked && !viewModel.isNoteUnlocked(noteId)) {
                BiometricVault.authenticate(
                    activity = this@MainActivity,
                    onSuccess = {
                        viewModel.markNoteUnlocked(noteId)
                        viewModel.openNote(noteId)
                    },
                    onError = { err ->
                        if (!err.isNullOrBlank()) {
                            Toast.makeText(this@MainActivity, err, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            } else {
                viewModel.openNote(noteId)
            }
        }
    }
}
