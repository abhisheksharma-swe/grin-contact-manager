package com.grin.contactmanager.domain.repository

import com.grin.contactmanager.domain.model.Contact
import com.grin.contactmanager.domain.model.SyncEvent
import com.grin.contactmanager.domain.model.SyncStep
import kotlinx.coroutines.flow.Flow

interface SyncRepository {
    /** Epoch millis of the last successful sync on this device, or `null` if never synced. */
    val lastSyncMillis: Flow<Long?>

    /** Last synced snapshot of the signed-in user's contacts; readable without a network. */
    fun observeCached(): Flow<List<Contact>>

    /** Whether a sync also uploads new contacts from the phone's address book. Off until the user turns it on. */
    val uploadDeviceContacts: Flow<Boolean>

    suspend fun setUploadDeviceContacts(enabled: Boolean)

    /**
     * Uploads new phone contacts if that is enabled, then fetches contacts from the server (not from
     * Firestore's local cache) and replaces the snapshot. Returns the count.
     */
    suspend fun sync(onStep: (SyncStep) -> Unit = {}): Result<Int>

    fun observeEvents(): Flow<List<SyncEvent>>
}

interface SyncScheduler {
    /** Idempotent; safe to call on every app start. */
    fun schedulePeriodic()

    /** Runs one sync as soon as the network allows, for example after a push message. */
    fun syncSoon()
}

interface PushTokenRepository {
    suspend fun registerCurrentToken(): Result<Unit>
    suspend fun register(token: String): Result<Unit>
}
