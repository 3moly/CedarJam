package com.moly3.cedarjam.pages.page_training.func

/** Shared music helpers. MIDI middle C = 60 = C4 (octave = note / 12 - 1). */

private val SHARP_NAMES = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

private fun pitchClass(note: Int): Int = ((note % 12) + 12) % 12

/** e.g. 60 -> "C4", 66 -> "F#4". */
fun noteName(note: Int): String = SHARP_NAMES[pitchClass(note)] + (note / 12 - 1)

/** Note letter without octave, e.g. 66 -> "F#". */
fun noteLetter(note: Int): String = SHARP_NAMES[pitchClass(note)]

fun isBlackKey(note: Int): Boolean = pitchClass(note) in BLACK_PITCH_CLASSES

private val BLACK_PITCH_CLASSES = setOf(1, 3, 6, 8, 10)

/** White-key pitch classes in order within an octave. */
val WHITE_PITCH_CLASSES = listOf(0, 2, 4, 5, 7, 9, 11)

/**
 * The on-screen piano's (lowNote, octaves) that covers [minNote]..[maxNote]. [lowNote] is the C at
 * or below [minNote]; octaves grow until the top key (B of the last octave) reaches [maxNote].
 */
fun pianoRangeFor(minNote: Int, maxNote: Int): Pair<Int, Int> {
    val low = (minNote / 12) * 12
    var octaves = 1
    while (low + (octaves - 1) * 12 + 11 < maxNote) octaves++
    return low to octaves
}
