package com.grin.contactmanager.data.repository

import com.google.firebase.Timestamp
import com.grin.contactmanager.data.remote.observe
import com.grin.contactmanager.data.remote.observeList
import android.util.Log
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.grin.contactmanager.data.remote.FirestorePaths
import com.grin.contactmanager.data.remote.toAuthError
import com.grin.contactmanager.domain.model.Role
import com.grin.contactmanager.domain.model.UserProfile
import com.grin.contactmanager.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
) : UserRepository {

    private val users get() = firestore.collection(FirestorePaths.USERS)

    override fun observeProfile(uid: String): Flow<UserProfile?> =
        users.document(uid).observe({ it.toAuthError() }) {
            // A new profile shows up from the local cache before the server has it. Reporting it then
            // opens Home early, and its queries are denied because the rules cannot see the profile yet.
            val awaitingServer = it.metadata.hasPendingWrites() && it.get("createdAt") == null
            if (awaitingServer) null else it.toUserProfile()
        }

    override fun observeAllUsers(): Flow<List<UserProfile>> =
        users.orderBy("createdAt", Query.Direction.DESCENDING).observeList({ it.toAuthError() }) { it.toUserProfile() }

    override suspend fun updateProfile(uid: String, changes: Map<String, String>): Result<Unit> = try {
        withTimeoutOrNull(WRITE_ACK_TIMEOUT_MS) { users.document(uid).update(changes).await() }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Profile update failed", e)
        Result.failure(e.toAuthError())
    }

    /** Unlike getString, returns null instead of throwing when the field holds another type. */
    private fun DocumentSnapshot.text(field: String): String? = get(field) as? String

    private fun DocumentSnapshot.toUserProfile(): UserProfile? {
        if (!exists()) return null
        return UserProfile(
            uid = id,
            name = text("name").orEmpty(),
            email = text("email"),
            username = text("username"),
            phoneNumber = text("phoneNumber"),
            authProvider = text("authProvider").orEmpty(),
            role = Role.fromString(text("role")),
            // Null for a moment after a local write, until the server assigns the timestamp.
            createdAtMillis = (get("createdAt") as? Timestamp)?.toDate()?.time,
            disabled = get("disabled") as? Boolean ?: false,
            contactPhone = text("contactPhone").orEmpty(),
            jobTitle = text("jobTitle").orEmpty(),
            company = text("company").orEmpty(),
            city = text("city").orEmpty(),
            bio = text("bio").orEmpty(),
        )
    }

    private companion object {
        const val TAG = "UserRepository"
        const val WRITE_ACK_TIMEOUT_MS = 5_000L
    }
}
