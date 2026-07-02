package com.moly3.cedarjam.pages.page_collection_row

import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.request.EditRowFields
import com.moly3.cedarjam.core.ui.func.DroppedFile
import com.moly3.cedarjam.core.ui.model.FileTreeItemPresentation

sealed interface Intent {
    data object ImportPdf : Intent

    /** Files dropped onto the row from the OS desktop (copied into the workspace + attached). */
    data class ImportDroppedFiles(val files: List<DroppedFile>) : Intent
    data class SetWebLink(val value: String) : Intent
    data class Update(val collRow: CollectionRowDTO) : Intent

    data class OpenNodeData(val data: Any) : Intent
    data object OpenCollection : Intent
    data class Rename(val request: EditRowFields) : Intent
    data class OpenWikiLink(val target: String) : Intent
    data object ImportImage : Intent
    data object OpenWorkspaceSettings : Intent
    data class SetDocumentToRow(val fileTreeNode: FileTreeItemPresentation) : Intent
}