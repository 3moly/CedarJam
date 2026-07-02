package com.moly3.cedarjam.features.feature_graph.ui.internal

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.domain.model.NoteReviewDTO
import com.moly3.cedarjam.core.domain.service.BacklinkRef
import com.moly3.cedarjam.core.domain.service.CoverageResult
import com.moly3.cedarjam.core.domain.service.NoteHeading
import com.moly3.cedarjam.core.domain.service.OutgoingLink
import com.moly3.cedarjam.core.domain.service.OutgoingLinkType
import com.moly3.cedarjam.core.domain.service.ReviewRating
import com.moly3.cedarjam.core.domain.service.UnlinkedMention
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.uikit.CJAnnotationCard
import com.moly3.cedarjam.core.ui.uikit.CJButton
import com.moly3.cedarjam.core.ui.uikit.CJConnectionItem
import com.moly3.cedarjam.core.ui.uikit.CJConnectionKind
import com.moly3.cedarjam.core.ui.uikit.CJTagChip
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.core.ui.uikit.NeumorphicShape
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import com.moly3.cedarjam.core.ui.func.navigationBarsPaddingCJ
import kotlinx.collections.immutable.ImmutableList
import vector.Bulb
import vector.ChevronDownDuo
import vector.Dataflow03
import vector.NetworkNode
import vector.SearchMagnifyingGlass
import vector.Tag
import vector.CloseSM
import vector.Add
import vector.collection.File05
import vector.collection.Note

enum class MetaDockTab {
    Outline,
    Backlinks,
    Outgoing,
    Unlinked,
    Review,
    Graph
}

/**
 * A beautiful, unified notes connections dock (Z7 / E1.4 / Z1).
 * Features a collapsible structure and tabs for Outline, Backlinks, Outgoing links,
 * Unlinked mentions, and spaced review scheduler / statistics.
 */
