package com.grin.contactmanager.presentation.auth

import com.grin.contactmanager.domain.model.AuthError
import com.grin.contactmanager.utils.ValidationError
import android.content.ContextWrapper
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {
    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val repository = FakeAuthRepository()
    private val viewModel by lazy { LoginViewModel(repository, FakeSettingsRepository()) }

    @Test
    fun `empty form shows validation errors and does not call repository`() {
        viewModel.submit()

        val state = viewModel.state.value
        assertEquals(ValidationError.Empty, state.identifierError)
        assertEquals(ValidationError.Empty, state.passwordError)
        assertTrue(repository.loginCalls.isEmpty())
    }

    @Test
    fun `valid form logs in with the trimmed-identifier input and clears loading`() {
        viewModel.onIdentifierChange("john_doe")
        viewModel.onPasswordChange("secret")
        viewModel.submit()

        assertEquals(listOf("john_doe" to "secret"), repository.loginCalls)
        assertFalse(viewModel.state.value.isLoading)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `repository failure is exposed as a typed error`() {
        repository.result = Result.failure(AuthError.InvalidCredentials)
        viewModel.onIdentifierChange("john@example.com")
        viewModel.onPasswordChange("wrong")
        viewModel.submit()

        assertEquals(AuthError.InvalidCredentials, viewModel.state.value.error)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun `unexpected exceptions become Unknown`() {
        repository.result = Result.failure(IllegalStateException("boom"))
        viewModel.onIdentifierChange("john_doe")
        viewModel.onPasswordChange("x")
        viewModel.submit()

        assertEquals(AuthError.Unknown, viewModel.state.value.error)
    }

    @Test
    fun `editing a field clears its error`() {
        viewModel.submit()
        viewModel.onIdentifierChange("a")

        assertNull(viewModel.state.value.identifierError)
    }

    @Test
    fun `password visibility toggles`() {
        viewModel.togglePasswordVisibility()
        assertTrue(viewModel.state.value.isPasswordVisible)
    }

    @Test
    fun `guest sign in calls the repository`() {
        viewModel.continueAsGuest()

        assertEquals(1, repository.guestCalls)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun `cancelling the google sheet shows no error`() = runTest {
        repository.result = Result.failure(AuthError.Cancelled)
        viewModel.signInWithGoogle(ContextWrapper(null))

        assertEquals(1, repository.googleCalls)
        assertNull(viewModel.state.value.error)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun `google failure is surfaced`() = runTest {
        repository.result = Result.failure(AuthError.NoGoogleAccount)
        viewModel.signInWithGoogle(ContextWrapper(null))

        assertEquals(AuthError.NoGoogleAccount, viewModel.state.value.error)
    }
}
