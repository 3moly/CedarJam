package com.moly3.cedarjam.core.ui.uikit.markdown_editor.v2

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.domain.features.mdprops.InlineSpan
import com.moly3.cedarjam.core.domain.features.mdprops.MarkdownDocument
import com.moly3.cedarjam.core.domain.features.mdprops.MarkdownInline
import com.moly3.cedarjam.core.domain.features.mdprops.RowType
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.compositions.LocalTextStyle

/**
 * Read-only render of a [MarkdownDocument] (E1.5 reading mode): inline
 * **bold** / *italic* / `code` formatting, heading sizes, list/quote markers, and
 * clickable `[[wiki links]]` (via [LinkAnnotation]).
 */
@Composable
fun MarkdownReader(
    document: MarkdownDocument,
    onWikiLinkClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    // Z3: resolves a `![[target]]` inner to its content; null = unresolved / no embeds.
    onResolveEmbed: (String) -> String? = { null },
    // B2: resolves a `/query <predicates>` line to matching row names; null = no queries.
    onResolveQuery: (String) -> List<String>? = { null },
) {
    val theme = LocalAppTheme.current
    val baseStyle = LocalTextStyle.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (document.title.isNotBlank()) {
            BasicText(
                text = AnnotatedString(document.title),
                style = rowTextStyle(RowType.Heading1, baseStyle, theme.colors.primaryFont),
            )
        }
        document.rows.forEach { row ->
            val embedTarget = if (row.type == RowType.Divider) null else embedTargetOrNull(row.text)
            val queryPredicates = if (row.type == RowType.Divider) null else queryPredicatesOrNull(row.text)
            when {
                row.type == RowType.Divider -> Box(
                    Modifier.fillMaxWidth().height(1.dp).background(theme.colors.divide)
                )

                embedTarget != null -> EmbedBlock(
                    target = embedTarget,
                    content = onResolveEmbed(embedTarget),
                    baseStyle = baseStyle,
                    onWikiLinkClick = onWikiLinkClick,
                )

                queryPredicates != null -> QueryBlock(
                    predicates = queryPredicates,
                    results = onResolveQuery(queryPredicates),
                    baseStyle = baseStyle,
                    onWikiLinkClick = onWikiLinkClick,
                )

                else -> BasicText(
                    modifier = Modifier.fillMaxWidth(),
                    text = readerAnnotated(row.type, row.text, theme.primaryColor, onWikiLinkClick),
                    style = rowTextStyle(row.type, baseStyle, theme.colors.primaryFont),
                )
            }
        }
    }
}

private fun readerAnnotated(
    type: RowType,
    text: String,
    linkColor: androidx.compose.ui.graphics.Color,
    onWikiLinkClick: (String) -> Unit,
): AnnotatedString = buildAnnotatedString {
    when (type) {
        RowType.BulletList -> append("•  ")
        RowType.NumberedList -> append("–  ")
        RowType.Quote -> append("❝ ")
        else -> Unit
    }
    MarkdownInline.parse(text).forEach { span ->
        val target = span.wikiTarget
        if (target != null) {
            withLink(
                LinkAnnotation.Clickable(
                    tag = target,
                    linkInteractionListener = LinkInteractionListener { onWikiLinkClick(target) },
                )
            ) {
                withStyle(SpanStyle(color = linkColor, fontWeight = FontWeight.Medium)) {
                    append(span.text)
                }
            }
        } else {
            withStyle(span.spanStyle()) { append(span.text) }
        }
    }
}

private val EMBED_ROW = Regex("""^!\[\[(.+?)]]$""")
private val EMBED_HEADING = Regex("""^(#{1,6})\s+(.*\S)\s*$""")

/** The inner target of a whole-row embed `![[target]]`, or null if the row isn't one. */
private fun embedTargetOrNull(text: String): String? =
    EMBED_ROW.matchEntire(text.trim())?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }

