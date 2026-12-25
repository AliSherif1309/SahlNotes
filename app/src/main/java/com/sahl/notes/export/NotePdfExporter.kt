package com.sahl.notes.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.sahl.notes.R
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.NoteWithDetails
import com.sahl.notes.domain.ChecklistOrdering
import com.sahl.notes.domain.RichNoteParser
import com.sahl.notes.media.MediaStorage
import com.sahl.notes.ui.theme.ThmanyahFonts
import java.io.File
import java.io.FileOutputStream
import java.text.DateFormat
import java.util.Date

/**
 * Clean native PDF exporter using Android's built-in [PdfDocument], bundled offline Thmanyah
 * typography, BiDi/RTL paragraph shaping, checklist rendering, and attached WebP images.
 */
object NotePdfExporter {
    private const val PAGE_WIDTH = 595 // A4 width in PostScript points (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 height
    private const val MARGIN_X = 44f
    private const val MARGIN_TOP = 44f
    private const val MARGIN_BOTTOM = 46f
    private const val CONTENT_WIDTH = (PAGE_WIDTH - MARGIN_X * 2).toInt()

    private val COLOR_EMERALD_DARK = Color.parseColor("#0B4A3A")
    private val COLOR_GOLD = Color.parseColor("#C4962A")
    private val COLOR_TEXT_PRIMARY = Color.parseColor("#10221C")
    private val COLOR_TEXT_MUTED = Color.parseColor("#546E64")
    private val COLOR_DIVIDER = Color.parseColor("#D8E5DF")
    private val COLOR_CHIP_BG = Color.parseColor("#EEF6F2")
    private val COLOR_MINT = Color.parseColor("#118A66")

