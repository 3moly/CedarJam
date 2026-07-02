package com.moly3.cedarjam.shared.ui.dialog

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActionScope
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.domain.dialog.DialogAddCollectionRowService
import com.moly3.cedarjam.core.domain.func.hiddenDirectory
import com.moly3.cedarjam.core.domain.func.pathWrapper
import com.moly3.cedarjam.core.domain.model.CollectionId
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.FileName
import com.moly3.cedarjam.core.domain.model.FileTreeNode
import com.moly3.cedarjam.core.domain.model.FileTreeNode.Companion.getAll
import com.moly3.cedarjam.core.domain.model.RowId
import com.moly3.cedarjam.core.domain.model.UIState
import com.moly3.cedarjam.core.domain.service.WorkspaceSession
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.uikit.CJButton
import com.moly3.cedarjam.core.ui.uikit.CJSearchTextField
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.core.ui.uikit.NeumorphicShape
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.add_row_name_all
import com.moly3.cedarjam.ui.add_row_name_anime
import com.moly3.cedarjam.ui.add_row_name_book
import com.moly3.cedarjam.ui.add_row_name_video
import com.moly3.cedarjam.ui.add_row_name_word
import com.moly3.cedarjam.ui.add_row_progress_max
import com.moly3.cedarjam.ui.add_row_total_episodes
import com.moly3.cedarjam.ui.add_row_total_pages
import com.moly3.cedarjam.ui.add_row_translation_anime
import com.moly3.cedarjam.ui.add_row_translation_book
import com.moly3.cedarjam.ui.add_row_weblink_anime
import com.moly3.cedarjam.ui.add_row_weblink_book
import com.moly3.cedarjam.ui.add_row_weblink_video
import com.moly3.cedarjam.ui.cat_anime
import com.moly3.cedarjam.ui.cat_book
import com.moly3.cedarjam.ui.cat_video
import com.moly3.cedarjam.ui.cat_word
import com.moly3.cedarjam.ui.create
import com.moly3.cedarjam.ui.create_collection_row
import com.moly3.cedarjam.ui.example_sentence
import com.moly3.cedarjam.ui.filter_all
import com.moly3.cedarjam.ui.pronunciation
import com.moly3.cedarjam.ui.translation
import com.moly3.cedarjam.ui.web_link
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.FileKitType.File
import io.github.vinceglb.filekit.dialogs.openFilePicker
import io.github.vinceglb.filekit.extension
import io.github.vinceglb.filekit.nameWithoutExtension
import io.github.vinceglb.filekit.readBytes
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import vector.FileAdd
import vector.SearchMagnifyingGlass
import vector.collection.File05

private enum class AddRowCategory {
    Word, Video, Book, Anime, All
}

@Composable
private fun AddRowCategory.label(): String = when (this) {
    AddRowCategory.Word -> stringResource(Res.string.cat_word)
    AddRowCategory.Video -> stringResource(Res.string.cat_video)
    AddRowCategory.Book -> stringResource(Res.string.cat_book)
    AddRowCategory.Anime -> stringResource(Res.string.cat_anime)
    AddRowCategory.All -> stringResource(Res.string.filter_all)
}

