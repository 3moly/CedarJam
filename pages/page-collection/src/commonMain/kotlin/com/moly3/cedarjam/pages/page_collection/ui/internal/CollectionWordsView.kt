package com.moly3.cedarjam.pages.page_collection.ui.internal

import androidx.compose.foundation.border
import kotlinx.serialization.Serializable
import com.mohamedrejeb.compose.dnd.drop.dropTarget
import com.moly3.cedarjam.core.ui.compositions.LocalDragAndDrop
import com.moly3.cedarjam.core.ui.model.FileTreeItemPresentation
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import vector.Star
import vector.Right2
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.RowId
import com.moly3.cedarjam.core.domain.model.TagCollectionRowDTO
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.compositions.LocalTextStyle
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.core.ui.uikit.CJTextField
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.col_example
import com.moly3.cedarjam.ui.col_modified
import com.moly3.cedarjam.ui.col_word
import com.moly3.cedarjam.ui.open_row
import com.moly3.cedarjam.ui.points_abbr
import com.moly3.cedarjam.ui.progress
import com.moly3.cedarjam.ui.pronunciation
import com.moly3.cedarjam.ui.stars_count
import com.moly3.cedarjam.ui.tags
import com.moly3.cedarjam.ui.time_days_ago
import com.moly3.cedarjam.ui.time_hours_ago
import com.moly3.cedarjam.ui.time_just_now
import com.moly3.cedarjam.ui.time_minutes_ago
import com.moly3.cedarjam.ui.translation
import org.jetbrains.compose.resources.stringResource
import com.moly3.lazyflow.FlowCells
import com.moly3.lazyflow.gridItems
import com.moly3.lazyflow.ui.LazyFlow
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlin.math.roundToInt
import kotlin.time.Clock.System

// ============================================================================
//  Public column-state model
// ============================================================================

@Serializable
enum class WordField {
    Name, Translation, Pronunciation, Example, Tags,
    Progress, Points, Modified
}

private val EDITABLE_FIELDS_SET: Set<WordField> = setOf(
    WordField.Name,
    WordField.Translation,
    WordField.Pronunciation,
    WordField.Example,
    // Tags is rendered as custom chip UI in RowCell, NOT through the EditableCell
    // text-field path. It's intentionally excluded here so Tab navigation skips
    // over it instead of trying to focus a non-existent text field.
)

data class ColumnSpec(
    val field: WordField,
    val width: Dp,
)

val DefaultWordColumns: ImmutableList<ColumnSpec> = persistentListOf(
    ColumnSpec(WordField.Name,          width = 140.dp),
    ColumnSpec(WordField.Translation,   width = 160.dp),
    ColumnSpec(WordField.Pronunciation, width = 120.dp),
    ColumnSpec(WordField.Example,       width = 240.dp),
    ColumnSpec(WordField.Tags,          width = 140.dp),
    ColumnSpec(WordField.Progress,      width =  90.dp),
    ColumnSpec(WordField.Points,        width =  80.dp),
    ColumnSpec(WordField.Modified,      width = 110.dp),
)

private val FIELD_ALIGN: Map<WordField, Alignment.Horizontal> = mapOf(
    WordField.Name          to Alignment.Start,
    WordField.Translation   to Alignment.Start,
    WordField.Pronunciation to Alignment.Start,
    WordField.Example       to Alignment.Start,
    WordField.Tags          to Alignment.Start,
    WordField.Progress      to Alignment.CenterHorizontally,
    WordField.Points        to Alignment.End,
    WordField.Modified      to Alignment.End,
)

/** Localised column header. Resolved at composition time so it follows the active locale. */
@Composable
private fun WordField.title(): String = when (this) {
    WordField.Name          -> stringResource(Res.string.col_word)
    WordField.Translation   -> stringResource(Res.string.translation)
    WordField.Pronunciation -> stringResource(Res.string.pronunciation)
    WordField.Example       -> stringResource(Res.string.col_example)
    WordField.Tags          -> stringResource(Res.string.tags)
    WordField.Progress      -> stringResource(Res.string.progress)
    WordField.Points        -> stringResource(Res.string.points_abbr)
    WordField.Modified      -> stringResource(Res.string.col_modified)
}

private fun WordField.align(): Alignment.Horizontal = FIELD_ALIGN[this] ?: Alignment.Start
private fun WordField.isEditable(): Boolean = this in EDITABLE_FIELDS_SET

