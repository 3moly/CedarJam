import com.moly3.cedarjam.core.domain.features.mdprops.InlineSpan
import com.moly3.cedarjam.core.domain.features.mdprops.MarkdownInline
import kotlin.test.Test
import kotlin.test.assertEquals

class MarkdownInlineTest {

    @Test
    fun plainTextIsOneSpan() {
        assertEquals(listOf(InlineSpan("just text")), MarkdownInline.parse("just text"))
    }

    @Test
    fun parsesBold() {
        assertEquals(
            listOf(InlineSpan("a "), InlineSpan("b", bold = true), InlineSpan(" c")),
            MarkdownInline.parse("a **b** c"),
        )
    }

    @Test
    fun parsesItalicAndCode() {
        assertEquals(
            listOf(InlineSpan("x", italic = true), InlineSpan(" "), InlineSpan("y", code = true)),
            MarkdownInline.parse("*x* `y`"),
        )
    }

    @Test
    fun boldWinsOverItalicMarker() {
        assertEquals(listOf(InlineSpan("bold", bold = true)), MarkdownInline.parse("**bold**"))
    }

    @Test
    fun parsesWikiLinkWithDisplayAndRawTarget() {
        val spans = MarkdownInline.parse("see [[folder/Note|the note]] end")
        assertEquals(InlineSpan("see "), spans[0])
        assertEquals("the note", spans[1].text)
        assertEquals("folder/Note", spans[1].wikiTarget)
        assertEquals(InlineSpan(" end"), spans[2])
    }

    @Test
    fun typedWikiLinkKeepsRawForReparse() {
        val span = MarkdownInline.parse("[[tag:Grammar]]").single()
        assertEquals("Grammar", span.text)
        assertEquals("tag:Grammar", span.wikiTarget)
    }

    @Test
    fun unclosedMarkersStayPlain() {
        assertEquals(listOf(InlineSpan("a **b and `c")), MarkdownInline.parse("a **b and `c"))
    }
}
