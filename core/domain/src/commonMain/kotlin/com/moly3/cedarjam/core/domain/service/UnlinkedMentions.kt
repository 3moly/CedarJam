package com.moly3.cedarjam.core.domain.service

import com.moly3.cedarjam.core.domain.func.normalizeText

/** A note whose plain text mentions the open note's title/alias without `[[linking]]` it (Z1). */
data class UnlinkedMention(
    val relativePath: String,
    val displayName: String,
    /** The surface term that matched (title or one of its aliases) — used to create the link. */
    val term: String,
    val count: Int,
    /** The line where the first unlinked mention occurs — for context preview. */
    val contextLine: String? = null,
)

/**
 * Finds "unlinked mentions": plain-text occurrences of a note's title (or [[aliases]]) in *other*
 * notes that aren't already inside a `[[ ]]` link, and can wrap the first one into a link.
 *
 * Pure and snapshot-based (like [BacklinkComputer] / [OutgoingLinkComputer]); matching is
 * whole-word and case-insensitive. CJK has no spaces so "whole word" there means "not flanked by
 * another letter/digit" — good enough to avoid sub-string noise.
 */
object UnlinkedMentionComputer {

    private val LINK_SPAN = Regex("""\[\[[^\]]*]]""")
    private const val MIN_TERM_LENGTH = 2

    data class Source(val relativePath: String, val text: String, val displayName: String)

    fun unlinkedMentions(
        targetRelativePath: String,
        terms: List<String>,
        sources: List<Source>,
    ): List<UnlinkedMention> {
        val target = targetRelativePath.normalizeText()
        val cleanTerms = terms.asSequence()
            .map { it.trim() }
            .filter { it.length >= MIN_TERM_LENGTH }
            .distinct()
            .toList()
        if (cleanTerms.isEmpty()) return emptyList()

        val out = ArrayList<UnlinkedMention>()
        for (src in sources) {
            if (src.relativePath.normalizeText() == target) continue
            val spans = LINK_SPAN.findAll(src.text).map { it.range }.toList()
            // Prefer the term with the most plain mentions (usually the title over an alias).
            var bestTerm: String? = null
            var bestCount = 0
            for (term in cleanTerms) {
                val c = countUnlinked(src.text, term, spans)
                if (c > bestCount) {
                    bestCount = c
                    bestTerm = term
                }
            }
            if (bestTerm != null) {
                // Extract the line containing the first unlinked mention for context.
                val ctxLine = run {
                    val idx = firstUnlinkedIndex(src.text, bestTerm, spans, 0)
                    if (idx >= 0) {
                        val lineStart = src.text.lastIndexOf('\n', idx).let { if (it < 0) 0 else it + 1 }
                        val lineEnd = src.text.indexOf('\n', idx).let { if (it < 0) src.text.length else it }
                        src.text.substring(lineStart, lineEnd).trim().take(120)
                    } else null
                }
                out.add(UnlinkedMention(src.relativePath, src.displayName, bestTerm, bestCount, ctxLine))
            }
        }
        return out
    }

    /** Wraps the first unlinked occurrence of [term] in [text] with `[[ ]]`; null if none. */
    fun linkFirstMention(text: String, term: String): String? {
        val spans = LINK_SPAN.findAll(text).map { it.range }.toList()
        val idx = firstUnlinkedIndex(text, term, spans, 0)
        if (idx < 0) return null
        val end = idx + term.length
        val matched = text.substring(idx, end)
        return text.substring(0, idx) + "[[" + matched + "]]" + text.substring(end)
    }

    private fun countUnlinked(text: String, term: String, spans: List<IntRange>): Int {
        var count = 0
        var from = 0
        while (true) {
            val idx = firstUnlinkedIndex(text, term, spans, from)
            if (idx < 0) break
            count++
            from = idx + term.length
        }
        return count
    }

    private fun firstUnlinkedIndex(text: String, term: String, spans: List<IntRange>, from: Int): Int {
        var i = from
        while (true) {
            val idx = text.indexOf(term, i, ignoreCase = true)
            if (idx < 0) return -1
            val end = idx + term.length
            val before = if (idx > 0) text[idx - 1] else ' '
            val after = if (end < text.length) text[end] else ' '
            val wholeWord = !before.isLetterOrDigit() && !after.isLetterOrDigit()
            val insideLink = spans.any { idx in it }
            if (wholeWord && !insideLink) return idx
            i = idx + 1
        }
    }
}
