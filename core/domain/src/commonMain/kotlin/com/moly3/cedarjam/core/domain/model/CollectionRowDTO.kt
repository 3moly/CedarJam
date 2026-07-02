package com.moly3.cedarjam.core.domain.model

import androidx.compose.runtime.Stable
import kotlinx.serialization.Serializable

@Serializable
@Stable
data class CollectionRowDTO(
    val id: RowId,
    val name: String,
    val collectionId: CollectionId,

    val fileRelativePath: String? = null,
    val imgRelativePath: String? = null,
    val webLink: String? = null,
    val currentProgress: Double? = null,
    val progressMax: Double? = null,
    val isCompleted: Boolean = false,

    val translation: String? = null,
    val pronunciation: String? = null,
    val exampleSentence: String? = null,

    // Grammatical metadata (L4). Null = unset. Defaulted for back-compat.
    val partOfSpeech: String? = null,
    val gender: String? = null,

    val createdTime: Long,
    val modifiedTime: Long,

    val points: Long,

    // Spaced repetition (SRS). Null = new / never reviewed.
    val nextReviewTime: Long? = null,
    val intervalDays: Double? = null,
    val easeFactor: Double? = null,
    val reviewCount: Long? = null,
    val lapses: Long? = null,
    val lastReviewedTime: Long? = null
)