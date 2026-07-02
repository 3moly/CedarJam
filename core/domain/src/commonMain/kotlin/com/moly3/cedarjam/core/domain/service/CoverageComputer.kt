package com.moly3.cedarjam.core.domain.service

import com.moly3.cedarjam.core.domain.features.mdprops.FrontmatterParser

/** How much of a text is covered by the words you already track (L9). */
data class CoverageResult(val totalWords: Int, val knownWords: Int) {
    val percent: Int get() = if (totalWords == 0) 0 else (knownWords * 100) / totalWords
}

/**
 * Computes vocabulary coverage of a note against a set of known words (L9): the share of a text's
 * word tokens that appear in your vocabulary. Pure, unicode-letter tokenized (no regex classes, so
 * it's portable across KMP targets), frontmatter-stripped, and unit-testable.
 */
object CoverageComputer {

    /** Splits into lowercase letter-runs (drops punctuation, digits, spaces). */
    fun tokenize(text: String): List<String> {
        val out = ArrayList<String>()
        val sb = StringBuilder()
        for (c in text) {
            if (c.isLetter()) {
                sb.append(c.lowercaseChar())
            } else if (sb.isNotEmpty()) {
                out.add(sb.toString())
                sb.setLength(0)
            }
        }
        if (sb.isNotEmpty()) out.add(sb.toString())
        return out
    }

    fun coverage(text: String, knownWords: Set<String>): CoverageResult {
        val body = try {
            FrontmatterParser.parse(text).body
        } catch (_: Exception) {
            text
        }
        val tokens = tokenize(body)
        if (tokens.isEmpty()) return CoverageResult(0, 0)
        var known = 0
        for (token in tokens) if (token in knownWords) known++
        return CoverageResult(totalWords = tokens.size, knownWords = known)
    }
}
