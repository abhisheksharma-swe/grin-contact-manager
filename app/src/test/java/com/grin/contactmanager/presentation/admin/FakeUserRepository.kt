package com.grin.contactmanager.presentation.admin

import com.grin.contactmanager.domain.model.Role
import com.grin.contactmanager.domain.model.UserProfile
import com.grin.contactmanager.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

fun profile(uid: String, role: Role = Role.USER, name: String = "User $uid") = UserProfile(
    uid = uid,
    name = name,
    email = "$uid@example.com",
    username = uid,
    phoneNumber = null,
    authProvider = "password",
    role = role,
    createdAtMillis = 0L,
)

class FakeUserRepository(initial: List<UserProfile> = emptyList()) : UserRepository {
    val users = MutableStateFlow(initial)
    var allUsersObserved = 0

    override fun observeProfile(uid: String): Flow<UserProfile?> =
        users.map { list -> list.firstOrNull { it.uid == uid } }

    override fun observeAllUsers(): Flow<List<UserProfile>> {
        allUsersObserved++
        return users
    }

    var profileChanges: Map<String, String>? = null
    var profileFailure: Throwable? = null

    override suspend fun updateProfile(uid: String, changes: Map<String, String>): Result<Unit> {
        profileFailure?.let { return Result.failure(it) }
        profileChanges = changes
        return Result.success(Unit)
    }
}
