package com.sahl.notes

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.sahl.notes.data.AppPrefs
import com.sahl.notes.ui.NotesViewModel
import com.sahl.notes.ui.SahlNotesRoot
import com.sahl.notes.ui.theme.SahlNotesTheme

class MainActivity : ComponentActivity() {

    private val viewModel: NotesViewModel by viewModels {
        NotesViewModel.Factory(application, (application as SahlNotesApp).repository)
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

        if (savedInstanceState == null) {
            handleShareIntent(intent)
        }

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
        handleShareIntent(intent)
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
        val sharedSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim().orEmpty()
        if (sharedText.isEmpty() && sharedSubject.isEmpty()) return
        viewModel.createFromSharedText(title = sharedSubject, body = sharedText)
        Toast.makeText(this, getString(R.string.shared_note_created), Toast.LENGTH_SHORT).show()
        intent.action = Intent.ACTION_MAIN
    }
}
