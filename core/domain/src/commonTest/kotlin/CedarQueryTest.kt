import com.moly3.cedarjam.core.domain.model.CollectionId
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.RowId
import com.moly3.cedarjam.core.domain.service.CedarQuery
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CedarQueryTest {

    private fun row(id: Long, name: String, coll: Long, completed: Boolean = false, next: Long? = null) =
        CollectionRowDTO(
            id = RowId(id),
            name = name,
            collectionId = CollectionId(coll),
            isCompleted = completed,
            nextReviewTime = next,
            createdTime = 0,
            modifiedTime = 0,
            points = 0,
        )

    private val names = mapOf(CollectionId(1) to "German", CollectionId(2) to "French")

    @Test
    fun parsesPredicates() {
        val q = CedarQuery.parse("collection:German completed:false due")
        assertEquals("German", q.collectionName)
        assertEquals(false, q.completed)
        assertTrue(q.due)
    }

    @Test
    fun filtersByCollectionAndCompletion() {
        val rows = listOf(
            row(1, "a", 1, completed = true),
            row(2, "b", 1, completed = false),
            row(3, "c", 2, completed = false),
        )
        val result = CedarQuery.execute("collection:German completed:false", rows, names, now = 0)
        assertEquals(listOf("b"), result.map { it.name })
    }

    @Test
    fun dueUsesNextReviewTime() {
        val rows = listOf(
            row(1, "a", 1, next = 50),
            row(2, "b", 1, next = 200),
            row(3, "c", 1, next = null),
        )
        val result = CedarQuery.execute("due", rows, names, now = 100)
        assertEquals(listOf("a"), result.map { it.name })
    }
}
