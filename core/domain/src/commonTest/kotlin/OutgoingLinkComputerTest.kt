import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.domain.service.LinkResolver
import com.moly3.cedarjam.core.domain.service.OutgoingLinkComputer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OutgoingLinkComputerTest {

    private fun ws(vararg files: String) =
        LinkResolver.Workspace(files.toList(), emptyList<CollectionRowDTO>(), emptyList<TagDTO>())

    @Test
    fun listsResolvedAndMissingLinksDedupedSkippingSelfAnchors() {
        val text = "See [[A]] and [[folder/B.md]] and [[Missing]] and [[A]] again. Anchor [[#top]]."
        val links = OutgoingLinkComputer.outgoingLinks(
            sourceText = text,
            sourceRelativePath = "Note.md",
            resolverWorkspace = ws("A.md", "folder/B.md"),
        )

        // [[A]] (deduped), [[folder/B.md]], [[Missing]] — the bare [[#top]] anchor is skipped.
        assertEquals(3, links.size)
        assertEquals(listOf("A", "folder/B.md", "Missing"), links.map { it.label })
        assertTrue(links.first { it.label == "A" }.resolved)
        assertFalse(links.first { it.label == "Missing" }.resolved)
    }

    @Test
    fun emptyWhenNoLinks() {
        assertTrue(
            OutgoingLinkComputer.outgoingLinks("plain text, no links", "N.md", ws()).isEmpty()
        )
    }
}
