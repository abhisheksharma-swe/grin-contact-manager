package com.grin.contactmanager.presentation.admin

import com.grin.contactmanager.domain.model.AdminData
import com.grin.contactmanager.domain.model.AuthError
import com.grin.contactmanager.domain.model.AuthSession
import com.grin.contactmanager.domain.model.Role
import com.grin.contactmanager.domain.model.UserProfile
import com.grin.contactmanager.domain.repository.AdminRepository
import com.grin.contactmanager.presentation.auth.FakeAuthRepository
import com.grin.contactmanager.presentation.auth.MainDispatcherRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AdminViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun user(uid: String, role: Role, disabled: Boolean = false) =
        UserProfile(uid, uid, "$uid@example.com", null, null, "password", role, 1L, disabled)

    private val admin = user("admin", Role.ADMIN)
    private val other = user("other", Role.USER)

    private class FakeAdminRepository(var data: Flow<AdminData>) : AdminRepository {
        val calls = mutableListOf<String>()
        var result: Result<Unit> = Result.success(Unit)
        override fun observeData() = data
        override suspend fun setRole(actor: UserProfile, target: UserProfile, role: Role): Result<Unit> {
            calls += "role:${actor.uid}:${target.uid}:$role"
            return result
        }
        override suspend fun setDisabled(actor: UserProfile, target: UserProfile, disabled: Boolean): Result<Unit> {
            calls += "disabled:${actor.uid}:${target.uid}:$disabled"
            return result
        }
    }

    private fun viewModel(repo: FakeAdminRepository, uid: String = "admin"): AdminViewModel {
        val auth = FakeAuthRepository().apply { session.value = AuthSession(uid, null, null, false) }
        return AdminViewModel(auth, repo)
    }

    private fun repo() = FakeAdminRepository(flowOf(AdminData(users = listOf(admin, other))))

    @Test
    fun loadsUsersAndIdentifiesTheCurrentAdmin() {
        val vm = viewModel(repo())
        assertEquals(2, vm.state.value.data.users.size)
        assertEquals(admin, vm.state.value.me)
    }

    @Test
    fun roleChangeNeedsConfirmation() {
        val repo = repo()
        val vm = viewModel(repo)
        vm.requestRoleChange(other, Role.ADMIN)
        assertTrue(repo.calls.isEmpty())
        vm.confirm()
        assertEquals(listOf("role:admin:other:ADMIN"), repo.calls)
    }

    @Test
    fun dismissingCancelsTheChange() {
        val repo = repo()
        val vm = viewModel(repo)
        vm.requestRoleChange(other, Role.ADMIN)
        vm.dismiss()
        vm.confirm()
        assertTrue(repo.calls.isEmpty())
    }

    @Test
    fun aDisabledAccountCannotBePromoted() {
        val vm = viewModel(repo())
        vm.requestRoleChange(user("off", Role.USER, disabled = true), Role.ADMIN)
        assertNull(vm.state.value.pending)
    }

    @Test
    fun successIsReportedOnce() {
        val vm = viewModel(repo())
        vm.requestDisabledChange(other, true)
        vm.confirm()
        assertEquals(PendingAdminAction.ChangeDisabled(other, true), vm.state.value.completed)
        vm.completionShown()
        assertNull(vm.state.value.completed)
    }

    @Test
    fun aFailedChangeIsNotReportedAsDone() {
        val repo = repo().apply { result = Result.failure(AuthError.PermissionDenied) }
        val vm = viewModel(repo)
        vm.requestDisabledChange(other, true)
        vm.confirm()
        assertNull(vm.state.value.completed)
    }

    @Test
    fun cannotChangeOwnRole() {
        val vm = viewModel(repo())
        vm.requestRoleChange(admin, Role.USER)
        assertNull(vm.state.value.pending)
    }

    @Test
    fun cannotDisableOwnAccount() {
        val vm = viewModel(repo())
        vm.requestDisabledChange(admin, true)
        assertNull(vm.state.value.pending)
    }

    @Test
    fun disablingAnotherUser() {
        val repo = repo()
        val vm = viewModel(repo)
        vm.requestDisabledChange(other, true)
        vm.confirm()
        assertEquals(listOf("disabled:admin:other:true"), repo.calls)
    }

    @Test
    fun aNonAdminCannotRequestChanges() {
        val vm = viewModel(repo(), uid = "other")
        vm.requestRoleChange(admin, Role.USER)
        assertNull(vm.state.value.pending)
    }

    @Test
    fun serverRejectionIsReported() {
        val repo = repo().apply { result = Result.failure(AuthError.PermissionDenied) }
        val vm = viewModel(repo)
        vm.requestRoleChange(other, Role.ADMIN)
        vm.confirm()
        assertEquals(AuthError.PermissionDenied, vm.state.value.actionError)
    }

    @Test
    fun loadFailureIsAnErrorStateAndRetryRecovers() {
        val repo = FakeAdminRepository(flow { throw AuthError.PermissionDenied })
        val vm = viewModel(repo)
        assertEquals(AuthError.PermissionDenied, vm.state.value.error)
        repo.data = flowOf(AdminData(users = listOf(admin)))
        vm.retry()
        assertNull(vm.state.value.error)
    }
}
