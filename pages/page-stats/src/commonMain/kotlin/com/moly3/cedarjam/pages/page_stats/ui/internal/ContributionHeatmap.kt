package com.moly3.cedarjam.pages.page_stats.ui.internal

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.domain.func.nowInMs
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.pages.page_stats.DAY_MS
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.less
import com.moly3.cedarjam.ui.more
import org.jetbrains.compose.resources.stringResource

private const val WEEKS = 53

/**
 * GitHub-style contribution grid: one square per day for the last [WEEKS] weeks,
 * columns are weeks (oldest left), rows are weekdays (Sun top). Square colour
 * intensity scales with how many cards were reviewed that day.
 */
@Composable
internal fun ContributionHeatmap(
    modifier: Modifier = Modifier,
    byDay: Map<Long, Int>,
) {
    val theme = LocalAppTheme.current
    val empty = theme.colors.divide.copy(alpha = 0.35f)
    val base = theme.primaryColor

    val grid = remember(byDay) {
        val today = nowInMs() / DAY_MS
        val todayDow = ((today + 4) % 7).toInt() // 0 = Sunday
        val startDay = today - ((WEEKS - 1) * 7 + todayDow)
        List(WEEKS) { week ->
            IntArray(7) { dow ->
                val day = startDay + week * 7 + dow
                if (day > today) -1 else (byDay[day] ?: 0)
            }
        }
    }

    fun colorFor(count: Int): Color = when {
        count < 0 -> Color.Transparent
        count == 0 -> empty
        count <= 1 -> base.copy(alpha = 0.30f)
        count <= 3 -> base.copy(alpha = 0.52f)
        count <= 6 -> base.copy(alpha = 0.74f)
        else -> base
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Right-to-left (RTL) layout pins the newest week to the right edge, so on
        // a narrow / resized screen the latest activity is visible with no scrolling.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                for (week in grid.asReversed()) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (count in week) {
                            Box(
                                Modifier
                                    .size(11.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(colorFor(count))
                            )
                        }
                    }
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CJText(text = stringResource(Res.string.less), fontSize = 11.sp, color = theme.colors.secondaryFont)
            for (c in intArrayOf(0, 1, 3, 6, 9)) {
                Box(Modifier.size(11.dp).clip(RoundedCornerShape(2.dp)).background(colorFor(c)))
            }
            CJText(text = stringResource(Res.string.more), fontSize = 11.sp, color = theme.colors.secondaryFont)
        }
    }
}
