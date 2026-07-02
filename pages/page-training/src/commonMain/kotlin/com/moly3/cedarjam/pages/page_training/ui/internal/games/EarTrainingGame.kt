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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.domain.model.TimedNote
import com.moly3.cedarjam.core.domain.service.IMidiSynthService
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.pages.page_training.TrainingComponent
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.chord
import com.moly3.cedarjam.ui.identify_by_ear
import com.moly3.cedarjam.ui.interval
import com.moly3.cedarjam.ui.replay
import com.moly3.cedarjam.ui.score
import com.moly3.cedarjam.ui.streak
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private enum class EarMode { Interval, Chord }

private data class Choice(val name: String, val intervals: List<Int>, val melodic: Boolean)

private val INTERVALS = listOf(
    "m2" to 1, "M2" to 2, "m3" to 3, "M3" to 4,
    "P4" to 5, "P5" to 7, "M6" to 9, "Octave" to 12,
).map { Choice(it.first, listOf(0, it.second), melodic = true) }

private val CHORDS = listOf(
    Choice("Major", listOf(0, 4, 7), melodic = false),
    Choice("Minor", listOf(0, 3, 7), melodic = false),
    Choice("Dim", listOf(0, 3, 6), melodic = false),
    Choice("Aug", listOf(0, 4, 8), melodic = false),
)

private suspend fun playChoice(synth: IMidiSynthService, root: Int, choice: Choice) {
    val notes = if (choice.melodic) {
        choice.intervals.mapIndexed { i, semis -> TimedNote(root + semis, startMs = i * 520L, durationMs = 460) }
    } else {
        choice.intervals.map { semis -> TimedNote(root + semis, startMs = 0, durationMs = 900) }
    }
    synth.playSequence(notes)
}

@Composable
fun EarTrainingGame(component: TrainingComponent) {
    val theme = LocalAppTheme.current
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf(EarMode.Interval) }
    var round by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var chosen by remember { mutableStateOf<Int?>(null) }

    val options = if (mode == EarMode.Interval) INTERVALS else CHORDS
    val root = remember(round) { (57..69).random() } // comfortable A3..A4 range
    val correct = remember(round, mode) { options.indices.random() }

    LaunchedEffect(round, mode) {
        chosen = null
        playChoice(component.synth, root, options[correct])
    }

    LaunchedEffect(chosen) {
        if (chosen != null) {
            delay(1100)
            round++
        }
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
            EarChip(stringResource(Res.string.interval), mode == EarMode.Interval) { mode = EarMode.Interval }
            EarChip(stringResource(Res.string.chord), mode == EarMode.Chord) { mode = EarMode.Chord }
            Spacer(Modifier.weight(1f))
            CJText("${stringResource(Res.string.score)} $score", fontSize = 13.sp, color = theme.colors.primaryFont)
            CJText("${stringResource(Res.string.streak)} $streak", fontSize = 13.sp, color = theme.colors.secondaryFont)
        }

        CJText(
            text = stringResource(Res.string.identify_by_ear),
            fontSize = 13.sp,
            color = theme.colors.secondaryFont,
        )

        EarChip("▶  ${stringResource(Res.string.replay)}", selected = false) {
            scope.launch { playChoice(component.synth, root, options[correct]) }
        }

        Spacer(Modifier.weight(1f))

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 120.dp),
            modifier = Modifier.fillMaxWidth().wrapContentHeight(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items = options.indices.toList(), key = { it }) { i ->
                val state = when {
                    chosen == null -> AnswerState.Idle
                    i == correct -> AnswerState.Correct
                    i == chosen -> AnswerState.Wrong
                    else -> AnswerState.Idle
                }
                AnswerButton(text = options[i].name, state = state) {
                    if (chosen == null) {
                        chosen = i
                        if (i == correct) { score++; streak++ } else streak = 0
                    }
                }
            }
        }
    }
}

private enum class AnswerState { Idle, Correct, Wrong }

@Composable
private fun AnswerButton(text: String, state: AnswerState, onClick: () -> Unit) {
    val theme = LocalAppTheme.current
    val background = when (state) {
        AnswerState.Correct -> Color(0xFF2E7D32)
        AnswerState.Wrong -> Color(0xFFC62828)
        AnswerState.Idle -> theme.colors.backgroundPrimary
    }
    val textColor = if (state == AnswerState.Idle) theme.colors.primaryFont else Color.White
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(background)
            .clickable { onClick() }
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        CJText(text = text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = textColor)
    }
}

@Composable
private fun EarChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val theme = LocalAppTheme.current
    val background = if (selected) theme.primaryColor else theme.colors.backgroundPrimary
    val textColor = if (selected) Color.White else theme.colors.primaryFont
    CJText(
        text = text,
        fontSize = 12.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        color = textColor,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}