private data class CellAddr(val rowId: RowId, val field: WordField)

// Excel-style geometry.
private val CELL_PADDING_H = 8.dp
private val ROW_HEIGHT = 30.dp
private val HEADER_HEIGHT = 28.dp
private val BORDER_WIDTH = 1.dp

// Resize handle: 8dp-wide hit zone straddling the right border line. Wide enough
// to grab comfortably; the visible line is the user's affordance.
private val RESIZE_HANDLE_WIDTH = 8.dp
private val MIN_COLUMN_WIDTH = 40.dp

private val FOCUS_OUTLINE_WIDTH = 2.dp
private val FOCUS_OUTLINE_EXTENT = 2.dp

// ============================================================================
//  Resize state
//
//  Why a snapshot model: previous version stored a single mutable `liveWidthPx`
//  that was *initialised inside* onResizeStart and then incrementally mutated
//  by onResizeDelta. detectHorizontalDragGestures can fire its first delta on
//  the same frame as onDragStart, which created a window where the cell read a
//  stale or zero width and snapped to MIN_COLUMN_WIDTH for one frame — the "ugly
//  instant shrink".
//
//  Now: we snapshot startWidthPx atomically when the gesture begins, and
//  accumulate deltas separately. Displayed width = (start + accumulated).
//  No window where the displayed width is uninitialised.
// ============================================================================
private data class ResizeState(
    val field: WordField,
    val startWidthPx: Float,
    val accumulatedDeltaPx: Float,
) {
    fun currentPx(minPx: Float): Float =
        (startWidthPx + accumulatedDeltaPx).coerceAtLeast(minPx)
}

// ============================================================================
//  Public composable
// ============================================================================

