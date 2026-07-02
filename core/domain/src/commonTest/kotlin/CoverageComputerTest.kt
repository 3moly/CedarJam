import com.moly3.cedarjam.core.domain.service.CoverageComputer
import kotlin.test.Test
import kotlin.test.assertEquals

class CoverageComputerTest {

    @Test
    fun tokenizesToLowercaseLetterRuns() {
        assertEquals(listOf("the", "cat", "s", "toy"), CoverageComputer.tokenize("The CAT's toy!"))
    }

    @Test
    fun countsKnownTokens() {
        val r = CoverageComputer.coverage("The cat sat.", setOf("cat", "sat"))
        assertEquals(3, r.totalWords)
        assertEquals(2, r.knownWords)
        assertEquals(66, r.percent)
    }

    @Test
    fun stripsFrontmatter() {
        val r = CoverageComputer.coverage("---\ntitle: x\n---\ncat", setOf("cat"))
        assertEquals(1, r.totalWords)
        assertEquals(1, r.knownWords)
        assertEquals(100, r.percent)
    }

    @Test
    fun emptyTextIsZero() {
        assertEquals(0, CoverageComputer.coverage("", setOf("a")).percent)
    }
}
