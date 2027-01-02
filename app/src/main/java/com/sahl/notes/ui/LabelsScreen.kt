package com.sahl.notes.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.sahl.notes.R
import com.sahl.notes.data.LabelEntity
import com.sahl.notes.ui.components.SahlConfirmDialog
import com.sahl.notes.ui.components.SahlTopAppBar
import com.sahl.notes.ui.components.sahlTextFieldColors
import com.sahl.notes.ui.theme.DangerRed
import com.sahl.notes.ui.theme.EmeraldBackground
import com.sahl.notes.ui.theme.EmeraldBorder
import com.sahl.notes.ui.theme.EmeraldChip
import com.sahl.notes.ui.theme.EmeraldSurface
import com.sahl.notes.ui.theme.EmeraldSurfaceElevated
import com.sahl.notes.ui.theme.GoldAccent
import com.sahl.notes.ui.theme.PrimaryFill
import com.sahl.notes.ui.theme.PrimaryInk
import com.sahl.notes.ui.theme.TextMuted
import com.sahl.notes.ui.theme.TextPrimary
import com.sahl.notes.ui.theme.TextSecondary

@Composable
fun LabelsScreen(
    labels: List<LabelEntity>,
    labelNoteCounts: Map<String, Int> = emptyMap(),
    onBack: () -> Unit,
    onCreateLabel: (String) -> Unit,
    onRenameLabel: (String, String) -> Unit,
    onDeleteLabel: (String) -> Unit,
    onOpenLabelFilter: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    var newLabelText by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<LabelEntity?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<LabelEntity?>(null) }

    fun submitCreate() {
        val cleaned = newLabelText.trim()
        if (cleaned.isNotEmpty()) {
            onCreateLabel(cleaned)
            newLabelText = ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EmeraldBackground)
    ) {
        SahlTopAppBar(
            title = stringResource(R.string.labels_manage_title),
            onBack = onBack
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = newLabelText,
                onValueChange = { newLabelText = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.label_new_placeholder),
                        color = TextMuted
                    )
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    textDirection = TextDirection.Content
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submitCreate() }),
                colors = sahlTextFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (newLabelText.isNotBlank()) PrimaryFill else EmeraldChip,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = newLabelText.isNotBlank()) { submitCreate() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.label_create),
                        tint = if (newLabelText.isNotBlank()) PrimaryInk else TextMuted
                    )
                }
            }
        }

        if (labels.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.labels_empty),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.labels_empty_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items = labels, key = { it.id }) { label ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldSurface,
                        border = BorderStroke(1.dp, EmeraldBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenLabelFilter(label.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Label,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = label.name,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    textDirection = TextDirection.Content
                                ),
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            val count = labelNoteCounts[label.id] ?: 0
                            if (count > 0) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = EmeraldChip,
                                    border = BorderStroke(1.dp, EmeraldBorder)
                                ) {
                                    Text(
                                        text = count.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldAccent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    renameTarget = label
                                    renameInput = label.name
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.label_rename),
                                    tint = TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { deleteTarget = label }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.label_delete),
                                    tint = DangerRed,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { label ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = EmeraldSurfaceElevated,
            titleContentColor = GoldAccent,
            textContentColor = TextPrimary,
            title = { Text(stringResource(R.string.label_rename_title)) },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        textDirection = TextDirection.Content
                    ),
                    colors = sahlTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text(stringResource(R.string.cancel), color = TextSecondary)
                }
            },
            confirmButton = {
                Button(
                    enabled = renameInput.isNotBlank(),
                    onClick = {
                        onRenameLabel(label.id, renameInput.trim())
                        renameTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryFill,
                        contentColor = PrimaryInk
                    )
                ) {
                    Text(stringResource(R.string.save))
                }
            }
        )
    }

    deleteTarget?.let { label ->
        SahlConfirmDialog(
            title = stringResource(R.string.label_delete_confirm_title),
            body = stringResource(R.string.label_delete_confirm_body),
            confirmLabel = stringResource(R.string.delete),
            destructive = true,
            onConfirm = { onDeleteLabel(label.id) },
            onDismiss = { deleteTarget = null }
        )
    }
}
