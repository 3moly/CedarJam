package com.moly3.cedarjam.pages.page_graph.ui.internal.settingsPanel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.moly3.cedarjam.core.ui.uikit.CJIOSwitch
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.pages.page_graph.Intent
import com.moly3.cedarjam.pages.page_graph.ui.internal.SettingsSection
import com.moly3.dataviz.core.graph.model.GraphSettings

@Composable
fun GraphTextSettingsSection(settings: GraphSettings, onIntent: (Intent) -> Unit) {
    val updateSettings by rememberUpdatedState(settings)
    SettingsSection(title = "Text") {
        SettingsFloatSlider(
            title = "normal font size (sp)",
            value = updateSettings.text.normalFontSizeSp,
            valueRange = 1f..48f,
            onValueChange = {
                val text = updateSettings.text.copy(normalFontSizeSp = it)
                onIntent(Intent.SetGraphSettings(updateSettings.copy(text = text)))
            }
        )
        SettingsFloatSlider(
            title = "active font size (px)",
            value = updateSettings.text.activeFontSizePx,
            valueRange = 1f..72f,
            onValueChange = {
                val text = updateSettings.text.copy(activeFontSizePx = it)
                onIntent(Intent.SetGraphSettings(updateSettings.copy(text = text)))
            }
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            CJText(text = "scale labels with zoom:", modifier = Modifier.weight(1f))
            CJIOSwitch(
                checked = updateSettings.text.scaleLabelsWithZoom,
                onCheckedChange = {
                    val text = updateSettings.text.copy(scaleLabelsWithZoom = !updateSettings.text.scaleLabelsWithZoom)
                    onIntent(Intent.SetGraphSettings(updateSettings.copy(text = text)))
                }
            )
        }
        SettingsFloatSlider(
            title = "min label scale",
            value = updateSettings.text.minLabelScale,
            valueRange = 0.1f..2f,
            onValueChange = {
                val text = updateSettings.text.copy(minLabelScale = it)
                onIntent(Intent.SetGraphSettings(updateSettings.copy(text = text)))
            }
        )
        SettingsFloatSlider(
            title = "max label scale",
            value = updateSettings.text.maxLabelScale,
            valueRange = 1f..5f,
            onValueChange = {
                val text = updateSettings.text.copy(maxLabelScale = it)
                onIntent(Intent.SetGraphSettings(updateSettings.copy(text = text)))
            }
        )
    }
}

@Composable
fun GraphEdgeSettingsSection(settings: GraphSettings, onIntent: (Intent) -> Unit) {
    val updateSettings by rememberUpdatedState(settings)
    SettingsSection(title = "Edges") {
        Row(modifier = Modifier.fillMaxWidth()) {
            CJText(text = "draw pure lines:", modifier = Modifier.weight(1f))
            CJIOSwitch(
                checked = updateSettings.edge.drawPureLines,
                onCheckedChange = {
                    val edge = updateSettings.edge.copy(drawPureLines = !updateSettings.edge.drawPureLines)
                    onIntent(Intent.SetGraphSettings(updateSettings.copy(edge = edge)))
                }
            )
        }
        SettingsFloatSlider(
            title = "stroke width",
            value = updateSettings.edge.strokeWidth,
            valueRange = 0.1f..20f,
            onValueChange = {
                val edge = updateSettings.edge.copy(strokeWidth = it)
                onIntent(Intent.SetGraphSettings(updateSettings.copy(edge = edge)))
            }
        )
        SettingsFloatSlider(
            title = "stroke highlight bonus",
            value = updateSettings.edge.strokeHighlightBonus,
            valueRange = 0.1f..5f,
            onValueChange = {
                val edge = updateSettings.edge.copy(strokeHighlightBonus = it)
                onIntent(Intent.SetGraphSettings(updateSettings.copy(edge = edge)))
            }
        )
        SettingsFloatSlider(
            title = "arrow head length (px)",
            value = updateSettings.edge.arrowHeadLengthPx,
            valueRange = 0f..50f,
            onValueChange = {
                val edge = updateSettings.edge.copy(arrowHeadLengthPx = it)
                onIntent(Intent.SetGraphSettings(updateSettings.copy(edge = edge)))
            }
        )
        SettingsFloatSlider(
            title = "max styled edges total",
            value = updateSettings.edge.maxStyledEdgesTotal.toFloat(),
            valueRange = 0f..1000f,
            onValueChange = {
                val edge = updateSettings.edge.copy(maxStyledEdgesTotal = it.toInt())
                onIntent(Intent.SetGraphSettings(updateSettings.copy(edge = edge)))
            }
        )
    }
}

