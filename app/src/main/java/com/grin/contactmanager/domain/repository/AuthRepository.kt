package com.grin.contactmanager.domain.repository

import android.app.Activity
import com.grin.contactmanager.domain.model.SessionCheck
import android.content.Context
import com.grin.contactmanager.domain.model.AuthSession
import com.grin.contactmanager.domain.model.PhoneCodeResult
import kotlinx.coroutines.flow.Flow

/** Every [Result] failure carries an [com.grin.contactmanager.domain.model.AuthError]. */
interface AuthRepository {
    /** Emits the current session immediately, then on every sign-in / sign-out. `null` means signed out. */
    val authState: Flow<AuthSession?>

    suspend fun register(name: String, username: String, email: String, password: String): Result<Unit>

    /** [identifier] is either an email address or a username. */
    suspend fun login(identifier: String, password: String): Result<Unit>

    suspend fun sendPasswordReset(email: String): Result<Unit>

    suspend fun signInWithGoogle(activityContext: Context): Result<Unit>

    suspend fun signInAnonymously(): Result<Unit>

    /** [phoneNumber] must be in E.164 format. Set [isResend] to reuse the previous verification session. */
    suspend fun sendPhoneCode(phoneNumber: String, activity: Activity, isResend: Boolean): Result<PhoneCodeResult>

    suspend fun verifyPhoneCode(verificationId: String, code: String): Result<Unit>

    fun logout()

    /**
     * Creates the signed-in user's profile if it is missing, which happens when the app is killed
     * between creating the account and saving the profile. Does nothing otherwise.
     */
    suspend fun ensureProfileExists(): Result<Unit>

    /**
     * Asks the server whether the signed-in account is still valid. Disabled, deleted or revoked
     * accounts are signed out here. A network failure is [SessionCheck.UNKNOWN] and keeps the session,
     * so being offline never logs anyone out.
     */
    suspend fun validateSession(): SessionCheck
}
