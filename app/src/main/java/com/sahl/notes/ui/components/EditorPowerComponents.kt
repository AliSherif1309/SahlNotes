package com.sahl.notes.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.Rect
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.FormatStrikethrough
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sahl.notes.R
import com.sahl.notes.domain.InlineAutocomplete
import com.sahl.notes.domain.MarkdownFormatAction
import com.sahl.notes.media.DocumentEnhanceMode
import com.sahl.notes.media.DocumentScannerHelper
import com.sahl.notes.media.MediaStorage
import com.sahl.notes.ui.theme.DangerRed
import com.sahl.notes.ui.theme.EmeraldAccent
import com.sahl.notes.ui.theme.EmeraldBackground
import com.sahl.notes.ui.theme.EmeraldBorder
import com.sahl.notes.ui.theme.EmeraldSoft
import com.sahl.notes.ui.theme.EmeraldSurface
import com.sahl.notes.ui.theme.EmeraldSurfaceElevated
import com.sahl.notes.ui.theme.GoldAccent
import com.sahl.notes.ui.theme.PrimaryFill
import com.sahl.notes.ui.theme.PrimaryInk
import com.sahl.notes.ui.theme.LocalSahlPalette
import com.sahl.notes.ui.theme.TextMuted
import com.sahl.notes.ui.theme.TextPrimary
import com.sahl.notes.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Horizontal pill strip docked above the formatting toolbar for live `[[Wiki Link]]` and
 * `#hashtag` autocomplete suggestions while typing.
 */
