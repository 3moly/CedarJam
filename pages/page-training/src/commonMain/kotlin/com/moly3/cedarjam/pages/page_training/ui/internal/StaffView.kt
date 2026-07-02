package com.moly3.cedarjam.pages.page_training.ui.internal

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.pages.page_training.func.isBlackKey

enum class Clef { Treble, Bass }

/** Maps a MIDI note to a diatonic step (octave*7 + scale index); black keys share the lower natural's step. */
private val PC_TO_STEP = intArrayOf(0, 0, 1, 1, 2, 3, 3, 4, 4, 5, 5, 6)

private fun diatonic(note: Int): Int {
    val pc = ((note % 12) + 12) % 12
    return (note / 12 - 1) * 7 + PC_TO_STEP[pc]
}

/** Pick the clef whose range best fits the notes (used for grand-staff / chord rendering). */
fun clefFor(notes: List<Int>): Clef =
    if (notes.isEmpty() || notes.average() >= 60.0) Clef.Treble else Clef.Bass

/**
 * Native Compose staff: draws a single clef with the given notes as noteheads, ledger lines, and
 * sharps where needed. Reliable and instant (no WebView), which matters for the fast-feedback games.
 */
@Composable
fun StaffView(
    notes: List<Int>,
    clef: Clef,
    modifier: Modifier = Modifier,
) {
    val theme = LocalAppTheme.current
    val color = theme.colors.primaryFont
    val measurer = rememberTextMeasurer()

    Box(modifier, contentAlignment = Alignment.CenterStart) {
        // Clef glyph (text handles font fallback). The header chips also name the clef.
        CJText(
            text = if (clef == Clef.Treble) "𝄞" else "𝄢",
            fontSize = 56.sp,
            color = color,
            modifier = Modifier.padding(start = 8.dp),
        )

        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val gap = (h / 14f).coerceIn(8f, 20f)
            val staffTop = h / 2f - 2 * gap
            val xLeft = 56f
            val xRight = w - 24f
            val noteX = (xLeft + xRight) / 2f
            val headW = gap * 1.5f
            val headH = gap

            // 5 staff lines.
            for (i in 0..4) {
                val y = staffTop + i * gap
                drawLine(color, Offset(xLeft, y), Offset(xRight, y), strokeWidth = 1.5f)
            }

            val topLineDiatonic = if (clef == Clef.Treble) 38 else 26 // F5 / A3
            fun yFor(n: Int): Float = staffTop + (topLineDiatonic - diatonic(n)) * (gap / 2f)

            for (n in notes.distinct().sorted()) {
                val y = yFor(n)

                // Ledger lines above / below the staff.
                var ly = staffTop - gap
                while (ly >= y - headH * 0.5f) {
                    drawLine(color, Offset(noteX - headW, ly), Offset(noteX + headW, ly), 1.5f)
                    ly -= gap
                }
                ly = staffTop + 5 * gap
                while (ly <= y + headH * 0.5f) {
                    drawLine(color, Offset(noteX - headW, ly), Offset(noteX + headW, ly), 1.5f)
                    ly += gap
                }

                // Notehead.
                drawOval(
                    color = color,
                    topLeft = Offset(noteX - headW / 2f, y - headH / 2f),
                    size = Size(headW, headH),
                )

                // Sharp sign for black keys.
                if (isBlackKey(n)) {
                    val layout = measurer.measure("♯", TextStyle(fontSize = (gap * 2.2f).toSp(), color = color))
                    drawText(layout, topLeft = Offset(noteX - headW * 2f, y - layout.size.height / 2f))
                }
            }
        }
    }
}
