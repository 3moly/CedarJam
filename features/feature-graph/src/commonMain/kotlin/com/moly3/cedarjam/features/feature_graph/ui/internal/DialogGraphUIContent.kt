package com.moly3.cedarjam.features.feature_graph.ui.internal

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.moly3.cedarjam.core.domain.func.hiddenDirectory
import com.moly3.cedarjam.core.domain.func.pathWrapper
import com.moly3.cedarjam.core.domain.model.FileTreeNode
import com.moly3.cedarjam.core.domain.model.TimeMachine
import com.moly3.cedarjam.core.domain.model.UIState
import com.moly3.cedarjam.core.domain.model.node.ObsidianGraphData
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.compositions.LocalHazeState
import com.moly3.cedarjam.core.ui.compositions.LocalWorkspacePath
import com.moly3.cedarjam.core.ui.func.blendMode
import com.moly3.cedarjam.core.ui.func.getPageTypeIcon
import com.moly3.cedarjam.core.ui.func.rememberCJText
import com.moly3.cedarjam.core.ui.model.PageNameData
import com.moly3.cedarjam.core.ui.uikit.ButtSnapType
import com.moly3.cedarjam.core.ui.uikit.CJButtSnap
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.core.ui.uikit.NeumorphicShape
import com.moly3.cedarjam.core.ui.uikit.UIStateSuccessOnly
import com.moly3.cedarjam.features.feature_graph.Intent
import com.moly3.cedarjam.features.feature_graph.State
import com.moly3.cedarjam.features.feature_graph.model.GraphPage
import com.moly3.cedarjam.features.feature_graph.ui.internal.graphPages.GraphPageContent
import com.moly3.cedarjam.core.ui.uikit.TimeMachineList
import com.moly3.cedarjam.core.ui.uikit.UIStateContentNoBox
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.tags
import com.moly3.dataviz.core.graph.engine.IGraphEngine
import com.moly3.lazyflow.FlowItemSize
import com.moly3.lazyflow.items
import com.moly3.lazyflow.ui.LazyFlow
import com.moly3.lazyflow.ui.rememberLazyFlowState
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import org.jetbrains.compose.resources.stringResource
import vector.BarLeft
import vector.NetworkNode
import vector.collection.Note

@Composable
internal fun DialogGraphUIContent(
     engine: IGraphEngine<String, ObsidianGraphData>,
    pageNameData: PageNameData?,
    state: State,
    onIntent: (Intent) -> Unit
) {
    val backgroundSecondary = LocalAppTheme.current.colors.backgroundSecondary
    val hazeStyle = remember(backgroundSecondary) {
        HazeStyle(
            backgroundColor = backgroundSecondary,
            tints = listOf(HazeTint(backgroundSecondary.copy(0.2f))),
            blurRadius = 16.dp,
            noiseFactor = HazeDefaults.noiseFactor
        )
    }

    FileMenuContent(
        modifier = Modifier
            .safeDrawingPadding()
            .fillMaxSize(),
        borderModifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .hazeEffect(LocalHazeState.current, hazeStyle),
        isOpenedMenu = state.isShowContent,
        openWorkspaceSettings = { onIntent(Intent.OpenWorkspaceSettings) },
        onClick = {
            //isPressed = !isPressed
        },
        content = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (pageNameData != null) {
                    val imgVector = pageNameData.pageType.getPageTypeIcon()
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (imgVector != null)
                            NeumorphicShape(
                                modifier = Modifier.size(40.dp),
                                isPressed = true,
                                buttonShape = RoundedCornerShape(100.dp),
                                painter = rememberVectorPainter(imgVector),
                                onClick = {}
                            )
                        NeumorphicShape(
                            modifier = Modifier.weight(1f).height(40.dp),
                            isPressed = true,
                            buttonShape = RoundedCornerShape(100.dp),
                            content = {
                                CJText(text = pageNameData.name.rememberCJText())
                            },
                            onClick = {}
                        )
                        NeumorphicShape(
                            modifier = Modifier.size(40.dp),
                            isPressed = true,
                            buttonShape = RoundedCornerShape(100.dp),
                            content = {
                                CJText(text = "pdf")
                            },
                            onClick = {}
                        )
                    }
                }
            }
            NoteMetaConnectionsDock(
                headings = state.headings,
                backlinks = state.backlinks,
                outgoingLinks = state.outgoingLinks,
                unlinkedMentions = state.unlinkedMentions,
                coverage = null,
                review = state.noteReview,
                onGrade = { onIntent(Intent.GradeNote(it)) },
                onOpenBacklink = { onIntent(Intent.OpenBacklink(it)) },
                onOpenWikiLink = { onIntent(Intent.OpenWikiLink(it)) },
                onLinkMention = { onIntent(Intent.LinkMention(it)) },
                tags = state.tagsState.getOrNull()?.toPersistentList(),
                tagLinks = state.tagLinks,
                onAddTag = { onIntent(Intent.AddTag) },
                onRemoveTag = { onIntent(Intent.RemoveTagLink(it)) },
                modifier = Modifier.weight(1f),
                initiallyExpanded = true,
                hideCollapseChevron = true,
                graphContent = {
                    GraphPageContent(
                        state = state,
                        onIntent = onIntent,
                        engine = engine
                    )
                }
            )
        }
    )
}