package com.moly3.cedarjam.core.domain.service

import com.moly3.cedarjam.core.domain.features.mdprops.WikiLinkSyntax

/** Distinguishes the target kind so the UI can show type-specific icons/badges. */
enum class OutgoingLinkType { File, Row, Tag, Unknown }

/** A single `[[ ]]` this note points *at* (the outgoing half of the backlinks panel, Z7). */
data class OutgoingLink(
    /** Display text — the alias if one was given, else the raw target. */
    val label: String,
    /** The raw `[[...]]` inner; fed straight back to `Intent.OpenWikiLink` to navigate. */
    val rawTarget: String,
    /** false → a "missing"/red link the panel can fade. */
    val resolved: Boolean,
    /** The kind of target this link resolves to. */
    val linkType: OutgoingLinkType = OutgoingLinkType.Unknown,
)

/**
 * Lists the outgoing wiki-links of a single note, in document order, de-duplicated.
 * Pure and snapshot-based (like [BacklinkComputer]); [ObsGraphEco.fileOutgoingLinksFlow]
 * feeds it the open note's text and the already-cached resolver workspace.
 */
object OutgoingLinkComputer {

    fun outgoingLinks(
        sourceText: String,
        sourceRelativePath: String,
        resolverWorkspace: LinkResolver.Workspace,
        resolver: LinkResolver = LinkResolver(),
    ): List<OutgoingLink> {
        val seen = LinkedHashSet<String>()
        val out = ArrayList<OutgoingLink>()
        for (match in WikiLinkSyntax.findAll(sourceText)) {
            // A bare `[[#heading]]` / `[[^block]]` only points back into this same note.
            if (match.target.isBlank()) continue
            if (!seen.add(match.raw)) continue
            val resolved = resolver.resolve(match, resolverWorkspace, sourceRelativePath)
            val linkType = when (resolved) {
                is ResolvedLink.File -> OutgoingLinkType.File
                is ResolvedLink.Row -> OutgoingLinkType.Row
                is ResolvedLink.Tag -> OutgoingLinkType.Tag
                else -> OutgoingLinkType.Unknown
            }
            out.add(
                OutgoingLink(
                    label = match.displayText,
                    rawTarget = match.raw,
                    resolved = resolved !is ResolvedLink.Unresolved,
                    linkType = linkType,
                )
            )
        }
        return out
    }
}
