package com.moly3.cedarjam.pages.page_annotations.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.func.navigationBarsPaddingCJ
import com.moly3.cedarjam.core.ui.func.wstatusBarsPaddingCJ
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.pages.page_annotations.AnnotationSort
import com.moly3.cedarjam.pages.page_annotations.AnnotationsComponent
import com.moly3.cedarjam.pages.page_annotations.ui.internal.AnnotationCard
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.all_books
import com.moly3.cedarjam.ui.annotations
import com.moly3.cedarjam.ui.no_annotations
import com.moly3.cedarjam.ui.sort_book
import com.moly3.cedarjam.ui.sort_by
import com.moly3.cedarjam.ui.sort_date_newest
import com.moly3.cedarjam.ui.sort_date_oldest
import com.moly3.cedarjam.ui.sort_page
import org.jetbrains.compose.resources.stringResource

@Composable
fun AnnotationSort.label(): String = when (this) {
    AnnotationSort.DateNewest -> stringResource(Res.string.sort_date_newest)
    AnnotationSort.DateOldest -> stringResource(Res.string.sort_date_oldest)
    AnnotationSort.Book -> stringResource(Res.string.sort_book)
    AnnotationSort.Page -> stringResource(Res.string.sort_page)
}

@Composable
fun AnnotationsPage(component: AnnotationsComponent) {
    val state by component.state.collectAsState()
    val theme = LocalAppTheme.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.colors.backgroundSecondary)
            .wstatusBarsPaddingCJ()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CJText(
                text = "${stringResource(Res.string.annotations)} · ${state.totalCount}",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            // Book filter.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    text = stringResource(Res.string.all_books),
                    selected = state.selectedBook == null,
                    onClick = { component.onSelectBook(null) }
                )
                state.books.forEach { book ->
                    FilterChip(
                        text = "${book.name} (${book.count})",
                        selected = state.selectedBook == book.relativePath,
                        onClick = { component.onSelectBook(book.relativePath) }
                    )
                }
            }

            // Sort.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CJText(
                    text = stringResource(Res.string.sort_by),
                    fontSize = 12.sp,
                    color = theme.colors.secondaryFont
                )
                AnnotationSort.entries.forEach { sort ->
                    FilterChip(
                        text = sort.label(),
                        selected = state.sort == sort,
                        onClick = { component.onSetSort(sort) }
                    )
                }
            }
        }

        if (state.items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CJText(
                    text = stringResource(Res.string.no_annotations),
                    fontSize = 14.sp,
                    color = theme.colors.secondaryFont
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 220.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPaddingCJ(),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items = state.items, key = { it.id.value }) { item ->
                    AnnotationCard(
                        item = item,
                        onClick = { component.onOpenAnnotation(item) },
                        onAddTag = { component.onAddTag(item) },
                        onRemoveTag = { component.onRemoveTag(it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val theme = LocalAppTheme.current
    val background = if (selected) theme.primaryColor else theme.colors.backgroundPrimary
    val textColor = if (selected) Color.White else theme.colors.primaryFont
    CJText(
        text = text,
        fontSize = 12.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        color = textColor,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}
