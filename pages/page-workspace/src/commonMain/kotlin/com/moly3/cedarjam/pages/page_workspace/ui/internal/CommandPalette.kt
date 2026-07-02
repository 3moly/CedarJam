package com.moly3.cedarjam.pages.page_workspace.ui.internal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.domain.model.FileTreeNode
import com.moly3.cedarjam.core.domain.model.FileTreeNode.Companion.getAllFilesByExtension
import com.moly3.cedarjam.core.domain.model.UIState
import com.moly3.cedarjam.core.domain.model.navigation.input.CollectionPageInput
import com.moly3.cedarjam.core.domain.model.navigation.input.CollectionRowPageInput
import com.moly3.cedarjam.core.domain.model.navigation.input.FilePageInput
import com.moly3.cedarjam.core.domain.model.navigation.input.TagPageInput
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.core.ui.uikit.CJTextField
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.command_palette_hint
import org.jetbrains.compose.resources.stringResource
import com.moly3.cedarjam.navigation.Route
import com.moly3.cedarjam.pages.page_workspace.WorkspaceComponent
import kotlinx.coroutines.launch

private data class PaletteEntry(val label: String, val kind: String, val onSelect: () -> Unit)

/**
 * Quick-jump command palette: type to filter collections, tags and notes; pick one
 * to navigate. Reaches the whole workspace via [component].
 */
@Composable
internal fun CommandPalette(
    component: WorkspaceComponent,
    onClose: () -> Unit,
) {
    val theme = LocalAppTheme.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    val collections by component.workspaceSession.collectionsFlow.collectAsState(emptyList())
    val tags by component.workspaceSession.tagsFlow.collectAsState(emptyList())
    val rows by component.workspaceSession.collectionRowsFlow.collectAsState(emptyList())
    val filesInitial: UIState<List<FileTreeNode>, String> = UIState.Loading
    val filesState by component.workspaceSession.filesFlow.collectAsState(filesInitial)

    val entries = remember(collections, tags, rows, filesState, query) {
        val notes = filesState.getOrDefault(emptyList()).getAllFilesByExtension(null)
        val all = ArrayList<PaletteEntry>(collections.size + tags.size + rows.size + notes.size)
        collections.forEach { c ->
            all.add(PaletteEntry(c.name, "collection") {
                component.onNavigate(Route.Collection(CollectionPageInput(c.id)))
                onClose()
            })
        }
        tags.forEach { t ->
            all.add(PaletteEntry(t.name, "tag") {
                component.onNavigate(Route.Tag(TagPageInput(id = t.id)))
                onClose()
            })
        }
        rows.forEach { r ->
            all.add(PaletteEntry(r.name, "row") {
                component.onNavigate(
                    Route.CollRow(
                        CollectionRowPageInput(collectionId = r.collectionId, rowId = r.id)
                    )
                )
                onClose()
            })
        }
        notes.filterIsInstance<FileTreeNode.File>().forEach { f ->
            all.add(PaletteEntry(f.name.name, "note") {
                scope.launch {
                    val ts = component.workspaceSession.fileManagerService
                        .openFile(f.getRelativePath(), isReadOnly = false)
                    component.onNavigate(Route.File(FilePageInput(ts)))
                }
                onClose()
            })
        }
        val q = query.trim().lowercase()
        if (q.isEmpty()) all.take(50)
        else all.filter { it.label.lowercase().contains(q) }.take(50)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            .onPreviewKeyEvent { event ->
                if (event.key == Key.Escape && event.type == KeyEventType.KeyDown) {
                    onClose()
                    true
                } else {
                    false
                }
            }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClose() },
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .padding(top = 80.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth(0.9f)
                .background(theme.colors.backgroundPrimary, RoundedCornerShape(12.dp))
                // Swallow clicks inside the card so the scrim's onClose doesn't fire.
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CJTextField(
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                value = query,
                singleLine = true,
                onValueChange = { query = it },
            )
            if (query.isEmpty()) {
                CJText(
                    text = stringResource(Res.string.command_palette_hint),
                    color = theme.colors.secondaryFont,
                    fontSize = 13.sp,
                )
            }
            LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                items(entries) { entry ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { entry.onSelect() }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        CJText(text = entry.label, fontSize = 15.sp, color = theme.colors.primaryFont)
                        CJText(text = entry.kind, fontSize = 11.sp, color = theme.colors.secondaryFont)
                    }
                }
            }
        }
    }
}
