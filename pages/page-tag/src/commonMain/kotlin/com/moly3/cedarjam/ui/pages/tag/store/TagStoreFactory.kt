package com.moly3.cedarjam.ui.pages.tag.store

import com.arkivanov.essenty.lifecycle.Lifecycle
import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.moly3.cedarjam.navigation.BaseExecutor
import com.moly3.cedarjam.core.domain.model.navigation.input.TagPageInput
import com.moly3.cedarjam.ui.pages.tag.Intent
import com.moly3.cedarjam.ui.pages.tag.State
import com.moly3.cedarjam.core.domain.dialog.DialogSelectTagService
import com.moly3.cedarjam.core.domain.func.nowInMs
import com.moly3.cedarjam.core.ui.model.PageNameData
import com.moly3.cedarjam.core.domain.model.UIState
import com.moly3.cedarjam.core.domain.model.bind
import com.moly3.cedarjam.core.domain.model.node.ObsidianGraphPresentation
import com.moly3.cedarjam.core.domain.model.node.toGraphData
import com.moly3.cedarjam.core.domain.model.request.CreateTagToTagRequest
import com.moly3.cedarjam.core.domain.model.resultBlock
import com.moly3.cedarjam.core.domain.service.WorkspaceSession
import com.moly3.cedarjam.core.domain.usecase.IOpenNodeDataUseCase
import com.moly3.cedarjam.core.ui.model.CJText
import com.moly3.cedarjam.core.domain.usecase.OpenNodeDataUseCaseFactory
import com.moly3.cedarjam.navigation.Navigator
import com.moly3.cedarjam.navigation.mapper.toRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import com.moly3.cedarjam.core.domain.model.getTagGraphId
import com.moly3.cedarjam.core.domain.model.node.toPresentation
import com.moly3.cedarjam.core.domain.model.ObsidianGraphNode
import com.moly3.cedarjam.core.domain.model.GraphEdge
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.domain.model.CollectionDTO
import com.moly3.cedarjam.core.domain.model.AnnotationDTO
import com.moly3.cedarjam.core.domain.model.TagAnnotationDTO
import com.moly3.cedarjam.core.domain.service.annotationTagsMap
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.FileTreeNode
import kotlinx.collections.immutable.toPersistentList

