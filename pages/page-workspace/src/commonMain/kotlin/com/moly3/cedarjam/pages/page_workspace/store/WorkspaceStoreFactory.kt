package com.moly3.cedarjam.pages.page_workspace.store

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import co.touchlab.kermit.Logger
import com.arkivanov.essenty.lifecycle.Lifecycle
import com.arkivanov.essenty.lifecycle.doOnResume
import com.arkivanov.essenty.statekeeper.StateKeeper
import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.moly3.cedarjam.core.coordinator.SetIsDarkCoordinator
import com.moly3.cedarjam.core.domain.dialog.DialogColorPickerService
import com.moly3.cedarjam.core.domain.dialog.DialogDeleteService
import com.moly3.cedarjam.core.domain.dialog.DialogSelectOptionsService
import com.moly3.cedarjam.core.domain.dialog.model.DialogSelectOptionsServiceInput
import com.moly3.cedarjam.core.domain.dialog.model.SelectOption
import com.moly3.cedarjam.core.domain.service.NoteTemplate
import com.moly3.cedarjam.core.domain.service.NoteTemplateId
import com.moly3.cedarjam.core.domain.service.builtInNoteTemplates
import com.moly3.cedarjam.core.domain.service.renderNoteTemplate
import com.moly3.cedarjam.core.domain.func.doNothing
import com.moly3.cedarjam.core.domain.func.findNewNameOrDefault
import com.moly3.cedarjam.core.domain.func.hiddenDirectory
import com.moly3.cedarjam.core.domain.func.nowInMs
import com.moly3.cedarjam.core.domain.func.openFileInExplorer
import com.moly3.cedarjam.core.domain.func.pathWrapper
import com.moly3.cedarjam.core.domain.func.shareFile
import com.moly3.cedarjam.core.domain.io
import com.moly3.cedarjam.core.domain.model.FileName
import com.moly3.cedarjam.core.domain.model.FileTreeNode
import com.moly3.cedarjam.core.domain.model.FileTreeNode.Companion.getAll
import com.moly3.cedarjam.core.domain.model.IndexFileDto
import com.moly3.cedarjam.core.domain.model.NavigateToFile
import com.moly3.cedarjam.core.domain.model.UIState
import com.moly3.cedarjam.core.domain.model.bind
import com.moly3.cedarjam.core.domain.model.fold
import com.moly3.cedarjam.core.domain.model.navigation.input.CollectionPageInput
import com.moly3.cedarjam.core.domain.model.navigation.input.FilePageInput
import com.moly3.cedarjam.core.domain.model.navigation.input.TagPageInput
import com.moly3.cedarjam.core.domain.model.request.CreateCollectionRequest
import com.moly3.cedarjam.core.domain.model.request.CreateTagRequest
import com.moly3.cedarjam.core.domain.model.request.RenameDataCollectionRequest
import com.moly3.cedarjam.core.domain.model.request.RenameTagRequest
import com.moly3.cedarjam.core.domain.model.request.UpdateTagRequest
import com.moly3.cedarjam.core.domain.model.resultBlock
import com.moly3.cedarjam.core.domain.repository.IFilesRepository
import com.moly3.cedarjam.core.domain.repository.getTempFileNode
import com.moly3.cedarjam.core.domain.service.AlertService
import com.moly3.cedarjam.core.domain.service.FileManagerService
import com.moly3.cedarjam.core.domain.service.IMessageService
import com.moly3.cedarjam.core.domain.service.WorkspaceSession
import com.moly3.cedarjam.core.domain.usecase.INavigateToFileUseCase
import com.moly3.cedarjam.core.domain.usecase.ISyncUseCase
import com.moly3.cedarjam.core.ui.func.recalculateTabWeights
import com.moly3.cedarjam.core.ui.model.CJText
import com.moly3.cedarjam.core.ui.model.FileTreeItemPresentation
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.ui.model.PageNameData
import com.moly3.cedarjam.navigation.BaseExecutor
import com.moly3.cedarjam.navigation.Navigator
import com.moly3.cedarjam.navigation.Route
import com.moly3.cedarjam.navigation.Route.Collection
import com.moly3.cedarjam.navigation.Route.MainGraph
import com.moly3.cedarjam.navigation.Route.MainHome
import com.moly3.cedarjam.navigation.Route.Tag
import com.moly3.cedarjam.navigation.consumeOrDefault
import com.moly3.cedarjam.pages.page_workspace.Intent
import com.moly3.cedarjam.pages.page_workspace.Label
import com.moly3.cedarjam.pages.page_workspace.Label.ScrollToIndex
import com.moly3.cedarjam.pages.page_workspace.State
import com.moly3.cedarjam.pages.page_workspace.State.Companion.fromSaveable
import com.moly3.cedarjam.pages.page_workspace.State.Companion.toSaveable
import com.moly3.cedarjam.pages.page_workspace.func.revealFile
import com.moly3.cedarjam.pages.page_workspace.model.ContextMenuButton
import com.moly3.cedarjam.pages.page_workspace.model.ContextMenuData
import com.moly3.cedarjam.pages.page_workspace.model.RenameFileNodeData
import com.moly3.cedarjam.pages.page_workspace.store.WorkspaceStore.Msg.SetCommandPaletteOpen
import com.moly3.cedarjam.pages.page_workspace.store.WorkspaceStore.Msg.SetActiveTab
import com.moly3.cedarjam.pages.page_workspace.store.WorkspaceStore.Msg.SetActiveWorkspace
import com.moly3.cedarjam.pages.page_workspace.store.WorkspaceStore.Msg.SetContextMenu
import com.moly3.cedarjam.pages.page_workspace.store.WorkspaceStore.Msg.SetCurrentTabData
import com.moly3.cedarjam.pages.page_workspace.store.WorkspaceStore.Msg.SetDatabaseStatus
import com.moly3.cedarjam.pages.page_workspace.store.WorkspaceStore.Msg.SetFileNodesTree
import com.moly3.cedarjam.pages.page_workspace.store.WorkspaceStore.Msg.SetIndexFiles
import com.moly3.cedarjam.pages.page_workspace.store.WorkspaceStore.Msg.SetIsFullMenu
import com.moly3.cedarjam.pages.page_workspace.store.WorkspaceStore.Msg.SetLockedMenuCovered
import com.moly3.cedarjam.pages.page_workspace.store.WorkspaceStore.Msg.SetMenuCovered
import com.moly3.cedarjam.pages.page_workspace.store.WorkspaceStore.Msg.SetMenuWidth
import com.moly3.cedarjam.pages.page_workspace.store.WorkspaceStore.Msg.SetOpenedDirectories
import com.moly3.cedarjam.pages.page_workspace.store.WorkspaceStore.Msg.SetPosition
import com.moly3.cedarjam.pages.page_workspace.store.WorkspaceStore.Msg.SetRenameFileNodeData
import com.moly3.cedarjam.pages.page_workspace.store.WorkspaceStore.Msg.SetSyncStatus
import com.moly3.cedarjam.pages.page_workspace.store.WorkspaceStore.Msg.SetTabSizes
import com.moly3.cedarjam.pages.page_workspace.store.WorkspaceStore.Msg.SetWorkspaceFont
import com.moly3.cedarjam.pages.page_workspace.store.WorkspaceStore.Msg.SetWorkspaceSettings
import com.moly3.cedarjam.pages.page_workspace.ui.internal.MenuCoveredId
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.tpl_blank
import com.moly3.cedarjam.ui.tpl_book
import com.moly3.cedarjam.ui.tpl_daily
import com.moly3.cedarjam.ui.tpl_vocabulary
import org.jetbrains.compose.resources.getString
import com.moly3.cedarjam.ui.change_color
import com.moly3.cedarjam.ui.collections
import com.moly3.cedarjam.ui.create_canvas_file
import com.moly3.cedarjam.ui.create_markdown_file
import com.moly3.cedarjam.ui.delete
import com.moly3.cedarjam.ui.export_as_zip
import com.moly3.cedarjam.ui.files
import com.moly3.cedarjam.ui.graph
import com.moly3.cedarjam.ui.home
import com.moly3.cedarjam.ui.learning_statistics
import com.moly3.cedarjam.ui.practice
import com.moly3.cedarjam.ui.rename
import com.moly3.cedarjam.ui.resources
import com.moly3.cedarjam.ui.show_in_finder
import com.moly3.cedarjam.ui.tags
import com.moly3.cedarjam.ui.upload_as_resource
import com.moly3.cedarjam.ui.upload_file
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.openFilePicker
import io.github.vinceglb.filekit.extension
import io.github.vinceglb.filekit.nameWithoutExtension
import io.github.vinceglb.filekit.readBytes
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.collections.immutable.toPersistentList
import kotlinx.collections.immutable.toPersistentSet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.moly3.cedarjam.core.domain.func.combine as cjCombine

