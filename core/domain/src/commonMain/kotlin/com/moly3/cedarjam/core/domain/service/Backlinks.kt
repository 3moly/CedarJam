package com.moly3.cedarjam.core.domain.service

import com.moly3.cedarjam.core.domain.features.mdprops.WikiLinkSyntax
import com.moly3.cedarjam.core.domain.func.normalizeText
import com.moly3.cedarjam.core.domain.model.AnnotationDTO
import com.moly3.cedarjam.core.domain.model.AnnotationId
import com.moly3.cedarjam.core.domain.model.CollectionId
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.RowId
import com.moly3.cedarjam.core.domain.model.TagAnnotationDTO
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.domain.model.getAnnotationGraphId
import com.moly3.cedarjam.core.domain.model.getCollectionRowGraphId
import com.moly3.cedarjam.core.domain.model.getFileTreeNodeGraphId
import com.moly3.cedarjam.core.domain.model.getTagGraphId

/** A single "linked reference" pointing at the current node. */
sealed interface BacklinkRef {
    val label: String
    val graphId: String

    data class File(
        val relativePath: String,
        override val label: String,
        /** The line of text containing the [[link]] — null when context is unavailable. */
        val context: String? = null,
    ) : BacklinkRef {
        override val graphId: String get() = relativePath.getFileTreeNodeGraphId()
    }

    data class Row(
        val rowId: RowId,
        val collectionId: CollectionId,
        override val label: String,
    ) : BacklinkRef {
        override val graphId: String get() = rowId.getCollectionRowGraphId()
    }

    data class Tag(
        val tagId: com.moly3.cedarjam.core.domain.model.TagId,
        override val label: String,
    ) : BacklinkRef {
        override val graphId: String get() = tagId.getTagGraphId()
    }

    /** A PDF annotation anchored on this file (so a PDF clearly shows its highlights). */
    data class Annotation(
        val annotationId: AnnotationId,
        override val label: String,
        /** Relative path of the annotated document (the PDF). */
        val dataPath: String,
        val page: Int,
        val description: String,
        /** Normalised highlight rect (0..1) — feeds a crop-thumbnail preview. */
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float,
        /** Tags attached to this annotation, so the card can show them. */
        val tags: List<TagDTO> = emptyList(),
    ) : BacklinkRef {
        override val graphId: String get() = annotationId.getAnnotationGraphId()
    }
}

/**
 * Computes a file's backlinks ("what links here") directly from source text via
 * [LinkResolver], rather than from the graph's adjacency — so it's correct
 * regardless of how graph-node ids are keyed, and reuses E0.1/E0.2.
 *
 * Pure and snapshot-based for unit testing; [ObsGraphEco.fileBacklinksFlow]
 * feeds it the already-cached file texts.
 */
object BacklinkComputer {

    data class FileSource(
        val relativePath: String,
        val text: String,
        val displayName: String,
    )

    fun fileBacklinks(
        targetRelativePath: String,
        sources: List<FileSource>,
        rows: List<CollectionRowDTO>,
        resolverWorkspace: LinkResolver.Workspace,
        resolver: LinkResolver = LinkResolver(),
        annotations: List<AnnotationDTO> = emptyList(),
        tagAnnotations: List<TagAnnotationDTO> = emptyList(),
        tags: List<TagDTO> = emptyList(),
    ): List<BacklinkRef> {
        val target = targetRelativePath.normalizeText()
        val out = ArrayList<BacklinkRef>()
        val tagsByAnnotation = annotationTagsMap(tagAnnotations, tags)

        // Files whose text contains a [[link]] that resolves to this file.
        for (src in sources) {
            if (src.relativePath.normalizeText() == target) continue // skip self-links
            var contextLine: String? = null
            val linksHere = WikiLinkSyntax.findAll(src.text).any { match ->
                val resolved = resolver.resolve(match, resolverWorkspace, src.relativePath)
                val hit = resolved is ResolvedLink.File && resolved.relativePath.normalizeText() == target
                if (hit && contextLine == null) {
                    // Extract the line containing this link match for context preview.
                    val lineStart = src.text.lastIndexOf('\n', match.range.first).let { if (it < 0) 0 else it + 1 }
                    val lineEnd = src.text.indexOf('\n', match.range.first).let { if (it < 0) src.text.length else it }
                    contextLine = src.text.substring(lineStart, lineEnd).trim().take(120)
                }
                hit
            }
            if (linksHere) out.add(BacklinkRef.File(src.relativePath, src.displayName, contextLine))
        }

        // Collection rows attached to this file OR containing wiki links resolving to this file.
        for (row in rows) {
            val isAttached = row.fileRelativePath?.normalizeText() == target
            val linksHere = if (isAttached) false else {
                val fields = listOfNotNull(row.exampleSentence, row.translation)
                fields.any { text ->
                    WikiLinkSyntax.findAll(text).any { match ->
                        val resolved = resolver.resolve(match, resolverWorkspace, row.fileRelativePath)
                        resolved is ResolvedLink.File && resolved.relativePath.normalizeText() == target
                    }
                }
            }
            if (isAttached || linksHere) {
                out.add(BacklinkRef.Row(row.id, row.collectionId, row.name))
            }
        }

        // PDF annotations anchored on this file — so the document shows its highlights.
        for (ann in annotations) {
            if (ann.dataPath.normalizeText() != target) continue
            val page = ann.dataPoint.toInt()
            out.add(
                BacklinkRef.Annotation(
                    annotationId = ann.id,
                    label = ann.description.ifBlank { "Annotation · p.$page" },
                    dataPath = ann.dataPath,
                    page = page,
                    description = ann.description,
                    x = ann.x,
                    y = ann.y,
                    width = ann.width,
                    height = ann.height,
                    tags = tagsByAnnotation[ann.id] ?: emptyList(),
                )
            )
        }

        return out
    }
}

/** Joins tag-annotation links to their tags, grouped by the annotation they belong to. */
fun annotationTagsMap(
    tagAnnotations: List<TagAnnotationDTO>,
    tags: List<TagDTO>,
): Map<AnnotationId, List<TagDTO>> {
    if (tagAnnotations.isEmpty() || tags.isEmpty()) return emptyMap()
    val tagById = tags.associateBy { it.id }
    return tagAnnotations
        .groupBy { it.annotationId }
        .mapValues { (_, links) -> links.mapNotNull { tagById[it.tagId] } }
}
