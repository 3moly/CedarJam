package com.moly3.cedarjam.pages.page_workspace.minigraph

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.moly3.cedarjam.core.domain.model.FileTypeExt
import com.moly3.cedarjam.core.domain.model.node.ObsidianGraphData
import com.moly3.cedarjam.core.domain.model.toFileType
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.uikit.CJText
import vector.Data
import vector.FileAdd
import vector.Image02
import vector.NetworkNode
import vector.Tag
import vector.collection.Annotation
import vector.collection.File05
import vector.collection.Note
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Compact, read-only render of the workspace wiki-link map for the left panel.
 *
 * Edges are thin Canvas lines; each node is drawn as a **static, type-aware icon**
 * (tags get the tag glyph in their colour, notes/files/collections/rows/annotations
 * get their own glyph). Image files can optionally show a real thumbnail preview
 * (experimental, toggled in the header). Node size scales with its connection count,
 * and the header shows the totals. The layout is precomputed and frozen by
 * [MiniGraphController], so this composable just fits-to-bounds and places icons.
 */
@Composable
fun WorkspaceMiniGraph(
    state: MiniGraphUiState,
    onOpenNode: (ObsidianGraphData) -> Unit,
    modifier: Modifier = Modifier,
    /** Graph-id of the entity in the active tab — drawn highlighted in the primary colour. */
    selectedId: String? = null,
) {
    if (state.nodes.isEmpty()) return

    val theme = LocalAppTheme.current
    val edgeColor = theme.primaryColor.copy(alpha = 0.22f)
    val bg = theme.colors.backgroundSecondary

    // Image previews are an experiment: heavier (one decode per image node) and off by default.
    var showImagePreviews by remember { mutableStateOf(false) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val transform = remember(state, canvasSize) {
        if (canvasSize.width == 0 || canvasSize.height == 0) {
            FitTransform(1f, 0f, 0f)
        } else {
            var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE
            var minY = Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
            for (n in state.nodes) {
                if (n.x < minX) minX = n.x; if (n.x > maxX) maxX = n.x
                if (n.y < minY) minY = n.y; if (n.y > maxY) maxY = n.y
            }
            val gw = (maxX - minX).coerceAtLeast(1f)
            val gh = (maxY - minY).coerceAtLeast(1f)
            val pad = PADDING_PX
            val scale = min((canvasSize.width - 2 * pad) / gw, (canvasSize.height - 2 * pad) / gh)
                .coerceIn(0.01f, MAX_SCALE)
            val ox = (canvasSize.width - gw * scale) / 2f - minX * scale
            val oy = (canvasSize.height - gh * scale) / 2f - minY * scale
            FitTransform(scale, ox, oy)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Header: connection totals (left) + experimental image-preview toggle (right).
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = rememberVectorPainter(NetworkNode),
                contentDescription = null,
                modifier = Modifier.size(11.dp),
                colorFilter = ColorFilter.tint(theme.colors.secondaryFont),
            )
            Spacer(Modifier.size(4.dp))
            CJText(
                text = "${state.nodes.size} nodes · ${state.edges.size} links",
                fontSize = 10.sp,
                color = theme.colors.secondaryFont,
            )
            Spacer(Modifier.weight(1f))
            val toggleOn = showImagePreviews
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (toggleOn) theme.primaryColor.copy(alpha = 0.16f) else Color.Transparent)
                    .clickable { showImagePreviews = !showImagePreviews },
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = rememberVectorPainter(Image02),
                    contentDescription = "Toggle image previews (experimental)",
                    modifier = Modifier.size(13.dp),
                    colorFilter = ColorFilter.tint(if (toggleOn) theme.primaryColor else theme.colors.icon),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(PANEL_HEIGHT.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(bg)
                .onSizeChanged { canvasSize = it },
        ) {
            // Edges underneath the icons.
            Canvas(modifier = Modifier.fillMaxSize()) {
                for ((a, b) in state.edges) {
                    val na = state.nodes[a]; val nb = state.nodes[b]
                    drawLine(
                        color = edgeColor,
                        start = Offset(na.x * transform.scale + transform.ox, na.y * transform.scale + transform.oy),
                        end = Offset(nb.x * transform.scale + transform.ox, nb.y * transform.scale + transform.oy),
                        strokeWidth = EDGE_WIDTH_PX,
                    )
                }
            }
            // Type-aware icon per node, positioned + sized by its connection count.
            // Non-selected first, then the active-tab node on top so its ring is never covered.
            for (n in state.nodes) {
                if (n.id == selectedId) continue
                NodeIconPlaced(n, transform, showImagePreviews, isSelected = false, onOpenNode = onOpenNode)
            }
            state.nodes.firstOrNull { it.id == selectedId }?.let { sel ->
                NodeIconPlaced(sel, transform, showImagePreviews, isSelected = true, onOpenNode = onOpenNode)
            }
        }
    }
}

