package com.moly3.cedarjam.pages.page_stats

import com.arkivanov.decompose.ComponentContext
import com.moly3.cedarjam.core.domain.service.WorkspaceSession
import dev.zacsweers.metro.AssistedFactory

@AssistedFactory
interface StatsComponentFactory {
    fun invoke(
        componentContext: ComponentContext,
        workspaceSession: WorkspaceSession,
    ): StatsComponentImpl
}
