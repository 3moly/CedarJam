package com.moly3.cedarjam.pages.page_collection.store

import com.arkivanov.essenty.lifecycle.Lifecycle
import com.arkivanov.essenty.statekeeper.StateKeeper
import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.moly3.cedarjam.navigation.consumeOrDefault
import com.moly3.cedarjam.pages.page_collection.State.Companion.fromSaveable
import com.moly3.cedarjam.pages.page_collection.State.Companion.toSaveable
import com.moly3.cedarjam.core.domain.dialog.DialogAddCollectionRowService
import com.moly3.cedarjam.core.domain.dialog.DialogDeleteService
import com.moly3.cedarjam.core.domain.dialog.DialogSelectOptionsService
import com.moly3.cedarjam.navigation.BaseExecutor
import com.moly3.cedarjam.navigation.Navigator
import com.moly3.cedarjam.navigation.Route.CollRow
import com.moly3.cedarjam.core.domain.model.navigation.input.CollectionPageInput
import com.moly3.cedarjam.core.domain.model.navigation.input.CollectionRowPageInput
import com.moly3.cedarjam.pages.page_collection.Intent
import com.moly3.cedarjam.pages.page_collection.Label
import com.moly3.cedarjam.pages.page_collection.State
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.domain.model.settings.SavedCollectionView
import com.moly3.cedarjam.core.domain.model.settings.StackedFilter
import com.moly3.cedarjam.core.domain.model.settings.StackedSort
import com.moly3.cedarjam.core.domain.model.settings.FilterField
import com.moly3.cedarjam.core.domain.model.settings.FilterOperator
import com.moly3.cedarjam.core.domain.model.settings.SortField
import com.moly3.cedarjam.pages.page_collection.ui.internal.CompletionFilter
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.flatMapLatest
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.TagCollectionRowDTO
import com.moly3.cedarjam.ui.study
import com.moly3.cedarjam.ui.import_action
import com.moly3.cedarjam.ui.dict_lookup
import com.moly3.cedarjam.core.domain.dialog.DialogSelectTagService
import com.moly3.cedarjam.core.domain.dialog.model.DialogSelectOptionsServiceInput
import com.moly3.cedarjam.core.domain.dialog.model.SelectOption
import com.moly3.cedarjam.core.ui.func.getPdfResult
import com.moly3.cedarjam.core.ui.model.PageNameData
import com.moly3.cedarjam.core.ui.uikit.appLanguages
import com.moly3.cedarjam.core.ui.uikit.languageNameFor
import com.moly3.cedarjam.core.domain.func.nowInMs
import com.moly3.cedarjam.core.domain.io
import com.moly3.cedarjam.core.domain.model.NavigateToFile
import com.moly3.cedarjam.core.domain.model.anki.AnkiNote
import com.moly3.cedarjam.core.domain.model.bind
import com.moly3.cedarjam.core.domain.model.navigation.input.FilePageInput
import com.moly3.cedarjam.core.domain.model.request.CreateCollectionRowRequest
import com.moly3.cedarjam.core.domain.model.request.CreateTagCollectionRowRequest
import com.moly3.cedarjam.core.domain.model.request.RenameDataCollectionRequest
import com.moly3.cedarjam.core.domain.model.request.EditRowCollection
import com.moly3.cedarjam.core.domain.model.request.EditRowFields
import com.moly3.cedarjam.core.domain.model.request.UpdateDataCollectionRequest
import com.moly3.cedarjam.core.domain.model.request.UpdateReviewStateRequest
import com.moly3.cedarjam.core.domain.model.request.mapToUpdateRequest
import com.moly3.cedarjam.core.domain.service.ImportParser
import com.moly3.cedarjam.core.domain.service.ReviewScheduler
import com.moly3.cedarjam.core.domain.service.toCardState
import com.moly3.cedarjam.core.domain.model.resultBlock
import com.moly3.cedarjam.core.domain.repository.IAnkiEnvironment
import com.moly3.cedarjam.core.domain.repository.IDictionaryEnvironment
import com.moly3.cedarjam.core.domain.repository.getCollectionRows
import com.moly3.cedarjam.core.domain.service.WorkspaceSession
import com.moly3.cedarjam.core.domain.service.IMessageService
import com.moly3.cedarjam.core.domain.service.IUtilsService
import com.moly3.cedarjam.core.domain.model.ResultWrapper
import com.moly3.cedarjam.core.domain.model.fold
import com.moly3.cedarjam.core.domain.usecase.INavigateToFileUseCase
import com.moly3.cedarjam.core.domain.usecase.NavigateToFileUseCaseFactory
import com.moly3.cedarjam.core.ui.model.CJText
import com.moly3.cedarjam.core.ui.model.FileTreeItemPresentation
import com.moly3.cedarjam.navigation.Route
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.delete
import com.moly3.cedarjam.ui.export_to_anki
import com.moly3.cedarjam.ui.import_from_anki
import com.moly3.cedarjam.ui.language
import com.moly3.cedarjam.ui.srs_enable
import com.moly3.cedarjam.ui.srs_disable
import com.moly3.cedarjam.ui.duplicate_entry_error
import org.jetbrains.compose.resources.getString
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.time.ExperimentalTime


