package com.moly3.cedarjam.core.ui.model

import androidx.compose.runtime.Stable
import com.moly3.cedarjam.core.domain.model.CollectionId
import com.moly3.cedarjam.core.domain.model.RowId
import com.moly3.cedarjam.core.domain.model.TagId
import com.moly3.cedarjam.core.domain.model.FileTreeNode

@Stable
data class PageNameData(
    val name: CJText,
    val pageType: PageType,
    val modifiedTime: Long?
) {
    fun isEditEnabled(): Boolean {
        return when (pageType) {
            is PageType.Collection,
            is PageType.CollectionRow,
            is PageType.FileNode,
            is PageType.Tag -> true

            PageType.Graph,
            PageType.Home,
            PageType.Stats,
            PageType.Annotations,
            PageType.Training,
            PageType.Tags -> false
        }
    }

    @Stable
    sealed class PageType {
        data class Collection(val id: CollectionId) : PageType()
        data class CollectionRow(val id: RowId) : PageType()
        data class Tag(val id: TagId) : PageType()
        data class FileNode(
            val timestamp: Long,
            val fileTreeNode: FileTreeNode
        ) : PageType()

        data object Graph : PageType()
        data object Stats : PageType()
        data object Annotations : PageType()
        data object Training : PageType()
        data object Tags : PageType()
        data object Home : PageType()
    }
}