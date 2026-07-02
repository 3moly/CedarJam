package com.moly3.cedarjam.core.storage.internal

import app.cash.sqldelight.Query
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import co.touchlab.kermit.Logger
import com.moly3.cedarjam.core.domain.model.AnnotationId
import com.moly3.cedarjam.core.domain.model.CollectionId
import com.moly3.cedarjam.core.domain.model.RowId
import com.moly3.cedarjam.core.domain.model.TagAnnotationId
import com.moly3.cedarjam.core.domain.model.TagRowId
import com.moly3.cedarjam.core.domain.model.TagId
import com.moly3.cedarjam.core.domain.model.TagLinkId
import com.moly3.cedarjam.core.domain.model.TagToTagId
import com.moly3.cedarjam.core.storage.ISqlStorage
import com.moly3.cedarjam.core.storage.ISystemFilesManager
import com.moly3.cedarjam.core.storage.exception.DbNotCreatedException
import com.moly3.cedarjam.core.storage.func.createSqlDriver
import com.moly3.cedarjam.core.domain.func.hiddenDirectory
import com.moly3.cedarjam.core.domain.func.indexSqlDatabaseName
import com.moly3.cedarjam.core.domain.func.normalizeText
import com.moly3.cedarjam.core.domain.func.newUuid
import com.moly3.cedarjam.core.domain.func.nowInMs
import com.moly3.cedarjam.core.domain.func.pathWrapper
import com.moly3.cedarjam.core.domain.func.sqlDatabaseName
import com.moly3.cedarjam.core.domain.func.toHexString
import com.moly3.cedarjam.core.domain.io
import com.moly3.cedarjam.core.domain.model.FileItem
import com.moly3.cedarjam.core.domain.model.FileTreeNode
import com.moly3.cedarjam.core.domain.model.IndexFileDto
import com.moly3.cedarjam.core.domain.model.ResultWrapper
import com.moly3.cedarjam.core.domain.model.SyncStatus
import com.moly3.cedarjam.core.domain.model.UIState
import com.moly3.cedarjam.core.domain.model.bind
import com.moly3.cedarjam.core.domain.model.ensure
import com.moly3.cedarjam.core.domain.model.ensureNotNull
import com.moly3.cedarjam.core.domain.model.error.DatabaseError
import com.moly3.cedarjam.core.domain.model.fold
import com.moly3.cedarjam.core.domain.model.resultBlock
import com.moly3.cedarjam.core.domain.model.request.CreateCollectionRequest
import com.moly3.cedarjam.core.domain.model.request.CreateCollectionRowRequest
import com.moly3.cedarjam.core.domain.model.request.UpdateReviewStateRequest
import com.moly3.cedarjam.core.domain.model.request.CreateTagAnnotationRequest
import com.moly3.cedarjam.core.domain.model.request.CreateTagCollectionRowRequest
import com.moly3.cedarjam.core.domain.model.request.CreateTagToTagRequest
import com.moly3.cedarjam.core.domain.model.request.RenameDataCollectionRequest
import com.moly3.cedarjam.core.domain.model.request.EditRowCollection
import com.moly3.cedarjam.core.domain.model.request.RenameTagRequest
import com.moly3.cedarjam.core.domain.model.request.UpdateDataCollectionRequest
import com.moly3.cedarjam.core.domain.model.request.UpdateDataCollectionRowRequest
import com.moly3.cedarjam.core.domain.model.request.UpdateRowsByPdf
import com.moly3.cedarjam.core.domain.model.request.UpdateTagRequest
import com.moly3.cedarjam.core.domain.service.AppContextProvider
import com.moly3.cedarjam.core.storage.func.syncAllFiles
import com.moly3.cedarjam.core.storage.func.updateIndex
import com.moly3.cedarjam.core.storage.func.updateIndexLocal
import com.moly3.cedarjam.db.Annotation
import com.moly3.cedarjam.db.DataCollection
import com.moly3.cedarjam.db.DataCollectionRow
import com.moly3.cedarjam.db.NoteReview
import com.moly3.cedarjam.core.domain.model.NoteReviewDTO
import com.moly3.cedarjam.db.Database
import com.moly3.cedarjam.db.Tag
import com.moly3.cedarjam.db.TagAnnotation
import com.moly3.cedarjam.db.TagCollectionRow
import com.moly3.cedarjam.db.TagFileNode
import com.moly3.cedarjam.db.TagToTag
import com.moly3.cedarjam.indexdb.IndexDatabase
import com.moly3.cedarjam.indexdb.IndexFile
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlin.collections.listOf
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class, ExperimentalCoroutinesApi::class)
internal class SqlStorage(
    private val systemFilesManager: ISystemFilesManager,
    private val applicationProvider: AppContextProvider,
    private val workspaceDirectoryPath: String
) : ISqlStorage {
    private val mapContext = io.limitedParallelism(50)

    private val _dbStateFlow =
        MutableStateFlow<UIState<Database, DatabaseError>>(UIState.Loading)

    private val _indexDbStateFlow =
        MutableStateFlow<UIState<IndexDatabase, DatabaseError>>(UIState.Loading)

    private val dbFlow: Flow<Database?> = _dbStateFlow.map { uiState ->
        when (uiState) {
            is UIState.Error -> null
            is UIState.Loading -> null
            is UIState.Success -> uiState.data
        }
    }.flowOn(mapContext)

    private val indexDbFlow: Flow<IndexDatabase?> = _indexDbStateFlow.map { uiState ->
        when (uiState) {
            is UIState.Error -> null
            is UIState.Loading -> null
            is UIState.Success -> uiState.data
        }
    }

    private fun <T> runQueryOrThrow(body: (Database) -> T): T {
        val dbState = _dbStateFlow.value
        return when (val state = dbState) {
            is UIState.Error -> throw DbNotCreatedException(state.error.toString())
            UIState.Loading -> throw DbNotCreatedException("database is initialized")
            is UIState.Success -> body(dbState.data)
        }
    }

    private fun <T> runQueryOrThrowIndex(body: (IndexDatabase) -> T): T {
        val dbState = _indexDbStateFlow.value
        return when (val state = dbState) {
            is UIState.Error -> throw DbNotCreatedException(state.error.toString())
            UIState.Loading -> throw DbNotCreatedException("database is initialized")
            is UIState.Success -> body(dbState.data)
        }
    }

    private fun getDatabasePath(): String {
        if (workspaceDirectoryPath.isEmpty()) {
            throw NullPointerException("workspace for db is empty")
        }
        return pathWrapper(
            workspaceDirectoryPath,
            hiddenDirectory,
            "$sqlDatabaseName.db"
        ).pathString
    }

    private fun getIndexDatabasePath(): String {
        if (workspaceDirectoryPath.isEmpty()) {
            throw NullPointerException("workspace for db is empty")
        }
        return pathWrapper(
            workspaceDirectoryPath,
            hiddenDirectory,
            "$indexSqlDatabaseName.db"
        ).pathString
    }

    private fun getGenericSqlDriver(
        dbPath: String,
        schema: SqlSchema<QueryResult.Value<Unit>>
    ): ResultWrapper<SqlDriver, DatabaseError> {
        return resultBlock<SqlDriver, DatabaseError>(onError = { DatabaseError.Error("") }) {
            val dbPath = systemFilesManager.toAbsoluteAppPath(pathWrapper(dbPath)).pathString
            ensure(systemFilesManager.isNodeExists(dbPath)) { DatabaseError.NotExist }
            Logger.w { " ALERT" }
            Logger.w { " ALERT" }
            Logger.w { " ALERT" }
            Logger.w { "sqlite.db ${dbPath}" }
            Logger.w { " ALERT" }
            Logger.w { " ALERT" }
            Logger.w { " ALERT" }
            val sqlResult = createSqlDriver(
                applicationProvider.getApplicationContext(), dbPath,
                schema
            )
            bind(sqlResult)
        }
    }

    private fun getMainDbDriver(): ResultWrapper<SqlDriver, DatabaseError> {
        return getGenericSqlDriver(dbPath = getDatabasePath(), schema = Database.Schema)
    }

    private fun getIndexDbDriver(): ResultWrapper<SqlDriver, DatabaseError> {
        return getGenericSqlDriver(dbPath = getIndexDatabasePath(), schema = IndexDatabase.Schema)
    }

    override fun getDatabaseStatus(): Flow<UIState<Unit, DatabaseError>> {
        return _dbStateFlow.map {
            it.mapState {
                UIState.Success(Unit)
            }
        }
    }

    override suspend fun createIndexDbFiles() {
        val indexDb = getIndexDatabasePath()
        if (!systemFilesManager.isNodeExists(indexDb)) {
            systemFilesManager.createNode(
                workspacePath = "",
                isDirectory = false,
                nodePath = indexDb,
                byteArray = null,
                isMustCreate = true
            )
        }
        val indexSqlDriver = getIndexDbDriver()
        _indexDbStateFlow.emit(
            indexSqlDriver.fold(
                onFailure = { error ->
                    UIState.Error(error)
                },
                onSuccess = { driver ->
                    UIState.Success(IndexDatabase(driver))
                }
            ))
    }

    override suspend fun createDbFiles() {
        val dbPath = getDatabasePath()
        //todo if directory created with db name, need to double check
        if (!systemFilesManager.isNodeExists(dbPath)) {
            systemFilesManager.createNode(
                workspacePath = "",
                isDirectory = false,
                nodePath = dbPath,
                byteArray = null,
                isMustCreate = true
            )
        }
    }


    override suspend fun createDatabase() {
        val sqlDriver = getMainDbDriver()
        _dbStateFlow.emit(
            sqlDriver.fold(
                onFailure = { error ->
                    UIState.Error(error)
                },
                onSuccess = { driver ->
                    UIState.Success(Database(driver))
                }
            ))
        val indexSqlDriver = getIndexDbDriver()
        _indexDbStateFlow.emit(
            indexSqlDriver.fold(
                onFailure = { error ->
                    UIState.Error(error)
                },
                onSuccess = { driver ->
                    UIState.Success(IndexDatabase(driver))
                }
            ))
    }

    private var mainSqlDriver: SqlDriver? = null
    private var indexSqlDriver2: SqlDriver? = null

    override fun init() {
        val sqlDriver = getMainDbDriver()
        _dbStateFlow.value = sqlDriver.fold(
            onFailure = { error ->
                UIState.Error(error)
            },
            onSuccess = { driver ->
                mainSqlDriver = driver
                UIState.Success(Database(driver))
            }
        )
        val indexSqlDriver = getIndexDbDriver()
        _indexDbStateFlow.value = (
                indexSqlDriver.fold(
                    onFailure = { error ->
                        UIState.Error(error)
                    },
                    onSuccess = { driver ->
                        indexSqlDriver2 = driver
                        UIState.Success(IndexDatabase(driver))
                    }
                ))
    }

    override fun close() {
        mainSqlDriver?.close()
    }

    private fun <T : Any> Query<T>.mapFlowList(): Flow<List<T>> {
        return this
            .asFlow()
            .map {
                try {
                    it.executeAsList()
                } catch (exc: Exception) {
                    listOf()
                }
            }
    }

    private fun Query<Long>.mapFlowAsOneLong(): Flow<Long> {
        return this
            .asFlow()
            .map {
                it.executeAsOneOrNull() ?: 0L
            }
    }

    private fun <T : Any> Query<T>.mapFlowAsOneOrNull(): Flow<T?> {
        return this
            .asFlow()
            .map {
                try {
                    it.executeAsOneOrNull()
                } catch (exc: Exception) {
                    null
                }
            }
    }

    override fun getIndexFilesFlow(): Flow<List<IndexFile>> {
        return indexDbFlow.flatMapLatest { db ->
            if (db != null) {
                db.indexFileQueries
                    .selectAll()
                    .mapFlowList()
            } else {
                flowOf(listOf())
            }
        }
    }

    override fun getIndexFiles(): List<IndexFile> {
        return runQueryOrThrowIndex { db ->
            db.indexFileQueries.selectAll().executeAsList()
        }
    }

    override fun getTagToTagsFlow(): Flow<List<TagToTag>> {
        return dbFlow.flowOn(mapContext).flatMapLatest { db ->
            if (db != null) {
                db.tagToTagQueries
                    .selectAll()
                    .mapFlowList()
//                    .asFlow()
//                    .mapToList(mapContext)
            } else {
                flowOf(listOf())
            }
        }
    }

    override fun getTagsFlow(): Flow<List<Tag>> {
        return dbFlow.flatMapLatest { db ->
            if (db != null) {
                db.tagQueries
                    .selectAll()
                    .mapFlowList()
//                    .asFlow()
//                    .mapToList(mapContext)
            } else {
                flowOf(listOf())
            }
        }
    }

    override fun getAnnotationsFlow(): Flow<List<Annotation>> {
        return dbFlow.flatMapLatest { db ->
            if (db != null) {
                db.annotationQueries
                    .selectAll()
                    .mapFlowList()
//                    .asFlow()
//                    .mapToList(mapContext)
            } else {
                flowOf(listOf())
            }
        }
    }


    override fun getTagFlow(id: TagId): Flow<Tag?> {
        return dbFlow.flatMapLatest { db ->
            if (db != null) {
                db.tagQueries
                    .findOne(id = id.value)
                    .mapFlowAsOneOrNull()
//                    .asFlow()
//                    .mapToOneOrNull(mapContext)
            } else {
                flowOf(null)
            }
        }
    }

    override fun getTagFiles(): Flow<List<TagFileNode>> {
        return dbFlow.flatMapLatest {
            if (it != null) {
                it.tagFileNodeQueries
                    .selectAll()
                    .mapFlowList()
            } else {
                flowOf(listOf())
            }
        }
    }

    override fun getTagAnnotations(): Flow<List<TagAnnotation>> {
        return dbFlow.flatMapLatest {
            if (it != null) {
                it.tagAnnotationQueries
                    .selectAll()
                    .mapFlowList()
            } else {
                flowOf(listOf())
            }
        }
    }

    override fun getCollections(): Flow<List<DataCollection>> {
        return dbFlow.flatMapLatest {
            it?.dataCollectionQueries
                ?.selectAll()
                ?.mapFlowList() ?: flowOf(listOf())
        }
    }

    override fun getCollection(id: CollectionId): Flow<DataCollection?> {
        return dbFlow.flatMapLatest {
            it?.dataCollectionQueries
                ?.selectById(id = id.value)
                ?.mapFlowAsOneOrNull() ?: flowOf(null)
        }
    }

    override fun getTagCollectionRows(): Flow<List<TagCollectionRow>> {
        return dbFlow.flatMapLatest {
            it?.tagCollectionRowQueries
                ?.selectAll()
                ?.mapFlowList() ?: flowOf(listOf())
        }
    }

    override fun getCollectionRows(collectionId: CollectionId?): Flow<List<DataCollectionRow>> {
        return dbFlow.flatMapLatest { db ->
            if (db != null) {
                val prepare = if (collectionId != null)
                    db.dataCollectionRowQueries.selectByCollectionId(collectionId.value)
                else
                    db.dataCollectionRowQueries.selectAll()

                prepare.mapFlowList()
            } else {
                flowOf(listOf())
            }
        }
    }

    override fun getDueRows(collectionId: CollectionId, now: Long): Flow<List<DataCollectionRow>> {
        return dbFlow.flatMapLatest { db ->
            if (db != null) {
                db.dataCollectionRowQueries
                    .getDueRows(collectionId = collectionId.value, now = now)
                    .mapFlowList()
            } else {
                flowOf(listOf())
            }
        }
    }

    override fun getCompletedCount(): Flow<Long> {
        return dbFlow.flatMapLatest {
            it?.dataCollectionRowQueries?.getCompletedCount()?.mapFlowAsOneLong() ?: flowOf(0L)
        }
    }

    override fun getCompletedSince(since: Long): Flow<Long> {
        return dbFlow.flatMapLatest {
            it?.dataCollectionRowQueries?.getCompletedSince(since)?.mapFlowAsOneLong() ?: flowOf(0L)
        }
    }

    override fun getDueCountAll(now: Long): Flow<Long> {
        return dbFlow.flatMapLatest {
            it?.dataCollectionRowQueries?.getDueCountAll(now)?.mapFlowAsOneLong() ?: flowOf(0L)
        }
    }

    override fun getTotalPoints(): Flow<Long> {
        return dbFlow.flatMapLatest {
            it?.dataCollectionRowQueries?.getTotalPoints()?.mapFlowAsOneLong() ?: flowOf(0L)
        }
    }

    override fun getCollectionRowsByFileRelativePath(relativePath: String): Flow<List<DataCollectionRow>> {
        return dbFlow.flatMapLatest { db ->
            if (db != null) {
                val prepare = db.dataCollectionRowQueries
                    .selectByFileRelativePath(relativePath)
                prepare.mapFlowList()
            } else {
                flowOf(listOf())
            }
        }
    }

    override fun getCollectionRowsCount(
        collectionId: CollectionId?,
        query: String?,
        completed: Long?,
        tagId: Long?
    ): Flow<Long> {
        return dbFlow.flatMapLatest {
            it?.dataCollectionRowQueries
                ?.let { queries ->
                    if (collectionId != null) {
                        if (query.isNullOrEmpty() && completed == null && tagId == null) {
                            queries.getCountByCollectionId(collectionId.value)
                        } else {
                            queries.getSearchCountByCollectionId(
                                id = collectionId.value,
                                query = query,
                                completed = completed,
                                tagId = tagId
                            )
                        }
                    } else {
                        queries.getCount()
                    }
                }
                ?.mapFlowAsOneLong() ?: flowOf(0L)
        }
    }

    override fun getCollectionRowsPaginated(
        offset: Long,
        pageSize: Long,
        collectionId: CollectionId,
        query: String?,
        completed: Long?,
        tagId: Long?
    ): Flow<List<DataCollectionRow>> {
        return dbFlow.flatMapLatest { db ->
            if (db != null) {
                if (query.isNullOrEmpty() && completed == null && tagId == null) {
                    db.dataCollectionRowQueries
                        .getPaginatedItemsByCollectionId(
                            id = collectionId.value,
                            pageSize = pageSize,
                            offset = offset
                        )
                        .mapFlowList()
                } else {
                    db.dataCollectionRowQueries
                        .searchPaginatedItemsByCollectionId(
                            id = collectionId.value,
                            pageSize = pageSize,
                            offset = offset,
                            query = query,
                            completed = completed,
                            tagId = tagId
                        )
                        .mapFlowList()
                }
            } else {
                flowOf(listOf())
            }
        }
    }

    override fun getCollectionRow(rowId: RowId): Flow<DataCollectionRow?> {
        return dbFlow.flatMapLatest {
            if (it != null) {
                it.dataCollectionRowQueries
                    .selectById(id = rowId.value)
                    .mapFlowAsOneOrNull()
//                    .asFlow()
//                    .mapToOneOrNull(mapContext)
            } else {
                flowOf(null)
            }
        }
    }

    override fun updateIndexFilesLocal(localNodes: List<FileTreeNode>): ResultWrapper<Unit, String> {
        return runQueryOrThrowIndex { db ->
            resultBlock {
                updateIndexLocal(
                    localNodes,
                    db
                )
            }
        }
    }

    override fun syncAllFiles(specificIndexes: List<IndexFileDto>): ResultWrapper<Unit, String> {
        return runQueryOrThrowIndex { db ->
            resultBlock {
                syncAllFiles(dbHelper = db, specificIndexes = specificIndexes)
            }
        }
    }

    override fun updateIndexFiles(
        localNodes: List<FileTreeNode>,
        serverNodes: List<FileItem>
    ): ResultWrapper<Unit, String> {
        return runQueryOrThrowIndex { db ->
            resultBlock {
                updateIndex(
                    localNodes,
                    serverNodes,
                    db
                )
            }
        }
    }

    override fun syncDirtyFiles(list: List<IndexFileDto>): ResultWrapper<Unit, String> {
        return runQueryOrThrowIndex { db ->
            resultBlock {
                db.indexFileQueries.selectAll().executeAsList().map {
                    val found = list.firstOrNull { b -> b.relativePath == it.relativePath }
                    if (found != null) {
                        db.indexFileQueries.updateLastSyncHash(
                            relativePath = found.relativePath,
                            lastSyncedHash = found.contentHash,
                            serverSyncStatus = 0L
                        )
                    }
                }
                Unit
            }
        }
    }


    override fun deleteIndexFiles(list: List<String>): ResultWrapper<Unit, String> {
        return runQueryOrThrowIndex { db ->
            resultBlock {
                db.indexFileQueries.transaction {
                    for (item in list) {
                        db.indexFileQueries.deleteItem(item)
                    }
                }
            }
        }
    }

    override fun syncIndexDeletedFiles(list: Map<String, IndexFileDto>): ResultWrapper<Unit, String> {
        return runQueryOrThrowIndex { db ->
            resultBlock {
                db.indexFileQueries.transaction {
                    for (item in list) {
                        db.indexFileQueries.insertItem(
                            relativePath = item.key,
                            contentHash = item.value.contentHash,
                            modifiedTime = item.value.modifiedTime,
                            size = item.value.size,
                            lastSyncedHash = item.value.lastSyncedHash,
                            serverSyncStatus = SyncStatus.DELETED.code,
                            isDirectory = if (item.value.isDirectory) 1L else 0L
                        )
                    }
                }
            }
        }
    }

    override fun createAnnotation(annotation: Annotation): ResultWrapper<AnnotationId, String> {
        return runQueryOrThrow { db ->
            resultBlock {
                db.annotationQueries.transactionWithResult() {
                    db.annotationQueries.insertNew(annotation)
                    AnnotationId(db.annotationQueries.lastInsertId().executeAsOne())
                }
            }
        }
    }

    override fun setFilesAsSynced(
        paths: List<String>,
        serverNodes: List<FileItem>
    ): ResultWrapper<Unit, String> {
        return runQueryOrThrowIndex { db ->
            resultBlock {
                com.moly3.cedarjam.core.storage.func.setFilesAsSynced(
                    paths,
                    serverNodes,
                    db,
                )
            }
        }
    }

    override fun mergeDatabaseFile(incomingDbPath: String): ResultWrapper<Int, String> {
        return resultBlock(onError = { it.message ?: "merge failed" }) {
            val local = bind(getMainDb())
            val incomingDriver = when (
                val r = getGenericSqlDriver(dbPath = incomingDbPath, schema = Database.Schema)
            ) {
                is ResultWrapper.Error -> raise(r.error.toString())
                is ResultWrapper.Success -> r.value
            }
            try {
                val incoming = Database(incomingDriver)
                com.moly3.cedarjam.core.storage.func.mergeMainDatabase(local = local, incoming = incoming)
            } finally {
                incomingDriver.close()
            }
        }
    }

    private fun getMainDb(): ResultWrapper<Database, String> {
        return when (val state = _dbStateFlow.value) {
            is UIState.Error -> ResultWrapper.Error(state.error.toString())
            UIState.Loading -> ResultWrapper.Error("database is not initialized")
            is UIState.Success -> ResultWrapper.Success(state.data)
        }
    }

    override fun createCollection(request: CreateCollectionRequest): ResultWrapper<CollectionId, String> {
        return runQueryOrThrow { db ->
            resultBlock {
                val db = db.transactionWithResult {
                    db.dataCollectionQueries.insertObject(
                        DataCollection(
                            id = 0L,
                            name = request.name,
                            viewType = 0,
                            createdTime = request.createdTime,
                            modifiedTime = request.createdTime,
                            language = null,
                            uuid = newUuid(),
                            srsEnabled = 0L,
                        )
                    )
                    val id = db.dataCollectionQueries.lastInsertId().executeAsOneOrNull()
                    id!!
                }
                CollectionId(db)
            }
        }
    }

    override fun createRow(request: CreateCollectionRowRequest): ResultWrapper<RowId, String> {
        return runQueryOrThrow { db ->
            db.transactionWithResult {
                resultBlock {
                    ensure(request.name.isNotEmpty()) { "collection row - name is empty" }

                    val existedRows = db.dataCollectionRowQueries.searchByCollectionId(
                        name = request.name,
                        collectionId = request.collectionId.value
                    ).executeAsOne()
                    ensure(existedRows == 0L) { "row with this name is exists" }

                    db.dataCollectionRowQueries.insertObject(
                        DataCollectionRow = DataCollectionRow(
                            id = 0L,
                            name = request.name,
                            collectionId = request.collectionId.value,
                            createdTime = request.createdTime,
                            modifiedTime = request.createdTime,
                            currentProgress = request.currentProgress,
                            progressMax = request.progressMax,
                            webLink = request.webLink,
                            fileRelativePath = request.fileRelativePath,
                            imgRelativePath = request.imgRelativePath,
                            translation = request.translation,
                            exampleSentence = request.exampleSentence,
                            pronunciation = request.pronunciation,
                            partOfSpeech = null,
                            gender = null,
                            isCompleted = if (request.isCompleted) 1L else 0L,
                            points = 0,
                            nextReviewTime = null,
                            intervalDays = null,
                            easeFactor = null,
                            reviewCount = null,
                            lapses = null,
                            lastReviewedTime = null,
                            uuid = newUuid()
                        )
                    )
                    RowId(db.dataCollectionRowQueries.lastInsertId().executeAsOne())
                }
            }
        }
    }

    override fun createTag(tag: Tag): ResultWrapper<TagId, String> {
        return runQueryOrThrow { db ->
            resultBlock {
                db.transactionWithResult {
                    val foundTag = db.tagQueries.search(tag.name).executeAsList()
                    ensure(foundTag.isEmpty()) { "there is already tag with this name: ${tag.name}" }
                    db.tagQueries.insertObject(tag)
                    val tagId = db.tagQueries.lastInsertId().executeAsOneOrNull()
                    ensureNotNull(tagId) { "tag id is null" }
                    TagId(tagId!!)
                }
            }
        }
    }

    override fun updateTag(request: UpdateTagRequest): ResultWrapper<Unit, String> {
        return runQueryOrThrow { db ->
            resultBlock {
                val foundTagId = db.tagQueries.findOneForId(request.id.value).executeAsOneOrNull()
                ensureNotNull(foundTagId) { "when updating tag. tag is not exists (id: ${foundTagId})" }
                db.tagQueries.update(
                    id = request.id.value,
                    color = request.color.toHexString(),
                    modifiedTime = request.modifiedTime
                )
                Unit
            }
        }
    }

    override fun createTagAnnotation(request: CreateTagAnnotationRequest): ResultWrapper<TagAnnotationId, String> {
        return runQueryOrThrow { db ->
            resultBlock {
                db.transactionWithResult {
//                    val tags =
//                        db.tagToTagQueries.search(request.tagId, request.tag2Id).executeAsList()
//                    ensure(tags.isEmpty()) { "" }

                    db.tagAnnotationQueries.insertObject(
                        TagAnnotation(
                            id = 1L,
                            tagId = request.tagId.value,
                            annotationId = request.annotationId.value,
                            createdTime = request.createdTime,
                            uuid = newUuid()
                        )
                    )
                    val tagId = db.tagAnnotationQueries.lastInsertId().executeAsOneOrNull()
                    TagAnnotationId(tagId!!)
                }
            }
        }
    }

    override fun createTagToTag(request: CreateTagToTagRequest): ResultWrapper<TagToTagId, String> {
        return runQueryOrThrow { db ->
            resultBlock {
                db.transactionWithResult {
                    val tags =
                        db.tagToTagQueries.search(request.tagId.value, request.tag2Id.value)
                            .executeAsList()
                    ensure(tags.isEmpty()) { "" }

                    db.tagToTagQueries.insertObject(
                        TagToTag(
                            id = 1L,
                            firstTagId = request.tagId.value,
                            secondTagId = request.tag2Id.value,
                            createdTime = request.createdTime,
                            uuid = newUuid()
                        )
                    )
                    val tagId = db.tagToTagQueries.lastInsertId().executeAsOneOrNull()
                    TagToTagId(tagId!!)
                }
            }
        }
    }

    override fun addTagLink(relativePath: String, tagId: TagId) {
        runQueryOrThrow { db ->
            db.tagFileNodeQueries.insertObject(
                TagFileNode(
                    id = 1L,
                    tagId = tagId.value,
                    fileNodeRelativePath = relativePath,
                    createdTime = nowInMs(),
                    uuid = newUuid()
                )
            )
        }
    }

    override fun createTagCollectionRow(request: CreateTagCollectionRowRequest): ResultWrapper<TagRowId, String> {
        return runQueryOrThrow { db ->
            resultBlock {
                db.transactionWithResult {
                    db.tagCollectionRowQueries.insertObject(
                        TagCollectionRow(
                            id = 0L,
                            tagId = request.tagId.value,
                            rowId = request.rowId.value,
                            createdTime = request.createdTime,
                            uuid = newUuid()
                        )
                    )
                    val tagId = db.tagCollectionRowQueries.lastInsertId().executeAsOneOrNull()
                    TagRowId(tagId!!)
                }
            }
        }
    }

    override fun renameTag(request: RenameTagRequest) {
        runQueryOrThrow { db ->
            val found = db.tagQueries.search(request.newName).executeAsOneOrNull()
            if (found != null) {

            } else {
                db.tagQueries.rename(
                    id = request.id.value,
                    newName = request.newName,
                    modifiedTime = request.modifiedTime
                )
            }

        }
    }


    override fun renameFileNode(oldRelativePath: String, newRelativePath: String) {
        runQueryOrThrow { db ->
            db.transaction {
                db.dataCollectionRowQueries.updateFile(
                    oldFileRelativePath = oldRelativePath,
                    newFileRelativePath = newRelativePath
                )
                db.dataCollectionRowQueries.updateImg(
                    oldFileRelativePath = oldRelativePath,
                    newFileRelativePath = newRelativePath
                )
                db.tagFileNodeQueries.updateFile(
                    oldFileRelativePath = oldRelativePath,
                    newFileRelativePath = newRelativePath
                )
                val all = db.annotationQueries.selectAll().executeAsList()
                val physicalFounds =
                    all.filter { d -> d.dataPath.normalizeText() == oldRelativePath.normalizeText() }

                for (item in physicalFounds) {
                    db.annotationQueries.updateDataPathById(
                        newFileRelativePath = newRelativePath.normalizeText(),
                        id = item.id
                    )
                }
            }
        }
    }

    override fun editRow(request: EditRowCollection) {
        runQueryOrThrow { db ->
            val t = request.editRowFields.translation
            println("PARAM: translation = '$t' (isNull=${t == null})")

            val before = db.dataCollectionRowQueries.selectById(request.rowId.value).executeAsOne()
            println("BEFORE: id=${before.id}, translation='${before.translation}', modifiedTime=${before.modifiedTime}")

            db.dataCollectionRowQueries.updatePartial(
                id = request.rowId.value,
                name = request.editRowFields.name,
                translation = request.editRowFields.translation,
                pronunciation = request.editRowFields.pronunciation,
                exampleSentence = request.editRowFields.exampleSentence,
                fileRelativePath = request.editRowFields.fileRelativePath,
                imgRelativePath = request.editRowFields.imgRelativePath,
                webLink = request.editRowFields.webLink,
                points = request.editRowFields.points,
                modifiedTime = request.modifiedTime,
            )

            val after = db.dataCollectionRowQueries.selectById(request.rowId.value).executeAsOne()
            println("AFTER:  id=${after.id}, translation='${after.translation}', modifiedTime=${after.modifiedTime}")
        }

    }

    override fun renameCollection(request: RenameDataCollectionRequest) {
        runQueryOrThrow { db ->
            db.dataCollectionQueries.rename(
                id = request.id.value,
                newName = request.newName,
                modifiedTime = request.modifiedTime
            )
        }
    }

    override fun updateCollection(request: UpdateDataCollectionRequest) {
        runQueryOrThrow { db ->
            db.dataCollectionQueries.updateViewType(
                viewType = request.viewType.num,
                modifiedTime = request.modifiedTime,
                id = request.id.value
            )
        }
    }

    override fun updateCollectionLanguage(id: CollectionId, language: String?, modifiedTime: Long) {
        runQueryOrThrow { db ->
            db.dataCollectionQueries.updateLanguage(
                language = language,
                modifiedTime = modifiedTime,
                id = id.value
            )
        }
    }

    override fun updateCollectionSrsEnabled(id: CollectionId, enabled: Boolean, modifiedTime: Long) {
        runQueryOrThrow { db ->
            db.dataCollectionQueries.updateSrsEnabled(
                srsEnabled = if (enabled) 1L else 0L,
                modifiedTime = modifiedTime,
                id = id.value
            )
        }
    }

    override fun getNoteReview(relativePath: String): Flow<NoteReview?> {
        return dbFlow.flatMapLatest {
            it?.noteReviewQueries
                ?.selectByPath(relativePath = relativePath)
                ?.mapFlowAsOneOrNull() ?: flowOf(null)
        }
    }

    override fun upsertNoteReview(review: NoteReviewDTO, modifiedTime: Long) {
        runQueryOrThrow { db ->
            db.noteReviewQueries.upsert(
                relativePath = review.relativePath,
                nextReviewTime = review.nextReviewTime,
                intervalDays = review.intervalDays,
                easeFactor = review.easeFactor,
                reviewCount = review.reviewCount,
                lapses = review.lapses,
                lastReviewedTime = review.lastReviewedTime,
                modifiedTime = modifiedTime,
            )
        }
    }

    override fun updateCollectionRow(request: UpdateDataCollectionRowRequest) {
        runQueryOrThrow { db ->
            db.dataCollectionRowQueries.updateObject(
                id = request.id.value,
                currentProgress = request.currentProgress,
                progressMax = request.progressMax,
                webLink = request.webLink,
                fileRelativePath = request.fileRelativePath,
                imgRelativePath = request.imgRelativePath,
                isCompleted = if (request.isCompleted) 1L else 0L,

                translation = request.translation,
                exampleSentence = request.exampleSentence,
                pronunciation = request.pronunciation,
                partOfSpeech = request.partOfSpeech,
                gender = request.gender,
                points = request.points,

                modifiedTime = request.modifiedTime,
            )
        }
    }

    override fun updateRowsForPdf(request: UpdateRowsByPdf) {
        runQueryOrThrow { db ->
            db.dataCollectionRowQueries.updateProgressByPdf(
                fileRelativePath = request.relativePath.normalizeText(),
                currentProgress = request.newPage.toDouble(),
                modifiedTime = nowInMs()
            )
        }
    }

    override fun updateReviewState(request: UpdateReviewStateRequest) {
        runQueryOrThrow { db ->
            db.dataCollectionRowQueries.updateReviewState(
                id = request.id.value,
                nextReviewTime = request.nextReviewTime,
                intervalDays = request.intervalDays,
                easeFactor = request.easeFactor,
                reviewCount = request.reviewCount,
                lapses = request.lapses,
                lastReviewedTime = request.lastReviewedTime,
                modifiedTime = nowInMs(),
            )
        }
    }

    override fun deleteTag(id: TagId) {
        runQueryOrThrow { db ->
            db.tagQueries.delete(id = id.value)
        }
    }

    override fun deleteTagLink(id: TagLinkId) {
        runQueryOrThrow { db ->
            db.tagFileNodeQueries.delete(id = id.value)
        }
    }

    override fun deleteCollectionRow(id: RowId) {
        runQueryOrThrow { db ->
            db.dataCollectionRowQueries.delete(id = id.value)
        }
    }

    override fun deleteCollection(id: CollectionId) {
        runQueryOrThrow { db ->
            db.dataCollectionQueries.delete(id = id.value)
        }
    }

    override fun deleteAnnotation(id: AnnotationId) {
        runQueryOrThrow { db ->
            db.annotationQueries.delete(id = id.value)
        }
    }

    override fun deleteTagToTag(id: TagToTagId) {
        runQueryOrThrow { db ->
            db.tagToTagQueries.delete(id = id.value)
        }
    }

    override fun deleteTagCollectionRow(id: TagRowId) {
        runQueryOrThrow { db ->
            db.tagCollectionRowQueries.delete(id = id.value)
        }
    }

    override fun deleteTagAnnotation(id: TagAnnotationId) {
        runQueryOrThrow { db ->
            db.tagAnnotationQueries.delete(id = id.value)
        }
    }
}