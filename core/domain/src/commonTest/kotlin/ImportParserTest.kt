import com.moly3.cedarjam.core.domain.service.ImportParser
import com.moly3.cedarjam.core.domain.service.ParsedImportRow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ImportParserTest {

    @Test
    fun oneRowPerLineNameOnly() {
        val rows = ImportParser.parse("apple\nbanana\ncherry")
        assertEquals(listOf("apple", "banana", "cherry"), rows.map { it.name })
        assertEquals(null, rows.first().translation)
    }

    @Test
    fun tabColumnsMapToFields() {
        val rows = ImportParser.parse("apple\tяблоко\t[ˈæpəl]\tan apple a day")
        assertEquals(
            ParsedImportRow("apple", "яблоко", "[ˈæpəl]", "an apple a day"),
            rows.single(),
        )
    }

    @Test
    fun commaDelimiterWorks() {
        val rows = ImportParser.parse("apple,яблоко")
        assertEquals(ParsedImportRow("apple", "яблоко"), rows.single())
    }

    @Test
    fun tabPreferredOverComma() {
        // A translation containing a comma must survive when tabs are the delimiter.
        val rows = ImportParser.parse("apple\tfruit, red")
        assertEquals(ParsedImportRow("apple", "fruit, red"), rows.single())
    }

    @Test
    fun blankLinesAndBlankNamesDropped() {
        val rows = ImportParser.parse("apple\n\n   \n,onlytranslation\nbanana")
        assertEquals(listOf("apple", "banana"), rows.map { it.name })
    }

    @Test
    fun trimsWhitespaceAndCarriageReturns() {
        val rows = ImportParser.parse("  apple  \t  яблоко  \r\nbanana\r")
        assertEquals(ParsedImportRow("apple", "яблоко"), rows.first())
        assertEquals("banana", rows[1].name)
    }

    @Test
    fun emptyInputIsEmpty() {
        assertTrue(ImportParser.parse("   \n  \n").isEmpty())
    }
}
