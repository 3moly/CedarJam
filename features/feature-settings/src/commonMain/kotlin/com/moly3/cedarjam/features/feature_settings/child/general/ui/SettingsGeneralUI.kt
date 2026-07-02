package com.moly3.cedarjam.features.feature_settings.child.general.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.moly3.cedarjam.features.feature_settings.child.general.ISettingsGeneralComponent
import com.moly3.cedarjam.features.feature_settings.child.general.ui.internal.SettingsGeneralUIContent

@Composable
fun SettingsGeneralUI(component: ISettingsGeneralComponent) {
    val settings by component.settingsState.collectAsState()
    val appSettings by component.appSettingsState.collectAsState()
    SettingsGeneralUIContent(
        settings = settings,
        username = appSettings.account.username,
        onIntent = component::onIntent
    )
}