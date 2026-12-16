package com.grin.contactmanager.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grin.contactmanager.domain.model.AuthError
import com.grin.contactmanager.domain.repository.AuthRepository
import com.grin.contactmanager.utils.InputValidator
import com.grin.contactmanager.utils.ValidationError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ForgotPasswordUiState(
    val email: String = "",
    val isLoading: Boolean = false,
    val isSent: Boolean = false,
    val emailError: ValidationError? = null,
    val error: AuthError? = null,
)

@HiltViewModel
class ForgotPasswordViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ForgotPasswordUiState())
    val state: StateFlow<ForgotPasswordUiState> = _state.asStateFlow()

    fun onEmailChange(value: String) =
        _state.update { it.copy(email = value, emailError = null, error = null, isSent = false) }

    fun submit() {
        val current = _state.value
        if (current.isLoading) return

        val emailError = InputValidator.email(current.email)
        if (emailError != null) {
            _state.update { it.copy(emailError = emailError) }
            return
        }

        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val result = authRepository.sendPasswordReset(current.email)
            _state.update {
                it.copy(
                    isLoading = false,
                    isSent = result.isSuccess,
                    error = result.exceptionOrNull()?.asAuthError(),
                )
            }
        }
    }
}
