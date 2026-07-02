package com.moly3.cedarjam.pages.page_annotations.ui.internal

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.func.rememberPdfCropThumbnail
import com.moly3.cedarjam.core.ui.func.rememberPdfThumbnail
import com.moly3.cedarjam.core.ui.uikit.CJCircularProgressIndicator
import com.moly3.cedarjam.core.ui.uikit.CJTagChip
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.pages.page_annotations.AnnotationItem
import com.moly3.cedarjam.pages.page_annotations.AnnotationTag
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.add_tag
import com.moly3.cedarjam.ui.page_number
import org.jetbrains.compose.resources.stringResource
import vector.Add
import vector.CloseSM

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnnotationCard(
    item: AnnotationItem,
    onClick: () -> Unit,
    onAddTag: () -> Unit,
    onRemoveTag: (AnnotationTag) -> Unit,
) {
    val theme = LocalAppTheme.current

    // Both come from a single cached PDF render (shared page key), persisted as WebP
    // in the workspace — so scrolling the grid never re-renders a page.
    val pageBitmap = rememberPdfThumbnail(item.bookRelativePath, item.page)
    val cropBitmap = rememberPdfCropThumbnail(
        bookRelativePath = item.bookRelativePath,
        page = item.page,
        x = item.x,
        y = item.y,
        width = item.width,
        height = item.height,
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(theme.colors.backgroundPrimary)
            .clickable { onClick() }
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // The highlighted region — the annotation itself.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp, max = 200.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            if (cropBitmap != null) {
                Image(
                    bitmap = cropBitmap,
                    contentDescription = item.description,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                CJCircularProgressIndicator(modifier = Modifier.padding(16.dp))
            }
        }

        if (item.description.isNotBlank()) {
            CJText(
                text = item.description,
                fontSize = 13.sp,
                maxLines = 4,
                color = theme.colors.primaryFont
            )
        }

        // Source: book + page.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CJText(
                text = item.bookName,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                modifier = Modifier.weight(1f, fill = false),
                color = theme.colors.secondaryFont
            )
            CJText(
                text = stringResource(Res.string.page_number, item.page.toString()),
                fontSize = 11.sp,
                color = theme.colors.secondaryFont
            )
        }

        // Linked references — the card the highlight was captured onto and its tags,
        // plus an always-present affordance to attach another tag.
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item.rowName?.let {
                LinkChip(
                    text = it,
                    accent = theme.primaryColor,
                    modifier = Modifier.align(Alignment.CenterVertically),
                )
            }
            item.tags.forEach { tag ->
                val accent = tag.color.takeIf { it != Color.Unspecified } ?: theme.primaryColor
                CJTagChip(
                    name = tag.name,
                    color = tag.color,
                    modifier = Modifier.align(Alignment.CenterVertically),
                    trailing = {
                        Image(
                            painter = rememberVectorPainter(CloseSM),
                            contentDescription = null,
                            modifier = Modifier
                                .size(13.dp)
                                .clip(CircleShape)
                                .clickable { onRemoveTag(tag) },
                            colorFilter = ColorFilter.tint(accent),
                        )
                    },
                )
            }
            AddTagChip(
                onClick = onAddTag,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
        }

        // Page preview underneath, so the annotation reads in the context of its page.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            if (pageBitmap != null) {
                Image(
                    bitmap = pageBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                CJCircularProgressIndicator(modifier = Modifier.padding(16.dp))
            }
        }
    }
}

@Composable
private fun LinkChip(text: String, accent: Color, modifier: Modifier = Modifier) {
    CJText(
        text = text,
        fontSize = 11.sp,
        color = accent,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(accent.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

/** A dashed-feel pill that opens the tag picker to attach a tag to the annotation. */
@Composable
private fun AddTagChip(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val theme = LocalAppTheme.current
    val accent = theme.colors.secondaryFont
    Row(
        modifier = modifier
            .height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.10f))
            .clickable { onClick() }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Image(
            painter = rememberVectorPainter(Add),
            contentDescription = null,
            modifier = Modifier.size(12.dp),
            colorFilter = ColorFilter.tint(accent),
        )
        CJText(
            text = stringResource(Res.string.add_tag),
            color = accent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}
