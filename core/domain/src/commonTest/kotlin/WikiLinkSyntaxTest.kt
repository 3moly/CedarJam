import com.moly3.cedarjam.core.domain.features.mdprops.WikiLinkSyntax
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.assertFalse

class WikiLinkSyntaxTest {

    private fun parseOne(text: String): WikiLinkSyntax.Match =
        WikiLinkSyntax.findAll(text).single()

    @Test
    fun parsesPlainTarget() {
        val m = parseOne("see [[Note]] here")
        assertEquals("Note", m.target)
        assertNull(m.alias)
        assertNull(m.heading)
        assertNull(m.block)
        assertEquals("Note", m.displayText)
    }

    @Test
    fun parsesAlias() {
        val m = parseOne("[[Note|the alias]]")
        assertEquals("Note", m.target)
        assertEquals("the alias", m.alias)
        assertEquals("the alias", m.displayText)
    }

    @Test
    fun parsesHeadingAnchor() {
        val m = parseOne("[[Note#Section Two]]")
        assertEquals("Note", m.target)
        assertEquals("Section Two", m.heading)
        assertNull(m.block)
    }

    @Test
    fun parsesBlockAnchor() {
        val m = parseOne("[[Note#^abc123]]")
        assertEquals("Note", m.target)
        assertNull(m.heading)
        assertEquals("abc123", m.block)
    }

    @Test
    fun parsesAliasWithHeading() {
        val m = parseOne("[[folder/Note#Heading|shown]]")
        assertEquals("folder/Note", m.target)
        assertEquals("Heading", m.heading)
        assertEquals("shown", m.alias)
        assertEquals("shown", m.displayText)
    }

    @Test
    fun parsesSubFolderPath() {
        val m = parseOne("[[a/b/c/Deep Note]]")
        assertEquals("a/b/c/Deep Note", m.target)
    }

    @Test
    fun parsesSameDocumentAnchor() {
        val m = parseOne("[[#Heading]]")
        assertEquals("", m.target)
        assertEquals("Heading", m.heading)
    }

    @Test
    fun parsesUnicodeTarget() {
        val m = parseOne("[[Заметка о кедре]]")
        assertEquals("Заметка о кедре", m.target)
    }

    @Test
    fun findsMultipleAndKeepsRanges() {
        val text = "x [[A]] y [[B|b]] z"
        val all = WikiLinkSyntax.findAll(text).toList()
        assertEquals(listOf("A", "B"), all.map { it.target })
        // Range must cover the whole [[ ... ]] token for hit-testing.
        assertEquals("[[A]]", text.substring(all[0].range))
        assertEquals("[[B|b]]", text.substring(all[1].range))
    }

    @Test
    fun hasAnyReflectsPresence() {
        assertTrue(WikiLinkSyntax.hasAny("a [[link]] b"))
        assertFalse(WikiLinkSyntax.hasAny("no links here"))
    }

    @Test
    fun defaultKindIsAuto() {
        assertEquals(WikiLinkSyntax.LinkKind.Auto, parseOne("[[Note]]").kind)
    }

    @Test
    fun parsesTagPrefix() {
        val m = parseOne("[[tag:Grammar]]")
        assertEquals(WikiLinkSyntax.LinkKind.Tag, m.kind)
        assertEquals("Grammar", m.target)
    }

    @Test
    fun parsesRowPrefix() {
        val m = parseOne("[[row:apple]]")
        assertEquals(WikiLinkSyntax.LinkKind.Row, m.kind)
        assertEquals("apple", m.target)
    }

    @Test
    fun rawPreservesPrefixForReparse() {
        val m = parseOne("[[tag:Grammar]]")
        assertEquals("tag:Grammar", m.raw)
    }

    @Test
    fun tagWithAlias() {
        val m = parseOne("[[tag:Grammar|grammar notes]]")
        assertEquals(WikiLinkSyntax.LinkKind.Tag, m.kind)
        assertEquals("Grammar", m.target)
        assertEquals("grammar notes", m.alias)
    }
}
