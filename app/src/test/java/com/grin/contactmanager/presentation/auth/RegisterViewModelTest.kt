package com.grin.contactmanager.presentation.auth

import com.grin.contactmanager.domain.model.AuthError
import com.grin.contactmanager.utils.ValidationError
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class RegisterViewModelTest {
    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val repository = FakeAuthRepository()
    private val viewModel = RegisterViewModel(repository)

    private fun fillValidForm() {
        viewModel.onNameChange("John Doe")
        viewModel.onUsernameChange("john_doe")
        viewModel.onEmailChange("john@example.com")
        viewModel.onPasswordChange("password1")
        viewModel.onConfirmPasswordChange("password1")
    }

    @Test
    fun `invalid fields block registration`() {
        viewModel.onEmailChange("nope")
        viewModel.onPasswordChange("short")
        viewModel.submit()

        val state = viewModel.state.value
        assertEquals(ValidationError.Empty, state.nameError)
        assertEquals(ValidationError.Empty, state.usernameError)
        assertEquals(ValidationError.InvalidEmail, state.emailError)
        assertEquals(ValidationError.PasswordTooShort, state.passwordError)
        assertEquals(0, repository.registerCalls)
    }

    @Test
    fun `valid form registers once`() {
        fillValidForm()
        viewModel.submit()

        assertEquals(1, repository.registerCalls)
        assertEquals(null, viewModel.state.value.error)
    }

    @Test
    fun `username taken is surfaced`() {
        repository.result = Result.failure(AuthError.UsernameTaken)
        fillValidForm()
        viewModel.submit()

        assertEquals(AuthError.UsernameTaken, viewModel.state.value.error)
    }

    @Test
    fun `mismatched passwords are not submitted`() {
        viewModel.onNameChange("Asha")
        viewModel.onUsernameChange("asha")
        viewModel.onEmailChange("asha@example.com")
        viewModel.onPasswordChange("password1")
        viewModel.onConfirmPasswordChange("password2")
        viewModel.submit()

        org.junit.Assert.assertEquals(
            com.grin.contactmanager.utils.ValidationError.PasswordsDoNotMatch,
            viewModel.state.value.confirmPasswordError,
        )
        org.junit.Assert.assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun `a name longer than the rules allow is not submitted`() {
        fillValidForm()
        viewModel.onNameChange("a".repeat(101))
        viewModel.submit()

        assertEquals(ValidationError.NameTooLong, viewModel.state.value.nameError)
        assertEquals(0, repository.registerCalls)
    }
}
