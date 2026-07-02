package com.moly3.cedarjam.core.domain.service

import com.moly3.cedarjam.core.domain.features.mdprops.FrontmatterParser

/**
 * The frontmatter `aliases:` of a note (Z2) — alternative names a `[[link]]` can use.
 * Returns an empty list when absent, empty, or the frontmatter is malformed (never throws).
 */
fun parseNoteAliases(content: String): List<String> =
    try {
        FrontmatterParser.parse(content)
            .stringList("aliases")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?: emptyList()
    } catch (_: Exception) {
        emptyList()
    }
