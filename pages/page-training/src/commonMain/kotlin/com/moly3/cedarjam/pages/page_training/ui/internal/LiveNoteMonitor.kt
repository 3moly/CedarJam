package com.moly3.cedarjam.pages.page_training.ui.internal

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.domain.model.MidiInputEvent
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.pages.page_training.func.noteName
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.recent_notes
import kotlinx.coroutines.flow.SharedFlow
import org.jetbrains.compose.resources.stringResource

/** Shows the most recently played notes — a quick sanity check that input is flowing. */
@Composable
fun LiveNoteMonitor(
    events: SharedFlow<MidiInputEvent>,
    modifier: Modifier = Modifier,
) {
    val theme = LocalAppTheme.current
    val recent = remember { mutableStateListOf<Int>() }

    LaunchedEffect(events) {
        events.collect { e ->
            if (e.isOn) {
                recent.add(0, e.note)
                while (recent.size > 14) recent.removeAt(recent.lastIndex)
            }
        }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CJText(
            text = stringResource(Res.string.recent_notes),
            fontSize = 12.sp,
            color = theme.colors.secondaryFont,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            recent.forEach { note ->
                CJText(
                    text = noteName(note),
                    fontSize = 13.sp,
                    color = theme.colors.primaryFont,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(theme.colors.backgroundPrimary)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}
