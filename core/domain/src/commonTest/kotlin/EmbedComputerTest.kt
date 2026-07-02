import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.domain.service.EmbedComputer
import com.moly3.cedarjam.core.domain.service.LinkResolver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EmbedComputerTest {

    private fun ws(vararg files: String) =
        LinkResolver.Workspace(files.toList(), emptyList<CollectionRowDTO>(), emptyList<TagDTO>())

    @Test
    fun embedsAWholeNote() {
        val out = EmbedComputer.computeEmbeds(
            sourceText = "Intro\n![[Other]]\nOutro",
            sourceRelativePath = "Note.md",
            fileTextsByPath = mapOf("Other.md" to "Body of other note."),
            resolverWorkspace = ws("Other.md"),
        )
        assertEquals(mapOf("Other" to "Body of other note."), out)
    }

    @Test
    fun embedsASingleHeadingSection() {
        val other = "# A\naaa\n## B\nbbb\nmore b\n# C\nccc"
        val out = EmbedComputer.computeEmbeds(
            sourceText = "![[Other#B]]",
            sourceRelativePath = "N.md",
            fileTextsByPath = mapOf("Other.md" to other),
            resolverWorkspace = ws("Other.md"),
        )
        assertEquals("## B\nbbb\nmore b", out["Other#B"])
    }

    @Test
    fun unresolvedEmbedIsOmitted() {
        val out = EmbedComputer.computeEmbeds(
            sourceText = "![[Missing]]",
            sourceRelativePath = "N.md",
            fileTextsByPath = emptyMap(),
            resolverWorkspace = ws("Other.md"),
        )
        assertTrue(out.isEmpty())
    }
}
