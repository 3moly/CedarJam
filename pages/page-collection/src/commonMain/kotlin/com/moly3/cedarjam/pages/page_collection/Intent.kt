package com.moly3.cedarjam.pages.page_collection

import androidx.compose.ui.unit.Dp
import com.moly3.cedarjam.core.domain.model.CollectionId
import com.moly3.cedarjam.core.domain.model.RowId
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.CollectionViewType
import com.moly3.cedarjam.core.domain.model.DictionaryEntry
import com.moly3.cedarjam.core.domain.model.request.EditRowFields
import com.moly3.cedarjam.core.domain.model.settings.SavedCollectionView
import com.moly3.cedarjam.core.domain.service.ReviewRating
import com.moly3.cedarjam.core.ui.model.FileTreeItemPresentation
import com.moly3.cedarjam.pages.page_collection.ui.internal.CompletionFilter
import com.moly3.cedarjam.pages.page_collection.ui.internal.WordField

sealed interface Intent {
    data class RenameCollection(val newName: String) : Intent
    data class ChangeViewType(val viewType: CollectionViewType) : Intent
    data class SetCollectionLanguage(val language: String?) : Intent
    data class SetSrsEnabled(val enabled: Boolean) : Intent
    data class CreateCollectionRow(val name: String) : Intent
    data object AddCollectionRow : Intent
    data object ImportToAnki : Intent
    data object ImportFromAnki : Intent

    // Dictionary lookup (L8).
    data class ToggleDictionary(val open: Boolean) : Intent
    data class LookupWord(val word: String) : Intent
    data class AddDictionaryEntry(val entry: DictionaryEntry) : Intent
    data object PreviousPage : Intent
    data object NextPage : Intent
    data class OpenCollectionRow(val collectionId: CollectionId, val rowId: RowId) : Intent
    data class RenameCollectionRow(val oldData: CollectionRowDTO, val request: EditRowFields) :
        Intent

    data class AddCollectionRowTag(val oldData: CollectionRowDTO) : Intent
    data class DeleteCollectionRow(val id: RowId) : Intent
    data class OpenWebLink(val value: String) : Intent
    data class OpenDocument(val value: String) : Intent
    data class SetDocumentToRow(
        val row: CollectionRowDTO,
        val fileTreeNode: FileTreeItemPresentation
    ) : Intent

    data class ResizeColumn(val field: WordField, val newWidth: Dp) : Intent
    data class ReorderColumn(val fromIndex: Int, val toIndex: Int): Intent
    data class AddTag(val row: CollectionRowDTO): Intent
    data class SortByColumn(val field: WordField) : Intent

    data object OpenWorkspaceSettings : Intent
    data object OpenOptions : Intent
    data class UpdateSearchQuery(val query: String) : Intent
    data class SetCompletionFilter(val filter: CompletionFilter) : Intent
    data object FilterByTag : Intent
    data object ClearTagFilter : Intent
    data class SetStackedFilters(val filters: List<com.moly3.cedarjam.core.domain.model.settings.StackedFilter>) : Intent
    data class SetStackedSorts(val sorts: List<com.moly3.cedarjam.core.domain.model.settings.StackedSort>) : Intent

    // Saved named views (E4.3)
    data class SaveCurrentView(val name: String) : Intent
    data class ApplyView(val view: SavedCollectionView) : Intent
    data class DeleteView(val view: SavedCollectionView) : Intent

    // Study session (E2.3)
    data object StartReview : Intent
    data class GradeReview(val row: CollectionRowDTO, val rating: ReviewRating) : Intent
    data object EndReview : Intent

    // Paste/CSV import (E3.2)
    data class ToggleImport(val show: Boolean) : Intent
    data class ImportRows(val text: String) : Intent
}