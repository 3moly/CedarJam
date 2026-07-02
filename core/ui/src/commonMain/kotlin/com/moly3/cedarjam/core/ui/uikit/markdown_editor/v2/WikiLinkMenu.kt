package com.moly3.cedarjam.core.ui.uikit.markdown_editor.v2

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.moly3.cedarjam.core.domain.features.mdprops.WikiLinkSyntax
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.uikit.CJText
import vector.Tag
import vector.collection.File05
import vector.collection.Note

/**
 * The `[[` autocomplete menu (E1.2), styled to match the app (LocalAppTheme + CJText),
 * not raw Material. Anchored under the active row while the caret is inside an open
 * `[[…` token. Purely presentational: filtering and keyboard navigation (the
 * [selectedIndex]) are owned by the caller; this renders the list, shows a per-type
 * icon, and reports clicks.
 */
@Composable
fun WikiLinkMenu(
    suggestions: List<WikiLinkSuggestion>,
    selectedIndex: Int,
    onSelect: (WikiLinkSuggestion) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    offset: IntOffset = IntOffset.Zero,
) {
    if (suggestions.isEmpty()) return
    val theme = LocalAppTheme.current

    val listState = rememberLazyListState()
    LaunchedEffect(selectedIndex) {
        if (selectedIndex in suggestions.indices) listState.animateScrollToItem(selectedIndex)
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
                .widthIn(min = 240.dp, max = 360.dp)
                .heightIn(max = 280.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(theme.colors.backgroundSecondary)
                .border(1.dp, theme.colors.statusBarBorder, RoundedCornerShape(12.dp)),
            contentPadding = PaddingValues(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            itemsIndexed(suggestions, key = { _, s -> s.insertText + "|" + s.label }) { index, s ->
                WikiLinkMenuItem(
                    suggestion = s,
                    selected = index == selectedIndex,
                    onClick = { onSelect(s) },
                )
            }
        }
    }
}

private fun WikiLinkSuggestion.icon(): ImageVector = when {
    insertText.startsWith(WikiLinkSyntax.TAG_PREFIX, ignoreCase = true) -> Tag
    insertText.startsWith(WikiLinkSyntax.ROW_PREFIX, ignoreCase = true) -> Note
    else -> File05
}

@Composable
private fun WikiLinkMenuItem(
    suggestion: WikiLinkSuggestion,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val theme = LocalAppTheme.current
    val bg = if (selected) theme.primaryColor.copy(alpha = 0.14f) else androidx.compose.ui.graphics.Color.Transparent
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
                .size(24.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = rememberVectorPainter(suggestion.icon()),
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                colorFilter = ColorFilter.tint(accent),
            )
        }
        Spacer(Modifier.width(10.dp))
        CJText(
            text = suggestion.label,
            modifier = Modifier.weight(1f),
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = theme.colors.primaryFont,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        suggestion.secondary?.let { sub ->
            Spacer(Modifier.width(8.dp))
            CJText(
                text = sub,
                fontSize = 11.sp,
                color = theme.colors.secondaryFont,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
