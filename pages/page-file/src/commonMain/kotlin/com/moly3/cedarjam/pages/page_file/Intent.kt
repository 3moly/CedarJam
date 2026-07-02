package com.moly3.cedarjam.pages.page_file

import com.moly3.cedarjam.core.domain.model.AnnotationDTO
import com.moly3.cedarjam.core.domain.model.FileTreeNode
import com.moly3.cedarjam.core.domain.model.FileType
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.domain.model.TagLinkDTO
import com.moly3.cedarjam.core.domain.model.request.CreateAnnotationRequest
import com.moly3.cedarjam.core.domain.service.BacklinkRef
import com.moly3.cedarjam.core.domain.service.ReviewRating
import com.moly3.cedarjam.core.domain.service.UnlinkedMention

sealed interface Intent {
    data class PageBack(val file: FileType.PDF) : Intent
    data class PageNext(val file: FileType.PDF) : Intent
    data class ToPage(val file: FileType.PDF, val page: Int) : Intent

    data class ChangeTextNode(val fileNode: FileType.Text, val newText: String) : Intent

    data class OpenWikiLink(val target: String) : Intent

    data class OpenBacklink(val ref: BacklinkRef) : Intent

    /** Z1: wrap the first plain mention in the source note with `[[ ]]`. */
    data class LinkMention(val mention: UnlinkedMention) : Intent

    /** B3: grade the open note for spaced review (creates its review state on first grade). */
    data class GradeNote(val rating: ReviewRating) : Intent

    /** B1: make a vocabulary card from selected editor text (word + its sentence). */
    data class MakeCardFromSelection(val word: String, val sentence: String) : Intent

    data class SetLinkTag(val value: TagDTO) : Intent
    data class RemoveLinkTag(val value: TagLinkDTO) : Intent
    data object SelectAndAddTag : Intent
    data class AddAnnotation(val density: Float, val value: CreateAnnotationRequest) : Intent
    data class DeleteAnnotation(val value: AnnotationDTO) : Intent
    data class CompressImage(val value: FileTreeNode.File) : Intent
    data object OpenWorkspaceSettings : Intent
}