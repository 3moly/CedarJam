package com.moly3.cedarjam.pages.page_graph.ui.internal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.LocalPlatformContext
import com.moly3.cedarjam.core.domain.func.getPlatform
import com.moly3.cedarjam.core.domain.io
import com.moly3.cedarjam.core.domain.model.FileTypeExt
import com.moly3.cedarjam.core.domain.model.Platform
import com.moly3.cedarjam.core.domain.model.node.ObsidianGraphData
import com.moly3.cedarjam.core.domain.model.toFileType
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.compositions.LocalTextStyle
import com.moly3.cedarjam.core.ui.onPointerEvent
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.pages.page_graph.Intent
import com.moly3.cedarjam.pages.page_graph.State
import com.moly3.cedarjam.pages.page_graph.ui.internal.settingsPanel.SettingsPanel
import com.moly3.dataviz.core.graph.engine.IGraphEngine
import com.moly3.dataviz.core.graph.model.GroupHullDef
import com.moly3.dataviz.core.graph.model.GroupId
import com.moly3.dataviz.core.graph.model.GroupMembership
import com.moly3.dataviz.core.graph.model.GroupModel
import com.moly3.dataviz.graph.features.atlas.AtlasTier
import com.moly3.dataviz.graph.ui.AtlasPainterLoader
import com.moly3.dataviz.graph.ui.Graph
import com.moly3.dataviz.graph.ui.TierSelection
import com.moly3.dataviz.graph.ui.rememberAtlasComposer
import com.moly3.dataviz.graph.ui.rememberMovementTracker
import kotlinx.collections.immutable.persistentMapOf
import kotlin.time.ExperimentalTime


/** Wraps a painter so it draws in a single [tint] colour — used to bake themed icons into the atlas. */
private class TintedPainter(
    private val delegate: Painter,
    private val tint: Color,
) : Painter() {
    override val intrinsicSize: Size get() = delegate.intrinsicSize
    override fun DrawScope.onDraw() {
        with(delegate) { draw(size, colorFilter = ColorFilter.tint(tint)) }
    }
}

