package com.moly3.cedarjam.pages.page_collection.ui.internal

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import com.mohamedrejeb.compose.dnd.drop.dropTarget
import com.moly3.cedarjam.core.domain.model.CollectionDTO
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.CollectionViewType
import com.moly3.cedarjam.core.domain.model.TagCollectionRowDTO
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.domain.model.WorkspacePresentation
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.compositions.LocalDragAndDrop
import com.moly3.cedarjam.core.ui.model.FileTreeItemPresentation
import com.moly3.cedarjam.core.ui.service.TtsState
import com.moly3.cedarjam.core.ui.uikit.CJButton
import com.moly3.cedarjam.core.ui.uikit.CJDataTable
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.core.ui.uikit.Header
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.add_tag
import com.moly3.cedarjam.ui.delete_row
import com.moly3.cedarjam.ui.name
import com.moly3.cedarjam.ui.open_row
import com.moly3.cedarjam.ui.progress
import com.moly3.cedarjam.ui.tags
import org.jetbrains.compose.resources.stringResource
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.serialization.Serializable

@Serializable
data class CollectionRowPresentation(
    val isDragged: Boolean,
    val row: CollectionRowDTO,
    val tags: ImmutableList<TagCollectionRowDTO>
)

@Composable
internal fun CollectionDataGrid(
    modifier: Modifier,
    collection: CollectionDTO,
    workspace: WorkspacePresentation?,
    rows: ImmutableList<CollectionRowDTO>,
    tags: ImmutableList<TagDTO>,
    tagCollectionRows: ImmutableList<TagCollectionRowDTO>,
    openRow: (CollectionRowDTO) -> Unit,
    addTag: (CollectionRowDTO) -> Unit,
    renameRow: (CollectionRowDTO, String) -> Unit,
    onSetDocument: (FileTreeItemPresentation, CollectionRowDTO) -> Unit,
    deleteRow: (CollectionRowDTO) -> Unit,
    openDocument: (String) -> Unit
) {
    val viewType = collection.viewType
    val dragAndDropState = LocalDragAndDrop.current
    val draggableItems = remember { mutableStateMapOf<Long, Boolean>() }
    val presentations = remember(rows, tagCollectionRows, draggableItems) {
        rows.map { row ->
            CollectionRowPresentation(
                isDragged = draggableItems[row.id.value] ?: false,
                row = row,
                tags = tagCollectionRows.filter {
                    row.id == it.rowId
                }.toPersistentList()
            )
        }.toPersistentList()
    }
    val nameLabel = stringResource(Res.string.name)
    val progressLabel = stringResource(Res.string.progress)
    val tagsLabel = stringResource(Res.string.tags)
    val headers: PersistentList<Header<CollectionRowPresentation>> =
        remember(presentations, viewType, nameLabel, progressLabel, tagsLabel) {
            val lists = mutableListOf<Header<CollectionRowPresentation>>()
            if (viewType != CollectionViewType.Word) {
                lists.add(imgHeader(workspace = workspace, openDocument = {
                    openDocument(it)
                }))
            }
            lists.addAll(
                listOf(
                    Header(
                        rowMinWidth = 140.dp,
                        headerName = nameLabel,
                        content = { rowPres ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CJText(
                                    text = rowPres.row.name,
                                    modifier = Modifier.weight(1f)
                                )
                                val lang = collection.language ?: "en"
                                CJText(
                                    text = "🔊",
                                    modifier = Modifier
                                        .clickable { TtsState.speak(rowPres.row.name, lang) }
                                        .padding(4.dp),
                                    fontSize = 18.sp
                                )
                            }
                        }
                    ),
                    Header(
                        rowWeight = 1f,
                        rowMinWidth = 100.dp,
                        headerName = progressLabel,
                        content = {
                            val isCompleted = it.row.isCompleted || (it.row.currentProgress != null && it.row.progressMax != null && it.row.progressMax!! > 0 && it.row.currentProgress!! >= it.row.progressMax!!)
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    CJText(it.row.currentProgress?.toInt()?.toString() ?: "0", maxLines = 1, color = if (isCompleted) Color(0xFF2E7D32) else Color.Unspecified, fontWeight = if (isCompleted) FontWeight.Bold else FontWeight.Normal)
                                    if (isCompleted) {
                                        CJText("✓", color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }
                                }
                                CJText(it.row.progressMax?.toInt()?.toString() ?: "0", maxLines = 1, color = if (isCompleted) Color(0xFF2E7D32) else Color.Unspecified)
                            }
                        }
                    ),
                    Header(
                        rowWidth = 150.dp,
                        headerName = tagsLabel,
                        content = { row ->
                            val sorted = remember(row, tagCollectionRows) {
                                tagCollectionRows.filter { d -> d.rowId == row.row.id }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(
                                    rememberScrollState()
                                ), horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                for (item in sorted) {
                                    val tag = tags.firstOrNull { d -> d.id == item.tagId }
                                    if (tag != null) {
                                        CJButton(
                                            modifier = Modifier.width(100.dp),
                                            text = tag.name,
                                            backColor = tag.color
                                        ) {
//                                    addTag(row)
                                        }
                                    } else {
                                        CJButton(
                                            modifier = Modifier.width(100.dp),
                                            text = item.tagId.toString(),
                                            backColor = Color.Green
                                        ) {
//                                    addTag(row)
                                        }
                                    }

                                }
                                CJButton(
                                    modifier = Modifier.width(100.dp),
                                    text = stringResource(Res.string.add_tag)
                                ) {
                                    addTag(row.row)
                                }
                            }
//                            FlowRow(
//                                modifier = Modifier.fillMaxWidth(),
//                                horizontalArrangement = Arrangement.spacedBy(8.dp),
//                                verticalArrangement = Arrangement.spacedBy(8.dp)
//                            ) {
//
//                            }
                        }
                    ),
                    Header(
                        headerName = "",
                        content = { row ->
                            CJButton(
                                text = stringResource(Res.string.open_row)
                            ) {
                                openRow(row.row)
                            }
                        }
                    ),
                    Header(
                        headerName = "",
                        content = { row ->
                            CJButton(
                                text = stringResource(Res.string.delete_row)
                            ) {
                                deleteRow(row.row)
                            }
                        }
                    ),
                )
            )
            lists.toPersistentList()
        }
    val primaryColor = LocalAppTheme.current.primaryColor
    CJDataTable(
        modifier = modifier.fillMaxSize(),
        itemModifierBuilder = { data ->
            this.dropTarget(
                key = "targetKey: ${data.row.id}",
                state = dragAndDropState,
                onDragEnter = {
                    draggableItems[data.row.id.value] = true
                },
                onDragExit = {
                    draggableItems[data.row.id.value] = false
                },
                onDrop = { state ->
                    println("state: ${state}")
                    draggableItems[data.row.id.value] = false

                    //isDragTarget = false
                    onSetDocument(state.data, data.row)
                }
            ).let {
                if (draggableItems[data.row.id.value] == true)
                    it.border(3.dp, primaryColor)
                else
                    it
            }
        },
        headers = headers,
        data = presentations
    )
}