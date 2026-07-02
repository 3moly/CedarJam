package com.moly3.cedarjam.core.ui.uikit.markdown_editor.v2

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.moly3.cedarjam.core.domain.features.mdprops.WikiLinkSyntax

/**
 * Color-only highlight of `[[wiki links]]` for the EDITING field. Identity offset
 * mapping — we don't hide any characters, so the caret math the text field does
 * still lines up with the underlying string.
 *
 * Links whose target isn't in [knownTargets] are drawn in [unresolvedColor] (the
 * "missing"/red-link state). When [knownTargets] is empty, resolution is unknown
 * so everything is treated as resolved (the historical behaviour).
 */
class WikiLinkVisualTransformation(
    private val linkColor: Color,
    private val unresolvedColor: Color = linkColor,
    private val knownTargets: Set<String> = emptySet(),
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        if (!WikiLinkSyntax.hasAny(text.text)) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        val styled = buildAnnotatedString {
            append(text)
            WikiLinkSyntax.findAll(text.text).forEach { m ->
                val color = if (isResolved(m.target)) linkColor else unresolvedColor
                addStyle(
                    SpanStyle(color = color, fontWeight = FontWeight.Medium),
                    m.range.first,
                    m.range.last + 1,
                )
            }
        }
        return TransformedText(styled, OffsetMapping.Identity)
    }

    private fun isResolved(target: String): Boolean {
        if (knownTargets.isEmpty()) return true
        val t = target.trim().lowercase()
        val base = t.substringAfterLast('/')
        // Match across link modes: full path, basename, and `.md`-stripped forms.
        return t in knownTargets ||
            base in knownTargets ||
            t.removeSuffix(".md") in knownTargets ||
            base.removeSuffix(".md") in knownTargets
    }
}