@Composable
fun NoteMetaConnectionsDock(
    headings: ImmutableList<NoteHeading>,
    backlinks: ImmutableList<BacklinkRef>,
    outgoingLinks: ImmutableList<OutgoingLink>,
    unlinkedMentions: ImmutableList<UnlinkedMention>,
    coverage: CoverageResult?,
    review: NoteReviewDTO?,
    onGrade: (ReviewRating) -> Unit,
    onOpenBacklink: (BacklinkRef) -> Unit,
    onOpenWikiLink: (String) -> Unit,
    onLinkMention: (UnlinkedMention) -> Unit,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
    hideCollapseChevron: Boolean = false,
    tags: ImmutableList<com.moly3.cedarjam.core.domain.model.TagDTO>? = null,
    tagLinks: ImmutableList<com.moly3.cedarjam.core.domain.model.TagLinkDTO>? = null,
    onAddTag: (() -> Unit)? = null,
    onRemoveTag: ((com.moly3.cedarjam.core.domain.model.TagLinkDTO) -> Unit)? = null,
    graphContent: @Composable () -> Unit = {}
) {
    val theme = LocalAppTheme.current

    // Dynamically filter tabs depending on active data
    val visibleTabs = remember(headings, review, backlinks, outgoingLinks, unlinkedMentions) {
        MetaDockTab.entries.filter { tab ->
            when (tab) {
                MetaDockTab.Outline -> headings.isNotEmpty()
                MetaDockTab.Review -> review != null
                MetaDockTab.Backlinks -> true
                MetaDockTab.Outgoing -> outgoingLinks.isNotEmpty()
                MetaDockTab.Unlinked -> unlinkedMentions.isNotEmpty()
                MetaDockTab.Graph -> true
            }
        }
    }

    var activeTab by remember(visibleTabs) {
        mutableStateOf(visibleTabs.firstOrNull() ?: MetaDockTab.Backlinks)
    }
    var isExpanded by remember { mutableStateOf(initiallyExpanded) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .background(theme.colors.backgroundSecondary)
            .border(
                width = 1.dp,
                color = theme.colors.statusBarBorder,
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
            )
            .navigationBarsPaddingCJ()
    ) {
        // Tab header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                visibleTabs.forEach { tab ->
                    val count = when (tab) {
                        MetaDockTab.Outline -> headings.size
                        MetaDockTab.Backlinks -> backlinks.size
                        MetaDockTab.Outgoing -> outgoingLinks.size
                        MetaDockTab.Unlinked -> unlinkedMentions.size
                        MetaDockTab.Review -> 0
                        MetaDockTab.Graph -> 0
                    }
                    val icon = remember(tab) {
                        when (tab) {
                            MetaDockTab.Outline -> Note
                            MetaDockTab.Backlinks -> NetworkNode
                            MetaDockTab.Outgoing -> Dataflow03
                            MetaDockTab.Unlinked -> SearchMagnifyingGlass
                            MetaDockTab.Review -> Bulb
                            MetaDockTab.Graph -> NetworkNode
                        }
                    }
                    val label = when (tab) {
                        MetaDockTab.Outline -> "Outline"
                        MetaDockTab.Backlinks -> "Backlinks"
                        MetaDockTab.Outgoing -> "Outgoing"
                        MetaDockTab.Unlinked -> "Unlinked"
                        MetaDockTab.Review -> "Review"
                        MetaDockTab.Graph -> "Graph"
                    }

                    val isActive = activeTab == tab && isExpanded
                    val bgTabColor = if (isActive) theme.primaryColor.copy(alpha = 0.12f) else Color.Transparent
                    val contentTabColor = if (isActive) theme.primaryColor else theme.colors.icon

                    NeumorphicShape(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp),
                        buttonShape = RoundedCornerShape(8.dp),
                        isPressed = isActive,
                        content = { _ ->
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Image(
                                    painter = rememberVectorPainter(icon),
                                    contentDescription = label,
                                    modifier = Modifier.size(14.dp),
                                    colorFilter = ColorFilter.tint(contentTabColor)
                                )
                                Spacer(Modifier.width(4.dp))
                                CJText(
                                    text = label,
                                    fontSize = 11.sp,
                                    color = contentTabColor,
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
                                )
                                if (count > 0) {
                                    Spacer(Modifier.width(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isActive) theme.primaryColor else theme.colors.icon.copy(alpha = 0.15f))
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    ) {
                                        CJText(
                                            text = count.toString(),
                                            fontSize = 9.sp,
                                            color = if (isActive) Color.White else theme.colors.primaryFont,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    ) {
                        if (activeTab == tab && isExpanded && !hideCollapseChevron) {
                            isExpanded = false
                        } else {
                            activeTab = tab
                            isExpanded = true
                        }
                    }
                }
            }

            // Expand/Collapse arrow
            if (!hideCollapseChevron) {
                val rotation by animateFloatAsState(if (isExpanded) 180f else 0f)
                Image(
                    painter = rememberVectorPainter(ChevronDownDuo),
                    contentDescription = "Toggle Panel",
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { isExpanded = !isExpanded }
                        .rotate(rotation)
                        .padding(4.dp),
                    colorFilter = ColorFilter.tint(theme.colors.icon)
                )
            }
        }

        // Expanded content area
        AnimatedVisibility(
            visible = isExpanded,
            modifier = if (initiallyExpanded) Modifier.weight(1f) else Modifier
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .let {
                        if (initiallyExpanded) {
                            it.fillMaxHeight()
                        } else {
                            it
                        }
                    }
            ) {
                // Sticky tags row (if provided)
                if (tags != null && tagLinks != null && onAddTag != null && onRemoveTag != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(theme.colors.backgroundSecondary)
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CJText(
                            text = "Tags:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.colors.secondaryFont
                        )
                        
                        tagLinks.forEach { tagLink ->
                            val tag = tags.firstOrNull { it.id == tagLink.tagId }
                            CJTagChip(
                                name = tag?.name ?: "Unknown",
                                color = tag?.color,
                                trailing = {
                                    Image(
                                        painter = rememberVectorPainter(CloseSM),
                                        contentDescription = "Remove tag",
                                        modifier = Modifier.size(10.dp).clickable { onRemoveTag(tagLink) },
                                        colorFilter = ColorFilter.tint(theme.colors.secondaryFont)
                                    )
                                },
                            )
                        }

                        // Add tag button
                        NeumorphicShape(
                            modifier = Modifier.size(26.dp),
                            buttonShape = RoundedCornerShape(12.dp),
                            content = { _ ->
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Image(
                                        painter = rememberVectorPainter(Add),
                                        contentDescription = "Add tag",
                                        modifier = Modifier.size(12.dp),
                                        colorFilter = ColorFilter.tint(theme.colors.icon)
                                    )
                                }
                            }
                        ) {
                            onAddTag()
                        }
                    }
                }

                // Scrollable tab content Column
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .let {
                            if (initiallyExpanded) {
                                it.weight(1f)
                            } else {
                                it.heightIn(max = 200.dp)
                            }
                        }
                        .background(theme.colors.backgroundPrimary)
                        .border(width = 1.dp, color = theme.colors.statusBarBorder)
                        .let {
                            if (activeTab == MetaDockTab.Graph) {
                                it
                            } else {
                                it.verticalScroll(rememberScrollState())
                            }
                        }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (activeTab) {
                        MetaDockTab.Outline -> OutlineContent(headings)
                        MetaDockTab.Backlinks -> BacklinksContent(backlinks, onOpenBacklink)
                        MetaDockTab.Outgoing -> OutgoingContent(outgoingLinks, onOpenWikiLink)
                        MetaDockTab.Unlinked -> UnlinkedContent(unlinkedMentions, onOpenWikiLink, onLinkMention)
                        MetaDockTab.Review -> ReviewContent(review, coverage, onGrade)
                        MetaDockTab.Graph -> graphContent()
                    }
                }
            }
        }
    }
}

