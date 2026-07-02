package com.moly3.cedarjam.pages.page_collection_row.store

import co.touchlab.kermit.Logger
import com.arkivanov.essenty.lifecycle.Lifecycle
import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.moly3.cedarjam.navigation.BaseExecutor
import com.moly3.cedarjam.navigation.Navigator
import com.moly3.cedarjam.navigation.Route
import com.moly3.cedarjam.core.domain.model.navigation.input.CollectionPageInput
import com.moly3.cedarjam.core.domain.model.navigation.input.CollectionRowPageInput
import com.moly3.cedarjam.core.domain.model.navigation.input.TagPageInput
import com.moly3.cedarjam.pages.page_collection_row.Intent
import com.moly3.cedarjam.pages.page_collection_row.State
import com.moly3.cedarjam.core.ui.func.getPdfResult
import com.moly3.cedarjam.core.domain.func.hiddenDirectory
import com.moly3.cedarjam.core.domain.func.nowInMs
import com.moly3.cedarjam.core.domain.func.pathWrapper
import com.moly3.cedarjam.core.domain.model.FileName
import com.moly3.cedarjam.core.domain.model.FileTreeNode
import com.moly3.cedarjam.core.domain.model.NavigateToFile
import com.moly3.cedarjam.core.domain.io
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.FileTreeNode.Companion.getAllFilesByExtension
import com.moly3.cedarjam.core.domain.model.navigation.input.FilePageInput
import com.moly3.cedarjam.core.domain.repository.getCollectionRows
import com.moly3.cedarjam.core.domain.repository.getTags
import com.moly3.cedarjam.core.domain.service.LinkResolver
import com.moly3.cedarjam.core.domain.service.ResolvedLink
import kotlinx.coroutines.withContext
import com.moly3.cedarjam.core.ui.model.PageNameData
import com.moly3.cedarjam.core.ui.model.FileTreeItemPresentation
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.domain.model.request.EditRowCollection
import com.moly3.cedarjam.core.domain.model.request.mapToUpdateRequest
import com.moly3.cedarjam.core.domain.service.FileManagerService
import com.moly3.cedarjam.core.domain.service.WorkspaceSession
import com.moly3.cedarjam.core.domain.usecase.INavigateToFileUseCase
import com.moly3.cedarjam.core.ui.model.CJText
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.FileKitType.*
import io.github.vinceglb.filekit.dialogs.openFilePicker
import io.github.vinceglb.filekit.extension
import io.github.vinceglb.filekit.nameWithoutExtension
import io.github.vinceglb.filekit.readBytes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.collections.immutable.toPersistentList
import com.moly3.cedarjam.core.domain.usecase.NavigateToFileUseCaseFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

