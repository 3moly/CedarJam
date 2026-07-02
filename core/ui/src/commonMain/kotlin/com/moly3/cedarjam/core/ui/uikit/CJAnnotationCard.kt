package com.moly3.cedarjam.core.ui.uikit

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.func.rememberPdfCropThumbnail
import vector.collection.Annotation

/**
 * A rich card for a PDF annotation/highlight. The leading media is a cached crop
 * of the exact highlighted region (via [rememberPdfCropThumbnail]); when the crop
 * isn't available it falls back to the annotation glyph. The body shows the note's
 * text, a page badge, and the source document.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CJAnnotationCard(
    pdfRelativePath: String?,
    page: Int,
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    description: String,
    modifier: Modifier = Modifier,
    tags: List<TagDTO> = emptyList(),
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val theme = LocalAppTheme.current
    val crop = rememberPdfCropThumbnail(pdfRelativePath, page, x, y, width, height)

    NeumorphicShape(
        modifier = modifier.fillMaxWidth(),
        buttonShape = RoundedCornerShape(12.dp),
        content = { _ ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(58.dp)
                        .height(42.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(theme.colors.backgroundPrimary),
                    contentAlignment = Alignment.Center,
                ) {
                    if (crop != null) {
                        Image(
                            bitmap = crop,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Image(
                            painter = rememberVectorPainter(Annotation),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            colorFilter = ColorFilter.tint(theme.primaryColor),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    CJText(
                        text = description.ifBlank { "Annotation" },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = theme.colors.primaryFont,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(theme.primaryColor.copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                        ) {
                            CJText(
                                text = "p.$page",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = theme.primaryColor,
                            )
                        }
                        pdfRelativePath?.substringAfterLast('/')?.takeIf { it.isNotBlank() }?.let { name ->
                            CJText(
                                text = name,
                                fontSize = 11.sp,
                                color = theme.colors.secondaryFont,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (tags.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            tags.forEach { tag ->
                                CJTagChip(name = tag.name, color = tag.color)
                            }
                        }
                    }
                }
                if (trailing != null) trailing()
            }
        },
        onClick = onClick,
    )
}
