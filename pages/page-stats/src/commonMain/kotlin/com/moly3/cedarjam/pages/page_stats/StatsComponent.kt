package com.moly3.cedarjam.pages.page_stats

import androidx.compose.runtime.Immutable
import com.moly3.cedarjam.core.domain.model.CollectionId
import kotlinx.coroutines.flow.StateFlow

@Immutable
interface StatsComponent {
    val state: StateFlow<StatsState>

    /** Navigate to a collection page (used by the active-cards dialog). */
    fun openCollection(id: CollectionId)
}
