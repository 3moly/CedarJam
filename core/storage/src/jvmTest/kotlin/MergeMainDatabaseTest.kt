import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.moly3.cedarjam.core.storage.func.mergeMainDatabase
import com.moly3.cedarjam.db.Database
import com.moly3.cedarjam.db.DataCollection
import com.moly3.cedarjam.db.DataCollectionRow
import com.moly3.cedarjam.db.Tag
import com.moly3.cedarjam.db.TagCollectionRow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Correctness of the uuid-keyed row-level merge ([mergeMainDatabase]):
 * union of rows, last-write-wins by modifiedTime, foreign-key remapping through uuids, and that a
 * second merge is a no-op (convergence).
 */
class MergeMainDatabaseTest {

    private fun freshDb(): Database {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        Database.Schema.create(driver)
        return Database(driver)
    }

    private fun emptyRow(
        uuid: String,
        name: String,
        collectionId: Long,
        modifiedTime: Long,
    ) = DataCollectionRow(
        id = 0L,
        name = name,
        currentProgress = null,
        progressMax = null,
        webLink = null,
        isCompleted = null,
        translation = null,
        exampleSentence = null,
        pronunciation = null,
        partOfSpeech = null,
        gender = null,
        createdTime = modifiedTime,
        modifiedTime = modifiedTime,
        points = null,
        nextReviewTime = null,
        intervalDays = null,
        easeFactor = null,
        reviewCount = null,
        lapses = null,
        lastReviewedTime = null,
        collectionId = collectionId,
        fileRelativePath = null,
        imgRelativePath = null,
        uuid = uuid,
    )

    private fun Database.collId(uuid: String): Long =
        dataCollectionQueries.selectAll().executeAsList().first { it.uuid == uuid }.id

    private fun Database.rowId(uuid: String): Long =
        dataCollectionRowQueries.selectAll().executeAsList().first { it.uuid == uuid }.id

    @Test
    fun merge_unions_rows_resolves_lww_and_remaps_fks() {
        val local = freshDb()
        val incoming = freshDb()

        // --- LOCAL ---
        local.tagQueries.insertObject(
            Tag(id = 0, name = "alpha", color = "#fff", description = "", modifiedTime = 100, createdTime = 100, uuid = "u-tag-1")
        )
        local.dataCollectionQueries.insertObject(
            DataCollection(id = 0, name = "ColA", viewType = 0, createdTime = 100, modifiedTime = 100, language = null, uuid = "u-col-1", srsEnabled = 0)
        )
        local.dataCollectionRowQueries.insertObject(emptyRow("u-row-1", "word1", local.collId("u-col-1"), 100))

        // --- INCOMING (divergent) ---
        // u-tag-1 edited & newer -> should win on local
        incoming.tagQueries.insertObject(
            Tag(id = 0, name = "alpha-edited", color = "#000", description = "", modifiedTime = 200, createdTime = 100, uuid = "u-tag-1")
        )
        // new tag
        incoming.tagQueries.insertObject(
            Tag(id = 0, name = "beta", color = "#abc", description = "", modifiedTime = 50, createdTime = 50, uuid = "u-tag-2")
        )
        // same collection as local (no change)
        incoming.dataCollectionQueries.insertObject(
            DataCollection(id = 0, name = "ColA", viewType = 0, createdTime = 100, modifiedTime = 100, language = null, uuid = "u-col-1", srsEnabled = 0)
        )
        // brand-new collection + a child row of it (FK remap target)
        incoming.dataCollectionQueries.insertObject(
            DataCollection(id = 0, name = "ColB", viewType = 0, createdTime = 300, modifiedTime = 300, language = null, uuid = "u-col-2", srsEnabled = 0)
        )
        incoming.dataCollectionRowQueries.insertObject(emptyRow("u-row-2", "word2", incoming.collId("u-col-2"), 300))
        // link table referencing the new tag + new row (FKs must remap to fresh local ids)
        incoming.tagCollectionRowQueries.insertObject(
            TagCollectionRow(
                id = 0,
                createdTime = 300,
                tagId = incoming.tagQueries.selectAll().executeAsList().first { it.uuid == "u-tag-2" }.id,
                rowId = incoming.rowId("u-row-2"),
                uuid = "u-tcr-1",
            )
        )

        val changed = mergeMainDatabase(local, incoming)
        assertTrue(changed > 0, "merge should report changes")

        // LWW: u-tag-1 took the newer incoming value
        val tag1 = local.tagQueries.selectAll().executeAsList().first { it.uuid == "u-tag-1" }
        assertEquals("alpha-edited", tag1.name)
        assertEquals(200, tag1.modifiedTime)

        // new rows unioned in
        assertNotNull(local.tagQueries.selectAll().executeAsList().firstOrNull { it.uuid == "u-tag-2" })
        assertNotNull(local.dataCollectionQueries.selectAll().executeAsList().firstOrNull { it.uuid == "u-col-2" })

        // local-only row preserved
        assertNotNull(local.dataCollectionRowQueries.selectAll().executeAsList().firstOrNull { it.uuid == "u-row-1" })

        // FK remap: u-row-2.collectionId points at the LOCAL id of u-col-2
        val row2 = local.dataCollectionRowQueries.selectAll().executeAsList().first { it.uuid == "u-row-2" }
        assertEquals(local.collId("u-col-2"), row2.collectionId)

        // FK remap in link table -> local ids of the freshly-inserted tag + row
        val tcr = local.tagCollectionRowQueries.selectAll().executeAsList().first { it.uuid == "u-tcr-1" }
        assertEquals(local.tagQueries.selectAll().executeAsList().first { it.uuid == "u-tag-2" }.id, tcr.tagId)
        assertEquals(local.rowId("u-row-2"), tcr.rowId)

        // Convergence: merging again changes nothing
        val secondPass = mergeMainDatabase(local, incoming)
        assertEquals(0, secondPass, "second merge must be a no-op (converged)")
    }

    @Test
    fun merge_keeps_local_when_local_is_newer() {
        val local = freshDb()
        val incoming = freshDb()

        local.tagQueries.insertObject(
            Tag(id = 0, name = "local-newer", color = "#111", description = "", modifiedTime = 500, createdTime = 100, uuid = "u-tag-x")
        )
        incoming.tagQueries.insertObject(
            Tag(id = 0, name = "incoming-older", color = "#222", description = "", modifiedTime = 100, createdTime = 100, uuid = "u-tag-x")
        )

        val changed = mergeMainDatabase(local, incoming)
        assertEquals(0, changed)
        assertEquals("local-newer", local.tagQueries.selectAll().executeAsList().first { it.uuid == "u-tag-x" }.name)
    }
}
