package com.moly3.cedarjam.core.ui.uikit

import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import coil3.size.Size
import com.moly3.cedarjam.core.domain.func.pathWrapper
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.FileTypeExt
import com.moly3.cedarjam.core.domain.model.TimeMachine
import com.moly3.cedarjam.core.domain.model.toFileType
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.func.dpSize
import com.moly3.cedarjam.core.ui.func.rememberCanvasImage
import com.moly3.cedarjam.core.ui.func.rememberPdfImage
import com.moly3.cedarjam.pages.page_home.ui.internal.TimeMachineAnnotation
import com.moly3.lazyflow.FlowItemSize
import com.moly3.lazyflow.FlowOrientation
import com.moly3.lazyflow.items
import com.moly3.lazyflow.ui.LazyFlow
import com.moly3.lazyflow.ui.LazyFlowState
import vector.Data

@Composable
fun TimeMachineItem(
    modifier: Modifier,
    workspaceFullPath: String,
    item: TimeMachine,
    fileSize: DpSize,
    onClick: () -> Unit
) {
    NeumorphicShape(
        modifier = modifier,
        buttonShape = RoundedCornerShape(16.dp),
        strength = 0.01f,
        pressedIconColor = Color.Yellow,
        unpressedIconColor = Color.Red,
        isShowBigGradient = false,
        shadowConfig = NeumorphicShadowConfig(
            lightShadowRadius = 0.1f,
            darkShadowRadius = 0.1f,
            pressedShadowRadius = 14f,
            pressedShadowOffset = Offset(0f, 0f),
            elevationStrength = 10f
        ),
        content = {
            Box(Modifier.fillMaxSize()) {
                when (item) {
                    is TimeMachine.Annotation -> {
                        TimeMachineAnnotation(
                            workspaceFullPath = workspaceFullPath,
                            item = item
                        )
                    }

                    is TimeMachine.Collection -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center).padding(horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = rememberVectorPainter(Data),
                                contentDescription = null,
                                modifier = Modifier.height(75.dp),
                                contentScale = ContentScale.FillHeight,
                                colorFilter = ColorFilter.tint(LocalAppTheme.current.colors.icon)
                            )
                            CJText(text = item.collection.name)
                        }
                    }

                    is TimeMachine.FileNode -> {
                        when (item.file.name.extension.toFileType()) {
                            FileTypeExt.None -> {}
                            FileTypeExt.Pdf -> {
                                val pdfImg = rememberPdfImage(
                                    workspaceFullPath = workspaceFullPath,
                                    item.file.getFullPath()
                                )
                                if (pdfImg != null) {
                                    AsyncImage(
                                        modifier = Modifier
                                            .padding(top = 16.dp)
                                            .align(Alignment.TopCenter)
                                            .width(75.dp),
                                        model = pdfImg,
                                        contentDescription = null,
                                        contentScale = ContentScale.FillWidth
                                    )
                                }
                            }

                            FileTypeExt.Image -> {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalPlatformContext.current)
                                        .data(item.file.getFullPath())
                                        .size(Size.ORIGINAL.let { _ ->
                                            Size(
                                                fileSize.width.value.toInt(),
                                                fileSize.height.value.toInt()
                                            )
                                        }) // or use a real px size
                                        .precision(Precision.INEXACT)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    filterQuality = FilterQuality.Low,
                                    contentScale = ContentScale.Crop
                                )
                            }

                            FileTypeExt.Video -> {}
                            FileTypeExt.Text -> {

                            }

                            FileTypeExt.Mid -> {}
                            FileTypeExt.Canvas -> {
                                val canvasImg = rememberCanvasImage(
                                    workspaceFullPath = workspaceFullPath,
                                    fullPath = item.file.getFullPath()
                                )
                                if (canvasImg != null) {
                                    AsyncImage(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(8.dp)
                                            .padding(bottom = 36.dp),
                                        model = canvasImg,
                                        contentDescription = null,
                                        alignment = Alignment.Center,
                                        contentScale = ContentScale.Fit
                                    )
                                }
                            }
                        }
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(40.dp)
                                .background(
                                    LocalAppTheme.current.colors.icon.copy(
                                        alpha = 0.8f
                                    )
                                )
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            CJText(text = item.file.getFullName())
                        }

                    }

                    is TimeMachine.Row -> {
                        TimeMachineRowContent(
                            row = item.row,
                            workspaceFullPath = workspaceFullPath,
                            fileSize = fileSize
                        )
                    }

                    is TimeMachine.Tag -> {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp)
                                .fillMaxHeight(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            val hashColor = remember(item.tag.color) {
                                if (item.tag.color.luminance() > 0.5f) {
                                    Color.Black
                                } else {
                                    Color.White
                                }
                            }

                            Box(
                                Modifier
                                    .size(40.dp)
                                    .background(item.tag.color, shape = CircleShape)
                                    .clip(CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                CJText(
                                    text = "#",
                                    color = hashColor, // Important
                                    fontSize = 24.sp,
                                    modifier = Modifier
                                )
                            }
                            Column {
                                CJText(
                                    text = "#${item.tag.name}",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }) {
        onClick()
    }
}

/**
 * Clean preview of a collection row on the home grid: its cover image, a PDF
 * preview, or — for a vocabulary row — the word with its translation and
 * pronunciation. Never dumps the raw DTO.
 */
@Composable
private fun BoxScope.TimeMachineRowContent(
    row: CollectionRowDTO,
    workspaceFullPath: String,
    fileSize: DpSize
) {
    val img = row.imgRelativePath
    val isPdf = remember(row.fileRelativePath) {
        row.fileRelativePath?.endsWith(".pdf", ignoreCase = true) == true
    }

    when {
        !img.isNullOrEmpty() -> {
            val absolutePath = remember(img, workspaceFullPath) {
                pathWrapper(workspaceFullPath, img).pathString
            }
            AsyncImage(
                model = ImageRequest.Builder(LocalPlatformContext.current)
                    .data(absolutePath)
                    .size(Size(fileSize.width.value.toInt(), fileSize.height.value.toInt()))
                    .precision(Precision.INEXACT)
                    .crossfade(true)
                    .build(),
                contentDescription = row.name,
                modifier = Modifier.fillMaxSize(),
                filterQuality = FilterQuality.Low,
                contentScale = ContentScale.Crop
            )
            RowNameBar(name = row.name)
        }

        isPdf -> {
            val ful = remember(row.fileRelativePath, workspaceFullPath) {
                pathWrapper(workspaceFullPath, row.fileRelativePath ?: "").pathString
            }
            val pdfImg = rememberPdfImage(workspaceFullPath, ful)
            if (pdfImg != null) {
                AsyncImage(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                        .width(75.dp),
                    model = pdfImg,
                    contentDescription = row.name,
                    contentScale = ContentScale.FillWidth
                )
            }
            RowNameBar(name = row.name)
        }

        else -> {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CJText(
                    text = row.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    textAlign = TextAlign.Center
                )
                row.translation?.takeIf { it.isNotBlank() }?.let {
                    CJText(
                        text = it,
                        fontSize = 13.sp,
                        color = LocalAppTheme.current.colors.secondaryFont,
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                }
                row.pronunciation?.takeIf { it.isNotBlank() }?.let {
                    CJText(
                        text = it,
                        fontSize = 12.sp,
                        color = LocalAppTheme.current.colors.secondaryFont,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun BoxScope.RowNameBar(name: String) {
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .height(40.dp)
            .background(LocalAppTheme.current.colors.icon.copy(alpha = 0.8f))
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        CJText(text = name, maxLines = 1)
    }
}

@Composable
fun TimeMachineList(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    workspaceFullPath: String,
    scrollState: LazyFlowState,
    list: List<TimeMachine>,
    onClick: (TimeMachine) -> Unit
) {
    val density = LocalDensity.current
    val size1 = remember(density) {
        DpSize(150.dp, 150.dp)
    }
    val size2 = remember(density) {
        DpSize(250.dp, 150.dp)
    }
    LazyFlow(
        modifier = modifier.fillMaxSize(),
        state = scrollState,
        contentPadding = contentPadding,
        orientation = FlowOrientation.Row,
        horizontalGap = 8.dp,
        verticalGap = 8.dp
    ) {
        items(
            list,
            key = { it },
            size = {
                val dpSize = when (it) {
                    is TimeMachine.Annotation -> size2
                    is TimeMachine.Collection -> size1
                    is TimeMachine.FileNode -> size1
                    is TimeMachine.Row -> size1
                    is TimeMachine.Tag -> size2
                }
                FlowItemSize.Exact(dpSize)
            }) {
            val modifier = Modifier.size(it.dpSize())
            TimeMachineItem(
                modifier = modifier,
                item = it,
                workspaceFullPath = workspaceFullPath,
                fileSize = size1,
                onClick = {
                    onClick(it)
                }
            )
        }
    }
}