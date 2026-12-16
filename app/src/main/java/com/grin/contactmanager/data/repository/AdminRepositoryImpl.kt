package com.grin.contactmanager.data.repository

import com.grin.contactmanager.data.remote.observeList
import android.util.Log
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.grin.contactmanager.data.remote.FirestorePaths
import com.grin.contactmanager.data.remote.toAuthError
import com.grin.contactmanager.data.remote.toContact
import com.grin.contactmanager.data.remote.toSyncEvent
import com.grin.contactmanager.domain.model.AdminAction
import com.grin.contactmanager.domain.model.AdminData
import com.grin.contactmanager.domain.model.AdminLog
import com.grin.contactmanager.domain.model.Role
import com.grin.contactmanager.domain.model.UserProfile
import com.grin.contactmanager.domain.repository.AdminRepository
import com.grin.contactmanager.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

@Singleton
class AdminRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val userRepository: UserRepository,
) : AdminRepository {

    override fun observeData(): Flow<AdminData> = combine(
        userRepository.observeAllUsers(),
        firestore.collectionGroup(FirestorePaths.CONTACTS).observeList({ it.toAuthError() }) { it.toContact() },
        firestore.collectionGroup(FirestorePaths.SYNC_EVENTS).observeList({ it.toAuthError() }) { it.toSyncEvent() },
        firestore.collection(FirestorePaths.ADMIN_LOGS)
            .orderBy("at", Query.Direction.DESCENDING)
            .limit(LOG_LIMIT)
            .observeList({ it.toAuthError() }) { it.toAdminLog() },
    ) { users, contacts, events, logs ->
        AdminData(users, contacts, events.sortedByDescending { it.atMillis }, logs)
    }

    override suspend fun setRole(actor: UserProfile, target: UserProfile, role: Role): Result<Unit> =
        change(actor, target, "role", role.name, if (role == Role.ADMIN) AdminAction.MADE_ADMIN else AdminAction.MADE_USER)

    override suspend fun setDisabled(actor: UserProfile, target: UserProfile, disabled: Boolean): Result<Unit> =
        change(actor, target, "disabled", disabled, if (disabled) AdminAction.DISABLED else AdminAction.ENABLED)

    private suspend fun change(actor: UserProfile, target: UserProfile, field: String, value: Any, action: AdminAction): Result<Unit> = try {
        val batch = firestore.batch()
        batch.update(firestore.collection(FirestorePaths.USERS).document(target.uid), field, value)
        batch.set(
            firestore.collection(FirestorePaths.ADMIN_LOGS).document(),
            mapOf(
                "actorId" to actor.uid,
                "actorName" to actor.displayName,
                "action" to action.name,
                "targetId" to target.uid,
                "targetName" to target.displayName,
                "at" to FieldValue.serverTimestamp(),
            ),
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Admin change failed", e)
        Result.failure(e.toAuthError())
    }

    private fun DocumentSnapshot.toAdminLog(): AdminLog? {
        val action = AdminAction.entries.firstOrNull { it.name == getString("action") } ?: return null
        return AdminLog(
            id = id,
            actorName = getString("actorName").orEmpty(),
            action = action,
            targetName = getString("targetName").orEmpty(),
            atMillis = getTimestamp("at", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time ?: 0L,
        )
    }

    private companion object {
        const val TAG = "AdminRepository"
        const val LOG_LIMIT = 100L
    }
}
