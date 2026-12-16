package com.grin.contactmanager.domain.repository

import com.grin.contactmanager.domain.model.AdminData
import com.grin.contactmanager.domain.model.Role
import com.grin.contactmanager.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

/**
 * Admin-only reads and writes. Every call is authorized by Firestore Security Rules; a non-admin
 * gets [com.grin.contactmanager.domain.model.AuthError.PermissionDenied].
 */
interface AdminRepository {
    fun observeData(): Flow<AdminData>

    /** Changes the role and writes the audit entry in one atomic batch. */
    suspend fun setRole(actor: UserProfile, target: UserProfile, role: Role): Result<Unit>

    /** Disables or re-enables the account and writes the audit entry in one atomic batch. */
    suspend fun setDisabled(actor: UserProfile, target: UserProfile, disabled: Boolean): Result<Unit>
}
