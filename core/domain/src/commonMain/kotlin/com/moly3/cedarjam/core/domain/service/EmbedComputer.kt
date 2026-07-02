package com.moly3.cedarjam.core.domain.service

import com.moly3.cedarjam.core.domain.features.mdprops.FrontmatterParser
import com.moly3.cedarjam.core.domain.features.mdprops.WikiLinkSyntax

/**
 * Resolves note transclusions (Z3): `![[note]]`, `![[note#heading]]`, `![[note^block]]`.
 * Pure and snapshot-based — given the open note's text plus every file's text, it returns a
 * `rawInner -> resolved content` map the reader can look up synchronously while rendering.
 */
object EmbedComputer {

    private val EMBED = Regex("""!\[\[([^\]]+)]]""")
    private val HEADING = Regex("""^(#{1,6})\s+(.*\S)\s*$""")

    fun computeEmbeds(
        sourceText: String,
        sourceRelativePath: String,
        fileTextsByPath: Map<String, String>,
        resolverWorkspace: LinkResolver.Workspace,
        resolver: LinkResolver = LinkResolver(),
    ): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for (m in EMBED.findAll(sourceText)) {
            val inner = m.groupValues[1].trim()
            if (inner.isEmpty() || out.containsKey(inner)) continue
            val match = WikiLinkSyntax.findAll("[[$inner]]").firstOrNull() ?: continue
            val resolved = resolver.resolve(match, resolverWorkspace, sourceRelativePath)
            if (resolved is ResolvedLink.File) {
                val text = fileTextsByPath[resolved.relativePath] ?: continue
                out[inner] = extractSection(text, resolved.heading, resolved.block)
            }
        }
        return out
    }

    private fun extractSection(text: String, heading: String?, block: String?): String {
        val body = try {
            FrontmatterParser.parse(text).body
        } catch (_: Exception) {
            text
        }
        return when {
            heading != null -> extractHeadingSection(body, heading)
            block != null -> extractBlock(body, block)
            else -> body.trim()
        }
    }

    /** The heading line plus everything under it, up to the next same-or-higher heading. */
    private fun extractHeadingSection(body: String, heading: String): String {
        val lines = body.lines()
        var start = -1
        var startLevel = 0
        for ((i, line) in lines.withIndex()) {
            val m = HEADING.matchEntire(line.trimEnd()) ?: continue
            if (m.groupValues[2].trim().equals(heading.trim(), ignoreCase = true)) {
                start = i
                startLevel = m.groupValues[1].length
                break
            }
        }
        if (start < 0) return ""
        val sb = StringBuilder()
        for (i in start until lines.size) {
            if (i > start) {
                val m = HEADING.matchEntire(lines[i].trimEnd())
                if (m != null && m.groupValues[1].length <= startLevel) break
            }
            sb.append(lines[i]).append('\n')
        }
        return sb.toString().trim()
    }

    private fun extractBlock(body: String, block: String): String {
        val marker = "^$block"
        for (line in body.lines()) {
            val trimmed = line.trimEnd()
            if (trimmed.endsWith(marker)) return trimmed.removeSuffix(marker).trim()
        }
        return ""
    }
}
