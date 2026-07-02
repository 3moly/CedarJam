package com.moly3.cedarjam.core.domain.service

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/** Built-in note templates (Z5). Stable ids so the UI can localise their display names. */
enum class NoteTemplateId { Blank, Daily, Vocabulary, Book }

data class NoteTemplate(
    val id: NoteTemplateId,
    /** Base file name; may contain tokens (e.g. "{{date}}"). null → caller's default ("Untitled"). */
    val fileBaseName: String?,
    /** Initial markdown body; may contain {{title}} / {{date}} / {{time}} tokens. Empty = blank note. */
    val body: String,
)

/** Blank is intentionally first so "new note" stays one tap away. */
val builtInNoteTemplates: List<NoteTemplate> = listOf(
    NoteTemplate(NoteTemplateId.Blank, fileBaseName = null, body = ""),
    NoteTemplate(
        id = NoteTemplateId.Daily,
        fileBaseName = "{{date}}",
        body = "# {{date}}\n\n## Notes\n\n",
    ),
    NoteTemplate(
        id = NoteTemplateId.Vocabulary,
        fileBaseName = null,
        body = "# {{title}}\n\n- **Translation:** \n- **Pronunciation:** \n- **Example:** \n\nRelated: [[]]\n",
    ),
    NoteTemplate(
        id = NoteTemplateId.Book,
        fileBaseName = null,
        body = "# {{title}}\n\n- **Author:** \n- **Status:** \n- **Rating:** \n\n## Notes\n\n",
    ),
)

/**
 * Substitutes `{{title}}`, `{{date}}` (ISO `yyyy-MM-dd`) and `{{time}}` (`HH:mm`) tokens.
 * Pure and time-zone aware; unit-testable without a UI.
 */
@OptIn(ExperimentalTime::class)
fun renderNoteTemplate(text: String, title: String, nowMs: Long): String {
    val dt = Instant.fromEpochMilliseconds(nowMs).toLocalDateTime(TimeZone.currentSystemDefault())
    fun Int.pad() = toString().padStart(2, '0')
    val date = dt.date.toString()
    val time = "${dt.hour.pad()}:${dt.minute.pad()}"
    return text
        .replace("{{title}}", title)
        .replace("{{date}}", date)
        .replace("{{time}}", time)
}
