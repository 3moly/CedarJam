package com.moly3.cedarjam.core.domain.service

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.moly3.cedarjam.core.domain.features.search.ItemType
import com.moly3.cedarjam.core.domain.features.search.SearchEngine
import com.moly3.cedarjam.core.domain.features.search.SearchSyntaxException
import com.moly3.cedarjam.core.domain.features.search.Searchable
import com.moly3.cedarjam.core.domain.func.combine
import com.moly3.cedarjam.core.domain.func.normalizeText
import com.moly3.cedarjam.core.domain.func.nowInMs
import com.moly3.cedarjam.core.domain.func.shareScope
import com.moly3.cedarjam.core.domain.io
import com.moly3.cedarjam.core.domain.model.AnnotationDTO
import com.moly3.cedarjam.core.domain.model.CollectionDTO
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.FileTreeNode
import com.moly3.cedarjam.core.domain.model.FileTreeNode.Companion.getAll
import com.moly3.cedarjam.core.domain.model.FileTypeExt
import com.moly3.cedarjam.core.domain.model.GraphEdge
import com.moly3.cedarjam.core.domain.model.GraphEdgeType
import com.moly3.cedarjam.core.domain.model.incomingEdges
import com.moly3.cedarjam.core.domain.model.ObsidianGraphNode
import com.moly3.cedarjam.core.domain.model.TagAnnotationDTO
import com.moly3.cedarjam.core.domain.model.TagCollectionRowDTO
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.domain.model.TagLinkDTO
import com.moly3.cedarjam.core.domain.model.TagLinkDtoData
import com.moly3.cedarjam.core.domain.model.TagToTagDTO
import com.moly3.cedarjam.core.domain.model.UIState
import com.moly3.cedarjam.core.domain.model.getValueOrNull
import com.moly3.cedarjam.core.domain.model.config.GroupLogic
import com.moly3.cedarjam.core.domain.model.getAnnotationGraphId
import com.moly3.cedarjam.core.domain.model.getCollectionGraphId
import com.moly3.cedarjam.core.domain.model.getCollectionRowGraphId
import com.moly3.cedarjam.core.domain.model.getFileTreeNodeGraphId
import com.moly3.cedarjam.core.domain.model.getGraphId
import com.moly3.cedarjam.core.domain.model.getTagGraphId
import com.moly3.cedarjam.core.domain.model.node.GraphFilter
import com.moly3.cedarjam.core.domain.model.node.ObsidianGraphData
import com.moly3.cedarjam.core.domain.model.toFileType
import com.moly3.cedarjam.core.domain.repository.IAppEnvironment
import com.moly3.cedarjam.core.domain.model.arrowStyle
import com.moly3.dataviz.core.graph.model.ArrowStyle
import com.moly3.dataviz.core.graph.model.Connection
import com.moly3.dataviz.core.graph.model.GraphNode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

