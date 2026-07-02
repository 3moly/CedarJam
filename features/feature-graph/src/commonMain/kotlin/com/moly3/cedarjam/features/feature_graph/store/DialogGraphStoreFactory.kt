package com.moly3.cedarjam.features.feature_graph.store

import androidx.compose.ui.geometry.Offset
import com.arkivanov.essenty.lifecycle.Lifecycle
import com.arkivanov.essenty.statekeeper.StateKeeper
import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.moly3.cedarjam.core.domain.dialog.DialogDeleteService
import com.moly3.cedarjam.core.domain.dialog.DialogSelectTagService
import com.moly3.cedarjam.core.domain.func.doNothing
import com.moly3.cedarjam.core.domain.func.nowInMs
import com.moly3.cedarjam.features.feature_graph.Intent
import com.moly3.cedarjam.features.feature_graph.State
import com.moly3.cedarjam.features.feature_graph.State.Companion.fromSaveable
import com.moly3.cedarjam.features.feature_graph.State.Companion.toSaveable
import com.moly3.cedarjam.features.feature_graph.store.DialogGraphStore.*
import com.moly3.cedarjam.features.feature_graph.store.DialogGraphStore.Msg.*
import com.moly3.cedarjam.navigation.BaseExecutor
import com.moly3.cedarjam.navigation.consumeOrDefault
import com.moly3.cedarjam.core.domain.io
import com.moly3.cedarjam.core.domain.model.UIState
import com.moly3.cedarjam.core.domain.model.bind
import com.moly3.cedarjam.core.domain.model.getCollectionRowGraphId
import com.moly3.cedarjam.core.domain.model.getFileTreeNodeGraphId
import com.moly3.cedarjam.core.domain.model.getGraphId
import com.moly3.cedarjam.core.domain.model.getTagGraphId
import com.moly3.cedarjam.core.domain.func.placeNodesCircular
import com.moly3.cedarjam.core.domain.model.request.CreateTagCollectionRowRequest
import com.moly3.cedarjam.core.domain.model.request.CreateTagLinkRequest
import com.moly3.cedarjam.core.domain.model.request.CreateTagToTagRequest
import com.moly3.cedarjam.core.domain.model.resultBlock
import com.moly3.cedarjam.core.domain.model.TagLinkDtoData
import com.moly3.cedarjam.core.domain.service.WorkspaceSession
import com.moly3.cedarjam.core.domain.usecase.IOpenNodeDataUseCase
import com.moly3.cedarjam.features.feature_graph.model.GraphDialogInput
import com.moly3.cedarjam.navigation.Navigator
import com.moly3.cedarjam.navigation.mapper.toRoute
import com.moly3.dataviz.core.graph.model.Connection
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import com.moly3.cedarjam.core.domain.service.BacklinkRef
import com.moly3.cedarjam.core.domain.service.OutgoingLink
import com.moly3.cedarjam.core.domain.service.LinkResolver
import com.moly3.cedarjam.core.domain.service.ResolvedLink
import com.moly3.cedarjam.core.domain.model.FileTreeNode
import com.moly3.cedarjam.core.domain.repository.getCollectionRows
import com.moly3.cedarjam.core.domain.repository.getTags
import com.moly3.cedarjam.core.domain.model.node.ObsidianGraphData
import com.moly3.cedarjam.core.domain.model.ResultWrapper
import com.moly3.cedarjam.core.domain.model.getValueOrNull
import com.moly3.cedarjam.core.domain.model.request.CreateTagRequest
import com.moly3.cedarjam.core.domain.model.NoteReviewDTO
import com.moly3.cedarjam.core.domain.service.ReviewScheduler
import com.moly3.cedarjam.core.domain.service.toCardState
import com.moly3.cedarjam.core.domain.model.FileTreeNode.Companion.getAllFilesByExtension
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO

