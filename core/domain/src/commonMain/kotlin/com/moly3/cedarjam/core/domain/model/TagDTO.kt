package com.moly3.cedarjam.core.domain.model

import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.Color

@Stable
data class TagDTO(
    val id: TagId,
    val name: String,
    val color: Color,
    val createdTime: Long,
    val modifiedTime: Long
)