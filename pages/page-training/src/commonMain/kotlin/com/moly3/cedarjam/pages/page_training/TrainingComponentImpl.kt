package com.moly3.cedarjam.pages.page_training

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.moly3.cedarjam.core.domain.func.nowInMs
import com.moly3.cedarjam.core.domain.io
import com.moly3.cedarjam.core.domain.model.MidiInputEvent
import com.moly3.cedarjam.core.domain.repository.IFilesRepository
import com.moly3.cedarjam.core.domain.service.IMidiInputService
import com.moly3.cedarjam.core.domain.service.IMidiSynthService
import com.moly3.cedarjam.core.domain.service.IUtilsService
import com.moly3.cedarjam.core.domain.service.WorkspaceSession
import com.moly3.cedarjam.core.ui.service.IJvmBrowserService
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedInject
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@AssistedInject
class TrainingComponentImpl(
    @Assisted componentContext: ComponentContext,
    @Assisted override val workspaceSession: WorkspaceSession,
    private val midiInput: IMidiInputService,
    override val synth: IMidiSynthService,
    override val jvmBrowserService: IJvmBrowserService,
    override val filesRepository: IFilesRepository,
    override val utilsService: IUtilsService,
) : TrainingComponent,
    ComponentContext by componentContext {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _state = MutableStateFlow(TrainingState())
    override val state: StateFlow<TrainingState> = _state.asStateFlow()

    // A small buffer absorbs fast chords without suspending the producer.
    private val _inputEvents = MutableSharedFlow<MidiInputEvent>(extraBufferCapacity = 64)
    override val inputEvents: SharedFlow<MidiInputEvent> = _inputEvents.asSharedFlow()

    private var hardwareJob: Job? = null

    init {
        lifecycle.doOnDestroy {
            scope.cancel()
            midiInput.close()
        }
        onRefreshDevices()
        observeSelectedDevice()
    }

    private fun observeSelectedDevice() {
        hardwareJob?.cancel()
        hardwareJob = scope.launch(io) {
            midiInput.observe(_state.value.selectedDeviceId).collect { event ->
                _inputEvents.emit(event)
            }
        }
    }

    override fun onRefreshDevices() {
        scope.launch(io) {
            val devices = midiInput.listInputDevices().toImmutableList()
            _state.update { it.copy(devices = devices) }
        }
    }

    override fun onSelectGame(game: TrainingGame?) {
        synth.allNotesOff()
        _state.update { it.copy(selectedGame = game) }
    }

    override fun onSelectDevice(deviceId: String?) {
        _state.update { it.copy(selectedDeviceId = deviceId) }
        observeSelectedDevice()
    }

    override fun onPianoNote(note: Int, isOn: Boolean) {
        _inputEvents.tryEmit(
            MidiInputEvent(
                note = note,
                velocity = if (isOn) 96 else 0,
                isOn = isOn,
                timestampMs = nowInMs(),
            )
        )
    }
}
