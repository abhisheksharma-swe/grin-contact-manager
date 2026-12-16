package com.grin.contactmanager.presentation.navigation

import com.grin.contactmanager.domain.model.AuthError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grin.contactmanager.domain.model.AuthSession
import com.grin.contactmanager.domain.model.Role
import com.grin.contactmanager.domain.repository.AuthRepository
import com.grin.contactmanager.domain.repository.UserRepository
import com.grin.contactmanager.domain.repository.PushTokenRepository
import com.grin.contactmanager.domain.model.SessionCheck
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface SessionState {
    /** Signed in, or restoring the session, but the role is not known yet. */
    data object Loading : SessionState
    data object Unauthenticated : SessionState
    data class Authenticated(val session: AuthSession, val role: Role) : SessionState
}

@HiltViewModel
class SessionViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val pushTokens: PushTokenRepository,
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<SessionState> = authRepository.authState
        .flatMapLatest { session ->
            if (session == null) flowOf(SessionState.Unauthenticated) else observeRole(session)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SessionState.Loading)

    private val _sessionExpired = MutableStateFlow(false)

    /** True after the server ended the session (account disabled, deleted or revoked); cleared at the next sign-in. */
    val sessionExpired: StateFlow<Boolean> = _sessionExpired.asStateFlow()

    private var lastCheckMillis = 0L

    init {
        // Only for a session restored at startup. During a registration the profile is
        // legitimately missing for a moment, and creating one then would make it fail.
        viewModelScope.launch {
            if (authRepository.authState.first() != null) {
                while (authRepository.ensureProfileExists().exceptionOrNull() == AuthError.Network) {
                    delay(PROFILE_RETRY_MS)
                }
            }
        }
        viewModelScope.launch {
            authRepository.authState.collectLatest { session ->
                if (session != null) {
                    _sessionExpired.value = false
                    lastCheckMillis = 0L
                    revalidate()
                    // The token is a field on the profile, and right after registering the profile
                    // doesn't exist yet. Done here because admins never open the user dashboard.
                    val profile = userRepository.observeProfile(session.uid)
                        .catch { Log.w(TAG, "No profile to store the push token on", it) }
                        .firstOrNull { it != null && !it.disabled }
                    if (profile != null) pushTokens.registerCurrentToken()
                }
            }
        }
    }

    /** Re-checks the account with the server, at most once a minute. Called on start and when the app returns to the foreground. */
    fun revalidate(now: Long = System.currentTimeMillis()) {
        if (now - lastCheckMillis < CHECK_INTERVAL_MS) return
        lastCheckMillis = now
        viewModelScope.launch {
            if (authRepository.validateSession() == SessionCheck.ENDED) _sessionExpired.value = true
        }
    }

    fun logout() = authRepository.logout()

    /** The role is read live, so a promotion or demotion applies without signing in again. */
    private fun observeRole(session: AuthSession): Flow<SessionState> =
        userRepository.observeProfile(session.uid)
            .map { profile ->
                when {
                    profile == null -> SessionState.Loading
                    profile.disabled -> {
                        _sessionExpired.value = true
                        authRepository.logout()
                        SessionState.Loading
                    }
                    else -> SessionState.Authenticated(session, profile.role)
                }
            }
            .catch { error ->
                // Failing to read the profile must never grant extra access: fall back to USER.
                Log.w(TAG, "Could not load profile; using least-privileged role", error)
                emit(SessionState.Authenticated(session, Role.USER))
            }

    private companion object {
        const val TAG = "SessionViewModel"
        const val STOP_TIMEOUT_MS = 5_000L
        const val PROFILE_RETRY_MS = 10_000L
        const val CHECK_INTERVAL_MS = 60_000L
    }
}
