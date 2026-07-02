package com.moly3.cedarjam.pages.page_collection_row.ui.internal

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mohamedrejeb.compose.dnd.drop.dropTarget
import com.moly3.cedarjam.core.domain.func.formatEpochMillis
import com.moly3.cedarjam.core.domain.func.nowInMs
import com.moly3.cedarjam.core.domain.func.pathWrapper
import com.moly3.cedarjam.core.domain.model.CollectionDTO
import com.moly3.cedarjam.core.domain.model.CollectionId
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.CollectionViewType
import com.moly3.cedarjam.core.domain.model.RowId
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.compositions.LocalDragAndDrop
import com.moly3.cedarjam.core.ui.func.externalFileDropTarget
import com.moly3.cedarjam.core.ui.func.rememberPdfBitmap
import com.moly3.cedarjam.core.ui.func.wstatusBarsPaddingCJ
import com.moly3.cedarjam.core.domain.service.WorkspaceSession
import com.moly3.cedarjam.core.domain.model.UIState
import com.moly3.cedarjam.core.domain.model.FileTreeNode
import com.moly3.cedarjam.core.domain.model.FileName
import com.moly3.cedarjam.core.domain.func.hiddenDirectory
import kotlinx.coroutines.launch
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.FileKitType.File
import io.github.vinceglb.filekit.dialogs.openFilePicker
import io.github.vinceglb.filekit.extension
import io.github.vinceglb.filekit.nameWithoutExtension
import io.github.vinceglb.filekit.readBytes
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import vector.SearchMagnifyingGlass
import vector.FileAdd
import vector.collection.File05
import com.moly3.cedarjam.core.ui.func.pageControlsPadding
import com.moly3.cedarjam.core.ui.func.navigationBarsPaddingCJ
import com.moly3.cedarjam.core.ui.uikit.AppThemePreview
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.core.ui.uikit.CJTextField
import com.moly3.cedarjam.core.ui.uikit.CJSwitch
import com.moly3.cedarjam.core.ui.uikit.NeumorphicShape
import com.moly3.cedarjam.pages.page_collection_row.Intent
import com.moly3.cedarjam.pages.page_collection_row.State
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.add_image
import com.moly3.cedarjam.ui.example_sentence
import com.moly3.cedarjam.ui.file_path
import com.moly3.cedarjam.ui.gender
import com.moly3.cedarjam.ui.linked_references_tags
import com.moly3.cedarjam.ui.part_of_speech
import com.moly3.cedarjam.ui.mod_time
import com.moly3.cedarjam.ui.pdf_preview
import com.moly3.cedarjam.ui.pronunciation
import com.moly3.cedarjam.ui.stars_count
import com.moly3.cedarjam.ui.translation
import com.moly3.cedarjam.ui.web_link
import com.moly3.cedarjam.ui.srs_title
import com.moly3.cedarjam.ui.srs_next_review
import com.moly3.cedarjam.ui.srs_interval
import com.moly3.cedarjam.ui.srs_ease
import com.moly3.cedarjam.ui.srs_reviews
import com.moly3.cedarjam.ui.srs_lapses
import com.moly3.cedarjam.ui.srs_last_reviewed
import com.moly3.cedarjam.ui.progress_current
import com.moly3.cedarjam.ui.progress_max
import com.moly3.cedarjam.ui.completed
import com.moly3.cedarjam.ui.created_time
import com.moly3.cedarjam.ui.srs_no_history
import com.moly3.cedarjam.ui.progress
import com.moly3.cedarjam.ui.progress_label
import com.moly3.cedarjam.ui.due
import com.moly3.cedarjam.ui.unknown
import org.jetbrains.compose.resources.stringResource
import vector.Star

