package com.moly3.cedarjam.pages.page_annotations

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.StateFlow

@Immutable
interface AnnotationsComponent {
    val state: StateFlow<AnnotationsState>

    /** Pass `null` to clear the book filter. */
    fun onSelectBook(relativePath: String?)
    fun onSetSort(sort: AnnotationSort)

    /** Open the source book at the annotation's page. */
    fun onOpenAnnotation(item: AnnotationItem)

    /** Pick a tag (via the global tag dialog) and attach it to the annotation. */
    fun onAddTag(item: AnnotationItem)

    /** Detach a tag from its annotation. */
    fun onRemoveTag(tag: AnnotationTag)
}
