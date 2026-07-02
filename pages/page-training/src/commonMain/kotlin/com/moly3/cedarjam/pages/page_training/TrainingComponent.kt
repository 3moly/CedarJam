package com.moly3.cedarjam.pages.page_training

import androidx.compose.runtime.Immutable
import com.moly3.cedarjam.core.domain.repository.IFilesRepository
import com.moly3.cedarjam.core.domain.service.IMidiSynthService
import com.moly3.cedarjam.core.domain.service.IUtilsService
import com.moly3.cedarjam.core.domain.service.WorkspaceSession
import com.moly3.cedarjam.core.ui.service.IJvmBrowserService
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import com.moly3.cedarjam.core.domain.model.MidiInputEvent

@Immutable
interface TrainingComponent {
    val state: StateFlow<TrainingState>

    /** Merged live input: hardware MIDI device events + on-screen piano taps. */
    val inputEvents: SharedFlow<MidiInputEvent>

    /** Audio output for the ear-training games. */
    val synth: IMidiSynthService

    /** Needed to host the VexFlow notation WebView. */
    val jvmBrowserService: IJvmBrowserService

    /** Source of the user's workspace `.mid` files for play-along. */
    val workspaceSession: WorkspaceSession
    val filesRepository: IFilesRepository

    /** Used to parse workspace `.mid` files (JVM via javax; cross-platform via ktmidi later). */
    val utilsService: IUtilsService

    fun onSelectGame(game: TrainingGame?)
    fun onSelectDevice(deviceId: String?)
    fun onRefreshDevices()

    /** Feed an on-screen piano key press/release into [inputEvents]. */
    fun onPianoNote(note: Int, isOn: Boolean)
}
