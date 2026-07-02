package com.moly3.cedarjam.pages.page_training.func

import com.moly3.cedarjam.core.domain.model.MidiNote

/** A play-along piece: an ordered list of note groups (each group is a chord or single note). */
data class Exercise(val name: String, val groups: List<Set<Int>>)

private fun singles(notes: List<Int>): List<Set<Int>> = notes.map { setOf(it) }

/** Procedurally generated exercises — always available, no MIDI file or licensing needed. */
fun builtInExercises(): List<Exercise> {
    val cMajorUp = listOf(60, 62, 64, 65, 67, 69, 71, 72)
    return listOf(
        Exercise("C major scale", singles(cMajorUp + cMajorUp.reversed().drop(1))),
        Exercise("C major arpeggio", singles(listOf(60, 64, 67, 72, 67, 64, 60))),
        Exercise("Ode to Joy", singles(listOf(64, 64, 65, 67, 67, 65, 64, 62, 60, 60, 62, 64, 64, 62, 62))),
        Exercise("Twinkle Twinkle", singles(listOf(60, 60, 67, 67, 69, 69, 67, 65, 65, 64, 64, 62, 62, 60))),
        Exercise("Chords: C–F–G–C", listOf(setOf(60, 64, 67), setOf(65, 69, 72), setOf(67, 71, 74), setOf(60, 64, 67))),
    )
}

/**
 * Turn raw MIDI note-ons into an ordered list of chords. Note-ons whose ticks fall within
 * [mergeWindowTicks] of the group's start are treated as simultaneous (the user's
 * "guess by short time"), so humanized chords aren't split into separate steps.
 */
fun groupMidiNotes(notes: List<MidiNote>, mergeWindowTicks: Long = 15): List<Set<Int>> {
    val ons = notes.filter { it.isNoteOn && it.velocity > 0 }.sortedBy { it.tick }
    if (ons.isEmpty()) return emptyList()
    val groups = mutableListOf<MutableSet<Int>>()
    var groupTick = Long.MIN_VALUE
    for (n in ons) {
        if (groups.isEmpty() || n.tick - groupTick > mergeWindowTicks) {
            groups.add(mutableSetOf(n.note))
            groupTick = n.tick
        } else {
            groups.last().add(n.note)
        }
    }
    return groups.map { it.toSet() }
}