@OptIn(ExperimentalTime::class)
@Composable
internal fun PageContent(
    state: State,
    engine: IGraphEngine<String, ObsidianGraphData>,
    onIntent: (Intent) -> Unit
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(LocalAppTheme.current.colors.backgroundPrimary)
            .onPointerEvent(PointerEventType.Enter) {
                onIntent(Intent.SetIsMouseCaptured(true))
            }
            .onPointerEvent(PointerEventType.Move) {
                onIntent(Intent.SetIsMouseCaptured(true))
            }
            .onPointerEvent(PointerEventType.Exit) {
                onIntent(Intent.SetIsMouseCaptured(false))
            }) {

        val accentColor = LocalAppTheme.current.primaryColor
        val fontColor = LocalAppTheme.current.colors.primaryFont
        val textStyle = LocalTextStyle.current
        val settings = remember(accentColor, state.partConfig.config, fontColor) {

            state.partConfig.config.copy(
                zoom = state.partConfig.config.zoom.copy(stepIn = 1.03f, stepOut = 1f / 1.03f),
                theme = state.partConfig.config.theme.copy(
                    accentColor = accentColor,
                    textColor = fontColor,
                    draggedNodeColor = accentColor,
                    hoveredNodeColor = accentColor
                ),
            )
        }

        val density = LocalDensity.current

        val context = LocalPlatformContext.current
        val coilImageLoader = remember { ImageLoader(context) }
        // Real image-preview loader: image File nodes get a downsampled thumbnail
        // baked into the atlas (same idea as the workspace mini-graph preview toggle).
        val loader: AtlasPainterLoader<String, ObsidianGraphData> = { node ->
            when (val dt = node.data) {
                is ObsidianGraphData.File ->
                    if (!dt.isDirectory && dt.extension.toFileType() == FileTypeExt.Image) {
                        loadImageSafely(context, coilImageLoader, dt.fullPath)
                    } else null

                else -> null
            }
        }
        var viewport by remember { mutableStateOf(IntSize.Zero) }
        val movement = rememberMovementTracker(idleMillis = 200)
//        LaunchedEffect(s.velocities) { if (s.velocities.isNotEmpty()) movement.trigger() }
        LaunchedEffect(state.zoom) { movement.trigger() }
        LaunchedEffect(state.graphUserPosition) { movement.trigger() }

        val showImages = state.partConfig.filter.isShowImages
        // Toggling image previews re-classifies image nodes (static glyph <-> loaded
        // preview); nudge the composer so it re-evaluates visibility and rebuilds.
        LaunchedEffect(showImages) { movement.trigger() }

        // Type-aware glyphs for every node kind (mirrors the workspace mini-graph icons).
        // The atlas shader draws tiles untinted, and these vectors have fixed colours
        // (white/black), so we bake them in the accent colour to stay visible on the
        // graph background.
        val iconTint = accentColor
        val videoBase = rememberVectorPainter(vector.collection.Youtube)
        val folderBase = rememberVectorPainter(vector.FolderAdd)
        val tagBase = rememberVectorPainter(vector.Tag)
        val noteBase = rememberVectorPainter(vector.collection.Note)
        val fileBase = rememberVectorPainter(vector.collection.File05)
        val collectionBase = rememberVectorPainter(vector.Data)
        val annotationBase = rememberVectorPainter(vector.collection.Annotation)
        val unresolvedBase = rememberVectorPainter(vector.FileAdd)
        val staticIcons = remember(
            videoBase, folderBase, tagBase, noteBase, fileBase, collectionBase, annotationBase, unresolvedBase, iconTint
        ) {
            persistentMapOf(
                "tag" to TintedPainter(tagBase, iconTint),
                "folder" to TintedPainter(folderBase, iconTint),
                "video" to TintedPainter(videoBase, iconTint),
                "note" to TintedPainter(noteBase, iconTint),
                "file" to TintedPainter(fileBase, iconTint),
                "collection" to TintedPainter(collectionBase, iconTint),
                "annotation" to TintedPainter(annotationBase, iconTint),
                "unresolved" to TintedPainter(unresolvedBase, iconTint),
            )
        }
        val tiers = remember {
            val isIos = getPlatform() == Platform.Ios
            val atlasses = mutableListOf<AtlasTier>()
            atlasses.add(
                AtlasTier(
                    name = "hq",
                    tileSizePx = if (isIos) 64 else 128,
                    selection = TierSelection.TopByDistance(if (isIos) 10 else 100),
                    isCircular = true,
                    freezeOnMove = true,   // <-- was false
                )
            )
//            if (!isIos) {
//                atlasses.add(
//                    AtlasTier(
//                        name = "lq",
//                        tileSizePx = 32,
//                        selection = TierSelection.All,
//                        isCircular = true,
//                        freezeOnMove = getPlatform() == Platform.Ios
//                    )
//                )
//            }
            atlasses
        }

        //persistentMapOf(
        //                "folder" to folder,
        //                "tag" to tag,
        //                "video" to video
        //            ),
        val handle = rememberAtlasComposer(
            nodes = state.graphNodes,
            tiers = tiers,
            viewport = viewport,
            userPosition = state.graphUserPosition,
            zoom = state.zoom,
            coordinates = state.coordinates,
            loader = if (showImages) loader else suspend { null },
            loaderKey = "${state.graphNodes.size}-$showImages",
            staticIcons = staticIcons,
            concurrencyLimit = 3,
            staticIconKey = { id, data ->
                // The toggle gates the whole rich rendering: off -> plain colour circles
                // (the default look), on -> type-aware icons + image previews.
                if (!showImages) null
                else when (val dt = data) {
                    is ObsidianGraphData.Annotation -> "annotation"
                    is ObsidianGraphData.Collection -> "collection"
                    is ObsidianGraphData.CollectionRow -> "note"
                    is ObsidianGraphData.File -> {
                        if (dt.isDirectory) {
                            "folder"
                        } else {
                            when (dt.extension.toFileType()) {
                                // A non-static key routes image files to the loader (preview);
                                // other kinds use their static glyph.
                                FileTypeExt.Image -> "image-preview"
                                FileTypeExt.Video -> "video"
                                else -> "file"
                            }
                        }
                    }

                    is ObsidianGraphData.Tag -> "tag"
                    is ObsidianGraphData.Unresolved -> "unresolved"
                    null -> null
                }
            },
            isMoving = movement.isMoving
        )
        val graphUserPosition = remember { mutableStateOf(state.graphUserPosition) }
        val updatedZoom by rememberUpdatedState(state.zoom)

        val groupModel: GroupModel<String> = remember(
            state.partConfig.config.groupSettings.enabled,
            state.partConfig.groups,
            state.nodeLands,
        ) {
            if (!state.partConfig.config.groupSettings.enabled) {
                GroupModel.empty()
            } else {
                // defs: one hull per configured group, name doubles as identity
                val defs =
                    state.partConfig.groups.filter { d -> d.isVisible && d.isLand }.map { group ->

                        GroupHullDef(
                            id = GroupId(group.name),
                            name = group.name,
                            color = group.color,
                        )
                    }

                // memberships: flatten nodeLands (nodeId -> list of group names)
                val memberships = state.nodeLands.flatMap { (nodeId, groupNames) ->
                    groupNames.map { groupName ->
                        GroupMembership(
                            nodeId = nodeId,
                            groupId = GroupId(groupName),
                        )
                    }
                }

                GroupModel(
                    defs = defs,
                    memberships = memberships
                )
            }
        }

        Graph(
            userPosition = graphUserPosition.value,
            zoom = state.zoom,
            textStyle = textStyle,
            modifier = Modifier.fillMaxSize().onGloballyPositioned { viewport = it.size },
            engine = engine,
            atlasLayers = handle.atlasLayers,
            getIconKey = handle::resolveIconKey,
            groupModel = groupModel,
            settings = settings,
            connections = state.connections,
            stateNodes = state.graphNodes,
            coordinates = state.coordinates,
            velocities = mapOf(),
            isImmediateReheatOnUpdate = false,
            onWatchPosition = { nodePosition ->
                graphUserPosition.value = nodePosition
                onIntent(Intent.SetGraphUserPosition(nodePosition))
            },
            onPanDelta = { delta ->
                val newValue = graphUserPosition.value + (delta / updatedZoom)
                graphUserPosition.value = newValue
                onIntent(Intent.SetGraphUserPosition(newValue))
            },
            onZoomChange = { isGesture, newValue ->

                onIntent(Intent.SetZoom(isGesture, newValue))
            },
            onNodeClick = { node ->
                val data = node.data
                if (data != null) onIntent(Intent.OpenNodeData(data))
            },
            onCoordinatesUpdate = {
                onIntent(Intent.SetCoordinates(it))
            },
            io = io,
            consume = false,
        )
        SettingsPanel(
            zoom = state.zoom,
            nodesCount = state.graphNodes.size,
            isShowSettings = state.isShowSettings,
            onIntent = onIntent,
            partConfig = state.partConfig
        )
    }
}