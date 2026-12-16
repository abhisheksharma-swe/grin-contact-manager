package com.grin.contactmanager.presentation.sync

import com.grin.contactmanager.domain.observeHistory
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grin.contactmanager.domain.model.ContactError
import com.grin.contactmanager.domain.model.SyncEvent
import com.grin.contactmanager.domain.model.SyncStep
import com.grin.contactmanager.domain.repository.SyncRepository
import com.grin.contactmanager.presentation.contacts.asContactError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SyncPhase {
    data object Overview : SyncPhase
    data class Running(val step: SyncStep) : SyncPhase
    data class Completed(val count: Int) : SyncPhase
    data class Failed(val error: ContactError) : SyncPhase
}

data class SyncUiState(
    val phase: SyncPhase = SyncPhase.Overview,
    val lastSyncMillis: Long? = null,
    val events: List<SyncEvent> = emptyList(),
    val uploadDeviceContacts: Boolean = false,
)

@HiltViewModel
class SyncViewModel @Inject constructor(
    private val repository: SyncRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SyncUiState())
    val state: StateFlow<SyncUiState> = _state.asStateFlow()
    private var job: Job? = null

    init {
        repository.observeHistory { Log.w("SyncViewModel", "Sync history unavailable", it) }
            .onEach { history -> _state.update { it.copy(lastSyncMillis = history.lastSyncMillis, events = history.events) } }
            .launchIn(viewModelScope)
        repository.uploadDeviceContacts
            .onEach { enabled -> _state.update { it.copy(uploadDeviceContacts = enabled) } }
            .launchIn(viewModelScope)
    }

    fun setUploadDeviceContacts(enabled: Boolean) {
        viewModelScope.launch { repository.setUploadDeviceContacts(enabled) }
    }

    fun start() {
        if (job?.isActive == true) return
        _state.update { it.copy(phase = SyncPhase.Running(SyncStep.CONNECTING)) }
        job = viewModelScope.launch {
            val result = repository.sync { step -> _state.update { it.copy(phase = SyncPhase.Running(step)) } }
            _state.update {
                it.copy(
                    phase = result.fold(
                        onSuccess = { count -> SyncPhase.Completed(count) },
                        onFailure = { e -> SyncPhase.Failed(e.asContactError()) },
                    ),
                )
            }
        }
    }

    /** Stops a running sync, or dismisses a result, and returns to the overview. */
    fun reset() {
        job?.cancel()
        job = null
        _state.update { it.copy(phase = SyncPhase.Overview) }
    }
}
