package com.moly3.cedarjam.pages.page_file.store

import co.touchlab.kermit.Logger
import com.arkivanov.essenty.lifecycle.Lifecycle
import com.arkivanov.essenty.statekeeper.StateKeeper
import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.moly3.cedarjam.core.domain.dialog.DialogImageCompressService
import com.moly3.cedarjam.core.domain.dialog.DialogSelectOptionsService
import com.moly3.cedarjam.core.domain.dialog.DialogSelectTagService
import com.moly3.cedarjam.core.domain.dialog.model.DialogSelectOptionsServiceInput
import com.moly3.cedarjam.core.domain.dialog.model.SelectOption
import com.moly3.cedarjam.core.domain.model.request.CreateCollectionRowRequest
import com.moly3.cedarjam.core.domain.func.hiddenDirectory
import com.moly3.cedarjam.core.domain.func.normalizeText
import com.moly3.cedarjam.core.domain.func.pathWrapper
import com.moly3.cedarjam.core.domain.func.shareScope
import com.moly3.cedarjam.core.domain.io
import com.moly3.cedarjam.core.domain.model.FileName
import com.moly3.cedarjam.core.domain.model.FileTreeNode
import com.moly3.cedarjam.core.domain.model.FileTreeNode.Companion.getAllFilesByExtension
import com.moly3.cedarjam.core.domain.model.FileType
import com.moly3.cedarjam.core.domain.model.ResultWrapper
import com.moly3.cedarjam.core.ui.model.PageNameData
import com.moly3.cedarjam.core.domain.model.navigation.input.CollectionRowPageInput
import com.moly3.cedarjam.core.domain.model.navigation.input.FilePageInput
import com.moly3.cedarjam.core.domain.model.navigation.input.TagPageInput
import androidx.compose.ui.graphics.Color
import com.moly3.cedarjam.core.domain.model.request.CreateTagLinkRequest
import com.moly3.cedarjam.core.domain.model.request.CreateTagRequest
import com.moly3.cedarjam.core.domain.model.TagLinkDtoData
import com.moly3.cedarjam.core.domain.model.request.UpdateRowsByPdf
import com.moly3.cedarjam.core.domain.model.toGetFileType
import com.moly3.cedarjam.core.domain.model.toFileType
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.FileTypeExt
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.ui.uikit.markdown_editor.v2.WikiLinkSuggestion
import com.moly3.cedarjam.core.domain.repository.IFilesRepository
import com.moly3.cedarjam.core.domain.repository.getCollectionRows
import com.moly3.cedarjam.core.domain.repository.getTags
import com.moly3.cedarjam.core.domain.features.mdprops.WikiLinkSyntax
import com.moly3.cedarjam.core.domain.model.settings.WikiLinkMode
import com.moly3.cedarjam.core.domain.service.BacklinkRef
import com.moly3.cedarjam.core.domain.service.LinkResolver
import com.moly3.cedarjam.core.domain.service.ReviewScheduler
import com.moly3.cedarjam.core.domain.service.UnlinkedMentionComputer
import com.moly3.cedarjam.core.domain.service.toCardState
import com.moly3.cedarjam.core.domain.model.NoteReviewDTO
import com.moly3.cedarjam.core.domain.model.getValueOrNull
import com.moly3.cedarjam.core.domain.func.nowInMs
import com.moly3.cedarjam.core.domain.service.ResolvedLink
import com.moly3.cedarjam.core.domain.service.FileManagerService
import com.moly3.cedarjam.core.domain.service.IImageTransform
import com.moly3.cedarjam.core.domain.service.WorkspaceSession
import com.moly3.cedarjam.core.ui.model.CJText
import com.moly3.cedarjam.navigation.BaseExecutor
import com.moly3.cedarjam.navigation.Navigator
import com.moly3.cedarjam.navigation.Route
import com.moly3.cedarjam.navigation.consumeOrDefault
import com.moly3.cedarjam.pages.page_file.Intent
import com.moly3.cedarjam.pages.page_file.State
import com.moly3.cedarjam.pages.page_file.State.Companion.fromSaveable
import com.moly3.cedarjam.pages.page_file.State.Companion.toSaveable
import com.moly3.cedarjam.pages.page_file.store.FileStore.Msg.*
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

