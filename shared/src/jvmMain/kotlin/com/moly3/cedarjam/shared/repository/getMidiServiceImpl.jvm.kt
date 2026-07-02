package com.moly3.cedarjam.shared.repository

import com.moly3.cedarjam.core.domain.model.MidiDeviceInfo
import com.moly3.cedarjam.core.domain.model.MidiInputEvent
import com.moly3.cedarjam.core.domain.model.TimedNote
import com.moly3.cedarjam.core.domain.service.IMidiInputService
import com.moly3.cedarjam.core.domain.service.IMidiSynthService
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import javax.sound.midi.MidiDevice
import javax.sound.midi.MidiMessage
import javax.sound.midi.MidiSystem
import javax.sound.midi.Receiver
import javax.sound.midi.ShortMessage
import javax.sound.midi.Synthesizer

actual fun getMidiInputService(): IMidiInputService = JvmMidiInputService

actual fun getMidiSynthService(): IMidiSynthService = JvmMidiSynthService

/** A device id encodes name+vendor so we can re-open the same device by [MidiDeviceInfo.id]. */
private fun javax.sound.midi.MidiDevice.Info.deviceId(): String = "$name|$vendor"

private object JvmMidiInputService : IMidiInputService {

    private fun inputDevices(): List<Pair<javax.sound.midi.MidiDevice.Info, MidiDevice>> =
        MidiSystem.getMidiDeviceInfo().mapNotNull { info ->
            val device = runCatching { MidiSystem.getMidiDevice(info) }.getOrNull() ?: return@mapNotNull null
            // A MIDI *input* exposes transmitters (synths/sequencers expose receivers instead).
            if (device.maxTransmitters == 0) null else info to device
        }

    override fun listInputDevices(): List<MidiDeviceInfo> =
        inputDevices().map { (info, _) -> MidiDeviceInfo(id = info.deviceId(), name = info.name) }

    override fun observe(deviceId: String?): Flow<MidiInputEvent> = callbackFlow {
        val chosen = inputDevices().firstOrNull { (info, _) ->
            deviceId == null || info.deviceId() == deviceId
        }
        if (chosen == null) {
            // No hardware: stay open and empty so the on-screen piano remains the input.
            awaitClose { }
            return@callbackFlow
        }
        val device = chosen.second
        val receiver = object : Receiver {
            override fun send(message: MidiMessage, timeStamp: Long) {
                if (message !is ShortMessage) return
                val note = message.data1
                val velocity = message.data2
                when (message.command) {
                    ShortMessage.NOTE_ON ->
                        trySend(MidiInputEvent(note, velocity, velocity > 0, System.currentTimeMillis()))
                    ShortMessage.NOTE_OFF ->
                        trySend(MidiInputEvent(note, velocity, false, System.currentTimeMillis()))
                }
            }

            override fun close() {}
        }
        val transmitter = runCatching {
            if (!device.isOpen) device.open()
            device.transmitter.also { it.receiver = receiver }
        }.getOrNull()
        awaitClose {
            runCatching { transmitter?.close() }
            runCatching { device.close() }
        }
    }

    override fun close() {}
}

private object JvmMidiSynthService : IMidiSynthService {

    private val synth: Synthesizer? = runCatching {
        MidiSystem.getSynthesizer().also { it.open() }
    }.getOrNull()

    private val channel get() = synth?.channels?.firstOrNull()

    override fun noteOn(note: Int, velocity: Int) {
        channel?.noteOn(note, velocity)
    }

    override fun noteOff(note: Int) {
        channel?.noteOff(note)
    }

    override suspend fun playNote(note: Int, durationMs: Long, velocity: Int) {
        channel?.noteOn(note, velocity)
        delay(durationMs)
        channel?.noteOff(note)
    }

    override suspend fun playSequence(notes: List<TimedNote>) = coroutineScope {
        notes.forEach { n ->
            launch {
                delay(n.startMs)
                channel?.noteOn(n.note, n.velocity)
                delay(n.durationMs)
                channel?.noteOff(n.note)
            }
        }
        Unit
    }

    override fun allNotesOff() {
        synth?.channels?.forEach { it.allNotesOff() }
    }
}
