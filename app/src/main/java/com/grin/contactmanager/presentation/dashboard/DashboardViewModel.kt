package com.grin.contactmanager.presentation.dashboard

import com.grin.contactmanager.domain.observeHistory
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grin.contactmanager.domain.model.Contact
import com.grin.contactmanager.domain.model.ContactError
import com.grin.contactmanager.domain.model.ContactSource
import com.grin.contactmanager.domain.repository.ContactRepository
import com.grin.contactmanager.domain.repository.SyncRepository
import kotlinx.coroutines.launch
import com.grin.contactmanager.domain.model.SyncEvent
import com.grin.contactmanager.presentation.contacts.asContactError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class DashboardUiState(
    val isLoading: Boolean = true,
    val total: Int = 0,
    val manual: Int = 0,
    val device: Int = 0,
    val recent: List<Contact> = emptyList(),
    val error: ContactError? = null,
    val isSyncing: Boolean = false,
    val lastSyncMillis: Long? = null,
    /** The last "Sync now" failed and no sync has succeeded since. */
    val syncFailed: Boolean = false,
    /** True when the numbers come from the last sync because the live connection failed. */
    val isOffline: Boolean = false,
    val events: List<SyncEvent> = emptyList(),
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val contactRepository: ContactRepository,
    private val syncRepository: SyncRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(DashboardUiState())
    val state: StateFlow<DashboardUiState> = _state.asStateFlow()

    init {
        contactRepository.observeContacts()
            .onEach { contacts -> showContacts(contacts, offline = false) }
            .catch { e ->
                // The live feed failed; fall back to the last synced snapshot so the numbers stay useful.
                _state.update { it.copy(isLoading = false, error = e.asContactError()) }
                syncRepository.observeCached()
                    .catch { cacheError -> Log.w(TAG, "Cached contacts unavailable", cacheError) }
                    .collect { showContacts(it, offline = true) }
            }
            .launchIn(viewModelScope)

        syncRepository.observeHistory { Log.w(TAG, "Sync history unavailable", it) }
            .onEach { history ->
                _state.update {
                    // A new sync time means a sync succeeded, here, on the Sync tab or in the background.
                    val succeeded = history.lastSyncMillis != it.lastSyncMillis
                    it.copy(
                        lastSyncMillis = history.lastSyncMillis,
                        events = history.events,
                        syncFailed = it.syncFailed && !succeeded,
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    fun syncNow() {
        if (_state.value.isSyncing) return
        _state.update { it.copy(isSyncing = true, syncFailed = false) }
        viewModelScope.launch {
            val result = syncRepository.sync()
            _state.update { it.copy(isSyncing = false, syncFailed = result.isFailure) }
        }
    }

    private fun showContacts(contacts: List<Contact>, offline: Boolean) {
        _state.update {
            it.copy(
                isLoading = false,
                total = contacts.size,
                manual = contacts.count { c -> c.source == ContactSource.MANUAL },
                device = contacts.count { c -> c.source == ContactSource.DEVICE },
                recent = contacts.sortedByDescending { c -> c.createdAtMillis }.take(RECENT_COUNT),
                error = if (offline) it.error else null,
                isOffline = offline,
            )
        }
    }

    private companion object {
        const val TAG = "DashboardViewModel"
        const val RECENT_COUNT = 3
    }
}
