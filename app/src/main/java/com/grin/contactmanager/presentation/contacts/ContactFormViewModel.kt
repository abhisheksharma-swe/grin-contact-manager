package com.grin.contactmanager.presentation.contacts

import kotlin.coroutines.cancellation.CancellationException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grin.contactmanager.domain.model.ContactDraft
import com.grin.contactmanager.domain.model.ContactError
import com.grin.contactmanager.domain.model.ContactSource
import com.grin.contactmanager.domain.repository.ContactRepository
import com.grin.contactmanager.utils.InputValidator
import com.grin.contactmanager.utils.PhoneNormalizer
import com.grin.contactmanager.utils.ValidationError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ContactFormUiState(
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    /** The edit changed the phone number, which is the contact's id. */
    val idChanged: Boolean = false,
    val name: String = "",
    val phoneNumber: String = "",
    val email: String = "",
    val source: ContactSource = ContactSource.MANUAL,
    val nameError: ValidationError? = null,
    val phoneError: ValidationError? = null,
    val emailError: ValidationError? = null,
    val error: ContactError? = null,
    /** What the fields held when the form opened; used to detect unsaved changes. */
    val original: ContactDraft = ContactDraft("", "", null),
) {
    val hasUnsavedChanges: Boolean
        get() = !isSaved && !isLoading &&
            (name != original.name || phoneNumber != original.phoneNumber || email != original.email.orEmpty() || source != original.source)
}

/** Shared by Add and Edit; editing is detected from the presence of the `contactId` argument. */
@HiltViewModel
class ContactFormViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val contactRepository: ContactRepository,
) : ViewModel() {

    private val contactId: String? = savedStateHandle[ContactDetailViewModel.ARG_CONTACT_ID]

    private val _state = MutableStateFlow(
        ContactFormUiState(isEditing = contactId != null, isLoading = contactId != null).withSavedInput(),
    )
    val state: StateFlow<ContactFormUiState> = _state.asStateFlow()

    init {
        if (contactId != null) loadContact(contactId)
    }

    fun onNameChange(value: String) {
        savedStateHandle[KEY_NAME] = value
        _state.update { it.copy(name = value, nameError = null, error = null) }
    }

    fun onPhoneChange(value: String) {
        savedStateHandle[KEY_PHONE] = value
        _state.update { it.copy(phoneNumber = value, phoneError = null, error = null) }
    }

    fun onEmailChange(value: String) {
        savedStateHandle[KEY_EMAIL] = value
        _state.update { it.copy(email = value, emailError = null, error = null) }
    }

    fun onSourceChange(value: ContactSource) {
        savedStateHandle[KEY_SOURCE] = value.name
        _state.update { it.copy(source = value) }
    }

    /** Overlays whatever the user had typed before the process was killed. */
    private fun ContactFormUiState.withSavedInput() = copy(
        name = savedStateHandle[KEY_NAME] ?: name,
        phoneNumber = savedStateHandle[KEY_PHONE] ?: phoneNumber,
        email = savedStateHandle[KEY_EMAIL] ?: email,
        source = savedStateHandle.get<String>(KEY_SOURCE)?.let(ContactSource::valueOf) ?: source,
    )

    fun save() {
        val current = _state.value
        if (current.isSaving || current.isLoading) return

        val nameError = InputValidator.name(current.name)
        val phoneError = InputValidator.contactPhone(current.phoneNumber)
        val emailError = InputValidator.optionalEmail(current.email)
        if (nameError != null || phoneError != null || emailError != null) {
            _state.update { it.copy(nameError = nameError, phoneError = phoneError, emailError = emailError) }
            return
        }

        val draft = ContactDraft(
            name = current.name,
            phoneNumber = current.phoneNumber,
            email = current.email.ifBlank { null },
            source = current.source,
        )
        _state.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            val result = if (contactId == null) {
                contactRepository.addContact(draft).map { }
            } else {
                contactRepository.updateContact(contactId, draft)
            }
            _state.update {
                it.copy(
                    isSaving = false,
                    isSaved = result.isSuccess,
                    idChanged = contactId != null && !contactId.isSameNumberAs(draft.phoneNumber),
                    error = result.exceptionOrNull()?.asContactError(),
                )
            }
        }
    }

    private fun String.isSameNumberAs(phoneNumber: String): Boolean {
        val normalized = PhoneNormalizer.normalize(phoneNumber) ?: return false
        return this == normalized || this in PhoneNormalizer.legacyKeys(normalized)
    }

    private fun loadContact(id: String) {
        viewModelScope.launch {
            val contact = try {
                contactRepository.observeContact(id).first()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.asContactError()) }
                return@launch
            }
            if (contact == null) {
                _state.update { it.copy(isLoading = false, error = ContactError.NotFound) }
            } else {
                _state.update {
                    it.copy(
                        isLoading = false,
                        name = contact.name,
                        phoneNumber = contact.phoneNumber,
                        email = contact.email.orEmpty(),
                        source = contact.source,
                        original = ContactDraft(contact.name, contact.phoneNumber, contact.email, contact.source),
                    ).withSavedInput()
                }
            }
        }
    }

    private companion object {
        const val KEY_NAME = "form_name"
        const val KEY_PHONE = "form_phone"
        const val KEY_EMAIL = "form_email"
        const val KEY_SOURCE = "form_source"
    }
}
