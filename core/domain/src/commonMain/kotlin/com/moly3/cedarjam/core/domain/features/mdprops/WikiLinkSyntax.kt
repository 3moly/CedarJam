package com.moly3.cedarjam.core.domain.features.mdprops

/**
 * Single source of truth for `[[wiki link]]` parsing across the app — the editor
 * highlight ([WikiLinkVisualTransformation]), clickable navigation, and the graph
 * ([ObsGraphEco]) all go through here.
 *
 * Supported forms:
 *  - `[[target]]`                  — a note/file (default kind)
 *  - `[[folder/sub/target]]`       — sub-folder relative path
 *  - `[[target.md]]`               — explicit relative path with extension
 *  - `[[tag:Name]]`                — a tag
 *  - `[[row:Name]]`                — a collection row
 *  - `[[target|alias]]`            — alias shown in reading mode / display
 *  - `[[target#heading]]`          — link into a heading
 *  - `[[target#^blockId]]`         — link into a block reference
 *  - `[[#heading]]` / `[[#^block]]`— same-document anchor (blank [target])
 */
object WikiLinkSyntax {
    private val PATTERN = Regex("""\[\[([^\[\]\n|]+)(?:\|([^\[\]\n]+))?]]""")

    /** What a `[[ ]]` points at. `Auto` (no prefix) prefers a file, then falls back. */
    enum class LinkKind { Auto, Tag, Row }

    const val TAG_PREFIX = "tag:"
    const val ROW_PREFIX = "row:"

    data class Match(
        /** Inclusive start/end of the whole `[[ ... ]]` in the source text. */
        val range: IntRange,
        /** Link target with the type prefix and `#anchor` stripped. Blank for same-document anchors. */
        val target: String,
        /** The kind named by a `tag:` / `row:` prefix (or [LinkKind.Auto]). */
        val kind: LinkKind = LinkKind.Auto,
        /** Optional `|alias`. */
        val alias: String? = null,
        /** `#heading` part, without the leading `#`. Null when absent or a block ref. */
        val heading: String? = null,
        /** `#^blockId` part, without the leading `#^`. Null when absent. */
        val block: String? = null,
        /** The original inside text (prefix + target + anchor, no alias) — re-parseable. */
        val raw: String = target,
    ) {
        /** What a reader should see: the alias if present, otherwise the target. */
        val displayText: String get() = alias?.takeIf { it.isNotBlank() } ?: target
    }

    fun findAll(text: String): Sequence<Match> =
        PATTERN.findAll(text).map { m ->
            val rawInside = m.groupValues[1].trim()
            val (kind, afterPrefix) = splitKind(rawInside)
            val (path, heading, block) = splitAnchor(afterPrefix)
            Match(
                range = m.range,
                target = path,
                kind = kind,
                alias = m.groupValues.getOrNull(2)?.takeIf { it.isNotBlank() },
                heading = heading,
                block = block,
                raw = rawInside,
            )
        }

    fun hasAny(text: String): Boolean = PATTERN.containsMatchIn(text)

    /** Strips a leading `tag:` / `row:` type prefix. */
    private fun splitKind(rawInside: String): Pair<LinkKind, String> = when {
        rawInside.startsWith(TAG_PREFIX, ignoreCase = true) ->
            LinkKind.Tag to rawInside.substring(TAG_PREFIX.length).trim()

        rawInside.startsWith(ROW_PREFIX, ignoreCase = true) ->
            LinkKind.Row to rawInside.substring(ROW_PREFIX.length).trim()

        else -> LinkKind.Auto to rawInside
    }

    /** Splits `path#heading` / `path#^block` into its parts. */
    private fun splitAnchor(rawTarget: String): Triple<String, String?, String?> {
        val hashIndex = rawTarget.indexOf('#')
        if (hashIndex < 0) return Triple(rawTarget, null, null)
        val path = rawTarget.substring(0, hashIndex).trim()
        val anchor = rawTarget.substring(hashIndex + 1).trim()
        return if (anchor.startsWith('^')) {
            Triple(path, null, anchor.removePrefix("^").trim().takeIf { it.isNotBlank() })
        } else {
            Triple(path, anchor.takeIf { it.isNotBlank() }, null)
        }
    }
}
