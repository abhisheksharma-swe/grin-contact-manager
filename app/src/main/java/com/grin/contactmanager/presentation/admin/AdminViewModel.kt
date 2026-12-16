package com.grin.contactmanager.presentation.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grin.contactmanager.domain.model.AdminData
import com.grin.contactmanager.domain.model.AuthError
import com.grin.contactmanager.domain.model.Role
import com.grin.contactmanager.domain.model.UserProfile
import com.grin.contactmanager.domain.repository.AdminRepository
import com.grin.contactmanager.domain.repository.AuthRepository
import com.grin.contactmanager.presentation.auth.asAuthError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface PendingAdminAction {
    val user: UserProfile

    data class ChangeRole(override val user: UserProfile, val newRole: Role) : PendingAdminAction
    data class ChangeDisabled(override val user: UserProfile, val disabled: Boolean) : PendingAdminAction
}

data class AdminUiState(
    val isLoading: Boolean = true,
    val data: AdminData = AdminData(),
    val currentUid: String? = null,
    val pending: PendingAdminAction? = null,
    val isUpdating: Boolean = false,
    val error: AuthError? = null,
    val actionError: AuthError? = null,
    /** The change that just succeeded, until the UI has told the admin about it. */
    val completed: PendingAdminAction? = null,
) {
    val me: UserProfile? get() = data.users.firstOrNull { it.uid == currentUid }
}

/** One view model for the whole admin experience, so all of its screens share the same listeners. */
@HiltViewModel
class AdminViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val adminRepository: AdminRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AdminUiState())
    val state: StateFlow<AdminUiState> = _state.asStateFlow()

    private var job: Job? = null

    init {
        observe()
    }

    fun retry() = observe()

    private fun observe() {
        job?.cancel()
        _state.update { it.copy(isLoading = true, error = null) }
        job = combine(authRepository.authState, adminRepository.observeData()) { session, data -> session?.uid to data }
            .onEach { (uid, data) -> _state.update { it.copy(isLoading = false, currentUid = uid, data = data, error = null) } }
            .catch { error -> _state.update { it.copy(isLoading = false, error = error.asAuthError()) } }
            .launchIn(viewModelScope)
    }

    fun requestRoleChange(user: UserProfile, newRole: Role) {
        if (!canManage(user) || user.role == newRole) return
        // A switched-off account must be enabled first; it should not quietly gain admin rights.
        if (newRole == Role.ADMIN && user.disabled) return
        _state.update { it.copy(pending = PendingAdminAction.ChangeRole(user, newRole)) }
    }

    fun requestDisabledChange(user: UserProfile, disabled: Boolean) {
        if (!canManage(user) || user.disabled == disabled) return
        _state.update { it.copy(pending = PendingAdminAction.ChangeDisabled(user, disabled)) }
    }

    /** Never your own account: an admin must not be able to demote or lock themselves out. */
    private fun canManage(user: UserProfile): Boolean {
        val me = _state.value.me ?: return false
        return me.role.canManageUsers && user.uid != me.uid
    }

    fun dismiss() = _state.update { it.copy(pending = null) }

    fun confirm() {
        val current = _state.value
        val action = current.pending ?: return
        val me = current.me ?: return
        if (current.isUpdating || !canManage(action.user)) return

        _state.update { it.copy(isUpdating = true, pending = null, actionError = null) }
        viewModelScope.launch {
            val result = when (action) {
                is PendingAdminAction.ChangeRole -> adminRepository.setRole(me, action.user, action.newRole)
                is PendingAdminAction.ChangeDisabled -> adminRepository.setDisabled(me, action.user, action.disabled)
            }
            _state.update {
                it.copy(
                    isUpdating = false,
                    actionError = result.exceptionOrNull()?.asAuthError(),
                    completed = action.takeIf { result.isSuccess },
                )
            }
        }
    }

    fun completionShown() = _state.update { it.copy(completed = null) }
}
