package com.moly3.cedarjam.pages.page_stats.ui.internal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.domain.func.formatEpochMillis
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.pages.page_stats.ReviewHistoryEntry
import com.moly3.cedarjam.pages.page_stats.ReviewOutcome
import kotlinx.collections.immutable.ImmutableList

/** Colour spectrum: well-retained (Easy) green … struggling (Again) red. */
internal fun ReviewOutcome.color(): Color = when (this) {
    ReviewOutcome.Easy -> Color(0xFF2E7D32)
    ReviewOutcome.Good -> Color(0xFF7CB342)
    ReviewOutcome.Hard -> Color(0xFFF9A825)
    ReviewOutcome.Again -> Color(0xFFC62828)
}

@Composable
internal fun ReviewHistoryList(
    modifier: Modifier = Modifier,
    entries: ImmutableList<ReviewHistoryEntry>,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (entry in entries) {
            ReviewHistoryRow(entry)
        }
    }
}

@Composable
private fun ReviewHistoryRow(entry: ReviewHistoryEntry) {
    val theme = LocalAppTheme.current
    val accent = entry.outcome.color()
    val timeText = entry.reviewedTime.formatEpochMillis(isShowTime = true)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(8.dp))
            .background(theme.colors.backgroundPrimary),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Outcome-coloured left edge.
        Box(
            Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(accent)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            CJText(
                text = entry.word,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (entry.collectionName.isNotBlank()) {
                    CJText(
                        text = entry.collectionName,
                        color = theme.colors.secondaryFont,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                CJText(
                    text = timeText,
                    color = theme.colors.secondaryFont,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
        }
        // Outcome chip + review count.
        Column(
            modifier = Modifier.padding(end = 12.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(accent.copy(alpha = 0.18f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                CJText(text = entry.outcome.name, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
            if (entry.reviewCount > 0) {
                CJText(
                    text = "×${entry.reviewCount}",
                    color = theme.colors.secondaryFont,
                    fontSize = 10.sp
                )
            }
        }
    }
}
