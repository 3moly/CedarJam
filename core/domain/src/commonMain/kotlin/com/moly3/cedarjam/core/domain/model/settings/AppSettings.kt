package com.moly3.cedarjam.core.domain.model.settings

import androidx.compose.runtime.Stable
import com.moly3.cedarjam.core.domain.model.AppThemeData
import kotlinx.serialization.Serializable

@Serializable
@Stable
data class AppSettings(
    val theme: AppThemeData,
    val account: AccountSettings = AccountSettings()
) {
    companion object {
        val defaultSettings = AppSettings(
            theme = AppThemeData.Companion.Default,
            account = AccountSettings()
        )
    }
}

/**
 * Sync identity. [username] scopes a user's data on the server (the server keeps a shared, build-time
 * token but isolates files per username). Blank → falls back to a default username. The server URL and
 * token are fixed at build time (see [com.moly3.cedarjam.core.domain.SyncServerConfig]).
 */
@Serializable
@Stable
data class AccountSettings(
    val username: String = ""
)
