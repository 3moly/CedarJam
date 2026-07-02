package com.moly3.cedarjam.shared.repository

import com.moly3.cedarjam.core.domain.model.MidiDeviceInfo
import com.moly3.cedarjam.core.domain.model.MidiInputEvent
import com.moly3.cedarjam.core.domain.model.TimedNote
import com.moly3.cedarjam.core.domain.service.IMidiInputService
import com.moly3.cedarjam.core.domain.service.IMidiSynthService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

// TODO(iOS): live input via ktmidi TraditionalCoreMidiAccess; synth via AVAudioUnitSampler.
// Stubbed for the desktop-first phase — games stay usable through the on-screen piano.

actual fun getMidiInputService(): IMidiInputService = object : IMidiInputService {
    override fun listInputDevices(): List<MidiDeviceInfo> = emptyList()
    override fun observe(deviceId: String?): Flow<MidiInputEvent> = emptyFlow()
    override fun close() {}
}

actual fun getMidiSynthService(): IMidiSynthService = object : IMidiSynthService {
    override fun noteOn(note: Int, velocity: Int) {}
    override fun noteOff(note: Int) {}
    override suspend fun playNote(note: Int, durationMs: Long, velocity: Int) {}
    override suspend fun playSequence(notes: List<TimedNote>) {}
    override fun allNotesOff() {}
}
