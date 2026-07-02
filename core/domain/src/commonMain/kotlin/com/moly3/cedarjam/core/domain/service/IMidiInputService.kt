package com.moly3.cedarjam.core.domain.service

import com.moly3.cedarjam.core.domain.model.MidiDeviceInfo
import com.moly3.cedarjam.core.domain.model.MidiInputEvent
import kotlinx.coroutines.flow.Flow

/**
 * Real-time MIDI keyboard input. Implemented per-platform (JVM via javax.sound.midi,
 * Apple via ktmidi/CoreMIDI). Platforms without support return an empty device list
 * and an empty [observe] flow — games stay usable through the on-screen piano.
 */
interface IMidiInputService {

    /** Currently connected MIDI input devices. */
    fun listInputDevices(): List<MidiDeviceInfo>

    /**
     * Stream of note events from [deviceId], or the first available device when null.
     * The flow opens the device on collection and releases it on cancellation.
     */
    fun observe(deviceId: String?): Flow<MidiInputEvent>

    /** Release any held device handles. */
    fun close()
}
