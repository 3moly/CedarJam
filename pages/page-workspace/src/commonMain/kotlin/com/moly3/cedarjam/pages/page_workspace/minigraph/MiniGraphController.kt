package com.moly3.cedarjam.pages.page_workspace.minigraph

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import com.moly3.cedarjam.core.domain.io
import com.moly3.cedarjam.core.domain.model.node.GraphFilter
import com.moly3.cedarjam.core.domain.model.node.ObsidianGraphData
import com.moly3.cedarjam.core.domain.repository.IAppEnvironment
import com.moly3.cedarjam.core.domain.service.ObsGraphEco
import com.moly3.cedarjam.core.domain.service.WorkspaceSession
import com.moly3.cedarjam.core.graphengine.EngineKind
import com.moly3.cedarjam.core.graphengine.graphEngine
import com.moly3.dataviz.core.graph.model.GraphNode
import com.moly3.dataviz.core.graph.model.GraphViewSettings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope

@Immutable
data class MiniGraphNode(
    val id: String,
    val data: ObsidianGraphData?,
    val x: Float,
    val y: Float,
    /** Node colour from the graph (tags carry their own colour); null = default. */
    val colorValue: ULong? = null,
    /** Number of links incident to this node — drives icon size + the count badge. */
    val degree: Int = 0,
)

@Immutable
data class MiniGraphUiState(
    val nodes: List<MiniGraphNode> = emptyList(),
    /** Undirected edges as index pairs into [nodes]. */
    val edges: List<Pair<Int, Int>> = emptyList(),
)

/**
 * Builds the **whole-workspace link map** for the left panel: every connected entity
 * (files, tags, collections, rows, annotations) joined by `[[wiki-links]]` and metadata
 * relations, with directories and orphans removed. It lays the
 * graph out *headlessly* with [com.moly3.cedarjam.core.graphengine.engines.AnchorEngine]
 * (deterministic stress majorization — it converges and then freezes, so the panel costs
 * nothing once settled) and republishes whenever the vault's link structure changes.
 */
