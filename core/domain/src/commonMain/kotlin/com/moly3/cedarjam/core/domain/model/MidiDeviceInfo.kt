package com.moly3.cedarjam.core.domain.model

/**
 * A connectable MIDI input device. [id] is a platform-stable identifier used to
 * re-open the device; [name] is human-readable for the device picker.
 */
data class MidiDeviceInfo(
    val id: String,
    val name: String,
)
