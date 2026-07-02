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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.func.navigationBarsPaddingCJ
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.pages.page_training.TrainingComponent
import com.moly3.cedarjam.pages.page_training.func.isBlackKey
import com.moly3.cedarjam.pages.page_training.func.pianoRangeFor
import com.moly3.cedarjam.pages.page_training.ui.internal.Clef
import com.moly3.cedarjam.pages.page_training.ui.internal.StaffView
import com.moly3.cedarjam.pages.page_training.ui.internal.OnScreenPiano
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.bass_clef
import com.moly3.cedarjam.ui.correct
import com.moly3.cedarjam.ui.grand_staff
import com.moly3.cedarjam.ui.score
import com.moly3.cedarjam.ui.streak
import com.moly3.cedarjam.ui.treble_clef
import com.moly3.cedarjam.ui.wrong
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private enum class ClefMode { Treble, Bass, Grand }

private fun ClefMode.labelRes(): StringResource = when (this) {
    ClefMode.Treble -> Res.string.treble_clef
    ClefMode.Bass -> Res.string.bass_clef
    ClefMode.Grand -> Res.string.grand_staff
}

// Ranges kept near each staff to avoid excessive ledger lines.
private fun ClefMode.range(): IntRange = when (this) {
    ClefMode.Treble -> 60..81  // C4..A5
    ClefMode.Bass -> 40..59    // E2..B3
    ClefMode.Grand -> 48..71   // C3..B4
}

/** v1: a single natural (white-key) note, biased to the chosen clef's range. */
private fun generateTarget(clef: ClefMode): Set<Int> {
    val whites = clef.range().filter { !isBlackKey(it) }
    return setOf(whites.random())
}

@Composable
fun SightReadingGame(component: TrainingComponent) {
    val theme = LocalAppTheme.current

    var clefMode by remember { mutableStateOf(ClefMode.Treble) }
    var round by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<Boolean?>(null) }
    var hint by remember { mutableStateOf(false) }

    val target = remember(round, clefMode) { generateTarget(clefMode) }

    // Accumulate currently-held notes: exact set match = correct, any out-of-target note = wrong.
    LaunchedEffectMatch(component, round, clefMode, target,
        onCorrect = { score++; streak++; feedback = true },
        onWrong = { streak = 0; feedback = false },
        solved = { feedback == true },
        reset = { feedback = null },
    )

    // Advance after a correct answer; clear the red flash after a wrong one.
    androidx.compose.runtime.LaunchedEffect(feedback) {
        when (feedback) {
            true -> { delay(850); round++ }
            false -> { delay(450); feedback = null }
            null -> {}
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
            ClefMode.entries.forEach { mode ->
                GameChip(
                    text = stringResource(mode.labelRes()),
                    selected = clefMode == mode,
                    onClick = { clefMode = mode },
                )
            }
            GameChip(text = "💡", selected = hint, onClick = { hint = !hint })
            Spacer(Modifier.weight(1f))
            CJText(
                text = "${stringResource(Res.string.score)} $score",
                fontSize = 13.sp,
                color = theme.colors.primaryFont,
            )
            CJText(
                text = "${stringResource(Res.string.streak)} $streak",
                fontSize = 13.sp,
                color = theme.colors.secondaryFont,
            )
        }

        FeedbackBanner(feedback)

        val clef = when (clefMode) {
            ClefMode.Treble -> Clef.Treble
            ClefMode.Bass -> Clef.Bass
            ClefMode.Grand -> if ((target.firstOrNull() ?: 60) >= 60) Clef.Treble else Clef.Bass
        }
        StaffView(
            notes = target.sorted(),
            clef = clef,
            modifier = Modifier.fillMaxWidth().weight(1f),
        )

        val (pianoLow, pianoOctaves) = remember(clefMode) {
            pianoRangeFor(clefMode.range().first, clefMode.range().last)
        }
        OnScreenPiano(
            modifier = Modifier.fillMaxWidth().height(150.dp).navigationBarsPaddingCJ(),
            lowNote = pianoLow,
            octaves = pianoOctaves,
            highlightNotes = if (hint) target else emptySet(),
            onNote = component::onPianoNote,
        )
    }
}

@Composable
private fun FeedbackBanner(feedback: Boolean?) {
    val theme = LocalAppTheme.current
    val (text, color) = when (feedback) {
        true -> stringResource(Res.string.correct) to Color(0xFF2E7D32)
        false -> stringResource(Res.string.wrong) to Color(0xFFC62828)
        null -> "" to Color.Transparent
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = if (feedback == null) 0f else 0.15f)),
        contentAlignment = Alignment.Center,
    ) {
        if (feedback != null) {
            CJText(text = text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = color)
        } else {
            CJText(text = "", fontSize = 15.sp, color = theme.colors.secondaryFont)
        }
    }
}

@Composable
private fun GameChip(text: String, selected: Boolean, onClick: () -> Unit) {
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

/**
 * Collects the merged input bus and drives correct/wrong callbacks. Held notes accumulate
 * until they exactly match [target] (handles chords played slightly apart — the user's
 * "guess by short time"); pressing any note outside the target counts as wrong.
 */
@Composable
private fun LaunchedEffectMatch(
    component: TrainingComponent,
    round: Int,
    clefMode: ClefMode,
    target: Set<Int>,
    onCorrect: () -> Unit,
    onWrong: () -> Unit,
    solved: () -> Boolean,
    reset: () -> Unit,
) {
    androidx.compose.runtime.LaunchedEffect(round, clefMode) {
        reset()
        val held = mutableSetOf<Int>()
        component.inputEvents.collect { e ->
            if (solved()) return@collect
            if (e.isOn) {
                held.add(e.note)
                when {
                    held == target -> onCorrect()
                    held.any { it !in target } -> { onWrong(); held.clear() }
                }
            } else {
                held.remove(e.note)
            }
        }
    }
}