class MiniGraphController(
    private val scope: CoroutineScope,
    workspaceSession: WorkspaceSession,
    appEnvironment: IAppEnvironment,
) {
    // The mini-graph mirrors the whole vault — files, tags, collections, rows and
    // annotations — and renders ONLY their link structure ([layout] prunes orphans).
    // Independent of the user's Graph-page filter so the panel is always consistent.
    //
    // IMPORTANT: isRealFiles MUST be false. In ObsGraphEco, isRealFiles = true is a
    // "real files only" mode that force-disables tags/collections/rows/annotations
    // regardless of their own flags (each isShow*Flow is `if (isRealFiles) false else isX`),
    // which strips every metadata edge (e.g. tag-to-tag) and leaves nothing connected.
    //
    // isOrphans = true here lets the eco emit every node; [layout] then keeps only the
    // connected ones, so this controller owns the orphan-pruning policy.
    private val eco = ObsGraphEco(
        scope = scope,
        appEnvironment = appEnvironment,
        workspaceSession = workspaceSession,
        config = GraphFilter(
            search = "",
            maxNodes = MAX_NODES,
            isShowDirectories = false,
            isRealFiles = false,
            isTags = true,
            isRows = true,
            isAnnotations = true,
            isCollections = true,
            isOrphans = true,
            isGradations = false,
            isShowImages = false,
            isIndexFileContent = false,
        ),
    )

    private val _state = MutableStateFlow(MiniGraphUiState())
    val state: StateFlow<MiniGraphUiState> = _state

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    fun start() {
        scope.launch {
            combine(eco.nodesFlow, eco.connectionsFlow) { nodes, connections -> nodes to connections }
                .debounce(DEBOUNCE_MS)
                .distinctUntilChanged()
                .mapLatest { (nodes, connections) -> layout(nodes, connections) }
                .flowOn(io)
                .collect { _state.value = it }
        }
    }

    private suspend fun layout(
        nodes: List<GraphNode<String, ObsidianGraphData>>,
        connections: Map<String, List<com.moly3.dataviz.core.graph.model.Connection<String>>>,
    ): MiniGraphUiState {
        if (nodes.isEmpty()) return MiniGraphUiState()
        val idSet = HashSet<String>(nodes.size)
        for (n in nodes) idSet.add(n.id)

        // Link-only adjacency restricted to surviving notes (drops any stray non-note endpoint).
        val adjacency = HashMap<String, MutableList<String>>()
        for ((from, conns) in connections) {
            if (from !in idSet) continue
            for (c in conns) {
                val to = c.target
                if (to in idSet && to != from) adjacency.getOrPut(from) { ArrayList() }.add(to)
            }
        }

        // Prune orphans (no surviving link in either direction): the panel shows ONLY
        // connected nodes, so it stays a clean link structure.
        val degreeIds = HashSet<String>()
        for ((from, tos) in adjacency) {
            if (tos.isEmpty()) continue
            degreeIds.add(from)
            degreeIds.addAll(tos)
        }
        val keptNodes = nodes.filter { it.id in degreeIds }
        if (keptNodes.isEmpty()) return MiniGraphUiState()

        val keptConnections = adjacency
            .filterKeys { it in degreeIds }
            .mapValues { (_, v) -> v.filter { it in degreeIds } }

        // Headless layout: AtlasEngine (ForceAtlas2/LinLog) packs related notes into
        // tight thematic clusters — reads well as a small static icon map. We run it
        // to rest once (it sleeps), then freeze the coordinates.
        val engine = graphEngine<String, ObsidianGraphData>(EngineKind.ATLAS)
        val coordinates = HashMap<String, Offset>()
        val velocities = HashMap<String, Offset>()
        for (step in 1..MAX_LAYOUT_STEPS) {
            engine.step(keptNodes, keptConnections, LAYOUT_SETTINGS, coordinates, velocities, null, isMoving = true, moveConnectedWhenPaused = true)
            if (engine.isAsleep) break
        }

        val indexOf = HashMap<String, Int>(keptNodes.size)
        keptNodes.forEachIndexed { i, n -> indexOf[n.id] = i }

        val seen = HashSet<Long>()
        val edges = ArrayList<Pair<Int, Int>>()
        for ((from, tos) in keptConnections) {
            val a = indexOf[from] ?: continue
            for (to in tos) {
                val b = indexOf[to] ?: continue
                if (a == b) continue
                val lo = minOf(a, b); val hi = maxOf(a, b)
                val key = lo.toLong() shl 32 or hi.toLong()
                if (seen.add(key)) edges.add(lo to hi)
            }
        }

        // Undirected degree (connection count) per node, from the deduped edges.
        val degrees = IntArray(keptNodes.size)
        for ((a, b) in edges) { degrees[a]++; degrees[b]++ }

        val uiNodes = keptNodes.mapIndexed { i, n ->
            val p = coordinates[n.id] ?: Offset.Zero
            MiniGraphNode(
                id = n.id,
                data = n.data,
                x = p.x,
                y = p.y,
                colorValue = n.colorValue,
                degree = degrees[i],
            )
        }
        return MiniGraphUiState(uiNodes, edges)
    }

    private companion object {
        const val MAX_NODES = 400
        const val MAX_LAYOUT_STEPS = 400
        // The graph eco already debounces text edits (~300ms), so a small debounce here
        // keeps the mini-graph responsive (connections refresh shortly after editing)
        // without re-running the layout on every upstream tick.
        const val DEBOUNCE_MS = 120L
        // Compact layout: tighter than the full graph page so it reads in a narrow panel.
        val LAYOUT_SETTINGS = GraphViewSettings.Default.copy(linkDistance = 22f, circleSize = 5f)
    }
}
