package com.grin.contactmanager.domain.model

sealed class AuthError : Exception() {
    data object InvalidCredentials : AuthError()
    data object EmailInUse : AuthError()
    data object UsernameTaken : AuthError()
    data object WeakPassword : AuthError()
    data object AccountDisabled : AuthError()
    data object TooManyRequests : AuthError()
    data object Network : AuthError()
    data object PermissionDenied : AuthError()
    data object InvalidPhoneNumber : AuthError()
    data object InvalidVerificationCode : AuthError()
    data object VerificationExpired : AuthError()
    data object MethodNotEnabled : AuthError()
    data object NoGoogleAccount : AuthError()

    /** The user dismissed a sign-in sheet. Not an error worth showing. */
    data object Cancelled : AuthError()
    data object Unknown : AuthError()
}
