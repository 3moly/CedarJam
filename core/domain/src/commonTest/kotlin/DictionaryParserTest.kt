import com.moly3.cedarjam.core.domain.service.DictionaryParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DictionaryParserTest {

    @Test
    fun parsesWordPhoneticAndFirstDefinition() {
        val body = """
            [
              {
                "word": "hello",
                "phonetic": "/həˈloʊ/",
                "phonetics": [{"text": ""}, {"text": "/həˈloʊ/"}],
                "meanings": [
                  {"partOfSpeech": "noun",
                   "definitions": [{"definition": "A greeting."}, {"definition": "second"}]}
                ]
              }
            ]
        """.trimIndent()
        val entry = DictionaryParser.parse(body)!!
        assertEquals("hello", entry.word)
        assertEquals("/həˈloʊ/", entry.phonetic)
        assertEquals("A greeting.", entry.definition)
        assertEquals("noun", entry.partOfSpeech)
    }

    @Test
    fun fallsBackToPhoneticsArrayWhenTopLevelMissing() {
        val body = """[{"word":"x","phonetics":[{"text":"/ks/"}],"meanings":[]}]"""
        val entry = DictionaryParser.parse(body)!!
        assertEquals("/ks/", entry.phonetic)
        assertNull(entry.definition)
    }

    @Test
    fun returnsNullForErrorBody() {
        assertNull(DictionaryParser.parse("""{"title":"No Definitions Found"}"""))
        assertNull(DictionaryParser.parse("not json"))
    }
}
