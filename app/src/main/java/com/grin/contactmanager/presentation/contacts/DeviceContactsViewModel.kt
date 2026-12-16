package com.grin.contactmanager.presentation.contacts

import kotlin.coroutines.cancellation.CancellationException
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grin.contactmanager.domain.model.ContactDraft
import com.grin.contactmanager.domain.model.ContactSource
import com.grin.contactmanager.domain.model.DeviceContact
import com.grin.contactmanager.domain.model.ImportResult
import com.grin.contactmanager.domain.repository.ContactRepository
import com.grin.contactmanager.domain.repository.DeviceContactRepository
import com.grin.contactmanager.utils.PhoneNormalizer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class DeviceAccess {
    /** The user has not been asked yet; the rationale is shown first. */
    NEEDS_CONSENT,
    GRANTED,
    DENIED,
}

enum class DeviceFilter {
    ALL, NOT_ADDED, ADDED;

    fun matches(item: DeviceContactItem): Boolean = when (this) {
        ALL -> true
        NOT_ADDED -> !item.alreadyAdded
        ADDED -> item.alreadyAdded
    }
}

data class DeviceContactItem(val contact: DeviceContact, val key: String, val alreadyAdded: Boolean)

data class DeviceContactsUiState(
    val access: DeviceAccess = DeviceAccess.NEEDS_CONSENT,
    val isLoading: Boolean = false,
    val loadFailed: Boolean = false,
    val items: List<DeviceContactItem> = emptyList(),
    val query: String = "",
    val filter: DeviceFilter = DeviceFilter.ALL,
    val selected: Set<String> = emptySet(),
    val isImporting: Boolean = false,
    val result: ImportResult? = null,
) {
    val visibleItems: List<DeviceContactItem>
        get() = items.filter(filter::matches).let { filtered ->
            if (query.isBlank()) return@let filtered
            val q = query.trim()
            val digits = q.filter(Char::isDigit)
            filtered.filter {
                it.contact.name.contains(q, ignoreCase = true) ||
                    (digits.isNotEmpty() && it.contact.phoneNumber.filter(Char::isDigit).contains(digits))
            }
        }
}

@HiltViewModel
class DeviceContactsViewModel @Inject constructor(
    private val deviceContacts: DeviceContactRepository,
    private val contactRepository: ContactRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(DeviceContactsUiState())
    val state: StateFlow<DeviceContactsUiState> = _state.asStateFlow()

    private var existing: Set<String> = emptySet()

    init {
        contactRepository.observeContacts()
            .onEach { contacts ->
                existing = contacts.mapTo(HashSet()) { PhoneNormalizer.normalize(it.id) ?: it.id }
                _state.update { s ->
                    s.copy(
                        items = s.items.map { it.copy(alreadyAdded = it.key in existing) },
                        selected = s.selected - existing,
                    )
                }
            }
            .catch { error ->
                // The list screen reports this; here duplicates are still skipped on import.
                Log.w("DeviceContacts", "Could not observe existing contacts", error)
            }
            .launchIn(viewModelScope)
    }

    /** Called with the current permission state on entry, and again with the system dialog's answer. */
    fun onPermissionResult(granted: Boolean) {
        if (!granted) {
            _state.update { it.copy(access = DeviceAccess.DENIED) }
            return
        }
        val current = _state.value
        if (current.access == DeviceAccess.GRANTED && (current.isLoading || current.items.isNotEmpty())) return
        _state.update { it.copy(access = DeviceAccess.GRANTED) }
        load()
    }

    fun load() {
        _state.update { it.copy(isLoading = true, loadFailed = false) }
        viewModelScope.launch {
            val items = try {
                deviceContacts.readContacts().mapNotNull { c ->
                    PhoneNormalizer.normalize(c.phoneNumber)?.let { DeviceContactItem(c, it, it in existing) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("DeviceContacts", "Reading device contacts failed", e)
                _state.update { it.copy(isLoading = false, loadFailed = true, access = if (e is SecurityException) DeviceAccess.DENIED else it.access) }
                return@launch
            }
            _state.update { it.copy(isLoading = false, items = items) }
        }
    }

    fun onQueryChange(query: String) = _state.update { it.copy(query = query) }

    fun onFilterChange(filter: DeviceFilter) = _state.update { it.copy(filter = filter) }

    fun toggle(item: DeviceContactItem) {
        if (item.alreadyAdded) return
        _state.update { s -> s.copy(selected = if (item.key in s.selected) s.selected - item.key else s.selected + item.key) }
    }

    fun selectAllVisible() = _state.update { s ->
        s.copy(selected = s.selected + s.visibleItems.filterNot { it.alreadyAdded }.map { it.key })
    }

    fun clearSelection() = _state.update { it.copy(selected = emptySet()) }

    fun importSelected() {
        val current = _state.value
        if (current.isImporting || current.selected.isEmpty()) return
        val drafts = current.items.filter { it.key in current.selected && !it.alreadyAdded }.map {
            ContactDraft(it.contact.name, it.contact.phoneNumber, null, ContactSource.DEVICE)
        }
        _state.update { it.copy(isImporting = true) }
        viewModelScope.launch {
            val result = contactRepository.importContacts(drafts)
            _state.update { it.copy(isImporting = false, result = result, selected = emptySet()) }
        }
    }

    fun resultShown() = _state.update { it.copy(result = null) }
}
