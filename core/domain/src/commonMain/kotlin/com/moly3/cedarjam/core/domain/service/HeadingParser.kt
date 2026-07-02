package com.moly3.cedarjam.core.domain.service

import com.moly3.cedarjam.core.domain.features.mdprops.FrontmatterParser

/** A markdown heading for the outline / table-of-contents panel (Z7b). */
data class NoteHeading(val level: Int, val text: String)

/**
 * Extracts ATX headings (`#`..`######`) from a note, in document order, skipping
 * frontmatter and fenced code blocks. Pure and unit-testable.
 */
object HeadingParser {

    private val HEADING = Regex("""^(#{1,6})\s+(.*\S)\s*$""")

    fun parse(text: String): List<NoteHeading> {
        val body = try {
            FrontmatterParser.parse(text).body
        } catch (_: Exception) {
            text
        }
        val out = ArrayList<NoteHeading>()
        var inFence = false
        for (line in body.lineSequence()) {
            val trimmedStart = line.trimStart()
            if (trimmedStart.startsWith("```") || trimmedStart.startsWith("~~~")) {
                inFence = !inFence
                continue
            }
            if (inFence) continue
            val m = HEADING.matchEntire(line.trimEnd()) ?: continue
            out.add(NoteHeading(level = m.groupValues[1].length, text = m.groupValues[2].trim()))
        }
        return out
    }
}