@Composable
fun DialogAddCollectionRowUI(
    dialog: DialogAddCollectionRowService,
    workspaceSession: WorkspaceSession
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    var selectedCategory by remember { mutableStateOf(AddRowCategory.Word) }

    var nameState by remember { mutableStateOf(TextFieldValue("")) }
    var translationState by remember { mutableStateOf(TextFieldValue("")) }
    var pronunciationState by remember { mutableStateOf(TextFieldValue("")) }
    var exampleState by remember { mutableStateOf(TextFieldValue("")) }
    var webLinkState by remember { mutableStateOf(TextFieldValue("")) }
    var progressMaxState by remember { mutableStateOf(TextFieldValue("")) }
    var fileRelativePathState by remember { mutableStateOf<String?>(null) }

    // State for switching to the workspace PDF picker view
    var isPickingWorkspaceFile by remember { mutableStateOf(false) }
    var fileSearchQuery by remember { mutableStateOf("") }

    val scrollState = rememberScrollState()

    val showTranslation = selectedCategory in listOf(AddRowCategory.Word, AddRowCategory.Book, AddRowCategory.Anime, AddRowCategory.All)
    val showPronunciation = selectedCategory in listOf(AddRowCategory.Word, AddRowCategory.All)
    val showExample = selectedCategory in listOf(AddRowCategory.Word, AddRowCategory.All)
    val showWebLink = selectedCategory in listOf(AddRowCategory.Video, AddRowCategory.Book, AddRowCategory.Anime, AddRowCategory.All)
    val showProgressMax = selectedCategory in listOf(AddRowCategory.Book, AddRowCategory.Anime, AddRowCategory.All)
    val showDocument = selectedCategory in listOf(AddRowCategory.Book, AddRowCategory.All)

    val namePlaceholder = when (selectedCategory) {
        AddRowCategory.Word -> stringResource(Res.string.add_row_name_word)
        AddRowCategory.Video -> stringResource(Res.string.add_row_name_video)
        AddRowCategory.Book -> stringResource(Res.string.add_row_name_book)
        AddRowCategory.Anime -> stringResource(Res.string.add_row_name_anime)
        AddRowCategory.All -> stringResource(Res.string.add_row_name_all)
    }

    val translationPlaceholder = when (selectedCategory) {
        AddRowCategory.Book -> stringResource(Res.string.add_row_translation_book)
        AddRowCategory.Anime -> stringResource(Res.string.add_row_translation_anime)
        else -> stringResource(Res.string.translation)
    }

    val webLinkPlaceholder = when (selectedCategory) {
        AddRowCategory.Video -> stringResource(Res.string.add_row_weblink_video)
        AddRowCategory.Book -> stringResource(Res.string.add_row_weblink_book)
        AddRowCategory.Anime -> stringResource(Res.string.add_row_weblink_anime)
        else -> stringResource(Res.string.web_link)
    }

    val progressMaxPlaceholder = when (selectedCategory) {
        AddRowCategory.Book -> stringResource(Res.string.add_row_total_pages)
        AddRowCategory.Anime -> stringResource(Res.string.add_row_total_episodes)
        else -> stringResource(Res.string.add_row_progress_max)
    }

    // Collect and filter PDF files in the workspace for the file picker
    val allFilesState = workspaceSession.allFiles.collectAsState(UIState.Loading).value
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

    if (isPickingWorkspaceFile) {
        // Workspace PDF file picker sub-view
        Column(
            modifier = Modifier
                .padding(top = 16.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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

            CJSearchTextField(
                modifier = Modifier.fillMaxWidth().height(32.dp),
                value = TextFieldValue(fileSearchQuery),
                placeholderText = "Поиск книги...",
                imeAction = ImeAction.Search,
                onAnyAction = { focusManager.clearFocus() },
                onValueChange = { fileSearchQuery = it.text }
            )

            val listScrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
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
                                fileRelativePathState = fileNode.getRelativePath()
                                if (nameState.text.isBlank()) {
                                    nameState = TextFieldValue(fileNode.name.name)
                                }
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
    } else {
        // Main Row Creation Form View
        Column(
            modifier = Modifier
                .padding(top = 16.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CJText(
                text = stringResource(Res.string.create_collection_row),
                modifier = Modifier.padding(bottom = 16.dp).align(Alignment.CenterHorizontally),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            // Horizontal chips row for category selection
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AddRowCategory.values().forEach { category ->
                    val isSelected = selectedCategory == category
                    NeumorphicShape(
                        modifier = Modifier.height(32.dp),
                        buttonShape = RoundedCornerShape(16.dp),
                        isPressed = isSelected,
                        onClick = { selectedCategory = category },
                        content = {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val textColor = if (isSelected) {
                                    LocalAppTheme.current.primaryColor
                                } else {
                                    LocalAppTheme.current.colors.primaryFont
                                }
                                CJText(
                                    text = category.label(),
                                    color = textColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    )
                }
            }

            // Dynamically rendered fields
            val nextFocus: KeyboardActionScope.() -> Unit = { focusManager.moveFocus(FocusDirection.Down) }

            CJSearchTextField(
                modifier = Modifier.fillMaxWidth().height(32.dp),
                value = nameState,
                placeholderText = namePlaceholder,
                imeAction = ImeAction.Next,
                onAnyAction = nextFocus,
                onValueChange = { nameState = it }
            )

            if (showTranslation) {
                CJSearchTextField(
                    modifier = Modifier.fillMaxWidth().height(32.dp),
                    value = translationState,
                    placeholderText = translationPlaceholder,
                    imeAction = ImeAction.Next,
                    onAnyAction = nextFocus,
                    onValueChange = { translationState = it }
                )
            }

            if (showPronunciation) {
                CJSearchTextField(
                    modifier = Modifier.fillMaxWidth().height(32.dp),
                    value = pronunciationState,
                    placeholderText = stringResource(Res.string.pronunciation),
                    imeAction = ImeAction.Next,
                    onAnyAction = nextFocus,
                    onValueChange = { pronunciationState = it }
                )
            }

            if (showExample) {
                CJSearchTextField(
                    modifier = Modifier.fillMaxWidth().height(32.dp),
                    value = exampleState,
                    placeholderText = stringResource(Res.string.example_sentence),
                    imeAction = ImeAction.Next,
                    onAnyAction = nextFocus,
                    onValueChange = { exampleState = it }
                )
            }

            if (showWebLink) {
                CJSearchTextField(
                    modifier = Modifier.fillMaxWidth().height(32.dp),
                    value = webLinkState,
                    placeholderText = webLinkPlaceholder,
                    imeAction = ImeAction.Next,
                    onAnyAction = nextFocus,
                    onValueChange = { webLinkState = it }
                )
            }

            if (showDocument) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        CJSearchTextField(
                            modifier = Modifier.fillMaxWidth().height(32.dp),
                            value = TextFieldValue(fileRelativePathState ?: ""),
                            placeholderText = "Файл книги / Document (.pdf)",
                            onValueChange = {}
                        )
                    }

                    // Button 1: Choose existing PDF from Workspace
                    NeumorphicShape(
                        modifier = Modifier.size(32.dp),
                        isPressed = false,
                        buttonShape = RoundedCornerShape(8.dp),
                        onClick = {
                            isPickingWorkspaceFile = true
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

                    // Button 2: Import new PDF from Files/Explorer using FileKit
                    NeumorphicShape(
                        modifier = Modifier.size(32.dp),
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
                                    fileRelativePathState = relativePathFile.toString()
                                    if (nameState.text.isBlank()) {
                                        nameState = TextFieldValue(file.nameWithoutExtension)
                                    }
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
            }

            if (showProgressMax) {
                CJSearchTextField(
                    modifier = Modifier.fillMaxWidth().height(32.dp),
                    value = progressMaxState,
                    placeholderText = progressMaxPlaceholder,
                    imeAction = ImeAction.Done,
                    onAnyAction = { focusManager.clearFocus() },
                    onValueChange = { progressMaxState = it }
                )
            }

            CJButton(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                text = stringResource(Res.string.create)
            ) {
                if (nameState.text.isNotBlank()) {
                    scope.launch {
                        val fileRelativePath = if (showDocument) fileRelativePathState?.ifEmpty { null } else null
                        var maxProg = if (showProgressMax) progressMaxState.text.trim().toDoubleOrNull() else null
                        var currentProgress = if (maxProg != null) 0.0 else null

                        if (fileRelativePath != null && fileRelativePath.lowercase().endsWith(".pdf")) {
                            try {
                                val workspaceEnv = workspaceSession.workspaceEnvStateFlow.value
                                val workspace = workspaceEnv.getWorkspace()
                                val fullPath = workspace.fullpath + "/" + fileRelativePath
                                val pdfResult = com.moly3.cedarjam.core.ui.func.getPdfResult(fullPath)
                                maxProg = pdfResult.numberOfPages.toDouble()
                                currentProgress = 0.0
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }

                        dialog.setResult(
                            CollectionRowDTO(
                                id = RowId(0),
                                name = nameState.text.trim(),
                                collectionId = CollectionId(0),
                                fileRelativePath = fileRelativePath,
                                imgRelativePath = null,
                                webLink = if (showWebLink) webLinkState.text.trim().ifEmpty { null } else null,
                                currentProgress = currentProgress,
                                progressMax = maxProg,
                                isCompleted = false,
                                translation = if (showTranslation) translationState.text.trim().ifEmpty { null } else null,
                                pronunciation = if (showPronunciation) pronunciationState.text.trim().ifEmpty { null } else null,
                                exampleSentence = if (showExample) exampleState.text.trim().ifEmpty { null } else null,
                                createdTime = 0,
                                modifiedTime = 0,
                                points = 0
                            )
                        )
                    }
                }
            }
        }
    }
}
