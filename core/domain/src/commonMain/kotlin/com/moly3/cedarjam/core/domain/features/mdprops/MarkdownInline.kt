package com.moly3.cedarjam.core.domain.features.mdprops

/**
 * One styled run of inline text for reading mode (E1.5). A [wikiTarget] (the raw
 * `[[ ]]` inside, re-parseable) marks a clickable link; otherwise it's plain or
 * bold/italic/code styled text.
 */
data class InlineSpan(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val code: Boolean = false,
    val wikiTarget: String? = null,
)

/**
 * Minimal, non-nested inline Markdown tokenizer for the read view. Recognizes,
 * in priority order: `[[wiki links]]`, `` `code` ``, `**bold**`, `*italic*`.
 * Unclosed markers are treated as plain text.
 */
object MarkdownInline {
    fun parse(text: String): List<InlineSpan> {
        val spans = ArrayList<InlineSpan>()
        val plain = StringBuilder()
        fun flush() {
            if (plain.isNotEmpty()) {
                spans.add(InlineSpan(plain.toString()))
                plain.clear()
            }
        }

        var i = 0
        while (i < text.length) {
            // [[wiki link]]
            if (text.startsWith("[[", i)) {
                val end = text.indexOf("]]", i + 2)
                if (end >= 0) {
                    flush()
                    val inside = text.substring(i + 2, end)
                    val match = WikiLinkSyntax.findAll("[[$inside]]").firstOrNull()
                    spans.add(
                        InlineSpan(
                            text = match?.displayText ?: inside,
                            wikiTarget = match?.raw ?: inside,
                        )
                    )
                    i = end + 2
                    continue
                }
            }
            // `code`
            if (text[i] == '`') {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    flush()
                    spans.add(InlineSpan(text.substring(i + 1, end), code = true))
                    i = end + 1
                    continue
                }
            }
            // **bold** (checked before single-* italic)
            if (text.startsWith("**", i)) {
                val end = text.indexOf("**", i + 2)
                if (end > i + 1) {
                    flush()
                    spans.add(InlineSpan(text.substring(i + 2, end), bold = true))
                    i = end + 2
                    continue
                }
            }
            // *italic*
            if (text[i] == '*') {
                val end = text.indexOf('*', i + 1)
                if (end > i + 1) {
                    flush()
                    spans.add(InlineSpan(text.substring(i + 1, end), italic = true))
                    i = end + 1
                    continue
                }
            }
            plain.append(text[i])
            i++
        }
        flush()
        return spans
    }
}
