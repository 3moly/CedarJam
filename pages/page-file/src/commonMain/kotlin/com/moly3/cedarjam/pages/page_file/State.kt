package com.moly3.cedarjam.pages.page_file

import com.moly3.cedarjam.core.domain.model.AnnotationDTO
import com.moly3.cedarjam.core.domain.model.FileType
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.domain.model.TagLinkDTO
import com.moly3.cedarjam.core.domain.model.NoteReviewDTO
import com.moly3.cedarjam.core.domain.service.BacklinkRef
import com.moly3.cedarjam.core.domain.service.CoverageResult
import com.moly3.cedarjam.core.domain.service.NoteHeading
import com.moly3.cedarjam.core.domain.service.OutgoingLink
import com.moly3.cedarjam.core.domain.service.UnlinkedMention
import com.moly3.cedarjam.core.ui.uikit.markdown_editor.v2.WikiLinkSuggestion
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.Serializable

data class State(
    val connectionsCount: Int = 0,
    val relativePath: String = "",
    val fileType: FileType? = null,
    val tags: ImmutableList<TagDTO> = persistentListOf(),
    val tagLinks: ImmutableList<TagLinkDTO> = persistentListOf(),
    val annotations: ImmutableList<AnnotationDTO> = persistentListOf(),
    val backlinks: ImmutableList<BacklinkRef> = persistentListOf(),
    val outgoingLinks: ImmutableList<OutgoingLink> = persistentListOf(),
    val unlinkedMentions: ImmutableList<UnlinkedMention> = persistentListOf(),
    val noteReview: NoteReviewDTO? = null,
    val headings: ImmutableList<NoteHeading> = persistentListOf(),
    val embeds: Map<String, String> = emptyMap(),
    val queryResults: Map<String, List<String>> = emptyMap(),
    val coverage: CoverageResult? = null,
    val wikiLinkSuggestions: List<WikiLinkSuggestion> = emptyList()
) {
    @Serializable
    data class SaveableState(
        val fileType: FileType? = null
    )

    companion object {
        fun SaveableState.fromSaveable(): State {
            return State(
                fileType = fileType
            )
        }

        fun State.toSaveable(): SaveableState {
            return SaveableState(
                fileType = fileType
            )
        }
    }
}