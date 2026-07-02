package com.moly3.cedarjam.core.domain.service

/** A sentence split into its cloze "question" (blanks) and "answer" (filled-in) forms (L2). */
data class ClozeText(
    /** Clozes replaced by `[…]` (or `[hint]` when one was given). */
    val question: String,
    /** Clozes replaced by their hidden content. */
    val answer: String,
    val hasCloze: Boolean,
)

/**
 * Parses Anki-style cloze deletions: `{{c1::answer}}` or `{{c1::answer::hint}}` (L2).
 * Pure and unit-testable; for v1 every cloze in the text is blanked together.
 */
object ClozeParser {

    private val CLOZE = Regex("""\{\{c\d+::(.*?)(?:::([^}]*))?}}""")

    fun parse(text: String): ClozeText {
        if (!CLOZE.containsMatchIn(text)) return ClozeText(text, text, hasCloze = false)
        val question = CLOZE.replace(text) { m ->
            val hint = m.groupValues[2].takeIf { it.isNotBlank() }
            if (hint != null) "[$hint]" else "[…]"
        }
        val answer = CLOZE.replace(text) { m -> m.groupValues[1] }
        return ClozeText(question = question, answer = answer, hasCloze = true)
    }
}
