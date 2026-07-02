package com.moly3.cedarjam.pages.page_annotations

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.moly3.cedarjam.core.domain.model.AnnotationId
import com.moly3.cedarjam.core.domain.model.RowId
import com.moly3.cedarjam.core.domain.model.TagAnnotationId
import com.moly3.cedarjam.core.domain.model.TagId
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/**
 * How the annotation grid is ordered. The label is resolved at composition
 * (see `AnnotationSort.label()` in the UI layer) so it stays localizable.
 */
enum class AnnotationSort {
    DateNewest,
    DateOldest,
    Book,
    Page,
}

/**
 * A tag attached to an annotation. `linkId` is the `TagAnnotation` row that binds
 * the tag to the annotation — it's what we delete to detach the tag, while `color`
 * lets the card paint the chip in the tag's own colour.
 */
@Immutable
data class AnnotationTag(
    val linkId: TagAnnotationId,
    val tagId: TagId,
    val name: String,
    val color: Color,
)

/**
 * One highlight pulled from a book (PDF). `bookRelativePath`/`page` locate the
 * source so the card can render a cropped preview and navigate back to it, while
 * `rowName`/`tags` surface the links this annotation participates in.
 */
@Immutable
data class AnnotationItem(
    val id: AnnotationId,
    val bookRelativePath: String,
    val bookName: String,
    /** 1-based PDF page. */
    val page: Int,
    val description: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val modifiedTime: Long,
    val rowId: RowId?,
    /** Linked collection-row title, if this annotation was captured onto a card. */
    val rowName: String?,
    /** Tags attached to this annotation. */
    val tags: ImmutableList<AnnotationTag>,
)

/** A book that has at least one annotation — drives the "filter by book" row. */
@Immutable
data class BookFilter(
    val relativePath: String,
    val name: String,
    val count: Int,
)

@Immutable
data class AnnotationsState(
    /** Already filtered + sorted, ready to render in the grid. */
    val items: ImmutableList<AnnotationItem> = persistentListOf(),
    val books: ImmutableList<BookFilter> = persistentListOf(),
    /** `null` == all books. */
    val selectedBook: String? = null,
    val sort: AnnotationSort = AnnotationSort.DateNewest,
    /** Total across all books, ignoring the active filter. */
    val totalCount: Int = 0,
)
