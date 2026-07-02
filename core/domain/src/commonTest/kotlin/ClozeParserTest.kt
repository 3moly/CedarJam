import com.moly3.cedarjam.core.domain.service.ClozeParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ClozeParserTest {

    @Test
    fun blanksASingleCloze() {
        val c = ClozeParser.parse("The {{c1::cat}} sat on the mat.")
        assertTrue(c.hasCloze)
        assertEquals("The […] sat on the mat.", c.question)
        assertEquals("The cat sat on the mat.", c.answer)
    }

    @Test
    fun usesTheHintWhenGiven() {
        val c = ClozeParser.parse("Ich {{c1::gehe::verb}} nach Hause.")
        assertEquals("Ich [verb] nach Hause.", c.question)
        assertEquals("Ich gehe nach Hause.", c.answer)
    }

    @Test
    fun blanksMultipleClozes() {
        val c = ClozeParser.parse("{{c1::A}} and {{c2::B}}")
        assertEquals("[…] and […]", c.question)
        assertEquals("A and B", c.answer)
    }

    @Test
    fun plainTextHasNoCloze() {
        val c = ClozeParser.parse("just a sentence")
        assertFalse(c.hasCloze)
        assertEquals("just a sentence", c.question)
        assertEquals("just a sentence", c.answer)
    }
}
