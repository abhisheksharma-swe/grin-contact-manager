package com.grin.contactmanager.domain.repository

import com.grin.contactmanager.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

/** Flows and [Result] failures carry an [com.grin.contactmanager.domain.model.AuthError]. */
interface UserRepository {
    /** Emits `null` while the profile document does not exist yet. */
    fun observeProfile(uid: String): Flow<UserProfile?>

    /** Writes only the given profile fields (name, contactPhone, jobTitle, company, city, bio). */
    suspend fun updateProfile(uid: String, changes: Map<String, String>): Result<Unit>

    /** Admin only: the server rejects this query for everyone else. */
    fun observeAllUsers(): Flow<List<UserProfile>>

}
