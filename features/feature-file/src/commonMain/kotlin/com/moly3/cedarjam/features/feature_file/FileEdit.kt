package com.moly3.cedarjam.features.feature_file

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import com.moly3.cedarjam.core.domain.features.mdprops.DocumentHistory
import com.moly3.cedarjam.core.domain.features.mdprops.MarkdownDecoder
import com.moly3.cedarjam.core.domain.features.mdprops.MarkdownEncoder
import com.moly3.cedarjam.core.ui.func.isCompactUI
import com.moly3.cedarjam.core.ui.uikit.ButtSnapType
import com.moly3.cedarjam.core.ui.uikit.CJButtSnap
import com.moly3.cedarjam.core.ui.uikit.CJButton
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.core.ui.uikit.markdown_editor.v2.MarkdownEditor
import com.moly3.cedarjam.core.ui.uikit.markdown_editor.v2.MarkdownReader
import com.moly3.cedarjam.core.ui.uikit.markdown_editor.v2.WikiLinkSuggestion
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.time.Clock.System

/** The three ways to look at a markdown note. */
private enum class ViewMode { Edit, Read, Raw }

@OptIn(FlowPreview::class)
@Composable
fun FileEdit(
    modifier: Modifier,
    isCompact: Boolean,
    text: String,
    isFocusFirstTime: Boolean = false,
    startFontSize: Float = 16f,
    horizontalPadding: Float = 16f,
    zoom: Float = 1f,
    onWikiLinkClick: (String) -> Unit = {},
    wikiLinkSuggestions: List<WikiLinkSuggestion> = emptyList(),
    embeds: Map<String, String> = emptyMap(),
    queries: Map<String, List<String>> = emptyMap(),
    onMakeCard: (word: String, sentence: String) -> Unit = { _, _ -> },
    onSave: (String) -> Unit = {}
) {
    var viewMode by remember { mutableStateOf(ViewMode.Edit) }
    // Last non-empty in-editor selection (B1) — kept so "Make card" survives the editor losing focus.
    var selectedWord by remember(text) { mutableStateOf("") }
    var selectedSentence by remember(text) { mutableStateOf("") }
    var doc by remember(text) {                       // key on text
        mutableStateOf(MarkdownDecoder.decode(text))
    }
    val history = remember(text) { DocumentHistory(doc) }
    var updatedTimingState by remember { mutableStateOf(0L) }

    Column(modifier.fillMaxSize()) {
        // A single, tab-style control replaces the old loose "Read" button + raw switch.
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (selectedWord.isNotBlank()) {
                CJButton(text = "+ card") {
                    onMakeCard(selectedWord, selectedSentence)
                    selectedWord = ""
                    selectedSentence = ""
                }
            }
            Spacer(Modifier.weight(1f))
            ViewModeSwitch(
                mode = viewMode,
                compact = isCompact || isCompactUI(),
                onModeChange = { viewMode = it },
            )
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (viewMode) {
                ViewMode.Read -> {
                    MarkdownReader(
                        modifier = Modifier.fillMaxSize(),
                        document = doc,
                        onWikiLinkClick = onWikiLinkClick,
                        onResolveEmbed = { embeds[it] },
                        onResolveQuery = { queries[it] },
                    )
                }

                ViewMode.Edit -> {
                    MarkdownEditor(
                        modifier = Modifier.fillMaxSize(),
                        document = doc,
                        onDocumentChange = { updated ->
                            doc = updated
                            updatedTimingState = System.now().toEpochMilliseconds()
                        },
                        history = history,
                        onWikiLinkClick = onWikiLinkClick,
                        wikiLinkSuggestions = wikiLinkSuggestions,
                        onSelectText = { selected, block ->
                            if (selected.isNotBlank()) {
                                selectedWord = selected
                                selectedSentence = block
                            }
                        },
                    )
                }

                ViewMode.Raw -> {
                    val rawText = remember(doc) { MarkdownEncoder.encode(doc) }
                    RawEdit(
                        modifier = Modifier,
                        text = rawText,
                        isFocusFirstTime = isFocusFirstTime,
                        startFontSize = startFontSize,
                        horizontalPadding = horizontalPadding,
                        zoom = zoom,
                        onTextEdit = {},
                    )
                }
            }
        }
    }

    LaunchedEffect(updatedTimingState) {
        snapshotFlow { updatedTimingState }
            .debounce(1000) // 1 second debounce
            .distinctUntilChanged()
            .collectLatest {
                onSave(MarkdownEncoder.encode(doc))
            }
    }
}

/** Segmented Edit / Read / Raw selector, styled like the connections-dock tabs. */
@Composable
private fun ViewModeSwitch(
    mode: ViewMode,
    compact: Boolean,
    onModeChange: (ViewMode) -> Unit,
) {
    val fontSize = if (compact) 10.sp else 12.sp
    Row(verticalAlignment = Alignment.CenterVertically) {
        ViewMode.entries.forEachIndexed { index, entry ->
            val type = when (index) {
                0 -> ButtSnapType.Start
                ViewMode.entries.lastIndex -> ButtSnapType.End
                else -> ButtSnapType.Center
            }
            CJButtSnap(
                isSelected = mode == entry,
                buttType = type,
                content = { color ->
                    CJText(
                        modifier = Modifier.padding(horizontal = if (compact) 6.dp else 10.dp),
                        text = entry.name,
                        color = color,
                        fontSize = fontSize,
                    )
                },
                onClick = { onModeChange(entry) },
            )
        }
    }
}
