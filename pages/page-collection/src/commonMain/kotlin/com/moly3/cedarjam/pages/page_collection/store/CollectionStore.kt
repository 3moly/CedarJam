package com.moly3.cedarjam.pages.page_collection.store

import com.arkivanov.mvikotlin.core.store.Store
import com.moly3.cedarjam.pages.page_collection.Intent
import com.moly3.cedarjam.pages.page_collection.Label
import com.moly3.cedarjam.pages.page_collection.State
import com.moly3.cedarjam.core.domain.model.CollectionDTO
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.DictionaryEntry
import com.moly3.cedarjam.core.ui.model.PageNameData
import com.moly3.cedarjam.core.domain.model.TagCollectionRowDTO
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.domain.model.WorkspacePresentation
import com.moly3.cedarjam.core.domain.model.settings.SavedCollectionView
import com.moly3.cedarjam.pages.page_collection.ui.internal.ColumnSpec
import com.moly3.cedarjam.pages.page_collection.ui.internal.CompletionFilter
import com.moly3.cedarjam.pages.page_collection.ui.internal.WordField
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.StateFlow

internal interface CollectionStore : Store<Intent, State, Label> {
    val nameStateFlow: StateFlow<PageNameData?>

    sealed interface Msg {
        data class SetWorkspace(val value: WorkspacePresentation?) : Msg
        data class SetCollection(val value: CollectionDTO?) : Msg
        data class SetTagCollectionRows(val value: List<TagCollectionRowDTO>) : Msg
        data class SetRows(val value: List<CollectionRowDTO>) : Msg
        data class SetTotalRowCount(val value: Int) : Msg
        data class SetTags(val value: ImmutableList<TagDTO>) : Msg
        data class SetCurrentPage(val value: Long) : Msg
        data class SetMaxPage(val value: Long) : Msg
        data class SetWordColumns(val value: ImmutableList<ColumnSpec>) : Msg
        data class SetSearchQuery(val value: String) : Msg
        data class SetSortState(val column: WordField, val ascending: Boolean) : Msg
        data class SetReviewing(val value: Boolean) : Msg
        data class SetDueCount(val value: Int) : Msg
        data class SetDictionaryOpen(val value: Boolean) : Msg
        data class SetDictionaryLoading(val value: Boolean) : Msg
        data class SetDictionaryResult(val value: DictionaryEntry?) : Msg
        data class SetDueRows(val value: List<CollectionRowDTO>) : Msg
        data class SetImporting(val value: Boolean) : Msg
        data class SetCompletionFilter(val value: CompletionFilter) : Msg
        data class SetTagFilter(val value: TagDTO?) : Msg
        data class SetSavedViews(val value: ImmutableList<SavedCollectionView>) : Msg
        data class SetStackedFilters(val value: ImmutableList<com.moly3.cedarjam.core.domain.model.settings.StackedFilter>) : Msg
        data class SetStackedSorts(val value: ImmutableList<com.moly3.cedarjam.core.domain.model.settings.StackedSort>) : Msg
    }
}
