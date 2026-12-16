package com.grin.contactmanager.presentation.contacts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grin.contactmanager.domain.model.Contact
import com.grin.contactmanager.domain.model.ContactError
import com.grin.contactmanager.domain.repository.ContactRepository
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

data class ContactDetailUiState(
    val isLoading: Boolean = true,
    val contact: Contact? = null,
    val isNotFound: Boolean = false,
    val showDeleteConfirmation: Boolean = false,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false,
    val error: ContactError? = null,
)

@HiltViewModel
class ContactDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val contactRepository: ContactRepository,
) : ViewModel() {

    private val contactId: String = checkNotNull(savedStateHandle[ARG_CONTACT_ID])

    private val _state = MutableStateFlow(ContactDetailUiState())
    val state: StateFlow<ContactDetailUiState> = _state.asStateFlow()

    init {
        contactRepository.observeContact(contactId)
            .onEach { contact ->
                // A null after the user confirmed deletion is expected, not an error.
                _state.update {
                    it.copy(
                        isLoading = false,
                        contact = contact ?: it.contact,
                        isNotFound = contact == null && !it.isDeleting && !it.isDeleted,
                    )
                }
            }
            .catch { error -> _state.update { it.copy(isLoading = false, error = error.asContactError()) } }
            .launchIn(viewModelScope)
    }

    fun toggleFavorite() {
        val contact = _state.value.contact ?: return
        viewModelScope.launch {
            contactRepository.setFavorite(contact.id, !contact.favorite).onFailure { error ->
                _state.update { it.copy(error = error.asContactError()) }
            }
        }
    }

    fun requestDelete() = _state.update { it.copy(showDeleteConfirmation = true) }

    fun dismissDelete() = _state.update { it.copy(showDeleteConfirmation = false) }

    fun confirmDelete() {
        if (_state.value.isDeleting) return
        _state.update { it.copy(showDeleteConfirmation = false, isDeleting = true, error = null) }
        viewModelScope.launch {
            val result = contactRepository.deleteContact(contactId)
            _state.update {
                it.copy(
                    isDeleting = false,
                    isDeleted = result.isSuccess,
                    error = result.exceptionOrNull()?.asContactError(),
                )
            }
        }
    }

    companion object {
        const val ARG_CONTACT_ID = "contactId"
    }
}
