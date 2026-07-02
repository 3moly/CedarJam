package com.moly3.cedarjam.core.domain.service

import com.moly3.cedarjam.core.domain.features.mdprops.WikiLinkSyntax
import com.moly3.cedarjam.core.domain.func.normalizeText
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.RowId
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.domain.model.TagId
import com.moly3.cedarjam.core.domain.model.getCollectionRowGraphId
import com.moly3.cedarjam.core.domain.model.getFileTreeNodeGraphId
import com.moly3.cedarjam.core.domain.model.getTagGraphId

/**
 * Outcome of resolving a `[[wiki link]]` target against the current workspace.
 * Every variant exposes a [graphId] so callers can hand it straight to the graph
 * or to navigation without re-deriving ids.
 */
sealed interface ResolvedLink {
    val graphId: String

    data class File(
        val relativePath: String,
        val heading: String? = null,
        val block: String? = null,
    ) : ResolvedLink {
        override val graphId: String get() = relativePath.getFileTreeNodeGraphId()
    }

    data class Row(val rowId: RowId) : ResolvedLink {
        override val graphId: String get() = rowId.getCollectionRowGraphId()
    }

    data class Tag(val tagId: TagId) : ResolvedLink {
        override val graphId: String get() = tagId.getTagGraphId()
    }

    /** Several candidates matched the same target; the UI can disambiguate. */
    data class Ambiguous(val candidates: List<ResolvedLink>) : ResolvedLink {
        override val graphId: String get() = candidates.firstOrNull()?.graphId ?: ""
    }

    /** Nothing matched — a "missing"/red link the user can offer to create. */
    data class Unresolved(val target: String) : ResolvedLink {
        override val graphId: String get() = target.getFileTreeNodeGraphId()
    }
}

/**
 * Resolves a raw `[[target]]` (or a parsed [WikiLinkSyntax.Match]) to a navigable
 * destination. Pure and snapshot-based so it can be unit-tested and driven from
 * either the graph or the editor; callers supply a [Workspace] snapshot built from
 * the same flows [ObsGraphEco] already consumes (files, collection rows, tags).
 *
 * Resolution order (first hit wins):
 *  1. exact relative path (as written, with `.md` fallback, and relative to the source folder)
 *  2. unique note title (file stem)
 *  3. unique collection-row name
 *  4. tag name
 *
 * Title / row / tag matches that are not unique return [ResolvedLink.Ambiguous].
 */
class LinkResolver {

    data class Workspace(
        /** Relative paths of every file in the workspace. */
        val filePaths: List<String>,
        val rows: List<CollectionRowDTO>,
        val tags: List<TagDTO>,
        /** relativePath → its frontmatter `aliases:` (Z2). Defaulted for back-compat. */
        val fileAliases: Map<String, List<String>> = emptyMap(),
    )

    fun resolve(
        target: String,
        workspace: Workspace,
        sourceRelativePath: String? = null,
    ): ResolvedLink {
        val match = WikiLinkSyntax.findAll("[[$target]]").firstOrNull()
            ?: return ResolvedLink.Unresolved(target)
        return resolve(match, workspace, sourceRelativePath)
    }

    fun resolve(
        match: WikiLinkSyntax.Match,
        workspace: Workspace,
        sourceRelativePath: String? = null,
    ): ResolvedLink {
        val rawTarget = match.target.trim()

        // Explicit kinds resolve to exactly that kind (no fallback).
        when (match.kind) {
            WikiLinkSyntax.LinkKind.Tag ->
                return resolveTag(rawTarget, workspace.tags) ?: ResolvedLink.Unresolved(rawTarget)

            WikiLinkSyntax.LinkKind.Row ->
                return resolveRow(rawTarget, workspace.rows) ?: ResolvedLink.Unresolved(rawTarget)

            WikiLinkSyntax.LinkKind.Auto -> Unit // cascade below
        }

        // Auto: a bare `[[#heading]]` points back into the current document.
        if (rawTarget.isEmpty()) {
            return sourceRelativePath
                ?.let { ResolvedLink.File(it, match.heading, match.block) }
                ?: ResolvedLink.Unresolved(match.displayText)
        }

        resolveFile(rawTarget, workspace.filePaths, sourceRelativePath, match)?.let { return it }
        resolveByTitle(rawTarget, workspace.filePaths, match)?.let { return it }
        resolveByAlias(rawTarget, workspace.fileAliases, match)?.let { return it }
        resolveRow(rawTarget, workspace.rows)?.let { return it }
        resolveTag(rawTarget, workspace.tags)?.let { return it }
        return ResolvedLink.Unresolved(rawTarget)
    }

    private fun resolveFile(
        target: String,
        files: List<String>,
        sourceRelativePath: String?,
        match: WikiLinkSyntax.Match,
    ): ResolvedLink.File? {
        val candidates = buildList {
            add(target)
            if (!target.hasMdExtension()) add("$target.md")
            val folder = sourceRelativePath?.substringBeforeLast('/', "")
            if (!folder.isNullOrBlank()) {
                add("$folder/$target")
                if (!target.hasMdExtension()) add("$folder/$target.md")
            }
        }.map { it.normalizeText() }

        for (candidate in candidates) {
            val hit = files.firstOrNull { it.normalizeText().equals(candidate, ignoreCase = true) }
            if (hit != null) return ResolvedLink.File(hit, match.heading, match.block)
        }
        return null
    }

    private fun resolveByTitle(
        target: String,
        files: List<String>,
        match: WikiLinkSyntax.Match,
    ): ResolvedLink? {
        val hits = files.filter { path -> path.fileStem().equals(target, ignoreCase = true) }
        return hits.toResolved { ResolvedLink.File(it, match.heading, match.block) }
    }

    private fun resolveByAlias(
        target: String,
        fileAliases: Map<String, List<String>>,
        match: WikiLinkSyntax.Match,
    ): ResolvedLink? {
        val hits = fileAliases
            .filter { (_, aliases) -> aliases.any { it.equals(target, ignoreCase = true) } }
            .keys
            .toList()
        return hits.toResolved { ResolvedLink.File(it, match.heading, match.block) }
    }

    private fun resolveRow(target: String, rows: List<CollectionRowDTO>): ResolvedLink? {
        val hits = rows.filter { it.name.equals(target, ignoreCase = true) }
        return hits.toResolved { ResolvedLink.Row(it.id) }
    }

    private fun resolveTag(target: String, tags: List<TagDTO>): ResolvedLink? {
        val hits = tags.filter { it.name.equals(target, ignoreCase = true) }
        return hits.toResolved { ResolvedLink.Tag(it.id) }
    }

    private fun <T> List<T>.toResolved(map: (T) -> ResolvedLink): ResolvedLink? = when (size) {
        0 -> null
        1 -> map(first())
        else -> ResolvedLink.Ambiguous(this.map(map))
    }

    private fun String.hasMdExtension(): Boolean = endsWith(".md", ignoreCase = true)

    private fun String.fileStem(): String =
        substringAfterLast('/').substringBeforeLast('.')
}
