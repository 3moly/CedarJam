package com.moly3.cedarjam.core.domain.model.node

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
@Immutable
data class GraphFilter(
    val search: String,
    val maxNodes: Int,
    val isShowDirectories: Boolean,
    val isRealFiles: Boolean,
    val isTags: Boolean,
    val isRows: Boolean,
    val isAnnotations: Boolean,
    val isCollections: Boolean,
    val isOrphans: Boolean,
    val isGradations: Boolean,
    val isShowImages: Boolean,
    val isIndexFileContent: Boolean,
    /**
     * Local-graph depth: when a target node is set, only nodes within this many
     * hops (undirected) of the target are shown. `0` = unlimited (the whole
     * connected component reachable from the target — the original behavior).
     * Defaulted so older persisted [GraphFilter] settings still deserialize.
     */
    val localDepth: Int = 0,
    /** Z8: colour collection-row nodes by SRS maturity (new / learning / mature). Defaulted. */
    val isColorByMastery: Boolean = false
) {
    companion object {
        val Default = GraphFilter(
            search = "",
            isTags = true,
            isCollections = true,
            isRows = true,
            isAnnotations = true,

            isRealFiles = false,
            isShowDirectories = true,

            isOrphans = true,
            maxNodes = 30_000,
            isGradations = false,
            isShowImages = false,
            isIndexFileContent = false,
            localDepth = 0
        )
    }
}