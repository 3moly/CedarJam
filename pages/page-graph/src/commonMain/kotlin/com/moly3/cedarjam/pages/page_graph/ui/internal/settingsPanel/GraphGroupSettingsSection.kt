package com.moly3.cedarjam.pages.page_graph.ui.internal.settingsPanel

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import com.moly3.cedarjam.core.ui.uikit.CJIOSwitch
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.pages.page_graph.Intent
import com.moly3.cedarjam.pages.page_graph.ui.internal.SettingsSection
import com.moly3.dataviz.core.graph.model.GraphSettings

@Composable
fun GraphGroupSettingsSection(
    settings: GraphSettings,
    onIntent: (Intent) -> Unit
) {
    val updateSettings by rememberUpdatedState(settings)
    SettingsSection(
        title = "Group"
    ) {
        SettingsFloatSlider(
            title = "cohesion force",
            value = settings.groupSettings.cohesionForce,
            valueRange = 0.1f..30f,
            onValueChange = {
                val group = updateSettings.groupSettings.copy(cohesionForce = it)
                onIntent(Intent.SetGraphSettings(updateSettings.copy(groupSettings = group)))
            }
        )
        SettingsFloatSlider(
            title = "group separation",
            value = settings.groupSettings.groupSeparation,
            valueRange = 0f..50000f,
            onValueChange = {
                val group = updateSettings.groupSettings.copy(groupSeparation = it)
                onIntent(Intent.SetGraphSettings(updateSettings.copy(groupSettings = group)))
            }
        )
        SettingsFloatSlider(
            title = "group separation",
            value = settings.groupSettings.groupSeparationSoftening,
            valueRange = 0f..50000f,
            onValueChange = {
                val group = updateSettings.groupSettings.copy(groupSeparationSoftening = it)
                onIntent(Intent.SetGraphSettings(updateSettings.copy(groupSettings = group)))
            }
        )
        SettingsFloatSlider(
            title = "hull recompute interval ms",
            value = settings.groupSettings.hullRecomputeIntervalMs.toFloat(),
            valueRange = 0.1f..1_000f,
            onValueChange = {
                val group = updateSettings.groupSettings.copy(hullRecomputeIntervalMs = it.toLong())
                onIntent(Intent.SetGraphSettings(updateSettings.copy(groupSettings = group)))
            }
        )
        SettingsFloatSlider(
            title = "hull recompute interval ms",
            value = settings.groupSettings.hullSettledIntervalMs.toFloat(),
            valueRange = 0.1f..1_000f,
            onValueChange = {
                val group = updateSettings.groupSettings.copy(hullSettledIntervalMs = it.toLong())
                onIntent(Intent.SetGraphSettings(updateSettings.copy(groupSettings = group)))
            }
        )
        SettingsFloatSlider(
            title = "hull recompute interval ms",
            value = settings.groupSettings.hullK.toFloat(),
            valueRange = 0.1f..10f,
            onValueChange = {
                val group = updateSettings.groupSettings.copy(hullK = it.toInt())
                onIntent(Intent.SetGraphSettings(updateSettings.copy(groupSettings = group)))
            }
        )
        SettingsFloatSlider(
            title = "hull recompute interval ms",
            value = settings.groupSettings.hullPadding,
            valueRange = 0.1f..200f,
            onValueChange = {
                val group = updateSettings.groupSettings.copy(hullPadding = it)
                onIntent(Intent.SetGraphSettings(updateSettings.copy(groupSettings = group)))
            }
        )
        SettingsFloatSlider(
            title = "hull smoothing",
            value = updateSettings.groupSettings.hullSmoothing,
            valueRange = 0.0f..1f,
            onValueChange = {
                val group = updateSettings.groupSettings.copy(hullSmoothing = it)
                onIntent(Intent.SetGraphSettings(updateSettings.copy(groupSettings = group)))
            }
        )
        SettingsFloatSlider(
            title = "hull stroke width",
            value = updateSettings.groupSettings.hullStrokeWidth,
            valueRange = 0.1f..10f,
            onValueChange = {
                val group = updateSettings.groupSettings.copy(hullStrokeWidth = it)
                onIntent(Intent.SetGraphSettings(updateSettings.copy(groupSettings = group)))
            }
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            CJText(text = "hull fill:", modifier = Modifier.weight(1f))
            CJIOSwitch(
                checked = updateSettings.groupSettings.hullFill,
                onCheckedChange = {
                    val group = updateSettings.groupSettings.copy(hullFill = !updateSettings.groupSettings.hullFill)
                    onIntent(Intent.SetGraphSettings(updateSettings.copy(groupSettings = group)))
                }
            )
        }
        SettingsFloatSlider(
            title = "hull fill alpha",
            value = updateSettings.groupSettings.hullFillAlpha,
            valueRange = 0.0f..1f,
            onValueChange = {
                val group = updateSettings.groupSettings.copy(hullFillAlpha = it)
                onIntent(Intent.SetGraphSettings(updateSettings.copy(groupSettings = group)))
            }
        )
        SettingsFloatSlider(
            title = "angular hull threshold",
            value = updateSettings.groupSettings.angularHullThreshold,
            valueRange = 0f..1000f,
            onValueChange = {
                val group = updateSettings.groupSettings.copy(angularHullThreshold = it)
                onIntent(Intent.SetGraphSettings(updateSettings.copy(groupSettings = group)))
            }
        )
        SettingsFloatSlider(
            title = "angular hull sectors",
            value = updateSettings.groupSettings.angularHullSectors.toFloat(),
            valueRange = 4f..128f,
            onValueChange = {
                val group = updateSettings.groupSettings.copy(angularHullSectors = it.toInt())
                onIntent(Intent.SetGraphSettings(updateSettings.copy(groupSettings = group)))
            }
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            CJText(text = "hull label scale zoom:", modifier = Modifier.weight(1f))
            CJIOSwitch(
                checked = updateSettings.groupSettings.hullLabelScaleWithZoom,
                onCheckedChange = {
                    val group = updateSettings.groupSettings.copy(hullLabelScaleWithZoom = !updateSettings.groupSettings.hullLabelScaleWithZoom)
                    onIntent(Intent.SetGraphSettings(updateSettings.copy(groupSettings = group)))
                }
            )
        }
    }
}