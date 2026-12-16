package com.grin.contactmanager.domain.model

enum class Role {
    ADMIN,
    USER;

    val canManageUsers: Boolean get() = this == ADMIN

    companion object {
        /** Unknown or missing values fall back to the least-privileged role. */
        fun fromString(value: String?): Role = entries.firstOrNull { it.name == value } ?: USER
    }
}
