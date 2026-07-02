import com.moly3.cedarjam.core.domain.model.FileName
import com.moly3.cedarjam.core.domain.model.FileTreeNode
import com.moly3.cedarjam.core.domain.model.GraphEdgeType
import com.moly3.cedarjam.core.domain.model.getGraphId
import com.moly3.cedarjam.core.domain.service.LinkResolver
import com.moly3.cedarjam.core.domain.service.buildWikiLinkEdges
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WikiLinkEdgesTest {

    private fun file(parent: String, name: String, ext: String = "md") =
        FileTreeNode.File(
            name = FileName(name, ext),
            workspaceFullPath = "/ws",
            parentRelativePath = parent,
        )

    private fun scan(files: List<FileTreeNode>, texts: Map<String, String>) =
        buildWikiLinkEdges(
            files = files,
            rawTexts = texts,
            rows = emptyList(),
            resolver = LinkResolver(),
            resolverWorkspace = LinkResolver.Workspace(
                filePaths = files.filterIsInstance<FileTreeNode.File>().map { it.getRelativePath() },
                rows = emptyList(),
                tags = emptyList(),
            ),
        )

    private fun edges(files: List<FileTreeNode>, texts: Map<String, String>) = scan(files, texts).edges

    @Test
    fun createsEdgeForSubfolderPathLink() {
        // The exact reported case: a root note links to a sub-folder file by full path.
        val daHoe = file("japanese files", "Da hoe")
        val noteA = file("", "Note A")
        val files = listOf(noteA, daHoe)
        val texts = mapOf(noteA.getGraphId() to "see [[japanese files/Da hoe.md]] for details")

        val result = edges(files, texts)
        val hasEdge = result.any {
            (it.target1 == noteA.getGraphId() && it.target2 == daHoe.getGraphId()) ||
                (it.target1 == daHoe.getGraphId() && it.target2 == noteA.getGraphId())
        }
        assertTrue(hasEdge, "expected an edge Note A <-> Da hoe.md, got: $result")
    }

    @Test
    fun oneWayLinkIsDirectional() {
        val daHoe = file("japanese files", "Da hoe")
        val noteA = file("", "Note A")
        val files = listOf(noteA, daHoe)
        val texts = mapOf(noteA.getGraphId() to "[[japanese files/Da hoe.md]]")

        val result = edges(files, texts)
        // One-way: a single directional FileLink from the source to the target, no reverse.
        val forward = result.filter { it.target1 == noteA.getGraphId() && it.target2 == daHoe.getGraphId() }
        val backward = result.filter { it.target1 == daHoe.getGraphId() && it.target2 == noteA.getGraphId() }
        assertEquals(1, forward.size)
        assertTrue(forward.all { it.type is GraphEdgeType.FileLink })
        assertTrue(backward.isEmpty(), "one-way link must not create a reverse edge")
    }

    @Test
    fun unresolvedLinkCreatesGhostEdgeAndTarget() {
        // The reported case: link to a note that does NOT exist yet.
        val noteA = file("", "Note A")
        val files = listOf(noteA) // Da hoe.md is intentionally absent
        val texts = mapOf(noteA.getGraphId() to "see [[japanese files/Da hoe.md]]")

        val result = scan(files, texts)
        // A ghost target is reported...
        assertEquals(1, result.ghostTargets.size, "expected one ghost target, got: ${result.ghostTargets}")
        val ghostId = result.ghostTargets.keys.first()
        assertEquals("Da hoe", result.ghostTargets.getValue(ghostId))
        // ...and a directional edge from the note to that ghost.
        val edge = result.edges.singleOrNull {
            it.target1 == noteA.getGraphId() && it.target2 == ghostId
        }
        assertTrue(edge != null && edge.type is GraphEdgeType.FileLink, "expected ghost edge, got: ${result.edges}")
    }

    @Test
    fun twoWayLinkIsDefaultMutual() {
        val daHoe = file("japanese files", "Da hoe")
        val noteA = file("", "Note A")
        val files = listOf(noteA, daHoe)
        val texts = mapOf(
            noteA.getGraphId() to "[[japanese files/Da hoe.md]]",
            daHoe.getGraphId() to "[[Note A]]",
        )

        val result = edges(files, texts)
        val between = result.filter {
            setOf(it.target1, it.target2) == setOf(noteA.getGraphId(), daHoe.getGraphId())
        }
        assertTrue(between.isNotEmpty(), "expected mutual edges, got: $result")
        assertTrue(
            between.all { it.type == GraphEdgeType.None },
            "two-way link must use the default (None) edge type, got: $between",
        )
    }
}