@Composable
internal fun PageContent(
    state: State,
    workspaceSession: WorkspaceSession?,
    onIntent: (Intent) -> Unit
) {
    val dragAndDropState = LocalDragAndDrop.current
    var isDragTarget by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    var isPickingWorkspaceFile by remember { mutableStateOf(false) }
    var fileSearchQuery by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .wstatusBarsPaddingCJ()
            .fillMaxSize()
            // OS desktop drag & drop: copy dropped photos/PDFs into the workspace + attach.
            .externalFileDropTarget(
                onDragChange = { isDragTarget = it },
                onDrop = { files -> onIntent(Intent.ImportDroppedFiles(files)) }
            )
            .dropTarget(
                key = "rowDetailsTarget",
                state = dragAndDropState,
                onDragEnter = { isDragTarget = true },
                onDragExit = { isDragTarget = false },
                onDrop = { dropState ->
                    isDragTarget = false
                    onIntent(Intent.SetDocumentToRow(dropState.data))
                }
            )
            .let {
                if (isDragTarget) {
                    it.border(4.dp, LocalAppTheme.current.primaryColor)
                } else {
                    it
                }
            }
    ) {
        if (state.collectionRow != null) {
            val row = state.collectionRow
            val imgBitmap = rememberPdfBitmap(row.fileRelativePath)
            val scrollState = rememberScrollState()
            val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current

            fun updateRow(updated: CollectionRowDTO) {
                onIntent(Intent.Update(updated))
            }

            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NameField(
                    collectionRow = row,
                    collection = state.collection,
                    scrollState = scrollState,
                    onIntent = onIntent
                )

                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val isWide = maxWidth >= 720.dp
                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(320.dp)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ImagePreviewCard(
                                    imgRelativePath = row.imgRelativePath,
                                    imgBitmap = imgBitmap,
                                    workspace = state.workspace,
                                    onClick = { onIntent(Intent.ImportImage) }
                                )

                                ProgressCard(
                                    row = row,
                                    updateRow = { updateRow(it) }
                                )

                                SrsCard(row = row, srsEnabled = state.collection?.srsEnabled == true)
                                Spacer(modifier = Modifier.height(80.dp))
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                DetailsCard(
                                    state = state,
                                    row = row,
                                    workspaceSession = workspaceSession,
                                    onPickWorkspaceFile = { isPickingWorkspaceFile = true },
                                    updateRow = { updateRow(it) },
                                    onIntent = onIntent,
                                    uriHandler = uriHandler
                                )

                                TagsCard(
                                    state = state,
                                    onIntent = onIntent
                                )
                                Spacer(modifier = Modifier.height(80.dp))
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ImagePreviewCard(
                                imgRelativePath = row.imgRelativePath,
                                imgBitmap = imgBitmap,
                                workspace = state.workspace,
                                onClick = { onIntent(Intent.ImportImage) }
                            )

                            ProgressCard(
                                row = row,
                                updateRow = { updateRow(it) }
                            )

                            DetailsCard(
                                state = state,
                                row = row,
                                workspaceSession = workspaceSession,
                                onPickWorkspaceFile = { isPickingWorkspaceFile = true },
                                updateRow = { updateRow(it) },
                                onIntent = onIntent,
                                uriHandler = uriHandler
                            )

                            SrsCard(row = row, srsEnabled = state.collection?.srsEnabled == true)

                            TagsCard(
                                state = state,
                                onIntent = onIntent
                            )
                            Spacer(modifier = Modifier.height(80.dp))
                        }
                    }
                }
            }
        }

        if (isPickingWorkspaceFile && state.collectionRow != null) {
            val row = state.collectionRow
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LocalAppTheme.current.colors.backgroundPrimary)
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CJText(
                            text = "Выбрать книгу из Workspace",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = LocalAppTheme.current.colors.primaryFont
                        )

                        NeumorphicShape(
                            modifier = Modifier.size(32.dp),
                            isPressed = false,
                            buttonShape = RoundedCornerShape(8.dp),
                            onClick = { isPickingWorkspaceFile = false },
                            content = { tintColor ->
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    CJText("✕", fontSize = 14.sp, color = tintColor)
                                }
                            }
                        )
                    }

                    NeumorphicShape(
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                        isPressed = true,
                        buttonShape = RoundedCornerShape(12.dp),
                        content = { _ ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Image(
                                    painter = rememberVectorPainter(SearchMagnifyingGlass),
                                    contentDescription = "Search",
                                    modifier = Modifier.size(16.dp),
                                    colorFilter = ColorFilter.tint(LocalAppTheme.current.colors.primaryFont.copy(alpha = 0.5f))
                                )
                                CJTextField(
                                    modifier = Modifier.weight(1f).padding(start = 8.dp),
                                    value = fileSearchQuery,
                                    onValueChange = { fileSearchQuery = it }
                                )
                                if (fileSearchQuery.isEmpty()) {
                                    CJText(
                                        text = "Поиск книги...",
                                        color = LocalAppTheme.current.colors.primaryFont.copy(alpha = 0.5f),
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    )

                    val allFilesState = remember(workspaceSession) {
                        workspaceSession?.allFiles
                    }?.collectAsState(UIState.Loading)?.value ?: UIState.Loading

                    val pdfFiles = remember(allFilesState) {
                        (allFilesState as? UIState.Success)?.data
                            ?.filterIsInstance<FileTreeNode.File>()
                            ?.filter { it.name.extension?.lowercase() == "pdf" }
                            ?: emptyList()
                    }

                    val filteredPdfFiles = remember(pdfFiles, fileSearchQuery) {
                        if (fileSearchQuery.isEmpty()) {
                            pdfFiles
                        } else {
                            pdfFiles.filter { it.name.name.contains(fileSearchQuery, ignoreCase = true) }
                        }
                    }

                    val listScrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(listScrollState),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (filteredPdfFiles.isEmpty()) {
                            Box(modifier = Modifier.fillMaxWidth().padding(top = 24.dp), contentAlignment = Alignment.Center) {
                                CJText(
                                    text = if (pdfFiles.isEmpty()) "В workspace нет PDF файлов" else "Ничего не найдено",
                                    color = LocalAppTheme.current.colors.secondaryFont,
                                    fontSize = 14.sp
                                )
                            }
                        } else {
                            filteredPdfFiles.forEach { fileNode ->
                                NeumorphicShape(
                                    modifier = Modifier.fillMaxWidth(),
                                    isPressed = false,
                                    buttonShape = RoundedCornerShape(8.dp),
                                    onClick = {
                                        val newPath = fileNode.getRelativePath()
                                        onIntent(Intent.Update(row.copy(fileRelativePath = newPath, modifiedTime = nowInMs())))
                                        isPickingWorkspaceFile = false
                                    },
                                    content = { tintColor ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Image(
                                                painter = rememberVectorPainter(File05),
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp),
                                                colorFilter = ColorFilter.tint(tintColor)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                CJText(
                                                    text = fileNode.getFullName(),
                                                    fontWeight = FontWeight.Medium,
                                                    fontSize = 14.sp,
                                                    color = LocalAppTheme.current.colors.primaryFont
                                                )
                                                CJText(
                                                    text = fileNode.parentRelativePath,
                                                    fontSize = 11.sp,
                                                    color = LocalAppTheme.current.colors.secondaryFont
                                                )
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImagePreviewCard(
    imgRelativePath: String?,
    imgBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    workspace: com.moly3.cedarjam.core.domain.model.WorkspacePresentation?,
    onClick: () -> Unit
) {
    NeumorphicShape(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .clickable(onClick = onClick),
        buttonShape = RoundedCornerShape(14.dp),
        content = { _ ->
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (imgRelativePath != null && workspace != null) {
                    val absolutePath = pathWrapper(workspace.absolutePath, imgRelativePath).toString()
                    AsyncImage(
                        model = absolutePath,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Fit
                    )
                } else if (imgBitmap != null) {
                    Image(
                        bitmap = imgBitmap,
                        contentDescription = stringResource(Res.string.pdf_preview),
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CJText("🖼️", fontSize = 32.sp)
                        CJText(
                            stringResource(Res.string.add_image),
                            color = LocalAppTheme.current.colors.primaryFont.copy(alpha = 0.5f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun ProgressCard(
    row: CollectionRowDTO,
    updateRow: (CollectionRowDTO) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var currentTextState by remember(row.currentProgress) {
        mutableStateOf(TextFieldValue(row.currentProgress?.toString() ?: ""))
    }
    var maxTextState by remember(row.progressMax) {
        mutableStateOf(TextFieldValue(row.progressMax?.toString() ?: ""))
    }

    NeumorphicShape(
        modifier = Modifier.fillMaxWidth(),
        isPressed = false,
        buttonShape = RoundedCornerShape(12.dp),
        content = { _ ->
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CJText(
                    text = stringResource(Res.string.progress).uppercase(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = LocalAppTheme.current.primaryColor
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CJText(
                            text = stringResource(Res.string.completed),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        CJSwitch(
                            checked = row.isCompleted,
                            onCheckedChange = { isChecked ->
                                updateRow(row.copy(isCompleted = isChecked))
                            }
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 1..5) {
                            val isFilled = i <= row.points
                            val starColor = if (isFilled) Color(0xFFFFC107) else LocalAppTheme.current.colors.icon.copy(alpha = 0.3f)
                            Image(
                                painter = rememberVectorPainter(Star),
                                contentDescription = stringResource(Res.string.stars_count, i),
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable {
                                        val newRating = if (row.points == i.toLong()) 0L else i.toLong()
                                        updateRow(row.copy(points = newRating))
                                    },
                                colorFilter = ColorFilter.tint(starColor)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        CJText(
                            text = stringResource(Res.string.progress_current).uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = LocalAppTheme.current.colors.secondaryFont.copy(alpha = 0.7f)
                        )
                        NeumorphicShape(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            isPressed = true,
                            buttonShape = RoundedCornerShape(8.dp),
                            content = { _ ->
                                CJTextField(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .onFocusChanged { focusState ->
                                            if (!focusState.isFocused) {
                                                val doubleVal = currentTextState.text.toDoubleOrNull()
                                                if (doubleVal != row.currentProgress) {
                                                    updateRow(row.copy(currentProgress = doubleVal))
                                                }
                                            }
                                        },
                                    value = currentTextState,
                                    onValueChange = { newValue ->
                                        val filtered = newValue.text.filter { it.isDigit() || it == '.' || it == ',' }
                                        currentTextState = newValue.copy(text = filtered)
                                    },
                                    singleLine = true,
                                    maxLines = 1,
                                    imeAction = ImeAction.Done,
                                    onAnyAction = {
                                        val doubleVal = currentTextState.text.toDoubleOrNull()
                                        if (doubleVal != row.currentProgress) {
                                            updateRow(row.copy(currentProgress = doubleVal))
                                        }
                                        focusManager.clearFocus()
                                    }
                                )
                            }
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        CJText(
                            text = stringResource(Res.string.progress_max).uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = LocalAppTheme.current.colors.secondaryFont.copy(alpha = 0.7f)
                        )
                        NeumorphicShape(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            isPressed = true,
                            buttonShape = RoundedCornerShape(8.dp),
                            content = { _ ->
                                CJTextField(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .onFocusChanged { focusState ->
                                            if (!focusState.isFocused) {
                                                val doubleVal = maxTextState.text.toDoubleOrNull()
                                                if (doubleVal != row.progressMax) {
                                                    updateRow(row.copy(progressMax = doubleVal))
                                                }
                                            }
                                        },
                                    value = maxTextState,
                                    onValueChange = { newValue ->
                                        val filtered = newValue.text.filter { it.isDigit() || it == '.' || it == ',' }
                                        maxTextState = newValue.copy(text = filtered)
                                    },
                                    singleLine = true,
                                    maxLines = 1,
                                    imeAction = ImeAction.Done,
                                    onAnyAction = {
                                        val doubleVal = maxTextState.text.toDoubleOrNull()
                                        if (doubleVal != row.progressMax) {
                                            updateRow(row.copy(progressMax = doubleVal))
                                        }
                                        focusManager.clearFocus()
                                    }
                                )
                            }
                        )
                    }
                }

                val curProg = row.currentProgress
                val maxProg = row.progressMax
                if (maxProg != null && maxProg > 0) {
                    val progressFraction = ((curProg ?: 0.0) / maxProg).coerceIn(0.0, 1.0)
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(LocalAppTheme.current.colors.divide)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progressFraction.toFloat())
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(LocalAppTheme.current.primaryColor)
                            )
                        }

                        CJText(
                            text = stringResource(Res.string.progress_label, curProg?.toInt() ?: 0, maxProg.toInt()),
                            fontSize = 11.sp,
                            color = LocalAppTheme.current.colors.secondaryFont,
                            modifier = Modifier.align(Alignment.End)
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun SrsCard(row: CollectionRowDTO, srsEnabled: Boolean) {
    // SRS stats are only relevant when the collection is opted into flashcard learning.
    if (!srsEnabled) return
    val hasSrs = row.nextReviewTime != null || row.lastReviewedTime != null || (row.reviewCount ?: 0L) > 0
    if (hasSrs) {
        NeumorphicShape(
            modifier = Modifier.fillMaxWidth(),
            isPressed = false,
            buttonShape = RoundedCornerShape(12.dp),
            content = { _ ->
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CJText(
                        text = stringResource(Res.string.srs_title).uppercase(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = LocalAppTheme.current.primaryColor
                    )

                    val nextReview = row.nextReviewTime
                    val nextReviewText = if (nextReview != null) {
                        val now = nowInMs()
                        val diff = nextReview - now
                        val absDiff = kotlin.math.abs(diff)
                        val relativeText = if (diff <= 0) {
                            stringResource(Res.string.due)
                        } else {
                            val days = absDiff / (1000 * 60 * 60 * 24)
                            val hours = absDiff / (1000 * 60 * 60)
                            if (days >= 1) {
                                "In $days days"
                            } else if (hours >= 1) {
                                "In $hours hours"
                            } else {
                                "In less than an hour"
                            }
                        }
                        "$relativeText (${nextReview.formatEpochMillis()})"
                    } else {
                        stringResource(Res.string.unknown)
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        CJText(
                            text = stringResource(Res.string.srs_next_review).uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = LocalAppTheme.current.colors.secondaryFont.copy(alpha = 0.7f)
                        )
                        CJText(
                            text = nextReviewText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (nextReview != null && nextReview <= nowInMs()) LocalAppTheme.current.primaryColor else LocalAppTheme.current.colors.primaryFont,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                            CJText(
                                text = stringResource(Res.string.srs_interval).uppercase(),
                                fontSize = 10.sp,
                                color = LocalAppTheme.current.colors.secondaryFont.copy(alpha = 0.6f)
                            )
                            val daysVal = row.intervalDays ?: 0.0
                            val formattedDays = if (daysVal % 1.0 == 0.0) daysVal.toInt().toString() else ((daysVal * 10).toInt() / 10.0).toString()
                            CJText(
                                text = "$formattedDays days",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                            CJText(
                                text = stringResource(Res.string.srs_ease).uppercase(),
                                fontSize = 10.sp,
                                color = LocalAppTheme.current.colors.secondaryFont.copy(alpha = 0.6f)
                            )
                            val easeVal = row.easeFactor ?: 2.5
                            val easePercent = (easeVal * 100).toInt()
                            CJText(
                                text = "$easePercent%",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                            CJText(
                                text = stringResource(Res.string.srs_reviews).uppercase(),
                                fontSize = 10.sp,
                                color = LocalAppTheme.current.colors.secondaryFont.copy(alpha = 0.6f)
                            )
                            CJText(
                                text = (row.reviewCount ?: 0L).toString(),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                            CJText(
                                text = stringResource(Res.string.srs_lapses).uppercase(),
                                fontSize = 10.sp,
                                color = LocalAppTheme.current.colors.secondaryFont.copy(alpha = 0.6f)
                            )
                            CJText(
                                text = (row.lapses ?: 0L).toString(),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                            CJText(
                                text = stringResource(Res.string.srs_last_reviewed).uppercase(),
                                fontSize = 10.sp,
                                color = LocalAppTheme.current.colors.secondaryFont.copy(alpha = 0.6f)
                            )
                            val lastReviewed = row.lastReviewedTime
                            CJText(
                                text = lastReviewed?.formatEpochMillis() ?: "Never",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        )
    } else {
        NeumorphicShape(
            modifier = Modifier.fillMaxWidth(),
            isPressed = false,
            buttonShape = RoundedCornerShape(12.dp),
            content = { _ ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CJText("📊", fontSize = 20.sp)
                    Column {
                        CJText(
                            text = stringResource(Res.string.srs_title).uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = LocalAppTheme.current.colors.secondaryFont.copy(alpha = 0.7f)
                        )
                        CJText(
                            text = stringResource(Res.string.srs_no_history),
                            fontSize = 12.sp,
                            color = LocalAppTheme.current.colors.secondaryFont
                        )
                    }
                }
            }
        )
    }
}

@Composable
private fun DetailsCard(
    state: State,
    row: CollectionRowDTO,
    workspaceSession: WorkspaceSession?,
    onPickWorkspaceFile: () -> Unit,
    updateRow: (CollectionRowDTO) -> Unit,
    onIntent: (Intent) -> Unit,
    uriHandler: androidx.compose.ui.platform.UriHandler
) {
    val scope = rememberCoroutineScope()
    NeumorphicShape(
        modifier = Modifier.fillMaxWidth(),
        isPressed = false,
        buttonShape = RoundedCornerShape(12.dp),
        content = { _ ->
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CJText(
                    text = "Properties".uppercase(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = LocalAppTheme.current.primaryColor
                )

                if (state.collection?.viewType == CollectionViewType.Word) {
                    TextPropertyField(
                        placeholder = stringResource(Res.string.translation),
                        value = row.translation ?: "",
                        onSave = { updateRow(row.copy(translation = it)) },
                        onWikiLinkClick = { onIntent(Intent.OpenWikiLink(it)) }
                    )
                    TextPropertyField(
                        placeholder = stringResource(Res.string.pronunciation),
                        value = row.pronunciation ?: "",
                        onSave = { updateRow(row.copy(pronunciation = it)) },
                        onWikiLinkClick = { onIntent(Intent.OpenWikiLink(it)) }
                    )
                    TextPropertyField(
                        placeholder = stringResource(Res.string.part_of_speech),
                        value = row.partOfSpeech ?: "",
                        onSave = { updateRow(row.copy(partOfSpeech = it)) },
                        onWikiLinkClick = { onIntent(Intent.OpenWikiLink(it)) }
                    )
                    TextPropertyField(
                        placeholder = stringResource(Res.string.gender),
                        value = row.gender ?: "",
                        onSave = { updateRow(row.copy(gender = it)) },
                        onWikiLinkClick = { onIntent(Intent.OpenWikiLink(it)) }
                    )
                    TextPropertyField(
                        placeholder = stringResource(Res.string.example_sentence),
                        value = row.exampleSentence ?: "",
                        onSave = { updateRow(row.copy(exampleSentence = it)) },
                        onWikiLinkClick = { onIntent(Intent.OpenWikiLink(it)) }
                    )
                }

                val currentWebLink = row.webLink
                TextPropertyField(
                    placeholder = stringResource(Res.string.web_link),
                    value = currentWebLink ?: "",
                    onSave = { updateRow(row.copy(webLink = it)) },
                    trailingAction = if (currentWebLink.isNullOrEmpty()) null else {
                        {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(LocalAppTheme.current.colors.backgroundSecondary)
                                    .clickable {
                                        try {
                                            uriHandler.openUri(currentWebLink)
                                        } catch (e: Exception) {
                                            e.printStackTrace()
                                        }
                                    }
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CJText("🔗", fontSize = 16.sp)
                            }
                        }
                    }
                )

                val currentFilePath = row.fileRelativePath
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CJText(
                        text = stringResource(Res.string.file_path).uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = LocalAppTheme.current.colors.secondaryFont.copy(alpha = 0.8f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeumorphicShape(
                            modifier = Modifier.weight(1f),
                            isPressed = false,
                            buttonShape = RoundedCornerShape(8.dp),
                            content = { _ ->
                                CJText(
                                    text = currentFilePath ?: "",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    fontSize = 14.sp,
                                    color = if (currentFilePath.isNullOrEmpty()) {
                                        LocalAppTheme.current.colors.primaryFont.copy(alpha = 0.3f)
                                    } else {
                                        LocalAppTheme.current.colors.primaryFont
                                    }
                                )
                            }
                        )

                        if (!currentFilePath.isNullOrEmpty()) {
                            NeumorphicShape(
                                modifier = Modifier.size(36.dp),
                                isPressed = false,
                                buttonShape = RoundedCornerShape(8.dp),
                                onClick = {
                                    onIntent(Intent.OpenWikiLink(currentFilePath))
                                },
                                content = { tintColor ->
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        CJText("📄", fontSize = 16.sp, color = tintColor)
                                    }
                                }
                            )
                        }

                        if (workspaceSession != null) {
                            NeumorphicShape(
                                modifier = Modifier.size(36.dp),
                                isPressed = false,
                                buttonShape = RoundedCornerShape(8.dp),
                                onClick = {
                                    onPickWorkspaceFile()
                                },
                                content = { tintColor ->
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        Image(
                                            painter = rememberVectorPainter(SearchMagnifyingGlass),
                                            contentDescription = "Choose from Workspace",
                                            modifier = Modifier.size(16.dp),
                                            colorFilter = ColorFilter.tint(tintColor)
                                        )
                                    }
                                }
                            )

                            NeumorphicShape(
                                modifier = Modifier.size(36.dp),
                                isPressed = false,
                                buttonShape = RoundedCornerShape(8.dp),
                                onClick = {
                                    scope.launch {
                                        val file = FileKit.openFilePicker(type = File(extension = "pdf"))
                                        val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                                        if (file != null) {
                                            val workspace = workspaceEnv.getWorkspace()
                                            val relativePathFile = pathWrapper(
                                                hiddenDirectory,
                                                "resources",
                                                file.extension,
                                                "${file.nameWithoutExtension}.${file.extension}"
                                            )
                                            val relativePath = pathWrapper(
                                                hiddenDirectory,
                                                "resources",
                                                file.extension
                                            )
                                            val newFile = FileTreeNode.File(
                                                name = FileName(
                                                    name = file.nameWithoutExtension,
                                                    extension = file.extension
                                                ),
                                                workspaceFullPath = workspace.fullpath,
                                                parentRelativePath = relativePath.pathString
                                            )
                                            workspaceEnv.copyFile(
                                                newFile = newFile,
                                                byteArray = file.readBytes()
                                            )
                                            val newPath = relativePathFile.toString()
                                            onIntent(Intent.Update(row.copy(fileRelativePath = newPath, modifiedTime = nowInMs())))
                                        }
                                    }
                                },
                                content = { tintColor ->
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        Image(
                                            painter = rememberVectorPainter(FileAdd),
                                            contentDescription = "Upload to Workspace",
                                            modifier = Modifier.size(16.dp),
                                            colorFilter = ColorFilter.tint(tintColor)
                                        )
                                    }
                                }
                            )
                        }

                        if (!currentFilePath.isNullOrEmpty()) {
                            NeumorphicShape(
                                modifier = Modifier.size(36.dp),
                                isPressed = false,
                                buttonShape = RoundedCornerShape(8.dp),
                                onClick = {
                                    onIntent(Intent.Update(row.copy(fileRelativePath = null, modifiedTime = nowInMs())))
                                },
                                content = { tintColor ->
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        CJText("✕", fontSize = 14.sp, color = tintColor)
                                    }
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        TextPropertyField(
                            placeholder = stringResource(Res.string.created_time),
                            value = row.createdTime.formatEpochMillis()
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        TextPropertyField(
                            placeholder = stringResource(Res.string.mod_time),
                            value = row.modifiedTime.formatEpochMillis()
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun TagsCard(
    state: State,
    onIntent: (Intent) -> Unit
) {
    if (state.rowTags.isNotEmpty()) {
        NeumorphicShape(
            modifier = Modifier.fillMaxWidth(),
            isPressed = false,
            buttonShape = RoundedCornerShape(12.dp),
            content = { _ ->
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CJText(
                        text = stringResource(Res.string.linked_references_tags).uppercase(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = LocalAppTheme.current.primaryColor
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.rowTags.forEach { tag ->
                            NeumorphicShape(
                                modifier = Modifier.clickable {
                                    onIntent(Intent.OpenNodeData(tag))
                                },
                                content = { _ ->
                                    CJText(
                                        text = "#" + tag.name,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        color = LocalAppTheme.current.primaryColor,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            )
                        }
                    }
                }
            }
        )
    }
}

@Preview
@Composable
private fun PageContentPreview() {
    AppThemePreview(isDark = false) {
        PageContent(
            state = State(
                collection = CollectionDTO(
                    id = CollectionId(1L),
                    name = "japanese words",
                    viewType = CollectionViewType.Word,
                    createdTime = 0,
                    modifiedTime = 0
                ),
                collectionRow = CollectionRowDTO(
                    id = RowId(1L),
                    name = "アニメ",
                    collectionId = CollectionId(1L),
                    fileRelativePath = null,
                    imgRelativePath = null,
                    webLink = null,
                    currentProgress = null,
                    progressMax = null,
                    isCompleted = false,
                    translation = null,
                    pronunciation = null,
                    exampleSentence = null,
                    createdTime = 0L,
                    modifiedTime = 0L,
                    points = 0L,
                )
            ),
            workspaceSession = null,
            onIntent = {}
        )
    }
}