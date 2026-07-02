package com.moly3.cedarjam.core.domain.model.request

import com.moly3.cedarjam.core.domain.model.RowId

/** Persists a card's spaced-repetition state after it has been graded (E2.x). */
data class UpdateReviewStateRequest(
    val id: RowId,
    val nextReviewTime: Long,
    val intervalDays: Double,
    val easeFactor: Double,
    val reviewCount: Long,
    val lapses: Long,
    val lastReviewedTime: Long,
)
