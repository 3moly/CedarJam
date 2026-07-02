package com.moly3.cedarjam.pages.page_training

import com.moly3.cedarjam.core.domain.model.MidiNote
import com.moly3.cedarjam.pages.page_training.func.builtInExercises
import com.moly3.cedarjam.pages.page_training.func.groupMidiNotes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ExercisesTest {

    @Test
    fun groupsSimultaneousNotesAndIgnoresNoteOffs() {
        val notes = listOf(
            MidiNote(tick = 0, note = 60, velocity = 100, isNoteOn = true),
            MidiNote(tick = 8, note = 64, velocity = 100, isNoteOn = true),   // within window -> same chord
            MidiNote(tick = 480, note = 67, velocity = 100, isNoteOn = true), // far -> next group
            MidiNote(tick = 481, note = 60, velocity = 0, isNoteOn = false),  // note-off ignored
        )

        val groups = groupMidiNotes(notes, mergeWindowTicks = 15)

        assertEquals(listOf(setOf(60, 64), setOf(67)), groups)
    }

    @Test
    fun splitsNotesOutsideTheMergeWindow() {
        val notes = listOf(
            MidiNote(tick = 0, note = 60, velocity = 100, isNoteOn = true),
            MidiNote(tick = 40, note = 64, velocity = 100, isNoteOn = true), // beyond window -> own group
        )

        val groups = groupMidiNotes(notes, mergeWindowTicks = 15)

        assertEquals(listOf(setOf(60), setOf(64)), groups)
    }

    @Test
    fun builtInExercisesAreNonEmpty() {
        val exercises = builtInExercises()
        assertTrue(exercises.isNotEmpty())
        assertTrue(exercises.all { it.groups.isNotEmpty() })
    }
}
