package com.grin.contactmanager.presentation.auth

import androidx.lifecycle.SavedStateHandle
import android.app.Activity
import com.grin.contactmanager.domain.model.AuthError
import com.grin.contactmanager.domain.model.PhoneCodeResult
import com.grin.contactmanager.utils.ValidationError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PhoneAuthViewModelTest {
    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val repository = FakeAuthRepository()
    private val savedState = SavedStateHandle()
    private val viewModel = PhoneAuthViewModel(savedState, repository)
    private val activity = Activity()

    @Test
    fun `invalid number is rejected without a request`() {
        viewModel.onPhoneChange("12345")
        viewModel.sendCode(activity)

        assertEquals(ValidationError.InvalidPhoneNumber, viewModel.state.value.phoneError)
        assertEquals(0, repository.phoneRequests.size)
    }

    @Test
    fun `sending a code normalizes the number and moves to the code step`() {
        viewModel.onPhoneChange("+91 (98765) 43210")
        viewModel.sendCode(activity)

        assertEquals(listOf("+919876543210" to false), repository.phoneRequests)
        assertEquals(PhoneStep.EnterCode, viewModel.state.value.step)
        assertEquals("verification-id", viewModel.state.value.verificationId)
    }

    @Test
    fun `code input keeps digits only and caps length`() {
        viewModel.onCodeChange("12a3 4567890")
        assertEquals("123456", viewModel.state.value.code)
    }

    @Test
    fun `verify submits the code with the verification id`() {
        viewModel.onPhoneChange("+919876543210")
        viewModel.sendCode(activity)
        viewModel.onCodeChange("123456")
        viewModel.verifyCode()

        assertEquals(listOf("verification-id" to "123456"), repository.verifiedCodes)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `short code is rejected`() {
        viewModel.onPhoneChange("+919876543210")
        viewModel.sendCode(activity)
        viewModel.onCodeChange("123")
        viewModel.verifyCode()

        assertEquals(ValidationError.InvalidVerificationCode, viewModel.state.value.codeError)
        assertEquals(0, repository.verifiedCodes.size)
    }

    @Test
    fun `wrong code is surfaced as a typed error`() {
        viewModel.onPhoneChange("+919876543210")
        viewModel.sendCode(activity)
        repository.result = Result.failure(AuthError.InvalidVerificationCode)
        viewModel.onCodeChange("000000")
        viewModel.verifyCode()

        assertEquals(AuthError.InvalidVerificationCode, viewModel.state.value.error)
    }

    @Test
    fun `send failure stays on the number step`() {
        repository.phoneCodeResult = Result.failure(AuthError.TooManyRequests)
        viewModel.onPhoneChange("+919876543210")
        viewModel.sendCode(activity)

        assertEquals(PhoneStep.EnterNumber, viewModel.state.value.step)
        assertEquals(AuthError.TooManyRequests, viewModel.state.value.error)
    }

    @Test
    fun `instant verification needs no code step`() {
        repository.phoneCodeResult = Result.success(PhoneCodeResult.SignedIn)
        viewModel.onPhoneChange("+919876543210")
        viewModel.sendCode(activity)

        assertEquals(PhoneStep.EnterNumber, viewModel.state.value.step)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `change number returns to the first step`() {
        viewModel.onPhoneChange("+919876543210")
        viewModel.sendCode(activity)
        viewModel.changeNumber()

        assertEquals(PhoneStep.EnterNumber, viewModel.state.value.step)
        assertNull(viewModel.state.value.verificationId)
    }

    @Test
    fun `a pending verification survives process recreation`() {
        viewModel.onPhoneChange("+919876543210")
        viewModel.sendCode(activity)

        val restored = PhoneAuthViewModel(savedState, repository).state.value
        assertEquals(PhoneStep.EnterCode, restored.step)
        assertEquals("verification-id", restored.verificationId)
        assertEquals("+919876543210", restored.phoneNumber)
    }

    @Test
    fun `changing the number discards the saved verification`() {
        viewModel.onPhoneChange("+919876543210")
        viewModel.sendCode(activity)
        viewModel.changeNumber()

        val restored = PhoneAuthViewModel(savedState, repository).state.value
        assertEquals(PhoneStep.EnterNumber, restored.step)
        assertNull(restored.verificationId)
    }
}
