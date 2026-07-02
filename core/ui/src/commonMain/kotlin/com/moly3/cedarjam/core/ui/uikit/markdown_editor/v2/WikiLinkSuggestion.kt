package com.moly3.cedarjam.core.ui.uikit.markdown_editor.v2

/**
 * One `[[ ]]` autocomplete candidate (E1.2). [insertText] is what gets written
 * inside the brackets (a note path without `.md`, or a row/tag name); [label] and
 * [secondary] are display-only.
 */
data class WikiLinkSuggestion(
    val insertText: String,
    val label: String,
    val secondary: String? = null,
)

/**
 * Filters [all] candidates against the typed [query]: case-insensitive substring
 * match on label or insert text, ranking prefix matches first, capped at [limit].
 */
fun filterWikiSuggestions(
    all: List<WikiLinkSuggestion>,
    query: String,
    limit: Int = 20,
): List<WikiLinkSuggestion> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return all.take(limit)
    return all.asSequence()
        .filter { it.label.lowercase().contains(q) || it.insertText.lowercase().contains(q) }
        .sortedByDescending { it.label.lowercase().startsWith(q) }
        .take(limit)
        .toList()
}

/** The `[[` start index and the query typed after it. */
internal data class WikiToken(val startIndex: Int, val query: String)

/**
 * Detects an open `[[…` token immediately before [caret]. Returns null when the
 * caret isn't inside an unclosed link — i.e. the token already contains `]`,
 * another `[`, a newline, or a `|` alias separator. Pure for unit testing.
 */
internal fun detectWikiToken(text: String, caret: Int): WikiToken? {
    val c = caret.coerceIn(0, text.length)
    val open = text.lastIndexOf("[[", startIndex = (c - 1).coerceAtLeast(0))
    if (open < 0 || c < open + 2) return null
    val query = text.substring(open + 2, c)
    if (query.any { it == '[' || it == ']' || it == '\n' || it == '|' }) return null
    return WikiToken(open, query)
}

/**
 * Replaces the open `[[query` token (from [startIndex] to [caret]) with
 * `[[insertText]]`. Returns the new text and the caret position after `]]`.
 *
 * When the caret sits inside an **already-closed** link (`[[exa|mple]]` — the user
 * re-picked a suggestion for an existing link), the leftover inner content after
 * the caret up to and including its own closing `]]` is consumed too, so we don't
 * leave a dangling `mple]]` behind. The forward scan bails out if a new `[`/`[[`
 * or a line break appears first, so an unrelated later link is never swallowed.
 */
internal fun applyWikiToken(
    text: String,
    caret: Int,
    startIndex: Int,
    insertText: String,
): Pair<String, Int> {
    val c = caret.coerceIn(0, text.length)
    val safeStart = startIndex.coerceIn(0, c)
    val before = text.substring(0, safeStart)

    val tail = text.substring(c)
    val closing = tail.indexOf("]]")
    val afterStart = if (
        closing >= 0 &&
        tail.substring(0, closing).none { it == '[' || it == '\n' }
    ) {
        c + closing + 2          // skip past the existing link's own `]]`
    } else {
        c
    }
    val after = text.substring(afterStart)

    val inserted = "[[$insertText]]"
    return (before + inserted + after) to (before + inserted).length
}
