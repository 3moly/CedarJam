package com.moly3.cedarjam.pages.page_training

import com.arkivanov.decompose.ComponentContext
import com.moly3.cedarjam.core.domain.service.WorkspaceSession
import dev.zacsweers.metro.AssistedFactory

@AssistedFactory
interface TrainingComponentFactory {
    fun invoke(
        componentContext: ComponentContext,
        workspaceSession: WorkspaceSession,
    ): TrainingComponentImpl
}
