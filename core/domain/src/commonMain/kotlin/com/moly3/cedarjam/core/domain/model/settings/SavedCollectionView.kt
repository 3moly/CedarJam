package com.moly3.cedarjam.core.domain.model.settings

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
data class StackedFilter(
    val field: FilterField,
    val operator: FilterOperator,
    val value: String = ""
)

enum class FilterField {
    Name, Translation, Pronunciation, ExampleSentence, FilePath, WebLink, Completed, Points, Tag
}

enum class FilterOperator {
    Contains, NotContains, IsEmpty, IsNotEmpty, Equals, GreaterThanOrEqual, LessThanOrEqual, HasTag, DoesNotHaveTag
}

@Serializable
data class StackedSort(
    val field: SortField,
    val ascending: Boolean = true
)

enum class SortField {
    Name, Translation, Points, ModifiedTime, CreatedTime, Progress
}

/**
 * A named, saved collection filter ("smart view"): the search query plus the
 * completion and tag filters. Persisted in [WorkspaceSettings.savedViews] so it
 * survives restarts and is sharable across the workspace.
 *
 * Filter values are stored as the raw SQL-facing primitives the collection store
 * already uses ([completed]: 1 = done, 0 = to-do, null = all; [tagId]: the tag's
 * id value or null) so the settings model stays decoupled from the page-collection
 * UI enums.
 */
@Serializable
@Immutable
data class SavedCollectionView(
    val name: String,
    val query: String = "",
    val completed: Long? = null,
    val tagId: Long? = null,
    val stackedFilters: List<StackedFilter> = emptyList(),
    val stackedSorts: List<StackedSort> = emptyList(),
)