internal class CollectionStoreFactory(
    private val storeFactory: StoreFactory,
    private val lifecycle: Lifecycle,
    private val pageData: CollectionPageInput,
    private val workspaceSession: WorkspaceSession,
    private val openWorkspaceSettings: (Boolean) -> Unit,
    private val utilsService: IUtilsService,
    private val dialogSelectTagService: DialogSelectTagService,
    private val dialogSelectOptionsService: DialogSelectOptionsService,
    private val dialogDeleteService: DialogDeleteService,
    private val dialogAddCollectionRowService: DialogAddCollectionRowService,
    private val navigator: Navigator,
    private val ankiEnv: IAnkiEnvironment,
    private val dictionaryEnv: IDictionaryEnvironment,
    private val navigateToFileUseCaseFactory: NavigateToFileUseCaseFactory,
    private val stateKeeper: StateKeeper,
    private val messageService: IMessageService,
) {

    private val saveable = stateKeeper.consumeOrDefault(
        "CollectionStore",
        State.SaveableState.serializer(),
        default = State.SaveableState()
    )

    private val currentPageState = MutableStateFlow(
        if (saveable.currentPage > 0) (saveable.currentPage - 1).toInt() else 0
    )
    private val pageSizeState = MutableStateFlow(10L)
    private val searchQueryState = MutableStateFlow<String?>(
        saveable.searchQuery.ifEmpty { null }
    )
    private val completionFilterState = MutableStateFlow(CompletionFilter.All)
    private val tagFilterState = MutableStateFlow<TagDTO?>(null)
    private val stackedFiltersState = MutableStateFlow<List<StackedFilter>>(emptyList())
    private val stackedSortsState = MutableStateFlow<List<StackedSort>>(emptyList())

    private data class QueryParams(
        val query: String?,
        val stackedFilters: List<StackedFilter>,
        val stackedSorts: List<StackedSort>
    )

    private val queryParamsFlow: Flow<QueryParams> = combine(
        searchQueryState,
        stackedFiltersState,
        stackedSortsState
    ) { query, filters, sorts ->
        QueryParams(query, filters, sorts)
    }

    private data class PageParams(
        val page: Int,
        val size: Long
    )

    private val pageParamsFlow: Flow<PageParams> = combine(
        currentPageState,
        pageSizeState
    ) { page, size ->
        PageParams(page, size)
    }
    private val coroutineScope: CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val navigateToFileUseCase: INavigateToFileUseCase
        get() = navigateToFileUseCaseFactory(workspaceSession.fileManagerService)

    fun create(): CollectionStore = object : CollectionStore,
        Store<Intent, State, Label> by storeFactory.create(
            name = CollectionStore::class.simpleName,
            initialState = saveable.fromSaveable(),
            bootstrapper = SimpleBootstrapper(Unit),
            executorFactory = ::ExecutorImpl,
            reducer = ReducerImpl
        ) {
        override val nameStateFlow: StateFlow<PageNameData?>
            get() = workspaceSession.collectionsFlow.map {
                val collection = it.firstOrNull { b -> b.id == pageData.collectionId }
                if (collection == null) {
                    null
                } else {
                    PageNameData(
                        name = CJText.Raw(collection.name),
                        pageType = PageNameData.PageType.Collection(id = collection.id),
                        modifiedTime = collection.modifiedTime
                    )
                }
            }.stateIn(
                scope = coroutineScope,
                started = SharingStarted.Lazily,
                initialValue = null
            )
    }.also {
        stateKeeper.register(key = "CollectionStore", strategy = State.SaveableState.serializer()) {
            it.state.toSaveable()
        }
    }


    @OptIn(ExperimentalCoroutinesApi::class)
    private val rowsCountFlow: Flow<Long> = kotlinx.coroutines.flow.flowOf(0L)

    private inner class ExecutorImpl :
        BaseExecutor<Intent, Unit, State, CollectionStore.Msg, Label>(lifecycle) {

        @OptIn(ExperimentalCoroutinesApi::class)
        override fun onStart(scopeFromStartToStop: CoroutineScope) {
            super.onStart(scopeFromStartToStop)

            scopeFromStartToStop.launch {
                workspaceSession.tagsFlow.collectLatest {
                    dispatch(CollectionStore.Msg.SetTags(it.toPersistentList()))
                }
            }
            scopeFromStartToStop.launch {
                workspaceSession.getSettingsFlow().collectLatest {
                    dispatch(CollectionStore.Msg.SetSavedViews(it.savedViews.toPersistentList()))
                }
            }
            scopeFromStartToStop.launch {
                currentPageState.collectLatest {
                    dispatch(CollectionStore.Msg.SetCurrentPage(it.toLong() + 1))
                }
            }
            val tagCollectionRowsFlow: Flow<List<TagCollectionRowDTO>> =
                workspaceSession.workspaceEnvStateFlow.flatMapLatest { it.getTagCollectionRowsFlow() }
            val allRowsFlow: Flow<List<CollectionRowDTO>> =
                workspaceSession.workspaceEnvStateFlow.flatMapLatest { it.getCollectionRowsFlow(pageData.collectionId) }

            scopeFromStartToStop.launch {
                combine(
                    allRowsFlow,
                    tagCollectionRowsFlow,
                    queryParamsFlow,
                    pageParamsFlow
                ) { allRows, tagCollectionRows, queryParams, pageParams ->
                    val query = queryParams.query
                    val stackedFilters = queryParams.stackedFilters
                    val stackedSorts = queryParams.stackedSorts
                    val currentPage = pageParams.page
                    val pageSize = pageParams.size

                    dispatch(CollectionStore.Msg.SetTotalRowCount(allRows.size))

                    var filtered = allRows.filter { row ->
                        val queryMatch = if (query.isNullOrBlank()) {
                            true
                        } else {
                            row.name.contains(query, ignoreCase = true) ||
                            row.translation?.contains(query, ignoreCase = true) == true ||
                            row.pronunciation?.contains(query, ignoreCase = true) == true ||
                            row.exampleSentence?.contains(query, ignoreCase = true) == true
                        }
                        
                        if (!queryMatch) return@filter false
                        
                        stackedFilters.all { filter ->
                            val fieldVal = when (filter.field) {
                                FilterField.Name -> row.name
                                FilterField.Translation -> row.translation ?: ""
                                FilterField.Pronunciation -> row.pronunciation ?: ""
                                FilterField.ExampleSentence -> row.exampleSentence ?: ""
                                FilterField.FilePath -> row.fileRelativePath ?: ""
                                FilterField.WebLink -> row.webLink ?: ""
                                FilterField.Completed -> row.isCompleted.toString()
                                FilterField.Points -> row.points.toString()
                                FilterField.Tag -> ""
                            }
                            
                            when (filter.operator) {
                                FilterOperator.Contains -> {
                                    if (filter.field == FilterField.Tag) {
                                        val rowTags = tagCollectionRows.filter { it.rowId == row.id }
                                        val tagNames = state().tags.filter { t -> rowTags.any { it.tagId == t.id } }.map { it.name }
                                        tagNames.any { it.contains(filter.value, ignoreCase = true) }
                                    } else {
                                        fieldVal.contains(filter.value, ignoreCase = true)
                                    }
                                }
                                FilterOperator.NotContains -> {
                                    if (filter.field == FilterField.Tag) {
                                        val rowTags = tagCollectionRows.filter { it.rowId == row.id }
                                        val tagNames = state().tags.filter { t -> rowTags.any { it.tagId == t.id } }.map { it.name }
                                        tagNames.none { it.contains(filter.value, ignoreCase = true) }
                                    } else {
                                        !fieldVal.contains(filter.value, ignoreCase = true)
                                    }
                                }
                                FilterOperator.IsEmpty -> fieldVal.isBlank()
                                FilterOperator.IsNotEmpty -> fieldVal.isNotBlank()
                                FilterOperator.Equals -> {
                                    if (filter.field == FilterField.Points) {
                                        row.points == filter.value.toLongOrNull()
                                    } else if (filter.field == FilterField.Completed) {
                                        row.isCompleted == filter.value.toBoolean()
                                    } else {
                                        fieldVal.equals(filter.value, ignoreCase = true)
                                    }
                                }
                                FilterOperator.GreaterThanOrEqual -> {
                                    if (filter.field == FilterField.Points) {
                                        row.points >= (filter.value.toLongOrNull() ?: 0L)
                                    } else {
                                        true
                                    }
                                }
                                FilterOperator.LessThanOrEqual -> {
                                    if (filter.field == FilterField.Points) {
                                        row.points <= (filter.value.toLongOrNull() ?: 5L)
                                    } else {
                                        true
                                    }
                                }
                                FilterOperator.HasTag -> {
                                    val rowTags = tagCollectionRows.filter { it.rowId == row.id }
                                    val targetTagId = filter.value.toLongOrNull()
                                    if (targetTagId != null) {
                                        rowTags.any { it.tagId.value == targetTagId }
                                    } else {
                                        val tagNames = state().tags.filter { t -> rowTags.any { it.tagId == t.id } }.map { it.name }
                                        tagNames.any { it.equals(filter.value, ignoreCase = true) }
                                    }
                                }
                                FilterOperator.DoesNotHaveTag -> {
                                    val rowTags = tagCollectionRows.filter { it.rowId == row.id }
                                    val targetTagId = filter.value.toLongOrNull()
                                    if (targetTagId != null) {
                                        rowTags.none { it.tagId.value == targetTagId }
                                    } else {
                                        val tagNames = state().tags.filter { t -> rowTags.any { it.tagId == t.id } }.map { it.name }
                                        tagNames.none { it.equals(filter.value, ignoreCase = true) }
                                    }
                                }
                            }
                        }
                    }
                    
                    if (stackedSorts.isNotEmpty()) {
                        var comparator: Comparator<CollectionRowDTO>? = null
                        for (sort in stackedSorts) {
                            val comp = when (sort.field) {
                                SortField.Name -> compareBy<CollectionRowDTO> { row -> row.name.lowercase() }
                                SortField.Translation -> compareBy<CollectionRowDTO> { row -> (row.translation ?: "").lowercase() }
                                SortField.Points -> compareBy<CollectionRowDTO> { row -> row.points }
                                SortField.ModifiedTime -> compareBy<CollectionRowDTO> { row -> row.modifiedTime }
                                SortField.CreatedTime -> compareBy<CollectionRowDTO> { row -> row.createdTime }
                                SortField.Progress -> compareBy<CollectionRowDTO> { row -> 
                                    val current = row.currentProgress ?: 0.0
                                    val max = row.progressMax ?: 1.0
                                    current / max
                                }
                            }
                            val finalComp = if (sort.ascending) comp else comp.reversed()
                            comparator = if (comparator == null) finalComp else comparator.then(finalComp)
                        }
                        if (comparator != null) {
                            filtered = filtered.sortedWith(comparator)
                        }
                    } else {
                        filtered = filtered.sortedBy { row -> row.name.lowercase() }
                    }

                    val totalCount = filtered.size.toLong()
                    val calculatedMaxPage = if (pageSize <= 0) {
                        1L
                    } else {
                        maxOf(1L, ceil(totalCount.toDouble() / pageSize.toDouble()).toLong())
                    }
                    dispatch(CollectionStore.Msg.SetMaxPage(calculatedMaxPage))

                    val startOffset = currentPage.toLong() * pageSize
                    val paginated = filtered.drop(startOffset.toInt()).take(pageSize.toInt())
                    dispatch(CollectionStore.Msg.SetRows(paginated))
                }.collectLatest {}
            }
            scopeFromStartToStop.launch {
                workspaceSession.workspaceEnvStateFlow
                    .collectLatest {
                        dispatch(CollectionStore.Msg.SetWorkspace(it.getWorkspace()))
                    }
            }
            scopeFromStartToStop.launch {
                workspaceSession.workspaceEnvStateFlow
                    .flatMapLatest {
                        it.getTagCollectionRowsFlow()
                    }.collectLatest {
                        dispatch(CollectionStore.Msg.SetTagCollectionRows(it))
                    }
            }
            scopeFromStartToStop.launch {
                // Live due-count for the Study button badge (E2.3 follow-up).
                workspaceSession.workspaceEnvStateFlow
                    .flatMapLatest {
                        it.getDueRowsFlow(collectionId = pageData.collectionId, now = nowInMs())
                    }
                    .flowOn(io)
                    .collectLatest {
                        dispatch(CollectionStore.Msg.SetDueCount(it.size))
                    }
            }
            scopeFromStartToStop.launch {
                workspaceSession.workspaceEnvStateFlow
                    .flatMapLatest {
                        it.getCollectionFlow(collectionId = pageData.collectionId)
                    }.collectLatest {
                        if (state().collection?.name != it?.name) {
                            publish(Label.ReturnOriginalName(it?.name ?: ""))
                        }
                        dispatch(CollectionStore.Msg.SetCollection(it))
                    }
            }
        }

        // Surfaces a universal, translated "can't create a duplicate" message when a
        // create/insert fails (the storage layer rejects rows whose name already exists).
        private suspend fun <T> notifyOnRowError(result: ResultWrapper<T, String>) {
            result.fold(
                onSuccess = { },
                onFailure = { messageService.sendMessage(getString(Res.string.duplicate_entry_error)) }
            )
        }

        @OptIn(ExperimentalTime::class)
        override fun executeIntent(intent: Intent) {
            when (intent) {
                is Intent.AddTag -> {
                    scope.launch {
                        val result =
                            dialogSelectTagService.open(workspaceSession)
                        if (result != null) {
                            workspaceSession.workspaceEnvStateFlow.value.createTagRow(
                                CreateTagCollectionRowRequest(
                                    rowId = intent.row.id,
                                    tagId = result.id,
                                    createdTime = nowInMs()
                                )
                            )
                        }
                    }
                }

                is Intent.ReorderColumn -> {
                    val current = state().wordColumns
                    val from = intent.fromIndex
                    val to = intent.toIndex
                    // Guard: indices arrive from a drag gesture; cheap to validate, expensive to skip.
                    if (from !in current.indices || to !in current.indices || from == to) {
                        return
                    }
                    val moved = current.toMutableList().apply {
                        val item = removeAt(from)
                        add(to, item)
                    }.toPersistentList()
                    dispatch(CollectionStore.Msg.SetWordColumns(moved))
                    // Optional: persist to disk so the layout survives across sessions.
                    // scope.launch { workspaceSession.saveColumnLayout(pageData.collectionId, moved) }
                }

                is Intent.ResizeColumn -> {
                    val current = state().wordColumns
                    val updated = current.map { spec ->
                        if (spec.field == intent.field) spec.copy(width = intent.newWidth) else spec
                    }.toPersistentList()
                    // If the resized field isn't present (shouldn't happen, but defensively):
                    if (updated == current) return
                    dispatch(CollectionStore.Msg.SetWordColumns(updated))
                    // Optional: persist
                    // scope.launch { workspaceSession.saveColumnLayout(pageData.collectionId, updated) }
                }

                is Intent.SortByColumn -> {
                    val currentSort = state().sortColumn
                    val currentAsc = state().sortAscending
                    val newAsc = if (currentSort == intent.field) !currentAsc else true
                    dispatch(CollectionStore.Msg.SetSortState(intent.field, newAsc))
                }

                is Intent.OpenOptions -> {
                    scope.launch {
                        val langLabel = getString(Res.string.language)
                        val currentLang = languageNameFor(state().collection?.language)
                        // "—" clears the language; the rest are the shared app languages (L6).
                        val languageOptions = (
                            listOf(
                                SelectOption(
                                    text = "—",
                                    onClick = { executeIntent(Intent.SetCollectionLanguage(null)) }
                                )
                            ) + appLanguages.map { lang ->
                                SelectOption(
                                    text = lang.name,
                                    onClick = { executeIntent(Intent.SetCollectionLanguage(lang.code)) }
                                )
                            }
                            ).toPersistentList()

                        val srsEnabled = state().collection?.srsEnabled == true
                        dialogSelectOptionsService.open(
                            DialogSelectOptionsServiceInput(
                                options = listOfNotNull(
                                    // Study is only offered once the collection is opted into SRS.
                                    if (srsEnabled) SelectOption(
                                        text = getString(Res.string.study) + if (state().dueCount > 0) " (${state().dueCount})" else "",
                                        onClick = { executeIntent(Intent.StartReview) }
                                    ) else null,
                                    SelectOption(
                                        text = getString(
                                            if (srsEnabled) Res.string.srs_disable else Res.string.srs_enable
                                        ),
                                        onClick = { executeIntent(Intent.SetSrsEnabled(!srsEnabled)) }
                                    ),
                                    SelectOption(
                                        text = getString(Res.string.import_action),
                                        onClick = { executeIntent(Intent.ToggleImport(true)) }
                                    ),
                                    SelectOption(
                                        text = getString(Res.string.dict_lookup),
                                        onClick = { executeIntent(Intent.ToggleDictionary(true)) }
                                    ),
                                    SelectOption(
                                        text = getString(Res.string.export_to_anki),
                                        onClick = { executeIntent(Intent.ImportToAnki) }
                                    ),
                                    SelectOption(
                                        text = getString(Res.string.import_from_anki),
                                        onClick = { executeIntent(Intent.ImportFromAnki) }
                                    ),
                                    SelectOption(
                                        text = if (currentLang != null) "$langLabel: $currentLang" else langLabel,
                                        closeOnSelect = false,
                                        onClick = {
                                            scope.launch {
                                                dialogSelectOptionsService.open(
                                                    DialogSelectOptionsServiceInput(options = languageOptions)
                                                )
                                            }
                                        }
                                    ),
                                    SelectOption(
                                        text = getString(Res.string.delete),
                                        onClick = {
                                            scope.launch {
                                                dialogDeleteService.open(Unit)
                                            }
                                        }
                                    )
                                ).toPersistentList()
                            )
                        )
                    }
                }

                is Intent.SetSrsEnabled -> {
                    scope.launch {
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        workspaceEnv.setCollectionSrsEnabled(pageData.collectionId, intent.enabled)
                    }
                }

                is Intent.OpenWorkspaceSettings -> {
                    openWorkspaceSettings(true)
                }

                is Intent.DeleteCollectionRow -> {
                    scope.launch {
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        workspaceEnv.deleteCollectionRow(intent.id)
                    }
                }

                is Intent.OpenCollectionRow -> {
                    scope.launch {
                        navigator.navigate(
                            CollRow(
                                CollectionRowPageInput(
                                    collectionId = intent.collectionId,
                                    rowId = intent.rowId
                                )
                            )
                        )
                    }
                }

                is Intent.RenameCollectionRow -> {
                    scope.launch {
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        workspaceEnv.renameCollectionRow(
                            request = EditRowCollection(
                                rowId = intent.oldData.id,
                                editRowFields = intent.request,
                                modifiedTime = nowInMs()
                            )
                        )
                    }
                }

                is Intent.ImportToAnki -> {
                    scope.launch {
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value

                        val collectionName = state().collection?.name ?: return@launch
                        val deckName = "CedarJam::${collectionName}"
                        val rows =
                            workspaceEnv.getCollectionRows(collectionId = pageData.collectionId)
                        val ankiNotes = rows.distinctBy { d -> d.name }.map {
                            AnkiNote(
                                id = null,
                                deckName = deckName,
                                modelName = "CedarJam-basic-source",
                                fields = mapOf(
                                    "Front" to it.name,
                                    "Back" to it.translation.toString(),
                                    "Source" to "Kotlin Documentation"
                                ),
                                tags = listOf("kotlin", "programming")
                            )
                        }
                        ankiEnv.importNotes(deckName = deckName, notes = ankiNotes)
                    }
                }

                is Intent.ImportFromAnki -> {
                    scope.launch {
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        val collectionName = state().collection?.name ?: return@launch
                        val deckName = "CedarJam::${collectionName}"

                        val notes = ankiEnv.fetchNotes(deckName)
                        if (notes.isEmpty()) return@launch

                        // Reconcile by note name (Front): only create rows that
                        // don't already exist locally, so local edits aren't clobbered.
                        val existingNames = workspaceEnv
                            .getCollectionRows(collectionId = pageData.collectionId)
                            .mapTo(HashSet()) { it.name }

                        notes.forEach { note ->
                            val front = note.fields["Front"]?.trim().orEmpty()
                            if (front.isEmpty() || front in existingNames) return@forEach
                            val back = note.fields["Back"]?.trim()?.ifEmpty { null }
                            workspaceEnv.createRow(
                                request = CreateCollectionRowRequest(
                                    name = front,
                                    collectionId = pageData.collectionId,
                                    fileRelativePath = null,
                                    imgRelativePath = null,
                                    webLink = null,
                                    currentProgress = null,
                                    progressMax = null,
                                    isCompleted = false,
                                    translation = back,
                                    pronunciation = null,
                                    exampleSentence = null,
                                    createdTime = nowInMs(),
                                )
                            )
                        }
                    }
                }

//                is Intent.Generate -> {
//                    scope.launch {
//                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
//                        val name = "rowwww"
//                        for (item in 0 until 500000) {
//                            workspaceEnv.createCollectionRow(
//                                CreateCollectionRowRequest(
//                                    name = "$name$item",
//                                    collectionId = pageData.collectionId,
//                                    createdTime = nowInMs()
//                                )
//                            )
//                        }
//                    }
//                }

                is Intent.AddCollectionRow -> {
                    scope.launch {
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        val collectionRow = dialogAddCollectionRowService.open(workspaceSession)
                        if (collectionRow != null) {
                            val result = workspaceEnv.createRow(
                                request = CreateCollectionRowRequest(
                                    name = collectionRow.name,
                                    collectionId = pageData.collectionId,
                                    fileRelativePath = collectionRow.fileRelativePath,
                                    imgRelativePath = collectionRow.imgRelativePath,
                                    webLink = collectionRow.webLink,
                                    currentProgress = collectionRow.currentProgress,
                                    progressMax = collectionRow.progressMax,
                                    isCompleted = collectionRow.isCompleted,
                                    translation = collectionRow.translation,
                                    pronunciation = collectionRow.pronunciation,
                                    exampleSentence = collectionRow.exampleSentence,
                                    createdTime = nowInMs()
                                )
                            )
                            notifyOnRowError(result)
                        }
                    }
                }

                is Intent.CreateCollectionRow -> {
                    scope.launch {
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        val result = workspaceEnv.createRow(
                            request = CreateCollectionRowRequest(
                                name = intent.name,
                                collectionId = pageData.collectionId,
                                fileRelativePath = null,
                                imgRelativePath = null,
                                webLink = null,
                                currentProgress = null,
                                progressMax = null,
                                isCompleted = false,
                                translation = null,
                                pronunciation = null,
                                exampleSentence = null,
                                createdTime = nowInMs()
                            )
                        )
                        notifyOnRowError(result)
                    }
                }

                is Intent.ToggleDictionary -> {
                    dispatch(CollectionStore.Msg.SetDictionaryOpen(intent.open))
                    if (!intent.open) dispatch(CollectionStore.Msg.SetDictionaryResult(null))
                }

                is Intent.LookupWord -> {
                    scope.launch {
                        dispatch(CollectionStore.Msg.SetDictionaryLoading(true))
                        dispatch(CollectionStore.Msg.SetDictionaryResult(null))
                        val lang = state().collection?.language ?: "en"
                        val result = dictionaryEnv.lookup(intent.word, lang)
                        dispatch(CollectionStore.Msg.SetDictionaryResult(result))
                        dispatch(CollectionStore.Msg.SetDictionaryLoading(false))
                    }
                }

                is Intent.AddDictionaryEntry -> {
                    scope.launch {
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        val result = workspaceEnv.createRow(
                            request = CreateCollectionRowRequest(
                                name = intent.entry.word,
                                collectionId = pageData.collectionId,
                                translation = intent.entry.definition,
                                pronunciation = intent.entry.phonetic,
                                createdTime = nowInMs(),
                            )
                        )
                        notifyOnRowError(result)
                    }
                    dispatch(CollectionStore.Msg.SetDictionaryOpen(false))
                    dispatch(CollectionStore.Msg.SetDictionaryResult(null))
                }

                is Intent.ChangeViewType -> {
                    scope.launch {
                        val collection = state().collection
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        if (collection != null) {
                            workspaceEnv.updateCollection(
                                request = UpdateDataCollectionRequest(
                                    id = collection.id,
                                    viewType = intent.viewType,
                                    modifiedTime = nowInMs()
                                )
                            )
                        }
                    }
                }

                is Intent.SetCollectionLanguage -> {
                    scope.launch {
                        val collection = state().collection ?: return@launch
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        workspaceEnv.updateCollectionLanguage(
                            id = collection.id,
                            language = intent.language,
                            modifiedTime = nowInMs()
                        )
                    }
                }

                is Intent.OpenWebLink -> {
                    utilsService.openLink(intent.value)
                }

                is Intent.OpenDocument -> {
                    scope.launch {
                        resultBlock {
                            val result =
                                navigateToFileUseCase.invoke(NavigateToFile.RelativePath(intent.value))
                            val timestamp = bind(result)
                            navigator.navigate(Route.File(FilePageInput(timestamp)))
                        }
                    }
                }

                is Intent.AddCollectionRowTag -> {
                    scope.launch {
                        try {
                            val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                            val tag = dialogSelectTagService.open(workspaceSession)
                            if (tag != null) {
                                workspaceEnv.createTagRow(
                                    request = CreateTagCollectionRowRequest(
                                        tagId = tag.id,
                                        rowId = intent.oldData.id,
                                        createdTime = nowInMs()
                                    )
                                )
                            }
                        } catch (exc: Exception) {
                        }
                    }
                }

                Intent.NextPage -> {
                    if (currentPageState.value < state().maxPage - 1)
                        currentPageState.value = currentPageState.value + 1
                }

                Intent.PreviousPage -> {
                    if (currentPageState.value > 0)
                        currentPageState.value = currentPageState.value - 1
                }

                is Intent.SetDocumentToRow -> {
                    scope.launch {
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value

                        when (val data = intent.fileTreeNode.data) {
                            is FileTreeItemPresentation.FileTreeItemPresentationData.File -> {
                                val ext = data.fileNode.name.extension?.lowercase() ?: ""
                                val isImage = ext in setOf("png", "jpg", "jpeg", "webp", "gif", "bmp", "svg")
                                var updateRequest = if (isImage) {
                                    intent.row.copy(
                                        imgRelativePath = data.fileNode.getRelativePath(),
                                        modifiedTime = nowInMs()
                                    ).mapToUpdateRequest()
                                } else {
                                    intent.row.copy(
                                        fileRelativePath = data.fileNode.getRelativePath(),
                                        modifiedTime = nowInMs()
                                    ).mapToUpdateRequest()
                                }
                                if (ext == "pdf") {
                                    try {
                                        val pdfReuslt = getPdfResult(data.fileNode.getFullPath())
                                        updateRequest =
                                            updateRequest.copy(progressMax = pdfReuslt.numberOfPages.toDouble())
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    }
                                }

                                workspaceEnv.updateCollectionRow(
                                    request = updateRequest
                                )
                            }

                            else -> {}
                        }
                    }
                }

                is Intent.RenameCollection -> {
                    val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                    try {
                        workspaceEnv.renameCollection(
                            RenameDataCollectionRequest(
                                id = pageData.collectionId,
                                newName = intent.newName,
                                modifiedTime = nowInMs()
                            )
                        )
                    } catch (exc: IllegalArgumentException) {
                        val oldName = state().collection?.name ?: ""
                        println("RenameCollection ${exc.message}. oldName: ${oldName}")
                        this.publish(Label.ReturnOriginalName(oldName))
                    }
                }
                is Intent.UpdateSearchQuery -> {
                    searchQueryState.value = intent.query
                    dispatch(CollectionStore.Msg.SetSearchQuery(intent.query))
                }

                is Intent.SetCompletionFilter -> {
                    completionFilterState.value = intent.filter
                    currentPageState.value = 0 // a filter change can shrink the page count
                    dispatch(CollectionStore.Msg.SetCompletionFilter(intent.filter))
                }

                is Intent.FilterByTag -> {
                    scope.launch {
                        val tag = dialogSelectTagService.open(workspaceSession)
                        if (tag != null) {
                            tagFilterState.value = tag
                            currentPageState.value = 0
                            dispatch(CollectionStore.Msg.SetTagFilter(tag))
                        }
                    }
                }

                is Intent.ClearTagFilter -> {
                    tagFilterState.value = null
                    currentPageState.value = 0
                    dispatch(CollectionStore.Msg.SetTagFilter(null))
                }

                is Intent.SetStackedFilters -> {
                    stackedFiltersState.value = intent.filters
                    currentPageState.value = 0
                    dispatch(CollectionStore.Msg.SetStackedFilters(intent.filters.toImmutableList()))
                }

                is Intent.SetStackedSorts -> {
                    stackedSortsState.value = intent.sorts
                    currentPageState.value = 0
                    dispatch(CollectionStore.Msg.SetStackedSorts(intent.sorts.toImmutableList()))
                }

                is Intent.SaveCurrentView -> {
                    val name = intent.name.trim()
                    if (name.isNotEmpty()) {
                        val view = SavedCollectionView(
                            name = name,
                            query = searchQueryState.value ?: "",
                            completed = completionFilterState.value.toCompletedLong(),
                            tagId = tagFilterState.value?.id?.value,
                            stackedFilters = stackedFiltersState.value,
                            stackedSorts = stackedSortsState.value
                        )
                        scope.launch {
                            val settings = workspaceSession.getSettingsFlow().value
                            val updated = settings.savedViews.filterNot { it.name == name } + view
                            workspaceSession.setSettings(settings.copy(savedViews = updated))
                        }
                    }
                }

                is Intent.ApplyView -> {
                    val view = intent.view
                    searchQueryState.value = view.query.ifEmpty { null }
                    completionFilterState.value = CompletionFilter.fromCompletedLong(view.completed)
                    val tag = state().tags.firstOrNull { it.id.value == view.tagId }
                    tagFilterState.value = tag
                    stackedFiltersState.value = view.stackedFilters
                    stackedSortsState.value = view.stackedSorts
                    currentPageState.value = 0
                    dispatch(CollectionStore.Msg.SetSearchQuery(view.query))
                    dispatch(CollectionStore.Msg.SetCompletionFilter(completionFilterState.value))
                    dispatch(CollectionStore.Msg.SetTagFilter(tag))
                    dispatch(CollectionStore.Msg.SetStackedFilters(view.stackedFilters.toImmutableList()))
                    dispatch(CollectionStore.Msg.SetStackedSorts(view.stackedSorts.toImmutableList()))
                }

                is Intent.DeleteView -> {
                    scope.launch {
                        val settings = workspaceSession.getSettingsFlow().value
                        val updated = settings.savedViews.filterNot { it.name == intent.view.name }
                        workspaceSession.setSettings(settings.copy(savedViews = updated))
                    }
                }

                is Intent.StartReview -> {
                    scope.launch {
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        val due = workspaceEnv
                            .getDueRowsFlow(pageData.collectionId, nowInMs())
                            .first()
                        dispatch(CollectionStore.Msg.SetDueRows(due))
                        dispatch(CollectionStore.Msg.SetReviewing(true))
                    }
                }

                is Intent.GradeReview -> {
                    scope.launch {
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        val now = nowInMs()
                        val scheduled = ReviewScheduler.schedule(
                            state = intent.row.toCardState(),
                            rating = intent.rating,
                            now = now,
                        )
                        workspaceEnv.updateReviewState(
                            UpdateReviewStateRequest(
                                id = intent.row.id,
                                nextReviewTime = scheduled.nextReviewTime,
                                intervalDays = scheduled.intervalDays,
                                easeFactor = scheduled.easeFactor,
                                reviewCount = scheduled.reviewCount,
                                lapses = scheduled.lapses,
                                lastReviewedTime = now,
                            )
                        )
                    }
                }

                is Intent.EndReview -> {
                    dispatch(CollectionStore.Msg.SetReviewing(false))
                    dispatch(CollectionStore.Msg.SetDueRows(emptyList()))
                }

                is Intent.ToggleImport -> {
                    dispatch(CollectionStore.Msg.SetImporting(intent.show))
                }

                is Intent.ImportRows -> {
                    scope.launch {
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        ImportParser.parse(intent.text).forEach { parsed ->
                            workspaceEnv.createRow(
                                request = CreateCollectionRowRequest(
                                    name = parsed.name,
                                    collectionId = pageData.collectionId,
                                    fileRelativePath = null,
                                    imgRelativePath = null,
                                    webLink = null,
                                    currentProgress = null,
                                    progressMax = null,
                                    isCompleted = false,
                                    translation = parsed.translation,
                                    pronunciation = parsed.pronunciation,
                                    exampleSentence = parsed.exampleSentence,
                                    createdTime = nowInMs(),
                                )
                            )
                        }
                        dispatch(CollectionStore.Msg.SetImporting(false))
                    }
                }
            }
        }
    }

    private object ReducerImpl : Reducer<State, CollectionStore.Msg> {
        override fun State.reduce(msg: CollectionStore.Msg): State {
            return when (msg) {
                is CollectionStore.Msg.SetWordColumns -> copy(wordColumns = msg.value)
                is CollectionStore.Msg.SetRows -> copy(rows = msg.value.toPersistentList())
                is CollectionStore.Msg.SetTotalRowCount -> copy(totalRowCount = msg.value)
                is CollectionStore.Msg.SetCollection -> copy(collection = msg.value)
                is CollectionStore.Msg.SetWorkspace -> copy(workspace = msg.value)
                is CollectionStore.Msg.SetTagCollectionRows -> copy(tagCollectionRows = msg.value.toPersistentList())
                is CollectionStore.Msg.SetCurrentPage -> copy(currentPage = msg.value)
                is CollectionStore.Msg.SetMaxPage -> copy(maxPage = msg.value)
                is CollectionStore.Msg.SetTags -> copy(tags = msg.value)
                is CollectionStore.Msg.SetSearchQuery -> copy(searchQuery = msg.value)
                is CollectionStore.Msg.SetSortState -> copy(sortColumn = msg.column, sortAscending = msg.ascending)
                is CollectionStore.Msg.SetReviewing -> copy(isReviewing = msg.value)
                is CollectionStore.Msg.SetDueCount -> copy(dueCount = msg.value)
                is CollectionStore.Msg.SetDictionaryOpen -> copy(isDictionaryOpen = msg.value)
                is CollectionStore.Msg.SetDictionaryLoading -> copy(isDictionaryLoading = msg.value)
                is CollectionStore.Msg.SetDictionaryResult -> copy(dictionaryResult = msg.value)
                is CollectionStore.Msg.SetDueRows -> copy(dueRows = msg.value.toPersistentList())
                is CollectionStore.Msg.SetImporting -> copy(isImporting = msg.value)
                is CollectionStore.Msg.SetCompletionFilter -> copy(completionFilter = msg.value)
                is CollectionStore.Msg.SetTagFilter -> copy(tagFilter = msg.value)
                is CollectionStore.Msg.SetSavedViews -> copy(savedViews = msg.value)
                is CollectionStore.Msg.SetStackedFilters -> copy(stackedFilters = msg.value)
                is CollectionStore.Msg.SetStackedSorts -> copy(stackedSorts = msg.value)
            }
        }
    }
}