package com.moly3.cedarjam.core.domain.model

import androidx.compose.runtime.Stable
import kotlinx.serialization.Serializable

@Serializable
@Stable
data class CollectionDTO(
    val id: CollectionId,
    val name: String,
    val viewType: CollectionViewType,
    val createdTime: Long,
    val modifiedTime: Long,
    // Content/study language code (L6), e.g. "ja"; null = unset. Defaulted for back-compat.
    val language: String? = null,
    // Whether this collection participates in flashcard/SRS learning. When false, the Study
    // button is hidden and per-row SRS stats are not shown. Defaulted for back-compat.
    val srsEnabled: Boolean = false
)