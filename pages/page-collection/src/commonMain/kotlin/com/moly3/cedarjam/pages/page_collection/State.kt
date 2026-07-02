package com.moly3.cedarjam.pages.page_collection

import com.moly3.cedarjam.core.domain.model.CollectionDTO
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.DictionaryEntry
import com.moly3.cedarjam.core.domain.model.TagCollectionRowDTO
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.domain.model.WorkspacePresentation
import com.moly3.cedarjam.core.domain.model.settings.SavedCollectionView
import com.moly3.cedarjam.core.domain.model.settings.StackedFilter
import com.moly3.cedarjam.core.domain.model.settings.StackedSort
import com.moly3.cedarjam.pages.page_collection.ui.internal.ColumnSpec
import com.moly3.cedarjam.pages.page_collection.ui.internal.CompletionFilter
import com.moly3.cedarjam.pages.page_collection.ui.internal.DefaultWordColumns
import com.moly3.cedarjam.pages.page_collection.ui.internal.WordField
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.Serializable

data class State(
    val wordColumns: ImmutableList<ColumnSpec> = DefaultWordColumns,
    val workspace: WorkspacePresentation? = null,
    val collection: CollectionDTO? = null,
    val rows: ImmutableList<CollectionRowDTO> = persistentListOf(),
    // Total number of rows in the collection, irrespective of search/filter/pagination.
    val totalRowCount: Int = 0,
    val tagCollectionRows: ImmutableList<TagCollectionRowDTO> = persistentListOf(),
    val currentPage: Long = 0L,
    val maxPage: Long = 0L,
    val tags: ImmutableList<TagDTO> = persistentListOf(),
    val searchQuery: String = "",
    val sortColumn: WordField? = null,
    val sortAscending: Boolean = true,
    val completionFilter: CompletionFilter = CompletionFilter.All,
    val tagFilter: TagDTO? = null,
    val stackedFilters: ImmutableList<StackedFilter> = persistentListOf(),
    val stackedSorts: ImmutableList<StackedSort> = persistentListOf(),

    // Saved named filter views (E4.3), sourced from WorkspaceSettings.
    val savedViews: ImmutableList<SavedCollectionView> = persistentListOf(),

    // Study session (E2.3) — runtime only, not persisted.
    val isReviewing: Boolean = false,
    val dueRows: ImmutableList<CollectionRowDTO> = persistentListOf(),
    val dueCount: Int = 0,

    // Paste/CSV import (E3.2) — runtime only.
    val isImporting: Boolean = false,

    // Dictionary lookup (L8) — runtime only.
    val isDictionaryOpen: Boolean = false,
    val isDictionaryLoading: Boolean = false,
    val dictionaryResult: DictionaryEntry? = null,
) {
    @Serializable
    data class SaveableState(
        val searchQuery: String = "",
        val sortColumn: WordField? = null,
        val sortAscending: Boolean = true,
        val currentPage: Long = 0L
    )

    companion object {
        fun SaveableState.fromSaveable(): State {
            return State(
                searchQuery = searchQuery,
                sortColumn = sortColumn,
                sortAscending = sortAscending,
                currentPage = currentPage
            )
        }

        fun State.toSaveable(): SaveableState {
            return SaveableState(
                searchQuery = searchQuery,
                sortColumn = sortColumn,
                sortAscending = sortAscending,
                currentPage = currentPage
            )
        }
    }
}

