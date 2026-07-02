package com.moly3.cedarjam.pages.page_training

import androidx.compose.runtime.Immutable
import com.moly3.cedarjam.core.domain.model.MidiDeviceInfo
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/** The mini-games offered on the Practice page. */
enum class TrainingGame {
    SightReading,
    PlayAlong,
    EarTraining,
    Echo,
}

@Immutable
data class TrainingState(
    val selectedGame: TrainingGame? = null,
    val devices: ImmutableList<MidiDeviceInfo> = persistentListOf(),
    /** null = use the first available device. */
    val selectedDeviceId: String? = null,
)
