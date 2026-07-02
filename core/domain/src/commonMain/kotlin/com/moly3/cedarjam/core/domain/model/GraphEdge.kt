package com.moly3.cedarjam.core.domain.model

sealed class GraphEdgeType {
    //    object DirectoryContainsFile : GraphEdgeType()
    data object None : GraphEdgeType()
    data class FileLink(
        val relation: String? = null,
        val kind: RelationKind = RelationKind.Association,
    ) : GraphEdgeType()
//    object AnnotationOnFile : GraphEdgeType()
//    object AnnotationOnRow : GraphEdgeType()
//    object RowInCollection : GraphEdgeType()
//    object RowOnFile : GraphEdgeType()
//    object TagOnRow : GraphEdgeType()
//    object TagOnFile : GraphEdgeType()
//    object TagToTag : GraphEdgeType()
}

data class GraphEdge(
    val target1: String,   // "from"
    val target2: String,   // "to"
    val type: GraphEdgeType,
)

/**
 * Reverse-adjacency: every edge pointing at [graphId] (its incoming "linked
 * references"). Self-loops are dropped and results are de-duplicated by
 * (source, type). File/metadata edges are stored mutually, so for those this is
 * equivalent to all of the node's connections.
 */
fun List<GraphEdge>.incomingEdges(graphId: String): List<GraphEdge> =
    asSequence()
        .filter { it.target2 == graphId && it.target1 != graphId }
        .distinctBy { it.target1 to it.type }
        .toList()