@Composable
private fun OutlineContent(headings: List<NoteHeading>) {
    if (headings.isEmpty()) {
        EmptyState("No headings in this note.")
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        headings.forEach { heading ->
            CJConnectionItem(
                kind = CJConnectionKind.Heading,
                label = heading.text,
                indent = (heading.level - 1).coerceAtLeast(0),
            )
        }
    }
}

@Composable
private fun BacklinksContent(
    backlinks: List<BacklinkRef>,
    onOpenBacklink: (BacklinkRef) -> Unit
) {
    if (backlinks.isEmpty()) {
        EmptyState("No backlinks point here.")
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        backlinks.forEach { ref ->
            when (ref) {
                is BacklinkRef.Annotation -> CJAnnotationCard(
                    pdfRelativePath = ref.dataPath,
                    page = ref.page,
                    x = ref.x,
                    y = ref.y,
                    width = ref.width,
                    height = ref.height,
                    description = ref.description,
                    tags = ref.tags,
                    onClick = { onOpenBacklink(ref) },
                )

                is BacklinkRef.File -> CJConnectionItem(
                    kind = CJConnectionKind.Note,
                    label = ref.label,
                    sublabel = "Links here",
                    context = ref.context,
                    onClick = { onOpenBacklink(ref) },
                )

                is BacklinkRef.Row -> CJConnectionItem(
                    kind = CJConnectionKind.Row,
                    label = ref.label,
                    sublabel = "Vocabulary row",
                    onClick = { onOpenBacklink(ref) },
                )

                is BacklinkRef.Tag -> CJConnectionItem(
                    kind = CJConnectionKind.Tag,
                    label = ref.label,
                    onClick = { onOpenBacklink(ref) },
                )
            }
        }
    }
}

@Composable
private fun OutgoingContent(
    outgoingLinks: List<OutgoingLink>,
    onOpenWikiLink: (String) -> Unit
) {
    if (outgoingLinks.isEmpty()) {
        EmptyState("No outgoing links from this note.")
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        outgoingLinks.forEach { link ->
            val kind = when (link.linkType) {
                OutgoingLinkType.File -> CJConnectionKind.Note
                OutgoingLinkType.Row -> CJConnectionKind.Row
                OutgoingLinkType.Tag -> CJConnectionKind.Tag
                OutgoingLinkType.Unknown -> if (link.resolved) CJConnectionKind.Note else CJConnectionKind.Unresolved
            }
            CJConnectionItem(
                kind = kind,
                label = link.label,
                sublabel = if (link.resolved) null else "Unresolved — tap to create",
                resolved = link.resolved,
                onClick = { onOpenWikiLink(link.rawTarget) },
            )
        }
    }
}

