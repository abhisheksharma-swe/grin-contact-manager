package com.grin.contactmanager.domain.model

data class UserProfile(
    val uid: String,
    val name: String,
    val email: String?,
    val username: String?,
    val phoneNumber: String?,
    val authProvider: String,
    val role: Role,
    val createdAtMillis: Long?,
    /** Set by an administrator; the security rules block a disabled account from its data. */
    val disabled: Boolean = false,
    // Optional details the owner fills in from Edit Profile; empty when not set.
    val contactPhone: String = "",
    val jobTitle: String = "",
    val company: String = "",
    val city: String = "",
    val bio: String = "",
) {
    val displayName: String
        get() = name.ifBlank { email ?: username ?: phoneNumber ?: if (authProvider == "anonymous") "Guest" else uid }
}
