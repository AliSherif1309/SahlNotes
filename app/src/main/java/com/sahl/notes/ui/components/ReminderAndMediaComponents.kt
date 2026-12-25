package com.sahl.notes.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import com.sahl.notes.domain.VoiceMarkerCodec
import com.sahl.notes.domain.VoiceTimestampMarker
import com.sahl.notes.ui.theme.GoldButtonFill
import com.sahl.notes.ui.theme.GoldButtonInk
import java.util.UUID
import kotlin.math.abs
import kotlin.math.sin
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sahl.notes.R
import com.sahl.notes.data.NoteAttachmentEntity
import com.sahl.notes.data.ReminderRepeat
import com.sahl.notes.media.MediaStorage
import com.sahl.notes.media.VoicePlayerController
import com.sahl.notes.notifications.PrayerPresetSlot
import com.sahl.notes.notifications.PrayerPresetsResult
import com.sahl.notes.notifications.SahlPrayerStateClient
import com.sahl.notes.ui.theme.DangerRed
import com.sahl.notes.ui.theme.EmeraldBackground
import com.sahl.notes.ui.theme.EmeraldBorder
import com.sahl.notes.ui.theme.EmeraldChip
import com.sahl.notes.ui.theme.EmeraldSoft
import com.sahl.notes.ui.theme.EmeraldSurface
import com.sahl.notes.ui.theme.EmeraldSurfaceElevated
import com.sahl.notes.ui.theme.GoldAccent
import com.sahl.notes.ui.theme.MintConfirm
import com.sahl.notes.ui.theme.TextMuted
import com.sahl.notes.ui.theme.TextPrimary
import com.sahl.notes.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.Date

fun repeatLabelRes(repeat: ReminderRepeat): Int = when (repeat) {
    ReminderRepeat.NONE -> R.string.repeat_none
    ReminderRepeat.DAILY -> R.string.repeat_daily
    ReminderRepeat.WEEKLY -> R.string.repeat_weekly
    ReminderRepeat.MONTHLY -> R.string.repeat_monthly
}

