import com.moly3.cedarjam.core.domain.service.HeadingParser
import com.moly3.cedarjam.core.domain.service.NoteHeading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HeadingParserTest {

    @Test
    fun parsesLevelsInOrder() {
        val h = HeadingParser.parse("# Title\nbody\n## Sub\n### Deep\n")
        assertEquals(
            listOf(NoteHeading(1, "Title"), NoteHeading(2, "Sub"), NoteHeading(3, "Deep")),
            h,
        )
    }

    @Test
    fun skipsFencedCodeAndFrontmatter() {
        val text = "---\ntitle: x\n---\n# Real\n```\n# not a heading\n```\n## After\n"
        assertEquals(listOf(NoteHeading(1, "Real"), NoteHeading(2, "After")), HeadingParser.parse(text))
    }

    @Test
    fun ignoresNonHeadingHashes() {
        // No space after #, or a mid-line #, must not count.
        assertTrue(HeadingParser.parse("#nospace\nsome #tag in text").isEmpty())
    }
}
