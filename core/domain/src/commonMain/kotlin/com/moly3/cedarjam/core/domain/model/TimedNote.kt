package com.moly3.cedarjam.core.domain.model

/**
 * A note for synth playback, scheduled relative to the start of a sequence.
 *
 * @param note MIDI note number.
 * @param startMs offset from the start of the sequence.
 * @param durationMs how long to hold the note.
 * @param velocity 0..127.
 */
data class TimedNote(
    val note: Int,
    val startMs: Long,
    val durationMs: Long,
    val velocity: Int = 96,
)
