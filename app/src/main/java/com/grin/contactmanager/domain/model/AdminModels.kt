package com.grin.contactmanager.domain.model

enum class AdminAction { MADE_ADMIN, MADE_USER, DISABLED, ENABLED }

/** One entry of the append-only audit trail that is written with every admin change. */
data class AdminLog(
    val id: String,
    val actorName: String,
    val action: AdminAction,
    val targetName: String,
    val atMillis: Long,
)

data class AdminData(
    val users: List<UserProfile> = emptyList(),
    val contacts: List<Contact> = emptyList(),
    val syncEvents: List<SyncEvent> = emptyList(),
    val logs: List<AdminLog> = emptyList(),
)
