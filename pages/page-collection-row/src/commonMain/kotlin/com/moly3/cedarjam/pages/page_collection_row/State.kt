package com.moly3.cedarjam.pages.page_collection_row

import com.moly3.cedarjam.core.domain.model.CollectionDTO
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO

import com.moly3.cedarjam.core.domain.model.WorkspacePresentation

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import com.moly3.cedarjam.core.domain.model.TagDTO

data class State(
    val workspace: WorkspacePresentation? = null,
    val collection: CollectionDTO? = null,
    val collectionRow: CollectionRowDTO? = null,
    val rowTags: ImmutableList<TagDTO> = persistentListOf()
)