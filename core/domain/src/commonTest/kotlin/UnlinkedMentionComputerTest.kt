import com.moly3.cedarjam.core.domain.service.UnlinkedMentionComputer
import com.moly3.cedarjam.core.domain.service.UnlinkedMentionComputer.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UnlinkedMentionComputerTest {

    @Test
    fun countsPlainMentionsIgnoringLinkedAndPartialMatches() {
        val text = "Tokyo is great. [[Tokyo]] again. tokyo too. But Tokyoite is not Tokyo."
        val mentions = UnlinkedMentionComputer.unlinkedMentions(
            targetRelativePath = "Tokyo.md",
            terms = listOf("Tokyo"),
            sources = listOf(Source("Notes/Trip.md", text, "Trip")),
        )
        assertEquals(1, mentions.size)
        // "Tokyo"(start), "tokyo", and the final "Tokyo." → 3; the [[Tokyo]] and "Tokyoite" are excluded.
        assertEquals(3, mentions.first().count)
        assertEquals("Tokyo", mentions.first().term)
    }

    @Test
    fun skipsTheTargetFileItself() {
        val mentions = UnlinkedMentionComputer.unlinkedMentions(
            targetRelativePath = "Tokyo.md",
            terms = listOf("Tokyo"),
            sources = listOf(Source("Tokyo.md", "Tokyo is a city.", "Tokyo")),
        )
        assertTrue(mentions.isEmpty())
    }

    @Test
    fun matchesAliasesToo() {
        val mentions = UnlinkedMentionComputer.unlinkedMentions(
            targetRelativePath = "New York City.md",
            terms = listOf("New York City", "NYC"),
            sources = listOf(Source("Trip.md", "I love NYC in spring.", "Trip")),
        )
        assertEquals(1, mentions.size)
        assertEquals("NYC", mentions.first().term)
    }

    @Test
    fun linkFirstMentionWrapsOnlyTheFirstPlainOccurrence() {
        val out = UnlinkedMentionComputer.linkFirstMention("Tokyo and [[Tokyo]] and Tokyo", "Tokyo")
        assertEquals("[[Tokyo]] and [[Tokyo]] and Tokyo", out)
    }

    @Test
    fun linkFirstMentionReturnsNullWhenAlreadyLinked() {
        assertNull(UnlinkedMentionComputer.linkFirstMention("only [[Tokyo]] here", "Tokyo"))
    }
}
