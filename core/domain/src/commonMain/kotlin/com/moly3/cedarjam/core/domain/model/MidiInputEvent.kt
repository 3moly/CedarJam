package com.moly3.cedarjam.core.domain.model

/**
 * A live note event coming from a MIDI input device (or the on-screen piano).
 *
 * @param note MIDI note number (0..127, middle C = 60).
 * @param velocity 0..127; for a NoteOff this is the release velocity (often 0).
 * @param isOn true for NoteOn (with velocity > 0), false for NoteOff.
 * @param timestampMs wall-clock time the event was received, used for chord grouping.
 */
data class MidiInputEvent(
    val note: Int,
    val velocity: Int,
    val isOn: Boolean,
    val timestampMs: Long,
)
