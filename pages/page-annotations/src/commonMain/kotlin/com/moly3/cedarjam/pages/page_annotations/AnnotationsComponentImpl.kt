package com.moly3.cedarjam.pages.page_annotations

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.moly3.cedarjam.core.domain.dialog.DialogSelectTagService
import com.moly3.cedarjam.core.domain.func.nowInMs
import com.moly3.cedarjam.core.domain.io
import com.moly3.cedarjam.core.domain.model.AnnotationDTO
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.NavigateToFile
import com.moly3.cedarjam.core.domain.model.ResultWrapper
import com.moly3.cedarjam.core.domain.model.TagAnnotationDTO
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.domain.model.navigation.input.FilePageInput
import com.moly3.cedarjam.core.domain.model.request.CreateTagAnnotationRequest
import com.moly3.cedarjam.core.domain.service.WorkspaceSession
import com.moly3.cedarjam.core.domain.usecase.NavigateToFileUseCaseFactory
import com.moly3.cedarjam.navigation.Navigator
import com.moly3.cedarjam.navigation.Route
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedInject
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AssistedInject
class AnnotationsComponentImpl(
    @Assisted componentContext: ComponentContext,
    @Assisted private val workspaceSession: WorkspaceSession,
    private val navigator: Navigator,
    private val navigateToFileUseCaseFactory: NavigateToFileUseCaseFactory,
    private val dialogSelectTagService: DialogSelectTagService,
) : AnnotationsComponent,
    ComponentContext by componentContext {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    init {
        lifecycle.doOnDestroy { scope.cancel() }
    }

    private val _selectedBook = MutableStateFlow<String?>(null)
    private val _sort = MutableStateFlow(AnnotationSort.DateNewest)

    /** The raw, unfiltered cards joined with their row/tag links. */
    private val rawItemsFlow = combine(
        workspaceSession.annotationsFlow,
        workspaceSession.tagAnnotationsFlow,
        workspaceSession.tagsFlow,
        workspaceSession.collectionRowsFlow,
    ) { annotations, tagAnnotations, tags, rows ->
        buildItems(annotations, tagAnnotations, tags, rows)
    }

    override val state: StateFlow<AnnotationsState> = combine(
        rawItemsFlow,
        _selectedBook,
        _sort,
    ) { raw, selectedBook, sort ->
        composeState(raw, selectedBook, sort)
    }
        .flowOn(io)
        .stateIn(scope, SharingStarted.Eagerly, AnnotationsState())

    private fun buildItems(
        annotations: List<AnnotationDTO>,
        tagAnnotations: List<TagAnnotationDTO>,
        tags: List<TagDTO>,
        rows: List<CollectionRowDTO>,
    ): List<AnnotationItem> {
        val tagById = tags.associateBy { it.id }
        val rowNameById = rows.associate { it.id to it.name }
        val tagsByAnnotation = tagAnnotations
            .groupBy { it.annotationId }
            .mapValues { (_, links) ->
                links.mapNotNull { link ->
                    tagById[link.tagId]?.let { tag ->
                        AnnotationTag(
                            linkId = link.id,
                            tagId = tag.id,
                            name = tag.name,
                            color = tag.color,
                        )
                    }
                }
            }

        return annotations.map { dto ->
            AnnotationItem(
                id = dto.id,
                bookRelativePath = dto.dataPath,
                bookName = dto.dataPath.substringAfterLast('/'),
                page = dto.dataPoint.toInt(),
                description = dto.description,
                x = dto.x,
                y = dto.y,
                width = dto.width,
                height = dto.height,
                modifiedTime = dto.modifiedTime,
                rowId = dto.rowId,
                rowName = dto.rowId?.let { rowNameById[it] },
                tags = (tagsByAnnotation[dto.id] ?: emptyList()).toPersistentList(),
            )
        }
    }

    private fun composeState(
        raw: List<AnnotationItem>,
        selectedBook: String?,
        sort: AnnotationSort,
    ): AnnotationsState {
        val books = raw
            .groupBy { it.bookRelativePath }
            .map { (path, group) ->
                BookFilter(
                    relativePath = path,
                    name = path.substringAfterLast('/'),
                    count = group.size,
                )
            }
            .sortedBy { it.name.lowercase() }
            .toPersistentList()

        // Drop a stale filter if its book lost all annotations.
        val activeBook = selectedBook?.takeIf { sel -> books.any { it.relativePath == sel } }

        val filtered = if (activeBook == null) raw else raw.filter { it.bookRelativePath == activeBook }
        val sorted = when (sort) {
            AnnotationSort.DateNewest -> filtered.sortedByDescending { it.modifiedTime }
            AnnotationSort.DateOldest -> filtered.sortedBy { it.modifiedTime }
            AnnotationSort.Book -> filtered.sortedWith(
                compareBy({ it.bookName.lowercase() }, { it.page })
            )
            AnnotationSort.Page -> filtered.sortedBy { it.page }
        }

        return AnnotationsState(
            items = sorted.toPersistentList(),
            books = books,
            selectedBook = activeBook,
            sort = sort,
            totalCount = raw.size,
        )
    }

    override fun onSelectBook(relativePath: String?) {
        _selectedBook.value = relativePath
    }

    override fun onSetSort(sort: AnnotationSort) {
        _sort.value = sort
    }

    override fun onOpenAnnotation(item: AnnotationItem) {
        scope.launch {
            val useCase = navigateToFileUseCaseFactory.invoke(workspaceSession.fileManagerService)
            val result = useCase.invoke(NavigateToFile.RelativePath(item.bookRelativePath))
            if (result is ResultWrapper.Success) {
                navigator.navigate(
                    Route.File(
                        FilePageInput(
                            timestamp = result.value,
                            type = FilePageInput.FilePageType.Pdf(page = item.page),
                        )
                    )
                )
            }
        }
    }

    override fun onAddTag(item: AnnotationItem) {
        scope.launch {
            // The dialog runs on the UI scope; the write goes to io.
            val tag = dialogSelectTagService.open(workspaceSession) ?: return@launch
            withContext(io) {
                val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                val alreadyLinked = workspaceEnv.getTagAnnotationsFlow().first()
                    .any { it.annotationId == item.id && it.tagId == tag.id }
                if (!alreadyLinked) {
                    workspaceEnv.createTagAnnotation(
                        request = CreateTagAnnotationRequest(
                            tagId = tag.id,
                            annotationId = item.id,
                            createdTime = nowInMs(),
                        )
                    )
                }
            }
        }
    }

    override fun onRemoveTag(tag: AnnotationTag) {
        scope.launch(io) {
            workspaceSession.workspaceEnvStateFlow.value.deleteTagAnnotation(tag.linkId)
        }
    }
}