class ObsGraphEco(
    private val scope: CoroutineScope,
    appEnvironment: IAppEnvironment,
    private val workspaceSession: WorkspaceSession,
    startTargetId: String? = null,
    config: GraphFilter = GraphFilter.Companion.Default
) {
    private val searchEngine = SearchEngine()
    private val linkResolver = LinkResolver()
    private val contentCache = HashMap<FileCacheKey, String>()
    private val _settingsStateFlow = MutableStateFlow(config)
    private val _targetId = MutableStateFlow(startTargetId)
    val graphState: StateFlow<GraphFilter> = _settingsStateFlow

    private val _groupsStateFlow = MutableStateFlow<List<GroupLogic>>(emptyList())

    private data class FileCacheKey(val path: String, val modifiedTime: Long)

    fun setGraphConfig(config: GraphFilter) {
        scope.launch(io) {
            if (_settingsStateFlow.value != config) {
                _settingsStateFlow.emit(config)
            }
        }
    }

    // ---------------------------------------------------------------------
    // Edge style policy.
    // ---------------------------------------------------------------------
    // Edge styling honours the relation kind (UML-style arrows) via [arrowStyle]:
    // a one-way wiki link gets the typed directional arrowhead, while mutual links
    // (modelled as [GraphEdgeType.None]) fall back to the plain default (no head).
    private fun styleFor(type: GraphEdgeType): ArrowStyle = type.arrowStyle()

    // Mutual edges (directory containment + two-way wiki links, modelled as
    // [GraphEdgeType.None]) are bidirectional; a one-way wiki link
    // ([GraphEdgeType.FileLink]) is directional.
    private fun isMutual(type: GraphEdgeType): Boolean = when (type) {
        GraphEdgeType.None -> true
        is GraphEdgeType.FileLink -> false
    }

    private val isShowTagsFlow = _settingsStateFlow
        .map { if (it.isRealFiles) false else it.isTags }
        .distinctUntilChanged()

    private val isShowCollectionsFlow = _settingsStateFlow
        .map { if (it.isRealFiles) false else it.isCollections }
        .distinctUntilChanged()

    private val isShowRowsFlow = _settingsStateFlow
        .map { if (it.isRealFiles) false else it.isRows }
        .distinctUntilChanged()

    private val isShowAnnotationsFlow = _settingsStateFlow
        .map { if (it.isRealFiles) false else it.isAnnotations }
        .distinctUntilChanged()

    private fun <T> Flow<T>.scoping(): Flow<T> {
        return this
            .flowOn(io)
            .shareScope(scope)
    }

    private val tagLinksFlow: Flow<List<TagLinkDTO>> =
        combine(isShowTagsFlow, workspaceSession.tagLinksFlow) { show, tagLinks ->
            if (show) tagLinks else emptyList()
        }.scoping()

    private val tagToTagsFlow: Flow<List<TagToTagDTO>> =
        combine(isShowTagsFlow, workspaceSession.tagToTagsFlow) { show, tagToTags ->
            if (show) tagToTags else emptyList()
        }.scoping()

    private val tagRowsFlow: Flow<List<TagCollectionRowDTO>> =
        combine(isShowTagsFlow, workspaceSession.tagCollectionRowsFlow) { show, items ->
            if (show) items else emptyList()
        }.scoping()

    private val tagsFlow: Flow<List<TagDTO>> =
        combine(isShowTagsFlow, workspaceSession.tagsFlow) { show, tags ->
            if (show) tags else emptyList()
        }.scoping()

    private val collectionsFlow: Flow<List<CollectionDTO>> =
        combine(isShowCollectionsFlow, workspaceSession.collectionsFlow) { show, items ->
            if (show) items else emptyList()
        }.scoping()

    private val annotationsFlow: Flow<List<AnnotationDTO>> =
        combine(isShowAnnotationsFlow, workspaceSession.annotationsFlow) { show, items ->
            if (show) items else emptyList()
        }.scoping()

    private val tagAnnotationsFlow: Flow<List<TagAnnotationDTO>> =
        combine(isShowAnnotationsFlow, workspaceSession.tagAnnotationsFlow) { show, items ->
            if (show) items else emptyList()
        }.scoping()

    private val collectionRowsFlow: Flow<List<CollectionRowDTO>> =
        combine(isShowRowsFlow, workspaceSession.collectionRowsFlow) { show, items ->
            if (show) items else emptyList()
        }.scoping()

    private val filesFlow: Flow<List<FileTreeNode>> =
        combine(
            _settingsStateFlow
                .map { Pair(it.isShowDirectories, it.isRealFiles) }
                .distinctUntilChanged(),
            workspaceSession.filesFlow.map {
                when (it) {
                    is UIState.Error -> emptyList()
                    is UIState.Loading -> emptyList()
                    is UIState.Success -> it.data.getAll()
                }
            }
        ) { filesConfig, files ->
            val showDirectories = filesConfig.first
            val allFiles = ArrayList<FileTreeNode>(files.size)
            for (item in files) {
                when (item) {
                    is FileTreeNode.Directory -> if (showDirectories) allFiles.add(item)
                    is FileTreeNode.File -> allFiles.add(item)
                }
            }
            allFiles
        }.debounce(150L)
            .scoping()

    private val graphNodesFlow = kotlinx.coroutines.flow.combine(
        collectionsFlow,
        collectionRowsFlow,
        tagsFlow,
        filesFlow,
        annotationsFlow
    ) { collections, rows, tags, files, annotations ->
        val total = collections.size + rows.size + tags.size + files.size + annotations.size
        val graphNodes = ArrayList<ObsidianGraphNode>(total)
        val times = HashMap<Any, Long>(total)
        val ids = HashSet<Any>(total)

        for (item in collections) {
            val graphId = item.getGraphId()
            graphNodes.add(
                GraphNode(
                    id = graphId,
                    name = item.name,
                    colorValue = Color.Gray.value,
                    data = ObsidianGraphData.Collection(id = item.id)
                )
            )
            ids.add(graphId)
            times[graphId] = item.modifiedTime
        }
        for (item in annotations) {
            val graphId = item.getGraphId()
            graphNodes.add(
                GraphNode(
                    id = graphId,
                    name = "annotation: page ${item.dataPoint}",
                    colorValue = Color.Gray.value,
                    data = ObsidianGraphData.Annotation(
                        id = item.id,
                        dataPath = item.dataPath,
                        dataPoint = item.dataPoint
                    )
                )
            )
            ids.add(graphId)
            times[graphId] = item.modifiedTime
        }
        for (item in rows) {
            val graphId = item.getGraphId()
            graphNodes.add(
                GraphNode(
                    id = graphId,
                    name = item.name,
                    colorValue = null,
                    data = ObsidianGraphData.CollectionRow(
                        id = item.id,
                        collectionId = item.collectionId
                    )
                )
            )
            ids.add(graphId)
            times[graphId] = item.modifiedTime
        }
        for (item in tags) {
            val graphId = item.getGraphId()
            graphNodes.add(
                GraphNode(
                    id = graphId,
                    name = item.name,
                    colorValue = item.color.value,
                    data = ObsidianGraphData.Tag(item.id)
                )
            )
            ids.add(graphId)
            times[graphId] = item.modifiedTime
        }
        for (item in files) {
            val graphId = item.getGraphId()
            graphNodes.add(
                GraphNode(
                    id = graphId,
                    name = item.getShortName(),
                    colorValue = Color.Gray.value,
                    data = ObsidianGraphData.File(
                        item.getRelativePath(),
                        isDirectory = item.isDirectory(),
                        extension = item.getExtension(),
                        fullPath = item.getFullPath()
                    )
                )
            )
            ids.add(graphId)
            times[graphId] = item.modifiedTime
        }

        Triple<Set<Any>, List<ObsidianGraphNode>, Map<Any, Long>>(ids, graphNodes, times)
    }.scoping()


    @OptIn(ExperimentalTime::class)
    private fun makeGradation(
        modifiedTimes: Map<Any, Long>,
        filtered: List<ObsidianGraphNode>,
        primaryColor: Color,
        defaultColor: Color
    ): List<ObsidianGraphNode> {
        val maxLastTime = Clock.System.now().toEpochMilliseconds()

        var minLastTime = Long.MAX_VALUE
        for (item in filtered) {
            val t = modifiedTimes[item.id] ?: 0L
            if (t > 0 && t < minLastTime) minLastTime = t
        }
        if (minLastTime == Long.MAX_VALUE) minLastTime = 0L

        val range = (maxLastTime - minLastTime).takeIf { it > 0 } ?: 1L
        val rangeF = range.toFloat()

        return filtered.map { item ->
            val t = modifiedTimes[item.id] ?: 0L
            val fraction = ((t - minLastTime).toFloat() / rangeF).coerceIn(0f, 1f)
            val blendedColor = lerp(defaultColor, primaryColor, fraction)
            item.copy(colorValue = blendedColor.value)
        }
    }

    /**
     * Mutates a MutableList<GraphEdge> by appending a single edge.
     * When the edge type is mutual, also appends the reverse edge.
     * Self-loops are skipped silently.
     */
    private inline fun MutableList<GraphEdge>.add(
        from: String,
        to: String,
        type: GraphEdgeType,
    ) {
        if (from == to) return // skip self-loops at the source
        add(GraphEdge(from, to, type))
        if (isMutual(type)) {
            add(GraphEdge(to, from, type))
        }
    }

    /**
     * Reachability filter for the directional Connection adjacency.
     *
     * 1. Walk backwards from targetId through reverse edges to gather every
     *    node that can reach the target ("sources").
     * 2. Walk forwards from those sources to gather every node reachable
     *    from them ("visibleNodes").
     * 3. Keep only Connections whose source AND target are visible.
     */
    fun filterConnections(
        connections: Map<String, List<Connection<String>>>,
        targetId: String,
    ): Map<String, List<Connection<String>>> {

        val reverse = HashMap<String, MutableList<String>>(connections.size)
        for ((from, conns) in connections) {
            for (c in conns) {
                if (c.target == from) continue
                reverse.getOrPut(c.target) { ArrayList(2) }.add(from)
            }
        }

        val sources = HashSet<String>()
        val stack = ArrayDeque<String>()
        stack.addLast(targetId)
        sources.add(targetId)
        while (stack.isNotEmpty()) {
            val node = stack.removeLast()
            val prevs = reverse[node] ?: continue
            for (prev in prevs) {
                if (sources.add(prev)) stack.addLast(prev)
            }
        }

        val visibleNodes = HashSet<String>(sources.size * 2)
        val forwardStack = ArrayDeque<String>(sources.size)
        for (s in sources) forwardStack.addLast(s)
        while (forwardStack.isNotEmpty()) {
            val node = forwardStack.removeLast()
            if (visibleNodes.add(node)) {
                val nexts = connections[node] ?: continue
                for (c in nexts) forwardStack.addLast(c.target)
            }
        }

        val result = HashMap<String, List<Connection<String>>>(visibleNodes.size)
        for ((k, v) in connections) {
            if (k !in visibleNodes) continue
            val filtered = ArrayList<Connection<String>>(v.size)
            for (c in v) {
                if (c.target in visibleNodes) filtered.add(c)
            }
            result[k] = filtered
        }
        return result
    }

    /**
     * Local-graph filter: keep only nodes within [depth] undirected hops of
     * [targetId] (BFS over both edge directions, since a local graph shows
     * neighbors regardless of link direction), then retain connections whose
     * endpoints are both visible. [depth] <= 0 falls back to [filterConnections]
     * (whole connected component).
     */
    fun filterConnectionsWithinDepth(
        connections: Map<String, List<Connection<String>>>,
        targetId: String,
        depth: Int,
    ): Map<String, List<Connection<String>>> {
        if (depth <= 0) return filterConnections(connections, targetId)

        // Undirected adjacency so a hop counts in either direction.
        val neighbors = HashMap<String, MutableSet<String>>(connections.size)
        for ((from, conns) in connections) {
            for (c in conns) {
                if (c.target == from) continue
                neighbors.getOrPut(from) { HashSet(4) }.add(c.target)
                neighbors.getOrPut(c.target) { HashSet(4) }.add(from)
            }
        }

        val visible = HashSet<String>()
        visible.add(targetId)
        var frontier = listOf(targetId)
        repeat(depth) {
            val next = ArrayList<String>()
            for (node in frontier) {
                val ns = neighbors[node] ?: continue
                for (n in ns) if (visible.add(n)) next.add(n)
            }
            if (next.isEmpty()) return@repeat
            frontier = next
        }

        val result = HashMap<String, List<Connection<String>>>(visible.size)
        for ((from, conns) in connections) {
            if (from !in visible) continue
            val filtered = ArrayList<Connection<String>>(conns.size)
            for (c in conns) {
                if (c.target in visible) filtered.add(c)
            }
            result[from] = filtered
        }
        return result
    }

    private val rawFileTextFlow: Flow<Map<String, String>> = kotlinx.coroutines.flow.combine(
        filesFlow,
        // Re-scan ~300ms after a note is saved. A just-edited note keeps its old mtime in
        // the in-memory tree, so drop its cached text here to force a fresh read.
        workspaceSession.noteEditsFlow
            .debounce(EDIT_REFRESH_DEBOUNCE_MS)
            .onStart { emit("") },
    ) { files, editedRelativePath ->
        if (editedRelativePath.isNotBlank()) {
            contentCache.keys.removeAll { it.path.endsWith(editedRelativePath) }
        }
        files
    }
        .map { files ->
            val ws = workspaceSession.workspaceEnvStateFlow.value
            val result = HashMap<String, String>(files.size)
            val liveKeys = HashSet<FileCacheKey>()

            coroutineScope {
                val deferreds = ArrayList<Deferred<Triple<FileCacheKey, String, String>?>>()

                for (item in files) {
                    if (item !is FileTreeNode.File) continue
                    if (item.name.extension.toFileType() != FileTypeExt.Text) continue

                    val graphId = item.getGraphId()
                    val cacheKey = FileCacheKey(item.getFullPath(), item.modifiedTime)
                    liveKeys.add(cacheKey)

                    val cached = contentCache[cacheKey]
                    if (cached != null) {
                        if (cached.isNotEmpty()) result[graphId] = cached
                        continue
                    }

                    deferreds.add(async(io) {
                        // getNodeText returns a ResultWrapper<String, String>; pull the actual
                        // text out (the old `... as? String` was always null, so the whole text
                        // map came back empty and no wiki-link edges were ever built).
                        val text = ws.getNodeText(item).getValueOrNull() ?: return@async null
                        Triple(cacheKey, graphId, text)
                    })
                }

                for (d in deferreds) {
                    val triple = d.await() ?: continue
                    contentCache[triple.first] = triple.third
                    if (triple.third.isNotEmpty()) result[triple.second] = triple.third
                }
            }

            if (contentCache.size > liveKeys.size) {
                contentCache.keys.retainAll(liveKeys)
            }

            @Suppress("USELESS_CAST")
            result as Map<String, String>
        }
        .scoping()

    // Declared here (after [rawFileTextFlow], before the node/edge consumers below) so
    // construction-time initialization order is valid — these feed both the node set
    // (ghosts) and the edge set.
    private val wikiLinkScanFlow: Flow<WikiLinkScan> = kotlinx.coroutines.flow.combine(
        filesFlow,
        rawFileTextFlow,
        collectionRowsFlow,
        tagsFlow,
    ) { files, rawTexts, rows, tags ->
        // Resolve links through LinkResolver so edge ids match real node ids
        // (files keyed by relative path, rows/tags by their graph id). This also
        // lets `[[tag:..]]` / `[[row:..]]` links connect to those nodes.
        val filePaths = files.filterIsInstance<FileTreeNode.File>().map { it.getRelativePath() }
        val resolverWorkspace =
            LinkResolver.Workspace(filePaths, rows, tags, buildFileAliases(files, rawTexts))

        buildWikiLinkEdges(
            files = files,
            rawTexts = rawTexts,
            rows = rows,
            resolver = linkResolver,
            resolverWorkspace = resolverWorkspace,
        )
    }.scoping()

    private val fileLinkEdgesFlow: Flow<List<GraphEdge>> =
        wikiLinkScanFlow.map { it.edges }.scoping()

    /** Ghost (unresolved `[[ ]]`) targets: graphId -> display label. Drives missing-note nodes. */
    private val ghostTargetsFlow: Flow<Map<String, String>> =
        wikiLinkScanFlow.map { it.ghostTargets }.distinctUntilChanged().scoping()

    /**
     * Real graph nodes plus "ghost" nodes for unresolved `[[ ]]` links, so a link to a
     * not-yet-created note still shows (faded, Obsidian-style). Ghosts only appear when
     * something actually points at them, so they never become free-floating orphans.
     */
    private val graphNodesWithGhostsFlow: Flow<Triple<Set<Any>, List<ObsidianGraphNode>, Map<Any, Long>>> =
        kotlinx.coroutines.flow.combine(
            graphNodesFlow,
            ghostTargetsFlow,
        ) { (ids, nodes, times), ghosts ->
            if (ghosts.isEmpty()) return@combine Triple(ids, nodes, times)
            val newIds = HashSet<Any>(ids)
            val newNodes = ArrayList(nodes)
            val newTimes = HashMap(times)
            for ((ghostId, label) in ghosts) {
                if (newIds.add(ghostId)) {
                    newNodes.add(
                        GraphNode(
                            id = ghostId,
                            name = label,
                            colorValue = GHOST_NODE_COLOR,
                            data = ObsidianGraphData.Unresolved(label),
                        )
                    )
                    newTimes[ghostId] = 0L
                }
            }
            Triple<Set<Any>, List<ObsidianGraphNode>, Map<Any, Long>>(newIds, newNodes, newTimes)
        }.scoping()

    private val isIndexContentFlow = _settingsStateFlow
        .map { it.isIndexFileContent }
        .distinctUntilChanged()

    private val fileContentFlow: Flow<Map<String, String>> =
        combine(isIndexContentFlow, rawFileTextFlow) { on, texts ->
            if (on) texts else emptyMap()
        }.scoping()

    private val searchQueryFlow = _settingsStateFlow
        .map { it.search }
        .distinctUntilChanged()

    val searchablesWithIdFlow: Flow<Map<String, Searchable>> = combine(
        collectionsFlow,
        collectionRowsFlow,
        tagsFlow,
        filesFlow,
        annotationsFlow,
        fileContentFlow,
    ) { collections, rows, tags, files, annotations, fileContent ->

        val total = collections.size + rows.size + tags.size + files.size + annotations.size
        val out = HashMap<String, Searchable>(total)

        for (item in collections) {
            val graphId = item.getGraphId()
            out[graphId] = Searchable(
                type = ItemType.COLLECTION,
                fileName = item.name,
                path = graphId,
                content = "",
            )
        }

        for (item in tags) {
            val graphId = item.getGraphId()
            out[graphId] = Searchable(
                type = ItemType.TAG,
                fileName = item.name,
                path = graphId,
                content = "",
                tags = setOf(item.name),
            )
        }

        for (item in rows) {
            val graphId = item.getGraphId()
            out[graphId] = Searchable(
                type = ItemType.ROW,
                fileName = item.name,
                path = item.fileRelativePath ?: graphId,
                content = buildString {
                    item.exampleSentence?.let { appendLine(it) }
                    item.translation?.let { appendLine(it) }
                    item.pronunciation?.let { appendLine(it) }
                }.trim(),
            )
        }

        for (item in annotations) {
            val graphId = item.getGraphId()
            out[graphId] = Searchable(
                type = ItemType.ANNOTATION,
                fileName = "annotation: page ${item.dataPoint}",
                path = item.dataPath,
                content = "",
            )
        }

        for (item in files) {
            val graphId = item.getGraphId()
            out[graphId] = Searchable(
                type = ItemType.FILE,
                fileName = item.getFullName(),
                path = item.getRelativePath(),
                content = fileContent[graphId] ?: "",
            )
        }

        out
    }.scoping()


    private val searchMatchIdsFlow: Flow<Set<Any>?> = combine(
        searchQueryFlow,
        searchablesWithIdFlow,
    ) { query, searchables ->
        if (query.isBlank()) return@combine null

        val compiled = try {
            searchEngine.compile(query)
        } catch (e: SearchSyntaxException) {
            return@combine null
        }

        val matched = HashSet<Any>(searchables.size)
        for ((graphId, searchable) in searchables) {
            if (searchEngine.matches(compiled, searchable)) {
                matched.add(graphId)
            }
        }
        matched
    }.scoping()


    fun setGroups(groups: List<GroupLogic>) {
        val filteredGroups = groups.filter { d -> d.isVisible }
        scope.launch(io) {
            if (_groupsStateFlow.value != filteredGroups) {
                _groupsStateFlow.emit(filteredGroups)
            }
        }
    }

    val nodeLandsFlow: Flow<Map<String, List<String>>> = combine(
        _groupsStateFlow,
        searchablesWithIdFlow
    ) { groups, searchables ->
        val result = HashMap<String, MutableList<String>>()

        for (group in groups) {
            if (group.filter.isBlank()) continue

            val compiled = try {
                searchEngine.compile(group.filter)
            } catch (e: SearchSyntaxException) {
                continue
            }

            for ((graphId, searchable) in searchables) {
                if (searchEngine.matches(compiled, searchable)) {
                    result.getOrPut(graphId) { ArrayList(2) }.add(group.name)
                }
            }
        }

        @Suppress("UNCHECKED_CAST")
        result as Map<String, List<String>>
    }.scoping()

    private val nodeGroupColorsFlow: Flow<Map<String, ULong>> = combine(
        _groupsStateFlow,
        searchablesWithIdFlow
    ) { groups, searchables ->
        val result = HashMap<String, ULong>()

        for (group in groups) {
            if (group.filter.isBlank()) continue

            val compiled = try {
                searchEngine.compile(group.filter)
            } catch (e: SearchSyntaxException) {
                continue
            }

            for ((graphId, searchable) in searchables) {
                if (!result.containsKey(graphId) && searchEngine.matches(compiled, searchable)) {
                    result[graphId] = group.color.value
                }
            }
        }
        result
    }.scoping()

    /** Z8: per-row-node colours by SRS maturity, when `isColorByMastery` is on. */
    private val masteryColorsFlow: Flow<Map<String, ULong>> =
        kotlinx.coroutines.flow.combine(
            _settingsStateFlow.map { it.isColorByMastery }.distinctUntilChanged(),
            collectionRowsFlow,
        ) { enabled, rows ->
            if (!enabled) emptyMap()
            else rows.associate { row -> row.id.getCollectionRowGraphId() to masteryColorValue(row) }
        }.scoping()

    private val coloredGraphNodesFlow: Flow<Triple<Set<Any>, List<ObsidianGraphNode>, Map<Any, Long>>> =
        kotlinx.coroutines.flow.combine(
            graphNodesWithGhostsFlow,
            nodeGroupColorsFlow,
            masteryColorsFlow,
        ) { (validIds, nodes, times), groupColors, masteryColors ->
            // Mastery colours (when enabled) take precedence over user group colours.
            val colorOverrides = if (masteryColors.isEmpty()) groupColors else groupColors + masteryColors
            val coloredNodes = if (colorOverrides.isEmpty()) {
                nodes
            } else {
                nodes.map { node ->
                    val key = node.id as? String ?: node.id.toString()
                    val overrideColor = colorOverrides[key]
                    if (overrideColor != null) node.copy(colorValue = overrideColor) else node
                }
            }
            Triple(validIds, coloredNodes, times)
        }.scoping()

    private val gradatedGraphNodesFlow: Flow<Pair<Set<Any>, List<ObsidianGraphNode>>> =
        kotlinx.coroutines.flow.combine(
            _settingsStateFlow.map { it.isGradations }.distinctUntilChanged(),
            coloredGraphNodesFlow,
            appEnvironment.getAppSettingsFlow().map { it.theme.primaryColor }
                .distinctUntilChanged(),
            appEnvironment.getAppSettingsFlow().map { it.theme.colors.primaryFont }
                .distinctUntilChanged()
        ) { gradations, triple, primaryColor, defaultColor ->
            val nodes = if (gradations) {
                makeGradation(
                    triple.third,
                    triple.second,
                    primaryColor = primaryColor,
                    defaultColor = defaultColor
                )
            } else {
                triple.second
            }
            Pair(triple.first, nodes)
        }.scoping()



    private val metadataEdgesFlow: Flow<List<GraphEdge>> =
        combine(
            collectionRowsFlow,
            tagToTagsFlow,
            tagLinksFlow,
            tagRowsFlow,
            annotationsFlow,
            tagAnnotationsFlow
        ) { rows, tagToTags, tagLinks, tagRows, annotations, tagAnnotations ->
            val edges = ArrayList<GraphEdge>(
                rows.size * 2 +
                        tagToTags.size +
                        tagLinks.size +
                        annotations.size * 2 + 16 +
                        tagAnnotations.size * 2
            )

            // 1) Annotations
            for (item in annotations) {
                val annId = item.getGraphId()
                edges.add(
                    annId,
                    item.dataPath.getFileTreeNodeGraphId(),
                    GraphEdgeType.None
                )
                if (item.rowId != null) {
                    edges.add(
                        annId,
                        item.rowId.getCollectionRowGraphId(),
                        GraphEdgeType.None
                    )
                }
            }

            // 2) Collection rows
            for (item in rows) {
                val rowId = item.getGraphId()
                edges.add(
                    rowId,
                    item.collectionId.getCollectionGraphId(),
                    GraphEdgeType.None
                )
                val rel = item.fileRelativePath
                if (!rel.isNullOrEmpty()) {
                    edges.add(rowId, rel.getFileTreeNodeGraphId(), GraphEdgeType.None)
                }
            }

            // 3) Tag-row links
            for (item in tagRows) {
                edges.add(
                    item.tagId.getTagGraphId(),
                    item.rowId.getCollectionRowGraphId(),
                    GraphEdgeType.None,
                )
            }

            // 4) Tag links to files
            for (tagLink in tagLinks) {
                val tagGraphId = tagLink.tagId.getTagGraphId()
                when (val data = tagLink.data) {
                    is TagLinkDtoData.FileNode -> {
                        edges.add(
                            tagGraphId,
                            data.relativePath.getFileTreeNodeGraphId(),
                            GraphEdgeType.None,
                        )
                    }
                }
            }

            // 5) Tag-to-tag
            for (item in tagToTags) {
                edges.add(
                    item.secondTagId.getTagGraphId(),
                    item.firstTagId.getTagGraphId(),
                    GraphEdgeType.None,
                )
            }

            // 6) Tag-to-Annotation
            for (item in tagAnnotations) {
                edges.add(
                    item.annotationId.getAnnotationGraphId(),
                    item.tagId.getTagGraphId(),
                    GraphEdgeType.None,
                )
            }

            edges
        }.scoping()


    private val oldConnectionsFlow: Flow<List<GraphEdge>> = combine(
        fileLinkEdgesFlow,
        metadataEdgesFlow,
    ) { fileEdges, metaEdges ->
        val merged = ArrayList<GraphEdge>(fileEdges.size + metaEdges.size)
        merged.addAll(fileEdges)
        merged.addAll(metaEdges)
        merged
    }.scoping()

    /**
     * Directional Connection adjacency, scoped to currently-visible nodes.
     *
     * BUG FIX: previously edges to nodes that were toggled off (e.g. a
     * CollectionRow -> hidden Collection) still ended up in the adjacency,
     * which caused two visible problems:
     *
     *   1. With isOrphans=false, a row whose ONLY edge pointed at a hidden
     *      collection looked "connected" in the orphan-filter pass (because
     *      the unfiltered adjacency still listed an edge), so it stayed
     *      visible — but then [nodesFlow] rendered it with zero connections
     *      because the target wasn't in the nodes set.
     *   2. Edges pointing at non-existent nodes leaked into the renderer.
     *
     * Fix: combine the adjacency build with validIds and drop any edge whose
     * endpoint is not currently visible. Now "connected" and "rendered" mean
     * the same thing.
     */
    private val adjacencyFlow: Flow<Map<String, List<Connection<String>>>> =
        kotlinx.coroutines.flow.combine(
            oldConnectionsFlow,
            graphNodesWithGhostsFlow,
        ) { edges, (validIds, _, _) ->
            edgesToConnectionAdjacency(edges, validIds)
        }.scoping()

    val connectionsFlow: Flow<Map<String, List<Connection<String>>>> = combine(
        adjacencyFlow,
        _targetId,
        _settingsStateFlow.map { it.localDepth }.distinctUntilChanged(),
    ) { adjacency, targetId, localDepth ->
        if (targetId != null) {
            filterConnectionsWithinDepth(adjacency, targetId, localDepth)
        } else {
            adjacency
        }
    }.scoping()

    /**
     * "Linked references" feed for a single node: every edge pointing at
     * [graphId], reactively. Driven by the same merged edge list the graph
     * itself uses, so it stays in sync.
     */
    fun backlinksOf(graphId: String): Flow<List<GraphEdge>> =
        oldConnectionsFlow
            .map { edges -> edges.incomingEdges(graphId) }
            .distinctUntilChanged()

    /**
     * All edges connected to [graphId] in either direction.
     */
    fun connectionsOf(graphId: String): Flow<List<GraphEdge>> =
        oldConnectionsFlow
            .map { edges ->
                edges.filter { it.target1 == graphId || it.target2 == graphId }
            }
            .distinctUntilChanged()

    /** relativePath → frontmatter `aliases:` for every file with cached text (Z2). */
    private fun buildFileAliases(
        files: List<FileTreeNode>,
        texts: Map<String, String>,
    ): Map<String, List<String>> {
        val out = HashMap<String, List<String>>()
        for (node in files) {
            if (node !is FileTreeNode.File) continue
            val text = texts[node.getGraphId()] ?: continue
            val aliases = parseNoteAliases(text)
            if (aliases.isNotEmpty()) out[node.getRelativePath()] = aliases
        }
        return out
    }

    /** Cached alias index so on-demand resolvers (editor / row clicks) can resolve `[[alias]]` (Z2). */
    val fileAliasesFlow: Flow<Map<String, List<String>>> =
        kotlinx.coroutines.flow.combine(filesFlow, rawFileTextFlow) { files, texts ->
            buildFileAliases(files, texts)
        }.distinctUntilChanged()

    /**
     * Backlinks panel feed (E1.4) for a file: other files whose `[[ ]]` links
     * resolve to [targetRelativePath], plus collection rows attached to it.
     * Computed directly via [LinkResolver] (correct regardless of graph-id
     * keying) while reusing the already-cached [rawFileTextFlow].
     */
    fun fileBacklinksFlow(targetRelativePath: String): Flow<List<BacklinkRef>> =
        combine(
            filesFlow,
            rawFileTextFlow,
            collectionRowsFlow,
            // Unfiltered tags/annotations/links so a PDF always shows its highlights and
            // their tags, regardless of the user's graph display toggles.
            workspaceSession.tagsFlow,
            workspaceSession.annotationsFlow,
            workspaceSession.tagAnnotationsFlow,
        ) { files, texts, rows, tags, annotations, tagAnnotations ->
            val sources = ArrayList<BacklinkComputer.FileSource>(files.size)
            val filePaths = ArrayList<String>(files.size)
            for (node in files) {
                if (node !is FileTreeNode.File) continue
                val relativePath = node.getRelativePath()
                filePaths.add(relativePath)
                val text = texts[node.getGraphId()] ?: continue
                sources.add(BacklinkComputer.FileSource(relativePath, text, node.name.name))
            }
            BacklinkComputer.fileBacklinks(
                targetRelativePath = targetRelativePath,
                sources = sources,
                rows = rows,
                resolverWorkspace = LinkResolver.Workspace(
                    filePaths, rows, tags, buildFileAliases(files, texts),
                ),
                resolver = linkResolver,
                annotations = annotations,
                tagAnnotations = tagAnnotations,
                tags = tags,
            )
        }.distinctUntilChanged()

    /**
     * Outgoing-links panel feed (Z7) for a file: the `[[ ]]` links the open note
     * itself contains, resolved for navigation, reusing the cached [rawFileTextFlow].
     */
    fun fileOutgoingLinksFlow(sourceRelativePath: String): Flow<List<OutgoingLink>> =
        kotlinx.coroutines.flow.combine(
            filesFlow,
            rawFileTextFlow,
            collectionRowsFlow,
            tagsFlow,
        ) { files, texts, rows, tags ->
            val filePaths = ArrayList<String>(files.size)
            var sourceText: String? = null
            val target = sourceRelativePath.normalizeText()
            for (node in files) {
                if (node !is FileTreeNode.File) continue
                val relativePath = node.getRelativePath()
                filePaths.add(relativePath)
                if (relativePath.normalizeText() == target) {
                    sourceText = texts[node.getGraphId()]
                }
            }
            val text = sourceText ?: return@combine emptyList()
            OutgoingLinkComputer.outgoingLinks(
                sourceText = text,
                sourceRelativePath = sourceRelativePath,
                resolverWorkspace = LinkResolver.Workspace(
                    filePaths, rows, tags, buildFileAliases(files, texts),
                ),
                resolver = linkResolver,
            )
        }.distinctUntilChanged()

    /**
     * Unlinked-mentions feed (Z1) for a file: other notes whose plain text mentions this note's
     * title or one of its `[[aliases]]` without linking it. Reuses the cached [rawFileTextFlow].
     */
    fun fileUnlinkedMentionsFlow(targetRelativePath: String): Flow<List<UnlinkedMention>> =
        kotlinx.coroutines.flow.combine(filesFlow, rawFileTextFlow) { files, texts ->
            val target = targetRelativePath.normalizeText()
            var title: String? = null
            var targetText: String? = null
            val sources = ArrayList<UnlinkedMentionComputer.Source>(files.size)
            for (node in files) {
                if (node !is FileTreeNode.File) continue
                val rel = node.getRelativePath()
                val text = texts[node.getGraphId()] ?: continue
                sources.add(UnlinkedMentionComputer.Source(rel, text, node.name.name))
                if (rel.normalizeText() == target) {
                    title = node.name.name
                    targetText = text
                }
            }
            val noteTitle = title ?: return@combine emptyList()
            val terms = buildList {
                add(noteTitle)
                targetText?.let { addAll(parseNoteAliases(it)) }
            }
            UnlinkedMentionComputer.unlinkedMentions(target, terms, sources)
        }.distinctUntilChanged()

    /** Dataview feed (B2): `predicates -> matching row names` for each `/query …` line in the note. */
    fun fileQueriesFlow(sourceRelativePath: String): Flow<Map<String, List<String>>> =
        kotlinx.coroutines.flow.combine(
            filesFlow,
            rawFileTextFlow,
            collectionRowsFlow,
            workspaceSession.collectionsFlow,
        ) { files, texts, rows, collections ->
            val target = sourceRelativePath.normalizeText()
            val node = files.filterIsInstance<FileTreeNode.File>()
                .firstOrNull { it.getRelativePath().normalizeText() == target }
            val text = node?.let { texts[it.getGraphId()] } ?: return@combine emptyMap()
            val now = nowInMs()
            val collectionNames = collections.associate { it.id to it.name }
            val out = LinkedHashMap<String, List<String>>()
            for (line in text.lineSequence()) {
                val match = QUERY_LINE.matchEntire(line.trim()) ?: continue
                val predicates = match.groupValues[1].trim()
                if (predicates.isEmpty() || out.containsKey(predicates)) continue
                out[predicates] = CedarQuery.execute(predicates, rows, collectionNames, now).map { it.name }
            }
            out
        }.distinctUntilChanged()

    /** Outline / table-of-contents feed (Z7b): the headings of the open note, in order. */
    fun fileHeadingsFlow(targetRelativePath: String): Flow<List<NoteHeading>> =
        kotlinx.coroutines.flow.combine(filesFlow, rawFileTextFlow) { files, texts ->
            val target = targetRelativePath.normalizeText()
            val node = files.filterIsInstance<FileTreeNode.File>()
                .firstOrNull { it.getRelativePath().normalizeText() == target }
                ?: return@combine emptyList()
            val text = texts[node.getGraphId()] ?: return@combine emptyList()
            HeadingParser.parse(text)
        }.distinctUntilChanged()

    /** Vocabulary-coverage feed (L9): how much of the open note is covered by tracked words. */
    fun fileCoverageFlow(sourceRelativePath: String): Flow<CoverageResult> =
        kotlinx.coroutines.flow.combine(
            filesFlow,
            rawFileTextFlow,
            collectionRowsFlow,
        ) { files, texts, rows ->
            val target = sourceRelativePath.normalizeText()
            val node = files.filterIsInstance<FileTreeNode.File>()
                .firstOrNull { it.getRelativePath().normalizeText() == target }
            val text = node?.let { texts[it.getGraphId()] } ?: return@combine CoverageResult(0, 0)
            val known = HashSet<String>()
            for (row in rows) known.addAll(CoverageComputer.tokenize(row.name))
            CoverageComputer.coverage(text, known)
        }.distinctUntilChanged()

    /** Transclusion feed (Z3): `rawInner -> resolved content` for every `![[ ]]` in the open note. */
    fun fileEmbedsFlow(sourceRelativePath: String): Flow<Map<String, String>> =
        kotlinx.coroutines.flow.combine(
            filesFlow,
            rawFileTextFlow,
            collectionRowsFlow,
            tagsFlow,
        ) { files, texts, rows, tags ->
            val target = sourceRelativePath.normalizeText()
            val filePaths = ArrayList<String>(files.size)
            val textsByPath = HashMap<String, String>()
            var sourceText: String? = null
            for (node in files) {
                if (node !is FileTreeNode.File) continue
                val rel = node.getRelativePath()
                filePaths.add(rel)
                val t = texts[node.getGraphId()]
                if (t != null) textsByPath[rel] = t
                if (rel.normalizeText() == target) sourceText = t
            }
            val text = sourceText ?: return@combine emptyMap()
            EmbedComputer.computeEmbeds(
                sourceText = text,
                sourceRelativePath = sourceRelativePath,
                fileTextsByPath = textsByPath,
                resolverWorkspace = LinkResolver.Workspace(
                    filePaths, rows, tags, buildFileAliases(files, texts),
                ),
                resolver = linkResolver,
            )
        }.distinctUntilChanged()

    val nodesFlow = kotlinx.coroutines.flow.combine(
        gradatedGraphNodesFlow,
        connectionsFlow,
        _settingsStateFlow.map { Pair(it.isOrphans, it.maxNodes) }.distinctUntilChanged(),
        searchMatchIdsFlow,
    ) { graphNodes, connections, isOrphansAndMax, searchIds ->
        val (showOrphans, maxNodes) = isOrphansAndMax
        val validIds: Set<Any> = graphNodes.first

        // connections is now already restricted to validIds (see adjacencyFlow),
        // so every endpoint we see here is a node that will actually render.
        val connectedIds: Set<String>? = if (showOrphans) null else {
            val s = HashSet<String>()
            for ((from, conns) in connections) {
                if (conns.isEmpty()) continue
                // Both endpoints already known visible (adjacency filtered).
                // Search filter still applies: a node with all-search-excluded
                // neighbors shouldn't count as "connected".
                var fromHasLiveEdge = false
                for (c in conns) {
                    val target = c.target
                    val passesSearch = searchIds == null || target in searchIds
                    if (passesSearch) {
                        s.add(target)
                        fromHasLiveEdge = true
                    }
                }
                if (fromHasLiveEdge) {
                    val fromPassesSearch = searchIds == null || from in searchIds
                    if (fromPassesSearch) s.add(from)
                }
            }
            s
        }

        val nodes = ArrayList<ObsidianGraphNode>(graphNodes.second.size.coerceAtMost(maxNodes))
        for (node in graphNodes.second) {
            if (nodes.size >= maxNodes) break
            if (searchIds != null && node.id !in searchIds) continue
            if (connectedIds == null || (node.id as? String) in connectedIds) {
                nodes.add(node)
            }
        }
        nodes
    }.scoping()


    /**
     * Build (from -> [Connection]) adjacency from a flat edge list, restricted
     * to [validIds]. Any edge whose source OR target is not a currently
     * visible node is dropped entirely — this is what guarantees rendered
     * nodes never have a phantom connection to a hidden node.
     *
     * Phase 1 walks the input edges and respects [isMutual] (mutual edges
     * contribute both directions, directional edges only one).
     *
     * NOTE: the previous version had a "Phase 2 symmetrize" pass that mirrored
     * every edge regardless of isMutual. That was wrong — directional edge
     * types (annotations -> files, tags -> files, tag -> tag, annotation row
     * links, etc.) became bidirectional, which contradicted [isMutual] and
     * defeated the arrowhead semantics. That pass is removed; directionality
     * is now purely controlled by [isMutual].
     */
    private fun edgesToConnectionAdjacency(
        edges: List<GraphEdge>,
        validIds: Set<Any>,
    ): Map<String, List<Connection<String>>> {

        // (from -> ((target, edgeType) -> Connection))
        val acc =
            HashMap<String, LinkedHashMap<Pair<String, GraphEdgeType>, Connection<String>>>(edges.size)

        fun addOne(from: String, to: String, type: GraphEdgeType) {
            if (from == to) return
            // Drop edges into the void — both endpoints must currently exist.
            if (from !in validIds || to !in validIds) return
            val bucket = acc.getOrPut(from) { LinkedHashMap(4) }
            val key = to to type
            if (key !in bucket) {
                bucket[key] = Connection(target = to, style = styleFor(type))
            }
        }

        for (e in edges) {
            addOne(e.target1, e.target2, e.type)
            if (isMutual(e.type)) {
                addOne(e.target2, e.target1, e.type)
            }
        }

        val out = HashMap<String, List<Connection<String>>>(acc.size)
        for ((from, bucket) in acc) {
            out[from] = bucket.values.toList()
        }
        return out
    }
}

/** A `/query <predicates>` dataview line (B2). */
private val QUERY_LINE = Regex("""^/query\s+(.+)$""")

/** Faded grey for ghost (unresolved-link) nodes so they read as "missing". */
private val GHOST_NODE_COLOR: ULong = Color.Gray.copy(alpha = 0.45f).value

/** How long after the last keystroke the graph re-scans an edited note's links. */
private const val EDIT_REFRESH_DEBOUNCE_MS = 300L

/** Maps a collection row's SRS state to a node colour (Z8): new = blue, learning = amber, mature = green. */
private fun masteryColorValue(row: CollectionRowDTO): ULong {
    val reviews = row.reviewCount ?: 0L
    val interval = row.intervalDays
    return when {
        reviews <= 0L || interval == null -> Color(0xFF1565C0).value // new
        interval >= 21.0 -> Color(0xFF2E7D32).value                 // mature
        else -> Color(0xFFE08A00).value                             // learning
    }
}