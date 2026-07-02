package com.moly3.cedarjam.core.ui.uikit.markdown_editor.v2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.moly3.cedarjam.core.domain.features.mdprops.RowType
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.uikit.CJText

/**
 * The "/" block-type menu, styled to match the app (LocalAppTheme + CJText). Shown
 * anchored under the active row while the user is typing a slash command. Filtering
 * ([matches]) and keyboard navigation ([selectedIndex]) are owned by the caller;
 * this is a pure presentational component plus a selection callback.
 */
@Composable
fun SlashMenu(
    matches: List<RowType>,
    selectedIndex: Int,
    onSelect: (RowType) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    offset: IntOffset = IntOffset.Zero,
) {
    if (matches.isEmpty()) {
        onDismiss()
        return
    }
    val theme = LocalAppTheme.current
    val listState = rememberLazyListState()
    LaunchedEffect(selectedIndex) {
        if (selectedIndex in matches.indices) listState.animateScrollToItem(selectedIndex)
    }

    Popup(
        offset = offset,
        onDismissRequest = onDismiss,
        alignment = Alignment.TopStart,
        properties = PopupProperties(focusable = false),
    ) {
        LazyColumn(
            state = listState,
            modifier = modifier
                .widthIn(min = 240.dp, max = 320.dp)
                .heightIn(max = 300.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(theme.colors.backgroundSecondary)
                .border(1.dp, theme.colors.statusBarBorder, RoundedCornerShape(12.dp)),
            contentPadding = PaddingValues(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            itemsIndexed(matches, key = { _, t -> t.name }) { index, type ->
                SlashMenuItem(
                    type = type,
                    selected = index == selectedIndex,
                    onClick = { onSelect(type) },
                )
            }
        }
    }
}

@Composable
private fun SlashMenuItem(type: RowType, selected: Boolean, onClick: () -> Unit) {
    val theme = LocalAppTheme.current
    val bg = if (selected) theme.primaryColor.copy(alpha = 0.14f) else Color.Transparent
    val accent = if (selected) theme.primaryColor else theme.colors.icon
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            CJText(
                text = type.glyph,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column {
            CJText(
                text = type.menuLabel,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = theme.colors.primaryFont,
            )
            CJText(
                text = type.menuHint,
                fontSize = 11.sp,
                color = theme.colors.secondaryFont,
            )
        }
    }
}

/** Fuzzy-ish prefix match against the label, hint, or a short alias. */
internal fun RowType.matchesQuery(query: String): Boolean {
    if (query.isBlank()) return true
    val q = query.trim().lowercase()
    return menuLabel.lowercase().contains(q) ||
        menuHint.lowercase().contains(q) ||
        aliases.any { it.startsWith(q) }
}

private val RowType.aliases: List<String>
    get() = when (this) {
        RowType.Paragraph -> listOf("text", "p", "para")
        RowType.Heading1 -> listOf("h1", "heading", "title")
        RowType.Heading2 -> listOf("h2", "heading")
        RowType.Heading3 -> listOf("h3", "heading")
        RowType.BulletList -> listOf("bullet", "ul", "list", "-")
        RowType.NumberedList -> listOf("number", "ol", "list", "1.")
        RowType.Quote -> listOf("quote", "blockquote", ">")
        RowType.Code -> listOf("code", "snippet", "```")
        RowType.Image -> listOf("image", "img", "picture")
        RowType.Divider -> listOf("divider", "hr", "rule", "---")
    }

private val RowType.glyph: String
    get() = when (this) {
        RowType.Paragraph -> "¶"
        RowType.Heading1 -> "H1"
        RowType.Heading2 -> "H2"
        RowType.Heading3 -> "H3"
        RowType.BulletList -> "•"
        RowType.NumberedList -> "1."
        RowType.Quote -> "❝"
        RowType.Code -> "</>"
        RowType.Image -> "▣"
        RowType.Divider -> "—"
    }
