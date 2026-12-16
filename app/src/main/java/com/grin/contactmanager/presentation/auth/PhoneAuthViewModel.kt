package com.grin.contactmanager.presentation.auth

import androidx.lifecycle.SavedStateHandle
import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grin.contactmanager.domain.model.AuthError
import com.grin.contactmanager.domain.model.PhoneCodeResult
import com.grin.contactmanager.domain.repository.AuthRepository
import com.grin.contactmanager.utils.InputValidator
import com.grin.contactmanager.utils.ValidationError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class PhoneStep { EnterNumber, EnterCode }

data class PhoneAuthUiState(
    val phoneNumber: String = "",
    val code: String = "",
    val step: PhoneStep = PhoneStep.EnterNumber,
    val verificationId: String? = null,
    val isLoading: Boolean = false,
    val resendSecondsLeft: Int = 0,
    val phoneError: ValidationError? = null,
    val codeError: ValidationError? = null,
    val error: AuthError? = null,
)

@HiltViewModel
class PhoneAuthViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(restoredState())
    val state: StateFlow<PhoneAuthUiState> = _state.asStateFlow()

    private var countdownJob: Job? = null

    /** The user usually leaves the app to read the SMS, so a pending verification must survive process death. */
    private fun restoredState(): PhoneAuthUiState {
        val verificationId: String? = savedStateHandle[KEY_VERIFICATION_ID]
        return PhoneAuthUiState(
            phoneNumber = savedStateHandle[KEY_PHONE] ?: "",
            step = if (verificationId == null) PhoneStep.EnterNumber else PhoneStep.EnterCode,
            verificationId = verificationId,
        )
    }

    fun onPhoneChange(value: String) {
        savedStateHandle[KEY_PHONE] = value
        _state.update { it.copy(phoneNumber = value, phoneError = null, error = null) }
    }

    fun onCodeChange(value: String) {
        val digits = value.filter(Char::isDigit).take(InputValidator.VERIFICATION_CODE_LENGTH)
        _state.update { it.copy(code = digits, codeError = null, error = null) }
    }

    fun sendCode(activity: Activity) = requestCode(activity, isResend = false)

    fun resendCode(activity: Activity) {
        if (_state.value.resendSecondsLeft == 0) requestCode(activity, isResend = true)
    }

    fun verifyCode() {
        val current = _state.value
        val verificationId = current.verificationId
        if (current.isLoading || verificationId == null) return

        val codeError = InputValidator.verificationCode(current.code)
        if (codeError != null) {
            _state.update { it.copy(codeError = codeError) }
            return
        }

        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val result = authRepository.verifyPhoneCode(verificationId, current.code)
            _state.update { it.copy(isLoading = false, error = result.exceptionOrNull()?.asAuthError()) }
        }
    }

    fun changeNumber() {
        countdownJob?.cancel()
        savedStateHandle.remove<String>(KEY_VERIFICATION_ID)
        _state.update {
            it.copy(step = PhoneStep.EnterNumber, code = "", verificationId = null, resendSecondsLeft = 0, error = null)
        }
    }

    private fun requestCode(activity: Activity, isResend: Boolean) {
        val current = _state.value
        if (current.isLoading) return

        val phoneError = InputValidator.phoneNumber(current.phoneNumber)
        if (phoneError != null) {
            _state.update { it.copy(phoneError = phoneError) }
            return
        }

        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val number = InputValidator.normalizePhoneNumber(current.phoneNumber)
            authRepository.sendPhoneCode(number, activity, isResend)
                .onSuccess { result ->
                    when (result) {
                        is PhoneCodeResult.CodeSent -> {
                            savedStateHandle[KEY_VERIFICATION_ID] = result.verificationId
                            _state.update {
                                it.copy(
                                    isLoading = false,
                                    step = PhoneStep.EnterCode,
                                    verificationId = result.verificationId,
                                    code = "",
                                )
                            }
                            startResendCountdown()
                        }
                        PhoneCodeResult.SignedIn -> _state.update { it.copy(isLoading = false) }
                    }
                }
                .onFailure { error ->
                    _state.update { it.copy(isLoading = false, error = error.asAuthError()) }
                }
        }
    }

    private fun startResendCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            for (seconds in RESEND_COOLDOWN_SECONDS downTo 0) {
                _state.update { it.copy(resendSecondsLeft = seconds) }
                if (seconds > 0) delay(1_000)
            }
        }
    }

    companion object {
        const val RESEND_COOLDOWN_SECONDS = 30
        private const val KEY_PHONE = "phone_number"
        private const val KEY_VERIFICATION_ID = "verification_id"
    }
}
