package com.grin.contactmanager.presentation.dashboard

import com.grin.contactmanager.domain.model.Contact
import com.grin.contactmanager.domain.repository.PushTokenRepository
import com.grin.contactmanager.domain.repository.SyncRepository
import com.grin.contactmanager.domain.model.SyncEvent
import com.grin.contactmanager.domain.model.SyncStep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSyncRepository : SyncRepository {
    val last = MutableStateFlow<Long?>(null)
    val cached = MutableStateFlow<List<Contact>>(emptyList())
    var result: Result<Int> = Result.success(3)
    var syncs = 0

    override val lastSyncMillis: Flow<Long?> = last
    override fun observeCached(): Flow<List<Contact>> = cached

    override val uploadDeviceContacts = MutableStateFlow(false)
    override suspend fun setUploadDeviceContacts(enabled: Boolean) { uploadDeviceContacts.value = enabled }

    val events = MutableStateFlow<List<SyncEvent>>(emptyList())
    override fun observeEvents(): Flow<List<SyncEvent>> = events

    override suspend fun sync(onStep: (SyncStep) -> Unit): Result<Int> {
        syncs++
        SyncStep.entries.forEach(onStep)
        if (result.isSuccess) last.value = 1_000L
        return result
    }
}

class FakePushTokenRepository : PushTokenRepository {
    var registrations = 0
    override suspend fun registerCurrentToken(): Result<Unit> { registrations++; return Result.success(Unit) }
    override suspend fun register(token: String): Result<Unit> = Result.success(Unit)
}