    fun exportToPdfFile(context: Context, entry: NoteWithDetails): File? {
        if (entry.note.isLocked) return null
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = entry.note.title
            .trim()
            .ifEmpty { "SahlNote" }
            .replace(Regex("""[^\p{L}\p{N}_-]+"""), "_")
            .take(42)
            .ifEmpty { "SahlNote" }
        val outFile = File(exportsDir, "${safeName}_${System.currentTimeMillis() % 100000}.pdf")

        val regularTf = ThmanyahFonts.typefaceRegular(context)
        val boldTf = ThmanyahFonts.typefaceBold(context)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_EMERALD_DARK
            textSize = 20f
            typeface = boldTf
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT_MUTED
            textSize = 10f
            typeface = regularTf
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT_PRIMARY
            textSize = 12.5f
            typeface = regularTf
        }
        val bodyCheckedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT_MUTED
            textSize = 12.5f
            typeface = regularTf
            flags = flags or Paint.STRIKE_THRU_TEXT_FLAG
        }
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_EMERALD_DARK
            textSize = 10f
            typeface = boldTf
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_GOLD
            style = Paint.Style.FILL
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_DIVIDER
            strokeWidth = 1f
        }

        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas
        var y = MARGIN_TOP

        fun drawHeaderBar(c: Canvas, isFirstPage: Boolean): Float {
            // Print-friendly clean white sheet with subtle top emerald + gold rule
            c.drawColor(Color.WHITE)
            accentPaint.color = COLOR_EMERALD_DARK
            c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 8f, accentPaint)
            accentPaint.color = COLOR_GOLD
            c.drawRect(0f, 8f, PAGE_WIDTH.toFloat(), 11f, accentPaint)
            if (!isFirstPage) {
                c.drawText(context.getString(R.string.app_name), MARGIN_X, 28f, brandPaint)
                c.drawLine(MARGIN_X, 34f, PAGE_WIDTH - MARGIN_X, 34f, dividerPaint)
                return 48f
            }
            return MARGIN_TOP
        }

        fun drawFooter(c: Canvas, number: Int) {
            val footerY = PAGE_HEIGHT - 22f
            c.drawLine(MARGIN_X, footerY - 12f, PAGE_WIDTH - MARGIN_X, footerY - 12f, dividerPaint)
            c.drawText(context.getString(R.string.app_name), MARGIN_X, footerY, metaPaint)
            val pageText = "$number"
            val w = metaPaint.measureText(pageText)
            c.drawText(pageText, PAGE_WIDTH - MARGIN_X - w, footerY, metaPaint)
        }

        fun startNextPage() {
            drawFooter(canvas, pageNum)
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
            canvas = page.canvas
            y = drawHeaderBar(canvas, isFirstPage = false)
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                startNextPage()
            }
        }

        fun buildLayout(text: CharSequence, paint: TextPaint, width: Int): StaticLayout =
            StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(40))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_LTR)
                .setLineSpacing(4f, 1.15f)
                .setIncludePad(false)
                .build()

        fun drawStaticLayout(layout: StaticLayout, x: Float = MARGIN_X) {
            for (line in 0 until layout.lineCount) {
                val lineHeight = (layout.getLineBottom(line) - layout.getLineTop(line)).toFloat()
                ensureSpace(lineHeight + 2f)
                val top = layout.getLineTop(line).toFloat()
                canvas.save()
                canvas.clipRect(x, y, x + layout.width, y + lineHeight + 2f)
                canvas.translate(x, y - top)
                layout.draw(canvas)
                canvas.restore()
                y += lineHeight
            }
        }

        y = drawHeaderBar(canvas, isFirstPage = true)

        // Brand tag + timestamp
        val stamp = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(entry.note.updatedAtMs))
        val headerMeta = "${context.getString(R.string.app_name)}  ·  $stamp"
        canvas.drawText(headerMeta, MARGIN_X, y, metaPaint)
        y += 18f

        // Title
        val displayTitle = entry.note.title.trim().ifEmpty { context.getString(R.string.untitled_note) }
        val titleLayout = buildLayout(displayTitle, titlePaint, CONTENT_WIDTH)
        drawStaticLayout(titleLayout)
        y += 8f

        // Labels strip
        val activeLabels = entry.activeLabels
        if (activeLabels.isNotEmpty()) {
            val labelsLine = activeLabels.joinToString("  •  ") { it.name }
            val chipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_CHIP_BG }
            val labelsLayout = buildLayout(labelsLine, metaPaint, CONTENT_WIDTH - 16)
            val boxHeight = labelsLayout.height + 10f
            ensureSpace(boxHeight + 8f)
            canvas.drawRoundRect(
                RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + boxHeight),
                6f,
                6f,
                chipPaint
            )
            canvas.save()
            canvas.translate(MARGIN_X + 8f, y + 5f)
            labelsLayout.draw(canvas)
            canvas.restore()
            y += boxHeight + 8f
        }

        // Gold divider
        accentPaint.color = COLOR_GOLD
        canvas.drawRect(MARGIN_X, y, MARGIN_X + 56f, y + 2.5f, accentPaint)
        canvas.drawLine(MARGIN_X + 60f, y + 1.25f, PAGE_WIDTH - MARGIN_X, y + 1.25f, dividerPaint)
        y += 16f

        // Content: Checklist or Body
        if (entry.note.type == NoteType.CHECKLIST) {
            val grouped = ChecklistOrdering.group(entry.checklistItems)
            val progress = ChecklistOrdering.progress(entry.checklistItems)
            if (progress.total > 0) {
                ensureSpace(22f)
                val progressLabel = "${progress.completed}/${progress.total}"
                canvas.drawText(progressLabel, MARGIN_X, y + 9f, brandPaint)
                val barStart = MARGIN_X + 44f
                val barEnd = PAGE_WIDTH - MARGIN_X
                val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_DIVIDER }
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (progress.completed == progress.total) COLOR_MINT else COLOR_GOLD
                }
                canvas.drawRoundRect(RectF(barStart, y + 3f, barEnd, y + 9f), 3f, 3f, trackPaint)
                val fillW = (barEnd - barStart) * progress.fraction
                if (fillW > 0f) {
                    canvas.drawRoundRect(RectF(barStart, y + 3f, barStart + fillW, y + 9f), 3f, 3f, fillPaint)
                }
                y += 22f
            }

            val boxStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_EMERALD_DARK
                style = Paint.Style.STROKE
                strokeWidth = 1.4f
            }
            val boxFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_MINT
                style = Paint.Style.FILL
            }
            val checkMark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }

            (grouped.active + grouped.completed)
                .filter { it.text.isNotBlank() }
                .forEach { item ->
                    val paint = if (item.isChecked) bodyCheckedPaint else bodyPaint
                    val itemLayout = buildLayout(item.text.trim(), paint, CONTENT_WIDTH - 24)
                    val rowHeight = maxOf(itemLayout.height.toFloat(), 16f)
                    ensureSpace(rowHeight + 8f)

                    val boxTop = y + 2f
                    val boxRect = RectF(MARGIN_X, boxTop, MARGIN_X + 12f, boxTop + 12f)
                    if (item.isChecked) {
                        canvas.drawRoundRect(boxRect, 2.5f, 2.5f, boxFill)
                        canvas.drawLine(MARGIN_X + 3f, boxTop + 6.5f, MARGIN_X + 5.2f, boxTop + 9f, checkMark)
                        canvas.drawLine(MARGIN_X + 5.2f, boxTop + 9f, MARGIN_X + 9.2f, boxTop + 3.8f, checkMark)
                    } else {
                        canvas.drawRoundRect(boxRect, 2.5f, 2.5f, boxStroke)
                    }

                    canvas.save()
                    canvas.translate(MARGIN_X + 20f, y)
                    itemLayout.draw(canvas)
                    canvas.restore()
                    y += rowHeight + 8f
                }
        } else if (entry.note.body.isNotBlank()) {
            val cleanBody = RichNoteParser.stripMarkdownForPreview(entry.note.body)
            cleanBody.split("\n").forEach { para ->
                if (para.isBlank()) {
                    y += 10f
                } else {
                    val layout = buildLayout(para, bodyPaint, CONTENT_WIDTH)
                    drawStaticLayout(layout)
                    y += 6f
                }
            }
        }

        // Attached WebP Images
        entry.imageAttachments.forEach { img ->
            val file = MediaStorage.resolveFile(context, img.localPath)
            val bmp = MediaStorage.decodeFileBitmap(file, maxDimension = 1200) ?: return@forEach
            try {
                val maxW = CONTENT_WIDTH.toFloat()
                val maxH = 260f
                val scale = minOf(maxW / bmp.width.toFloat(), maxH / bmp.height.toFloat(), 1f)
                val drawW = bmp.width * scale
                val drawH = bmp.height * scale
                ensureSpace(drawH + 14f)
                y += 6f
                val dst = RectF(MARGIN_X, y, MARGIN_X + drawW, y + drawH)
                canvas.drawBitmap(bmp, Rect(0, 0, bmp.width, bmp.height), dst, null)
                y += drawH + 10f
            } finally {
                bmp.recycle()
            }
        }

        drawFooter(canvas, pageNum)
        doc.finishPage(page)

        return try {
            FileOutputStream(outFile).use { fos ->
                doc.writeTo(fos)
            }
            outFile
        } catch (_: Exception) {
            runCatching { outFile.delete() }
            null
        } finally {
            doc.close()
        }
    }

    fun sharePdf(context: Context, entry: NoteWithDetails): Boolean {
        val file = exportToPdfFile(context, entry) ?: return false
        val uri: Uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull() ?: return false
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            if (entry.note.title.isNotBlank()) {
                putExtra(Intent.EXTRA_SUBJECT, entry.note.title.trim())
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching {
            context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.export_pdf)))
            true
        }.getOrDefault(false)
    }
}
