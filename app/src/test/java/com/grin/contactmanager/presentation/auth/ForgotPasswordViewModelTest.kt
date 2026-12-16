package com.grin.contactmanager.presentation.auth

import com.grin.contactmanager.domain.model.AuthError
import com.grin.contactmanager.utils.ValidationError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ForgotPasswordViewModelTest {
    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val repository = FakeAuthRepository()
    private val viewModel = ForgotPasswordViewModel(repository)

    @Test
    fun `invalid email is rejected without a request`() {
        viewModel.onEmailChange("nope")
        viewModel.submit()

        assertEquals(ValidationError.InvalidEmail, viewModel.state.value.emailError)
        assertTrue(repository.resetEmails.isEmpty())
    }

    @Test
    fun `valid email sends reset and shows confirmation`() {
        viewModel.onEmailChange("john@example.com")
        viewModel.submit()

        assertEquals(listOf("john@example.com"), repository.resetEmails)
        assertTrue(viewModel.state.value.isSent)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun `failure is surfaced and not reported as sent`() {
        repository.result = Result.failure(AuthError.Network)
        viewModel.onEmailChange("john@example.com")
        viewModel.submit()

        assertEquals(AuthError.Network, viewModel.state.value.error)
        assertFalse(viewModel.state.value.isSent)
    }
}
