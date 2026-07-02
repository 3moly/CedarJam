package com.moly3.cedarjam.pages.page_collection.ui.internal

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.background
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.domain.model.request.EditRowFields
import com.moly3.cedarjam.core.ui.func.navigationBarsPaddingCJ
import com.moly3.cedarjam.core.ui.func.pageControlsPadding
import com.moly3.cedarjam.core.ui.func.wstatusBarsPaddingCJ
import com.moly3.cedarjam.core.ui.uikit.CJButton
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.cd_add
import com.moly3.cedarjam.ui.entries_count
import com.moly3.cedarjam.ui.filter_tag
import com.moly3.cedarjam.ui.import_action
import com.moly3.cedarjam.ui.dict_lookup
import com.moly3.cedarjam.ui.quick_add_hint
import com.moly3.cedarjam.ui.search
import com.moly3.cedarjam.ui.study
import com.moly3.cedarjam.ui.tag_filter_active
import org.jetbrains.compose.resources.stringResource
import com.moly3.cedarjam.core.ui.uikit.CJTextField
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.core.ui.uikit.CJToggler
import com.moly3.cedarjam.core.ui.uikit.NeumorphicShape
import com.moly3.cedarjam.pages.page_collection.Intent
import com.moly3.cedarjam.pages.page_collection.State
import com.moly3.cedarjam.core.domain.model.CollectionViewType
import com.moly3.cedarjam.core.ui.model.FileTreeItemPresentation
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.FlowPreview
import vector.DotsHorizontal
import vector.SearchMagnifyingGlass
import vector.Add
import vector.Funnel
import vector.Layers
import vector.CloseSM
import vector.TrashCan
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.moly3.cedarjam.core.domain.model.settings.StackedFilter
import com.moly3.cedarjam.core.domain.model.settings.StackedSort
import com.moly3.cedarjam.core.domain.model.settings.FilterField
import com.moly3.cedarjam.core.domain.model.settings.FilterOperator
import com.moly3.cedarjam.core.domain.model.settings.SortField

