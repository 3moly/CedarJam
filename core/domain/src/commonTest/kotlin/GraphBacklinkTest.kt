import com.moly3.cedarjam.core.domain.model.GraphEdge
import com.moly3.cedarjam.core.domain.model.GraphEdgeType
import com.moly3.cedarjam.core.domain.model.incomingEdges
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GraphBacklinkTest {

    private fun edge(from: String, to: String, type: GraphEdgeType = GraphEdgeType.None) =
        GraphEdge(from, to, type)

    @Test
    fun returnsOnlyEdgesPointingAtNode() {
        val edges = listOf(
            edge("a", "target"),
            edge("b", "target"),
            edge("target", "c"),   // outgoing, ignored
            edge("x", "y"),        // unrelated
        )
        val incoming = edges.incomingEdges("target")
        assertEquals(setOf("a", "b"), incoming.map { it.target1 }.toSet())
    }

    @Test
    fun dropsSelfLoops() {
        val edges = listOf(edge("target", "target"), edge("a", "target"))
        val incoming = edges.incomingEdges("target")
        assertEquals(listOf("a"), incoming.map { it.target1 })
    }

    @Test
    fun deduplicatesBySourceAndType() {
        val edges = listOf(
            edge("a", "target", GraphEdgeType.FileLink()),
            edge("a", "target", GraphEdgeType.FileLink()),
        )
        assertEquals(1, edges.incomingEdges("target").size)
    }

    @Test
    fun keepsDistinctTypesFromSameSource() {
        val edges = listOf(
            edge("a", "target", GraphEdgeType.None),
            edge("a", "target", GraphEdgeType.FileLink()),
        )
        assertEquals(2, edges.incomingEdges("target").size)
    }

    @Test
    fun emptyWhenNoIncoming() {
        assertTrue(listOf(edge("a", "b")).incomingEdges("z").isEmpty())
    }
}
