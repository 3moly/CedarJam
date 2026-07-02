package com.moly3.cedarjam.features.feature_graph

import androidx.compose.ui.geometry.Offset
import com.moly3.cedarjam.core.domain.model.AnnotationId
import com.moly3.cedarjam.core.domain.model.TimeMachine
import com.moly3.cedarjam.core.domain.model.node.ObsidianGraphData
import com.moly3.cedarjam.features.feature_graph.model.GraphPage

sealed interface Intent {
    data class SetCurrentTabPage(val page: GraphPage) : Intent
    data class SetCoordinates(val value: Map<String, Offset>) : Intent
    data object AddTag : Intent
    data class OpenPdfPage(val page: Int) : Intent
    data class RemoveAnnotation(val id: AnnotationId) : Intent
    data class SetVelocities(val value: Map<String, Offset>) : Intent
    data class SetZoom(val value: Float) : Intent
    data object Close : Intent
    data object OpenWorkspaceSettings : Intent
    data class SetIsShowContent(val value: Boolean) : Intent
    data class SetIsShowNestedConnections(val value: Boolean) : Intent
    data class OpenNode(val value: ObsidianGraphData) : Intent
    data class OpenTimeMachine(val value: TimeMachine) : Intent
    data class AnnotationsScrollState(val value: Int) : Intent
    data class OpenBacklink(val backlink: com.moly3.cedarjam.core.domain.service.BacklinkRef) : Intent
    data class OpenWikiLink(val target: String) : Intent
    data class LinkMention(val mention: com.moly3.cedarjam.core.domain.service.UnlinkedMention) : Intent
    data class GradeNote(val rating: com.moly3.cedarjam.core.domain.service.ReviewRating) : Intent
    data class RemoveTagLink(val value: com.moly3.cedarjam.core.domain.model.TagLinkDTO) : Intent
}