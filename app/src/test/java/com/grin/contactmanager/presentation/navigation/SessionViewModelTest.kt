package com.grin.contactmanager.presentation.navigation

import com.grin.contactmanager.domain.model.AuthSession
import com.grin.contactmanager.domain.model.Role
import com.grin.contactmanager.domain.model.SessionCheck
import com.grin.contactmanager.presentation.admin.FakeUserRepository
import com.grin.contactmanager.presentation.admin.profile
import com.grin.contactmanager.presentation.auth.FakeAuthRepository
import com.grin.contactmanager.presentation.auth.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SessionViewModelTest {
    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val auth = FakeAuthRepository()
    private val users = FakeUserRepository()
    private val pushTokens = FakePushTokens()
    private val viewModel by lazy { SessionViewModel(auth, users, pushTokens) }
    private val session = AuthSession("u1", "u1@example.com", null, isAnonymous = false)

    @Test
    fun `signed out is Unauthenticated`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }
        assertEquals(SessionState.Unauthenticated, viewModel.state.value)
    }

    @Test
    fun `signed in user exposes the stored role`() = runTest {
        users.users.value = listOf(profile("u1", Role.ADMIN))
        auth.session.value = session
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }

        assertEquals(SessionState.Authenticated(session, Role.ADMIN), viewModel.state.value)
    }

    @Test
    fun `role stays loading until the profile exists`() = runTest {
        auth.session.value = session
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }
        assertEquals(SessionState.Loading, viewModel.state.value)

        users.users.value = listOf(profile("u1", Role.USER))
        assertEquals(SessionState.Authenticated(session, Role.USER), viewModel.state.value)
    }

    @Test
    fun `role changes apply live without signing in again`() = runTest {
        users.users.value = listOf(profile("u1", Role.ADMIN))
        auth.session.value = session
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }

        users.users.value = listOf(profile("u1", Role.USER))
        assertEquals(SessionState.Authenticated(session, Role.USER), viewModel.state.value)
    }

    @Test
    fun `logout returns to Unauthenticated`() = runTest {
        users.users.value = listOf(profile("u1", Role.USER))
        auth.session.value = session
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }

        viewModel.logout()
        assertEquals(SessionState.Unauthenticated, viewModel.state.value)
    }

    @Test
    fun `session is validated when a user appears`() = runTest {
        auth.session.value = session
        viewModel
        assertEquals(1, auth.validations)
    }

    @Test
    fun `the push token is registered once per sign-in`() = runTest {
        viewModel
        assertEquals(0, pushTokens.registrations)

        users.users.value = listOf(profile("u1", Role.USER))
        auth.session.value = session
        assertEquals(1, pushTokens.registrations)
    }

    @Test
    fun `the push token waits until the profile has been created`() = runTest {
        viewModel
        auth.session.value = session
        assertEquals(0, pushTokens.registrations)

        users.users.value = listOf(profile("u1", Role.USER))
        assertEquals(1, pushTokens.registrations)
    }

    @Test
    fun `a session restored at startup is checked for a missing profile`() = runTest {
        auth.session.value = session
        viewModel
        assertEquals(1, auth.profileChecks)
    }

    @Test
    fun `signing in or registering later does not trigger the startup profile check`() = runTest {
        viewModel
        auth.session.value = session
        assertEquals(0, auth.profileChecks)
    }

    @Test
    fun `revoked account is signed out and flagged as expired`() = runTest {
        auth.sessionCheck = SessionCheck.ENDED
        auth.session.value = session
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }

        assertEquals(true, viewModel.sessionExpired.value)
        assertEquals(SessionState.Unauthenticated, viewModel.state.value)
    }

    @Test
    fun `being offline keeps the session`() = runTest {
        auth.sessionCheck = SessionCheck.UNKNOWN
        users.users.value = listOf(profile("u1", Role.USER))
        auth.session.value = session
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }

        assertEquals(false, viewModel.sessionExpired.value)
        assertEquals(SessionState.Authenticated(session, Role.USER), viewModel.state.value)
    }

    @Test
    fun `revalidation is throttled`() = runTest {
        auth.session.value = session
        val vm = viewModel
        val base = System.currentTimeMillis() + 600_000L
        vm.revalidate(now = base)
        vm.revalidate(now = base + 500L)
        assertEquals(2, auth.validations) // one at sign-in, one at the first call; the second is skipped
        vm.revalidate(now = base + 100_000L)
        assertEquals(3, auth.validations)
    }

    @Test
    fun `expired flag clears at the next sign-in`() = runTest {
        auth.sessionCheck = SessionCheck.ENDED
        auth.session.value = session
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }
        assertEquals(true, viewModel.sessionExpired.value)

        auth.sessionCheck = SessionCheck.VALID
        auth.session.value = session
        assertEquals(false, viewModel.sessionExpired.value)
    }

    @Test
    fun `a disabled account is signed out`() = runTest {
        users.users.value = listOf(profile("u1", Role.USER).copy(disabled = true))
        auth.session.value = session
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }

        assertEquals(null, auth.session.value)
        assertEquals(SessionState.Unauthenticated, viewModel.state.value)
    }

    @Test
    fun `the same login leads an admin to the admin role and a user to the user role`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }
        users.users.value = listOf(profile("u1", Role.ADMIN))
        auth.session.value = session
        assertEquals(SessionState.Authenticated(session, Role.ADMIN), viewModel.state.value)

        auth.session.value = null
        users.users.value = listOf(profile("u2", Role.USER))
        val userSession = session.copy(uid = "u2")
        auth.session.value = userSession
        assertEquals(SessionState.Authenticated(userSession, Role.USER), viewModel.state.value)
    }

    private class FakePushTokens : com.grin.contactmanager.domain.repository.PushTokenRepository {
        var registrations = 0
        override suspend fun registerCurrentToken(): Result<Unit> {
            registrations++
            return Result.success(Unit)
        }
        override suspend fun register(token: String) = Result.success(Unit)
    }
}