internal class DialogGraphStoreFactory(
    private val navigator: Navigator,
    private val deleteService: DialogDeleteService,
    private val selectTagService: DialogSelectTagService,
    private val openNodeDataUseCase: IOpenNodeDataUseCase,
    private val workspaceSession: WorkspaceSession,
    private val storeFactory: StoreFactory,
    private val lifecycle: Lifecycle,
    private val targetInput: GraphDialogInput,
    private val openWorkspaceSettings: (Boolean) -> Unit,
    private val openPdfPage: (Int) -> Unit
) {

//    private val openNodeDataUseCase: IOpenNodeDataUseCase get() =
//        d.openNodeDataUseCaseFactory(workspaceSession.fileManagerService)
//    private val selectTagService: DialogSelectTagService get() = d.dialogSelectTagService

    fun create(stateKeeper: StateKeeper): DialogGraphStore = object : DialogGraphStore,
        Store<Intent, State, Unit> by storeFactory.create(
            name = DialogGraphStore::class.simpleName,
            initialState = stateKeeper.consumeOrDefault(
                "DialogGraphStore",
                State.SaveableState.serializer(),
                default = State().toSaveable()
            ).fromSaveable(),
            bootstrapper = SimpleBootstrapper(Unit),
            executorFactory = ::ExecutorImpl,
            reducer = ReducerImpl
        ) {
    }.also {
        stateKeeper.register(
            key = "DialogGraphStore",
            strategy = State.SaveableState.serializer()
        ) {
            it.state.toSaveable()
        }
    }

    private inner class ExecutorImpl :
        BaseExecutor<Intent, Unit, State, Msg, Unit>(lifecycle) {

        private val _isShowNestedConnectionsStateFlow = MutableStateFlow(false)


        private val targetIdFlow = workspaceSession.fileManagerService.fileNodeState.map {
            when (targetInput) {
                is GraphDialogInput.File -> {
                    val foundFile = it.states[targetInput.timestamp]
                    if (foundFile != null) {
                        foundFile.fileNodeRelativePath.getFileTreeNodeGraphId()
                    } else {
                        null
                    }
                }

                is GraphDialogInput.Row -> targetInput.id.getCollectionRowGraphId()
                is GraphDialogInput.Tag -> targetInput.id.getTagGraphId()
            }
        }


        private val connectionsFlow = combine(
            workspaceSession.graphEco.connectionsFlow,
            targetIdFlow
        ) { connections, targetId ->
            connections[targetId]?.associateBy { it.target } ?: emptyMap()
        }

        private val connectedTags = combine(
            connectionsFlow,
            workspaceSession.tagsFlow
        ) { connections, tags ->
            val filteredTags = tags.filter {
                connections[it.getGraphId()] != null
            }
            UIState.Success(filteredTags.toPersistentList())
        }

        private val connectedFiles = combine(
            connectionsFlow,
            workspaceSession.allFiles
        ) { connections, filesState ->
            filesState.map(onError = {}) {
                it.filter {
                    val graphId = it.getGraphId()
                    connections[graphId] != null
                }.toPersistentList()
            }
        }

        private val connectedRows = combine(
            connectionsFlow,
            workspaceSession.collectionRowsFlow
        ) { connections, rows ->
            val filtered = rows.filter {
                connections[it.getGraphId()] != null
            }
            UIState.Success(filtered.toPersistentList())
        }

        private val connectedAnnotations = combine(
            connectionsFlow,
            workspaceSession.annotationsFlow
        ) { connections, annotations ->
            val filtered = annotations.filter {
                connections[it.getGraphId()] != null
            }
            UIState.Success(filtered.toPersistentList())
        }


        @OptIn(ExperimentalCoroutinesApi::class)
        override fun onStart(scopeFromStartToStop: CoroutineScope) {
            super.onStart(scopeFromStartToStop)

            _isShowNestedConnectionsStateFlow.value = state().isShowNestedConnections
            scopeFromStartToStop.launch {
                targetIdFlow.collectLatest {
                    dispatch(Msg.SetGraphTargetId(it))
                }
            }
            scopeFromStartToStop.launch {
                connectedTags
                    .flowOn(io)
                    .collectLatest {
                        dispatch(Msg.SetTagsState(it))
                    }
            }
            scopeFromStartToStop.launch {
                connectedRows
                    .flowOn(io)
                    .collectLatest {
                        dispatch(Msg.SetRowsState(it))
                    }
            }
            scopeFromStartToStop.launch {
                connectedFiles
                    .flowOn(io)
                    .collectLatest {
                        dispatch(Msg.SetFilesState(it))
                    }
            }
            scopeFromStartToStop.launch {
                connectedAnnotations
                    .flowOn(io)
                    .collectLatest {
                        dispatch(Msg.SetAnnotationsState(it))
                    }
            }

            // Universal connections, backlinks, outline, and review flows collection
            val targetInput = targetInput
            if (targetInput is GraphDialogInput.File) {
                scopeFromStartToStop.launch {
                    targetIdFlow.filterNotNull().collectLatest { targetGraphId ->
                        val relativePath = targetGraphId.removePrefix("filenode: ").trim()
                        
                        launch {
                            workspaceSession.graphEco.fileHeadingsFlow(relativePath).collectLatest { headings ->
                                dispatch(Msg.SetHeadings(headings.toPersistentList()))
                            }
                        }
                        
                        launch {
                            workspaceSession.graphEco.fileBacklinksFlow(relativePath).collectLatest { backlinks ->
                                dispatch(Msg.SetBacklinks(backlinks.toPersistentList()))
                            }
                        }
                        
                        launch {
                            workspaceSession.graphEco.fileOutgoingLinksFlow(relativePath).collectLatest { outgoing ->
                                dispatch(Msg.SetOutgoingLinks(outgoing.toPersistentList()))
                            }
                        }
                        
                        launch {
                            workspaceSession.graphEco.fileUnlinkedMentionsFlow(relativePath).collectLatest { unlinked ->
                                dispatch(Msg.SetUnlinkedMentions(unlinked.toPersistentList()))
                            }
                        }
                        
                        launch {
                            workspaceSession.workspaceEnvStateFlow.value.getNoteReviewFlow(relativePath).collectLatest { review ->
                                dispatch(Msg.SetNoteReview(review))
                            }
                        }

                        launch {
                            workspaceSession.workspaceEnvStateFlow.value.getTagFilesFlow().collectLatest { tagLinks ->
                                val filtered = tagLinks.filter { link ->
                                    when (val d = link.data) {
                                        is TagLinkDtoData.FileNode -> d.relativePath == relativePath
                                    }
                                }.toPersistentList()
                                dispatch(Msg.SetTagLinks(filtered))
                            }
                        }
                    }
                }
            } else {
                scopeFromStartToStop.launch {
                    targetIdFlow.filterNotNull().collectLatest { targetGraphId ->
                        com.moly3.cedarjam.core.domain.func.combine(
                            workspaceSession.graphEco.connectionsOf(targetGraphId),
                            workspaceSession.filesFlow,
                            workspaceSession.tagsFlow,
                            workspaceSession.collectionRowsFlow,
                            workspaceSession.annotationsFlow,
                            workspaceSession.tagAnnotationsFlow,
                        ) { edges, filesWrapper, tags, rows, annotations, tagAnnotations ->
                            val files = filesWrapper.getOrDefault(listOf()).getAllFilesByExtension(null)
                            val annotationTags = com.moly3.cedarjam.core.domain.service.annotationTagsMap(tagAnnotations, tags)
                            val incoming = edges.filter { it.target2 == targetGraphId && it.target1 != targetGraphId }
                            val outgoing = edges.filter { it.target1 == targetGraphId && it.target2 != targetGraphId }

                            val backlinksList = incoming.mapNotNull { edge ->
                                resolveGraphIdToBacklinkRef(edge.target1, files, tags, rows, annotations, annotationTags)
                            }.distinct().toPersistentList()

                            val outgoingList = outgoing.mapNotNull { edge ->
                                resolveGraphIdToOutgoingLink(edge.target2, files, tags, rows)
                            }.distinct().toPersistentList()

                            backlinksList to outgoingList
                        }.collectLatest { (backlinks, outgoing) ->
                            dispatch(Msg.SetBacklinks(backlinks))
                            dispatch(Msg.SetOutgoingLinks(outgoing))
                            dispatch(Msg.SetHeadings(persistentListOf()))
                            dispatch(Msg.SetUnlinkedMentions(persistentListOf()))
                            dispatch(Msg.SetNoteReview(null))
                        }
                    }
                }
            }

            // Local-graph subgraph: derive the rendered nodes AND connections from
            // the same depth-limited neighborhood of the target so they stay
            // consistent (previously the full connection map was rendered while
            // only nodes were filtered). The nested toggle maps to depth:
            //   off -> direct neighbors only (depth 1)
            //   on  -> the whole connected component (depth 0 = unlimited)
            scopeFromStartToStop.launch {
                combine(
                    workspaceSession.graphEco.nodesFlow,
                    workspaceSession.graphEco.connectionsFlow,
                    targetIdFlow,
                    _isShowNestedConnectionsStateFlow
                ) { nodes, connections, targetId, isShowNested ->
                    val localConnections = if (targetId != null) {
                        val depth = if (isShowNested) 0 else 1
                        workspaceSession.graphEco.filterConnectionsWithinDepth(
                            connections = connections,
                            targetId = targetId,
                            depth = depth,
                        )
                    } else {
                        connections
                    }

                    val filteredNodes = if (targetId != null) {
                        val visibleIds = HashSet<String>()
                        visibleIds.add(targetId)
                        for ((from, conns) in localConnections) {
                            visibleIds.add(from)
                            for (c in conns) visibleIds.add(c.target)
                        }
                        nodes.filter { it.id in visibleIds }
                    } else nodes

                    var coordinates: Map<String, Offset>? = null
                    if (state().coordinates.isEmpty()) {
                        val mutMap = mutableMapOf<String, Offset>()
                        placeNodesCircular(
                            stateNodes = filteredNodes,
                            changeCoords = mutMap
                        )
                        coordinates = mutMap
                    }
                    Triple(filteredNodes, localConnections, coordinates)
                }.flowOn(io).collectLatest { (filteredNodes, localConnections, coordinates) ->
                    if (coordinates != null) {
                        dispatch(Msg.SetCoordinates(coordinates.toPersistentMap()))
                    }
                    dispatch(
                        Msg.SetConnections(
                            localConnections
                                .mapValues { (_, v) -> v.toImmutableList() }
                                .toPersistentMap()
                        )
                    )
                    dispatch(Msg.SetNodes(filteredNodes.toPersistentList()))
                }
            }
        }

        override fun executeIntent(intent: Intent) {
            when (intent) {
                is Intent.OpenWorkspaceSettings -> {
                    openWorkspaceSettings(true)
                }

                is Intent.SetCurrentTabPage -> {
                    dispatch(SetCurrentPage(intent.page))
                }

                is Intent.SetCoordinates -> {
                    dispatch(SetCoordinates(intent.value.toPersistentMap()))
                }

                is Intent.RemoveAnnotation -> {
                    val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                    scope.launch {
                        val result = deleteService.open(Unit)
                        if (result) {
                            workspaceEnv.deleteAnnotation(id = intent.id)
                        }
                    }
                }

                is Intent.OpenPdfPage -> {
                    dispatch(SetIsShowContent(false))
                    openPdfPage(intent.page)
                }

                is Intent.AnnotationsScrollState -> {
                    dispatch(Msg.SetAnnotationsScrollState(intent.value))
                }

                is Intent.AddTag -> {
                    scope.launch {
                        val tag = selectTagService.open(workspaceSession)
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        val fileManagerService = workspaceSession.fileManagerService
                        if (tag != null) {
                            when (targetInput) {
                                is GraphDialogInput.File -> {
                                    val fileRelativePath =
                                        fileManagerService.getFileNodeByTimestamp(timestamp = targetInput.timestamp)
                                    if (fileRelativePath != null) {
                                        workspaceEnv.createTagLink(
                                            CreateTagLinkRequest(
                                                relativePath = fileRelativePath,
                                                tagId = tag.id
                                            )
                                        )
                                    } else {
                                        doNothing()
                                    }
                                }

                                is GraphDialogInput.Row -> {
                                    workspaceEnv.createTagRow(
                                        CreateTagCollectionRowRequest(
                                            tagId = tag.id,
                                            rowId = targetInput.id,
                                            createdTime = nowInMs()
                                        )
                                    )
                                }

                                is GraphDialogInput.Tag -> {
                                    if (tag.id != targetInput.id) {
                                        workspaceEnv.createTagToTag(
                                            CreateTagToTagRequest(
                                                tagId = targetInput.id,
                                                tag2Id = tag.id,
                                                createdTime = nowInMs()
                                            )
                                        )
                                    } else {
                                        doNothing()
                                    }
                                }
                            }
                        }
                    }
                }

                is Intent.RemoveTagLink -> {
                    scope.launch(io) {
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        workspaceEnv.deleteTagLink(intent.value.id)
                    }
                }

                is Intent.SetVelocities -> {
                    dispatch(SetVelocities(intent.value.toPersistentMap()))
                }

                is Intent.SetZoom -> {
                    dispatch(SetZoom(intent.value))
                }

                Intent.Close -> dispatch(SetIsShowContent(false))
                is Intent.SetIsShowContent -> {
                    dispatch(SetIsShowContent(intent.value))
                }

                is Intent.SetIsShowNestedConnections -> {
                    scope.launch {
                        _isShowNestedConnectionsStateFlow.emit(intent.value)
                        dispatch(SetIsShowNestedConnections(intent.value))
                    }
                }

                is Intent.OpenNode -> {
                    scope.launch {
                        resultBlock {
                            val result = openNodeDataUseCase.invoke(intent.value, true)
                            navigator.navigate(bind(result).toRoute())
                        }
                    }
                }

                is Intent.OpenTimeMachine -> {

                }

                is Intent.OpenBacklink -> {
                    scope.launch {
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        val files = workspaceEnv.getNodes(null).getAllFilesByExtension(null)
                        val rows = workspaceEnv.getCollectionRows(null)
                        
                        val graphId = intent.backlink.graphId
                        val backlink = intent.backlink
                        val graphData = if (backlink is BacklinkRef.Annotation) {
                            // PDF annotation backlink → reopen the document at its page.
                            ObsidianGraphData.Annotation(
                                id = backlink.annotationId,
                                dataPath = backlink.dataPath,
                                dataPoint = backlink.page.toDouble(),
                            )
                        } else when {
                            graphId.startsWith("filenode:") -> {
                                val relativePath = graphId.removePrefix("filenode: ").trim()
                                val fileNode = files.firstOrNull { it.getRelativePath() == relativePath }
                                if (fileNode != null) {
                                    ObsidianGraphData.File(
                                        relativePath = relativePath,
                                        isDirectory = fileNode.isDirectory(),
                                        extension = fileNode.getExtension(),
                                        fullPath = fileNode.getFullPath()
                                    )
                                } else {
                                    ObsidianGraphData.File(
                                        relativePath = relativePath,
                                        isDirectory = false,
                                        extension = relativePath.substringAfterLast('.', ""),
                                        fullPath = ""
                                    )
                                }
                            }
                            graphId.startsWith("collection_row:") -> {
                                val rowIdLong = graphId.removePrefix("collection_row: ").trim().toLongOrNull() ?: return@launch
                                val row = rows.firstOrNull { it.id.value == rowIdLong }
                                if (row != null) {
                                    ObsidianGraphData.CollectionRow(row.id, row.collectionId)
                                } else {
                                    ObsidianGraphData.CollectionRow(
                                        id = com.moly3.cedarjam.core.domain.model.RowId(rowIdLong),
                                        collectionId = com.moly3.cedarjam.core.domain.model.CollectionId(-1)
                                    )
                                }
                            }
                            graphId.startsWith("tag:") -> {
                                val tagIdLong = graphId.removePrefix("tag: ").trim().toLongOrNull() ?: return@launch
                                val tagId = com.moly3.cedarjam.core.domain.model.TagId(tagIdLong)
                                ObsidianGraphData.Tag(tagId)
                            }
                            else -> null
                        }
                        if (graphData != null) {
                            val result = openNodeDataUseCase.invoke(graphData, true)
                            if (result is ResultWrapper.Success<IOpenNodeDataUseCase.Result>) {
                                navigator.navigate(result.value.toRoute())
                            }
                        }
                    }
                }

                is Intent.OpenWikiLink -> {
                    scope.launch(io) {
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        val files = workspaceEnv.getNodes(null).getAllFilesByExtension(null)
                        val filePaths = files.map { it.getRelativePath() }
                        val rows = workspaceEnv.getCollectionRows(null)
                        val tags = workspaceEnv.getTags()
                        val aliases = workspaceSession.graphEco.fileAliasesFlow.first()
                        
                        val resolved = LinkResolver().resolve(
                            target = intent.target,
                            workspace = LinkResolver.Workspace(filePaths, rows, tags, aliases),
                            sourceRelativePath = null
                        )
                        
                        withContext(Dispatchers.Main) {
                            when (resolved) {
                                is ResolvedLink.File -> {
                                    val relativePath = resolved.relativePath
                                    val fileNode = files.firstOrNull { it.getRelativePath() == relativePath }
                                    val graphData = if (fileNode != null) {
                                        ObsidianGraphData.File(
                                            relativePath = relativePath,
                                            isDirectory = fileNode.isDirectory(),
                                            extension = fileNode.getExtension(),
                                            fullPath = fileNode.getFullPath()
                                        )
                                    } else {
                                        ObsidianGraphData.File(
                                            relativePath = relativePath,
                                            isDirectory = false,
                                            extension = relativePath.substringAfterLast('.', ""),
                                            fullPath = ""
                                        )
                                    }
                                    val result = openNodeDataUseCase.invoke(graphData, true)
                                    if (result is ResultWrapper.Success<IOpenNodeDataUseCase.Result>) {
                                        navigator.navigate(result.value.toRoute())
                                    }
                                }
                                is ResolvedLink.Row -> {
                                    val row = rows.firstOrNull { it.id == resolved.rowId }
                                    val graphData = if (row != null) {
                                        ObsidianGraphData.CollectionRow(row.id, row.collectionId)
                                    } else {
                                        ObsidianGraphData.CollectionRow(resolved.rowId, com.moly3.cedarjam.core.domain.model.CollectionId(-1))
                                    }
                                    val result = openNodeDataUseCase.invoke(graphData, true)
                                    if (result is ResultWrapper.Success<IOpenNodeDataUseCase.Result>) {
                                        navigator.navigate(result.value.toRoute())
                                    }
                                }
                                is ResolvedLink.Tag -> {
                                    val graphData = ObsidianGraphData.Tag(resolved.tagId)
                                    val result = openNodeDataUseCase.invoke(graphData, true)
                                    if (result is ResultWrapper.Success<IOpenNodeDataUseCase.Result>) {
                                        navigator.navigate(result.value.toRoute())
                                    }
                                }
                                is ResolvedLink.Unresolved -> {
                                    if (intent.target.startsWith("tag:", ignoreCase = true)) {
                                        val tagName = intent.target.removePrefix("tag:").trim()
                                        if (tagName.isNotEmpty()) {
                                            val createResult = workspaceEnv.createTag(
                                                com.moly3.cedarjam.core.domain.model.request.CreateTagRequest(
                                                    name = tagName,
                                                    color = androidx.compose.ui.graphics.Color.Unspecified,
                                                    createdTime = nowInMs()
                                                )
                                            )
                                            if (createResult is ResultWrapper.Success<*>) {
                                                val createdTagId = createResult.value as com.moly3.cedarjam.core.domain.model.TagId
                                                val graphData = ObsidianGraphData.Tag(createdTagId)
                                                val result = openNodeDataUseCase.invoke(graphData, true)
                                                if (result is ResultWrapper.Success<IOpenNodeDataUseCase.Result>) {
                                                    navigator.navigate(result.value.toRoute())
                                                }
                                            }
                                        }
                                    } else {
                                        val createResult = workspaceEnv.createFileNode(
                                            parentRelativePath = "",
                                            fileName = com.moly3.cedarjam.core.domain.model.FileName(intent.target, "md"),
                                            isAbsoluteNew = true
                                        )
                                        if (createResult is ResultWrapper.Success<*>) {
                                            val fileNode = createResult.value as FileTreeNode.File
                                            val graphData = ObsidianGraphData.File(
                                                relativePath = fileNode.getRelativePath(),
                                                isDirectory = fileNode.isDirectory(),
                                                extension = fileNode.getExtension(),
                                                fullPath = fileNode.getFullPath()
                                            )
                                            val result = openNodeDataUseCase.invoke(graphData, true)
                                            if (result is ResultWrapper.Success<IOpenNodeDataUseCase.Result>) {
                                                navigator.navigate(result.value.toRoute())
                                            }
                                        }
                                    }
                                }
                                else -> {}
                            }
                        }
                    }
                }

                is Intent.LinkMention -> {
                    scope.launch(io) {
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        val node = workspaceEnv.getNodes(null)
                            .getAllFilesByExtension(null)
                            .firstOrNull { it.getRelativePath() == intent.mention.relativePath }
                            ?: return@launch
                        val text = workspaceEnv.getNodeText(node).getValueOrNull() ?: return@launch
                        val updated = com.moly3.cedarjam.core.domain.service.UnlinkedMentionComputer
                            .linkFirstMention(text, intent.mention.term) ?: return@launch
                        workspaceEnv.setNodeText(node, updated)
                    }
                }

                is Intent.GradeNote -> {
                    scope.launch(io) {
                        val targetId = state().graphTargetId ?: return@launch
                        if (targetId.startsWith("filenode:")) {
                            val path = targetId.removePrefix("filenode: ").trim()
                            val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                            val current = state().noteReview ?: NoteReviewDTO(relativePath = path)
                            val now = nowInMs()
                            val scheduled = ReviewScheduler.schedule(current.toCardState(), intent.rating, now)
                            workspaceEnv.upsertNoteReview(
                                review = NoteReviewDTO(
                                    relativePath = path,
                                    nextReviewTime = scheduled.nextReviewTime,
                                    intervalDays = scheduled.intervalDays,
                                    easeFactor = scheduled.easeFactor,
                                    reviewCount = scheduled.reviewCount,
                                    lapses = scheduled.lapses,
                                    lastReviewedTime = now,
                                ),
                                modifiedTime = now,
                            )
                        }
                    }
                }
            }
        }
    }

    private object ReducerImpl : Reducer<State, Msg> {
        override fun State.reduce(msg: Msg): State {
            return when (msg) {
                is SetConnections -> copy(connections = msg.value)
                is SetCoordinates -> copy(coordinates = msg.value)
                is SetNodes -> copy(graphNodes = msg.value)
                is SetVelocities -> copy(velocities = msg.value)
                is SetZoom -> copy(zoom = msg.value)
                is SetIsShowContent -> copy(isShowContent = msg.value)
                is SetCurrentPage -> copy(currentPage = msg.value)
                is SetGraphTargetId -> copy(graphTargetId = msg.value)
                is SetIsShowNestedConnections -> copy(isShowNestedConnections = msg.value)
                is SetTagsState -> copy(tagsState = msg.value)
                is SetAnnotationsState -> copy(annotationsState = msg.value)
                is SetFilesState -> copy(filesState = msg.value)
                is SetRowsState -> copy(rowsState = msg.value)
                is SetAnnotationsScrollState -> copy(annotationsScrollState = msg.value)
                is SetHeadings -> copy(headings = msg.value)
                is SetBacklinks -> copy(backlinks = msg.value)
                is SetOutgoingLinks -> copy(outgoingLinks = msg.value)
                is SetUnlinkedMentions -> copy(unlinkedMentions = msg.value)
                is SetNoteReview -> copy(noteReview = msg.value)
                is SetTagLinks -> copy(tagLinks = msg.value)
            }
        }
    }

    private fun resolveGraphIdToBacklinkRef(
        graphId: String,
        files: List<FileTreeNode>,
        tags: List<TagDTO>,
        rows: List<CollectionRowDTO>,
        annotations: List<com.moly3.cedarjam.core.domain.model.AnnotationDTO>,
        annotationTags: Map<com.moly3.cedarjam.core.domain.model.AnnotationId, List<TagDTO>>,
    ): BacklinkRef? {
        return when {
            graphId.startsWith("filenode:") -> {
                val relativePath = graphId.removePrefix("filenode: ").trim()
                val fileNode = files.firstOrNull { it.getRelativePath() == relativePath }
                val label = fileNode?.getShortName() ?: relativePath.substringAfterLast('/')
                BacklinkRef.File(relativePath, label)
            }
            graphId.startsWith("collection_row:") -> {
                val rowIdStr = graphId.removePrefix("collection_row: ").trim()
                val rowIdLong = rowIdStr.toLongOrNull() ?: return null
                val row = rows.firstOrNull { it.id.value == rowIdLong }
                if (row != null) {
                    BacklinkRef.Row(row.id, row.collectionId, row.name)
                } else null
            }
            graphId.startsWith("tag:") -> {
                val tagIdStr = graphId.removePrefix("tag: ").trim()
                val tagIdLong = tagIdStr.toLongOrNull() ?: return null
                val tag = tags.firstOrNull { it.id.value == tagIdLong }
                if (tag != null) {
                    BacklinkRef.Tag(tag.id, tag.name)
                } else null
            }
            graphId.startsWith("annotation:") -> {
                val annIdStr = graphId.removePrefix("annotation: ").trim()
                val annIdLong = annIdStr.toLongOrNull() ?: return null
                val ann = annotations.firstOrNull { it.id.value == annIdLong } ?: return null
                val page = ann.dataPoint.toInt()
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
                    tags = annotationTags[ann.id] ?: emptyList(),
                )
            }
            else -> null
        }
    }

    private fun resolveGraphIdToOutgoingLink(
        graphId: String,
        files: List<FileTreeNode>,
        tags: List<TagDTO>,
        rows: List<CollectionRowDTO>
    ): OutgoingLink? {
        return when {
            graphId.startsWith("filenode:") -> {
                val relativePath = graphId.removePrefix("filenode: ").trim()
                val fileNode = files.firstOrNull { it.getRelativePath() == relativePath }
                val label = fileNode?.getShortName() ?: relativePath.substringAfterLast('/')
                OutgoingLink(label = label, rawTarget = relativePath, resolved = true)
            }
            graphId.startsWith("collection_row:") -> {
                val rowIdStr = graphId.removePrefix("collection_row: ").trim()
                val rowIdLong = rowIdStr.toLongOrNull() ?: return null
                val row = rows.firstOrNull { it.id.value == rowIdLong }
                if (row != null) {
                    OutgoingLink(label = row.name, rawTarget = "row:${row.name}", resolved = true)
                } else null
            }
            graphId.startsWith("tag:") -> {
                val tagIdStr = graphId.removePrefix("tag: ").trim()
                val tagIdLong = tagIdStr.toLongOrNull() ?: return null
                val tag = tags.firstOrNull { it.id.value == tagIdLong }
                if (tag != null) {
                    OutgoingLink(label = tag.name, rawTarget = "tag:${tag.name}", resolved = true)
                } else null
            }
            else -> null
        }
    }
}