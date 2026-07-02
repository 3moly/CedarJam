package com.moly3.cedarjam.pages.page_collection.ui.internal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import vector.Star
import vector.collection.File05
import vector.collection.FileAttach01
import vector.collection.Youtube
import com.moly3.cedarjam.core.ui.func.rememberPdfBitmap
import coil3.compose.AsyncImage
import androidx.compose.foundation.border
import androidx.compose.runtime.*
import com.moly3.cedarjam.core.ui.service.TtsState
import com.mohamedrejeb.compose.dnd.drop.dropTarget
import com.moly3.cedarjam.core.domain.func.pathWrapper
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.WorkspacePresentation
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.compositions.LocalDragAndDrop
import com.moly3.cedarjam.core.ui.model.FileTreeItemPresentation
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.completed
import com.moly3.cedarjam.ui.no_image
import com.moly3.cedarjam.ui.open_link
import com.moly3.cedarjam.ui.open_pdf
import com.moly3.cedarjam.ui.stars_count
import org.jetbrains.compose.resources.stringResource
import com.moly3.cedarjam.core.ui.uikit.NeumorphicShape
import kotlinx.collections.immutable.ImmutableList

@Composable
internal fun CollectionMediaGrid(
    rows: ImmutableList<CollectionRowDTO>,
    workspace: WorkspacePresentation?,
    language: String,
    onRowClick: (CollectionRowDTO) -> Unit,
    onSetDocument: (FileTreeItemPresentation, CollectionRowDTO) -> Unit,
    onPointsChange: (CollectionRowDTO, Long) -> Unit,
    onOpenWebLink: (String) -> Unit,
    onOpenDocument: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        items(rows, key = { it.id.value }) { row ->
            MediaCard(
                row = row,
                workspace = workspace,
                language = language,
                onSetDocument = onSetDocument,
                onPointsChange = onPointsChange,
                onOpenWebLink = onOpenWebLink,
                onOpenDocument = onOpenDocument,
                onClick = { onRowClick(row) }
            )
        }
    }
}