@Composable
fun GraphSelectionSettingsSection(settings: GraphSettings, onIntent: (Intent) -> Unit) {
    val updateSettings by rememberUpdatedState(settings)
    SettingsSection(title = "Selection") {
        SettingsFloatSlider(
            title = "scale on hover",
            value = updateSettings.selection.scaleOnHover,
            valueRange = 1f..3f,
            onValueChange = {
                val sel = updateSettings.selection.copy(scaleOnHover = it)
                onIntent(Intent.SetGraphSettings(updateSettings.copy(selection = sel)))
            }
        )
        SettingsFloatSlider(
            title = "faded node alpha",
            value = updateSettings.selection.fadedNodeAlpha,
            valueRange = 0f..1f,
            onValueChange = {
                val sel = updateSettings.selection.copy(fadedNodeAlpha = it)
                onIntent(Intent.SetGraphSettings(updateSettings.copy(selection = sel)))
            }
        )
        SettingsFloatSlider(
            title = "faded edge alpha",
            value = updateSettings.selection.fadedEdgeAlpha,
            valueRange = 0f..1f,
            onValueChange = {
                val sel = updateSettings.selection.copy(fadedEdgeAlpha = it)
                onIntent(Intent.SetGraphSettings(updateSettings.copy(selection = sel)))
            }
        )
    }
}

@Composable
fun GraphZoomSettingsSection(settings: GraphSettings, onIntent: (Intent) -> Unit) {
    val updateSettings by rememberUpdatedState(settings)
    SettingsSection(title = "Zoom") {
        SettingsFloatSlider(
            title = "min zoom",
            value = updateSettings.zoom.minZoom,
            valueRange = 0.01f..1f,
            onValueChange = {
                val z = updateSettings.zoom.copy(minZoom = it)
                onIntent(Intent.SetGraphSettings(updateSettings.copy(zoom = z)))
            }
        )
        SettingsFloatSlider(
            title = "max zoom",
            value = updateSettings.zoom.maxZoom,
            valueRange = 1f..20f,
            onValueChange = {
                val z = updateSettings.zoom.copy(maxZoom = it)
                onIntent(Intent.SetGraphSettings(updateSettings.copy(zoom = z)))
            }
        )
    }
}

@Composable
fun GraphWatchSettingsSection(settings: GraphSettings, onIntent: (Intent) -> Unit) {
    val updateSettings by rememberUpdatedState(settings)
    SettingsSection(title = "Watch") {
        SettingsFloatSlider(
            title = "radius multiplier",
            value = updateSettings.watch.radiusMultiplier,
            valueRange = 1f..5f,
            onValueChange = {
                val w = updateSettings.watch.copy(radiusMultiplier = it)
                onIntent(Intent.SetGraphSettings(updateSettings.copy(watch = w)))
            }
        )
        SettingsFloatSlider(
            title = "stroke width",
            value = updateSettings.watch.strokeWidth,
            valueRange = 0.1f..20f,
            onValueChange = {
                val w = updateSettings.watch.copy(strokeWidth = it)
                onIntent(Intent.SetGraphSettings(updateSettings.copy(watch = w)))
            }
        )
    }
}

@Composable
fun GraphThemeSettingsSection(settings: GraphSettings, onIntent: (Intent) -> Unit) {
    // Note: To fully hook this up, you'll need an Intent and a Color Picker dialog in your architecture.
    // This displays the current colors identically to how groups do it.
    val updateSettings by rememberUpdatedState(settings)
    SettingsSection(title = "Theme") {
        val colors = listOf(
            "nodeColor" to updateSettings.theme.nodeColor,
            "nodeOutlineColor" to updateSettings.theme.nodeOutlineColor,
            "accentColor" to updateSettings.theme.accentColor,
            "textColor" to updateSettings.theme.textColor
        )

        colors.forEach { (name, color) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                CJText(text = name, modifier = Modifier.weight(1f))
                Box(
                    Modifier.size(24.dp).background(color, shape = RoundedCornerShape(24.dp))
                )
            }
        }
    }
}