@Composable
private fun UnlinkedContent(
    mentions: List<UnlinkedMention>,
    onOpen: (String) -> Unit,
    onLink: (UnlinkedMention) -> Unit
) {
    if (mentions.isEmpty()) {
        EmptyState("No unlinked mentions found.")
        return
    }
    val theme = LocalAppTheme.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        mentions.forEach { mention ->
            val countText = if (mention.count > 1) " (${mention.count})" else ""
            CJConnectionItem(
                kind = CJConnectionKind.Note,
                label = mention.displayName + countText,
                sublabel = mention.contextLine ?: "Mentions '${mention.term}'",
                onClick = { onOpen(mention.relativePath) },
                trailing = {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(theme.primaryColor.copy(alpha = 0.15f))
                            .clickable { onLink(mention) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        CJText(
                            text = "Link",
                            fontSize = 11.sp,
                            color = theme.primaryColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
            )
        }
    }
}

private val AgainColor = Color(0xFFC62828)
private val HardColor = Color(0xFFE08A00)
private val GoodColor = Color(0xFF2E7D32)
private val EasyColor = Color(0xFF1565C0)
private const val DAY_MS = 86_400_000L

@Composable
private fun ReviewContent(
    review: NoteReviewDTO?,
    coverage: CoverageResult?,
    onGrade: (ReviewRating) -> Unit
) {
    val theme = LocalAppTheme.current
    val now = remember(review) { com.moly3.cedarjam.core.domain.func.nowInMs() }
    val next = review?.nextReviewTime
    val isDue = next != null && next <= now
    val status = when {
        next == null -> "New Note (not reviewed)"
        isDue -> "Due for Review"
        else -> {
            val days = ((next - now + DAY_MS - 1) / DAY_MS).coerceAtLeast(1)
            "Next review in $days day${if (days > 1) "s" else ""}"
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // SRS Card
        NeumorphicShape(
            modifier = Modifier.fillMaxWidth(),
            buttonShape = RoundedCornerShape(14.dp),
            content = { _ ->
                Column(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CJText(
                            text = "Spaced Repetition (SRS)",
                            fontSize = 12.sp,
                            color = theme.colors.primaryFont,
                            fontWeight = FontWeight.SemiBold
                        )
                        CJText(
                            text = status,
                            fontSize = 11.sp,
                            color = if (isDue || next == null) theme.primaryColor else theme.colors.secondaryFont,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GradeButton("Again", AgainColor) { onGrade(ReviewRating.Again) }
                        GradeButton("Hard", HardColor) { onGrade(ReviewRating.Hard) }
                        GradeButton("Good", GoodColor) { onGrade(ReviewRating.Good) }
                        GradeButton("Easy", EasyColor) { onGrade(ReviewRating.Easy) }
                    }
                }
            }
        )

        // Coverage Card
        if (coverage != null && coverage.totalWords > 0) {
            val percent = coverage.percent
            NeumorphicShape(
                modifier = Modifier.fillMaxWidth(),
                buttonShape = RoundedCornerShape(14.dp),
                content = { _ ->
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CJText(
                                text = "Vocabulary Coverage",
                                fontSize = 12.sp,
                                color = theme.colors.primaryFont,
                                fontWeight = FontWeight.SemiBold
                            )
                            CJText(
                                text = "${coverage.knownWords} / ${coverage.totalWords} words known",
                                fontSize = 11.sp,
                                color = theme.colors.secondaryFont
                            )
                        }

                        // Progress bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(theme.colors.backgroundPrimary)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(fraction = percent / 100f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(theme.primaryColor)
                            )
                        }

                        CJText(
                            text = "${percent}% of the words in this note are in your learning list.",
                            fontSize = 11.sp,
                            color = theme.colors.secondaryFont
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun RowScope.GradeButton(label: String, color: Color, onClick: () -> Unit) {
    CJButton(
        modifier = Modifier.weight(1f),
        text = label,
        backColor = color,
        fontColor = Color.White,
        onClick = onClick
    )
}

@Composable
private fun EmptyState(message: String) {
    val theme = LocalAppTheme.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        CJText(
            text = message,
            fontSize = 12.sp,
            color = theme.colors.secondaryFont
        )
    }
}
