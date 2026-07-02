package com.moly3.cedarjam.pages.page_stats.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.func.navigationBarsPaddingCJ
import com.moly3.cedarjam.core.ui.func.wstatusBarsPaddingCJ
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.core.ui.uikit.NeumorphicShape
import com.moly3.cedarjam.pages.page_stats.StatsComponent
import com.moly3.cedarjam.pages.page_stats.ui.internal.ContributionHeatmap
import com.moly3.cedarjam.pages.page_stats.ui.internal.ReviewHistoryList
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.activity
import com.moly3.cedarjam.ui.active_cards
import com.moly3.cedarjam.ui.active_cards_dialog_title
import com.moly3.cedarjam.ui.history
import com.moly3.cedarjam.ui.due
import com.moly3.cedarjam.ui.learning_cards
import com.moly3.cedarjam.ui.learning_statistics
import com.moly3.cedarjam.ui.mature_cards
import com.moly3.cedarjam.ui.new_cards
import com.moly3.cedarjam.ui.points
import com.moly3.cedarjam.ui.reviews
import com.moly3.cedarjam.ui.streak
import com.moly3.cedarjam.ui.total_reviews
import com.moly3.cedarjam.ui.words
import org.jetbrains.compose.resources.stringResource
import vector.CloseSM

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatsPage(component: StatsComponent) {
    val state by component.state.collectAsState()
    val theme = LocalAppTheme.current
    var showActiveDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.colors.backgroundSecondary)
            .verticalScroll(rememberScrollState())
            .wstatusBarsPaddingCJ()
            .navigationBarsPaddingCJ()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        CJText(
            text = stringResource(Res.string.learning_statistics),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        // Active cards across the whole workspace; tap to break it down by collection.
        ActiveCardsButton(
            total = state.activeCardsTotal,
            onClick = { showActiveDialog = true }
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatCard(label = stringResource(Res.string.streak), value = "${state.streakDays}")
            StatCard(label = stringResource(Res.string.total_reviews), value = "${state.totalReviews}")
            StatCard(label = stringResource(Res.string.reviews), value = "${state.reviewedCount}")
            StatCard(label = stringResource(Res.string.new_cards), value = "${state.newCount}")
            StatCard(label = stringResource(Res.string.learning_cards), value = "${state.learningCount}")
            StatCard(label = stringResource(Res.string.mature_cards), value = "${state.matureCount}")
            StatCard(label = stringResource(Res.string.due), value = "${state.stats.dueForReview}")
            StatCard(label = stringResource(Res.string.words), value = "${state.stats.totalRows}")
            StatCard(label = stringResource(Res.string.points), value = "${state.stats.totalPoints}")
        }

        CJText(
            text = stringResource(Res.string.activity),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = theme.colors.secondaryFont
        )
        ContributionHeatmap(
            modifier = Modifier.fillMaxWidth(),
            byDay = state.reviewsByDay
        )

        if (state.history.isNotEmpty()) {
            CJText(
                text = stringResource(Res.string.history),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = theme.colors.secondaryFont
            )
            ReviewHistoryList(
                modifier = Modifier.fillMaxWidth(),
                entries = state.history
            )
        }
    }

        if (showActiveDialog) {
            ActiveCardsDialog(
                entries = state.activeByCollection,
                onSelect = { id ->
                    showActiveDialog = false
                    component.openCollection(id)
                },
                onClose = { showActiveDialog = false }
            )
        }
    }
}

@Composable
private fun ActiveCardsButton(total: Int, onClick: () -> Unit) {
    val theme = LocalAppTheme.current
    NeumorphicShape(
        modifier = Modifier.fillMaxWidth(),
        isPressed = false,
        buttonShape = RoundedCornerShape(14.dp),
        onClick = onClick,
        content = { _ ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CJText(
                    text = "$total",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.primaryColor
                )
                CJText(
                    text = stringResource(Res.string.active_cards),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = theme.colors.primaryFont,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    )
}

@Composable
private fun ActiveCardsDialog(
    entries: List<com.moly3.cedarjam.pages.page_stats.CollectionActiveCount>,
    onSelect: (com.moly3.cedarjam.core.domain.model.CollectionId) -> Unit,
    onClose: () -> Unit,
) {
    val theme = LocalAppTheme.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.Center
    ) {
        NeumorphicShape(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .heightIn(max = 460.dp)
                .navigationBarsPaddingCJ()
                .padding(vertical = 16.dp)
                .clickable(enabled = false) {},
            isPressed = false,
            buttonShape = RoundedCornerShape(16.dp),
            content = { _ ->
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CJText(
                            text = stringResource(Res.string.active_cards_dialog_title),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.colors.primaryFont,
                            modifier = Modifier.weight(1f)
                        )
                        NeumorphicShape(
                            modifier = Modifier.size(32.dp),
                            buttonShape = RoundedCornerShape(8.dp),
                            painter = rememberVectorPainter(CloseSM),
                            onClick = onClose
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (entries.isEmpty()) {
                            CJText(
                                text = "—",
                                fontSize = 14.sp,
                                color = theme.colors.secondaryFont,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        } else {
                            entries.forEach { entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(theme.colors.backgroundSecondary)
                                        .clickable { onSelect(entry.collectionId) }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CJText(
                                        text = entry.name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = theme.colors.primaryFont,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (entry.activeCount > 0) theme.primaryColor.copy(alpha = 0.14f)
                                                else theme.colors.backgroundPrimary
                                            )
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        CJText(
                                            text = "${entry.activeCount}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (entry.activeCount > 0) theme.primaryColor else theme.colors.secondaryFont
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun StatCard(label: String, value: String) {
    val theme = LocalAppTheme.current
    Column(
        modifier = Modifier
            .widthIn(min = 92.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(theme.colors.backgroundPrimary)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        CJText(text = value, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        CJText(text = label, fontSize = 12.sp, color = theme.colors.secondaryFont)
    }
}
