package com.moly3.cedarjam.core.domain.service

import com.moly3.cedarjam.core.domain.features.mdprops.WikiLinkSyntax
import com.moly3.cedarjam.core.domain.model.FileTreeNode
import com.moly3.cedarjam.core.domain.model.FileTypeExt
import com.moly3.cedarjam.core.domain.model.GraphEdge
import com.moly3.cedarjam.core.domain.model.GraphEdgeType
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.getGraphId
import com.moly3.cedarjam.core.domain.model.toFileType

/**
 * Result of scanning the workspace for `[[ ]]` links: the graph [edges] plus the
 * "ghost" targets (links that don't resolve to anything yet), keyed by their graph id
 * with a display label — so the graph can render Obsidian-style missing-note nodes.
 */
internal data class WikiLinkScan(
    val edges: List<GraphEdge>,
    val ghostTargets: Map<String, String>,
)

/**
 * Pure wiki-link edge builder, split out of [ObsGraphEco.fileLinkEdgesFlow] so it can
 * be unit-tested with real [FileTreeNode]s.
 *
 * Scans every text file (and collection-row text field) for `[[ ]]` links, resolves
 * them through [resolver], and emits graph edges:
 *  - **directory containment** → mutual [GraphEdgeType.None]
 *  - **two-way wiki link** (A→B and B→A both exist) → mutual default [GraphEdgeType.None]
 *  - **one-way wiki link** → directional [GraphEdgeType.FileLink]
 *  - **unresolved link** (target note not created yet) → directional [GraphEdgeType.FileLink]
 *    to a ghost node (also reported in [WikiLinkScan.ghostTargets]).
 *
 * `rawTexts` is keyed by the file's graph id ([FileTreeNode.getGraphId]).
 */
internal fun buildWikiLinkEdges(
    files: List<FileTreeNode>,
    rawTexts: Map<String, String>,
    rows: List<CollectionRowDTO>,
    resolver: LinkResolver,
    resolverWorkspace: LinkResolver.Workspace,
): WikiLinkScan {
    val edges = ArrayList<GraphEdge>(files.size + 16)
    // Directed wiki-link pairs (source graphId -> target graphId), collected first so
    // we can tell a one-way link from a mutual (two-way) one.
    val linkPairs = LinkedHashSet<Pair<String, String>>()
    // graphId -> display label for links that don't resolve to an existing node.
    val ghostTargets = LinkedHashMap<String, String>()

    fun record(sourceId: String, resolved: ResolvedLink) {
        val target = resolved.graphId
        if (target == sourceId) return
        linkPairs.add(sourceId to target)
        if (resolved is ResolvedLink.Unresolved) {
            ghostTargets[target] = ghostLabel(resolved.target)
        }
    }

    for (node in files) {
        if (node is FileTreeNode.Directory) {
            val dirGraphId = node.getGraphId()
            node.getChildrenOrNull()?.forEach { child ->
                val childId = child.getGraphId()
                if (childId != dirGraphId) {
                    edges.add(GraphEdge(dirGraphId, childId, GraphEdgeType.None))
                    edges.add(GraphEdge(childId, dirGraphId, GraphEdgeType.None))
                }
            }
            continue
        }
        if (node !is FileTreeNode.File) continue
        if (node.name.extension.toFileType() != FileTypeExt.Text) continue

        val fileGraphId = node.getGraphId()
        val text = rawTexts[fileGraphId] ?: continue
        try {
            WikiLinkSyntax.findAll(text).forEach { match ->
                record(fileGraphId, resolver.resolve(match, resolverWorkspace, node.getRelativePath()))
            }
        } catch (_: Exception) {
            // Malformed link syntax in a file should not crash the entire edge flow.
        }
    }

    for (item in rows) {
        val rowId = item.getGraphId()
        val fields = listOfNotNull(item.exampleSentence, item.translation)
        for (text in fields) {
            try {
                WikiLinkSyntax.findAll(text).forEach { match ->
                    record(rowId, resolver.resolve(match, resolverWorkspace, item.fileRelativePath))
                }
            } catch (_: Exception) {
                // Malformed link syntax in a row should not crash the entire edge flow.
            }
        }
    }

    // Mutual links render as the plain default edge (no arrowhead); one-way links (and
    // every ghost link, since a ghost can't link back) keep a directional arrow.
    val emittedMutual = HashSet<Pair<String, String>>()
    for ((from, to) in linkPairs) {
        if (linkPairs.contains(to to from)) {
            val key = if (from <= to) from to to else to to from
            if (emittedMutual.add(key)) {
                edges.add(GraphEdge(key.first, key.second, GraphEdgeType.None))
                edges.add(GraphEdge(key.second, key.first, GraphEdgeType.None))
            }
        } else {
            edges.add(GraphEdge(from, to, GraphEdgeType.FileLink()))
        }
    }

    return WikiLinkScan(edges = edges.distinct(), ghostTargets = ghostTargets)
}

/** A readable label for a ghost node: the link's file stem, falling back to the raw target. */
private fun ghostLabel(target: String): String =
    target.substringAfterLast('/').substringBeforeLast('.').ifBlank { target }
