package com.moly3.cedarjam.features.feature_canvas.ui.internal

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import com.moly3.cedarjam.core.domain.model.AppColorsData
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.features.feature_canvas.CanvasTool
import com.moly3.cedarjam.features.feature_canvas.Intent
import com.moly3.cedarjam.features.feature_canvas.State
import vector.Add
import kotlin.math.abs

/** Selectable brush sizes (in world units, used as the stroke width). */
private val BRUSH_SIZES = listOf(3f, 8f, 16f, 28f)

/** Quick-pick color palette shown when the draw tool is active. */
private val PRESET_COLORS = listOf(
    Color(0xFFCE7B5A), // app accent (terracotta)
    Color(0xFFEF4444), // red
    Color(0xFFF59E0B), // orange
    Color(0xFFFACC15), // yellow
    Color(0xFF22C55E), // green
    Color(0xFF3B82F6), // blue
    Color(0xFF8B5CF6), // purple
    Color(0xFF111111), // near-black
    Color(0xFFF5F5F5), // near-white
)

/**
 * Floating bottom-center toolbar (Mira/Miro style).
 *
 * The main pill exposes the [CanvasTool]s plus the "add note" action. When the
 * draw tool is active an extra panel slides up with brush-size presets, a quick
 * color palette and a button that opens the full color-picker dialog.
 */
@Composable
internal fun CanvasToolbar(
    modifier: Modifier,
    state: State,
    onIntent: (Intent) -> Unit,
) {
    val theme = LocalAppTheme.current
    val colors = theme.colors
    val accent = theme.primaryColor

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AnimatedVisibility(
            visible = state.tool == CanvasTool.Draw,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            BrushPanel(
                state = state,
                colors = colors,
                accent = accent,
                onIntent = onIntent
            )
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(colors.backgroundSecondary)
                .border(1.dp, colors.statusBarBorder, RoundedCornerShape(18.dp))
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ToolButton(
                painter = rememberVectorPainter(CursorIcon),
                selected = state.tool == CanvasTool.Select,
                accent = accent,
                colors = colors,
                onClick = { onIntent(Intent.SetTool(CanvasTool.Select)) }
            )
            ToolButton(
                painter = rememberVectorPainter(PenIcon),
                selected = state.tool == CanvasTool.Draw,
                accent = accent,
                colors = colors,
                onClick = { onIntent(Intent.SetTool(CanvasTool.Draw)) }
            )
            Box(
                Modifier
                    .padding(horizontal = 2.dp)
                    .height(22.dp)
                    .width(1.dp)
                    .background(colors.statusBarBorder)
            )
            ToolButton(
                painter = rememberVectorPainter(Add),
                selected = false,
                accent = accent,
                colors = colors,
                onClick = { onIntent(Intent.AddShape) }
            )
            ToolButton(
                painter = rememberVectorPainter(Add),
                selected = false,
                accent = accent,
                colors = colors,
                onClick = { onIntent(Intent.PickRowCard) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BrushPanel(
    state: State,
    colors: AppColorsData,
    accent: Color,
    onIntent: (Intent) -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(colors.backgroundSecondary)
            .border(1.dp, colors.statusBarBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BRUSH_SIZES.forEach { size ->
                SizeDot(
                    size = size,
                    selected = abs(state.brushSize - size) < 0.5f,
                    accent = accent,
                    colors = colors,
                    onClick = { onIntent(Intent.SetBrushSize(size)) }
                )
            }
        }

        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.statusBarBorder))

        val activeColor = state.drawColor
        val customSelected = remember(activeColor) {
            PRESET_COLORS.none { it.value == activeColor.value }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PRESET_COLORS.forEach { color ->
                ColorSwatch(
                    color = color,
                    selected = color.value == activeColor.value,
                    accent = accent,
                    onClick = { onIntent(Intent.SetDrawColor(color)) }
                )
            }
            CustomColorButton(
                current = activeColor,
                selected = customSelected,
                accent = accent,
                onClick = { onIntent(Intent.PickDrawColor) }
            )
        }
    }
}

@Composable
private fun ToolButton(
    painter: Painter,
    selected: Boolean,
    accent: Color,
    colors: AppColorsData,
    onClick: () -> Unit,
) {
    val background by animateColorAsState(
        if (selected) accent.copy(alpha = 0.18f) else Color.Transparent
    )
    val tint by animateColorAsState(if (selected) accent else colors.icon)
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painter,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            colorFilter = ColorFilter.tint(tint)
        )
    }
}

@Composable
private fun SizeDot(
    size: Float,
    selected: Boolean,
    accent: Color,
    colors: AppColorsData,
    onClick: () -> Unit,
) {
    val diameter = (6f + size * 0.6f).coerceIn(6f, 24f)
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (selected) accent.copy(alpha = 0.18f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(diameter.dp)
                .clip(CircleShape)
                .background(if (selected) accent else colors.icon)
        )
    }
}

@Composable
private fun ColorSwatch(
    color: Color,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .then(if (selected) Modifier.background(accent) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(if (selected) 22.dp else 28.dp)
                .clip(CircleShape)
                .background(color)
                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
        )
    }
}

@Composable
private fun CustomColorButton(
    current: Color,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val rainbow = remember {
        Brush.sweepGradient(
            listOf(
                Color.Red,
                Color(0xFFFFEB3B),
                Color.Green,
                Color.Cyan,
                Color.Blue,
                Color.Magenta,
                Color.Red
            )
        )
    }
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .then(if (selected) Modifier.background(accent) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(if (selected) 22.dp else 28.dp)
                .clip(CircleShape)
                .background(current)
                .border(2.dp, rainbow, CircleShape)
        )
    }
}
