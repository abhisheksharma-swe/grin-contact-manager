package com.grin.contactmanager.data.remote

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.grin.contactmanager.domain.model.AuthError

fun Throwable.toAuthError(): AuthError = when (this) {
    is AuthError -> this
    is FirebaseAuthWeakPasswordException -> AuthError.WeakPassword
    is FirebaseAuthUserCollisionException -> AuthError.EmailInUse
    is FirebaseAuthInvalidUserException -> errorCode.toAuthError(default = AuthError.InvalidCredentials)
    is FirebaseAuthInvalidCredentialsException -> errorCode.toAuthError(default = AuthError.InvalidCredentials)
    is FirebaseAuthException -> errorCode.toAuthError(default = AuthError.Unknown)
    is FirebaseTooManyRequestsException -> AuthError.TooManyRequests
    is FirebaseNetworkException -> AuthError.Network
    is FirebaseFirestoreException -> when (code) {
        FirebaseFirestoreException.Code.UNAVAILABLE -> AuthError.Network
        FirebaseFirestoreException.Code.PERMISSION_DENIED -> AuthError.PermissionDenied
        else -> AuthError.Unknown
    }
    is GetCredentialCancellationException -> AuthError.Cancelled
    is NoCredentialException -> AuthError.NoGoogleAccount
    is GetCredentialException -> AuthError.Unknown
    else -> AuthError.Unknown
}

private fun String.toAuthError(default: AuthError): AuthError = when (this) {
    "ERROR_USER_DISABLED" -> AuthError.AccountDisabled
    "ERROR_INVALID_PHONE_NUMBER" -> AuthError.InvalidPhoneNumber
    "ERROR_INVALID_VERIFICATION_CODE" -> AuthError.InvalidVerificationCode
    "ERROR_SESSION_EXPIRED" -> AuthError.VerificationExpired
    "ERROR_QUOTA_EXCEEDED" -> AuthError.TooManyRequests
    "ERROR_OPERATION_NOT_ALLOWED", "ERROR_ADMIN_RESTRICTED_OPERATION" -> AuthError.MethodNotEnabled
    else -> default
}