@OptIn(FlowPreview::class)
@Composable
internal fun PageContent(
    state: State,
    onIntent: (Intent) -> Unit
) {
    var isViewsOverlayOpen by remember { mutableStateOf(false) }
    var isFiltersSortOverlayOpen by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .wstatusBarsPaddingCJ()
            .navigationBarsPaddingCJ()
            .fillMaxSize()
            // While reviewing, blur the table behind the floating review card so the
            // session reads as an overlay rather than a full-screen takeover.
            .then(if (state.isReviewing) Modifier.blur(18.dp) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CJText(text = state.collection?.name ?: "", fontSize = 21.sp)
                CJText(
                    text = stringResource(Res.string.entries_count, state.totalRowCount.toString()),
                    fontSize = 12.sp,
                    color = LocalAppTheme.current.colors.secondaryFont
                )
            }
            NeumorphicShape(
                modifier = Modifier.padding(end = 8.dp),
                buttonShape = RoundedCornerShape(8.dp),
                onClick = {
                    val nextView = when (state.collection?.viewType) {
                        CollectionViewType.Word -> CollectionViewType.Media
                        CollectionViewType.Media -> CollectionViewType.Video
                        CollectionViewType.Video -> CollectionViewType.Word
                        else -> CollectionViewType.Word
                    }
                    onIntent(Intent.ChangeViewType(nextView))
                },
                content = { _ ->
                    CJText(
                        text = state.collection?.viewType?.toString() ?: "", 
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = LocalAppTheme.current.colors.primaryFont
                    )
                }
            )
            NeumorphicShape(
                modifier = Modifier.size(32.dp),
                painter = rememberVectorPainter(DotsHorizontal),
                onClick = { onIntent(Intent.OpenOptions) }
            )
        }
        
        // One fused control: [ + | Search | Views | Filters & Sort ] share a single frame,
        // separated by thin dividers (no spacing). Icons instead of text to save room; the
        // count badges show how many saved views / active filters+sorts there are.
        val activeEffectsCount = state.stackedFilters.size + state.stackedSorts.size
        NeumorphicShape(
            modifier = Modifier
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)
                .fillMaxWidth()
                .height(40.dp),
            isPressed = false,
            buttonShape = RoundedCornerShape(10.dp),
            content = { _ ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxSize()
                ) {
                    FusedToolbarSegment(
                        icon = Add,
                        contentDescription = stringResource(Res.string.cd_add),
                        onClick = { onIntent(Intent.AddCollectionRow) }
                    )
                    ToolbarSegmentDivider()

                    var searchTextFieldValue by remember(state.searchQuery) {
                        mutableStateOf(state.searchQuery)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = 10.dp)
                    ) {
                        androidx.compose.foundation.Image(
                            painter = rememberVectorPainter(SearchMagnifyingGlass),
                            contentDescription = stringResource(Res.string.search),
                            modifier = Modifier.size(16.dp),
                            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(LocalAppTheme.current.colors.primaryFont.copy(alpha = 0.5f))
                        )
                        Box(modifier = Modifier.weight(1f).padding(start = 6.dp)) {
                            if (searchTextFieldValue.isEmpty()) {
                                CJText(
                                    text = stringResource(Res.string.search),
                                    color = LocalAppTheme.current.colors.primaryFont.copy(alpha = 0.5f),
                                    fontSize = 14.sp
                                )
                            }
                            CJTextField(
                                modifier = Modifier.fillMaxWidth(),
                                value = searchTextFieldValue,
                                singleLine = true,
                                onValueChange = {
                                    searchTextFieldValue = it
                                    onIntent(Intent.UpdateSearchQuery(it))
                                }
                            )
                        }
                    }

                    ToolbarSegmentDivider()
                    FusedToolbarSegment(
                        icon = Layers,
                        contentDescription = "Views",
                        badgeCount = state.savedViews.size,
                        onClick = { isViewsOverlayOpen = true }
                    )
                    ToolbarSegmentDivider()
                    FusedToolbarSegment(
                        icon = Funnel,
                        contentDescription = "Filters & Sort",
                        badgeCount = activeEffectsCount,
                        onClick = { isFiltersSortOverlayOpen = true }
                    )
                }
            }
        )

        var quickAddText by remember { mutableStateOf("") }
        NeumorphicShape(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth(),
            isPressed = true,
            buttonShape = RoundedCornerShape(12.dp),
            content = { _ ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    androidx.compose.foundation.Image(
                        painter = rememberVectorPainter(Add),
                        contentDescription = stringResource(Res.string.cd_add),
                        modifier = Modifier.size(16.dp),
                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(
                            LocalAppTheme.current.colors.primaryFont.copy(alpha = 0.5f)
                        )
                    )
                    Box(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
                        if (quickAddText.isEmpty()) {
                            CJText(
                                text = stringResource(Res.string.quick_add_hint),
                                color = LocalAppTheme.current.colors.primaryFont.copy(alpha = 0.5f),
                                fontSize = 14.sp
                            )
                        }
                        CJTextField(
                            modifier = Modifier.fillMaxWidth(),
                            value = quickAddText,
                            singleLine = true,
                            imeAction = ImeAction.Done,
                            onAnyAction = {
                                val name = quickAddText.trim()
                                if (name.isNotEmpty()) {
                                    onIntent(Intent.CreateCollectionRow(name))
                                    quickAddText = ""
                                }
                            },
                            onValueChange = { quickAddText = it }
                        )
                    }
                }
            }
        )

        // Column layout is sourced from State, with a fallback to defaults the very
        // first time (before a persisted layout has been loaded). When the user
        // resizes or reorders, we dispatch an Intent so the State holder can update
        // it and (presumably) persist it to disk for next session.
        val columns = state.wordColumns

        if (state.collection?.viewType == CollectionViewType.Media) {
            CollectionMediaGrid(
                rows = state.rows,
                workspace = state.workspace,
                language = state.collection.language ?: "en",
                modifier = Modifier.weight(1f).fillMaxWidth(),
                onRowClick = { row ->
                    onIntent(
                        Intent.OpenCollectionRow(
                            collectionId = row.collectionId,
                            rowId = row.id,
                        )
                    )
                },
                onSetDocument = { file, row ->
                    onIntent(Intent.SetDocumentToRow(row, file))
                },
                onPointsChange = { row, newPoints ->
                    onIntent(
                        Intent.RenameCollectionRow(row, EditRowFields(points = newPoints))
                    )
                },
                onOpenWebLink = { link ->
                    onIntent(Intent.OpenWebLink(link))
                },
                onOpenDocument = { doc ->
                    onIntent(Intent.OpenDocument(doc))
                }
            )
        } else if (state.collection?.viewType == CollectionViewType.Video) {
            CollectionVideoGrid(
                rows = state.rows,
                workspace = state.workspace,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                onRowClick = { row ->
                    onIntent(
                        Intent.OpenCollectionRow(
                            collectionId = row.collectionId,
                            rowId = row.id,
                        )
                    )
                },
                onSetDocument = { file, row ->
                    onIntent(Intent.SetDocumentToRow(row, file))
                },
                onPointsChange = { row, newPoints ->
                    onIntent(
                        Intent.RenameCollectionRow(row, EditRowFields(points = newPoints))
                    )
                },
                onOpenWebLink = { link ->
                    onIntent(Intent.OpenWebLink(link))
                },
                onOpenDocument = { doc ->
                    onIntent(Intent.OpenDocument(doc))
                }
            )
        } else {
            val sortedRows = remember(state.rows, state.sortColumn, state.sortAscending) {
                val rows = state.rows
                val col = state.sortColumn
                val asc = state.sortAscending
                if (col == null) rows else {
                    rows.sortedWith { a, b ->
                        val cmp = when (col) {
                            WordField.Name -> a.name.compareTo(b.name, ignoreCase = true)
                            WordField.Translation -> (a.translation ?: "").compareTo(b.translation ?: "", ignoreCase = true)
                            WordField.Modified -> a.modifiedTime.compareTo(b.modifiedTime)
                            WordField.Points -> a.points.compareTo(b.points)
                            WordField.Progress -> (a.currentProgress ?: 0.0).compareTo(b.currentProgress ?: 0.0)
                            WordField.Example -> (a.exampleSentence ?: "").compareTo(b.exampleSentence ?: "", ignoreCase = true)
                            WordField.Pronunciation -> (a.pronunciation ?: "").compareTo(b.pronunciation ?: "", ignoreCase = true)
                            else -> 0
                        }
                        if (asc) cmp else -cmp
                    }.let { it.toPersistentList() }
                }
            }

            CollectionWordsView(
                rows = sortedRows,
                columns = columns,
                allTags = state.tags,
                tagCollectionRows = state.tagCollectionRows,
                onAddTag = { row ->
                    onIntent(Intent.AddTag(row = row))
                },
                onRemoveTag = { row, tag -> },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                onRowClick = { row ->
                    onIntent(
                        Intent.OpenCollectionRow(
                            collectionId = row.collectionId,
                            rowId = row.id,
                        )
                    )
                },
                onSetDocument = { file, row ->
                    onIntent(Intent.SetDocumentToRow(row, file))
                },
                onColumnResize = { field, newWidth ->
                    onIntent(Intent.ResizeColumn(field, newWidth))
                },
                onColumnReorder = { fromIndex, toIndex ->
                    onIntent(Intent.ReorderColumn(fromIndex, toIndex))
                },
                onColumnClick = { field ->
                    onIntent(Intent.SortByColumn(field))
                },
                sortColumn = state.sortColumn,
                sortAscending = state.sortAscending,
                onFieldChange = { row, field, newValue ->
                    when (field) {
                        WordField.Name -> onIntent(
                            Intent.RenameCollectionRow(row, EditRowFields(name = newValue))
                        )
    
                        WordField.Translation -> onIntent(
                            Intent.RenameCollectionRow(row, EditRowFields(translation = newValue))
                        )
    
                        WordField.Pronunciation -> onIntent(
                            Intent.RenameCollectionRow(row, EditRowFields(pronunciation = newValue))
                        )
    
                        WordField.Example -> onIntent(
                            Intent.RenameCollectionRow(row, EditRowFields(exampleSentence = newValue))
                        )
    
                        WordField.Tags -> {
                            // The view gives us the raw comma-separated string the user typed.
                            // Split it into a clean list before sending downstream.
                            val tags = newValue
                                .split(',')
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
    //                        onIntent(
    //                            Intent.RenameCollectionRow(
    //                                row,
    //                                EditRowFields(tags = tags),
    //                            )
    //                        )
                        }
    
                        WordField.Points -> onIntent(
                            Intent.RenameCollectionRow(row, EditRowFields(points = newValue.toLongOrNull() ?: 0L))
                        )
                        WordField.Progress,
                        WordField.Modified -> Unit
                    }
                },
            )
        }

        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CJButton(text = "<") { onIntent(Intent.PreviousPage) }
            CJText(text = state.currentPage.toString())
            CJText(text = " - ")
            CJText(text = state.maxPage.toString())
            CJButton(text = ">") { onIntent(Intent.NextPage) }
        }

    }

        if (state.isReviewing) {
            ReviewSessionOverlay(
                dueRows = state.dueRows,
                onGrade = { row, rating -> onIntent(Intent.GradeReview(row, rating)) },
                onClose = { onIntent(Intent.EndReview) },
                language = state.collection?.language ?: "en",
            )
        }
        if (state.isImporting) {
            ImportRowsOverlay(
                onImport = { onIntent(Intent.ImportRows(it)) },
                onClose = { onIntent(Intent.ToggleImport(false)) },
            )
        }
        if (state.isDictionaryOpen) {
            DictionaryLookupOverlay(
                result = state.dictionaryResult,
                isLoading = state.isDictionaryLoading,
                onSearch = { onIntent(Intent.LookupWord(it)) },
                onAdd = { onIntent(Intent.AddDictionaryEntry(it)) },
                onClose = { onIntent(Intent.ToggleDictionary(false)) },
            )
        }

        if (isViewsOverlayOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable { isViewsOverlayOpen = false },
                contentAlignment = Alignment.Center
            ) {
                NeumorphicShape(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .fillMaxHeight(0.7f)
                        .navigationBarsPaddingCJ()
                        .padding(bottom = pageControlsPadding())
                        .padding(vertical = 16.dp)
                        .clickable(enabled = false) {},
                    isPressed = false,
                    buttonShape = RoundedCornerShape(16.dp),
                    content = { _ ->
                        Column(
                            modifier = Modifier
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CJText(
                                    text = "Saved Views",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LocalAppTheme.current.colors.primaryFont
                                )
                                NeumorphicShape(
                                    modifier = Modifier.size(32.dp),
                                    buttonShape = RoundedCornerShape(8.dp),
                                    painter = rememberVectorPainter(CloseSM),
                                    onClick = { isViewsOverlayOpen = false }
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (state.savedViews.isEmpty()) {
                                    CJText(
                                        text = "No saved views yet",
                                        fontSize = 14.sp,
                                        color = LocalAppTheme.current.colors.secondaryFont,
                                        modifier = Modifier.padding(vertical = 16.dp)
                                    )
                                } else {
                                    state.savedViews.forEach { view ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(LocalAppTheme.current.colors.backgroundSecondary, RoundedCornerShape(12.dp))
                                                .clickable {
                                                    onIntent(Intent.ApplyView(view))
                                                    isViewsOverlayOpen = false
                                                }
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                CJText(
                                                    text = view.name,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = LocalAppTheme.current.colors.primaryFont
                                                )
                                                val desc = buildString {
                                                    if (view.query.isNotEmpty()) append("Query: \"${view.query}\" ")
                                                    if (view.stackedFilters.isNotEmpty()) append("Filters: ${view.stackedFilters.size} ")
                                                    if (view.stackedSorts.isNotEmpty()) append("Sorts: ${view.stackedSorts.size} ")
                                                }
                                                if (desc.isNotEmpty()) {
                                                    CJText(
                                                        text = desc,
                                                        fontSize = 11.sp,
                                                        color = LocalAppTheme.current.colors.secondaryFont
                                                    )
                                                }
                                            }
                                            NeumorphicShape(
                                                modifier = Modifier.size(32.dp),
                                                buttonShape = RoundedCornerShape(8.dp),
                                                painter = rememberVectorPainter(TrashCan),
                                                onClick = { onIntent(Intent.DeleteView(view)) }
                                            )
                                        }
                                    }
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            var newViewName by remember { mutableStateOf("") }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    NeumorphicShape(
                                        modifier = Modifier.fillMaxWidth().height(36.dp),
                                        isPressed = true,
                                        buttonShape = RoundedCornerShape(10.dp),
                                        content = { _ ->
                                            Box(
                                                contentAlignment = Alignment.CenterStart,
                                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)
                                            ) {
                                                CJTextField(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    value = newViewName,
                                                    onValueChange = { newViewName = it },
                                                    singleLine = true
                                                )
                                                if (newViewName.isEmpty()) {
                                                    CJText(
                                                        text = "New view name...",
                                                        fontSize = 13.sp,
                                                        color = LocalAppTheme.current.colors.secondaryFont
                                                    )
                                                }
                                            }
                                        }
                                    )
                                }
                                CJButton(
                                    text = "Save",
                                    onClick = {
                                        if (newViewName.trim().isNotEmpty()) {
                                            onIntent(Intent.SaveCurrentView(newViewName.trim()))
                                            newViewName = ""
                                        }
                                    }
                                )
                            }
                        }
                    }
                )
            }
        }

        if (isFiltersSortOverlayOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable { isFiltersSortOverlayOpen = false },
                contentAlignment = Alignment.Center
            ) {
                NeumorphicShape(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .fillMaxHeight(0.85f)
                        .navigationBarsPaddingCJ()
                        .padding(bottom = pageControlsPadding())
                        .padding(vertical = 16.dp)
                        .clickable(enabled = false) {},
                    isPressed = false,
                    buttonShape = RoundedCornerShape(16.dp),
                    content = { _ ->
                        Column(
                            modifier = Modifier
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CJText(
                                    text = "Filters & Sort",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LocalAppTheme.current.colors.primaryFont
                                )
                                NeumorphicShape(
                                    modifier = Modifier.size(32.dp),
                                    buttonShape = RoundedCornerShape(8.dp),
                                    painter = rememberVectorPainter(CloseSM),
                                    onClick = { isFiltersSortOverlayOpen = false }
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            var currentFilters by remember(state.stackedFilters) {
                                mutableStateOf(state.stackedFilters.toList())
                            }
                            var currentSorts by remember(state.stackedSorts) {
                                mutableStateOf(state.stackedSorts.toList())
                            }
                            
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CJText(
                                        text = "Stacked Filters",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = LocalAppTheme.current.colors.primaryFont
                                    )
                                    
                                    currentFilters.forEachIndexed { index, filter ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            CJDropdownPicker(
                                                selectedValue = filter.field,
                                                options = FilterField.entries,
                                                onSelect = { newField ->
                                                    currentFilters = currentFilters.toMutableList().apply {
                                                        this[index] = filter.copy(field = newField)
                                                    }
                                                },
                                                label = { it.name },
                                                modifier = Modifier.weight(1f)
                                            )
                                            
                                            CJDropdownPicker(
                                                selectedValue = filter.operator,
                                                options = FilterOperator.entries,
                                                onSelect = { newOp ->
                                                    currentFilters = currentFilters.toMutableList().apply {
                                                        this[index] = filter.copy(operator = newOp)
                                                    }
                                                },
                                                label = {
                                                    when (it) {
                                                        FilterOperator.Contains -> "Contains"
                                                        FilterOperator.NotContains -> "Doesn't contain"
                                                        FilterOperator.IsEmpty -> "Is empty"
                                                        FilterOperator.IsNotEmpty -> "Is not empty"
                                                        FilterOperator.Equals -> "Equals"
                                                        FilterOperator.GreaterThanOrEqual -> ">="
                                                        FilterOperator.LessThanOrEqual -> "<="
                                                        FilterOperator.HasTag -> "Has tag"
                                                        FilterOperator.DoesNotHaveTag -> "No tag"
                                                    }
                                                },
                                                modifier = Modifier.weight(1.2f)
                                            )
                                            
                                            if (filter.operator != FilterOperator.IsEmpty && filter.operator != FilterOperator.IsNotEmpty) {
                                                Box(modifier = Modifier.weight(1.5f)) {
                                                    NeumorphicShape(
                                                        modifier = Modifier.fillMaxWidth().height(32.dp),
                                                        isPressed = true,
                                                        buttonShape = RoundedCornerShape(8.dp),
                                                        content = { _ ->
                                                            Box(
                                                                contentAlignment = Alignment.CenterStart,
                                                                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp)
                                                            ) {
                                                                CJTextField(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    value = filter.value,
                                                                    onValueChange = { newVal ->
                                                                        currentFilters = currentFilters.toMutableList().apply {
                                                                            this[index] = filter.copy(value = newVal)
                                                                        }
                                                                    },
                                                                    singleLine = true
                                                                )
                                                                if (filter.value.isEmpty()) {
                                                                    CJText(
                                                                        text = "Value...",
                                                                        fontSize = 11.sp,
                                                                        color = LocalAppTheme.current.colors.secondaryFont
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    )
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.weight(1.5f))
                                            }
                                            
                                            NeumorphicShape(
                                                modifier = Modifier.size(32.dp),
                                                buttonShape = RoundedCornerShape(8.dp),
                                                painter = rememberVectorPainter(TrashCan),
                                                onClick = {
                                                    currentFilters = currentFilters.toMutableList().apply {
                                                        removeAt(index)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                    
                                    CJButton(
                                        text = "+ Add Filter",
                                        onClick = {
                                            currentFilters = currentFilters + StackedFilter(FilterField.Name, FilterOperator.Contains, "")
                                        }
                                    )
                                }
                                
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CJText(
                                        text = "Stacked Sorts",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = LocalAppTheme.current.colors.primaryFont
                                    )
                                    
                                    currentSorts.forEachIndexed { index, sort ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CJDropdownPicker(
                                                selectedValue = sort.field,
                                                options = SortField.entries,
                                                onSelect = { newField ->
                                                    currentSorts = currentSorts.toMutableList().apply {
                                                        this[index] = sort.copy(field = newField)
                                                    }
                                                },
                                                label = { it.name },
                                                modifier = Modifier.weight(1.5f)
                                            )
                                            
                                            CJButton(
                                                text = if (sort.ascending) "Ascending" else "Descending",
                                                onClick = {
                                                    currentSorts = currentSorts.toMutableList().apply {
                                                        this[index] = sort.copy(ascending = !sort.ascending)
                                                    }
                                                },
                                                modifier = Modifier.weight(1.2f)
                                            )
                                            
                                            NeumorphicShape(
                                                modifier = Modifier.size(32.dp),
                                                buttonShape = RoundedCornerShape(8.dp),
                                                painter = rememberVectorPainter(TrashCan),
                                                onClick = {
                                                    currentSorts = currentSorts.toMutableList().apply {
                                                        removeAt(index)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                    
                                    CJButton(
                                        text = "+ Add Sort",
                                        onClick = {
                                            currentSorts = currentSorts + StackedSort(SortField.Name, true)
                                        }
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CJButton(
                                    text = "Clear All",
                                    onClick = {
                                        currentFilters = emptyList()
                                        currentSorts = emptyList()
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                CJButton(
                                    text = "Apply",
                                    onClick = {
                                        onIntent(Intent.SetStackedFilters(currentFilters))
                                        onIntent(Intent.SetStackedSorts(currentSorts))
                                        isFiltersSortOverlayOpen = false
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                )
            }
        }
    }
}

// A single tappable icon cell inside the fused toolbar group. All segments share the
// same fixed width so the control reads as one uniform group. Optionally renders a small
// count badge in its top-end corner; the badge text color adapts to the primary color's
// brightness so it stays readable on both light and dark primaries.
@Composable
private fun FusedToolbarSegment(
    icon: ImageVector,
    contentDescription: String,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    val theme = LocalAppTheme.current
    val badgeTextColor = if (theme.primaryColor.luminance() > 0.5f) Color.Black else Color.White
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width(40.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.Image(
            painter = rememberVectorPainter(icon),
            contentDescription = contentDescription,
            modifier = Modifier.size(18.dp),
            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(theme.colors.icon)
        )
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 3.dp)
                    .defaultMinSize(minWidth = 15.dp, minHeight = 15.dp)
                    .background(theme.primaryColor, CircleShape)
                    .padding(horizontal = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                CJText(
                    text = badgeCount.toString(),
                    color = badgeTextColor,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// Hairline separator that makes the toolbar segments read as one fused control.
@Composable
private fun ToolbarSegmentDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .fillMaxHeight()
            .padding(vertical = 8.dp)
            .background(LocalAppTheme.current.colors.divide)
    )
}

@Composable
private fun <T> CJDropdownPicker(
    selectedValue: T,
    options: List<T>,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val theme = LocalAppTheme.current
    
    Box(modifier = modifier) {
        NeumorphicShape(
            modifier = Modifier.height(32.dp),
            isPressed = false,
            buttonShape = RoundedCornerShape(8.dp),
            onClick = { expanded = true },
            content = { _ ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxHeight().padding(horizontal = 8.dp)
                ) {
                    CJText(
                        text = label(selectedValue),
                        fontSize = 12.sp,
                        color = theme.colors.primaryFont
                    )
                }
            }
        )
        
        // Themed dropdown matching the markdown editor's SlashMenu/WikiLinkMenu: a rounded,
        // bordered popup over backgroundSecondary, with the current value highlighted.
        if (expanded) {
            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(0, with(LocalDensity.current) { 36.dp.roundToPx() }),
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true)
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(min = 160.dp, max = 260.dp)
                        .heightIn(max = 280.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(theme.colors.backgroundSecondary)
                        .border(1.dp, theme.colors.statusBarBorder, RoundedCornerShape(12.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    options.forEach { option ->
                        val selected = option == selectedValue
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (selected) theme.primaryColor.copy(alpha = 0.14f)
                                    else Color.Transparent
                                )
                                .clickable {
                                    onSelect(option)
                                    expanded = false
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CJText(
                                text = label(option),
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                color = if (selected) theme.primaryColor else theme.colors.primaryFont
                            )
                        }
                    }
                }
            }
        }
    }
}