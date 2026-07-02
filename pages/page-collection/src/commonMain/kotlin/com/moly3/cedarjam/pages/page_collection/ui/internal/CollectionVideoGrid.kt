package com.moly3.cedarjam.pages.page_collection.ui.internal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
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
import vector.collection.Youtube
import vector.collection.FileAttach01
import com.moly3.cedarjam.core.ui.func.rememberPdfBitmap
import coil3.compose.AsyncImage
import androidx.compose.foundation.border
import androidx.compose.runtime.*
import com.mohamedrejeb.compose.dnd.drop.dropTarget
import com.moly3.cedarjam.core.domain.func.pathWrapper
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.WorkspacePresentation
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.compositions.LocalDragAndDrop
import com.moly3.cedarjam.core.ui.model.FileTreeItemPresentation
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.no_video
import com.moly3.cedarjam.ui.open_pdf
import com.moly3.cedarjam.ui.play_video
import com.moly3.cedarjam.ui.stars_count
import org.jetbrains.compose.resources.stringResource
import com.moly3.cedarjam.core.ui.uikit.NeumorphicShape
import kotlinx.collections.immutable.ImmutableList

@Composable
internal fun CollectionVideoGrid(
    rows: ImmutableList<CollectionRowDTO>,
    workspace: WorkspacePresentation?,
    onRowClick: (CollectionRowDTO) -> Unit,
    onSetDocument: (FileTreeItemPresentation, CollectionRowDTO) -> Unit,
    onPointsChange: (CollectionRowDTO, Long) -> Unit,
    onOpenWebLink: (String) -> Unit,
    onOpenDocument: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 200.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        items(rows, key = { it.id.value }) { row ->
            VideoCard(
                row = row,
                workspace = workspace,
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
private fun VideoCard(
    row: CollectionRowDTO,
    workspace: WorkspacePresentation?,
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
                key = "videoTargetKey: ${row.id}",
                state = dragAndDropState,
                onDragEnter = { isDragTarget = true },
                onDragExit = { isDragTarget = false },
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
                // Video Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(LocalAppTheme.current.colors.backgroundSecondary),
                    contentAlignment = Alignment.Center
                ) {
                    val youtubeUrl = row.webLink
                    val youtubeThumbnail = remember(youtubeUrl) { getYoutubeThumbnailUrl(youtubeUrl) }
                    val imgRelativePath = row.imgRelativePath
                    val pdfBitmap = rememberPdfBitmap(
                        if (youtubeThumbnail.isNullOrEmpty() && imgRelativePath.isNullOrEmpty() && row.fileRelativePath?.endsWith(".pdf", ignoreCase = true) == true) {
                            row.fileRelativePath
                        } else null
                    )

                    if (!youtubeThumbnail.isNullOrEmpty()) {
                        AsyncImage(
                            model = youtubeThumbnail,
                            contentDescription = row.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (!imgRelativePath.isNullOrEmpty() && workspace != null) {
                        val absolutePath = pathWrapper(workspace.absolutePath, imgRelativePath).toString()
                        AsyncImage(
                            model = absolutePath,
                            contentDescription = row.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (pdfBitmap != null) {
                        Image(
                            bitmap = pdfBitmap,
                            contentDescription = row.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        CJText(
                            text = stringResource(Res.string.no_video),
                            color = LocalAppTheme.current.colors.primaryFont.copy(alpha = 0.5f)
                        )
                    }

                    // Centered Play overlay
                    if (!youtubeUrl.isNullOrEmpty()) {
                        val isYoutube = youtubeThumbnail != null
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(
                                    color = Color.Black.copy(alpha = 0.6f),
                                    shape = CircleShape
                                )
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.3f),
                                    shape = CircleShape
                                )
                                .align(Alignment.Center)
                                .clickable {
                                    onOpenWebLink(youtubeUrl)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = rememberVectorPainter(if (isYoutube) Youtube else FileAttach01),
                                contentDescription = stringResource(Res.string.play_video),
                                modifier = Modifier.size(24.dp),
                                colorFilter = ColorFilter.tint(if (isYoutube) Color(0xFFFF0000) else Color.White)
                            )
                        }
                    }

                    // PDF Button Overlay
                    val pdfPath = row.fileRelativePath
                    val isPdf = pdfPath?.endsWith(".pdf", ignoreCase = true) == true
                    if (isPdf) {
                        Box(
                            modifier = Modifier
                                .padding(8.dp)
                                .size(32.dp)
                                .align(Alignment.TopStart)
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
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Title
                CJText(
                    text = row.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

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
                        CJText(
                            text = "${row.currentProgress?.toInt() ?: 0} / ${row.progressMax?.toInt() ?: 0}",
                            fontSize = 12.sp,
                            color = LocalAppTheme.current.colors.primaryFont.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }
    )
}
