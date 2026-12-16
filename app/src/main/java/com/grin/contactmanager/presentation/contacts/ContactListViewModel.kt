package com.grin.contactmanager.presentation.contacts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grin.contactmanager.domain.ContactSearch
import com.grin.contactmanager.domain.model.Contact
import com.grin.contactmanager.domain.model.ContactError
import com.grin.contactmanager.domain.model.ContactFilter
import com.grin.contactmanager.domain.model.ContactSort
import com.grin.contactmanager.domain.repository.ContactRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ContactMessage {
    data class Deleted(val name: String) : ContactMessage
    data class Failed(val error: ContactError) : ContactMessage
}

data class ContactListUiState(
    val isLoading: Boolean = true,
    val allContacts: List<Contact> = emptyList(),
    val visibleContacts: List<Contact> = emptyList(),
    val query: String = "",
    val filter: ContactFilter = ContactFilter.ALL,
    val sort: ContactSort = ContactSort.NAME,
    val pendingDelete: Contact? = null,
    val isDeleting: Boolean = false,
    val message: ContactMessage? = null,
    val error: ContactError? = null,
) {
    val hasActiveSearch: Boolean get() = query.isNotBlank() || filter != ContactFilter.ALL
}

@HiltViewModel
class ContactListViewModel @Inject constructor(
    private val contactRepository: ContactRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ContactListUiState())
    val state: StateFlow<ContactListUiState> = _state.asStateFlow()

    private var observeJob: Job? = null

    init {
        observeContacts()
    }

    fun retry() {
        _state.update { it.copy(isLoading = true, error = null) }
        observeContacts()
    }

    fun onQueryChange(query: String) = update { it.copy(query = query) }

    fun onFilterChange(filter: ContactFilter) = update { it.copy(filter = filter) }

    fun onSortChange(sort: ContactSort) = update { it.copy(sort = sort) }

    fun toggleFavorite(contact: Contact) {
        viewModelScope.launch {
            contactRepository.setFavorite(contact.id, !contact.favorite).onFailure { error ->
                _state.update { it.copy(message = ContactMessage.Failed(error.asContactError())) }
            }
        }
    }

    fun requestDelete(contact: Contact) = _state.update { it.copy(pendingDelete = contact) }

    fun dismissDelete() = _state.update { it.copy(pendingDelete = null) }

    fun confirmDelete() {
        val contact = _state.value.pendingDelete ?: return
        if (_state.value.isDeleting) return

        _state.update { it.copy(isDeleting = true, pendingDelete = null) }
        viewModelScope.launch {
            val message = contactRepository.deleteContact(contact.id).fold(
                onSuccess = { ContactMessage.Deleted(contact.name) },
                onFailure = { ContactMessage.Failed(it.asContactError()) },
            )
            _state.update { it.copy(isDeleting = false, message = message) }
        }
    }

    fun messageShown() = _state.update { it.copy(message = null) }

    private fun observeContacts() {
        observeJob?.cancel()
        observeJob = contactRepository.observeContacts()
            .onEach { contacts -> update { it.copy(isLoading = false, allContacts = contacts, error = null) } }
            .catch { error -> _state.update { it.copy(isLoading = false, error = error.asContactError()) } }
            .launchIn(viewModelScope)
    }

    /** Applies [change] and recomputes the visible list so the UI never filters on its own. */
    private fun update(change: (ContactListUiState) -> ContactListUiState) {
        _state.update { current ->
            val next = change(current)
            next.copy(visibleContacts = ContactSearch.apply(next.allContacts, next.query, next.filter, next.sort))
        }
    }
}

internal fun Throwable.asContactError(): ContactError = this as? ContactError ?: ContactError.Unknown