internal class TagStoreFactory(
    private val workspaceSession: WorkspaceSession,
    private val storeFactory: StoreFactory,
    private val lifecycle: Lifecycle,
    private val pageData: TagPageInput,
    private val openWorkspaceSettings: (Boolean) -> Unit,
    private val selectTagService: DialogSelectTagService,
    private val openNodeDataUseCaseFactory: OpenNodeDataUseCaseFactory,
    private val navigator: Navigator,
) {

    private val coroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val openNodeUseCase: IOpenNodeDataUseCase get() =
        openNodeDataUseCaseFactory(workspaceSession.fileManagerService)

    fun create(): TagStore = object : TagStore,
        Store<Intent, State, Unit> by storeFactory.create(
            name = TagStore::class.simpleName,
            initialState = State(),
            bootstrapper = SimpleBootstrapper(Unit),
            executorFactory = ::ExecutorImpl,
            reducer = ReducerImpl
        ) {
        override val nameStateFlow: StateFlow<PageNameData?>
            get() = workspaceSession.tagsFlow.map {
                val tag = it.firstOrNull { b -> b.id == pageData.id }
                if (tag != null) {
                    PageNameData(
                        name = CJText.Raw(tag.name),
                        pageType = PageNameData.PageType.Tag(id = tag.id),
                        modifiedTime = tag.modifiedTime
                    )
                } else {
                    null
                }
            }.stateIn(
                scope = coroutineScope,
                started = SharingStarted.Lazily,
                initialValue = null
            )
    }

    private inner class ExecutorImpl :
        BaseExecutor<Intent, Unit, State, TagStore.Msg, Unit>(lifecycle) {

        override fun onStart(scopeFromStartToStop: CoroutineScope) {
            super.onStart(scopeFromStartToStop)

            scopeFromStartToStop.launch {
                workspaceSession.tagsFlow.collect {
                    val tag = it.firstOrNull { d -> d.id == pageData.id }
                    if (tag != null) {
                        dispatch(TagStore.Msg.SetTagState(UIState.Success(tag)))
                    } else {
                        dispatch(TagStore.Msg.SetTagState(UIState.Error(Unit)))
                    }
                }
            }

            scopeFromStartToStop.launch {
                @Suppress("UNCHECKED_CAST")
                combine(
                    workspaceSession.graphEco.connectionsOf(pageData.id.getTagGraphId()),
                    workspaceSession.graphEco.nodesFlow,
                    workspaceSession.filesFlow,
                    workspaceSession.collectionRowsFlow,
                    workspaceSession.tagsFlow,
                    workspaceSession.collectionsFlow,
                    workspaceSession.annotationsFlow,
                    workspaceSession.tagAnnotationsFlow
                ) { flowValues ->
                    val edges = flowValues[0] as List<GraphEdge>
                    val nodes = flowValues[1] as List<ObsidianGraphNode>
                    val files = flowValues[2] as UIState<List<FileTreeNode>, String>
                    val rows = flowValues[3] as List<CollectionRowDTO>
                    val tags = flowValues[4] as List<TagDTO>
                    val collections = flowValues[5] as List<CollectionDTO>
                    val annotations = flowValues[6] as List<AnnotationDTO>
                    val tagAnnotations = flowValues[7] as List<TagAnnotationDTO>

                    val tagGraphId = pageData.id.getTagGraphId()
                    val connectedIds = edges.asSequence()
                        .flatMap { listOf(it.target1, it.target2) }
                        .filter { it != tagGraphId }
                        .distinct()
                        .toSet()

                    val graphDatas = nodes.asSequence()
                        .filter { it.id in connectedIds }
                        .mapNotNull { it.data }
                        .toList()

                    val presentationList = graphDatas.toPresentation(
                        tags = tags,
                        collections = collections,
                        rows = rows,
                        files = files.getOrDefault(listOf()),
                        annotations = annotations
                    )
                    val annotationTags = annotationTagsMap(tagAnnotations, tags)
                    presentationList.toPersistentList() to annotationTags
                }.collectLatest { (connections, annotationTags) ->
                    dispatch(TagStore.Msg.SetConnections(connections, annotationTags))
                }
            }
        }

        override fun executeIntent(intent: Intent) {
            when (intent) {
                Intent.SetNewTag -> {
                    scope.launch {
                        val tag = selectTagService.open(workspaceSession)
                        if (tag != null && tag.id != pageData.id) {
                            workspaceSession.workspaceEnvStateFlow.value.createTagToTag(
                                CreateTagToTagRequest(
                                    tagId = pageData.id,
                                    tag2Id = tag.id,
                                    createdTime = nowInMs()
                                )
                            )
                        }
                    }
                }

                is Intent.OpenWorkspaceSettings -> {
                    openWorkspaceSettings(true)
                }

                is Intent.OpenLink -> {
                    scope.launch {
                        resultBlock {
                            val result = openNodeUseCase.invoke(intent.data.toGraphData(), false)
                            navigator.navigate(bind(result).toRoute())
                        }
                    }
                }

                is Intent.DeleteLink -> {
                    scope.launch {
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value

                        when (intent.data) {
                            is ObsidianGraphPresentation.Collection -> {

                            }

                            is ObsidianGraphPresentation.CollectionRow -> {
                                val links = workspaceEnv
                                    .getTagCollectionRowsFlow()
                                    .first()
                                    .filter { d -> d.tagId == pageData.id && d.rowId == intent.data.value.id }
                                for (link in links) {
                                    workspaceEnv.deleteTagCollectionRow(link.id)
                                }
                            }

                            is ObsidianGraphPresentation.File -> {

                            }

                            is ObsidianGraphPresentation.Tag -> {
                                val tagToTagLinks = workspaceEnv
                                    .getTagToTagsFlow()
                                    .first()
                                    .filter { d ->
                                        (d.firstTagId == pageData.id && d.secondTagId == intent.data.value.id) ||
                                                (d.secondTagId == pageData.id && d.firstTagId == intent.data.value.id)
                                    }
                                for (link in tagToTagLinks) {
                                    workspaceEnv.deleteTagToTag(link.id)
                                }
                            }

                            is ObsidianGraphPresentation.Annotation -> {
                                val links = workspaceEnv
                                    .getTagAnnotationsFlow()
                                    .first()
                                    .filter { d -> d.tagId == pageData.id && d.annotationId == intent.data.value.id }
                                for (link in links) {
                                    workspaceEnv.deleteTagAnnotation(link.id)
                                }
                            }

                            is ObsidianGraphPresentation.Unknown -> {}
                        }
                    }
                }
            }
        }
    }

    private object ReducerImpl : Reducer<State, TagStore.Msg> {
        override fun State.reduce(msg: TagStore.Msg): State {
            return when (msg) {
                is TagStore.Msg.SetTagState -> copy(tagState = msg.value)
                is TagStore.Msg.SetConnections -> copy(
                    connections = msg.value,
                    annotationTags = msg.annotationTags,
                )
            }
        }
    }
}