internal class WorkspaceStoreFactory(
    private val storeFactory: StoreFactory,
    private val lifecycle: Lifecycle,
    private val workspaceSession: WorkspaceSession,
    private val navigator: Navigator,
    private val setIsDarkCoordinator: SetIsDarkCoordinator,
    private val alertService: AlertService,
    private val filesRepo: IFilesRepository,
    private val syncUseCase: ISyncUseCase,
    private val messagerService: IMessageService,
    private val dialogColorPickerService: DialogColorPickerService,
    private val dialogDeleteService: DialogDeleteService,
    private val dialogSelectOptionsService: DialogSelectOptionsService,
    private val fileManagerService: FileManagerService,
    private val navigateToFileUseCase: INavigateToFileUseCase,
    private val onSettingsOpen: () -> Unit,
) {
//    private val setIsDarkCoordinator: SetIsDarkCoordinator get() = graphDeps.setIsDarkCoordinator
//    private val alertService: AlertService get() = graphDeps.alertService
//    private val filesRepo: IFilesRepository get() = graphDeps.filesRepository
//    private val syncUseCase: ISyncUseCase get() = graphDeps.syncUseCase
//    private val messagerService: IMessageService get() = graphDeps.messageService
//    private val dialogColorPickerService: DialogColorPickerService get() = graphDeps.dialogColorPickerService
//    private val dialogDeleteService: DialogDeleteService get() = graphDeps.dialogDeleteService
//    private val fileManagerService: FileManagerService by lazy {
//        workspaceSession.fileManagerService
//    }
//    private val navigator: Navigator get() = graphDeps.navigator
//    private val navigateToFileUseCase: INavigateToFileUseCase
//        get() = graphDeps.navigateToFileUseCaseFactory(fileManagerService)

    private var _cursorPosition: Offset? = null

    fun create(stateKeeper: StateKeeper): WorkspaceStore = object : WorkspaceStore,
        Store<Intent, State, Label> by storeFactory.create(
            name = WorkspaceStore::class.simpleName,
            initialState = stateKeeper.consumeOrDefault(
                "WorkspaceStore",
                State.SaveableState.serializer(),
                default = State().toSaveable()
            ).fromSaveable(),
            bootstrapper = SimpleBootstrapper(Unit),
            executorFactory = ::ExecutorImpl,
            reducer = ReducerImpl
        ) {
    }.also {
        stateKeeper.register(
            key = "WorkspaceStore",
            strategy = State.SaveableState.serializer()
        ) {
            it.state.toSaveable()
        }
    }

    private fun parseFiles(
        fileNodes: List<FileTreeNode>,
        indexFiles: List<IndexFileDto>
    ): List<FileTreeItemPresentation> {
        val resourceItems = mutableListOf<FileTreeItemPresentation>()

        for (fileNode in fileNodes.sortedBy { b ->
            when (b) {
                is FileTreeNode.Directory -> 0
                is FileTreeNode.File -> 1
            }
        }) {
            val syncStatus =
                indexFiles.firstOrNull { d -> d.relativePath == fileNode.getRelativePath() }?.serverSyncStatus
            val parse = if (fileNode.isDirectory())
                parseFiles(
                    fileNode.getChildrenOrNull() ?: listOf(),
                    indexFiles
                ) else null

            resourceItems.add(
                FileTreeItemPresentation(
                    key = "file: ${fileNode.getFullPath()}",
                    name = CJText.Raw(fileNode.getShortName()),
                    data = when (fileNode) {
                        is FileTreeNode.Directory -> FileTreeItemPresentation.FileTreeItemPresentationData.Directory(
                            fileNode,
                            isDragEnabled = true,
                            syncStatus = syncStatus
                        )

                        is FileTreeNode.File -> FileTreeItemPresentation.FileTreeItemPresentationData.File(
                            fileNode,
                            syncStatus = syncStatus
                        )
                    },
                    fileExtension = when (fileNode) {
                        is FileTreeNode.Directory -> null
                        is FileTreeNode.File -> fileNode.name.extension
                    },
                    children = parse?.toPersistentList()
                )
            )
        }

        return resourceItems
    }


    private inner class ExecutorImpl :
        BaseExecutor<Intent, Unit, State, WorkspaceStore.Msg, Label>(lifecycle) {

        private val menuTreeState = MutableStateFlow<ImmutableList<FileTreeItemPresentation>>(
            persistentListOf()
        )
        private val annoationsTreeState = MutableStateFlow<ImmutableList<FileTreeItemPresentation>>(
            persistentListOf()
        )
        private val tagsTreeState = MutableStateFlow<ImmutableList<FileTreeItemPresentation>>(
            persistentListOf()
        )
        private val collectionsTreeState =
            MutableStateFlow<ImmutableList<FileTreeItemPresentation>>(
                persistentListOf()
            )
        private val filesTreeState = MutableStateFlow<ImmutableList<FileTreeItemPresentation>>(
            persistentListOf()
        )

        private suspend fun send(targetPath: String) {
            val pair = revealFile(
                targetPath,
                openedDirectories = state().openedDirectories,
                files = state().files
            )
            if (pair != null) {
                dispatch(WorkspaceStore.Msg.SetOpenedDirectories(pair.first.toImmutableSet()))
                publish(Label.ScrollToIndex(pair.second))
            }
        }

        private fun updateSyncStatus() {
//            scope.launch {
//                dispatch(WorkspaceStore.Msg.SetSyncStatus(UIState.Loading))
//                val sync =
//                    syncUseCase.getStatus(workspace = workspaceSession.workspaceEnvStateFlow.value)
//                dispatch(WorkspaceStore.Msg.SetSyncStatus(sync.mapToUIState { "" }))
//            }
        }

        override fun onStart(scopeFromStartToStop: CoroutineScope) {
            super.onStart(scopeFromStartToStop)

            lifecycle.doOnResume {
                scope.launch {
                    workspaceSession.workspaceEnvStateFlow.value.updateTimes()
                }

                updateSyncStatus()
            }
            scopeFromStartToStop.launch {
                workspaceSession.workspaceEnvStateFlow.value.getIndexFilesFlow().collectLatest {
                    dispatch(WorkspaceStore.Msg.SetIndexFiles(it.toPersistentList()))
                }
            }
            scopeFromStartToStop.launch {
                updateSyncStatus()
            }
            scopeFromStartToStop.launch {
                workspaceSession.getSettingsFlow().collectLatest {
                    dispatch(WorkspaceStore.Msg.SetWorkspaceSettings(it))
                }
            }
            scopeFromStartToStop.launch {
                workspaceSession.initConfigAndFiles()
                workspaceSession.loadLocalFont()

                workspaceSession.workspaceFont.collectLatest {
                    dispatch(WorkspaceStore.Msg.SetWorkspaceFont(it))
                }
            }
            scopeFromStartToStop.launch {
                cjCombine(
                    menuTreeState,
                    annoationsTreeState,
                    tagsTreeState,
                    collectionsTreeState,
                    filesTreeState
                ) { menu, annotations, tags, collections, files ->
                    val allTree = mutableListOf<FileTreeItemPresentation>()
                    allTree.addAll(menu)
                    allTree.addAll(annotations)
                    allTree.addAll(tags)
                    allTree.addAll(collections)
                    allTree.addAll(files)
                    allTree.toPersistentList()
                }.flowOn(io).collectLatest {
                    dispatch(WorkspaceStore.Msg.SetFileNodesTree(it))
                }
            }
            val menuPressentaitons = mutableListOf<FileTreeItemPresentation>()

            menuPressentaitons.add(
                FileTreeItemPresentation(
                    key = "home_tab",
                    name = CJText.Res(Res.string.home),
                    data = FileTreeItemPresentation.FileTreeItemPresentationData.Home,
                )
            )
            menuPressentaitons.add(
                FileTreeItemPresentation(
                    key = "graph_tab",
                    name = CJText.Res(Res.string.graph),
                    data = FileTreeItemPresentation.FileTreeItemPresentationData.Graph,
                )
            )
            menuPressentaitons.add(
                FileTreeItemPresentation(
                    key = "stats_tab",
                    name = CJText.Res(Res.string.learning_statistics),
                    data = FileTreeItemPresentation.FileTreeItemPresentationData.Stats,
                )
            )
            menuPressentaitons.add(
                FileTreeItemPresentation(
                    key = "training_tab",
                    name = CJText.Res(Res.string.practice),
                    data = FileTreeItemPresentation.FileTreeItemPresentationData.Training,
                )
            )
            scopeFromStartToStop.launch {
                menuTreeState.emit(menuPressentaitons.toPersistentList())
            }
            scopeFromStartToStop.launch {
                workspaceSession.annotationsFlow.collectLatest {
                    annoationsTreeState.emit(
                        persistentListOf(
                            FileTreeItemPresentation(
                                key = "annotations_tab",
                                name = CJText.Raw("annotations: ${it.size}"),
                                data = FileTreeItemPresentation.FileTreeItemPresentationData.Annotations,
                            )
                        )
                    )
                }
            }

            scopeFromStartToStop.launch {
                workspaceSession.tagsFlow.map { tags ->
                    val presentations = mutableListOf<FileTreeItemPresentation>()
                    val tagItems = buildNestedTagItems(tags)
                    presentations.add(
                        FileTreeItemPresentation(
                            key = "tags_tab",
                            name = CJText.Res(Res.string.tags),
                            data = FileTreeItemPresentation.FileTreeItemPresentationData.Tags,
                            children = tagItems.toPersistentList()
                        )
                    )
                    presentations.toPersistentList()
                }.flowOn(io)
                    .collectLatest {
                        tagsTreeState.emit(it)
                    }
            }
            scopeFromStartToStop.launch {
                workspaceSession.collectionsFlow.map { collections ->
                    val presentations = mutableListOf<FileTreeItemPresentation>()
                    val collectionsItems = mutableListOf<FileTreeItemPresentation>()
                    for (collection in collections) {
                        collectionsItems.add(
                            FileTreeItemPresentation(
                                key = "collection: ${collection.id}",
                                name = CJText.Raw(collection.name),
                                data = FileTreeItemPresentation.FileTreeItemPresentationData.Collection(
                                    collection.id
                                ),
                            )
                        )
                    }
                    presentations.add(
                        FileTreeItemPresentation(
                            key = "collections_tab",
                            name = CJText.Res(Res.string.collections),
                            data = FileTreeItemPresentation.FileTreeItemPresentationData.Collections,
                            children = collectionsItems.toPersistentList()
                        )
                    )
                    presentations.toPersistentList()
                }.flowOn(io).collectLatest {
                    collectionsTreeState.emit(it)
                }
            }
            scopeFromStartToStop.launch {
                combine(
                    workspaceSession.getFileNodes,
                    workspaceSession.getResources(),
                    workspaceSession.indexFilesFlow
                ) { files, resourcesState, indexFiles ->
                    val presentations = mutableListOf<FileTreeItemPresentation>()

                    try {
                        val resourcesDirectory: FileTreeNode.Directory? = when (resourcesState) {
                            is UIState.Error,
                            UIState.Loading -> null

                            is UIState.Success -> {
                                resourcesState.data.firstOrNull() as? FileTreeNode.Directory
                            }
                        }
                        presentations.add(
                            FileTreeItemPresentation(
                                key = "resources_tab",
                                name = CJText.Res(Res.string.resources),
                                data = FileTreeItemPresentation.FileTreeItemPresentationData.Directory(
                                    resourcesDirectory!!,
                                    isDragEnabled = false,
                                    syncStatus = null
                                ),
                                children = parseFiles(
                                    resourcesDirectory.getChildrenOrNull() ?: listOf(),
                                    indexFiles
                                ).toPersistentList()
                            )
                        )
                        val filesDirectory: FileTreeNode.Directory? = when (files) {
                            is UIState.Error,
                            UIState.Loading -> null

                            is UIState.Success -> {
                                files.data.firstOrNull() as? FileTreeNode.Directory
                            }
                        }
                        if (filesDirectory != null) {
                            presentations.add(
                                FileTreeItemPresentation(
                                    key = "files_tab",
                                    name = CJText.Res(Res.string.files),
                                    data = FileTreeItemPresentation.FileTreeItemPresentationData.Directory(
                                        filesDirectory,
                                        isDragEnabled = false,
                                        syncStatus = null
                                    ),
                                    children = parseFiles(
                                        filesDirectory.getChildrenOrNull() ?: listOf(),
                                        indexFiles
                                    ).toPersistentList()
                                )
                            )
                        }
                    } catch (exc: Exception) {
                        val msg = "" + exc.message
                    }
                    presentations.toPersistentList()
                }.flowOn(io)
                    .collectLatest {
                        filesTreeState.emit(it)
                    }
            }
            scopeFromStartToStop.launch {
                workspaceSession.workspaceEnvStateFlow.collectLatest {
                    dispatch(WorkspaceStore.Msg.SetActiveWorkspace(it.getWorkspace()))
                }
            }
            scopeFromStartToStop.launch {
                workspaceSession.databaseStatusFlow.collectLatest {
                    Logger.d { "databaseStatusFlow.collectLatest: ${it}" }
                    dispatch(WorkspaceStore.Msg.SetDatabaseStatus(it))
                }
            }

        }

        private fun hideContextMenu() {
            dispatch(WorkspaceStore.Msg.SetContextMenu(null))
        }

        private fun createFile(parentNode: FileTreeNode.Directory, newFileName: FileName) {
            scope.launch {
                workspaceSession.workspaceEnvStateFlow.value.createFileNode(
                    parentRelativePath = parentNode.getRelativePath(),
                    fileName = newFileName,
                    isAbsoluteNew = true,
                    byteArray = null
                )
            }
        }

        /** Localised display names for the built-in note templates (Z5). */
        private suspend fun templateLabels(): Map<NoteTemplateId, String> = mapOf(
            NoteTemplateId.Blank to getString(Res.string.tpl_blank),
            NoteTemplateId.Daily to getString(Res.string.tpl_daily),
            NoteTemplateId.Vocabulary to getString(Res.string.tpl_vocabulary),
            NoteTemplateId.Book to getString(Res.string.tpl_book),
        )

        /** Creates a note in [parentPath] seeded with [tpl], substituting date/title tokens. */
        private suspend fun createNoteFromTemplate(parentPath: String, tpl: NoteTemplate) {
            val now = nowInMs()
            val baseName = tpl.fileBaseName?.let { renderNoteTemplate(it, "Untitled", now) } ?: "Untitled"
            val body = renderNoteTemplate(tpl.body, baseName, now)
            workspaceSession.workspaceEnvStateFlow.value.createFileNode(
                parentRelativePath = parentPath,
                fileName = FileName(name = baseName, extension = "md"),
                isAbsoluteNew = true,
                byteArray = body.takeIf { it.isNotEmpty() }?.encodeToByteArray()
            )
            updateSyncStatus()
        }

        private suspend fun exportNodeAndShare(node: FileTreeNode) {
            val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
            val workspacePath = workspaceEnv.getWorkspace().absolutePath
            val node = when (node) {
                is FileTreeNode.Directory -> filesRepo.getNodes(
                    workspacePath,
                    node.getFullPath()
                )

                is FileTreeNode.File -> listOf(node)
            }
            val exportFile = workspaceEnv.getTempFileNode(FileName("exportShare", "zip"))
            filesRepo.deleteNode(exportFile)
            val filesToPackInZip = mutableListOf<String>()
            val allNodes = node.getAll()
            for (node in allNodes) {
                filesToPackInZip.add(node.getRelativePath())
            }
//            when (node) {
//                is FileTreeNode.Directory -> {
//
//                }
//
//                is FileTreeNode.File -> {
//                    filesToPackInZip.add(node.getRelativePath())
//                }
//            }
            filesRepo.packFilesToZip(
                workspacePath,
                filesToPackInZip,
                exportFile.getFullPath()
            )
            delay(1000L)

//            val bytes = filesRepo.getNodeBytes(exportFile)
//            Logger.w{"bytes of zip: ${bytes.size}"}
            withContext(Dispatchers.Main) {
                if (filesRepo.isNodeExists(exportFile)) {
                    shareFile(exportFile.getFullPath())
//                    shareBytes(bytes)
                } else {
                    alertService.sendMessage("export file is not exists")
                }
            }

        }

        override fun executeIntent(intent: Intent) {
            when (intent) {
                is Intent.Sync -> {
                    scope.launch {
                        workspaceSession.sync(syncUseCase)
                        updateSyncStatus()
                    }
                }

                is Intent.SelectWorkspace -> navigator.navigate(Route.Empty)
                is Intent.OpenContextMenu -> {
                    val buttons = mutableListOf<ContextMenuButton>()
                    when (val data = intent.target.data) {
                        is FileTreeItemPresentation.FileTreeItemPresentationData.TagGroup -> doNothing()
                        is FileTreeItemPresentation.FileTreeItemPresentationData.Directory -> {
                            buttons.add(
                                ContextMenuButton(
                                    title = CJText.Res(Res.string.create_markdown_file),
                                    onClick = {
                                        createFile(
                                            parentNode = data.fileNode,
                                            newFileName = FileName("Untitled", "md")
                                        )
                                        updateSyncStatus()
                                        hideContextMenu()
                                    }
                                ))
                            buttons.add(
                                ContextMenuButton(
                                    title = CJText.Res(Res.string.upload_file),
                                    onClick = {
                                        executeIntent(Intent.UploadResource(directory = data.fileNode))
                                        hideContextMenu()
                                    }
                                ))
                            buttons.add(
                                ContextMenuButton(
                                    title = CJText.Res(Res.string.upload_as_resource),
                                    onClick = {
                                        executeIntent(Intent.UploadResource(null))
                                        hideContextMenu()
                                    }
                                ))
                            buttons.add(
                                ContextMenuButton(
                                    title = CJText.Res(Res.string.export_as_zip),
                                    onClick = {
                                        hideContextMenu()
                                        scope.launch(io) {
                                            exportNodeAndShare(data.fileNode)
                                        }
                                    }
                                ))
                            buttons.add(
                                ContextMenuButton(
                                    title = CJText.Res(Res.string.create_canvas_file),
                                    onClick = {
                                        createFile(
                                            parentNode = data.fileNode,
                                            newFileName = FileName("Untitled", "canvas")
                                        )
                                        updateSyncStatus()
                                        hideContextMenu()
                                    }
                                ))
                            buttons.add(
                                ContextMenuButton(
                                    title = CJText.Res(Res.string.show_in_finder),
                                    onClick = {
                                        openFileInExplorer(data.fileNode.getFullPath())
                                        hideContextMenu()
                                    }
                                ))
                            if (data.isDragEnabled) {
                                buttons.add(
                                    ContextMenuButton(
                                        title = CJText.Res(Res.string.rename),
                                        onClick = {
                                            dispatch(
                                                SetRenameFileNodeData(
                                                    RenameFileNodeData(intent.target)
                                                )
                                            )
                                            hideContextMenu()
                                        }
                                    ))
                                buttons.add(
                                    ContextMenuButton(
                                        title = CJText.Res(Res.string.delete),
                                        onClick = {
                                            hideContextMenu()
                                            val workspaceEnv =
                                                workspaceSession.workspaceEnvStateFlow.value
                                            val fileNode = data.fileNode
                                            scope.launch {
                                                val fullPath = fileNode.getFullPath()
                                                val nodes = workspaceEnv.getNodes(fullPath)
                                                val result = dialogDeleteService.open(Unit)
                                                if (result) {
                                                    try {
                                                        for (item in nodes) {
                                                            workspaceEnv.deleteNode(item)
                                                        }
                                                    } catch (exc: Exception) {
                                                        println("exc: ${exc.message}")
                                                    }
                                                    updateSyncStatus()
                                                }
                                            }
                                        }
                                    ))
                            } else {

                            }
                        }

                        is FileTreeItemPresentation.FileTreeItemPresentationData.File -> {
                            buttons.add(
                                ContextMenuButton(
                                    title = CJText.Res(Res.string.show_in_finder),
                                    onClick = {
                                        openFileInExplorer(data.fileNode.getFullPath())
                                        hideContextMenu()
                                    }
                                ))
                            buttons.add(
                                ContextMenuButton(
                                    title = CJText.Res(Res.string.export_as_zip),
                                    onClick = {
                                        hideContextMenu()
                                        scope.launch(io) {
                                            exportNodeAndShare(data.fileNode)
                                        }
                                    }
                                ))
                            buttons.add(
                                ContextMenuButton(
                                    title = CJText.Res(Res.string.rename),
                                    onClick = {
                                        dispatch(
                                            SetRenameFileNodeData(
                                                RenameFileNodeData(intent.target)
                                            )
                                        )
                                        hideContextMenu()
                                    }
                                ))
                            buttons.add(
                                ContextMenuButton(
                                    title = CJText.Res(Res.string.delete),
                                    onClick = {
                                        hideContextMenu()
                                        val workspaceEnv =
                                            workspaceSession.workspaceEnvStateFlow.value
                                        val fileNode = data.fileNode

                                        scope.launch {
                                            val result = dialogDeleteService.open(Unit)
                                            if (result) {
                                                try {
                                                    workspaceEnv.deleteNode(fileNode)
                                                    val timestamp =
                                                        fileManagerService.getTimestampByFileNode(
                                                            fileNode = fileNode
                                                        )
                                                    if (timestamp != null) {
                                                        fileManagerService.deleteFile(timestamp)
                                                    }
                                                    updateSyncStatus()
                                                } catch (exc: Exception) {
                                                    println("exc: ${exc.message}")
                                                }
                                            }
                                        }
                                    }
                                ))
                        }

                        is FileTreeItemPresentation.FileTreeItemPresentationData.Collection -> {
                            buttons.add(
                                ContextMenuButton(
                                    title = CJText.Res(Res.string.rename),
                                    onClick = {
                                        dispatch(
                                            SetRenameFileNodeData(
                                                RenameFileNodeData(intent.target)
                                            )
                                        )
                                        hideContextMenu()
                                    }
                                ))
                            buttons.add(
                                ContextMenuButton(
                                    title = CJText.Res(Res.string.delete),
                                    onClick = {
                                        scope.launch {
                                            val result = dialogDeleteService.open(Unit)
                                            val workspaceEnv =
                                                workspaceSession.workspaceEnvStateFlow.value

                                            if (result) {
                                                workspaceEnv.deleteCollection(data.id)
                                                updateSyncStatus()
                                            }
                                        }
                                        hideContextMenu()
                                    }
                                ))
                        }


                        is FileTreeItemPresentation.FileTreeItemPresentationData.Tag -> {
                            buttons.add(
                                ContextMenuButton(
                                    title = CJText.Res(Res.string.change_color),
                                    onClick = {
                                        scope.launch {
                                            val selectedColor =
                                                dialogColorPickerService.open(data.tag.color)
                                            if (selectedColor != null) {
                                                workspaceSession.workspaceEnvStateFlow.value.updateTag(
                                                    UpdateTagRequest(
                                                        color = selectedColor,
                                                        modifiedTime = nowInMs(),
                                                        id = data.tag.id
                                                    )
                                                )
                                                updateSyncStatus()
                                            }
                                        }
                                        hideContextMenu()
                                    }
                                ))
                            buttons.add(
                                ContextMenuButton(
                                    title = CJText.Res(Res.string.rename),
                                    onClick = {
                                        dispatch(
                                            SetRenameFileNodeData(
                                                RenameFileNodeData(intent.target)
                                            )
                                        )
                                        hideContextMenu()
                                    }
                                ))
                            buttons.add(
                                ContextMenuButton(
                                    title = CJText.Res(Res.string.delete),
                                    onClick = {
                                        scope.launch {
                                            val result = dialogDeleteService.open(Unit)
                                            val workspaceEnv =
                                                workspaceSession.workspaceEnvStateFlow.value

                                            if (result) {
                                                workspaceEnv.deleteTag(data.tag.id)
                                                updateSyncStatus()
                                            }
                                        }
                                        hideContextMenu()
                                    }
                                ))
                        }

                        FileTreeItemPresentation.FileTreeItemPresentationData.Collections -> {}
                        FileTreeItemPresentation.FileTreeItemPresentationData.Graph -> {}
                        FileTreeItemPresentation.FileTreeItemPresentationData.Home -> {}
                        FileTreeItemPresentation.FileTreeItemPresentationData.Stats -> {}
                        FileTreeItemPresentation.FileTreeItemPresentationData.Tags -> {}
                        FileTreeItemPresentation.FileTreeItemPresentationData.Annotations -> {}
                        FileTreeItemPresentation.FileTreeItemPresentationData.Training -> {}
                    }
                    if (buttons.count() > 0) {
                        val context = ContextMenuData(
                            targetKey = intent.target.key,
                            cursorPosition = _cursorPosition ?: intent.cursorPosition,
                            menuButtons = buttons.toPersistentList()
                        )
                        dispatch(SetContextMenu(context))
                    }
                }

                is Intent.SetLockedMenuUnder -> {
                    dispatch(WorkspaceStore.Msg.SetLockedMenuCovered(intent.value))
                }

                is Intent.SetMenuUnder -> {
                    dispatch(WorkspaceStore.Msg.SetMenuCovered(intent.tab))
                }

                is Intent.SetCursorPosition -> {
                    _cursorPosition = intent.offset
                    dispatch(WorkspaceStore.Msg.SetPosition(_cursorPosition))
                }

                Intent.HideContextMenu -> {
                    scope.launch(Dispatchers.Main.immediate) {
                        hideContextMenu()
                    }
                }

                is Intent.UploadResource -> {
                    scope.launch {
                        val file = FileKit.openFilePicker(type = FileKitType.File())
                        if (file != null) {
                            val bytes: ByteArray = file.readBytes()

                            val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value

                            val resourcesDirectory =
                                if (intent.directory != null)
                                    intent.directory.getRelativePath()
                                else pathWrapper(
                                    hiddenDirectory,
                                    "resources",
                                    file.extension
                                ).pathString
                            workspaceEnv.createFileNode(
                                parentRelativePath = resourcesDirectory,
                                fileName = FileName(
                                    name = file.nameWithoutExtension,
                                    extension = file.extension
                                ),
                                isAbsoluteNew = false,
                                byteArray = bytes
                            )
                            updateSyncStatus()
                        }
                    }
                }

                is Intent.SetIsFullMenu -> {
                    dispatch(SetIsFullMenu(intent.value))
                }

                is Intent.ToggleCommandPalette -> {
                    dispatch(WorkspaceStore.Msg.SetCommandPaletteOpen(intent.show))
                }

                Intent.OpenSettings -> {
                    onSettingsOpen()
                }

                is Intent.SetIsDark -> {
                    scope.launch {
                        setIsDarkCoordinator.invoke(
                            workspaceSession = workspaceSession,
                            isDark = intent.isDark
                        )
                    }
                }

                is Intent.SelectActiveTabs -> dispatch(SetActiveTab(intent.index))
                Intent.CreateWorkspaceDatabaseFiles -> {
                    scope.launch {
                        workspaceSession.workspaceEnvStateFlow.value.createDatabaseFiles()
                        workspaceSession.workspaceEnvStateFlow.value.createDatabase()
                    }
                }

                is Intent.SetPageName -> dispatch(SetCurrentTabData(intent.value))
                is Intent.MoveFile -> {
                    scope.launch {
                        val directory = when (val data = intent.directory.data) {
                            is FileTreeItemPresentation.FileTreeItemPresentationData.Directory -> data.fileNode
                            else -> null
                        }
                        Logger.e { "moveFile to directory: ${directory}" }
                        val draggingItemPath = when (val data = intent.file.data) {
                            is FileTreeItemPresentation.FileTreeItemPresentationData.Directory -> data.fileNode
                            is FileTreeItemPresentation.FileTreeItemPresentationData.File -> data.fileNode
                            else -> null
                        }
                        val isDirectory = when (val data = intent.file.data) {
                            is FileTreeItemPresentation.FileTreeItemPresentationData.Directory -> true
                            is FileTreeItemPresentation.FileTreeItemPresentationData.File -> false
                            else -> null
                        }
                        if (draggingItemPath != null && directory != null && isDirectory != null) {
//                            val oldNode = if (isDirectory) {
//                                systemFilesManager.getFileNodeFromFullPath(
//                                    fullPath = draggingItemPath.getFullPath(),
//                                    isDirectory = isDirectory
//                                )
//                            } else {
//                                systemFilesManager.getFileNodeFromFullPath(
//                                    fullPath = draggingItemPath.getFullPath(),
//                                    isDirectory
//                                )
//                            }
                            val workspaceAbsolute =
                                workspaceSession.workspaceEnvStateFlow.value.getWorkspace().absolutePath
                            val newNode = when (draggingItemPath) {
                                is FileTreeNode.Directory -> draggingItemPath.copy(
                                    workspaceFullPath = workspaceAbsolute,
                                    parentRelativePath = directory.getRelativePath(),
                                )

                                is FileTreeNode.File -> draggingItemPath.copy(
                                    workspaceFullPath = workspaceAbsolute,
                                    parentRelativePath = directory.getRelativePath(),
                                )
                            }

                            val result = workspaceSession.workspaceEnvStateFlow.value.renameNode(
                                oldNode = draggingItemPath,
                                newNode = newNode
                            )
                            result.fold(onFailure = {
                                Logger.e("result move: ${it}")
                            }, onSuccess = {
                                updateSyncStatus()
                            })

                        }
                    }
                }

                is Intent.OnFileTreeClick -> {
                    val isClose = when (val data = intent.value.data) {
                        FileTreeItemPresentation.FileTreeItemPresentationData.Collections,
                        FileTreeItemPresentation.FileTreeItemPresentationData.Tags,
                        is FileTreeItemPresentation.FileTreeItemPresentationData.Directory -> false

                        else -> true
                    }
                    if (intent.isCloseMenu && isClose) {
                        dispatch(WorkspaceStore.Msg.SetIsFullMenu(false))
                    }
                    when (val data = intent.value.data) {
                        FileTreeItemPresentation.FileTreeItemPresentationData.Collections,
                        FileTreeItemPresentation.FileTreeItemPresentationData.Tags,
                        is FileTreeItemPresentation.FileTreeItemPresentationData.TagGroup,
                        is FileTreeItemPresentation.FileTreeItemPresentationData.Directory -> {
                            val openedDirectories = state().openedDirectories.toMutableList()
                            if (openedDirectories.contains(intent.value.key)) {
                                openedDirectories.remove(intent.value.key)
                            } else {
                                openedDirectories.add(intent.value.key)
                            }
                            dispatch(SetOpenedDirectories(openedDirectories.toPersistentSet()))
                        }

                        is FileTreeItemPresentation.FileTreeItemPresentationData.File -> {
                            scope.launch {
                                resultBlock {
                                    val result =
                                        navigateToFileUseCase.invoke(NavigateToFile.File(data.fileNode))
                                    val timestamp = bind(result)
                                    navigator.navigate(Route.File(FilePageInput(timestamp)))
                                }
                            }
                        }

                        FileTreeItemPresentation.FileTreeItemPresentationData.Graph -> {
                            navigator.navigate(MainGraph)
                        }

                        FileTreeItemPresentation.FileTreeItemPresentationData.Home -> {
                            navigator.navigate(MainHome)
                        }

                        FileTreeItemPresentation.FileTreeItemPresentationData.Stats -> {
                            navigator.navigate(Route.Stats)
                        }

                        is FileTreeItemPresentation.FileTreeItemPresentationData.Tag -> {
                            navigator.navigate(Tag(TagPageInput(id = data.tag.id)))
                        }

                        is FileTreeItemPresentation.FileTreeItemPresentationData.Collection -> {
                            navigator.navigate(Collection(CollectionPageInput(collectionId = data.id)))
                        }

                        FileTreeItemPresentation.FileTreeItemPresentationData.Annotations -> {
                            navigator.navigate(Route.Annotations)
                        }

                        FileTreeItemPresentation.FileTreeItemPresentationData.Training -> {
                            navigator.navigate(Route.Training)
                        }
                    }
                }

                is Intent.SetOpenedDirectories -> {
                    dispatch(SetOpenedDirectories(intent.value))
                }

                is Intent.CreateFile -> {
                    when (val data = intent.directory.data) {
                        is FileTreeItemPresentation.FileTreeItemPresentationData.TagGroup -> doNothing()
                        FileTreeItemPresentation.FileTreeItemPresentationData.Collections -> {
                            scope.launch {
                                val workspace = workspaceSession.workspaceEnvStateFlow.value
                                val collections =
                                    workspace.getCollectionsFlow().firstOrNull() ?: listOf()
                                val newCollectionName = findNewNameOrDefault(
                                    defaultName = "Untitled",
                                    existsNames = collections.map { d -> d.name }
                                )
                                workspace.createCollection(
                                    request = CreateCollectionRequest(
                                        name = newCollectionName,
                                        createdTime = nowInMs()
                                    )
                                )
                                updateSyncStatus()
                            }
                        }

                        is FileTreeItemPresentation.FileTreeItemPresentationData.Directory -> {
                            scope.launch {
                                val parentPath = data.fileNode.getRelativePath()
                                // Z5: offer a template; "Blank" is first so a plain note stays one tap away.
                                val labels = templateLabels()
                                val options = builtInNoteTemplates.map { tpl ->
                                    SelectOption(
                                        text = labels[tpl.id] ?: tpl.id.name,
                                        onClick = {
                                            scope.launch { createNoteFromTemplate(parentPath, tpl) }
                                        }
                                    )
                                }.toPersistentList()
                                dialogSelectOptionsService.open(
                                    DialogSelectOptionsServiceInput(options = options)
                                )
                            }
                        }

                        FileTreeItemPresentation.FileTreeItemPresentationData.Tags -> {
                            scope.launch {
                                val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                                val tags = workspaceEnv.getTagsFlow().firstOrNull() ?: listOf()
                                val newName = findNewNameOrDefault(
                                    defaultName = "Untitled",
                                    existsNames = tags.map { d -> d.name }
                                )
                                workspaceEnv.createTag(
                                    CreateTagRequest(
                                        name = newName,
                                        color = Color.Black,
                                        createdTime = nowInMs()
                                    )
                                )
                                updateSyncStatus()
                            }
                        }

                        is FileTreeItemPresentation.FileTreeItemPresentationData.File,
                        is FileTreeItemPresentation.FileTreeItemPresentationData.Collection,
                        FileTreeItemPresentation.FileTreeItemPresentationData.Graph,
                        FileTreeItemPresentation.FileTreeItemPresentationData.Home,
                        FileTreeItemPresentation.FileTreeItemPresentationData.Stats,
                        FileTreeItemPresentation.FileTreeItemPresentationData.Annotations,
                        FileTreeItemPresentation.FileTreeItemPresentationData.Training,
                        is FileTreeItemPresentation.FileTreeItemPresentationData.Tag -> doNothing()
                    }
                }

                is Intent.CreateDirectory -> {
                    when (val data = intent.directory.data) {
                        is FileTreeItemPresentation.FileTreeItemPresentationData.Directory -> {
                            val parentFolder = data.fileNode
//                                systemFilesManager.getFileNodeFromFullPath(
//                                fullPath = data.fileNode.getFullPath(),
//                                isDirectory = true
//                            )
                            scope.launch {
                                workspaceSession.workspaceEnvStateFlow.value.createDirectory(
                                    parentFolder = parentFolder,
                                    "Untitled",
                                    isAbsoluteNew = true
                                )
                            }
                            updateSyncStatus()
                        }

                        else -> doNothing()
                    }
                }

                is Intent.Rename -> {
                    val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                    if (intent.newName.isEmpty()) {
                        dispatch(SetRenameFileNodeData(null))
                        return
                    }
                    when (val data = intent.directory.data) {
                        is FileTreeItemPresentation.FileTreeItemPresentationData.TagGroup -> doNothing()
                        is FileTreeItemPresentation.FileTreeItemPresentationData.Collection -> {
                            scope.launch {
                                val newName = intent.newName
                                val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                                workspaceEnv.renameCollection(
                                    RenameDataCollectionRequest(
                                        id = data.id,
                                        newName = newName,
                                        modifiedTime = nowInMs()
                                    )
                                )
                            }
                        }

                        is FileTreeItemPresentation.FileTreeItemPresentationData.Directory -> {
                            scope.launch {
                                val fileNode = data.fileNode
                                val newNode = fileNode.copy(name = intent.newName)
                                val result = workspaceEnv.renameNode(
                                    fileNode,
                                    newNode
                                )
                                result.fold(onFailure = {
                                    messagerService.sendMessage(it)
                                }, onSuccess = {
                                    messagerService.sendMessage("успех")
                                })
                            }
                        }

                        is FileTreeItemPresentation.FileTreeItemPresentationData.File -> {
                            scope.launch {
//                                val fileNode = systemFilesManager.getFileNodeFromFullPath(
//                                    workspacePath = workspaceSession.workspaceEnvStateFlow.value.getWorkspace().absolutePath,
//                                    fullPath = data.fileNode.getFullPath(),
//                                    isDirectory = false
//                                )
                                val fileNode = data.fileNode
                                val newNode = fileNode.copy(
                                    name = fileNode.name.copy(name = intent.newName)
                                )
                                workspaceEnv.renameNode(
                                    fileNode,
                                    newNode
                                )
                            }
                        }

                        is FileTreeItemPresentation.FileTreeItemPresentationData.Tag -> {
                            workspaceEnv.renameTag(
                                request = RenameTagRequest(
                                    id = data.tag.id,
                                    newName = intent.newName,
                                    modifiedTime = nowInMs()
                                )
                            )
                        }

                        FileTreeItemPresentation.FileTreeItemPresentationData.Collections,
                        FileTreeItemPresentation.FileTreeItemPresentationData.Graph,
                        FileTreeItemPresentation.FileTreeItemPresentationData.Home,
                        FileTreeItemPresentation.FileTreeItemPresentationData.Stats,
                        FileTreeItemPresentation.FileTreeItemPresentationData.Annotations,
                        FileTreeItemPresentation.FileTreeItemPresentationData.Training,
                        FileTreeItemPresentation.FileTreeItemPresentationData.Tags -> doNothing()
                    }
                    dispatch(SetRenameFileNodeData(null))
                    updateSyncStatus()
                }

                is Intent.SetSettings -> {
                    scope.launch {
                        workspaceSession.setSettings(intent.data)
                    }
                }

                is Intent.ClearingTabs -> {
                    val sizes =
                        state().tabSizes.filter { d -> intent.data.contains(d.key) }.toMutableMap()
                    for (newTab in intent.data) {
                        if (!sizes.contains(newTab)) {
                            sizes[newTab] = 1f
                        }
                    }
                    dispatch(WorkspaceStore.Msg.SetTabSizes(sizes.toImmutableMap()))
                }

                is Intent.RevealFile -> {
                    scope.launch {
                        when (val pageType = intent.data) {
                            PageNameData.PageType.Home -> publish(ScrollToIndex(0))

                            PageNameData.PageType.Graph -> publish(ScrollToIndex(1))

                            PageNameData.PageType.Stats -> publish(ScrollToIndex(2))

                            PageNameData.PageType.Training -> publish(ScrollToIndex(3))

                            PageNameData.PageType.Annotations -> publish(ScrollToIndex(4))

                            is PageNameData.PageType.FileNode -> {
                                send("file: ${pageType.fileTreeNode.getFullPath()}")
                            }

                            is PageNameData.PageType.Collection -> {
                                send("collection: ${pageType.id}")
                            }

                            is PageNameData.PageType.Tag -> {
                                send("tag: ${pageType.id}")
                            }

                            is PageNameData.PageType.CollectionRow -> {}

                            PageNameData.PageType.Tags -> {
                                send("tags_tab")
                            }
                        }
                    }
                }

                is Intent.OnOffsetTabChangeOffset -> {
                    scope.launch(Dispatchers.Main.immediate) {
                        val state = state()
                        val lockedMenuCovered = state.lockedMenuCovered
                        if (lockedMenuCovered != null) {
                            if (lockedMenuCovered.menu == MenuCoveredId) {
                                val newSize = state.menuWidth + (intent.data)
                                dispatch(WorkspaceStore.Msg.SetMenuWidth(newSize))
                            } else {
                                val draggedTabIndex = lockedMenuCovered.menu
                                val filledSizes = mutableMapOf<Int, Float>()
                                for (item in intent.allTabIndexes) {
                                    val value = state.tabSizes[item]
                                    filledSizes[item] = value ?: 1f
                                }
                                val newSizes = recalculateTabWeights(
                                    screenWidth = intent.screenWidth,
                                    draggedTabIndex = draggedTabIndex,
                                    dragMovementInWidth = intent.data,
                                    minWidthOfTab = 100f,
                                    tabWeights = filledSizes,
                                    grabPositionRatio = 1f
                                )
                                dispatch(SetTabSizes(newSizes.toImmutableMap()))
                            }
                        }
                    }
                }
            }
        }
    }

    private object ReducerImpl : Reducer<State, WorkspaceStore.Msg> {
        override fun State.reduce(msg: WorkspaceStore.Msg): State {
            return when (msg) {
                is SetRenameFileNodeData -> copy(renameFileNodeData = msg.value)
                is SetActiveTab -> copy(activeTabsIndex = msg.value)
                is SetContextMenu -> copy(contextMenuData = msg.value)
                is SetActiveWorkspace -> copy(activeWorkspace = msg.value)
                is SetDatabaseStatus -> copy(databaseStatus = msg.value)
                is SetFileNodesTree -> copy(files = msg.value)
                is SetCurrentTabData -> copy(activeTabPageData = msg.value)
                is SetOpenedDirectories -> copy(openedDirectories = msg.value)
                is SetIsFullMenu -> copy(isMenuOpened = msg.value)
                is SetCommandPaletteOpen -> copy(isCommandPaletteOpen = msg.value)
                is SetTabSizes -> copy(tabSizes = msg.value)
                is SetMenuCovered -> copy(menuCovered = msg.value)
                is SetLockedMenuCovered -> copy(lockedMenuCovered = msg.value)
                is SetMenuWidth -> copy(menuWidth = msg.value)
                is SetPosition -> copy(cursorPosition = msg.value)
                is SetWorkspaceFont -> copy(workspaceFont = msg.value)
                is SetWorkspaceSettings -> copy(settings = msg.value)
                is SetIndexFiles -> copy(indexes = msg.value)
                is SetSyncStatus -> copy(syncStatus = msg.value)
            }
        }
    }
}

