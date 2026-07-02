package com.moly3.cedarjam.core.domain.service

import com.moly3.cedarjam.core.domain.features.mdprops.WikiLinkSyntax
import com.moly3.cedarjam.core.domain.func.normalizeText

/**
 * Rewrites file `[[links]]` when files are renamed/moved (WL-4), so links across
 * the workspace keep pointing at the right note.
 *
 * Shape-preserving: a **path-style** link (`[[folder/Note]]` / `[[folder/Note.md]]`)
 * is repointed to the file's new relative path (keeping the `.md` only if it had
 * one); a **short-name** link (`[[Note]]`) is only changed when the file's *name*
 * changed (a pure move leaves short links valid). `tag:` / `row:` links are never
 * touched.
 */
object LinkRewriter {

    /**
     * @param renames old relative path -> new relative path
     * @return the updated [content], or null if nothing changed.
     */
    fun rewrite(content: String, renames: Map<String, String>): String? {
        if (renames.isEmpty() || !WikiLinkSyntax.hasAny(content)) return null

        val byPath = HashMap<String, String>()      // normalized old path (and w/o .md) -> new path
        val byChangedStem = HashMap<String, String>() // old stem -> new path, only when stem changed
        for ((old, new) in renames) {
            val oldNorm = old.normLower()
            byPath[oldNorm] = new
            byPath[oldNorm.removeSuffix(".md")] = new
            val oldStem = stem(old)
            if (!oldStem.equals(stem(new), ignoreCase = true)) {
                byChangedStem[oldStem.lowercase()] = new
            }
        }

        val matches = WikiLinkSyntax.findAll(content).toList()
        if (matches.isEmpty()) return null

        val sb = StringBuilder(content.length + 16)
        var cursor = 0
        var changed = false
        for (m in matches) {
            sb.append(content, cursor, m.range.first)
            cursor = m.range.last + 1
            val replacement = rewriteMatch(m, byPath, byChangedStem)
            if (replacement != null) {
                sb.append(replacement)
                changed = true
            } else {
                sb.append(content, m.range.first, m.range.last + 1)
            }
        }
        sb.append(content, cursor, content.length)
        return if (changed) sb.toString() else null
    }

    private fun rewriteMatch(
        m: WikiLinkSyntax.Match,
        byPath: Map<String, String>,
        byChangedStem: Map<String, String>,
    ): String? {
        if (m.kind != WikiLinkSyntax.LinkKind.Auto) return null // tags/rows are unaffected
        val t = m.target.trim()
        if (t.isEmpty()) return null

        val hadMd = t.endsWith(".md", ignoreCase = true)
        val pathStyle = t.contains('/') || hadMd

        val newPath: String? = if (pathStyle) {
            byPath[ensureMd(t).normLower()] ?: byPath[t.normLower()]
        } else {
            byChangedStem[t.lowercase()]
        }
        if (newPath == null) return null

        val newTarget = when {
            !pathStyle -> stem(newPath)              // short link -> new short name
            hadMd -> newPath                         // keep explicit .md
            else -> newPath.removeSuffix(".md")      // path without extension
        }
        return buildToken(newTarget, m)
    }

    private fun buildToken(newTarget: String, m: WikiLinkSyntax.Match): String {
        val anchor = when {
            m.heading != null -> "#${m.heading}"
            m.block != null -> "#^${m.block}"
            else -> ""
        }
        val alias = m.alias?.let { "|$it" } ?: ""
        return "[[$newTarget$anchor$alias]]"
    }

    private fun stem(path: String): String = path.substringAfterLast('/').substringBeforeLast('.')

    private fun ensureMd(s: String): String =
        if (s.substringAfterLast('/').contains('.')) s else "$s.md"

    private fun String.normLower(): String = normalizeText().lowercase()
}
