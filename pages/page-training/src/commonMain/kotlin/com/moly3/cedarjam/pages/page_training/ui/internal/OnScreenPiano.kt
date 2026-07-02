package com.moly3.cedarjam.pages.page_training.ui.internal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.pages.page_training.func.WHITE_PITCH_CLASSES
import com.moly3.cedarjam.pages.page_training.func.noteLetter

/** Pitch classes (within an octave) that have a black key immediately to their right. */
private val PRECEDES_BLACK = setOf(0, 2, 5, 7, 9)

/**
 * A playable piano. Every press/release calls [onNote], feeding the same input bus as a
 * hardware MIDI keyboard, so all games work without external hardware (and on iPad touch).
 * [highlightNotes] tints the listed notes (used to hint the target in a game).
 */
@Composable
fun OnScreenPiano(
    modifier: Modifier = Modifier,
    lowNote: Int = 48, // C3
    octaves: Int = 2,
    highlightNotes: Set<Int> = emptySet(),
    onNote: (note: Int, isOn: Boolean) -> Unit,
) {
    val whiteNotes = remember(lowNote, octaves) {
        (0 until octaves).flatMap { o -> WHITE_PITCH_CLASSES.map { lowNote + o * 12 + it } }
    }
    BoxWithConstraints(modifier) {
        val whiteW = maxWidth / whiteNotes.size
        val fullH = maxHeight

        Row(Modifier.fillMaxSize()) {
            whiteNotes.forEach { n ->
                PianoKey(
                    modifier = Modifier.width(whiteW).fillMaxHeight(),
                    note = n,
                    isBlack = false,
                    highlighted = n in highlightNotes,
                    label = noteLetter(n),
                    onNote = onNote,
                )
            }
        }
        whiteNotes.forEachIndexed { i, n ->
            if ((((n % 12) + 12) % 12) in PRECEDES_BLACK && i < whiteNotes.lastIndex) {
                val black = n + 1
                PianoKey(
                    modifier = Modifier
                        .offset(x = whiteW * (i + 1) - whiteW * 0.3f)
                        .width(whiteW * 0.6f)
                        .height(fullH * 0.6f),
                    note = black,
                    isBlack = true,
                    highlighted = black in highlightNotes,
                    label = null,
                    onNote = onNote,
                )
            }
        }
    }
}

@Composable
private fun PianoKey(
    modifier: Modifier,
    note: Int,
    isBlack: Boolean,
    highlighted: Boolean,
    label: String?,
    onNote: (Int, Boolean) -> Unit,
) {
    val theme = LocalAppTheme.current
    var pressed by remember { mutableStateOf(false) }
    val base = if (isBlack) Color(0xFF222222) else Color.White
    val color = when {
        pressed -> theme.primaryColor
        highlighted -> theme.primaryColor.copy(alpha = 0.35f)
        else -> base
    }
    val shape = RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp)
    Box(
        modifier = modifier
            .padding(horizontal = 1.dp)
            .clip(shape)
            .background(color)
            .border(1.dp, Color(0xFF9A9A9A), shape)
            .pointerInput(note) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        onNote(note, true)
                        tryAwaitRelease()
                        pressed = false
                        onNote(note, false)
                    }
                )
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (label != null) {
            CJText(
                text = label,
                fontSize = 9.sp,
                color = Color(0xFF555555),
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
    }
}
