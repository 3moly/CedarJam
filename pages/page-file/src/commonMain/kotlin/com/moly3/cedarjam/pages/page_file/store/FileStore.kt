package com.moly3.cedarjam.pages.page_file.store

import com.arkivanov.mvikotlin.core.store.Store
import com.moly3.cedarjam.core.domain.model.AnnotationDTO
import com.moly3.cedarjam.pages.page_file.Intent
import com.moly3.cedarjam.pages.page_file.State
import com.moly3.cedarjam.core.domain.model.FileType
import com.moly3.cedarjam.core.ui.model.PageNameData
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
import kotlinx.coroutines.flow.Flow

internal interface FileStore : Store<Intent, State, Unit> {
    val nameStateFlow: Flow<PageNameData?>

    sealed interface Msg {
        data class SetAnnotations(val value: ImmutableList<AnnotationDTO>) : Msg
        data class SetConnectionsCount(val value: Int) : Msg
        data class SetFileRelativePath(val value: String) : Msg
        data class SetFile(val value: FileType) : Msg
        data class SetTags(val value: ImmutableList<TagDTO>) : Msg
        data class SetTagLinks(val value: ImmutableList<TagLinkDTO>) : Msg
        data class SetBacklinks(val value: ImmutableList<BacklinkRef>) : Msg
        data class SetOutgoingLinks(val value: ImmutableList<OutgoingLink>) : Msg
        data class SetUnlinkedMentions(val value: ImmutableList<UnlinkedMention>) : Msg
        data class SetNoteReview(val value: NoteReviewDTO?) : Msg
        data class SetHeadings(val value: ImmutableList<NoteHeading>) : Msg
        data class SetEmbeds(val value: Map<String, String>) : Msg
        data class SetQueries(val value: Map<String, List<String>>) : Msg
        data class SetCoverage(val value: CoverageResult?) : Msg
        data class SetWikiSuggestions(val value: List<WikiLinkSuggestion>) : Msg
    }
}
