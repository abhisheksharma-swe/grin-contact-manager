package com.grin.contactmanager.utils

enum class ValidationError {
    Empty,
    InvalidEmail,
    PasswordTooShort,
    PasswordNeedsLetterAndDigit,
    InvalidUsername,
    InvalidPhoneNumber,
    NameTooLong,
    EmailTooLong,
    InvalidVerificationCode,
    PasswordsDoNotMatch,
}

object InputValidator {
    const val MIN_PASSWORD_LENGTH = 8
    const val MIN_USERNAME_LENGTH = 3
    const val MAX_USERNAME_LENGTH = 20
    const val VERIFICATION_CODE_LENGTH = 6
    const val MAX_NAME_LENGTH = 100
    private const val MAX_EMAIL_LENGTH = 254
    private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$")
    private val phoneRegex = Regex("^\\+[1-9][0-9]{6,14}$")
    private val usernameRegex = Regex("^[A-Za-z0-9._]{$MIN_USERNAME_LENGTH,$MAX_USERNAME_LENGTH}$")

    fun email(value: String): ValidationError? = when {
        value.isBlank() -> ValidationError.Empty
        !emailRegex.matches(value.trim()) -> ValidationError.InvalidEmail
        else -> null
    }

    fun username(value: String): ValidationError? = when {
        value.isBlank() -> ValidationError.Empty
        !usernameRegex.matches(value.trim()) -> ValidationError.InvalidUsername
        else -> null
    }

    fun newPassword(value: String): ValidationError? = when {
        value.isEmpty() -> ValidationError.Empty
        value.length < MIN_PASSWORD_LENGTH -> ValidationError.PasswordTooShort
        value.none(Char::isLetter) || value.none(Char::isDigit) -> ValidationError.PasswordNeedsLetterAndDigit
        else -> null
    }

    /** Existing accounts may predate the current policy, so login only requires a value. */
    fun existingPassword(value: String): ValidationError? =
        if (value.isEmpty()) ValidationError.Empty else null

    fun loginIdentifier(value: String): ValidationError? = when {
        value.isBlank() -> ValidationError.Empty
        '@' in value -> email(value)
        else -> username(value)
    }

    fun normalizeUsername(value: String): String = value.trim().lowercase()

    /** Strips spaces, dashes and brackets so "+91 (98765) 43210" becomes "+919876543210". */
    fun normalizePhoneNumber(value: String): String = value.filterNot { it.isWhitespace() || it in "-()." }

    /** Requires a full international number (E.164), e.g. +919876543210. */
    fun phoneNumber(value: String): ValidationError? = when {
        value.isBlank() -> ValidationError.Empty
        !phoneRegex.matches(normalizePhoneNumber(value)) -> ValidationError.InvalidPhoneNumber
        else -> null
    }

    fun verificationCode(value: String): ValidationError? = when {
        value.isEmpty() -> ValidationError.Empty
        value.length != VERIFICATION_CODE_LENGTH || !value.all(Char::isDigit) -> ValidationError.InvalidVerificationCode
        else -> null
    }

    /** For contact and profile names. The same length limit is enforced in the Firestore rules. */
    fun name(value: String): ValidationError? = when {
        value.isBlank() -> ValidationError.Empty
        value.trim().length > MAX_NAME_LENGTH -> ValidationError.NameTooLong
        else -> null
    }

    /** Any phone number that [PhoneNormalizer] can read, with or without a country code. */
    fun contactPhone(value: String): ValidationError? = when {
        value.isBlank() -> ValidationError.Empty
        PhoneNormalizer.normalize(value) == null -> ValidationError.InvalidPhoneNumber
        else -> null
    }

    /** Email is optional for contacts; when present it must look like an email. */
    fun optionalEmail(value: String): ValidationError? = when {
        value.isBlank() -> null
        value.trim().length > MAX_EMAIL_LENGTH -> ValidationError.EmailTooLong
        else -> email(value)
    }
}
