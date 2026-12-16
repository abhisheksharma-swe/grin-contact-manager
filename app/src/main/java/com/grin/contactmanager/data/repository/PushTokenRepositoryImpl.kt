package com.grin.contactmanager.data.repository

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import com.grin.contactmanager.data.remote.FirestorePaths
import com.grin.contactmanager.domain.repository.PushTokenRepository
import com.grin.contactmanager.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

/**
 * Stores this device's FCM token on the user's own profile so a backend can address it. The token
 * only identifies a device for delivery; it grants no access, and the rules let only the owner write it.
 */
@Singleton
class PushTokenRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val messaging: FirebaseMessaging,
    private val settings: SettingsRepository,
) : PushTokenRepository {

    override suspend fun registerCurrentToken(): Result<Unit> = runCatchingCancellable {
        val enabled = notificationsEnabled()
        messaging.isAutoInitEnabled = enabled
        if (enabled) {
            register(messaging.token.await()).getOrThrow()
        } else {
            // Android shows pushes itself while the app is closed, so the only way to stop them is to drop the token.
            auth.currentUser?.uid?.let {
                firestore.collection(FirestorePaths.USERS).document(it).update("fcmToken", null).await()
            }
            messaging.deleteToken().await()
        }
    }

    override suspend fun register(token: String): Result<Unit> = runCatchingCancellable {
        val uid = auth.currentUser?.uid ?: return@runCatchingCancellable
        if (!notificationsEnabled()) return@runCatchingCancellable
        firestore.collection(FirestorePaths.USERS).document(uid).update("fcmToken", token).await()
    }

    private suspend fun notificationsEnabled() = settings.settings.first().notificationsEnabled

    private inline fun runCatchingCancellable(block: () -> Unit): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("PushToken", "Could not register push token", e)
        Result.failure(e)
    }
}