internal class FileStoreFactory(
    private val storeFactory: StoreFactory,
    private val lifecycle: Lifecycle,
    private val data: FilePageInput,
    private val openMenu: (Boolean) -> Unit,
    private val workspaceSession: WorkspaceSession,
    private val showCanvasDialog: (FileTreeNode.File) -> Unit,
    private val navigator: Navigator,
    private val imageTransform: IImageTransform,
    private val filesRepository: IFilesRepository,
    private val dialogImageCompressService: DialogImageCompressService,
    private val dialogSelectOptionsService: DialogSelectOptionsService,
    private val dialogSelectTagService: DialogSelectTagService,
) {

    private val fileManagerService: FileManagerService by lazy {
        workspaceSession.fileManagerService
    }
    private val linkResolver = LinkResolver()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val foundNodeFlow = combine(
        workspaceSession.filesFlow,
        fileManagerService.fileNodeState
    ) { files, timestamp ->
        val keyVal = timestamp.states[data.timestamp]
        val nodes = files.getOrDefault(listOf()).getAllFilesByExtension(null)
        val found = nodes.firstOrNull { d -> d.getRelativePath() == keyVal?.fileNodeRelativePath }
        found
    }.distinctUntilChangedBy { file -> file?.getRelativePath() }.shareScope(scope = scope)

    fun create(stateKeeper: StateKeeper): FileStore = object : FileStore,
        Store<Intent, State, Unit> by storeFactory.create(
            name = FileStore::class.simpleName,
            initialState = stateKeeper.consumeOrDefault(
                "FileStore",
                State.SaveableState.serializer(),
                default = State.SaveableState()
            ).fromSaveable(),
            bootstrapper = SimpleBootstrapper(Unit),
            executorFactory = ::ExecutorImpl,
            reducer = ReducerImpl
        ) {

        override val nameStateFlow: Flow<PageNameData?> = foundNodeFlow.map {
            val file = it
            if (file != null) {
                println("nameStateFlow mapping file name: ${file.name.name}")
                PageNameData(
                    name = CJText.Raw(file.name.name),
                    pageType = PageNameData.PageType.FileNode(
                        timestamp = data.timestamp,
                        fileTreeNode = file
                    ),
                    modifiedTime = file.modifiedTime
                )
            } else {
                null
            }
        }.shareScope(scope = scope)
    }.also {
        stateKeeper.register(key = "FileStore", strategy = State.SaveableState.serializer()) {
            it.state.toSaveable()
        }
    }

    private inner class ExecutorImpl :
        BaseExecutor<Intent, Unit, State, FileStore.Msg, Unit>(lifecycle) {

        override fun onStart(scopeFromStartToStop: CoroutineScope) {
            super.onStart(scopeFromStartToStop)

            val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
            scopeFromStartToStop.launch {
                combine(
                    foundNodeFlow,
                    workspaceEnv.getAnnotationsFlow()
                ) { node, annotations ->
                    if (node != null) {
                        val nodePath = node.getRelativePath()
                        annotations
                            .filter { d ->
                                d.dataPath.normalizeText() == nodePath.normalizeText()
                            }
                            .toPersistentList()
                    } else {
                        persistentListOf()
                    }
                }.collectLatest {
                    dispatch(FileStore.Msg.SetAnnotations(it))
                }
            }
            scopeFromStartToStop.launch {
                fileManagerService.closeDeletedFile.collectLatest {
                    if (data.timestamp == it) {
                        navigator.navigate(Route.MainHome)
                    }
                }
            }
            scopeFromStartToStop.launch {
                workspaceEnv.getTagFilesFlow().collectLatest {
                    dispatch(FileStore.Msg.SetTagLinks(it.toPersistentList()))
                }
            }
            scopeFromStartToStop.launch {
                workspaceEnv.getTagsFlow().collectLatest {
                    dispatch(FileStore.Msg.SetTags(it.toPersistentList()))
                }
            }
            scopeFromStartToStop.launch {
                combine(
                    workspaceSession.filesFlow,
                    workspaceEnv.getCollectionRowsFlow(null),
                    workspaceEnv.getTagsFlow(),
                    workspaceEnv.getWorkspaceSettingsFlow(),
                    workspaceSession.graphEco.fileAliasesFlow,
                ) { filesState, rows, tags, settings, aliases ->
                    buildWikiSuggestions(
                        files = filesState.getOrDefault(listOf()).getAllFilesByExtension(null),
                        rows = rows,
                        tags = tags,
                        mode = settings.wikiLinkMode,
                        fileAliases = aliases,
                    )
                }.collectLatest {
                    dispatch(FileStore.Msg.SetWikiSuggestions(it))
                }
            }
            scopeFromStartToStop.launch {
                foundNodeFlow.collectLatest { node ->
                    if (node == null) {
                        dispatch(FileStore.Msg.SetBacklinks(persistentListOf()))
                    } else {
                        workspaceSession.graphEco
                            .fileBacklinksFlow(node.getRelativePath())
                            .collectLatest { refs ->
                                dispatch(FileStore.Msg.SetBacklinks(refs.toPersistentList()))
                            }
                    }
                }
            }
            scopeFromStartToStop.launch {
                foundNodeFlow.collectLatest { node ->
                    if (node == null) {
                        dispatch(FileStore.Msg.SetOutgoingLinks(persistentListOf()))
                    } else {
                        workspaceSession.graphEco
                            .fileOutgoingLinksFlow(node.getRelativePath())
                            .collectLatest { links ->
                                dispatch(FileStore.Msg.SetOutgoingLinks(links.toPersistentList()))
                            }
                    }
                }
            }
            scopeFromStartToStop.launch {
                foundNodeFlow.collectLatest { node ->
                    if (node == null) {
                        dispatch(FileStore.Msg.SetUnlinkedMentions(persistentListOf()))
                    } else {
                        workspaceSession.graphEco
                            .fileUnlinkedMentionsFlow(node.getRelativePath())
                            .collectLatest { mentions ->
                                dispatch(FileStore.Msg.SetUnlinkedMentions(mentions.toPersistentList()))
                            }
                    }
                }
            }
            scopeFromStartToStop.launch {
                foundNodeFlow.collectLatest { node ->
                    if (node == null) {
                        dispatch(FileStore.Msg.SetNoteReview(null))
                    } else {
                        workspaceSession.workspaceEnvStateFlow.value
                            .getNoteReviewFlow(node.getRelativePath())
                            .collectLatest { review ->
                                dispatch(FileStore.Msg.SetNoteReview(review))
                            }
                    }
                }
            }
            scopeFromStartToStop.launch {
                foundNodeFlow.collectLatest { node ->
                    if (node == null) {
                        dispatch(FileStore.Msg.SetHeadings(persistentListOf()))
                    } else {
                        workspaceSession.graphEco
                            .fileHeadingsFlow(node.getRelativePath())
                            .collectLatest { headings ->
                                dispatch(FileStore.Msg.SetHeadings(headings.toPersistentList()))
                            }
                    }
                }
            }
            scopeFromStartToStop.launch {
                foundNodeFlow.collectLatest { node ->
                    if (node == null) {
                        dispatch(FileStore.Msg.SetEmbeds(emptyMap()))
                    } else {
                        workspaceSession.graphEco
                            .fileEmbedsFlow(node.getRelativePath())
                            .collectLatest { embeds ->
                                dispatch(FileStore.Msg.SetEmbeds(embeds))
                            }
                    }
                }
            }
            scopeFromStartToStop.launch {
                foundNodeFlow.collectLatest { node ->
                    if (node == null) {
                        dispatch(FileStore.Msg.SetQueries(emptyMap()))
                    } else {
                        workspaceSession.graphEco
                            .fileQueriesFlow(node.getRelativePath())
                            .collectLatest { queries ->
                                dispatch(FileStore.Msg.SetQueries(queries))
                            }
                    }
                }
            }
            scopeFromStartToStop.launch {
                foundNodeFlow.collectLatest { node ->
                    if (node == null) {
                        dispatch(FileStore.Msg.SetCoverage(null))
                    } else {
                        workspaceSession.graphEco
                            .fileCoverageFlow(node.getRelativePath())
                            .collectLatest { coverage ->
                                dispatch(FileStore.Msg.SetCoverage(coverage))
                            }
                    }
                }
            }
            scopeFromStartToStop.launch {
                foundNodeFlow.collectLatest { fileNode ->
                    if (fileNode != null) {
                        val rl = fileNode.getRelativePath()
                        dispatch(FileStore.Msg.SetFileRelativePath(rl))

                        val fileType = fileNode.toGetFileType(
                            filesRepository = filesRepository
                        )
                        val pdfInputData = data.type as? FilePageInput.FilePageType.Pdf
                        when (fileType) {
                            is FileType.Canvas -> {
                                showCanvasDialog(fileType.fileNode)
                            }

                            is FileType.PDF -> {
                                val state = state()
                                if (state.fileType == null) {
                                    dispatch(
                                        FileStore.Msg.SetFile(
                                            FileType.PDF(fileType.fileNode, pdfInputData?.page ?: 1)
                                        )
                                    )
                                }
                            }

                            is FileType.Image,
                            is FileType.MIDI,
                            is FileType.Text,
                            FileType.Unknown,
                            is FileType.Video -> {
                                dispatch(
                                    FileStore.Msg.SetFile(
                                        fileType
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        private suspend fun navigateResolved(
            resolved: ResolvedLink,
            rows: List<CollectionRowDTO>,
            sourceRelativePath: String,
        ) {
            when (resolved) {
                is ResolvedLink.File -> openFileByRelativePath(resolved.relativePath)

                is ResolvedLink.Row -> {
                    val row = rows.firstOrNull { it.id == resolved.rowId } ?: return
                    navigator.navigate(
                        Route.CollRow(
                            CollectionRowPageInput(collectionId = row.collectionId, rowId = row.id)
                        )
                    )
                }

                is ResolvedLink.Tag ->
                    navigator.navigate(Route.Tag(TagPageInput(id = resolved.tagId)))

                // Best-effort: open the first candidate. TODO disambiguation UI.
                is ResolvedLink.Ambiguous ->
                    resolved.candidates.firstOrNull()
                        ?.let { navigateResolved(it, rows, sourceRelativePath) }

                // A "red" link: create the note in the current folder, then open it.
                is ResolvedLink.Unresolved ->
                    createAndOpenNote(resolved.target, sourceRelativePath)
            }
        }

        /** Creates `<target>.md` next to the current file and opens it (E1.3). */
        private suspend fun createAndOpenNote(target: String, sourceRelativePath: String) {
            val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
            val folder = sourceRelativePath.substringBeforeLast('/', "")
            val baseName = target.substringAfterLast('/')
                .removeSuffix(".md")
                .trim()
                .ifBlank { "Untitled" }
            val result = workspaceEnv.createFileNode(
                parentRelativePath = folder,
                fileName = FileName(name = baseName, extension = "md"),
                isAbsoluteNew = true,
                byteArray = "# $baseName\n".encodeToByteArray(),
            )
            when (result) {
                is ResultWrapper.Success -> openFileByRelativePath(result.value.getRelativePath())

                is ResultWrapper.Error ->
                    Logger.w { "Failed to create note '$baseName': ${result.error}" }
            }
        }

        /** Opens a file by relative path AND navigates to it (registering alone doesn't switch). */
        private suspend fun openFileByRelativePath(relativePath: String) {
            val timestamp = fileManagerService.openFile(relativePath, isReadOnly = false)
            navigator.navigate(Route.File(FilePageInput(timestamp)))
        }

        private fun navigatePdf(file: FileType.PDF, newPage: Int) {
            scope.launch {
                workspaceSession.workspaceEnvStateFlow.value.updateRowsForPdf(
                    UpdateRowsByPdf(
                        relativePath = file.fileNode.getRelativePath(),
                        newPage = newPage
                    )
                )
            }
            dispatch(SetFile(file.copy(currentPage = newPage)))
        }

        override fun executeIntent(intent: Intent) {
            when (intent) {

                is Intent.ChangeTextNode -> {
                    scope.launch(io) {
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        val oldFullPath =
                            fileManagerService.getFileNodeByTimestamp(timestamp = data.timestamp)
                        val nodes = workspaceEnv.getNodes(null).getAllFilesByExtension(null)
                        val found = nodes.firstOrNull { d -> d.getRelativePath() == oldFullPath }
                        if (found != null) {
                            val relativePath = found.getRelativePath()
                            workspaceEnv.setNodeText(
                                found,
                                intent.newText
                            )

                            // Link `[[tag:..]]` wiki-links to tags that ALREADY exist. We
                            // deliberately do NOT create missing tags here: typing a tag
                            // letter-by-letter (e.g. `[[tag:foo]]`) would otherwise spawn a
                            // junk tag on every keystroke. Missing tags stay as graph ghosts
                            // and are only created when the link is actually clicked.
                            val tags = workspaceEnv.getTags()
                            val existingTagLinks = workspaceEnv.getTagFilesFlow().first()

                            WikiLinkSyntax.findAll(intent.newText)
                                .filter { it.kind == WikiLinkSyntax.LinkKind.Tag }
                                .forEach { match ->
                                    val tagName = match.target.trim()
                                    if (tagName.isNotEmpty()) {
                                        val tag = tags.firstOrNull { it.name.equals(tagName, ignoreCase = true) }
                                        if (tag != null) {
                                            val isAlreadyLinked = existingTagLinks.any { link ->
                                                link.tagId == tag.id &&
                                                        when (val d = link.data) {
                                                            is TagLinkDtoData.FileNode -> d.relativePath == relativePath
                                                        }
                                            }
                                            if (!isAlreadyLinked) {
                                                workspaceEnv.createTagLink(
                                                    CreateTagLinkRequest(
                                                        relativePath = relativePath,
                                                        tagId = tag.id
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                        }
                    }
                }

                is Intent.OpenWikiLink -> {
                    val source = state().relativePath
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
                        val isTagLink = intent.target.trim()
                            .startsWith(WikiLinkSyntax.TAG_PREFIX, ignoreCase = true)
                        if (resolved is ResolvedLink.Unresolved && isTagLink) {
                            // Ghost tag: create it now (on click), then open its page.
                            val name = resolved.target.trim()
                            if (name.isNotEmpty()) {
                                val createResult = workspaceEnv.createTag(
                                    CreateTagRequest(
                                        name = name,
                                        color = Color.Unspecified,
                                        createdTime = nowInMs(),
                                    )
                                )
                                if (createResult is ResultWrapper.Success) {
                                    val tagId = createResult.value
                                    withContext(Dispatchers.Main) {
                                        navigator.navigate(Route.Tag(TagPageInput(id = tagId)))
                                    }
                                }
                            }
                        } else {
                            withContext(Dispatchers.Main) {
                                navigateResolved(resolved, rows, source)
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
                        val updated = UnlinkedMentionComputer
                            .linkFirstMention(text, intent.mention.term) ?: return@launch
                        workspaceEnv.setNodeText(node, updated)
                    }
                }

                is Intent.MakeCardFromSelection -> {
                    scope.launch {
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        val collections = workspaceEnv.getCollectionsFlow().firstOrNull() ?: emptyList()
                        if (collections.isEmpty()) return@launch
                        val source = state().relativePath.takeIf { it.isNotBlank() }
                        val options = collections.map { collection ->
                            SelectOption(
                                text = collection.name,
                                onClick = {
                                    scope.launch {
                                        workspaceEnv.createRow(
                                            CreateCollectionRowRequest(
                                                name = intent.word.trim(),
                                                collectionId = collection.id,
                                                exampleSentence = intent.sentence.trim()
                                                    .takeIf { it.isNotBlank() },
                                                fileRelativePath = source,
                                                createdTime = nowInMs(),
                                            )
                                        )
                                    }
                                },
                            )
                        }.toPersistentList()
                        dialogSelectOptionsService.open(DialogSelectOptionsServiceInput(options))
                    }
                }

                is Intent.GradeNote -> {
                    scope.launch(io) {
                        val path = state().relativePath
                        if (path.isBlank()) return@launch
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

                is Intent.OpenBacklink -> {
                    scope.launch {
                        when (val ref = intent.ref) {
                            is BacklinkRef.File -> openFileByRelativePath(ref.relativePath)

                            is BacklinkRef.Row ->
                                navigator.navigate(
                                    Route.CollRow(
                                        CollectionRowPageInput(
                                            collectionId = ref.collectionId,
                                            rowId = ref.rowId,
                                        )
                                    )
                                )

                            is BacklinkRef.Tag ->
                                navigator.navigate(
                                    Route.Tag(
                                        com.moly3.cedarjam.core.domain.model.navigation.input.TagPageInput(
                                            id = ref.tagId
                                        )
                                    )
                                )

                            is BacklinkRef.Annotation -> openFileByRelativePath(ref.dataPath)
                        }
                    }
                }

                is Intent.SetLinkTag -> {
                    val fullPath =
                        fileManagerService.getFileNodeByTimestamp(timestamp = data.timestamp)
                    val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                    if (fullPath != null) {
                        workspaceEnv.createTagLink(
                            request = CreateTagLinkRequest(
                                tagId = intent.value.id,
                                relativePath = fullPath
                            )
                        )
                    }
                }

                is Intent.SelectAndAddTag -> {
                    val fullPath =
                        fileManagerService.getFileNodeByTimestamp(timestamp = data.timestamp)
                    val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                    if (fullPath != null) {
                        scope.launch {
                            val tag = dialogSelectTagService.open(workspaceSession)
                            if (tag != null) {
                                workspaceEnv.createTagLink(
                                    request = CreateTagLinkRequest(
                                        tagId = tag.id,
                                        relativePath = fullPath
                                    )
                                )
                            }
                        }
                    }
                }

                is Intent.RemoveLinkTag -> {
                    val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                    workspaceEnv.deleteTagLink(id = intent.value.id)
                }

                is Intent.PageBack -> {
                    val newPage = intent.file.currentPage - 1
                    navigatePdf(intent.file, newPage)

                }

                is Intent.PageNext -> {
                    val newPage = intent.file.currentPage + 1
                    navigatePdf(intent.file, newPage)
                }

                is Intent.ToPage -> {
                    dispatch(SetFile(intent.file.copy(currentPage = intent.page)))
                }

                is Intent.CompressImage -> {
                    scope.launch(io) {
                        val bytes = filesRepository.getNodeBytes(intent.value)
                        val webpByteArray = imageTransform.decodeToImageBitmap(bytes)
                        val result = dialogImageCompressService.open(webpByteArray)
                        if (result != null) {
                            filesRepository.setNodeBytes(intent.value, result)
                        }
                    }
                }

                is Intent.AddAnnotation -> {
                    val fileRelativePath = state().relativePath
                    scope.launch(io) {
                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                        val connectedRows =
                            workspaceEnv
                                .getCollectionRowsFlowByFileRelativePath(relativePath = fileRelativePath)
                                .firstOrNull()

                        val annotationRequest = intent.value.copy(dataPath = fileRelativePath)

                        val fullPath = pathWrapper(
                            workspaceEnv.getWorkspace().absolutePath,
                            fileRelativePath
                        ).pathString

                        //TODO if connectedRows > 1, ask user to choose
                        val rowId = connectedRows?.firstOrNull()?.id
                        val result =
                            workspaceEnv.createAnnotation(annotationRequest.copy(rowId = rowId))
                        when (result) {
                            is ResultWrapper.Error -> {
                                Logger.w { "annotation adding error: ${result.error}" }
                            }

                            is ResultWrapper.Success -> {
                                val fileNode2 = FileTreeNode.File(
                                    name = FileName(
                                        name = "annotation_${result.value.value}",
                                        extension = "webp"
                                    ),
                                    workspaceFullPath = workspaceEnv.getWorkspace().absolutePath,
                                    parentRelativePath = pathWrapper(
                                        hiddenDirectory,
                                        "image_cache"
                                    ).pathString,
                                    createdTime = 0L,
                                    modifiedTime = 0L,
                                    fileSize = 0L
                                )
                                try {
                                    val image = imageTransform.getPdfImage(
                                        path = fullPath,
                                        page = (annotationRequest.dataPoint.toInt() - 1),
                                        density = intent.density
                                    )
                                    val cropped = imageTransform.cropNormalized(
                                        image,
                                        x = annotationRequest.x,
                                        y = annotationRequest.y,
                                        width = annotationRequest.width,
                                        height = annotationRequest.height
                                    )
                                    val result = dialogImageCompressService.open(cropped)
                                    val thatImage = if (result != null) {
                                        result
                                    } else {
                                        imageTransform.convertToWebp(cropped, 80)
                                    }
                                    val webpByteArray = thatImage
                                    if (webpByteArray != null) {
                                        filesRepository.setNodeBytes(fileNode2, webpByteArray)
                                    }
                                } catch (exc: Exception) {
                                    Logger.e { exc.toString() }
                                }
                            }
                        }
                    }
                }

                is Intent.DeleteAnnotation -> {
                    val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                    workspaceEnv.deleteAnnotation(id = intent.value.id)
                }

                is Intent.OpenWorkspaceSettings -> {
                    openMenu(true)
                }
            }
        }
    }

    private object ReducerImpl : Reducer<State, FileStore.Msg> {
        override fun State.reduce(msg: FileStore.Msg): State {
            return when (msg) {
                is SetFile -> copy(fileType = msg.value)
                is SetTags -> copy(tags = msg.value)
                is SetTagLinks -> copy(tagLinks = msg.value)
                is SetFileRelativePath -> copy(relativePath = msg.value)
                is SetConnectionsCount -> copy(connectionsCount = msg.value)
                is SetAnnotations -> copy(annotations = msg.value)
                is SetBacklinks -> copy(backlinks = msg.value)
                is SetOutgoingLinks -> copy(outgoingLinks = msg.value)
                is SetUnlinkedMentions -> copy(unlinkedMentions = msg.value)
                is SetNoteReview -> copy(noteReview = msg.value)
                is SetHeadings -> copy(headings = msg.value)
                is SetEmbeds -> copy(embeds = msg.value)
                is SetQueries -> copy(queryResults = msg.value)
                is SetCoverage -> copy(coverage = msg.value)
                is SetWikiSuggestions -> copy(wikiLinkSuggestions = msg.value)
            }
        }
    }
}

/**
 * Builds the `[[` autocomplete candidates. File links honor [mode] (short name vs
 * relative path); tags/rows always carry their explicit `tag:` / `row:` prefix.
 */
private fun buildWikiSuggestions(
    files: List<FileTreeNode>,
    rows: List<CollectionRowDTO>,
    tags: List<TagDTO>,
    mode: WikiLinkMode,
    fileAliases: Map<String, List<String>> = emptyMap(),
): List<WikiLinkSuggestion> {
    val out = ArrayList<WikiLinkSuggestion>(files.size + rows.size + tags.size)
    for (node in files) {
        if (node !is FileTreeNode.File) continue
        if (node.name.extension.toFileType() != FileTypeExt.Text) continue
        val relativePath = node.getRelativePath()
        val folder = relativePath.substringBeforeLast('/', "").takeIf { it.isNotBlank() }
        val insert = when (mode) {
            WikiLinkMode.RelativePath -> relativePath
            WikiLinkMode.ShortName ->
                if (relativePath.endsWith(".md", ignoreCase = true)) node.name.name
                else relativePath
        }
        out.add(WikiLinkSuggestion(insertText = insert, label = node.name.name, secondary = folder))
        // Each frontmatter alias is its own candidate (Z2); inserting it resolves via the alias.
        fileAliases[relativePath]?.forEach { alias ->
            out.add(WikiLinkSuggestion(insertText = alias, label = alias, secondary = node.name.name))
        }
    }
    for (row in rows) {
        out.add(
            WikiLinkSuggestion(
                insertText = WikiLinkSyntax.ROW_PREFIX + row.name,
                label = row.name,
                secondary = "row",
            )
        )
    }
    for (tag in tags) {
        out.add(
            WikiLinkSuggestion(
                insertText = WikiLinkSyntax.TAG_PREFIX + tag.name,
                label = tag.name,
                secondary = "tag",
            )
        )
    }
    return out
}