package com.moly3.cedarjam.core.data

import com.moly3.cedarjam.core.net.IRemoteSyncRepository
import com.moly3.cedarjam.core.domain.DefaultJson
import com.moly3.cedarjam.core.domain.model.AnnotationId
import com.moly3.cedarjam.core.domain.model.CollectionId
import com.moly3.cedarjam.core.domain.model.RowId
import com.moly3.cedarjam.core.domain.model.TagAnnotationId
import com.moly3.cedarjam.core.domain.model.TagRowId
import com.moly3.cedarjam.core.domain.model.TagId
import com.moly3.cedarjam.core.domain.model.TagLinkId
import com.moly3.cedarjam.core.domain.model.TagToTagId
import com.moly3.cedarjam.core.domain.func.doNothing
import com.moly3.cedarjam.core.domain.func.hiddenDirectory
import com.moly3.cedarjam.core.domain.func.newUuid
import com.moly3.cedarjam.core.domain.func.normalizeText
import com.moly3.cedarjam.core.domain.func.nowInMs
import com.moly3.cedarjam.core.domain.func.pathWrapper
import com.moly3.cedarjam.core.domain.func.sqlDatabaseName
import com.moly3.cedarjam.core.domain.model.DbMergeOutcome
import com.moly3.cedarjam.core.domain.model.shouldBeSuccess
import com.moly3.cedarjam.core.domain.repository.getTempFileNode
import com.moly3.cedarjam.core.storage.func.setLastWriteTimeUtc
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import com.moly3.cedarjam.core.domain.func.toColor
import com.moly3.cedarjam.core.domain.func.toHexString
import com.moly3.cedarjam.core.domain.io
import com.moly3.cedarjam.core.domain.model.AnnotationDTO
import com.moly3.cedarjam.core.domain.model.CollectionDTO
import com.moly3.cedarjam.core.domain.model.NoteReviewDTO
import com.moly3.cedarjam.db.NoteReview
import com.moly3.cedarjam.core.domain.model.FileTypeExt
import com.moly3.cedarjam.core.domain.model.WorkspaceStats
import com.moly3.cedarjam.core.domain.model.getValueOrNull
import com.moly3.cedarjam.core.domain.model.toFileType
import com.moly3.cedarjam.core.domain.service.LinkRewriter
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.FileItem
import com.moly3.cedarjam.core.domain.model.FileMetadata
import com.moly3.cedarjam.core.domain.model.FileName
import com.moly3.cedarjam.core.domain.model.FileStructure
import com.moly3.cedarjam.core.domain.model.FileTreeNode
import com.moly3.cedarjam.core.domain.model.FileTreeNode.Companion.getAll
import com.moly3.cedarjam.core.domain.model.IndexFileDto
import com.moly3.cedarjam.core.domain.model.ResultWrapper
import com.moly3.cedarjam.core.domain.model.SyncStatus
import com.moly3.cedarjam.core.domain.model.TagAnnotationDTO
import com.moly3.cedarjam.core.domain.model.TagCollectionRowDTO
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.domain.model.TagLinkDTO
import com.moly3.cedarjam.core.domain.model.TagLinkDtoData
import com.moly3.cedarjam.core.domain.model.TagToTagDTO
import com.moly3.cedarjam.core.domain.model.UIState
import com.moly3.cedarjam.core.domain.model.WorkspacePresentation
import com.moly3.cedarjam.core.domain.model.bind
import com.moly3.cedarjam.core.domain.model.config.GraphSaveConfig
import com.moly3.cedarjam.core.domain.model.config.GraphSaveConfigs
import com.moly3.cedarjam.core.domain.model.ensure
import com.moly3.cedarjam.core.domain.model.error.DatabaseError
import com.moly3.cedarjam.core.domain.model.fold
import com.moly3.cedarjam.core.domain.model.getGraphConfigs
import com.moly3.cedarjam.core.domain.model.getSettingsJsonFile
import com.moly3.cedarjam.core.domain.model.request.CreateAnnotationRequest
import com.moly3.cedarjam.core.domain.model.resultBlock
import com.moly3.cedarjam.core.domain.model.toCollectionViewType
import com.moly3.cedarjam.core.domain.repository.IFilesRepository
import com.moly3.cedarjam.core.domain.repository.IWorkspaceEnvironment
import com.moly3.cedarjam.core.domain.model.request.CreateCollectionRequest
import com.moly3.cedarjam.core.domain.model.request.CreateCollectionRowRequest
import com.moly3.cedarjam.core.domain.model.request.CreateTagAnnotationRequest
import com.moly3.cedarjam.core.domain.model.request.CreateTagCollectionRowRequest
import com.moly3.cedarjam.core.domain.model.request.CreateTagLinkRequest
import com.moly3.cedarjam.core.domain.model.request.CreateTagRequest
import com.moly3.cedarjam.core.domain.model.request.CreateTagToTagRequest
import com.moly3.cedarjam.core.domain.model.request.RenameDataCollectionRequest
import com.moly3.cedarjam.core.domain.model.request.EditRowCollection
import com.moly3.cedarjam.core.domain.model.request.RenameTagRequest
import com.moly3.cedarjam.core.domain.model.request.UpdateDataCollectionRequest
import com.moly3.cedarjam.core.domain.model.request.UpdateDataCollectionRowRequest
import com.moly3.cedarjam.core.domain.model.request.UpdateRowsByPdf
import com.moly3.cedarjam.core.domain.model.request.UpdateReviewStateRequest
import com.moly3.cedarjam.core.domain.model.request.UpdateTagRequest
import com.moly3.cedarjam.core.domain.model.settings.WorkspaceSettings
import com.moly3.cedarjam.core.domain.service.FileManagerService
import com.moly3.cedarjam.core.domain.service.SyncCredentialsProvider
import com.moly3.cedarjam.core.storage.ISqlStorage
import com.moly3.cedarjam.db.Annotation
import com.moly3.cedarjam.db.DataCollection
import com.moly3.cedarjam.db.DataCollectionRow
import com.moly3.cedarjam.db.Tag
import com.moly3.cedarjam.indexdb.IndexFile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.collections.listOf
import kotlin.collections.map
import kotlin.collections.set
import kotlin.time.ExperimentalTime

