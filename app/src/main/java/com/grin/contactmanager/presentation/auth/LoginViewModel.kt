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
import kotlinx.coroutines.flow.first
import com.grin.contactmanager.domain.repository.SettingsRepository
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

data class LoginUiState(
    val identifier: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val identifierError: ValidationError? = null,
    val passwordError: ValidationError? = null,
    val error: AuthError? = null,
    val rememberMe: Boolean = false,
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val remembered = settingsRepository.settings.first().rememberedIdentifier ?: return@launch
            _state.update { if (it.identifier.isEmpty()) it.copy(identifier = remembered, rememberMe = true) else it }
        }
    }

    fun onRememberMeChange(value: Boolean) = _state.update { it.copy(rememberMe = value) }

    fun onIdentifierChange(value: String) =
        _state.update { it.copy(identifier = value, identifierError = null, error = null) }

    fun onPasswordChange(value: String) =
        _state.update { it.copy(password = value, passwordError = null, error = null) }

    fun togglePasswordVisibility() =
        _state.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }

    fun submit() {
        val current = _state.value
        if (current.isLoading) return

        val identifierError = InputValidator.loginIdentifier(current.identifier)
        val passwordError = InputValidator.existingPassword(current.password)
        if (identifierError != null || passwordError != null) {
            _state.update { it.copy(identifierError = identifierError, passwordError = passwordError) }
            return
        }

        viewModelScope.launch {
            // Stored before signing in: a successful sign-in navigates away and cancels this scope.
            settingsRepository.setRememberedIdentifier(current.identifier.trim().takeIf { current.rememberMe })
            runAuthAction { authRepository.login(current.identifier, current.password) }
        }
    }

    fun continueAsGuest() {
        viewModelScope.launch { runAuthAction { authRepository.signInAnonymously() } }
    }

    fun signInWithGoogle(activityContext: Context) {
        viewModelScope.launch { runAuthAction { authRepository.signInWithGoogle(activityContext) } }
    }

    private suspend fun runAuthAction(action: suspend () -> Result<Unit>) {
        if (_state.value.isLoading) return
        _state.update { it.copy(isLoading = true, error = null) }
        try {
            val error = action().exceptionOrNull()?.asAuthError()
            _state.update { it.copy(isLoading = false, error = error.takeUnless { e -> e == AuthError.Cancelled }) }
        } catch (e: CancellationException) {
            _state.update { it.copy(isLoading = false) }
            throw e
        }
    }
}

internal fun Throwable.asAuthError(): AuthError = this as? AuthError ?: AuthError.Unknown
