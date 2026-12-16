package com.grin.contactmanager.data.remote

import com.grin.contactmanager.domain.model.SyncEvent
import com.google.firebase.firestore.DocumentSnapshot
import com.grin.contactmanager.domain.model.Contact
import com.grin.contactmanager.domain.model.ContactSource

internal fun DocumentSnapshot.toContact(): Contact? {
    if (!exists()) return null
    val behavior = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
    val normalized = getString("normalizedPhone") ?: return null
    return Contact(
        id = id,
        name = getString("name").orEmpty(),
        phoneNumber = getString("phoneNumber") ?: normalized,
        normalizedPhone = normalized,
        email = getString("email")?.takeIf { it.isNotBlank() },
        source = getString("source")?.let { value -> ContactSource.entries.firstOrNull { it.name == value } }
            ?: ContactSource.MANUAL,
        ownerId = getString("ownerId").orEmpty(),
        favorite = getBoolean("favorite") ?: false,
        createdAtMillis = getTimestamp("createdAt", behavior)?.toDate()?.time ?: 0L,
        updatedAtMillis = getTimestamp("updatedAt", behavior)?.toDate()?.time ?: 0L,
    )
}

internal fun DocumentSnapshot.toSyncEvent() = SyncEvent(
    id = id,
    ownerId = getString("ownerId").orEmpty(),
    success = getBoolean("success") ?: false,
    count = getLong("count")?.toInt() ?: 0,
    atMillis = getTimestamp("at", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time ?: 0L,
)