class WorkspaceEnvironment(
    private val sqlStorageFactory: () -> ISqlStorage,
    private val workspace: WorkspacePresentation,
    private val filesRepository: IFilesRepository,
    private val fileManagerService: FileManagerService,
    private val syncNetRepository: IRemoteSyncRepository,
    private val credentials: SyncCredentialsProvider
) : IWorkspaceEnvironment {

    private val fileNodesState: MutableStateFlow<UIState<List<FileTreeNode>, String>> =
        MutableStateFlow(UIState.Loading)
    private val _appSettingsStateFlow = MutableStateFlow(WorkspaceSettings.defaultSettings)

    private val sqlStorage: ISqlStorage by lazy {
        println("--- workspace sqlstorage init ${workspace.name} ---")
        val sqlStorage = sqlStorageFactory()
        sqlStorage.init()
        sqlStorage
    }

    private fun walkInFiles(
        files: List<FileTreeNode>,
        watch: (FileTreeNode) -> Unit
    ) {
        for (item in files) {
            if (item is FileTreeNode.Directory) {
                walkInFiles(item.children, watch = watch)
            }
            watch(item)
        }
    }

    private val _configsState = MutableStateFlow<GraphSaveConfigs?>(null)
    private val loadMutex = Mutex()

    override fun getGraphConfigs(): Flow<List<GraphSaveConfig>> = flow {
        if (_configsState.value == null) {
            loadMutex.withLock {
                if (_configsState.value == null) {
                    _configsState.value = loadFromDisk()
                }
            }
        }
        emitAll(_configsState.filterNotNull().map { it.configs })
    }.flowOn(io)

    private suspend fun loadFromDisk(): GraphSaveConfigs = try {
        filesRepository.getNodeText(workspace.getGraphConfigs()).fold(
            onFailure = { GraphSaveConfigs(emptyList()) },
            onSuccess = { DefaultJson.decodeFromString<GraphSaveConfigs>(it) }
        )
    } catch (e: Exception) {
        GraphSaveConfigs(emptyList())
    }

    override suspend fun insertNewGraphConfigs(config: GraphSaveConfigs) {
        try {
            val json = DefaultJson.encodeToString(config)
            filesRepository.setNodeText(workspace.getGraphConfigs(), json)
            _configsState.value = config
        } catch (e: Exception) {
            // at least log it
        }
    }

    override suspend fun initConfigAndFiles() {
        withContext(io) {
            updateTimes()
            updateWorkspaceSettings()
        }
    }

    suspend fun updateWorkspaceSettings() {
        val settingsFile = workspace.getSettingsJsonFile()
        val settings = try {
            val jsonResult = filesRepository.getNodeText(settingsFile)
            jsonResult.fold(
                onFailure = {
                    WorkspaceSettings.defaultSettings
                },
                onSuccess = {
                    DefaultJson.decodeFromString<WorkspaceSettings>(it)
                }
            )
        } catch (exc: Exception) {
            WorkspaceSettings.defaultSettings
        }
        _appSettingsStateFlow.emit(settings)
    }


    override fun getWorkspaceSettingsFlow(): StateFlow<WorkspaceSettings> {
        return _appSettingsStateFlow
    }

    override suspend fun setWorkspaceSettings(settings: WorkspaceSettings) {
        withContext(io) {
            val json = DefaultJson.encodeToString(settings)
            filesRepository.setNodeText(workspace.getSettingsJsonFile(), json)
            _appSettingsStateFlow.emit(settings)
        }
    }

    override fun getNodes(absolutePath: String?): List<FileTreeNode> {
        val absolutePathGl = absolutePath ?: workspace.absolutePath
        return filesRepository.getNodes(
            workspacePath = workspace.absolutePath,
            absolutePath = absolutePathGl
        )
    }

    private fun tryToGet(): UIState<List<FileTreeNode>, String> {
        return try {
            val files = getNodes(null)
            UIState.Success(files)
        } catch (exc: Exception) {
            UIState.Error(exc.message ?: "")
        }
    }

    override suspend fun uploadSync(
        archiveNode: FileTreeNode.File,
        metadata: List<FileMetadata>,
        filesToDownload: List<String>,
        onDownload: suspend (Long, Long?) -> Unit,
        onUpload: suspend (Long, Long?) -> Unit,
    ): ResultWrapper<ByteArray, String> {
        return resultBlock {
            var byteArray: ByteArray? = null
            try {
                byteArray = filesRepository.getNodeBytes(archiveNode)
            } catch (exc: Exception) {
            }

            val uploadResult = syncNetRepository.upload(
                userName = credentials.username(),
                workspaceName = workspace.serverName,
                archiveByteArray = byteArray,
                metadata = metadata,
                filesToDownload = filesToDownload,
                onUpload = onUpload,
                onDownload = onDownload
            )
            bind(uploadResult)
        }
    }

    private val refreshMutex = Mutex()

    override suspend fun updateTimes() {
        withContext(io) {
            if (fileNodesState.value is UIState.Success && false) {

            } else {
                refreshMutex.withLock {
                    val state = tryToGet()
                    fileNodesState.emit(state)
                }
            }
        }
    }

    override suspend fun reinitDatabase() {
        sqlStorage.init()
    }

    override fun getDatabaseStatus(): Flow<UIState<Unit, DatabaseError>> {
        return sqlStorage.getDatabaseStatus()
    }

    override fun getFileNodesFlow(): Flow<UIState<List<FileTreeNode>, String>> {
        return fileNodesState
    }

    override suspend fun getServerFiles(): ResultWrapper<FileStructure, String> {
        return syncNetRepository.workspaceFiles(
            userName = credentials.username(),
            workspaceName = workspace.serverName
        )
    }

    override suspend fun existingServerBlobs(hashes: Collection<String>): ResultWrapper<Set<String>, String> {
        return syncNetRepository.existingBlobs(hashes)
    }

    override fun databaseRelativePath(): String =
        pathWrapper(hiddenDirectory, "$sqlDatabaseName.db").pathString

    override suspend fun mergeServerDatabase(
        serverFiles: List<FileItem>
    ): ResultWrapper<DbMergeOutcome, String> {
        return resultBlock {
            val workspaceAbsolutePath = workspace.absolutePath
            val dbRelativePath = databaseRelativePath()

            // 1. Download just the server DB (no upload archive).
            val downloadZipNode = getTempFileNode(FileName("merge_db", "zip"))
            filesRepository.deleteNode(downloadZipNode)
            val responseBytes = bind(
                syncNetRepository.upload(
                    userName = credentials.username(),
                    workspaceName = workspace.serverName,
                    archiveByteArray = null,
                    metadata = emptyList(),
                    filesToDownload = listOf(dbRelativePath),
                    onUpload = { _, _ -> },
                    onDownload = { _, _ -> }
                )
            )
            ensure(responseBytes.isNotEmpty()) { "server returned no database to merge" }

            // 2. Unpack it into an isolated temp root so the live DB is untouched.
            filesRepository.createNode(workspaceAbsolutePath, downloadZipNode, responseBytes)
                .shouldBeSuccess()
            val tempRoot = pathWrapper(workspaceAbsolutePath, hiddenDirectory, "merge_incoming").pathString
            filesRepository.unpackZip(serverFiles, downloadZipNode.getFullPath(), tempRoot)
            val incomingDbPath = pathWrapper(tempRoot, hiddenDirectory, "$sqlDatabaseName.db").pathString

            // 3. Row-merge incoming -> local (local DB must be open).
            val changed = bind(sqlStorage.mergeDatabaseFile(incomingDbPath))

            // 4. Stamp the merged local DB as newest so other devices converge on it, recompute hash.
            val dbAbsolutePath = pathWrapper(workspaceAbsolutePath, dbRelativePath).pathString
            val newModifiedTime = nowInMs()
            setLastWriteTimeUtc(dbAbsolutePath, newModifiedTime)
            val newHash = filesRepository.getFileHash(dbAbsolutePath)

            // 5. Cleanup temp artifacts.
            try {
                filesRepository.deleteNode(downloadZipNode)
                SystemFileSystem.delete(Path(incomingDbPath))
            } catch (_: Exception) {
            }

            DbMergeOutcome(
                modifiedTime = newModifiedTime,
                contentHash = newHash,
                changedRows = changed
            )
        }
    }

    override suspend fun deleteWorkspaceInServer(): ResultWrapper<Unit, String> {
        return syncNetRepository.deleteWorkspace(
            userName = credentials.username(),
            workspaceName = workspace.serverName
        )
    }

    private fun DataCollection.toDTO(): CollectionDTO {
        return CollectionDTO(
            id = CollectionId(this.id),
            name = this.name,
            viewType = this.viewType.toCollectionViewType(),
            createdTime = this.createdTime,
            modifiedTime = this.modifiedTime,
            language = this.language,
            srsEnabled = this.srsEnabled == 1L
        )
    }

    override fun getCollectionsFlow(): Flow<List<CollectionDTO>> {
        return sqlStorage
            .getCollections()
            .map {
                it.map { d -> d.toDTO() }
            }
            .flowOn(io)
    }

    override fun getCollectionFlow(collectionId: CollectionId): Flow<CollectionDTO?> {
        return sqlStorage
            .getCollection(id = collectionId)
            .map {
                it?.let { d ->
                    CollectionDTO(
                        id = CollectionId(d.id),
                        name = d.name,
                        viewType = d.viewType.toCollectionViewType(),
                        createdTime = d.createdTime,
                        modifiedTime = d.modifiedTime,
                        language = d.language,
                        srsEnabled = d.srsEnabled == 1L
                    )
                }
            }
            .flowOn(io)
    }

    internal fun DataCollectionRow.toDTO(): CollectionRowDTO {
        return CollectionRowDTO(
            id = RowId(this.id),
            name = this.name,
            collectionId = CollectionId(this.collectionId),
            fileRelativePath = this.fileRelativePath,
            imgRelativePath = this.imgRelativePath,
            webLink = this.webLink,
            currentProgress = this.currentProgress,
            progressMax = this.progressMax,
            isCompleted = this.isCompleted == 1L,
            createdTime = this.createdTime,
            modifiedTime = this.modifiedTime,
            points = this.points ?: 0L,

            translation = this.translation,
            exampleSentence = this.exampleSentence,
            pronunciation = this.pronunciation,

            partOfSpeech = this.partOfSpeech,
            gender = this.gender,

            nextReviewTime = this.nextReviewTime,
            intervalDays = this.intervalDays,
            easeFactor = this.easeFactor,
            reviewCount = this.reviewCount,
            lapses = this.lapses,
            lastReviewedTime = this.lastReviewedTime
        )
    }

    override fun getCollectionRowsFlow(collectionId: CollectionId?): Flow<List<CollectionRowDTO>> {
        return sqlStorage
            .getCollectionRows(collectionId = collectionId)
            .map {
                it.map { d -> d.toDTO() }
            }
            .flowOn(io)
    }

    override fun getDueRowsFlow(collectionId: CollectionId, now: Long): Flow<List<CollectionRowDTO>> {
        return sqlStorage
            .getDueRows(collectionId = collectionId, now = now)
            .map {
                it.map { d -> d.toDTO() }
            }
            .flowOn(io)
    }

    override fun getWorkspaceStatsFlow(now: Long, since: Long): Flow<WorkspaceStats> {
        val flows = listOf(
            getCollectionsFlow().map { it.size.toLong() },
            sqlStorage.getCollectionRowsCount(null, null),
            sqlStorage.getCompletedCount(),
            sqlStorage.getDueCountAll(now),
            sqlStorage.getCompletedSince(since),
            sqlStorage.getTotalPoints(),
        )
        return kotlinx.coroutines.flow.combine(flows) { values ->
            WorkspaceStats(
                totalCollections = values[0].toInt(),
                totalRows = values[1],
                completedRows = values[2],
                dueForReview = values[3],
                completedThisWeek = values[4],
                totalPoints = values[5],
            )
        }.flowOn(io)
    }

    override fun getCollectionRowsFlowByFileRelativePath(relativePath: String): Flow<List<CollectionRowDTO>> {
        return sqlStorage
            .getCollectionRowsByFileRelativePath(relativePath = relativePath)
            .map {
                it.map { d -> d.toDTO() }
            }
            .flowOn(io)
    }

    override fun getCollectionRowsCount(
        collectionId: CollectionId?,
        query: String?,
        completed: Long?,
        tagId: Long?
    ): Flow<Long> {
        return sqlStorage
            .getCollectionRowsCount(
                collectionId = collectionId,
                query = query,
                completed = completed,
                tagId = tagId,
            )
            .flowOn(io)
    }

    override fun getAnnotationsFlow(): Flow<List<AnnotationDTO>> {
        return sqlStorage.getAnnotationsFlow().map {
            it.map {
                AnnotationDTO(
                    id = AnnotationId(it.id),
                    dataPath = it.dataPath,
                    dataPoint = it.dataPoint,
                    description = it.description,

                    x = it.posX.toFloat(),
                    y = it.posY.toFloat(),
                    width = it.width.toFloat(),
                    height = it.height.toFloat(),
                    modifiedTime = it.modifiedTime,
                    rowId = it.rowId?.let { RowId(it) }
                )
            }
        }.flowOn(io)
    }

    override fun getTagFilesFlow(): Flow<List<TagLinkDTO>> {
        return sqlStorage
            .getTagFiles()
            .map {
                it.mapNotNull {
                    var data: TagLinkDtoData? = null
                    try {
                        data = TagLinkDtoData.FileNode(it.fileNodeRelativePath)
                    } catch (exc: Exception) {
                    }
                    if (data != null)
                        TagLinkDTO(
                            id = TagLinkId(it.id),
                            tagId = TagId(it.tagId),
                            data = data
                        )
                    else null
                }
            }
            .flowOn(io)
    }

    override fun getTagAnnotationsFlow(): Flow<List<TagAnnotationDTO>> {
        return sqlStorage
            .getTagAnnotations()
            .map {
                it.map {
                    TagAnnotationDTO(
                        id = TagAnnotationId(it.id),
                        tagId = TagId(it.tagId),
                        annotationId = AnnotationId(it.annotationId)
                    )
                }
            }
            .flowOn(io)
    }

    override fun getCollectionRowsPaginated(
        offset: Long,
        pageSize: Long,
        collectionId: CollectionId,
        query: String?,
        completed: Long?,
        tagId: Long?
    ): Flow<List<CollectionRowDTO>> {
        return sqlStorage
            .getCollectionRowsPaginated(
                collectionId = collectionId,
                offset = offset,
                pageSize = pageSize,
                query = query,
                completed = completed,
                tagId = tagId
            ).map { d ->
                d.map { it.toDTO() }
            }.flowOn(io)
    }

    override fun getCollectionRowFlow(rowId: RowId): Flow<CollectionRowDTO?> {
        return sqlStorage
            .getCollectionRow(rowId = rowId)
            .map { d -> d?.toDTO() }
            .flowOn(io)
    }

    fun IndexFile.dto(): IndexFileDto {
        val syncStatus = when (this.serverSyncStatus) {
            SyncStatus.SYNCED.code ->
                SyncStatus.SYNCED

            SyncStatus.DIRTY.code ->
                SyncStatus.DIRTY

            SyncStatus.NEW.code ->
                SyncStatus.NEW

            SyncStatus.DELETED.code ->
                SyncStatus.DELETED

            else -> null
        }
        return IndexFileDto(
            relativePath = this.relativePath,
            contentHash = this.contentHash,
            modifiedTime = this.modifiedTime,
            size = this.size,
            isDirectory = this.isDirectory == 1L,
            lastSyncedHash = this.lastSyncedHash,
            serverSyncStatus = syncStatus
        )
    }

    override fun getIndexFilesFlow(): Flow<List<IndexFileDto>> {
        return sqlStorage
            .getIndexFilesFlow()
            .map { d -> d.map { it.dto() } }
            .flowOn(io)
    }

    override fun getIndexFiles(): List<IndexFileDto> {
        return sqlStorage
            .getIndexFiles()
            .map { d -> d.dto() }
    }

    override fun getTagsFlow(): Flow<List<TagDTO>> {
        return sqlStorage.getTagsFlow()
            .map {
                it.map {
                    TagDTO(
                        id = TagId(it.id),
                        name = it.name,
                        color = it.color.toColor(),
                        createdTime = it.createdTime,
                        modifiedTime = it.modifiedTime
                    )
                }
            }
            .flowOn(io)
    }

    override fun getTagFlow(id: TagId): Flow<TagDTO?> {
        return sqlStorage
            .getTagFlow(id = id)
            .map {
                it?.let {
                    TagDTO(
                        id = TagId(it.id),
                        name = it.name,
                        color = it.color.toColor(),
                        createdTime = it.createdTime,
                        modifiedTime = it.modifiedTime
                    )
                }
            }
            .flowOn(io)
    }

    override fun getTagToTagsFlow(): Flow<List<TagToTagDTO>> {
        return sqlStorage
            .getTagToTagsFlow()
            .map {
                it.map {
                    TagToTagDTO(
                        id = TagToTagId(it.id),
                        firstTagId = TagId(it.firstTagId),
                        secondTagId = TagId(it.secondTagId)
                    )
                }
            }
            .flowOn(io)
    }

    override fun getTagCollectionRowsFlow(): Flow<List<TagCollectionRowDTO>> {
        return sqlStorage
            .getTagCollectionRows()
            .map {
                it.map {
                    TagCollectionRowDTO(
                        id = TagRowId(it.id),
                        tagId = TagId(it.tagId),
                        rowId = RowId(it.rowId)
                    )
                }
            }
            .flowOn(io)
    }

    override fun getWorkspace(): WorkspacePresentation {
        return workspace
    }

    override fun isWorkspaceExists(): Boolean {
        val result =
            filesRepository.isNodeExists(
                FileTreeNode.Directory.create(
                    getWorkspace().absolutePath,
                    getWorkspace().fullpath
                )
            )
        println("workspace env - isWorkspaceExists(): $result")
        return result
    }

    override suspend fun createFileNode(
        parentRelativePath: String,
        fileName: FileName,
        isAbsoluteNew: Boolean,
        byteArray: ByteArray?,
    ): ResultWrapper<FileTreeNode.File, String> {
        val newNode: ResultWrapper<FileTreeNode, String> = if (isAbsoluteNew) {
            var index = 0
            var newNameFileNode: FileTreeNode.File?
            while (true) {
                newNameFileNode = FileTreeNode.File(
                    name = fileName.copy(name = fileName.name + index.toString()),
                    parentRelativePath = parentRelativePath,
                    workspaceFullPath = getWorkspace().absolutePath,
                    fileSize = 0L,
                )
                if (!filesRepository.isNodeExists(newNameFileNode)) {
                    break
                }
                index++
            }
            filesRepository.createNode(
                workspacePath = workspace.absolutePath,
                newNameFileNode,
                byteArray = byteArray
            )
        } else {
            filesRepository.createNode(
                workspacePath = workspace.absolutePath,
                FileTreeNode.File(
                    name = fileName,
                    parentRelativePath = parentRelativePath,
                    workspaceFullPath = getWorkspace().absolutePath,
                    fileSize = 0L,
                ),
                byteArray = byteArray
            )
        }

        return resultBlock {
            val fileNode = bind(newNode)
            ensure(fileNode is FileTreeNode.File) { "Expected file to be created" }
            se(parentRelativePath, fileNode)
            fileNode
        }
    }

    private suspend fun se(parentRelativePath: String, createdNode: FileTreeNode) {
        updateTimes()
//        val filesState = fileNodesState.value
//        if (filesState is UIState.Success) {
//            val files = filesState.data.insertNode(createdNode, parentRelativePath)
//            fileNodesState.emit(UIState.Success(files))
//        }
    }

    override suspend fun createDirectory(
        parentFolder: FileTreeNode.Directory?,
        name: String,
        isAbsoluteNew: Boolean
    ): ResultWrapper<FileTreeNode.Directory, String> {
        val newNode = if (isAbsoluteNew) {
            var index = 0
            var selectedDir: FileTreeNode.Directory?
            while (true) {
                val directory = FileTreeNode.Directory(
                    name = name + index.toString(),
                    parentRelativePath = parentFolder?.getRelativePath() ?: "",
                    children = listOf(),
                    fileSize = 0L,
                    workspaceFullPath = getWorkspace().absolutePath
                )
                if (!filesRepository.isNodeExists(directory)) {
                    selectedDir = directory
                    break
                }
                index++
            }
            filesRepository.createNode(workspacePath = workspace.absolutePath, selectedDir)
        } else {
            filesRepository.createNode(
                workspacePath = workspace.absolutePath,
                FileTreeNode.Directory(
                    name = name,
                    parentRelativePath = parentFolder?.getRelativePath() ?: "",
                    children = listOf(),
                    fileSize = 0L,
                    workspaceFullPath = getWorkspace().absolutePath,
                )
            )
        }
        return resultBlock {
            val fileNode = bind(newNode)
            ensure(fileNode is FileTreeNode.Directory) { "Expected directory to be created" }

            val deletedFiles = getDeletedFilesMetadata().toMutableMap()
            if (deletedFiles.contains(fileNode.getRelativePath())) {
                deletedFiles.remove(fileNode.getRelativePath())
                saveDeletedMetadata(deletedFiles)
            }
            if (parentFolder != null) {
                se(parentFolder.getRelativePath(), fileNode)
            }
            fileNode
        }
    }

    data class RenamedFileSnap(
        val oldNode: FileTreeNode,
        val renamed: FileTreeNode
    )

    private fun renameAllChildNodes(
        newDirectoryRelativePath: String,
        children: List<FileTreeNode>?
    ): List<RenamedFileSnap> {
        val listOfOldChilds = mutableListOf<RenamedFileSnap>()
        if (children == null)
            return listOfOldChilds
        for (child in children) {
            val oldRelativePath = child.getRelativePath()

            val newNode = when (child) {
                is FileTreeNode.Directory -> child.copy(
                    parentRelativePath = newDirectoryRelativePath
                )

                is FileTreeNode.File -> child.copy(
                    parentRelativePath = newDirectoryRelativePath
                )
            }
            listOfOldChilds.add(
                RenamedFileSnap(
                    oldNode = child,
                    renamed = newNode
                )
            )
            sqlStorage.renameFileNode(
                oldRelativePath = oldRelativePath,
                newRelativePath = newNode.getRelativePath()
            )
            if (newNode.isDirectory()) {
                listOfOldChilds.addAll(
                    renameAllChildNodes(
                        newDirectoryRelativePath = newNode.getRelativePath(),
                        newNode.getChildrenOrNull()
                    )
                )
            }
        }
        return listOfOldChilds
    }

    override suspend fun renameNode(
        oldNode: FileTreeNode,
        newNode: FileTreeNode
    ): ResultWrapper<FileTreeNode, String> {
        return resultBlock {
            //todo remove unnecessary
            val oldNode = getNodes(null).getAll(true)
                .firstOrNull { b -> b.getFullPath() == oldNode.getFullPath() }!!

            ensure(newNode.getShortName().isNotEmpty()) { "new name is empty" }
            ensure(filesRepository.isNodeExists(oldNode)) { "file is not exists" }
            ensure(!filesRepository.isNodeExists(newNode)) { "target path is already exists" }

            val oldRelativePath = oldNode.getRelativePath()
            val updatedNode = bind(
                filesRepository.moveNode(
                    workspacePath = workspace.absolutePath,
                    oldNode,
                    newNode
                )
            )
            val deletedFiles = getDeletedFilesMetadata().toMutableMap()
            val renameMap = LinkedHashMap<String, String>()

            if (oldNode.isDirectory()) {
                val listOfRenamedSnaps = renameAllChildNodes(
                    newDirectoryRelativePath = updatedNode.getRelativePath(),
                    children = oldNode.getChildrenOrNull()
                )
                for (snap in listOfRenamedSnaps) {
                    val oldNodePath = snap.oldNode.getRelativePath()
                    val newNodePath = snap.renamed.getRelativePath()
                    sqlStorage.renameFileNode(
                        oldRelativePath = oldNodePath,
                        newRelativePath = newNodePath
                    )
                    fileManagerService.movedFile(
                        oldNodePath,
                        newNodePath
                    )
                    renameMap[oldNodePath] = newNodePath

                    val oldDeleteFile = deletedFiles[oldNodePath]
                    deletedFiles[oldNodePath] = oldDeleteFile.createIndexForDeletion(snap.oldNode)
                    if (deletedFiles.contains(newNodePath)) {
                        deletedFiles.remove(newNodePath)
                    }
                }
            }
            val newRelativePath = newNode.getRelativePath()
            sqlStorage.renameFileNode(
                oldRelativePath = oldRelativePath,
                newRelativePath = newRelativePath
            )

            fileManagerService.movedFile(
                oldNode.getRelativePath(),
                newNode.getRelativePath()
            )
            renameMap[oldRelativePath] = newRelativePath

            val oldIndex = deletedFiles[oldRelativePath]
            deletedFiles[oldRelativePath] = oldIndex.createIndexForDeletion(oldNode)
            if (deletedFiles.contains(newRelativePath)) {
                deletedFiles.remove(newRelativePath)
            }
            saveDeletedMetadata(deletedFiles)

            rewriteWikiLinks(renameMap)

            updateTimes()

            updatedNode
        }
    }

    /** Repoints `[[links]]` in every markdown file after files were moved/renamed (WL-4). */
    private fun rewriteWikiLinks(renameMap: Map<String, String>) {
        if (renameMap.isEmpty()) return
        val textFiles = getNodes(null).getAll(true)
            .filterIsInstance<FileTreeNode.File>()
            .filter { it.name.extension.toFileType() == FileTypeExt.Text }
        for (file in textFiles) {
            val content = filesRepository.getNodeText(file).getValueOrNull() ?: continue
            val updated = LinkRewriter.rewrite(content, renameMap) ?: continue
            filesRepository.setNodeText(file, updated)
        }
    }

    private fun IndexFileDto?.createIndexForDeletion(
        node: FileTreeNode,
        modifiedTime: Long = nowInMs()
    ): IndexFileDto {
        return if (this != null) {
            this.copy(
                modifiedTime = modifiedTime,
                serverSyncStatus = SyncStatus.DELETED
            )
        } else {
            IndexFileDto(
                relativePath = node.getRelativePath(),
                contentHash = null,
                modifiedTime = modifiedTime,
                size = null,
                isDirectory = node is FileTreeNode.Directory,
                lastSyncedHash = null,
                serverSyncStatus = SyncStatus.DELETED
            )
        }
    }

    override fun renameCollection(request: RenameDataCollectionRequest) {
        require(request.newName.isNotEmpty()) { "new name is empty" }
        sqlStorage.renameCollection(request = request)
    }

    override fun renameTag(request: RenameTagRequest) {
        require(request.newName.isNotEmpty()) { "new name is empty" }
        sqlStorage.renameTag(request = request)
    }

    override suspend fun copyFile(
        newFile: FileTreeNode.File,
        byteArray: ByteArray?
    ) {
        if (filesRepository.isNodeExists(newFile)) {
            doNothing()
            return
        }
        filesRepository.createNode(
            workspacePath = workspace.absolutePath,
            node = newFile,
            byteArray = byteArray
        )
        updateTimes()
    }

    override fun updateTag(request: UpdateTagRequest): ResultWrapper<Unit, String> {
        return sqlStorage.updateTag(request = request)
    }

    override fun renameCollectionRow(request: EditRowCollection) {
//        require(request.editRowFields.name.isNullOrEmpty()) { "new name is empty" }
        sqlStorage.editRow(request = request)
    }

    @OptIn(ExperimentalTime::class)
    override fun updateCollection(request: UpdateDataCollectionRequest) {
        sqlStorage.updateCollection(request = request)
    }

    override fun updateCollectionLanguage(id: CollectionId, language: String?, modifiedTime: Long) {
        sqlStorage.updateCollectionLanguage(id = id, language = language, modifiedTime = modifiedTime)
    }

    override fun setCollectionSrsEnabled(id: CollectionId, enabled: Boolean) {
        sqlStorage.updateCollectionSrsEnabled(id = id, enabled = enabled, modifiedTime = nowInMs())
    }

    private fun NoteReview.toDTO(): NoteReviewDTO = NoteReviewDTO(
        relativePath = relativePath,
        nextReviewTime = nextReviewTime,
        intervalDays = intervalDays,
        easeFactor = easeFactor,
        reviewCount = reviewCount,
        lapses = lapses,
        lastReviewedTime = lastReviewedTime,
    )

    override fun getNoteReviewFlow(relativePath: String): Flow<NoteReviewDTO?> {
        return sqlStorage.getNoteReview(relativePath).map { it?.toDTO() }.flowOn(io)
    }

    override fun upsertNoteReview(review: NoteReviewDTO, modifiedTime: Long) {
        sqlStorage.upsertNoteReview(review = review, modifiedTime = modifiedTime)
    }

    @OptIn(ExperimentalTime::class)
    override suspend fun deleteNode(node: FileTreeNode) {
        deleteNodes(listOf(node))
    }

    private fun internalDeleteNodes(child: FileTreeNode): List<FileTreeNode> {
        val files = mutableListOf<FileTreeNode>()
        files.add(child)
        if (child is FileTreeNode.Directory) {
            for (childNode in child.children) {
                files.addAll(internalDeleteNodes(childNode))
            }
        }
        filesRepository.deleteNode(child)
        return files
    }

    @OptIn(ExperimentalTime::class)
    private suspend fun deleteNodes(nodesToDelete: List<FileTreeNode>) {
        val metadataList = getDeletedFilesMetadata().toMutableMap()
        for (node in nodesToDelete) {
            val files = internalDeleteNodes(node)
            for (node in files) {
                val relativePath = node.getRelativePath()
                val metadataOld = metadataList[relativePath]
                metadataList[relativePath] = metadataOld.createIndexForDeletion(node)
            }
        }
        saveDeletedMetadata(metadataList)
        updateTimes()
    }

    override fun getNodeText(node: FileTreeNode.File): ResultWrapper<String, String> {
        return filesRepository.getNodeText(node)
    }

    private val _noteEdits = MutableSharedFlow<String>(extraBufferCapacity = 16)

    override fun noteEditsFlow(): Flow<String> = _noteEdits

    override suspend fun setNodeText(
        node: FileTreeNode.File,
        text: String
    ): ResultWrapper<Unit, String> {
        val result = filesRepository.setNodeText(node, text)
        if (result is ResultWrapper.Success) {
            // Let the graph know this note's content changed so it can re-scan links.
            _noteEdits.tryEmit(node.getRelativePath())
        }
        return result
    }

    override fun syncDirtyFiles(list: List<IndexFileDto>): ResultWrapper<Unit, String> {
        return sqlStorage.syncDirtyFiles(list)
    }

    override fun deleteIndexFiles(list: List<String>): ResultWrapper<Unit, String> {
        return sqlStorage.deleteIndexFiles(list)
    }

    override fun updateIndexFiles(
        localNodes: List<FileTreeNode>,
        serverNodes: List<FileItem>
    ): ResultWrapper<Unit, String> {
        return sqlStorage.updateIndexFiles(
            localNodes = localNodes,
            serverNodes = serverNodes
        )
    }

    override fun closeDatabase() {
        sqlStorage.close()
    }

    override fun updateIndexFilesLocal(localNodes: List<FileTreeNode>): ResultWrapper<Unit, String> {
        return sqlStorage.updateIndexFilesLocal(
            localNodes = localNodes
        )
    }

    override fun syncAllIndexes(specificIndexes: List<IndexFileDto>): ResultWrapper<Unit, String> {
        return sqlStorage.syncAllFiles(specificIndexes = specificIndexes)
    }

    override fun setFilesAsSynced(
        paths: List<String>,
        serverNodes: List<FileItem>
    ): ResultWrapper<Unit, String> {
        return sqlStorage.setFilesAsSynced(
            paths = paths,
            serverNodes = serverNodes
        )
    }

    override fun createCollection(request: CreateCollectionRequest): ResultWrapper<CollectionId, String> {
        return sqlStorage.createCollection(request = request)
    }

    override fun createRow(request: CreateCollectionRowRequest): ResultWrapper<RowId, String> {
        return sqlStorage.createRow(request = request)
    }

    override fun updateCollectionRow(request: UpdateDataCollectionRowRequest) {
        sqlStorage.updateCollectionRow(request = request)
    }

    override fun updateReviewState(request: UpdateReviewStateRequest) {
        sqlStorage.updateReviewState(request = request)
    }

    override fun updateRowsForPdf(request: UpdateRowsByPdf) {
        sqlStorage.updateRowsForPdf(request = request)
    }

    override fun deleteCollectionRow(id: RowId) {
        sqlStorage.deleteCollectionRow(id = id)
    }

    override fun deleteCollection(id: CollectionId) {
        sqlStorage.deleteCollection(id = id)
    }


    @OptIn(ExperimentalTime::class)
    override suspend fun createAnnotation(data: CreateAnnotationRequest): ResultWrapper<AnnotationId, String> {
        return sqlStorage.createAnnotation(
            annotation = Annotation(
                id = 0L,
                dataPath = data.dataPath.normalizeText(),
                dataPoint = data.dataPoint,
                description = data.description,
                createdTime = nowInMs(),
                modifiedTime = nowInMs(),
                posX = data.x.toDouble(),
                posY = data.y.toDouble(),
                width = data.width.toDouble(),
                height = data.height.toDouble(),
                rowId = data.rowId?.value,
                uuid = newUuid()
            )
        )
    }

    override fun createTag(request: CreateTagRequest): ResultWrapper<TagId, String> {
        return sqlStorage.createTag(
            Tag(
                id = 0L,
                name = request.name,
                color = request.color.toHexString(),
                createdTime = request.createdTime,
                modifiedTime = request.createdTime,
                description = "",
                uuid = newUuid()
            )
        )
    }

    override fun createTagAnnotation(request: CreateTagAnnotationRequest): ResultWrapper<TagAnnotationId, String> {
        return sqlStorage.createTagAnnotation(
            request = request
        )
    }

    override fun createTagToTag(request: CreateTagToTagRequest): ResultWrapper<TagToTagId, String> {
        return sqlStorage.createTagToTag(request = request)
    }

    override fun createTagLink(request: CreateTagLinkRequest) {
        sqlStorage.addTagLink(
            relativePath = request.relativePath,
            tagId = request.tagId
        )
    }

    override fun createTagRow(request: CreateTagCollectionRowRequest): ResultWrapper<TagRowId, String> {
        return sqlStorage.createTagCollectionRow(request = request)
    }

    override fun deleteTagLink(id: TagLinkId) {
        sqlStorage.deleteTagLink(id = id)
    }

    override fun deleteTag(id: TagId) {
        sqlStorage.deleteTag(id = id)
    }

    override fun deleteAnnotation(id: AnnotationId) {
        sqlStorage.deleteAnnotation(id = id)
    }

    override fun deleteTagToTag(id: TagToTagId) {
        sqlStorage.deleteTagToTag(id = id)
    }

    override fun deleteTagAnnotation(id: TagAnnotationId) {
        sqlStorage.deleteTagAnnotation(id = id)
    }

    override fun deleteTagCollectionRow(id: TagRowId) {
        sqlStorage.deleteTagCollectionRow(id = id)
    }

    override suspend fun createDatabase() {
        sqlStorage.createDatabase()
    }

    override suspend fun createDatabaseFiles() {
        sqlStorage.createDbFiles()
    }

    override suspend fun createIndexDatabaseFiles() {
        sqlStorage.createIndexDbFiles()
    }

    override suspend fun saveDeletedMetadata(list: Map<String, IndexFileDto>): ResultWrapper<Unit, String> {
        return resultBlock {
            sqlStorage.syncIndexDeletedFiles(list)
        }
    }

    override fun getDeletedFilesMetadata(): Map<String, IndexFileDto> {
        return sqlStorage.getIndexFiles()
            .filter { d -> d.serverSyncStatus == SyncStatus.DELETED.code }
            .associate { d ->
                d.relativePath to d.dto()
            }
    }
}