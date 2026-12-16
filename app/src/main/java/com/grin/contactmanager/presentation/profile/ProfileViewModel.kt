package com.grin.contactmanager.presentation.profile

import com.grin.contactmanager.presentation.auth.asAuthError
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grin.contactmanager.domain.model.AuthError
import com.grin.contactmanager.domain.model.AuthSession
import com.grin.contactmanager.domain.model.UserProfile
import com.grin.contactmanager.domain.repository.AuthRepository
import com.grin.contactmanager.domain.repository.UserRepository
import com.grin.contactmanager.utils.InputValidator
import com.grin.contactmanager.utils.ValidationError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The editable part of a profile. Keys match the Firestore fields the security rules allow. */
enum class ProfileField(val key: String, val maxLength: Int) {
    NAME("name", InputValidator.MAX_NAME_LENGTH),
    PHONE("contactPhone", 40),
    CITY("city", 80),
    BIO("bio", 300),
    JOB_TITLE("jobTitle", 80),
    COMPANY("company", 80);

    fun valueIn(profile: UserProfile?): String = when (this) {
        NAME -> profile?.name
        PHONE -> profile?.contactPhone
        CITY -> profile?.city
        BIO -> profile?.bio
        JOB_TITLE -> profile?.jobTitle
        COMPANY -> profile?.company
    }.orEmpty()
}

data class ProfileUiState(
    val session: AuthSession? = null,
    val profile: UserProfile? = null,
    /** Only the fields the user has typed into; everything else follows the stored profile. */
    val edits: Map<ProfileField, String> = emptyMap(),
    val nameError: ValidationError? = null,
    val phoneError: ValidationError? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val error: AuthError? = null,
) {
    val firstName: String? get() = profile?.name?.trim()?.substringBefore(' ')?.takeIf { it.isNotEmpty() }

    fun value(field: ProfileField): String = edits[field] ?: field.valueIn(profile)

    /** Trimmed values that differ from what is stored. */
    val changes: Map<ProfileField, String>
        get() = edits.mapValues { it.value.trim() }.filter { (field, value) -> value != field.valueIn(profile) }

    val hasUnsavedChanges: Boolean get() = !isSaved && changes.isNotEmpty()
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProfileViewModel @Inject constructor(
    authRepository: AuthRepository,
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    init {
        authRepository.authState
            .flatMapLatest { session ->
                val profile = if (session == null) {
                    flowOf<UserProfile?>(null)
                } else {
                    userRepository.observeProfile(session.uid).catch { error ->
                        Log.w(TAG, "Could not load profile", error)
                        emit(null)
                    }
                }
                combine(flowOf(session), profile) { s, p -> s to p }
            }
            .onEach { (session, profile) -> _state.update { it.copy(session = session, profile = profile) } }
            .launchIn(viewModelScope)
    }

    fun onFieldChange(field: ProfileField, value: String) {
        _state.update {
            it.copy(
                edits = it.edits + (field to value.take(field.maxLength)),
                nameError = if (field == ProfileField.NAME) null else it.nameError,
                phoneError = if (field == ProfileField.PHONE) null else it.phoneError,
                error = null,
            )
        }
    }

    fun save() {
        val current = _state.value
        val uid = current.session?.uid ?: return
        // Without the stored profile there is nothing safe to compare the form against.
        if (current.isSaving || current.profile == null) return

        val nameError = InputValidator.name(current.value(ProfileField.NAME))
        val phone = current.value(ProfileField.PHONE)
        val phoneError = if (phone.isBlank()) null else InputValidator.contactPhone(phone)
        if (nameError != null || phoneError != null) {
            _state.update { it.copy(nameError = nameError, phoneError = phoneError) }
            return
        }

        val changes = current.changes
        if (changes.isEmpty()) {
            _state.update { it.copy(isSaved = true) }
            return
        }
        _state.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            val result = userRepository.updateProfile(uid, changes.mapKeys { it.key.key })
            _state.update {
                it.copy(isSaving = false, isSaved = result.isSuccess, error = result.exceptionOrNull()?.asAuthError())
            }
        }
    }

    private companion object {
        const val TAG = "ProfileViewModel"
    }
}