fun prayerSlotLabelRes(slot: PrayerPresetSlot): Int = when (slot) {
    PrayerPresetSlot.AFTER_FAJR -> R.string.reminder_after_fajr
    PrayerPresetSlot.AFTER_DHUHR -> R.string.reminder_after_dhuhr
    PrayerPresetSlot.AFTER_ASR -> R.string.reminder_after_asr
    PrayerPresetSlot.AFTER_MAGHRIB -> R.string.reminder_after_maghrib
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReminderPickerSheet(
    currentReminderAtMs: Long?,
    currentRepeat: ReminderRepeat,
    onSaveReminder: (triggerAtMs: Long, repeat: ReminderRepeat) -> Unit,
    onRemoveReminder: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val zone = remember { ZoneId.systemDefault() }

    val initialZdt = remember(currentReminderAtMs) {
        val base = currentReminderAtMs?.takeIf { it > System.currentTimeMillis() }
            ?: (System.currentTimeMillis() + 3_600_000L)
        Instant.ofEpochMilli(base).atZone(zone)
    }

    var selectedDate by remember { mutableStateOf(initialZdt.toLocalDate()) }
    var selectedTime by remember { mutableStateOf(initialZdt.toLocalTime().withSecond(0).withNano(0)) }
    var selectedRepeat by remember { mutableStateOf(currentRepeat) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    var prayerPresets by remember { mutableStateOf<PrayerPresetsResult?>(null) }
    LaunchedEffect(Unit) {
        prayerPresets = withContext(Dispatchers.IO) {
            SahlPrayerStateClient.queryAfterPrayerPresets(context)
        }
    }

    val chosenTriggerMs = remember(selectedDate, selectedTime) {
        ZonedDateTime.of(selectedDate, selectedTime, zone).toInstant().toEpochMilli()
    }

    val dateFormatter = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    val timeFormatter = remember { DateFormat.getTimeInstance(DateFormat.SHORT) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = EmeraldSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = GoldAccent
                    )
                    Text(
                        text = stringResource(R.string.reminder_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = GoldAccent
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = TextSecondary
                    )
                }
            }

            // Live Sahl Union prayer-time presets when SahlAdhan is installed
            val adhanPresets = prayerPresets
            if (adhanPresets != null && adhanPresets.fromSahlAdhan && adhanPresets.presets.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.reminder_prayer_section),
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldAccent
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        adhanPresets.presets.forEach { preset ->
                            val clock = timeFormatter.format(Date(preset.triggerAtMs))
                            FilterChip(
                                selected = false,
                                onClick = {
                                    onSaveReminder(preset.triggerAtMs, selectedRepeat)
                                    onDismiss()
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = MintConfirm,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                label = {
                                    Text("${stringResource(prayerSlotLabelRes(preset.slot))} · $clock")
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = EmeraldChip,
                                    labelColor = TextPrimary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = false,
                                    borderColor = EmeraldBorder
                                )
                            )
                        }
                    }
                }
            }

            // Standard 1-tap quick presets
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.reminder_quick_section),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val nowZdt = ZonedDateTime.now(zone)
                    val inOneHour = nowZdt.plusHours(1).toInstant().toEpochMilli()
                    val tonight = nowZdt.withHour(20).withMinute(0).withSecond(0).withNano(0).let {
                        if (it.isAfter(nowZdt)) it else it.plusDays(1)
                    }.toInstant().toEpochMilli()
                    val tomorrowMorning = nowZdt.plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0)
                        .toInstant().toEpochMilli()

                    listOf(
                        R.string.reminder_in_1_hour to inOneHour,
                        R.string.reminder_tonight to tonight,
                        R.string.reminder_tomorrow_morning to tomorrowMorning
                    ).forEach { (labelRes, ts) ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                onSaveReminder(ts, selectedRepeat)
                                onDismiss()
                            },
                            label = { Text(stringResource(labelRes)) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = EmeraldSurfaceElevated,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = false,
                                borderColor = EmeraldBorder
                            )
                        )
                    }
                }
            }

            HorizontalDivider(color = EmeraldBorder.copy(alpha = 0.6f))

            // Custom Date & Time buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldSurfaceElevated,
                    border = BorderStroke(1.dp, EmeraldBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showDatePicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = stringResource(R.string.reminder_pick_date),
                            tint = GoldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = dateFormatter.format(Date(chosenTriggerMs)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldSurfaceElevated,
                    border = BorderStroke(1.dp, EmeraldBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showTimePicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccessTime,
                            contentDescription = stringResource(R.string.reminder_pick_time),
                            tint = GoldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = timeFormatter.format(Date(chosenTriggerMs)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Repeat Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.reminder_repeat_section),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReminderRepeat.entries.forEach { repeat ->
                        val selected = selectedRepeat == repeat
                        FilterChip(
                            selected = selected,
                            onClick = { selectedRepeat = repeat },
                            label = { Text(stringResource(repeatLabelRes(repeat))) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = EmeraldChip,
                                labelColor = TextSecondary,
                                selectedContainerColor = GoldAccent,
                                selectedLabelColor = EmeraldBackground
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = EmeraldBorder,
                                selectedBorderColor = GoldAccent
                            )
                        )
                    }
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (currentReminderAtMs != null) {
                    OutlinedButton(
                        onClick = {
                            onRemoveReminder()
                            onDismiss()
                        },
                        border = BorderStroke(1.dp, DangerRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(stringResource(R.string.reminder_remove), color = DangerRed)
                    }
                }
                Button(
                    onClick = {
                        val safeTrigger = chosenTriggerMs.coerceAtLeast(System.currentTimeMillis() + 60_000L)
                        onSaveReminder(safeTrigger, selectedRepeat)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldAccent,
                        contentColor = EmeraldBackground
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(stringResource(R.string.reminder_save))
                }
            }
        }
    }

    if (showDatePicker) {
        val initialUtcMillis = selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val dateState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = EmeraldSurfaceElevated),
            confirmButton = {
                TextButton(
                    onClick = {
                        dateState.selectedDateMillis?.let { utcMs ->
                            selectedDate = Instant.ofEpochMilli(utcMs).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.confirm), color = GoldAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.cancel), color = TextSecondary)
                }
            }
        ) {
            DatePicker(
                state = dateState,
                colors = DatePickerDefaults.colors(
                    containerColor = EmeraldSurfaceElevated,
                    titleContentColor = GoldAccent,
                    headlineContentColor = TextPrimary,
                    weekdayContentColor = TextSecondary,
                    dayContentColor = TextPrimary,
                    selectedDayContainerColor = GoldAccent,
                    selectedDayContentColor = EmeraldBackground,
                    todayDateBorderColor = MintConfirm,
                    todayContentColor = MintConfirm
                )
            )
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = selectedTime.hour,
            initialMinute = selectedTime.minute
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = EmeraldSurfaceElevated,
            titleContentColor = GoldAccent,
            title = { Text(stringResource(R.string.reminder_pick_time)) },
            text = {
                TimePicker(
                    state = timeState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = EmeraldSurface,
                        selectorColor = GoldAccent,
                        containerColor = EmeraldSurfaceElevated,
                        clockDialSelectedContentColor = EmeraldBackground,
                        clockDialUnselectedContentColor = TextPrimary,
                        timeSelectorSelectedContainerColor = GoldAccent,
                        timeSelectorUnselectedContainerColor = EmeraldChip,
                        timeSelectorSelectedContentColor = EmeraldBackground,
                        timeSelectorUnselectedContentColor = TextPrimary
                    )
                )
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.cancel), color = TextSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedTime = LocalTime.of(timeState.hour, timeState.minute)
                        showTimePicker = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldAccent,
                        contentColor = EmeraldBackground
                    )
                ) {
                    Text(stringResource(R.string.confirm))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageAttachSourceSheet(
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onScanDocument: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = EmeraldSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.attach_image),
                style = MaterialTheme.typography.titleMedium,
                color = GoldAccent
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldSurfaceElevated,
                    border = BorderStroke(1.dp, EmeraldBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onDismiss()
                            onTakePhoto()
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = stringResource(R.string.image_take_photo),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldSurfaceElevated,
                    border = BorderStroke(1.dp, EmeraldBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onDismiss()
                            onPickGallery()
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            tint = MintConfirm,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = stringResource(R.string.image_pick_gallery),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (onScanDocument != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldSoft,
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onDismiss()
                                onScanDocument()
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DocumentScanner,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = stringResource(R.string.image_scan_document),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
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

@Composable
fun LocalImageThumbnail(
    relativePath: String,
    contentDescription: String?,
    maxDimensionPx: Int = 420,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, relativePath, maxDimensionPx) {
        value = withContext(Dispatchers.IO) {
            MediaStorage.decodeFileBitmap(
                MediaStorage.resolveFile(context, relativePath),
                maxDimension = maxDimensionPx
            )
        }
    }

    Box(
        modifier = modifier.background(EmeraldChip),
        contentAlignment = Alignment.Center
    ) {
        bitmap?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun FullScreenImageViewer(
    attachment: NoteAttachmentEntity,
    canDelete: Boolean,
    isExtracting: Boolean = false,
    onExtractText: (() -> Unit)? = null,
    onAnnotate: (() -> Unit)? = null,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, attachment.localPath) {
        value = withContext(Dispatchers.IO) {
            MediaStorage.decodeFileBitmap(
                MediaStorage.resolveFile(context, attachment.localPath),
                maxDimension = MediaStorage.MAX_IMAGE_EDGE_PX
            )
        }
    }

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF00E1513))
        ) {
            bitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = stringResource(R.string.image_attachment),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.2f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.5f
                                    }
                                }
                            )
                        }
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = nextScale
                                offset = if (nextScale <= 1.02f) Offset.Zero else offset + pan
                            }
                        }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = EmeraldSurface.copy(alpha = 0.85f)
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.close),
                            tint = TextPrimary
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onAnnotate != null) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = EmeraldSurface.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(22.dp))
                                .clickable {
                                    onDismiss()
                                    onAnnotate()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Brush,
                                    contentDescription = null,
                                    tint = GoldAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.sketch_annotate_photo),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                    if (onExtractText != null) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = GoldButtonFill,
                            modifier = Modifier
                                .clip(RoundedCornerShape(22.dp))
                                .clickable(enabled = !isExtracting) { onExtractText() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isExtracting) {
                                    CircularProgressIndicator(
                                        color = GoldButtonInk,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.DocumentScanner,
                                        contentDescription = null,
                                        tint = GoldButtonInk,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(
                                        if (isExtracting) R.string.ocr_extracting else R.string.ocr_extract_text
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = GoldButtonInk
                                )
                            }
                        }
                    }
                    if (canDelete) {
                        Surface(
                            shape = CircleShape,
                            color = EmeraldSurface.copy(alpha = 0.85f)
                        ) {
                            IconButton(
                                onClick = {
                                    onDelete()
                                    onDismiss()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = stringResource(R.string.delete_attachment),
                                    tint = DangerRed
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceNotePlayerBar(
    attachment: NoteAttachmentEntity,
    compact: Boolean,
    readOnly: Boolean = false,
    onTranscribe: (() -> Unit)? = null,
    onUpdateMarkers: ((String) -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val playback by VoicePlayerController.state.collectAsState()
    val isActive = playback.activeAttachmentId == attachment.id
    val isPlaying = isActive && playback.isPlaying
    val durationMs = (if (isActive && playback.durationMs > 0L) playback.durationMs else attachment.durationMs)
        .coerceAtLeast(1L)
    val positionMs = if (isActive) playback.positionMs.coerceIn(0L, durationMs) else 0L
    val progress = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    val markers = remember(attachment.markersJson) { VoiceMarkerCodec.decode(attachment.markersJson) }
    val waveHeights = remember(attachment.id) {
        val seed = attachment.id.hashCode()
        List(32) { i ->
            val v = abs(sin((seed * 0.013 + i * 0.72))).toFloat()
            (0.22f + v * 0.78f).coerceIn(0.2f, 1f)
        }
    }

    if (compact) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = EmeraldBackground.copy(alpha = 0.6f),
            border = BorderStroke(1.dp, EmeraldBorder),
            modifier = modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (isPlaying) MintConfirm else GoldButtonFill)
                        .clickable { VoicePlayerController.togglePlayPause(context, attachment) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(if (isPlaying) R.string.voice_pause else R.string.voice_play),
                        tint = if (isPlaying) Color.White else GoldButtonInk,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { progress },
                        color = MintConfirm,
                        trackColor = EmeraldChip,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )
                    Text(
                        text = if (isActive) {
                            "${VoicePlayerController.formatDuration(positionMs)} / ${VoicePlayerController.formatDuration(durationMs)}"
                        } else {
                            VoicePlayerController.formatDuration(durationMs)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
    } else {
        val activeBarColor = MintConfirm
        val inactiveBarColor = EmeraldBorder
        val markerDotColor = GoldButtonFill

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = EmeraldBackground.copy(alpha = 0.58f),
            border = BorderStroke(1.dp, EmeraldBorder),
            modifier = modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) MintConfirm else GoldButtonFill)
                            .clickable { VoicePlayerController.togglePlayPause(context, attachment) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(if (isPlaying) R.string.voice_pause else R.string.voice_play),
                            tint = if (isPlaying) Color.White else GoldButtonInk,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Custom interactive Canvas waveform scrub bar (zero stock SeekBar)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                                .pointerInput(attachment.id, durationMs, isActive) {
                                    detectTapGestures { pos ->
                                        val frac = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        val targetMs = (frac * durationMs).toLong()
                                        VoicePlayerController.seekToOrPlay(context, attachment, targetMs)
                                    }
                                }
                                .pointerInput(attachment.id, durationMs, isActive) {
                                    detectHorizontalDragGestures { change, _ ->
                                        change.consume()
                                        val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        val targetMs = (frac * durationMs).toLong()
                                        if (isActive) {
                                            VoicePlayerController.seekTo(attachment.id, targetMs)
                                        }
                                    }
                                }
                        ) {
                            val count = waveHeights.size
                            val gap = 3.dp.toPx()
                            val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2.dp.toPx())
                            waveHeights.forEachIndexed { idx, amp ->
                                val barFrac = (idx + 0.5f) / count.toFloat()
                                val barH = (size.height * amp).coerceAtLeast(4.dp.toPx())
                                val x = idx * (barW + gap)
                                val top = (size.height - barH) / 2f
                                drawRoundRect(
                                    color = if (barFrac <= progress) activeBarColor else inactiveBarColor,
                                    topLeft = Offset(x, top),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                )
                            }
                            // Draw gold marker dots on waveform
                            markers.forEach { m ->
                                val mFrac = (m.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                                drawCircle(
                                    color = markerDotColor,
                                    radius = 3.5.dp.toPx(),
                                    center = Offset(mFrac * size.width, size.height - 3.dp.toPx())
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${VoicePlayerController.formatDuration(positionMs)} / ${VoicePlayerController.formatDuration(durationMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )

                            // Playback speed pill (1x / 1.5x / 2x)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = EmeraldSoft,
                                border = BorderStroke(1.dp, EmeraldBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { VoicePlayerController.cycleSpeed() }
                            ) {
                                Text(
                                    text = VoicePlayerController.formatSpeed(playback.speed),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldAccent,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (!readOnly && onUpdateMarkers != null) {
                        IconButton(
                            onClick = {
                                val next = markers + VoiceTimestampMarker(
                                    id = UUID.randomUUID().toString(),
                                    positionMs = positionMs
                                )
                                onUpdateMarkers(VoiceMarkerCodec.encode(next))
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdd,
                                contentDescription = stringResource(R.string.voice_add_marker),
                                tint = MintConfirm,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (!readOnly && onTranscribe != null) {
                        IconButton(
                            onClick = onTranscribe,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = stringResource(R.string.voice_transcribe),
                                tint = GoldAccent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    if (!readOnly && onDelete != null) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = stringResource(R.string.delete_attachment),
                                tint = DangerRed,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Timestamp marker jump pills
                if (markers.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        markers.forEach { marker ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = EmeraldSoft,
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        VoicePlayerController.seekToOrPlay(context, attachment, marker.positionMs)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = VoicePlayerController.formatDuration(marker.positionMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldAccent
                                    )
                                    if (!readOnly && onUpdateMarkers != null) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.remove_item),
                                            tint = TextMuted,
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clickable {
                                                    val remaining = markers.filterNot { it.id == marker.id }
                                                    onUpdateMarkers(VoiceMarkerCodec.encode(remaining))
                                                }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (attachment.transcript.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = MintConfirm,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = attachment.transcript,
                            style = MaterialTheme.typography.bodySmall.copy(
                                textDirection = TextDirection.Content
                            ),
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}
