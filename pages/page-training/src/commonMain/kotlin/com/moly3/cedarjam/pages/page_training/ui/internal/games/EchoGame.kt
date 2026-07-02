package com.moly3.cedarjam.pages.page_training.ui.internal.games

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.domain.model.TimedNote
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.func.navigationBarsPaddingCJ
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.pages.page_training.TrainingComponent
import com.moly3.cedarjam.pages.page_training.ui.internal.OnScreenPiano
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.replay
import com.moly3.cedarjam.ui.score
import com.moly3.cedarjam.ui.streak
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private val SCALE = listOf(60, 62, 64, 65, 67, 69, 71) // C major, C4..B4 (fits the 1-octave piano)

private fun generateMelody(length: Int): List<Int> = List(length) { SCALE.random() }

@Composable
fun EchoGame(component: TrainingComponent) {
    val theme = LocalAppTheme.current
    val scope = rememberCoroutineScope()

    var round by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var pos by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableStateOf(false) }
    var solved by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf(false) }

    // Length grows slowly with progress (4..6 notes).
    val melody = remember(round) { generateMelody((4 + round / 4).coerceAtMost(6)) }

    suspend fun play() {
        component.synth.playSequence(melody.mapIndexed { i, n -> TimedNote(n, startMs = i * 500L, durationMs = 440) })
    }

    LaunchedEffect(round) {
        pos = 0; wrong = false; solved = false
        play() // hear the phrase first…
        // …then echo it back, in order.
        component.inputEvents.collect { e ->
            if (solved) return@collect
            if (e.isOn) {
                if (e.note == melody[pos]) {
                    pos++
                    wrong = false
                    if (pos >= melody.size) { score++; streak++; solved = true }
                } else {
                    wrong = true; streak = 0; pos = 0
                }
            }
        }
    }

    LaunchedEffect(solved) {
        if (solved) { delay(900); round++ }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EchoChip("▶  ${stringResource(Res.string.replay)}", selected = false) { scope.launch { play() } }
            EchoChip("💡", selected = hint) { hint = !hint }
            Spacer(Modifier.weight(1f))
            CJText("${stringResource(Res.string.score)} $score", fontSize = 13.sp, color = theme.colors.primaryFont)
            CJText("${stringResource(Res.string.streak)} $streak", fontSize = 13.sp, color = theme.colors.secondaryFont)
        }

        // Progress dots: one per melody note, filled as you echo it back.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            melody.indices.forEach { i ->
                val color = when {
                    wrong -> Color(0xFFC62828)
                    i < pos || solved -> Color(0xFF2E7D32)
                    else -> theme.colors.backgroundPrimary
                }
                Box(Modifier.size(18.dp).clip(CircleShape).background(color))
            }
        }

        Spacer(Modifier.weight(1f))

        val hintNotes = if (hint && !solved) setOfNotNull(melody.getOrNull(pos)) else emptySet()
        OnScreenPiano(
            modifier = Modifier.fillMaxWidth().height(160.dp).navigationBarsPaddingCJ(),
            lowNote = 60,
            octaves = 1,
            highlightNotes = hintNotes,
            onNote = component::onPianoNote,
        )
    }
}

@Composable
private fun EchoChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val theme = LocalAppTheme.current
    val background = if (selected) theme.primaryColor else theme.colors.backgroundPrimary
    val textColor = if (selected) Color.White else theme.colors.primaryFont
    CJText(
        text = text,
        fontSize = 12.sp,
        color = textColor,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}