internal class CollectionRowStoreFactory(
    private val workspaceSession: WorkspaceSession,
    private val storeFactory: StoreFactory,
    private val lifecycle: Lifecycle,
    private val pageInput: CollectionRowPageInput,
    private val openWorkspaceSettings: (Boolean) -> Unit,
    private val navigator: Navigator,
    private val navigateToFileUseCaseFactory: NavigateToFileUseCaseFactory,
) {
    private val fileManagerService: FileManagerService by lazy {
        workspaceSession.fileManagerService
    }
    private val coroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val navigateToFileUseCase: INavigateToFileUseCase get() =
        navigateToFileUseCaseFactory(fileManagerService)
    private val linkResolver = LinkResolver()

    /** Resolves a wiki target to a destination and navigates (files open + switch). */
    private suspend fun navigateResolved(resolved: ResolvedLink, rows: List<CollectionRowDTO>) {
        when (resolved) {
            is ResolvedLink.File -> {
                val timestamp = fileManagerService.openFile(resolved.relativePath, isReadOnly = false)
                navigator.navigate(Route.File(FilePageInput(timestamp)))
            }

            is ResolvedLink.Row -> {
                val row = rows.firstOrNull { it.id == resolved.rowId } ?: return
                navigator.navigate(
                    Route.CollRow(CollectionRowPageInput(collectionId = row.collectionId, rowId = row.id))
                )
            }

            is ResolvedLink.Tag ->
                navigator.navigate(Route.Tag(TagPageInput(id = resolved.tagId)))

            is ResolvedLink.Ambiguous ->
                resolved.candidates.firstOrNull()?.let { navigateResolved(it, rows) }

            is ResolvedLink.Unresolved ->
                Logger.w { "Unresolved wiki link: [[${resolved.target}]]" }
        }
    }

    fun create(): CollectionRowStore = object : CollectionRowStore,
        Store<Intent, State, Unit> by storeFactory.create(
            name = CollectionRowStore::class.simpleName,
            initialState = State(),
            bootstrapper = SimpleBootstrapper(Unit),
            executorFactory = ::ExecutorImpl,
            reducer = ReducerImpl
        ) {
        override val nameStateFlow: StateFlow<PageNameData?>
            get() = workspaceSession.collectionRowsFlow.map {
                val row = it.firstOrNull { b -> b.id == pageInput.rowId }
                if (row == null) {
                    null
                } else {
                    PageNameData(
                        name = CJText.Raw(row.name),
                        pageType = PageNameData.PageType.CollectionRow(id = row.id),
                        modifiedTime = row.modifiedTime
                    )
                }
            }.stateIn(
                scope = coroutineScope,
                started = SharingStarted.Lazily,
                initialValue = null
            )
    }

    private inner class ExecutorImpl :
        BaseExecutor<Intent, Unit, State, CollectionRowStore.Msg, Unit>(lifecycle) {

        @OptIn(ExperimentalCoroutinesApi::class)
        override fun onStart(scopeFromStartToStop: CoroutineScope) {
            super.onStart(scopeFromStartToStop)

            scopeFromStartToStop.launch {
                workspaceSession.workspaceEnvStateFlow
                    .flatMapLatest {
                        it.getCollectionRowFlow(rowId = pageInput.rowId)
                    }.collectLatest {
                        dispatch(CollectionRowStore.Msg.SetCollectionRow(it))
                    }
            }
            scopeFromStartToStop.launch {
                workspaceSession.workspaceEnvStateFlow
                    .flatMapLatest {
                        it.getCollectionFlow(collectionId = pageInput.collectionId)
                    }.collectLatest {
                        dispatch(CollectionRowStore.Msg.SetCollection(it))
                    }
            }
            scopeFromStartToStop.launch {
                workspaceSession.workspaceEnvStateFlow.collectLatest {
                    val w = it.getWorkspace()
                    dispatch(CollectionRowStore.Msg.SetWorkspace(w))
                }
            }
            scopeFromStartToStop.launch {
                kotlinx.coroutines.flow.combine(
                    workspaceSession.tagsFlow,
                    workspaceSession.tagCollectionRowsFlow
                ) { tags, tagRows ->
                    tags.filter { tag ->
                        tagRows.any { it.rowId == pageInput.rowId && it.tagId == tag.id }
                    }
                }.collectLatest {
                    dispatch(CollectionRowStore.Msg.SetRowTags(it))
                }
            }
        }

        override fun executeIntent(intent: Intent) {
            when (intent) {
                is Intent.SetWebLink -> {
                    val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                    val row = state().collectionRow ?: return

                    val copiedRow = row.copy(
                        webLink = intent.value,
                        modifiedTime = nowInMs()
                    )
                    workspaceEnv.updateCollectionRow(
                        copiedRow.mapToUpdateRequest()
                    )
                }

                Intent.ImportPdf -> {
                    scope.launch {
                        val file =
                            FileKit.openFilePicker(type = File(extension = "pdf"))
                        val row = state().collectionRow

                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        if (file != null && row != null) {
                            val workspace = workspaceEnv.getWorkspace()
                            val relativePathFile = pathWrapper(
                                hiddenDirectory,
                                "resources",
                                file.extension,
                                "${file.nameWithoutExtension}.${file.extension}"
                            )
                            val relativePath = pathWrapper(
                                hiddenDirectory,
                                "resources",
                                file.extension
                            )
                            val newFile = FileTreeNode.File(
                                name = FileName(
                                    name = file.nameWithoutExtension,
                                    extension = file.extension
                                ),
                                workspaceFullPath = workspace.fullpath,
                                parentRelativePath = relativePath.pathString
                            )
                            workspaceEnv.copyFile(
                                newFile = newFile,
                                byteArray = file.readBytes()
                            )
                            delay(1500L)
                            val relativePath2 = relativePathFile.toString()

                            Logger.e { "row book: ${newFile.getFullPath()} " }
                            val pdfResult = try {
                                getPdfResult(newFile.getFullPath())
                            } catch (exc: Exception) {
                                null
                            }
                            var copiedRow = row.copy(
                                fileRelativePath = relativePath2,
//                                    progressMax = pdfResult.numberOfPages.toDouble(),
                                modifiedTime = nowInMs()
                            )
                            if (pdfResult != null) {
                                Logger.w { "row book: success: ${pdfResult.numberOfPages}" }
                                copiedRow =
                                    copiedRow.copy(progressMax = pdfResult.numberOfPages.toDouble())
                            }
                            workspaceEnv.updateCollectionRow(
                                copiedRow.mapToUpdateRequest()
                            )
                        }
                    }
                }

                Intent.ImportImage -> {
                    scope.launch {
                        val file = FileKit.openFilePicker(type = Image)
                        val row = state().collectionRow

                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        if (file != null && row != null) {
                            val workspace = workspaceEnv.getWorkspace()
                            val relativePathFile = pathWrapper(
                                hiddenDirectory,
                                "resources",
                                file.extension,
                                "${file.nameWithoutExtension}.${file.extension}"
                            )
                            val relativePath = pathWrapper(
                                hiddenDirectory,
                                "resources",
                                file.extension
                            )
                            val newFile = FileTreeNode.File(
                                name = FileName(
                                    name = file.nameWithoutExtension,
                                    extension = file.extension
                                ),
                                workspaceFullPath = workspace.absolutePath,
                                parentRelativePath = relativePath.toString()
                            )
                            workspaceEnv.createDirectory(
                                parentFolder = null,
                                name = file.extension,
                                isAbsoluteNew = false
                            )
                            workspaceEnv.copyFile(
                                newFile = newFile,
                                byteArray = file.readBytes()
                            )
                            val copiedRow = row.copy(
                                imgRelativePath = relativePathFile.toString(),
                                modifiedTime = nowInMs()
                            )
                            workspaceEnv.updateCollectionRow(
                                copiedRow.mapToUpdateRequest()
                            )
                        }
                    }
                }

                is Intent.ImportDroppedFiles -> {
                    scope.launch {
                        val row = state().collectionRow ?: return@launch
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        val workspace = workspaceEnv.getWorkspace()
                        val imageExts = setOf("png", "jpg", "jpeg", "webp", "gif", "bmp", "svg")

                        var copiedRow = row
                        var pdfNode: FileTreeNode.File? = null
                        intent.files.forEach { dropped ->
                            val ext = dropped.extension.lowercase()
                            if (ext.isEmpty()) return@forEach
                            val relativePathFile = pathWrapper(
                                hiddenDirectory, "resources", ext, "${dropped.name}.$ext"
                            )
                            val relativePath = pathWrapper(hiddenDirectory, "resources", ext)
                            val newFile = FileTreeNode.File(
                                name = FileName(name = dropped.name, extension = ext),
                                workspaceFullPath = workspace.absolutePath,
                                parentRelativePath = relativePath.toString()
                            )
                            // Mirror the picker imports: copy the bytes into <hidden>/resources/<ext>/.
                            workspaceEnv.createDirectory(
                                parentFolder = null,
                                name = ext,
                                isAbsoluteNew = false
                            )
                            workspaceEnv.copyFile(newFile = newFile, byteArray = dropped.bytes)
                            copiedRow = if (ext in imageExts) {
                                copiedRow.copy(imgRelativePath = relativePathFile.toString())
                            } else {
                                if (ext == "pdf") pdfNode = newFile
                                copiedRow.copy(fileRelativePath = relativePathFile.toString())
                            }
                        }
                        copiedRow = copiedRow.copy(modifiedTime = nowInMs())

                        // Best-effort: record the PDF page count once the file has landed.
                        pdfNode?.let { node ->
                            delay(1500L)
                            val pdfResult = try {
                                getPdfResult(node.getFullPath())
                            } catch (exc: Exception) {
                                null
                            }
                            if (pdfResult != null) {
                                copiedRow = copiedRow.copy(progressMax = pdfResult.numberOfPages.toDouble())
                            }
                        }

                        workspaceEnv.updateCollectionRow(copiedRow.mapToUpdateRequest())
                    }
                }

                is Intent.SetDocumentToRow -> {
                    scope.launch {
                        val row = state().collectionRow ?: return@launch
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value

                        when (val data = intent.fileTreeNode.data) {
                            is FileTreeItemPresentation.FileTreeItemPresentationData.File -> {
                                val ext = data.fileNode.name.extension?.lowercase() ?: ""
                                val isImage = ext in setOf("png", "jpg", "jpeg", "webp", "gif", "bmp", "svg")
                                var copiedRow = if (isImage) {
                                    row.copy(
                                        imgRelativePath = data.fileNode.getRelativePath(),
                                        modifiedTime = nowInMs()
                                    )
                                } else {
                                    row.copy(
                                        fileRelativePath = data.fileNode.getRelativePath(),
                                        modifiedTime = nowInMs()
                                    )
                                }
                                if (ext == "pdf") {
                                    try {
                                        val pdfResult = getPdfResult(data.fileNode.getFullPath())
                                        copiedRow =
                                            copiedRow.copy(progressMax = pdfResult.numberOfPages.toDouble())
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    }
                                }

                                workspaceEnv.updateCollectionRow(
                                    copiedRow.mapToUpdateRequest()
                                )
                            }

                            else -> {}
                        }
                    }
                }

                is Intent.OpenWorkspaceSettings -> {
                    openWorkspaceSettings(true)
                }

                is Intent.Rename -> {
                    scope.launch {
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        workspaceEnv.renameCollectionRow(
                            request = EditRowCollection(
                                rowId = pageInput.rowId,
                                editRowFields = intent.request,
                                modifiedTime = nowInMs(),
                            )
                        )
                    }
                }

                is Intent.OpenCollection -> {
                    navigator.navigate(
                        Route.Collection(CollectionPageInput(pageInput.collectionId))
                    )
                }

                is Intent.OpenNodeData -> {
                    scope.launch {
                        val data = intent.data
                        if (data is FileTreeNode) {
                            navigateToFileUseCase.invoke(NavigateToFile.File(data))
                        } else if (data is TagDTO) {
                            navigator.navigate(
                                Route.Tag(TagPageInput(id = data.id))
                            )
                        }

                    }
                }

                is Intent.OpenWikiLink -> {
                    val source = state().collectionRow?.fileRelativePath
                    scope.launch(io) {
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        val filePaths = workspaceEnv.getNodes(null)
                            .getAllFilesByExtension(null)
                            .map { it.getRelativePath() }
                        val rows = workspaceEnv.getCollectionRows(null)
                        val tags = workspaceEnv.getTags()
                        val aliases = workspaceSession.graphEco.fileAliasesFlow.first()
                        val resolved = linkResolver.resolve(
                            target = intent.target,
                            workspace = LinkResolver.Workspace(filePaths, rows, tags, aliases),
                            sourceRelativePath = source,
                        )
                        withContext(Dispatchers.Main) { navigateResolved(resolved, rows) }
                    }
                }

                is Intent.Update -> {
                    scope.launch {
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        var updatedRow = intent.collRow.copy(modifiedTime = nowInMs())

                        val newPath = updatedRow.fileRelativePath
                        val oldPath = state().collectionRow?.fileRelativePath

                        if (newPath != null && newPath.lowercase().endsWith(".pdf") && newPath != oldPath) {
                            try {
                                val workspace = workspaceEnv.getWorkspace()
                                val fullPath = workspace.fullpath + "/" + newPath
                                val pdfResult = getPdfResult(fullPath)
                                updatedRow = updatedRow.copy(
                                    progressMax = pdfResult.numberOfPages.toDouble(),
                                    currentProgress = updatedRow.currentProgress ?: 0.0
                                )
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }

                        workspaceEnv.updateCollectionRow(
                            request = updatedRow.mapToUpdateRequest()
                        )
                    }
                }
            }
        }
    }

    private object ReducerImpl : Reducer<State, CollectionRowStore.Msg> {
        override fun State.reduce(msg: CollectionRowStore.Msg): State {
            return when (msg) {
                is CollectionRowStore.Msg.SetCollectionRow -> copy(collectionRow = msg.value)
                is CollectionRowStore.Msg.SetCollection -> copy(collection = msg.value)
                is CollectionRowStore.Msg.SetWorkspace -> copy(workspace = msg.value)
                is CollectionRowStore.Msg.SetRowTags -> copy(rowTags = msg.value.toPersistentList())
            }
        }
    }
}