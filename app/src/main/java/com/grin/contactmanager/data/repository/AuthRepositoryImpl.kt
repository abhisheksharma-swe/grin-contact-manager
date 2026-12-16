package com.grin.contactmanager.data.repository

import com.google.firebase.auth.FirebaseAuthInvalidUserException
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.CoroutineScope
import com.grin.contactmanager.data.local.SyncPreferences
import com.grin.contactmanager.data.local.ContactDao
import com.google.firebase.messaging.FirebaseMessaging
import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseException
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.grin.contactmanager.data.remote.FirestorePaths
import com.grin.contactmanager.data.remote.GoogleIdTokenProvider
import com.grin.contactmanager.data.remote.toAuthError
import com.grin.contactmanager.domain.model.AuthError
import com.grin.contactmanager.domain.model.AuthSession
import com.grin.contactmanager.domain.model.PhoneCodeResult
import com.grin.contactmanager.domain.model.Role
import com.grin.contactmanager.domain.repository.AuthRepository
import com.grin.contactmanager.utils.InputValidator
import com.grin.contactmanager.domain.model.SessionCheck
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val googleIdTokenProvider: GoogleIdTokenProvider,
    private val messaging: FirebaseMessaging,
    private val contactDao: ContactDao,
    private val syncPreferences: SyncPreferences,
) : AuthRepository {

    private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var phoneResendToken: PhoneAuthProvider.ForceResendingToken? = null

    override val authState: Flow<AuthSession?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.toSession()) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override suspend fun register(
        name: String,
        username: String,
        email: String,
        password: String,
    ): Result<Unit> = runAuth {
        val normalizedUsername = InputValidator.normalizeUsername(username)
        val normalizedEmail = email.trim().lowercase()

        if (usernameExists(normalizedUsername)) throw AuthError.UsernameTaken

        val user = auth.createUserWithEmailAndPassword(normalizedEmail, password).await().user
            ?: throw AuthError.Unknown

        try {
            withContext(NonCancellable) {
                writeEmailProfile(user.uid, name.trim(), normalizedUsername, normalizedEmail)
            }
        } catch (e: Exception) {
            withContext(NonCancellable) { runCatching { user.delete().await() } }
            if (e is CancellationException) throw e
            throw if (usernameExists(normalizedUsername)) AuthError.UsernameTaken else e
        }
    }

    override suspend fun login(identifier: String, password: String): Result<Unit> = runAuth {
        val trimmed = identifier.trim()
        val email = if ('@' in trimmed) trimmed else lookupEmail(trimmed) ?: throw AuthError.InvalidCredentials
        val user = auth.signInWithEmailAndPassword(email, password).await().user ?: throw AuthError.Unknown
        completeSignIn(user)
    }

    override suspend fun ensureProfileExists(): Result<Unit> = runAuth {
        val user = auth.currentUser ?: return@runAuth
        // A profile write from before the app was killed may still be queued. It goes first.
        firestore.waitForPendingWrites().await()
        ensureProfile(user)
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> = runAuth {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    override suspend fun signInWithGoogle(activityContext: Context): Result<Unit> = runAuth {
        val idToken = googleIdTokenProvider.fetchIdToken(activityContext)
        signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
    }

    override suspend fun signInAnonymously(): Result<Unit> = runAuth {
        val user = auth.signInAnonymously().await().user ?: throw AuthError.Unknown
        completeSignIn(user)
    }

    override suspend fun sendPhoneCode(
        phoneNumber: String,
        activity: Activity,
        isResend: Boolean,
    ): Result<PhoneCodeResult> = runAuth {
        val resendToken = if (isResend) phoneResendToken else null
        when (val outcome = awaitPhoneVerification(phoneNumber, activity, resendToken)) {
            is PhoneOutcome.CodeSent -> {
                phoneResendToken = outcome.resendToken
                PhoneCodeResult.CodeSent(outcome.verificationId)
            }
            is PhoneOutcome.AutoVerified -> {
                signInWithCredential(outcome.credential)
                PhoneCodeResult.SignedIn
            }
        }
    }

    override suspend fun verifyPhoneCode(verificationId: String, code: String): Result<Unit> = runAuth {
        signInWithCredential(PhoneAuthProvider.getCredential(verificationId, code))
    }

    override fun logout() {
        val uid = auth.currentUser?.uid
        cleanupScope.launch {
            if (uid != null) {
                try {
                    withTimeoutOrNull(SIGN_OUT_CLEANUP_TIMEOUT_MS) {
                        firestore.collection(FirestorePaths.USERS).document(uid).update("fcmToken", null).await()
                        messaging.deleteToken().await()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Push token cleanup failed", e)
                }
            }
            auth.signOut()
            try {
                contactDao.clear()
                syncPreferences.clear()
            } catch (e: Exception) {
                Log.w(TAG, "Local cache cleanup failed", e)
            }
        }
    }

    override suspend fun validateSession(): SessionCheck {
        val user = auth.currentUser ?: return SessionCheck.VALID
        return try {
            user.reload().await()
            SessionCheck.VALID
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthInvalidUserException) {
            Log.w(TAG, "Session ended: ${e.errorCode}")
            auth.signOut()
            try {
                contactDao.clear()
                syncPreferences.clear()
            } catch (cleanup: Exception) {
                Log.w(TAG, "Local cache cleanup failed", cleanup)
            }
            SessionCheck.ENDED
        } catch (e: Exception) {
            Log.w(TAG, "Could not verify session", e)
            SessionCheck.UNKNOWN
        }
    }

    private suspend fun signInWithCredential(credential: AuthCredential) {
        val user = auth.signInWithCredential(credential).await().user ?: throw AuthError.Unknown
        completeSignIn(user)
    }

    /** A signed-in account must always have a profile; otherwise sign out so the two never diverge. */
    private suspend fun completeSignIn(user: FirebaseUser) {
        try {
            withContext(NonCancellable) { ensureProfile(user) }
        } catch (e: Exception) {
            Log.e(TAG, "Profile creation failed; signing out", e)
            withContext(NonCancellable) { auth.signOut() }
            throw e
        }
    }

    /** Creates the profile on first sign-in; later sign-ins leave it untouched (roles live there). */
    private suspend fun ensureProfile(user: FirebaseUser) {
        val provider = user.getIdToken(false).await().signInProvider.orEmpty()
        val reference = firestore.collection(FirestorePaths.USERS).document(user.uid)
        firestore.runTransaction { transaction ->
            if (!transaction.get(reference).exists()) {
                transaction.set(
                    reference,
                    profileData(
                        uid = user.uid,
                        name = user.displayName.orEmpty().take(InputValidator.MAX_NAME_LENGTH),
                        email = user.email?.takeIf { it.isNotBlank() }?.lowercase(),
                        username = null,
                        phoneNumber = user.phoneNumber?.takeIf { it.isNotBlank() },
                        provider = provider,
                    ),
                )
            }
        }.await()
    }

    private suspend fun awaitPhoneVerification(
        phoneNumber: String,
        activity: Activity,
        resendToken: PhoneAuthProvider.ForceResendingToken?,
    ): PhoneOutcome = suspendCancellableCoroutine { continuation ->
        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                if (continuation.isActive) continuation.resume(PhoneOutcome.AutoVerified(credential))
            }

            override fun onVerificationFailed(error: FirebaseException) {
                if (continuation.isActive) continuation.resumeWithException(error)
            }

            override fun onCodeSent(verificationId: String, token: PhoneAuthProvider.ForceResendingToken) {
                if (continuation.isActive) continuation.resume(PhoneOutcome.CodeSent(verificationId, token))
            }
        }
        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(phoneNumber)
            .setTimeout(PHONE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
            .apply { resendToken?.let(::setForceResendingToken) }
            .build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    private suspend fun usernameExists(username: String): Boolean =
        usernameDocument(username).get().await().exists()

    private suspend fun lookupEmail(username: String): String? =
        usernameDocument(InputValidator.normalizeUsername(username)).get().await().getString("email")

    private fun usernameDocument(username: String) =
        firestore.collection(FirestorePaths.USERNAMES).document(username)

    /** One atomic batch so a profile never exists without its username claim, or the reverse. */
    private suspend fun writeEmailProfile(uid: String, name: String, username: String, email: String) {
        val batch = firestore.batch()
        batch.set(
            firestore.collection(FirestorePaths.USERS).document(uid),
            profileData(uid, name, email, username, phoneNumber = null, provider = EMAIL_PROVIDER),
        )
        batch.set(usernameDocument(username), mapOf("uid" to uid, "email" to email))
        batch.commit().await()
    }

    private fun profileData(
        uid: String,
        name: String,
        email: String?,
        username: String?,
        phoneNumber: String?,
        provider: String,
    ) = mapOf(
        "uid" to uid,
        "name" to name,
        "email" to email,
        "username" to username,
        "phoneNumber" to phoneNumber,
        "authProvider" to provider,
        "role" to Role.USER.name,
        "fcmToken" to null,
        "createdAt" to FieldValue.serverTimestamp(),
    )

    private fun FirebaseUser.toSession() = AuthSession(
        uid = uid,
        email = email?.takeIf { it.isNotBlank() },
        phoneNumber = phoneNumber?.takeIf { it.isNotBlank() },
        isAnonymous = isAnonymous,
    )

    private inline fun <T> runAuth(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Auth operation failed", e)
        Result.failure(e.toAuthError())
    }

    private sealed interface PhoneOutcome {
        data class CodeSent(
            val verificationId: String,
            val resendToken: PhoneAuthProvider.ForceResendingToken,
        ) : PhoneOutcome

        data class AutoVerified(val credential: PhoneAuthCredential) : PhoneOutcome
    }

    private companion object {
        const val TAG = "AuthRepository"
        const val EMAIL_PROVIDER = "password"
        const val PHONE_TIMEOUT_SECONDS = 60L
        const val SIGN_OUT_CLEANUP_TIMEOUT_MS = 3_000L
    }
}
