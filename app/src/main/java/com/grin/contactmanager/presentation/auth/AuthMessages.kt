package com.grin.contactmanager.presentation.auth

import androidx.annotation.StringRes
import com.grin.contactmanager.R
import com.grin.contactmanager.domain.model.AuthError
import com.grin.contactmanager.utils.ValidationError

@StringRes
fun AuthError.messageRes(): Int = when (this) {
    AuthError.InvalidCredentials -> R.string.error_invalid_credentials
    AuthError.EmailInUse -> R.string.error_email_in_use
    AuthError.UsernameTaken -> R.string.error_username_taken
    AuthError.WeakPassword -> R.string.error_weak_password
    AuthError.AccountDisabled -> R.string.error_account_disabled
    AuthError.TooManyRequests -> R.string.error_too_many_requests
    AuthError.Network -> R.string.error_network
    AuthError.PermissionDenied -> R.string.error_permission_denied
    AuthError.InvalidPhoneNumber -> R.string.error_invalid_phone
    AuthError.InvalidVerificationCode -> R.string.error_invalid_code
    AuthError.VerificationExpired -> R.string.error_verification_expired
    AuthError.MethodNotEnabled -> R.string.error_method_not_enabled
    AuthError.NoGoogleAccount -> R.string.error_no_google_account
    AuthError.Cancelled -> R.string.error_unknown
    AuthError.Unknown -> R.string.error_unknown
}

@StringRes
fun ValidationError.messageRes(): Int = when (this) {
    ValidationError.Empty -> R.string.validation_required
    ValidationError.InvalidEmail -> R.string.validation_email
    ValidationError.PasswordTooShort -> R.string.validation_password_length
    ValidationError.PasswordNeedsLetterAndDigit -> R.string.validation_password_composition
    ValidationError.InvalidUsername -> R.string.validation_username
    ValidationError.InvalidPhoneNumber -> R.string.validation_phone
    ValidationError.PasswordsDoNotMatch -> R.string.error_passwords_do_not_match
    ValidationError.InvalidVerificationCode -> R.string.validation_code
    ValidationError.NameTooLong -> R.string.validation_name_too_long
    ValidationError.EmailTooLong -> R.string.validation_email
}