/**
 * Builds the nested tag pane (Z6): a tag named `a/b/c` becomes group nodes `a` → `b` containing a
 * leaf tag `c`. A tag that is itself a prefix (e.g. `a`) keeps its `Tag` data but also holds children.
 */
private fun buildNestedTagItems(tags: List<TagDTO>): List<FileTreeItemPresentation> {
    class Node {
        val children = LinkedHashMap<String, Node>()
        var tag: TagDTO? = null
        var prefix: String = ""
    }

    val root = Node()
    for (tag in tags) {
        val segments = tag.name.split('/').map { it.trim() }.filter { it.isNotEmpty() }
        if (segments.isEmpty()) continue
        var cur = root
        val parts = ArrayList<String>(segments.size)
        for ((i, seg) in segments.withIndex()) {
            parts.add(seg)
            cur = cur.children.getOrPut(seg) { Node().also { it.prefix = parts.joinToString("/") } }
            if (i == segments.lastIndex) cur.tag = tag
        }
    }

    fun toItem(seg: String, node: Node): FileTreeItemPresentation {
        val childItems = node.children.entries.map { (s, n) -> toItem(s, n) }.toPersistentList()
        val tag = node.tag
        return when {
            tag != null -> FileTreeItemPresentation(
                key = "tag: ${tag.id}",
                name = CJText.Raw(seg),
                data = FileTreeItemPresentation.FileTreeItemPresentationData.Tag(tag),
                backColor = tag.color,
                children = childItems.takeIf { it.isNotEmpty() },
            )

            else -> FileTreeItemPresentation(
                key = "taggroup: ${node.prefix}",
                name = CJText.Raw(seg),
                data = FileTreeItemPresentation.FileTreeItemPresentationData.TagGroup(seg),
                children = childItems,
            )
        }
    }

    return root.children.entries.map { (s, n) -> toItem(s, n) }
}