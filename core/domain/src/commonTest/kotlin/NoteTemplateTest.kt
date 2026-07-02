import com.moly3.cedarjam.core.domain.service.NoteTemplateId
import com.moly3.cedarjam.core.domain.service.builtInNoteTemplates
import com.moly3.cedarjam.core.domain.service.renderNoteTemplate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NoteTemplateTest {

    @Test
    fun substitutesTitleAndClearsAllTokens() {
        val out = renderNoteTemplate("{{title}}|{{date}}|{{time}}", "My Note", 1_700_000_000_000L)
        assertTrue(out.startsWith("My Note|"))
        // Every known token must be gone (date/time are tz-dependent, so we only assert absence).
        assertFalse(out.contains("{{"))
    }

    @Test
    fun blankBodyStaysEmpty() {
        assertEquals("", renderNoteTemplate("", "anything", 0L))
    }

    @Test
    fun leavesUnknownTokensUntouched() {
        assertEquals("{{author}}", renderNoteTemplate("{{author}}", "T", 0L))
    }

    @Test
    fun blankTemplateIsFirstAndIdsAreUnique() {
        assertEquals(NoteTemplateId.Blank, builtInNoteTemplates.first().id)
        assertEquals(builtInNoteTemplates.size, builtInNoteTemplates.map { it.id }.toSet().size)
    }
}
