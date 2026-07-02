package com.moly3.cedarjam.core.ui.tests

import com.moly3.cedarjam.core.ui.uikit.markdown_editor.v2.WikiLinkSuggestion
import com.moly3.cedarjam.core.ui.uikit.markdown_editor.v2.applyWikiToken
import com.moly3.cedarjam.core.ui.uikit.markdown_editor.v2.detectWikiToken
import com.moly3.cedarjam.core.ui.uikit.markdown_editor.v2.filterWikiSuggestions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WikiLinkAutocompleteTest {

    // --- detectWikiToken -----------------------------------------------------

    @Test
    fun detectsOpenTokenAtCaret() {
        val text = "hello [[Foo"
        val token = detectWikiToken(text, caret = text.length)!!
        assertEquals(6, token.startIndex)
        assertEquals("Foo", token.query)
    }

    @Test
    fun detectsEmptyQueryRightAfterBrackets() {
        val text = "a [["
        val token = detectWikiToken(text, caret = text.length)!!
        assertEquals("", token.query)
    }

    @Test
    fun nullWhenLinkAlreadyClosed() {
        val text = "see [[Foo]]"
        assertNull(detectWikiToken(text, caret = text.length))
    }

    @Test
    fun nullAfterAliasPipe() {
        val text = "[[Foo|al"
        assertNull(detectWikiToken(text, caret = text.length))
    }

    @Test
    fun picksMostRecentOpenToken() {
        val text = "[[Done]] then [[Wip"
        val token = detectWikiToken(text, caret = text.length)!!
        assertEquals("Wip", token.query)
    }

    @Test
    fun nullWhenNoBrackets() {
        assertNull(detectWikiToken("plain text", caret = 5))
    }

    // --- applyWikiToken ------------------------------------------------------

    @Test
    fun insertsClosedLinkAndPlacesCaretAfter() {
        val text = "go [[Fo"
        val (newText, caret) = applyWikiToken(text, caret = text.length, startIndex = 3, insertText = "Folder/Note")
        assertEquals("go [[Folder/Note]]", newText)
        assertEquals(newText.length, caret)
    }

    @Test
    fun keepsTrailingTextAfterCaret() {
        val text = "[[Fo bar"
        // caret right after "Fo" (index 4), trailing " bar" preserved.
        val (newText, caret) = applyWikiToken(text, caret = 4, startIndex = 0, insertText = "Foo")
        assertEquals("[[Foo]] bar", newText)
        assertEquals("[[Foo]]".length, caret)
    }

    @Test
    fun replacesWholeExistingLinkWhenReSelecting() {
        // Re-picking inside an already-closed link must NOT leave a `mple]]` tail.
        val text = "[[example]]"
        val caret = 5 // [[exa|mple]]
        val (newText, newCaret) = applyWikiToken(text, caret = caret, startIndex = 0, insertText = "tag:example")
        assertEquals("[[tag:example]]", newText)
        assertEquals(newText.length, newCaret)
    }

    @Test
    fun reSelectKeepsTextAroundTheLink() {
        val text = "see [[example]] now"
        val caret = 9 // see [[exa|mple]] now
        val (newText, _) = applyWikiToken(text, caret = caret, startIndex = 4, insertText = "Note")
        assertEquals("see [[Note]] now", newText)
    }

    @Test
    fun doesNotSwallowALaterUnrelatedLink() {
        // Fresh `[[Wip` typed before another link — the later `]]` must stay put.
        val text = "[[Wip and [[Done]]"
        val caret = 5 // [[Wip| and [[Done]]
        val (newText, _) = applyWikiToken(text, caret = caret, startIndex = 0, insertText = "WorkInProgress")
        assertEquals("[[WorkInProgress]] and [[Done]]", newText)
    }

    // --- filterWikiSuggestions ----------------------------------------------

    @Test
    fun emptyQueryReturnsAllUpToLimit() {
        val all = List(30) { WikiLinkSuggestion("n$it", "n$it") }
        assertEquals(20, filterWikiSuggestions(all, "").size)
    }

    @Test
    fun substringMatchRanksPrefixFirst() {
        val all = listOf(
            WikiLinkSuggestion("alpha", "alpha"),
            WikiLinkSuggestion("the-al", "the-al"),
        )
        val result = filterWikiSuggestions(all, "al")
        assertEquals("alpha", result.first().label) // prefix match ranks above mid-string
        assertTrue(result.any { it.label == "the-al" })
    }
}
