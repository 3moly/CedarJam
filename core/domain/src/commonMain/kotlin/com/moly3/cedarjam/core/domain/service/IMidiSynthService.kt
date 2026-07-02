package com.moly3.cedarjam.core.domain.service

import com.moly3.cedarjam.core.domain.model.TimedNote

/**
 * Audio output for the ear-training games. Implemented per-platform (JVM via the
 * built-in Gervill synthesizer, Apple via AVAudioUnitSampler). Platforms without
 * support are silent no-ops.
 */
interface IMidiSynthService {

    fun noteOn(note: Int, velocity: Int = 96)

    fun noteOff(note: Int)

    /** Play a single note for [durationMs], returning once it has been released. */
    suspend fun playNote(note: Int, durationMs: Long, velocity: Int = 96)

    /** Play a scheduled sequence (notes may overlap), returning when it finishes. */
    suspend fun playSequence(notes: List<TimedNote>)

    /** Silence every channel immediately. */
    fun allNotesOff()
}