/** A transcluded note/section (Z3): the source label, then its content in a bordered block. */
@Composable
private fun EmbedBlock(
    target: String,
    content: String?,
    baseStyle: TextStyle,
    onWikiLinkClick: (String) -> Unit,
) {
    val theme = LocalAppTheme.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .background(theme.colors.backgroundSecondary, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        BasicText(
            text = AnnotatedString("⊞ $target"),
            style = baseStyle.copy(color = theme.colors.secondaryFont, fontSize = 12.sp),
        )
        if (content == null) {
            BasicText(
                text = AnnotatedString("⚠ $target"),
                style = baseStyle.copy(color = theme.colors.secondaryFont.copy(alpha = 0.7f), fontSize = 13.sp),
            )
        } else {
            content.lineSequence().forEach { line ->
                if (line.isBlank()) return@forEach
                val heading = EMBED_HEADING.matchEntire(line.trimEnd())
                if (heading != null) {
                    BasicText(
                        text = AnnotatedString(heading.groupValues[2]),
                        style = baseStyle.copy(
                            fontWeight = FontWeight.Bold,
                            color = theme.colors.primaryFont,
                        ),
                    )
                } else {
                    BasicText(
                        modifier = Modifier.fillMaxWidth(),
                        text = readerAnnotated(RowType.Paragraph, line, theme.primaryColor, onWikiLinkClick),
                        style = baseStyle.copy(color = theme.colors.primaryFont),
                    )
                }
            }
        }
    }
}

private val QUERY_ROW = Regex("""^/query\s+(.+)$""")

/** The predicates of a `/query …` dataview line, or null if the row isn't one. */
private fun queryPredicatesOrNull(text: String): String? =
    QUERY_ROW.matchEntire(text.trim())?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }

/** A dataview query result (B2): the predicates header, then matching rows as clickable links. */
@Composable
private fun QueryBlock(
    predicates: String,
    results: List<String>?,
    baseStyle: TextStyle,
    onWikiLinkClick: (String) -> Unit,
) {
    val theme = LocalAppTheme.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .background(theme.colors.backgroundSecondary, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        BasicText(
            text = AnnotatedString("⌕ $predicates"),
            style = baseStyle.copy(color = theme.colors.secondaryFont, fontSize = 12.sp),
        )
        val rows = results.orEmpty()
        if (rows.isEmpty()) {
            BasicText(
                text = AnnotatedString("—"),
                style = baseStyle.copy(color = theme.colors.secondaryFont.copy(alpha = 0.7f), fontSize = 13.sp),
            )
        } else {
            rows.forEach { name ->
                BasicText(
                    modifier = Modifier.fillMaxWidth(),
                    text = buildAnnotatedString {
                        withLink(
                            LinkAnnotation.Clickable(
                                tag = name,
                                linkInteractionListener = LinkInteractionListener { onWikiLinkClick("row:$name") },
                            )
                        ) {
                            withStyle(SpanStyle(color = theme.primaryColor, fontWeight = FontWeight.Medium)) {
                                append("•  $name")
                            }
                        }
                    },
                    style = baseStyle,
                )
            }
        }
    }
}

private fun InlineSpan.spanStyle(): SpanStyle = SpanStyle(
    fontWeight = if (bold) FontWeight.Bold else null,
    fontStyle = if (italic) FontStyle.Italic else null,
    fontFamily = if (code) FontFamily.Monospace else null,
)

private fun rowTextStyle(
    type: RowType,
    base: TextStyle,
    primary: androidx.compose.ui.graphics.Color,
): TextStyle = when (type) {
    RowType.Heading1 -> base.copy(fontWeight = FontWeight.Bold, fontSize = 32.sp, color = primary)
    RowType.Heading2 -> base.copy(fontWeight = FontWeight.Bold, fontSize = 24.sp, color = primary)
    RowType.Heading3 -> base.copy(fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = primary)
    RowType.Code -> base.copy(fontFamily = FontFamily.Monospace, color = primary)
    else -> base.copy(color = primary)
}