/** Computes the node's screen position and renders its icon at the right size. */
@Composable
private fun NodeIconPlaced(
    node: MiniGraphNode,
    transform: FitTransform,
    showImagePreview: Boolean,
    isSelected: Boolean,
    onOpenNode: (ObsidianGraphData) -> Unit,
) {
    val sx = node.x * transform.scale + transform.ox
    val sy = node.y * transform.scale + transform.oy
    // The active-tab node is drawn a touch bigger so its primary ring stands out.
    val sizeDp = nodeSizeDp(node.degree) + if (isSelected) 5.dp else 0.dp
    MiniNodeIcon(
        node = node,
        sizeDp = sizeDp,
        showImagePreview = showImagePreview,
        isSelected = isSelected,
        modifier = Modifier
            .offset {
                IntOffset(
                    (sx - sizeDp.toPx() / 2f).roundToInt(),
                    (sy - sizeDp.toPx() / 2f).roundToInt(),
                )
            }
            .size(sizeDp),
        onClick = { node.data?.let(onOpenNode) },
    )
}

@Composable
private fun MiniNodeIcon(
    node: MiniGraphNode,
    sizeDp: Dp,
    showImagePreview: Boolean,
    isSelected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val theme = LocalAppTheme.current
    val baseAccent = node.colorValue?.let { Color(it) }?.takeIf { it != Color.Gray && it != Color.Unspecified }
        ?: theme.primaryColor
    // The node of the current tab is forced to the primary colour + a ring.
    val accent = if (isSelected) theme.primaryColor else baseAccent
    val ring = if (isSelected) Modifier.border(2.dp, theme.primaryColor, CircleShape) else Modifier

    val imagePath = (node.data as? ObsidianGraphData.File)
        ?.takeIf { it.extension.toFileType() == FileTypeExt.Image }
        ?.fullPath

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(theme.colors.backgroundPrimary)
            .then(ring)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (imagePath != null && showImagePreview) {
            AsyncImage(
                model = imagePath,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize().clip(CircleShape)
                    .background(accent.copy(alpha = if (isSelected) 0.30f else 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = rememberVectorPainter(node.icon()),
                    contentDescription = null,
                    modifier = Modifier.size(sizeDp * 0.62f),
                    colorFilter = ColorFilter.tint(accent),
                )
            }
        }
    }
}

/** Type-aware glyph for a mini-graph node. */
private fun MiniGraphNode.icon(): ImageVector = when (val d = data) {
    is ObsidianGraphData.Tag -> Tag
    is ObsidianGraphData.Collection -> Data
    is ObsidianGraphData.CollectionRow -> Note
    is ObsidianGraphData.Annotation -> Annotation
    is ObsidianGraphData.File ->
        if (d.extension.toFileType() == FileTypeExt.Image) Image02 else File05
    is ObsidianGraphData.Unresolved -> FileAdd
    null -> Note
}

/** Node icon size grows with its connection count, so hubs read bigger at a glance. */
private fun nodeSizeDp(degree: Int): Dp = (13f + min(degree, 12) * 1.1f).dp

private class FitTransform(val scale: Float, val ox: Float, val oy: Float)

private const val PANEL_HEIGHT = 170
private const val PADDING_PX = 16f
private const val MAX_SCALE = 6f
private const val EDGE_WIDTH_PX = 1f
