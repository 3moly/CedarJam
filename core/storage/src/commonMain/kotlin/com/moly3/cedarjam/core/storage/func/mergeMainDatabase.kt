package com.moly3.cedarjam.core.storage.func

import com.moly3.cedarjam.db.Database

/**
 * Row-level merge of an [incoming] main database (downloaded from the server / another device) into
 * the [local] one. Rows are keyed on the stable `uuid` column (see migrations/11.sqm), NOT the local
 * AUTOINCREMENT `id`, because ids are not stable across devices.
 *
 * Strategy per table (processed parent → child so foreign keys resolve):
 *  - Match by `uuid`.
 *  - If the incoming row is new locally → insert it (a fresh local id is assigned) and remember the
 *    `uuid → newLocalId` mapping so child tables can remap their foreign keys.
 *  - If it already exists locally → last-write-wins by `modifiedTime` (mutable tables only). Link
 *    tables (only `createdTime`, immutable) are insert-only.
 *  - Foreign keys are translated incomingLocalId → uuid → localId.
 *
 * Deletions do not propagate (no tombstones): the merge is a union that errs toward keeping data.
 *
 * @return the number of rows inserted or updated. Zero means the databases already agree (used by the
 *   sync layer to avoid a pointless re-upload and converge).
 */
fun mergeMainDatabase(local: Database, incoming: Database): Int {
    var changed = 0

    local.transaction {
        // ---- DataCollection (root) ----
        val collUuidToLocalId = HashMap<String, Long>()
        run {
            val localRows = local.dataCollectionQueries.selectAll().executeAsList()
            localRows.forEach { collUuidToLocalId[it.uuid] = it.id }
            val localByUuid = localRows.associateBy { it.uuid }
            for (inc in incoming.dataCollectionQueries.selectAll().executeAsList()) {
                if (inc.uuid.isBlank()) continue
                val localRow = localByUuid[inc.uuid]
                if (localRow == null) {
                    local.dataCollectionQueries.insertObject(inc.copy(id = 0L))
                    collUuidToLocalId[inc.uuid] = local.dataCollectionQueries.lastInsertId().executeAsOne()
                    changed++
                } else if (inc.modifiedTime > localRow.modifiedTime) {
                    local.dataCollectionQueries.mergeUpdateByUuid(
                        name = inc.name,
                        viewType = inc.viewType,
                        createdTime = inc.createdTime,
                        modifiedTime = inc.modifiedTime,
                        language = inc.language,
                        srsEnabled = inc.srsEnabled,
                        uuid = inc.uuid,
                    )
                    changed++
                }
            }
        }

        // ---- DataCollectionRow (FK: collectionId -> DataCollection) ----
        val rowUuidToLocalId = HashMap<String, Long>()
        run {
            val incCollIdToUuid = incoming.dataCollectionQueries.selectAll()
                .executeAsList().associate { it.id to it.uuid }
            val localRows = local.dataCollectionRowQueries.selectAll().executeAsList()
            localRows.forEach { rowUuidToLocalId[it.uuid] = it.id }
            val localByUuid = localRows.associateBy { it.uuid }
            for (inc in incoming.dataCollectionRowQueries.selectAll().executeAsList()) {
                if (inc.uuid.isBlank()) continue
                val localCollId = remapRequired(inc.collectionId, incCollIdToUuid, collUuidToLocalId)
                    ?: continue // parent collection missing — skip rather than orphan
                val localRow = localByUuid[inc.uuid]
                if (localRow == null) {
                    local.dataCollectionRowQueries.insertObject(inc.copy(id = 0L, collectionId = localCollId))
                    rowUuidToLocalId[inc.uuid] = local.dataCollectionRowQueries.lastInsertId().executeAsOne()
                    changed++
                } else if (inc.modifiedTime > localRow.modifiedTime) {
                    local.dataCollectionRowQueries.mergeUpdateByUuid(
                        name = inc.name,
                        currentProgress = inc.currentProgress,
                        progressMax = inc.progressMax,
                        webLink = inc.webLink,
                        isCompleted = inc.isCompleted,
                        translation = inc.translation,
                        exampleSentence = inc.exampleSentence,
                        pronunciation = inc.pronunciation,
                        partOfSpeech = inc.partOfSpeech,
                        gender = inc.gender,
                        createdTime = inc.createdTime,
                        modifiedTime = inc.modifiedTime,
                        points = inc.points,
                        nextReviewTime = inc.nextReviewTime,
                        intervalDays = inc.intervalDays,
                        easeFactor = inc.easeFactor,
                        reviewCount = inc.reviewCount,
                        lapses = inc.lapses,
                        lastReviewedTime = inc.lastReviewedTime,
                        collectionId = localCollId,
                        fileRelativePath = inc.fileRelativePath,
                        imgRelativePath = inc.imgRelativePath,
                        uuid = inc.uuid,
                    )
                    changed++
                }
            }
        }

        // ---- Annotation (FK: rowId -> DataCollectionRow, nullable) ----
        val annUuidToLocalId = HashMap<String, Long>()
        run {
            val incRowIdToUuid = incoming.dataCollectionRowQueries.selectAll()
                .executeAsList().associate { it.id to it.uuid }
            val localRows = local.annotationQueries.selectAll().executeAsList()
            localRows.forEach { annUuidToLocalId[it.uuid] = it.id }
            val localByUuid = localRows.associateBy { it.uuid }
            for (inc in incoming.annotationQueries.selectAll().executeAsList()) {
                if (inc.uuid.isBlank()) continue
                val localRowId = remapNullable(inc.rowId, incRowIdToUuid, rowUuidToLocalId)
                val localRow = localByUuid[inc.uuid]
                if (localRow == null) {
                    local.annotationQueries.insertNew(inc.copy(id = 0L, rowId = localRowId))
                    annUuidToLocalId[inc.uuid] = local.annotationQueries.lastInsertId().executeAsOne()
                    changed++
                } else if (inc.modifiedTime > localRow.modifiedTime) {
                    local.annotationQueries.mergeUpdateByUuid(
                        dataPath = inc.dataPath,
                        dataPoint = inc.dataPoint,
                        description = inc.description,
                        createdTime = inc.createdTime,
                        modifiedTime = inc.modifiedTime,
                        posX = inc.posX,
                        posY = inc.posY,
                        width = inc.width,
                        height = inc.height,
                        rowId = localRowId,
                        uuid = inc.uuid,
                    )
                    changed++
                }
            }
        }

        // ---- Tag (root) ----
        val tagUuidToLocalId = HashMap<String, Long>()
        run {
            val localRows = local.tagQueries.selectAll().executeAsList()
            localRows.forEach { tagUuidToLocalId[it.uuid] = it.id }
            val localByUuid = localRows.associateBy { it.uuid }
            for (inc in incoming.tagQueries.selectAll().executeAsList()) {
                if (inc.uuid.isBlank()) continue
                val localRow = localByUuid[inc.uuid]
                if (localRow == null) {
                    local.tagQueries.insertObject(inc.copy(id = 0L))
                    tagUuidToLocalId[inc.uuid] = local.tagQueries.lastInsertId().executeAsOne()
                    changed++
                } else if (inc.modifiedTime > localRow.modifiedTime) {
                    local.tagQueries.mergeUpdateByUuid(
                        name = inc.name,
                        color = inc.color,
                        description = inc.description,
                        modifiedTime = inc.modifiedTime,
                        createdTime = inc.createdTime,
                        uuid = inc.uuid,
                    )
                    changed++
                }
            }
        }

        // ---- Link tables (immutable: insert-only by uuid, remap FKs) ----
        val incTagIdToUuid = incoming.tagQueries.selectAll()
            .executeAsList().associate { it.id to it.uuid }
        val incRowIdToUuid = incoming.dataCollectionRowQueries.selectAll()
            .executeAsList().associate { it.id to it.uuid }
        val incAnnIdToUuid = incoming.annotationQueries.selectAll()
            .executeAsList().associate { it.id to it.uuid }

        // TagToTag (FK: firstTagId, secondTagId -> Tag)
        run {
            val localUuids = local.tagToTagQueries.selectAll().executeAsList().mapTo(HashSet()) { it.uuid }
            for (inc in incoming.tagToTagQueries.selectAll().executeAsList()) {
                if (inc.uuid.isBlank() || inc.uuid in localUuids) continue
                val first = remapRequired(inc.firstTagId, incTagIdToUuid, tagUuidToLocalId) ?: continue
                val second = remapRequired(inc.secondTagId, incTagIdToUuid, tagUuidToLocalId) ?: continue
                local.tagToTagQueries.insertObject(inc.copy(id = 0L, firstTagId = first, secondTagId = second))
                changed++
            }
        }

        // TagCollectionRow (FK: tagId -> Tag, rowId -> DataCollectionRow)
        run {
            val localUuids = local.tagCollectionRowQueries.selectAll().executeAsList().mapTo(HashSet()) { it.uuid }
            for (inc in incoming.tagCollectionRowQueries.selectAll().executeAsList()) {
                if (inc.uuid.isBlank() || inc.uuid in localUuids) continue
                val tagId = remapRequired(inc.tagId, incTagIdToUuid, tagUuidToLocalId) ?: continue
                val rowId = remapRequired(inc.rowId, incRowIdToUuid, rowUuidToLocalId) ?: continue
                local.tagCollectionRowQueries.insertObject(inc.copy(id = 0L, tagId = tagId, rowId = rowId))
                changed++
            }
        }

        // TagFileNode (FK: tagId -> Tag)
        run {
            val localUuids = local.tagFileNodeQueries.selectAll().executeAsList().mapTo(HashSet()) { it.uuid }
            for (inc in incoming.tagFileNodeQueries.selectAll().executeAsList()) {
                if (inc.uuid.isBlank() || inc.uuid in localUuids) continue
                val tagId = remapRequired(inc.tagId, incTagIdToUuid, tagUuidToLocalId) ?: continue
                local.tagFileNodeQueries.insertObject(inc.copy(id = 0L, tagId = tagId))
                changed++
            }
        }

        // TagAnnotation (FK: tagId -> Tag, annotationId -> Annotation)
        run {
            val localUuids = local.tagAnnotationQueries.selectAll().executeAsList().mapTo(HashSet()) { it.uuid }
            for (inc in incoming.tagAnnotationQueries.selectAll().executeAsList()) {
                if (inc.uuid.isBlank() || inc.uuid in localUuids) continue
                val tagId = remapRequired(inc.tagId, incTagIdToUuid, tagUuidToLocalId) ?: continue
                val annId = remapRequired(inc.annotationId, incAnnIdToUuid, annUuidToLocalId) ?: continue
                local.tagAnnotationQueries.insertObject(inc.copy(id = 0L, tagId = tagId, annotationId = annId))
                changed++
            }
        }

        // ---- NoteReview (natural key: relativePath, last-write-wins) ----
        run {
            val localByPath = local.noteReviewQueries.selectAll().executeAsList().associateBy { it.relativePath }
            for (inc in incoming.noteReviewQueries.selectAll().executeAsList()) {
                val localRow = localByPath[inc.relativePath]
                if (localRow == null || inc.modifiedTime > localRow.modifiedTime) {
                    local.noteReviewQueries.upsert(
                        relativePath = inc.relativePath,
                        nextReviewTime = inc.nextReviewTime,
                        intervalDays = inc.intervalDays,
                        easeFactor = inc.easeFactor,
                        reviewCount = inc.reviewCount,
                        lapses = inc.lapses,
                        lastReviewedTime = inc.lastReviewedTime,
                        modifiedTime = inc.modifiedTime,
                    )
                    changed++
                }
            }
        }
    }

    return changed
}

/** incomingLocalId → uuid → localId. Returns null if the foreign target can't be resolved. */
private fun remapRequired(
    incomingFkId: Long,
    incIdToUuid: Map<Long, String>,
    uuidToLocalId: Map<String, Long>,
): Long? {
    val uuid = incIdToUuid[incomingFkId] ?: return null
    return uuidToLocalId[uuid]
}

/** Nullable variant: null FK stays null; an unresolved non-null FK also becomes null. */
private fun remapNullable(
    incomingFkId: Long?,
    incIdToUuid: Map<Long, String>,
    uuidToLocalId: Map<String, Long>,
): Long? {
    if (incomingFkId == null) return null
    val uuid = incIdToUuid[incomingFkId] ?: return null
    return uuidToLocalId[uuid]
}
