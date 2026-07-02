import com.moly3.cedarjam.core.domain.service.LinkRewriter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LinkRewriterTest {

    @Test
    fun pathLinkRepointedOnMove() {
        val out = LinkRewriter.rewrite(
            "see [[old/Note.md]] here",
            mapOf("old/Note.md" to "new/sub/Note.md"),
        )
        assertEquals("see [[new/sub/Note.md]] here", out)
    }

    @Test
    fun pathLinkWithoutExtensionKeepsItsShape() {
        val out = LinkRewriter.rewrite(
            "[[old/Note]]",
            mapOf("old/Note.md" to "new/Note.md"),
        )
        assertEquals("[[new/Note]]", out)
    }

    @Test
    fun shortLinkUnchangedOnPureMove() {
        // Same name, different folder — short links stay valid, so no rewrite.
        val out = LinkRewriter.rewrite(
            "[[Note]]",
            mapOf("old/Note.md" to "new/Note.md"),
        )
        assertNull(out)
    }

    @Test
    fun shortLinkUpdatedWhenNameChanges() {
        val out = LinkRewriter.rewrite(
            "[[Note]]",
            mapOf("old/Note.md" to "old/Renamed.md"),
        )
        assertEquals("[[Renamed]]", out)
    }

    @Test
    fun preservesAnchorAndAlias() {
        val out = LinkRewriter.rewrite(
            "[[old/Note#Heading|the note]]",
            mapOf("old/Note.md" to "new/Note.md"),
        )
        assertEquals("[[new/Note#Heading|the note]]", out)
    }

    @Test
    fun tagAndRowLinksUntouched() {
        val out = LinkRewriter.rewrite(
            "[[tag:Note]] and [[row:Note]]",
            mapOf("Note.md" to "Renamed.md"),
        )
        assertNull(out)
    }

    @Test
    fun rewritesOnlyAffectedLinks() {
        val out = LinkRewriter.rewrite(
            "[[a/X.md]] and [[b/Y.md]]",
            mapOf("a/X.md" to "a/Z.md"),
        )
        assertEquals("[[a/Z.md]] and [[b/Y.md]]", out)
    }

    @Test
    fun emptyRenamesReturnsNull() {
        assertNull(LinkRewriter.rewrite("[[Note]]", emptyMap()))
    }
}