@Composable
internal fun CollectionWordsView(
    rows: ImmutableList<CollectionRowDTO>,
    columns: ImmutableList<ColumnSpec>,
    // Tag data. Pass these from State so the Tags column can resolve and render
    // chips. `tagCollectionRows` is the row↔tag join table; `tags` is the master
    // list looked up by id. If you don't include WordField.Tags in `columns`,
    // these are unused — pass empty lists and the lookups never happen.
    allTags: ImmutableList<TagDTO> = persistentListOf(),
    tagCollectionRows: ImmutableList<TagCollectionRowDTO> = persistentListOf(),
    modifier: Modifier = Modifier,
    onRowClick: (CollectionRowDTO) -> Unit = {},
    onFieldChange: (row: CollectionRowDTO, field: WordField, newValue: String) -> Unit =
        { _, _, _ -> },
    onColumnResize: (field: WordField, newWidth: Dp) -> Unit = { _, _ -> },
    onColumnReorder: (fromIndex: Int, toIndex: Int) -> Unit = { _, _ -> },
    onColumnClick: (WordField) -> Unit = {},
    sortColumn: WordField? = null,
    sortAscending: Boolean = true,
    onAddTag: (row: CollectionRowDTO) -> Unit = {},
    onRemoveTag: (row: CollectionRowDTO, tag: TagDTO) -> Unit = { _, _ -> },
    onSetDocument: (FileTreeItemPresentation, CollectionRowDTO) -> Unit = { _, _ -> },
) {
    val borderColor = LocalAppTheme.current.colors.icon
    val headerBg = LocalAppTheme.current.colors.icon.copy(alpha = 0.08f)

    // Pre-index tags for O(1) row→list-of-tags lookup. Rebuilt when either input
    // changes (immutable lists make this comparison cheap — referential equality
    // is enough on most reducer paths).
    val tagsByRow: Map<RowId, List<TagDTO>> = remember(tagCollectionRows, allTags) {
        val tagById = allTags.associateBy { it.id }
        tagCollectionRows
            .groupBy { it.rowId }
            .mapValues { (_, joins) -> joins.mapNotNull { tagById[it.tagId] } }
    }

    var editingCell by remember { mutableStateOf<CellAddr?>(null) }

    val editableFieldsInOrder: List<WordField> = columns
        .map { it.field }
        .filter { it.isEditable() }

    fun moveEditing(forward: Boolean) {
        val current = editingCell ?: return
        val rowIdx = rows.indexOfFirst { it.id == current.rowId }
        if (rowIdx < 0) {
            editingCell = null
            return
        }
        val colIdx = editableFieldsInOrder.indexOf(current.field)
        if (colIdx < 0) {
            editingCell = null
            return
        }

        var nextRow = rowIdx
        var nextCol = if (forward) colIdx + 1 else colIdx - 1
        if (nextCol >= editableFieldsInOrder.size) {
            nextRow += 1
            nextCol = 0
        } else if (nextCol < 0) {
            nextRow -= 1
            nextCol = editableFieldsInOrder.lastIndex
        }

        editingCell = if (nextRow in rows.indices) {
            CellAddr(rowId = rows[nextRow].id, field = editableFieldsInOrder[nextCol])
        } else {
            null
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        WordsTableHeader(
            columns = columns,
            borderColor = borderColor,
            bgColor = headerBg,
            onColumnResize = onColumnResize,
            onColumnReorder = onColumnReorder,
            onColumnClick = onColumnClick,
            sortColumn = sortColumn,
            sortAscending = sortAscending,
        )

        LazyFlow(
            modifier = Modifier.fillMaxSize(),
            cells = FlowCells.Fixed(1),
            contentPadding = PaddingValues(0.dp),
            verticalGap = 0.dp,
            horizontalGap = 0.dp,
            enterFadeSpec = null,
            slideSpec = null,
        ) {
            gridItems(
                items = rows,
                crossAxis = ROW_HEIGHT,
                key = { it.id },
            ) { row ->
                WordRow(
                    row = row,
                    columns = columns,
                    rowTags = tagsByRow[row.id].orEmpty(),
                    borderColor = borderColor,
                    editingCell = editingCell,
                    onClick = { onRowClick(row) },
                    onActivateCell = { field -> editingCell = CellAddr(row.id, field) },
                    onDeactivateCell = { editingCell = null },
                    onTab = { forward -> moveEditing(forward) },
                    onFieldChange = { field, value -> onFieldChange(row, field, value) },
                    onAddTag = { onAddTag(row) },
                    onRemoveTag = { tag -> onRemoveTag(row, tag) },
                    onSetDocument = { file -> onSetDocument(file, row) },
                )
            }
        }
    }
}

// ============================================================================
//  Header — owns resize + reorder gesture state.
// ============================================================================

@Composable
private fun WordsTableHeader(
    columns: ImmutableList<ColumnSpec>,
    borderColor: Color,
    bgColor: Color,
    onColumnResize: (WordField, Dp) -> Unit,
    onColumnReorder: (Int, Int) -> Unit,
    onColumnClick: (WordField) -> Unit,
    sortColumn: WordField?,
    sortAscending: Boolean,
) {
    val density = LocalDensity.current
    val minPx = with(density) { MIN_COLUMN_WIDTH.toPx() }

    // pointerInput blocks remember their detector closure forever (until their key
    // changes). Anything those closures capture from the outer composition becomes
    // stale on the second invocation. rememberUpdatedState wraps `columns` in a
    // State<…> reference whose `.value` is always fresh — captured by ref, read at
    // gesture-fire time. This is what lets the second drag see the post-first-drag
    // width instead of the original.
    val columnsLatest by rememberUpdatedState(columns)

    var resize by remember { mutableStateOf<ResizeState?>(null) }

    var reorderFromIndex by remember { mutableStateOf<Int?>(null) }
    var reorderOffsetPx by remember { mutableStateOf(0f) }
    var reorderWidthsPx by remember { mutableStateOf<List<Float>>(emptyList()) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(HEADER_HEIGHT)
            .background(bgColor)
            .drawBehind {
                val sw = BORDER_WIDTH.toPx()
                drawHLine(borderColor, y = 0f, sw = sw, width = size.width)
                drawHLine(borderColor, y = size.height - sw, sw = sw, width = size.width)
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Navigation block header spacer
        Box(
            modifier = Modifier
                .width(30.dp)
                .fillMaxHeight()
                .drawBehind {
                    val sw = BORDER_WIDTH.toPx()
                    drawVLine(borderColor, x = size.width - sw, sw = sw, height = size.height)
                }
        )
        columns.forEachIndexed { index, col ->
            // Computed once per composition from snapshot+delta — never reads
            // from an uninitialised live state.
            val effectiveWidth: Dp = if (resize?.field == col.field) {
                with(density) { resize!!.currentPx(minPx).toDp() }
            } else {
                col.width
            }

            val isReordering = reorderFromIndex == index
            val xOffsetPx = if (isReordering) reorderOffsetPx else 0f

            HeaderCell(
                index = index,
                column = col,
                width = effectiveWidth,
                xOffsetPx = xOffsetPx,
                isReordering = isReordering,
                drawLeftBorder = index > 0,
                borderColor = borderColor,
                isSorted = sortColumn == col.field,
                isSortAscending = sortAscending,
                onColumnClick = { onColumnClick(col.field) },
                onResizeStart = {
                    // Look up the column's CURRENT width from the latest props,
                    // not from `col` (which is the closure-captured value from
                    // the first time pointerInput registered its handler).
                    val currentCol = columnsLatest.firstOrNull { it.field == col.field }
                        ?: return@HeaderCell
                    resize = ResizeState(
                        field = currentCol.field,
                        startWidthPx = with(density) { currentCol.width.toPx() },
                        accumulatedDeltaPx = 0f,
                    )
                },
                onResizeDelta = { deltaPx ->
                    val r = resize ?: return@HeaderCell
                    resize = r.copy(accumulatedDeltaPx = r.accumulatedDeltaPx + deltaPx)
                },
                onResizeEnd = {
                    val r = resize ?: return@HeaderCell
                    val newDp = with(density) { r.currentPx(minPx).toDp() }
                    resize = null
                    onColumnResize(r.field, newDp)
                },
                onReorderStart = {
                    reorderFromIndex = index
                    reorderOffsetPx = 0f
                    // Same reason as resize: snapshot widths from the latest
                    // columns list, not the captured `columns` parameter.
                    reorderWidthsPx = columnsLatest.map { with(density) { it.width.toPx() } }
                },
                onReorderDelta = { deltaPx ->
                    val from = reorderFromIndex ?: return@HeaderCell
                    reorderOffsetPx += deltaPx

                    val widths = reorderWidthsPx
                    if (widths.isEmpty()) return@HeaderCell

                    val draggedCentre = columnCentre(widths, from) + reorderOffsetPx

                    if (from < widths.lastIndex) {
                        val rightCentre = columnCentre(widths, from + 1)
                        if (draggedCentre > rightCentre) {
                            onColumnReorder(from, from + 1)
                            reorderOffsetPx -= widths[from + 1]
                            reorderFromIndex = from + 1
                            reorderWidthsPx = swap(widths, from, from + 1)
                            return@HeaderCell
                        }
                    }
                    if (from > 0) {
                        val leftCentre = columnCentre(widths, from - 1)
                        if (draggedCentre < leftCentre) {
                            onColumnReorder(from, from - 1)
                            reorderOffsetPx += widths[from - 1]
                            reorderFromIndex = from - 1
                            reorderWidthsPx = swap(widths, from, from - 1)
                        }
                    }
                },
                onReorderEnd = {
                    reorderFromIndex = null
                    reorderOffsetPx = 0f
                    reorderWidthsPx = emptyList()
                },
            )
        }
    }
}

@Composable
private fun HeaderCell(
    index: Int,
    column: ColumnSpec,
    width: Dp,
    xOffsetPx: Float,
    isReordering: Boolean,
    drawLeftBorder: Boolean,
    borderColor: Color,
    onResizeStart: () -> Unit,
    onResizeDelta: (Float) -> Unit,
    onResizeEnd: () -> Unit,
    onReorderStart: () -> Unit,
    onReorderDelta: (Float) -> Unit,
    onReorderEnd: () -> Unit,
    isSorted: Boolean,
    isSortAscending: Boolean,
    onColumnClick: () -> Unit,
) {
    // Same staleness problem as ResizeHandle: pointerInput captures the callback
    // closures on first registration and the reorder closures upstream close over
    // mutable state (reorderFromIndex, etc). Wrap so the gesture always reads
    // the latest callbacks.
    val reorderStartState by rememberUpdatedState(onReorderStart)
    val reorderDeltaState by rememberUpdatedState(onReorderDelta)
    val reorderEndState by rememberUpdatedState(onReorderEnd)

    Box(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .zIndex(if (isReordering) 2f else 0f)
            .offset { IntOffset(xOffsetPx.roundToInt(), 0) }
            .alpha(if (isReordering) 0.7f else 1f)
            .drawBehind {
                if (drawLeftBorder) {
                    val sw = BORDER_WIDTH.toPx()
                    drawVLine(borderColor, x = 0f, sw = sw, height = size.height)
                }
            },
        contentAlignment = alignmentFor(column.field.align()),
    ) {
        // Title layer — also the reorder long-press target. Right-inset by half
        // the resize handle so the two gestures never share pixels (the resize
        // handle sits straddling the right edge).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable { onColumnClick() }
                .padding(
                    start = CELL_PADDING_H,
                    end = CELL_PADDING_H + RESIZE_HANDLE_WIDTH / 2,
                )
                .pointerInput(column.field, index) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { reorderStartState() },
                        onDragEnd = { reorderEndState() },
                        onDragCancel = { reorderEndState() },
                        onDrag = { change, drag ->
                            change.consume()
                            reorderDeltaState(drag.x)
                        },
                    )
                },
            contentAlignment = alignmentFor(column.field.align()),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CJText(
                    text = column.field.title(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                if (isSorted) {
                    CJText(
                        text = if (isSortAscending) " ▲" else " ▼",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = borderColor
                    )
                }
            }
        }

        // Resize handle on the right edge.
        ResizeHandle(
            field = column.field,
            borderColor = borderColor,
            onResizeStart = onResizeStart,
            onResizeDelta = onResizeDelta,
            onResizeEnd = onResizeEnd,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}

/**
 * Right-edge resize handle.
 *
 * - 8dp-wide hit zone, positioned so its centre sits on the column's right border
 *   (the visible 1px line). User grabs the line they see.
 * - On hover: cursor changes to crosshair, the line brightens to the theme's
 *   primary colour. Both signal "this is interactive" before the user clicks.
 * - On drag: same brightened line is held until release, so the user has a
 *   stable visual anchor even when they move outside the handle's hover bounds.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ResizeHandle(
    field: WordField,
    borderColor: Color,
    onResizeStart: () -> Unit,
    onResizeDelta: (Float) -> Unit,
    onResizeEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val handleHalfPx = with(density) { (RESIZE_HANDLE_WIDTH / 2).toPx() }.roundToInt()

    // pointerInput(field) below captures these callbacks on first registration and
    // does NOT re-capture when field-typed parameters of this composable change
    // (the block is keyed only by `field`). Without rememberUpdatedState, the
    // gesture block calls the lambdas from the first composition forever — and
    // those lambdas closed over a stale `col` upstream, which is what produced
    // "second drag uses the original width". Wrapping in rememberUpdatedState gives
    // us a stable reference whose `.value` always points at the latest lambda.
    val startState by rememberUpdatedState(onResizeStart)
    val deltaState by rememberUpdatedState(onResizeDelta)
    val endState by rememberUpdatedState(onResizeEnd)

    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    var isDragging by remember { mutableStateOf(false) }
    val highlight = isHovered || isDragging
    val highlightColor = LocalAppTheme.current.primaryColor

    Box(
        modifier = modifier
            .width(RESIZE_HANDLE_WIDTH)
            .fillMaxHeight()
            // Push the hit zone half its width past the cell's right edge so the
            // visible border line lands at the handle's horizontal centre.
            .offset { IntOffset(handleHalfPx, 0) }
            .zIndex(3f)  // sit above the title layer's gesture detector
            .hoverable(interaction)
            // Closest stock cursor to "horizontal resize". Compose's PointerIcon
            // set doesn't include a dedicated resize cursor at this version; if
            // your CJ theme exposes one, swap it in here.
            .pointerHoverIcon(PointerIcon.Crosshair)
            .drawBehind {
                val sw = BORDER_WIDTH.toPx()
                val x = (size.width - sw) / 2f
                val color = if (highlight) highlightColor else borderColor
                drawRect(color = color, topLeft = Offset(x, 0f), size = Size(sw, size.height))
            }
            .pointerInput(field) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        isDragging = true
                        startState()
                    },
                    onDragEnd = {
                        isDragging = false
                        endState()
                    },
                    onDragCancel = {
                        isDragging = false
                        endState()
                    },
                    onHorizontalDrag = { change, dx ->
                        change.consume()
                        deltaState(dx)
                    },
                )
            },
    )
}

// ============================================================================
//  Rows
// ============================================================================

@Composable
private fun WordRow(
    row: CollectionRowDTO,
    columns: ImmutableList<ColumnSpec>,
    rowTags: List<TagDTO>,
    borderColor: Color,
    editingCell: CellAddr?,
    onClick: () -> Unit,
    onActivateCell: (WordField) -> Unit,
    onDeactivateCell: () -> Unit,
    onTab: (forward: Boolean) -> Unit,
    onFieldChange: (WordField, String) -> Unit,
    onAddTag: () -> Unit,
    onRemoveTag: (TagDTO) -> Unit,
    onSetDocument: (FileTreeItemPresentation) -> Unit,
) {
    val dragAndDropState = LocalDragAndDrop.current
    var isDragTarget by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val sw = BORDER_WIDTH.toPx()
                drawHLine(borderColor, y = size.height - sw, sw = sw, width = size.width)
            }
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
                    onSetDocument(state.data)
                }
            )
            .let {
                if (isDragTarget) {
                    it.border(3.dp, LocalAppTheme.current.primaryColor)
                } else {
                    it
                }
            }
            .clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Navigation block: square button to open the row detail page
        Box(
            modifier = Modifier
                .width(30.dp)
                .fillMaxHeight()
                .clickable { onClick() }
                .drawBehind {
                    val sw = BORDER_WIDTH.toPx()
                    drawVLine(borderColor, x = size.width - sw, sw = sw, height = size.height)
                },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = rememberVectorPainter(Right2),
                contentDescription = stringResource(Res.string.open_row),
                modifier = Modifier.size(14.dp),
                colorFilter = ColorFilter.tint(LocalAppTheme.current.colors.primaryFont)
            )
        }
        columns.forEachIndexed { index, col ->
            val active = editingCell?.rowId == row.id && editingCell.field == col.field
            RowCell(
                column = col,
                row = row,
                rowTags = rowTags,
                drawLeftBorder = index > 0,
                borderColor = borderColor,
                isActive = active,
                onActivate = { onActivateCell(col.field) },
                onDeactivate = onDeactivateCell,
                onTab = onTab,
                onFieldChange = onFieldChange,
                onAddTag = onAddTag,
                onRemoveTag = onRemoveTag,
            )
        }
    }
}

@Composable
private fun RowCell(
    column: ColumnSpec,
    row: CollectionRowDTO,
    rowTags: List<TagDTO>,
    drawLeftBorder: Boolean,
    borderColor: Color,
    isActive: Boolean,
    onActivate: () -> Unit,
    onDeactivate: () -> Unit,
    onTab: (forward: Boolean) -> Unit,
    onFieldChange: (WordField, String) -> Unit,
    onAddTag: () -> Unit,
    onRemoveTag: (TagDTO) -> Unit,
) {
    val focusOutlineColor = LocalAppTheme.current.primaryColor

    Box(
        modifier = Modifier
            .width(column.width)
            .fillMaxHeight()
            .zIndex(if (isActive) 1f else 0f)
            .drawBehind {
                if (drawLeftBorder) {
                    val sw = BORDER_WIDTH.toPx()
                    drawVLine(borderColor, x = 0f, sw = sw, height = size.height)
                }
            }
            .drawWithContent {
                drawContent()
                if (isActive) {
                    val sw = FOCUS_OUTLINE_WIDTH.toPx()
                    val ex = FOCUS_OUTLINE_EXTENT.toPx()
                    drawRect(
                        color = focusOutlineColor,
                        topLeft = Offset(-ex, -ex),
                        size = Size(size.width + 2 * ex, size.height + 2 * ex),
                        style = Stroke(width = sw),
                    )
                }
            },
        contentAlignment = alignmentFor(column.field.align()),
    ) {
        when (column.field) {
            // Custom UI for tags — chips + hover-revealed "+" button. Bypasses
            // the editable/read-only text paths because tags aren't a string.
            WordField.Tags -> TagsCell(
                tags = rowTags,
                onAddTag = onAddTag,
                onRemoveTag = onRemoveTag,
            )
            WordField.Points -> PointsStarsCell(
                points = row.points,
                onPointsChange = { newValue -> onFieldChange(WordField.Points, newValue.toString()) }
            )
            else -> {
                val text = currentValue(row, column.field)
                if (column.field.isEditable()) {
                    EditableCell(
                        value = text,
                        align = column.field.align(),
                        isActive = isActive,
                        onActivate = onActivate,
                        onDeactivate = onDeactivate,
                        onTab = onTab,
                        onCommit = { newValue -> onFieldChange(column.field, newValue) },
                    )
                } else {
                    ReadOnlyCell(value = text, align = column.field.align())
                }
            }
        }
    }
}

// ============================================================================
//  Tags cell — chip row with hover-revealed "add tag" button.
//
//  Layout: a Row of chips, left-aligned, with the "+" button anchored to the
//  right edge of the cell. On hover the button fades in; without hover it's
//  hidden so the cell stays clean.
//
//  On mobile/touch the hover state never becomes true (no pointer position), so
//  we also show the button when the cell would otherwise be empty — better to
//  reveal an empty cell's only affordance than to leave a dead-looking blank.
// ============================================================================

private val TAG_CHIP_HEIGHT = 18.dp
private val TAG_CHIP_PADDING_H = 6.dp
private val TAG_CHIP_GAP = 4.dp
private val ADD_TAG_BUTTON_SIZE = 18.dp

@Composable
private fun TagsCell(
    tags: List<TagDTO>,
    onAddTag: () -> Unit,
    onRemoveTag: (TagDTO) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()

    // Show the "+" button on hover, OR always if the cell is empty (no chips
    // to indicate this is the tags column).
    val showAddButton = isHovered || tags.isEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .hoverable(interaction)
            .padding(horizontal = CELL_PADDING_H),
    ) {
        // Chip row — left-aligned, clipped if overflows. Right-padded so chips
        // don't slide under the floating "+" button.
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(end = ADD_TAG_BUTTON_SIZE + 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TAG_CHIP_GAP),
        ) {
            // Only render as many chips as plausibly fit. Cheap heuristic: each
            // chip is ~name.length*7px + padding + gap. If you want a proper
            // "+N more" overflow indicator, hook into SubcomposeLayout — overkill
            // for now.
            tags.forEach { tag ->
                TagChip(
                    tag = tag,
                    onClick = { onRemoveTag(tag) },
                )
            }
        }

        // "+" button — anchored to the right edge of the cell.
        if (showAddButton) {
            AddTagButton(
                onClick = onAddTag,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}

@Composable
private fun TagChip(
    tag: TagDTO,
    onClick: () -> Unit,
) {
    // Subtle background tint of the tag's colour; text in the tag's colour
    // proper. Keeps chips readable while still visually grouping by tag.
    Box(
        modifier = Modifier
            .height(TAG_CHIP_HEIGHT)
            .background(
                color = tag.color.copy(alpha = 0.18f),
                shape = RoundedCornerShape(percent = 50),
            )
            .clickable { onClick() }
            .padding(horizontal = TAG_CHIP_PADDING_H),
        contentAlignment = Alignment.Center,
    ) {
        CJText(
            text = tag.name,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun AddTagButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    val theme = LocalAppTheme.current
    val bgColor = if (isHovered) theme.primaryColor.copy(alpha = 0.20f)
    else theme.colors.icon.copy(alpha = 0.10f)
    val fgColor = if (isHovered) theme.primaryColor else theme.colors.icon

    Box(
        modifier = modifier
            .size(ADD_TAG_BUTTON_SIZE)
            .background(color = bgColor, shape = CircleShape)
            .hoverable(interaction)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        // "+" drawn as text so we don't need an icon dependency. If your CJ
        // uikit has an Icon composable for "plus", swap it here.
        CJText(
            text = "+",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

// ============================================================================
//  Editable cell
// ============================================================================

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun EditableCell(
    value: String,
    align: Alignment.Horizontal,
    isActive: Boolean,
    onActivate: () -> Unit,
    onDeactivate: () -> Unit,
    onTab: (forward: Boolean) -> Unit,
    onCommit: (String) -> Unit,
) {
    if (!isActive) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable { onActivate() }
                .padding(horizontal = CELL_PADDING_H),
            contentAlignment = alignmentFor(align),
        ) {
            CJText(text = value, fontSize = 13.sp, maxLines = 1)
        }
        return
    }

    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }

    var buffer by remember(value) {
        mutableStateOf(TextFieldValue(value, selection = TextRange(value.length)))
    }
    var hasFocused by remember { mutableStateOf(false) }
    var handledExit by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    CJTextField(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = CELL_PADDING_H)
            .focusRequester(focusRequester)
            .onFocusChanged { fs ->
                if (fs.isFocused) {
                    hasFocused = true
                } else if (hasFocused && !handledExit) {
                    if (buffer.text != value) onCommit(buffer.text)
                    onDeactivate()
                }
            }
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (e.key) {
                    Key.Tab -> {
                        handledExit = true
                        if (buffer.text != value) onCommit(buffer.text)
                        val forward = !e.isShiftPressed
                        focusManager.clearFocus()
                        onTab(forward)
                        true
                    }
                    Key.Enter, Key.NumPadEnter -> {
                        handledExit = true
                        if (buffer.text != value) onCommit(buffer.text)
                        focusManager.clearFocus()
                        onDeactivate()
                        true
                    }
                    Key.Escape -> {
                        handledExit = true
                        focusManager.clearFocus()
                        onDeactivate()
                        true
                    }
                    else -> false
                }
            },
        value = buffer,
        singleLine = true,
        maxLines = 1,
        imeAction = ImeAction.Next,
        onAnyAction = {
            handledExit = true
            if (buffer.text != value) onCommit(buffer.text)
            focusManager.clearFocus()
            onTab(true)
        },
        textStyle = LocalTextStyle.current.copy(fontSize = 13.sp),
        onValueChange = { buffer = it },
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                inner()
            }
        },
    )
}

@Composable
private fun ReadOnlyCell(value: String, align: Alignment.Horizontal) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = CELL_PADDING_H),
        contentAlignment = alignmentFor(align),
    ) {
        CJText(text = value, fontSize = 13.sp, maxLines = 1)
    }
}

// ============================================================================
//  Field accessors + formatters
// ============================================================================

@Composable
private fun currentValue(row: CollectionRowDTO, field: WordField): String = when (field) {
    WordField.Name          -> row.name
    WordField.Translation   -> row.translation.orEmpty()
    WordField.Pronunciation -> row.pronunciation.orEmpty()
    WordField.Example       -> row.exampleSentence.orEmpty()
    // Tags doesn't go through this string-rendering path — RowCell short-circuits
    // to TagsCell. This branch only exists to keep the `when` exhaustive.
    WordField.Tags          -> ""
    WordField.Progress      -> formatProgress(row.currentProgress, row.progressMax)
    WordField.Points        -> row.points.toString()
    WordField.Modified      -> formatRelativeDate(row.modifiedTime)
}

private fun alignmentFor(horizontal: Alignment.Horizontal): Alignment = when (horizontal) {
    Alignment.Start -> Alignment.CenterStart
    Alignment.End   -> Alignment.CenterEnd
    else            -> Alignment.Center
}

private fun formatProgress(current: Double?, max: Double?): String {
    if (current == null || max == null || max <= 0.0) return "—"
    val pct = ((current / max) * 100.0).toInt().coerceIn(0, 100)
    return "$pct%"
}

@Composable
private fun formatRelativeDate(epochMillis: Long): String {
    val now = System.now().toEpochMilliseconds()
    val diffSec = (now - epochMillis) / 1000L
    return when {
        diffSec < 60      -> stringResource(Res.string.time_just_now)
        diffSec < 3600    -> stringResource(Res.string.time_minutes_ago, (diffSec / 60).toString())
        diffSec < 86_400  -> stringResource(Res.string.time_hours_ago, (diffSec / 3600).toString())
        else              -> stringResource(Res.string.time_days_ago, (diffSec / 86_400).toString())
    }
}

// ============================================================================
//  Drawing + reorder helpers
// ============================================================================

private fun DrawScope.drawHLine(color: Color, y: Float, sw: Float, width: Float) {
    drawRect(color = color, topLeft = Offset(0f, y), size = Size(width, sw))
}

private fun DrawScope.drawVLine(color: Color, x: Float, sw: Float, height: Float) {
    drawRect(color = color, topLeft = Offset(x, 0f), size = Size(sw, height))
}

private fun columnCentre(widths: List<Float>, index: Int): Float {
    var left = 0f
    for (i in 0 until index) left += widths[i]
    return left + widths[index] / 2f
}

private fun <T> swap(list: List<T>, i: Int, j: Int): List<T> {
    val mut = list.toMutableList()
    val tmp = mut[i]
    mut[i] = mut[j]
    mut[j] = tmp
    return mut
}

@Composable
private fun PointsStarsCell(
    points: Long?,
    onPointsChange: (Long) -> Unit,
) {
    val theme = LocalAppTheme.current
    val goldColor = Color(0xFFFFC107)
    val greyColor = theme.colors.icon.copy(alpha = 0.3f)
    val currentRating = points ?: 0L

    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp)
    ) {
        for (i in 1..5) {
            val isFilled = i <= currentRating
            val starColor = if (isFilled) goldColor else greyColor
            Image(
                painter = rememberVectorPainter(Star),
                contentDescription = stringResource(Res.string.stars_count, i),
                modifier = Modifier
                    .size(12.dp)
                    .clickable {
                        val newRating = if (currentRating == i.toLong()) 0L else i.toLong()
                        onPointsChange(newRating)
                    },
                colorFilter = ColorFilter.tint(starColor)
            )
        }
    }
}