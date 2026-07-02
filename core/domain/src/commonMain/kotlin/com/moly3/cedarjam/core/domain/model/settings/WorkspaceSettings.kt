package com.moly3.cedarjam.core.domain.model.settings

import androidx.compose.runtime.Stable
import com.moly3.cedarjam.core.domain.model.AppThemeData
import kotlinx.serialization.Serializable

@Serializable
@Stable
data class WorkspaceSettings(
    val theme: AppThemeData,
    val density: Float,
    val fontScale: Float,
    val language: String?,
    // Defaulted so existing settings.json files (without this key) decode cleanly.
    val wikiLinkMode: WikiLinkMode = WikiLinkMode.RelativePath,
    // Named saved collection filters (E4.3). Defaulted for old settings.json.
    val savedViews: List<SavedCollectionView> = emptyList()
) {
    companion object {
        val defaultSettings = WorkspaceSettings(
            theme = AppThemeData.Default,
            language = "en",
            density = 1f,
            fontScale = 1f,
            wikiLinkMode = WikiLinkMode.RelativePath,
            savedViews = emptyList()
        )
    }
}