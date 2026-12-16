package com.grin.contactmanager.domain.model

data class AuthSession(
    val uid: String,
    val email: String?,
    val phoneNumber: String?,
    val isAnonymous: Boolean,
)