@Composable
fun InlineAutocompleteStrip(
    kind: InlineAutocomplete.TriggerKind,
    suggestions: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (suggestions.isEmpty()) return
    Surface(
        color = EmeraldSurface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = GoldAccent.copy(alpha = 0.35f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                suggestions.forEach { suggestion ->
                    val display = if (kind == InlineAutocomplete.TriggerKind.HASHTAG) {
                        "#$suggestion"
                    } else {
                        "[[$suggestion]]"
                    }
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = EmeraldSoft,
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .clickable { onSelect(suggestion) }
                    ) {
                        Text(
                            text = display,
                            style = MaterialTheme.typography.labelMedium.copy(
                                textDirection = TextDirection.Content
                            ),
                            color = GoldAccent,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sleek floating Markdown formatting & Undo/Redo toolbar docked cleanly above the keyboard.
 */
@Composable
fun EditorFormattingToolbar(
    canUndo: Boolean,
    canRedo: Boolean,
    showMarkdownButtons: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onFormat: (MarkdownFormatAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = EmeraldSurfaceElevated,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = EmeraldBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                FormatToolButton(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = stringResource(R.string.format_undo),
                    enabled = canUndo,
                    tint = if (canUndo) GoldAccent else TextMuted.copy(alpha = 0.4f),
                    onClick = onUndo
                )
                FormatToolButton(
                    icon = Icons.AutoMirrored.Rounded.Redo,
                    contentDescription = stringResource(R.string.format_redo),
                    enabled = canRedo,
                    tint = if (canRedo) GoldAccent else TextMuted.copy(alpha = 0.4f),
                    onClick = onRedo
                )
                if (showMarkdownButtons) {
                    FormatToolButton(
                        icon = Icons.Rounded.FormatBold,
                        contentDescription = stringResource(R.string.format_bold),
                        onClick = { onFormat(MarkdownFormatAction.BOLD) }
                    )
                    FormatToolButton(
                        icon = Icons.Rounded.FormatItalic,
                        contentDescription = stringResource(R.string.format_italic),
                        onClick = { onFormat(MarkdownFormatAction.ITALIC) }
                    )
                    FormatToolButton(
                        icon = Icons.Rounded.FormatStrikethrough,
                        contentDescription = stringResource(R.string.format_strikethrough),
                        onClick = { onFormat(MarkdownFormatAction.STRIKETHROUGH) }
                    )
                    FormatToolButton(
                        icon = Icons.Rounded.Title,
                        contentDescription = stringResource(R.string.format_heading),
                        onClick = { onFormat(MarkdownFormatAction.HEADING) }
                    )
                    FormatToolButton(
                        icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                        contentDescription = stringResource(R.string.format_bullet),
                        onClick = { onFormat(MarkdownFormatAction.BULLET) }
                    )
                    FormatToolButton(
                        icon = Icons.Rounded.CheckBox,
                        contentDescription = stringResource(R.string.format_checklist),
                        onClick = { onFormat(MarkdownFormatAction.CHECKLIST) }
                    )
                    FormatToolButton(
                        icon = Icons.Rounded.FormatQuote,
                        contentDescription = stringResource(R.string.format_quote),
                        onClick = { onFormat(MarkdownFormatAction.QUOTE) }
                    )
                    FormatToolButton(
                        icon = Icons.Rounded.Code,
                        contentDescription = stringResource(R.string.format_code),
                        onClick = { onFormat(MarkdownFormatAction.CODE) }
                    )
                    FormatToolButton(
                        icon = Icons.Rounded.DataObject,
                        contentDescription = stringResource(R.string.format_code_block),
                        onClick = { onFormat(MarkdownFormatAction.CODE_BLOCK) }
                    )
                    FormatToolButton(
                        icon = Icons.Rounded.HorizontalRule,
                        contentDescription = stringResource(R.string.format_divider),
                        onClick = { onFormat(MarkdownFormatAction.DIVIDER) }
                    )
                    FormatToolButton(
                        icon = Icons.Rounded.Schedule,
                        contentDescription = stringResource(R.string.format_timestamp),
                        onClick = { onFormat(MarkdownFormatAction.TIMESTAMP) }
                    )
                    FormatToolButton(
                        icon = Icons.Rounded.Link,
                        contentDescription = stringResource(R.string.format_wikilink),
                        onClick = { onFormat(MarkdownFormatAction.WIKI_LINK) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FormatToolButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean = true,
    tint: Color = TextPrimary,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(38.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}

/**
 * In-editor Find-in-Note bar with Arabic-aware match count and Next/Previous navigation.
 */
@Composable
fun FindInNoteBar(
    query: String,
    matchCount: Int,
    currentMatchIndex: Int,
    onQueryChange: (String) -> Unit,
    onPrevMatch: () -> Unit,
    onNextMatch: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = EmeraldSurfaceElevated,
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.find_placeholder),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        color = TextPrimary,
                        textDirection = TextDirection.Content
                    ),
                    cursorBrush = SolidColor(GoldAccent),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (query.isNotBlank()) {
                Text(
                    text = if (matchCount > 0) {
                        stringResource(R.string.find_matches_fmt, currentMatchIndex + 1, matchCount)
                    } else {
                        stringResource(R.string.find_no_matches)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (matchCount > 0) GoldAccent else TextMuted
                )
            }

            IconButton(
                onClick = onPrevMatch,
                enabled = matchCount > 0,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.find_prev),
                    tint = if (matchCount > 0) TextPrimary else TextMuted.copy(alpha = 0.4f),
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onNextMatch,
                enabled = matchCount > 0,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.find_next),
                    tint = if (matchCount > 0) TextPrimary else TextMuted.copy(alpha = 0.4f),
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.close),
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private data class SketchStroke(
    val points: List<Offset>,
    val color: Color,
    val widthPx: Float
)

/**
 * Full-screen offline Sketch / Handwriting & Photo Annotation Pad.
 * Saves crisp rendered Bitmap as a WebP attachment into the note.
 */
@Composable
fun SketchPadDialog(
    backgroundImagePath: String? = null,
    onSaveBitmap: (Bitmap) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalSahlPalette.current.dark
    val canvasBg = if (isDark) Color(0xFF18221F) else Color(0xFFFFFFFF)

    val bgBitmap by produceState<Bitmap?>(initialValue = null, backgroundImagePath) {
        value = if (backgroundImagePath.isNullOrBlank()) null
        else withContext(Dispatchers.IO) {
            MediaStorage.decodeFileBitmap(MediaStorage.resolveFile(context, backgroundImagePath), 1200)
        }
    }

    val paletteColors = remember(isDark) {
        listOf(
            Color(0xFFE2C25B), // Gold
            if (isDark) Color(0xFFEDEBE4) else Color(0xFF1B2A26), // Ink
            Color(0xFF1E8A70), // Emerald
            Color(0xFFEF5350), // Red
            Color(0xFF42A5F5), // Blue
            Color(0xFFFFA726)  // Orange
        )
    }

    var selectedColor by remember(isDark) { mutableStateOf(paletteColors.first()) }
    var strokeWidthPx by remember { mutableFloatStateOf(9f) }
    var eraserMode by remember { mutableStateOf(false) }
    val strokes = remember { mutableStateListOf<SketchStroke>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(IntSize(1080, 1440)) }

    fun renderToBitmap(): Bitmap {
        val w = canvasSize.width.coerceIn(600, 1400)
        val h = canvasSize.height.coerceIn(600, 1800)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        c.drawColor(canvasBg.toArgb())

        bgBitmap?.let { bg ->
            val scale = minOf(w.toFloat() / bg.width.toFloat(), h.toFloat() / bg.height.toFloat())
            val dstW = (bg.width * scale).toInt()
            val dstH = (bg.height * scale).toInt()
            val left = (w - dstW) / 2
            val top = (h - dstH) / 2
            c.drawBitmap(bg, null, Rect(left, top, left + dstW, top + dstH), null)
        }

        val scaleX = if (canvasSize.width > 0) w.toFloat() / canvasSize.width.toFloat() else 1f
        val scaleY = if (canvasSize.height > 0) h.toFloat() / canvasSize.height.toFloat() else 1f

        val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
        }

        strokes.forEach { stroke ->
            if (stroke.points.isEmpty()) return@forEach
            paint.color = stroke.color.toArgb()
            paint.strokeWidth = stroke.widthPx * scaleX
            if (stroke.points.size == 1) {
                val p = stroke.points.first()
                c.drawPoint(p.x * scaleX, p.y * scaleY, paint)
            } else {
                val path = AndroidPath()
                val first = stroke.points.first()
                path.moveTo(first.x * scaleX, first.y * scaleY)
                for (i in 1 until stroke.points.size) {
                    val p = stroke.points[i]
                    path.lineTo(p.x * scaleX, p.y * scaleY)
                }
                c.drawPath(path, paint)
            }
        }
        return bmp
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(EmeraldBackground)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EmeraldSurface)
                    .windowInsetsPadding(
                        WindowInsets.statusBars
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close), tint = TextSecondary)
                }
                Text(
                    text = stringResource(R.string.sketch_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                    enabled = strokes.isNotEmpty()
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = stringResource(R.string.format_undo),
                        tint = if (strokes.isNotEmpty()) GoldAccent else TextMuted.copy(alpha = 0.4f)
                    )
                }
                IconButton(
                    onClick = { strokes.clear() },
                    enabled = strokes.isNotEmpty()
                ) {
                    Icon(
                        Icons.Rounded.DeleteSweep,
                        contentDescription = stringResource(R.string.sketch_clear),
                        tint = if (strokes.isNotEmpty()) DangerRed else TextMuted.copy(alpha = 0.4f)
                    )
                }
                Button(
                    onClick = { onSaveBitmap(renderToBitmap()) },
                    enabled = strokes.isNotEmpty() || bgBitmap != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryFill,
                        contentColor = PrimaryInk
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.padding(start = 4.dp)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(stringResource(R.string.save))
                }
            }

            HorizontalDivider(color = EmeraldBorder)

            // Drawing canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(canvasBg)
                    .onSizeChanged { if (it.width > 0 && it.height > 0) canvasSize = it }
            ) {
                bgBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(selectedColor, strokeWidthPx, eraserMode, canvasBg) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    activePoints = listOf(start)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    activePoints = activePoints + change.position
                                },
                                onDragEnd = {
                                    if (activePoints.isNotEmpty()) {
                                        strokes.add(
                                            SketchStroke(
                                                points = activePoints,
                                                color = if (eraserMode) canvasBg else selectedColor,
                                                widthPx = if (eraserMode) strokeWidthPx * 2.4f else strokeWidthPx
                                            )
                                        )
                                        activePoints = emptyList()
                                    }
                                },
                                onDragCancel = { activePoints = emptyList() }
                            )
                        }
                ) {
                    fun drawStroke(pts: List<Offset>, color: Color, width: Float) {
                        if (pts.isEmpty()) return
                        if (pts.size == 1) {
                            drawCircle(color = color, radius = width / 2f, center = pts.first())
                            return
                        }
                        val path = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            for (i in 1 until pts.size) {
                                lineTo(pts[i].x, pts[i].y)
                            }
                        }
                        drawPath(
                            path = path,
                            color = color,
                            style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    strokes.forEach { drawStroke(it.points, it.color, it.widthPx) }
                    if (activePoints.isNotEmpty()) {
                        drawStroke(
                            activePoints,
                            if (eraserMode) canvasBg else selectedColor,
                            if (eraserMode) strokeWidthPx * 2.4f else strokeWidthPx
                        )
                    }
                }
            }

            HorizontalDivider(color = EmeraldBorder)

            // Bottom pen controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EmeraldSurface)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    paletteColors.forEach { c ->
                        val active = !eraserMode && selectedColor == c
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (active) 2.5.dp else 1.dp,
                                    color = if (active) PrimaryFill else EmeraldBorder,
                                    shape = CircleShape
                                )
                                .clickable {
                                    eraserMode = false
                                    selectedColor = c
                                }
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(5f, 10f, 18f).forEach { w ->
                        val selected = !eraserMode && strokeWidthPx == w
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(if (selected) EmeraldSoft else Color.Transparent)
                                .border(1.dp, if (selected) GoldAccent else EmeraldBorder, CircleShape)
                                .clickable {
                                    eraserMode = false
                                    strokeWidthPx = w
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size((w * 0.8f).dp.coerceIn(5.dp, 14.dp))
                                    .clip(CircleShape)
                                    .background(if (selected) GoldAccent else TextSecondary)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (eraserMode) EmeraldSoft else EmeraldSurfaceElevated,
                        border = BorderStroke(1.dp, if (eraserMode) GoldAccent else EmeraldBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { eraserMode = !eraserMode }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (eraserMode) Icons.Rounded.AutoFixHigh else Icons.Rounded.Brush,
                                contentDescription = stringResource(if (eraserMode) R.string.sketch_eraser else R.string.sketch_pen),
                                tint = if (eraserMode) GoldAccent else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Document Scanner preview & enhancement mode dialog (Original / Crisp Color / B&W High Contrast).
 */
@Composable
fun DocumentScanPreviewDialog(
    sourceUri: Uri,
    onConfirm: (DocumentEnhanceMode) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(DocumentEnhanceMode.CRISP_COLOR) }

    val previewBitmap by produceState<Bitmap?>(initialValue = null, sourceUri, mode) {
        value = withContext(Dispatchers.IO) {
            val decoded = MediaStorage.decodeUriBitmap(context, sourceUri, maxDimension = 1000)
                ?: return@withContext null
            try {
                DocumentScannerHelper.processBitmap(decoded, autoTrimMargins = true, mode = mode)
            } finally {
                decoded.recycle()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(EmeraldBackground)
        ) {
            SahlTopAppBar(
                title = stringResource(R.string.doc_scan_title),
                onBack = onDismiss
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                val bmp = previewBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = stringResource(R.string.doc_scan_title),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    CircularProgressIndicator(color = GoldAccent)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EmeraldSurface)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        DocumentEnhanceMode.ORIGINAL to R.string.doc_scan_original,
                        DocumentEnhanceMode.CRISP_COLOR to R.string.doc_scan_crisp,
                        DocumentEnhanceMode.BLACK_AND_WHITE to R.string.doc_scan_bw
                    ).forEach { (m, labelRes) ->
                        val selected = mode == m
                        FilterChip(
                            selected = selected,
                            onClick = { mode = m },
                            label = {
                                Text(
                                    text = stringResource(labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = EmeraldSurfaceElevated,
                                labelColor = TextSecondary,
                                selectedContainerColor = EmeraldSoft,
                                selectedLabelColor = GoldAccent
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = EmeraldBorder,
                                selectedBorderColor = EmeraldAccent
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Button(
                    onClick = { onConfirm(mode) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryFill,
                        contentColor = PrimaryInk
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.doc_scan_apply),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}
