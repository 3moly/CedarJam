package com.moly3.cedarjam.core.domain.model

import androidx.compose.runtime.Stable
import kotlinx.serialization.Serializable

/** Spaced-repetition state of a single note (B3). Null SRS fields = new / never reviewed. */
@Serializable
@Stable
data class NoteReviewDTO(
    val relativePath: String,
    val nextReviewTime: Long? = null,
    val intervalDays: Double? = null,
    val easeFactor: Double? = null,
    val reviewCount: Long? = null,
    val lapses: Long? = null,
    val lastReviewedTime: Long? = null,
)
