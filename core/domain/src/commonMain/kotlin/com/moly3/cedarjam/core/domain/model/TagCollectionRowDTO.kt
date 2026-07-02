package com.moly3.cedarjam.core.domain.model

import androidx.compose.runtime.Stable
import kotlinx.serialization.Serializable

@Serializable
@Stable
data class TagCollectionRowDTO(
    val id: TagRowId,
    val tagId: TagId,
    val rowId: RowId
)