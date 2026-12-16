package com.grin.contactmanager.data

import com.google.firebase.FirebaseNetworkException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.grin.contactmanager.data.remote.toAuthError
import com.grin.contactmanager.domain.model.AuthError
import org.junit.Assert.assertEquals
import org.junit.Test

class AuthErrorMapperTest {

    @Test
    fun `weak password is not mistaken for invalid credentials`() {
        assertEquals(AuthError.WeakPassword, FirebaseAuthWeakPasswordException("c", "m", "r").toAuthError())
    }

    @Test
    fun `invalid credentials and collisions`() {
        assertEquals(AuthError.InvalidCredentials, FirebaseAuthInvalidCredentialsException("c", "m").toAuthError())
        assertEquals(AuthError.EmailInUse, FirebaseAuthUserCollisionException("c", "m").toAuthError())
    }

    @Test
    fun `network failures`() {
        assertEquals(AuthError.Network, FirebaseNetworkException("offline").toAuthError())
        val unavailable = FirebaseFirestoreException("down", FirebaseFirestoreException.Code.UNAVAILABLE)
        assertEquals(AuthError.Network, unavailable.toAuthError())
    }

    @Test
    fun `permission denied and unknown`() {
        val denied = FirebaseFirestoreException("no", FirebaseFirestoreException.Code.PERMISSION_DENIED)
        assertEquals(AuthError.PermissionDenied, denied.toAuthError())
        assertEquals(AuthError.Unknown, IllegalStateException().toAuthError())
    }

    @Test
    fun `phone auth error codes`() {
        assertEquals(
            AuthError.InvalidPhoneNumber,
            FirebaseAuthInvalidCredentialsException("ERROR_INVALID_PHONE_NUMBER", "m").toAuthError(),
        )
        assertEquals(
            AuthError.InvalidVerificationCode,
            FirebaseAuthInvalidCredentialsException("ERROR_INVALID_VERIFICATION_CODE", "m").toAuthError(),
        )
        assertEquals(
            AuthError.VerificationExpired,
            FirebaseAuthException("ERROR_SESSION_EXPIRED", "m").toAuthError(),
        )
    }

    @Test
    fun `disabled provider`() {
        assertEquals(
            AuthError.MethodNotEnabled,
            FirebaseAuthException("ERROR_OPERATION_NOT_ALLOWED", "m").toAuthError(),
        )
        assertEquals(
            AuthError.AccountDisabled,
            FirebaseAuthInvalidUserException("ERROR_USER_DISABLED", "m").toAuthError(),
        )
    }

    @Test
    fun `google credential errors`() {
        assertEquals(AuthError.Cancelled, GetCredentialCancellationException().toAuthError())
        assertEquals(AuthError.NoGoogleAccount, NoCredentialException().toAuthError())
    }
}
