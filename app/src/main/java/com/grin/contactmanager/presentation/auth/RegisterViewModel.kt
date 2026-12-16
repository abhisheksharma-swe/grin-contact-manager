package com.grin.contactmanager.presentation.auth

import android.content.Context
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

data class RegisterUiState(
    val name: String = "",
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val nameError: ValidationError? = null,
    val usernameError: ValidationError? = null,
    val emailError: ValidationError? = null,
    val passwordError: ValidationError? = null,
    val confirmPasswordError: ValidationError? = null,
    val error: AuthError? = null,
)

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(RegisterUiState())
    val state: StateFlow<RegisterUiState> = _state.asStateFlow()

    fun onNameChange(value: String) =
        _state.update { it.copy(name = value, nameError = null, error = null) }

    fun onUsernameChange(value: String) =
        _state.update { it.copy(username = value, usernameError = null, error = null) }

    fun onEmailChange(value: String) =
        _state.update { it.copy(email = value, emailError = null, error = null) }

    fun onPasswordChange(value: String) =
        _state.update { it.copy(password = value, passwordError = null, error = null) }

    fun onConfirmPasswordChange(value: String) =
        _state.update { it.copy(confirmPassword = value, confirmPasswordError = null, error = null) }

    fun signInWithGoogle(activityContext: Context) {
        if (_state.value.isLoading) return
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val error = authRepository.signInWithGoogle(activityContext).exceptionOrNull()?.asAuthError()
            _state.update { it.copy(isLoading = false, error = error?.takeIf { e -> e != AuthError.Cancelled }) }
        }
    }

    fun togglePasswordVisibility() =
        _state.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }

    fun submit() {
        val current = _state.value
        if (current.isLoading) return

        val nameError = InputValidator.name(current.name)
        val usernameError = InputValidator.username(current.username)
        val emailError = InputValidator.email(current.email)
        val passwordError = InputValidator.newPassword(current.password)
        val confirmPasswordError = when {
            current.confirmPassword.isEmpty() -> ValidationError.Empty
            current.confirmPassword != current.password -> ValidationError.PasswordsDoNotMatch
            else -> null
        }
        if (listOf(nameError, usernameError, emailError, passwordError, confirmPasswordError).any { it != null }) {
            _state.update {
                it.copy(
                    nameError = nameError,
                    usernameError = usernameError,
                    emailError = emailError,
                    passwordError = passwordError,
                    confirmPasswordError = confirmPasswordError,
                )
            }
            return
        }

        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val result = authRepository.register(
                name = current.name,
                username = current.username,
                email = current.email,
                password = current.password,
            )
            _state.update {
                it.copy(isLoading = false, error = result.exceptionOrNull()?.asAuthError())
            }
        }
    }
}
