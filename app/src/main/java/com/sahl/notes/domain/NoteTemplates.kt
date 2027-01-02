package com.sahl.notes.domain

import android.content.Context
import com.sahl.notes.R
import com.sahl.notes.data.ChecklistItemEntity
import com.sahl.notes.data.NoteColor
import com.sahl.notes.data.NoteType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class TemplateId {
    BME_BREAKDOWN_PM,
    MEETING_NOTES,
    TRAVEL_PACKING,
    DAILY_GRATITUDE_ADHKAR,
    EQUIPMENT_WORK_LOG
}

data class NoteTemplateSpec(
    val id: TemplateId,
    val titleRes: Int,
    val subtitleRes: Int,
    val type: NoteType,
    val color: NoteColor
)

data class ResolvedNoteTemplate(
    val id: TemplateId,
    val title: String,
    val body: String,
    val type: NoteType,
    val color: NoteColor,
    val checklistItems: List<ChecklistItemEntity>
)

/**
 * Built-in bilingual (EN & AR) starter templates for 1-tap note creation.
 */
object NoteTemplates {
    val all: List<NoteTemplateSpec> = listOf(
        NoteTemplateSpec(
            id = TemplateId.BME_BREAKDOWN_PM,
            titleRes = R.string.template_bme_title,
            subtitleRes = R.string.template_bme_subtitle,
            type = NoteType.TEXT,
            color = NoteColor.MAROON
        ),
        NoteTemplateSpec(
            id = TemplateId.MEETING_NOTES,
            titleRes = R.string.template_meeting_title,
            subtitleRes = R.string.template_meeting_subtitle,
            type = NoteType.TEXT,
            color = NoteColor.NAVY
        ),
        NoteTemplateSpec(
            id = TemplateId.TRAVEL_PACKING,
            titleRes = R.string.template_travel_title,
            subtitleRes = R.string.template_travel_subtitle,
            type = NoteType.CHECKLIST,
            color = NoteColor.DEFAULT
        ),
        NoteTemplateSpec(
            id = TemplateId.DAILY_GRATITUDE_ADHKAR,
            titleRes = R.string.template_adhkar_title,
            subtitleRes = R.string.template_adhkar_subtitle,
            type = NoteType.CHECKLIST,
            color = NoteColor.GOLD
        ),
        NoteTemplateSpec(
            id = TemplateId.EQUIPMENT_WORK_LOG,
            titleRes = R.string.template_worklog_title,
            subtitleRes = R.string.template_worklog_subtitle,
            type = NoteType.TEXT,
            color = NoteColor.OLIVE
        )
    )

    fun resolve(context: Context, id: TemplateId, nowMs: Long = System.currentTimeMillis()): ResolvedNoteTemplate {
        val spec = all.first { it.id == id }
        return when (id) {
            TemplateId.BME_BREAKDOWN_PM -> {
                val date = Date(nowMs)
                val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)
                val timeStr = SimpleDateFormat("HH:mm", Locale.US).format(date)
                val body = context.getString(R.string.template_bme_body, dateStr, timeStr)
                ResolvedNoteTemplate(
                    id = id,
                    title = context.getString(R.string.template_bme_note_title, dateStr),
                    body = body,
                    type = NoteType.TEXT,
                    color = spec.color,
                    checklistItems = emptyList()
                )
            }
            TemplateId.MEETING_NOTES -> ResolvedNoteTemplate(
                id = id,
                title = context.getString(R.string.template_meeting_title),
                body = context.getString(R.string.template_meeting_body),
                type = NoteType.TEXT,
                color = spec.color,
                checklistItems = emptyList()
            )
            TemplateId.TRAVEL_PACKING -> {
                val items = context.getString(R.string.template_travel_items)
                    .lines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .mapIndexed { index, text ->
                        ChecklistItemEntity(
                            id = UUID.randomUUID().toString(),
                            noteId = "",
                            text = text,
                            isChecked = false,
                            position = index,
                            updatedAtMs = nowMs
                        )
                    }
                ResolvedNoteTemplate(
                    id = id,
                    title = context.getString(R.string.template_travel_title),
                    body = "",
                    type = NoteType.CHECKLIST,
                    color = spec.color,
                    checklistItems = items
                )
            }
            TemplateId.DAILY_GRATITUDE_ADHKAR -> {
                val items = context.getString(R.string.template_adhkar_items)
                    .lines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .mapIndexed { index, text ->
                        ChecklistItemEntity(
                            id = UUID.randomUUID().toString(),
                            noteId = "",
                            text = text,
                            isChecked = false,
                            position = index,
                            updatedAtMs = nowMs
                        )
                    }
                ResolvedNoteTemplate(
                    id = id,
                    title = context.getString(R.string.template_adhkar_title),
                    body = "",
                    type = NoteType.CHECKLIST,
                    color = spec.color,
                    checklistItems = items
                )
            }
            TemplateId.EQUIPMENT_WORK_LOG -> ResolvedNoteTemplate(
                id = id,
                title = context.getString(R.string.template_worklog_title),
                body = context.getString(R.string.template_worklog_body),
                type = NoteType.TEXT,
                color = spec.color,
                checklistItems = emptyList()
            )
        }
    }
}