@Composable
private fun MediaCard(
    row: CollectionRowDTO,
    workspace: WorkspacePresentation?,
    language: String,
    onSetDocument: (FileTreeItemPresentation, CollectionRowDTO) -> Unit,
    onPointsChange: (CollectionRowDTO, Long) -> Unit,
    onOpenWebLink: (String) -> Unit,
    onOpenDocument: (String) -> Unit,
    onClick: () -> Unit
) {
    val dragAndDropState = LocalDragAndDrop.current
    var isDragTarget by remember { mutableStateOf(false) }

    NeumorphicShape(
        modifier = Modifier
            .fillMaxWidth()
            .dropTarget(
                key = "targetKey: ${row.id}",
                state = dragAndDropState,
                onDragEnter = {
                    isDragTarget = true
                },
                onDragExit = {
                    isDragTarget = false
                },
                onDrop = { state ->
                    isDragTarget = false
                    onSetDocument(state.data, row)
                }
            )
            .let {
                if (isDragTarget) {
                    it.border(3.dp, LocalAppTheme.current.primaryColor, RoundedCornerShape(12.dp))
                } else {
                    it
                }
            }
            .clickable(onClick = onClick),
        buttonShape = RoundedCornerShape(12.dp),
        content = {
            Column(
                modifier = Modifier.padding(12.dp)
            ) {
                // Image Placeholder / AsyncImage
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(3f / 4f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(LocalAppTheme.current.colors.backgroundSecondary),
                    contentAlignment = Alignment.Center
                ) {
                    val imgRelativePath = row.imgRelativePath
                    val pdfBitmap = rememberPdfBitmap(if (imgRelativePath.isNullOrEmpty() && row.fileRelativePath?.endsWith(".pdf", ignoreCase = true) == true) row.fileRelativePath else null)

                    if (!imgRelativePath.isNullOrEmpty() && workspace != null) {
                        val absolutePath = pathWrapper(workspace.absolutePath, imgRelativePath).toString()
                        AsyncImage(
                            model = absolutePath,
                            contentDescription = row.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (pdfBitmap != null) {
                        Image(
                            bitmap = pdfBitmap,
                            contentDescription = row.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        CJText(
                            text = stringResource(Res.string.no_image),
                            color = LocalAppTheme.current.colors.primaryFont.copy(alpha = 0.5f)
                        )
                    }

                    val isCompleted = row.isCompleted || (row.currentProgress != null && row.progressMax != null && row.progressMax!! > 0 && row.currentProgress!! >= row.progressMax!!)
                    if (isCompleted) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                                .background(
                                    color = Color(0xFF2E7D32).copy(alpha = 0.9f),
                                    shape = RoundedCornerShape(4.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                CJText(
                                    text = "✓",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                CJText(
                                    text = stringResource(Res.string.completed).uppercase(),
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Direct-action overlay buttons
                    val pdfPath = row.fileRelativePath
                    val isPdf = pdfPath?.endsWith(".pdf", ignoreCase = true) == true
                    val webLink = row.webLink

                    if (isPdf || !webLink.isNullOrEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isPdf) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(
                                            color = LocalAppTheme.current.colors.backgroundPrimary.copy(alpha = 0.85f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = LocalAppTheme.current.primaryColor.copy(alpha = 0.5f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            onOpenDocument(pdfPath)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = rememberVectorPainter(File05),
                                        contentDescription = stringResource(Res.string.open_pdf),
                                        modifier = Modifier.size(16.dp),
                                        colorFilter = ColorFilter.tint(LocalAppTheme.current.primaryColor)
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.size(32.dp))
                            }

                            if (!webLink.isNullOrEmpty()) {
                                val isYoutube = getYoutubeThumbnailUrl(webLink) != null
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(
                                            color = LocalAppTheme.current.colors.backgroundPrimary.copy(alpha = 0.85f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = (if (isYoutube) Color(0xFFFF0000) else LocalAppTheme.current.primaryColor).copy(alpha = 0.5f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            onOpenWebLink(webLink)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = rememberVectorPainter(if (isYoutube) Youtube else FileAttach01),
                                        contentDescription = stringResource(Res.string.open_link),
                                        modifier = Modifier.size(16.dp),
                                        colorFilter = ColorFilter.tint(if (isYoutube) Color(0xFFFF0000) else LocalAppTheme.current.primaryColor)
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.size(32.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Title with TTS Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CJText(
                        text = row.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    CJText(
                        text = "🔊",
                        modifier = Modifier
                            .clickable { TtsState.speak(row.name, language) }
                            .padding(4.dp),
                        fontSize = 16.sp
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Subtitle / Info
                if (!row.translation.isNullOrEmpty()) {
                    CJText(
                        text = row.translation ?: "",
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = LocalAppTheme.current.colors.primaryFont.copy(alpha = 0.7f)
                    )
                }

                // Stars and Progress Row
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 1..5) {
                            val isFilled = i <= row.points
                            val starColor = if (isFilled) Color(0xFFFFC107) else LocalAppTheme.current.colors.icon.copy(alpha = 0.3f)
                            Image(
                                painter = rememberVectorPainter(Star),
                                contentDescription = stringResource(Res.string.stars_count, i),
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable {
                                        val newRating = if (row.points == i.toLong()) 0L else i.toLong()
                                        onPointsChange(row, newRating)
                                    },
                                colorFilter = ColorFilter.tint(starColor)
                            )
                        }
                    }

                    if (row.progressMax != null && row.progressMax!! > 0) {
                        val isCompleted = row.isCompleted || (row.currentProgress != null && row.progressMax != null && row.progressMax!! > 0 && row.currentProgress!! >= row.progressMax!!)
                        CJText(
                            text = "${row.currentProgress?.toInt() ?: 0} / ${row.progressMax?.toInt() ?: 0}",
                            fontSize = 12.sp,
                            color = if (isCompleted) Color(0xFF2E7D32) else LocalAppTheme.current.colors.primaryFont.copy(alpha = 0.6f),
                            fontWeight = if (isCompleted) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    )
}
