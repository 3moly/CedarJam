package com.moly3.cedarjam.core.domain.model

import androidx.compose.runtime.Stable

/** Aggregate progress numbers for the whole workspace (E3.3 dashboard). */
@Stable
data class WorkspaceStats(
    val totalCollections: Int = 0,
    val totalRows: Long = 0,
    val completedRows: Long = 0,
    val dueForReview: Long = 0,
    val completedThisWeek: Long = 0,
    val totalPoints: Long = 0,
) {
    val completionPercent: Int
        get() = if (totalRows <= 0) 0 else ((completedRows * 100) / totalRows).toInt()
}
