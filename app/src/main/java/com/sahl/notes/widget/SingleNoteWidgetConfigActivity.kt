package com.sahl.notes.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sahl.notes.R
import com.sahl.notes.SahlNotesApp
import com.sahl.notes.data.AppPrefs
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.NoteWithDetails
import com.sahl.notes.domain.RichNoteParser
import com.sahl.notes.ui.components.SahlTopAppBar
import com.sahl.notes.ui.theme.EmeraldAccent
import com.sahl.notes.ui.theme.EmeraldBackground
import com.sahl.notes.ui.theme.GoldAccent
import com.sahl.notes.ui.theme.SahlNotesTheme
import com.sahl.notes.ui.theme.TextMuted
import com.sahl.notes.ui.theme.TextPrimary
import com.sahl.notes.ui.theme.TextSecondary
import com.sahl.notes.ui.theme.borderColor
import com.sahl.notes.ui.theme.surfaceColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Configuration activity for selecting which note or checklist to pin in [SahlSingleNoteWidgetProvider].
 */
class SingleNoteWidgetConfigActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppPrefs.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val isDark = AppPrefs.isDarkTheme(this)
        if (isDark) {
            val bg = 0xFF0F1715.toInt()
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(bg),
                navigationBarStyle = SystemBarStyle.dark(bg)
            )
        } else {
            val bg = 0xFFF7F5EE.toInt()
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.light(bg, 0xFF0F1715.toInt()),
                navigationBarStyle = SystemBarStyle.light(bg, 0xFF0F1715.toInt())
            )
        }
        setResult(Activity.RESULT_CANCELED)

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val repo = (application as SahlNotesApp).repository

        setContent {
            SahlNotesTheme(themeMode = AppPrefs.getThemeMode(this)) {
                var notes by remember { mutableStateOf<List<NoteWithDetails>>(emptyList()) }
                val scope = rememberCoroutineScope()

                LaunchedEffect(Unit) {
                    notes = withContext(Dispatchers.IO) {
                        repo.getActiveNotesSnapshot().filter { !it.note.isLocked }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(EmeraldBackground)
                ) {
                    SahlTopAppBar(
                        title = stringResource(R.string.widget_single_pick_title),
                        onBack = { finish() }
                    )

                    if (notes.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.widget_single_pick_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .windowInsetsPadding(
                                    WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                                )
                                .navigationBarsPadding(),
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(notes, key = { it.note.id }) { entry ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = entry.color.surfaceColor(),
                                    border = BorderStroke(1.dp, entry.color.borderColor()),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            scope.launch {
                                                AppPrefs.setSingleWidgetNoteId(
                                                    this@SingleNoteWidgetConfigActivity,
                                                    appWidgetId,
                                                    entry.note.id
                                                )
                                                withContext(Dispatchers.IO) {
                                                    SahlSingleNoteWidgetProvider.refreshWidgetNow(
                                                        this@SingleNoteWidgetConfigActivity,
                                                        appWidgetId
                                                    )
                                                }
                                                val resultIntent = Intent().putExtra(
                                                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                                                    appWidgetId
                                                )
                                                setResult(Activity.RESULT_OK, resultIntent)
                                                finish()
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (entry.note.type == NoteType.CHECKLIST) {
                                                Icons.Rounded.CheckBox
                                            } else {
                                                Icons.Rounded.Description
                                            },
                                            contentDescription = null,
                                            tint = if (entry.note.type == NoteType.CHECKLIST) EmeraldAccent else GoldAccent,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = entry.note.title.ifBlank { stringResource(R.string.untitled_note) },
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    textDirection = TextDirection.Content
                                                ),
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val preview = if (entry.note.type == NoteType.CHECKLIST) {
                                                entry.orderedChecklistItems.take(2).joinToString(" · ") { it.text }
                                            } else {
                                                RichNoteParser.stripMarkdownForPreview(entry.note.body)
                                            }
                                            if (preview.isNotBlank()) {
                                                Text(
                                                    text = preview,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        textDirection = TextDirection.Content
                                                    ),
                                                    color = TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
