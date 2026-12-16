package com.grin.contactmanager.domain

import com.grin.contactmanager.domain.model.SyncEvent
import com.grin.contactmanager.domain.repository.SyncRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart

data class SyncHistory(val lastSyncMillis: Long?, val events: List<SyncEvent>)

/**
 * Last sync time together with the recent attempts. The time is stored on the device, so it is
 * emitted straight away and keeps updating even if the events cannot be loaded.
 */
fun SyncRepository.observeHistory(onEventsError: (Throwable) -> Unit): Flow<SyncHistory> =
    combine(
        lastSyncMillis,
        observeEvents().catch { onEventsError(it) }.onStart { emit(emptyList()) },
    ) { local, events ->
        // The local time is gone after a logout or reinstall, but the history in Firestore is not.
        val recorded = events.filter { it.success && it.atMillis > 0 }.maxOfOrNull { it.atMillis }
        SyncHistory(listOfNotNull(local, recorded).maxOrNull(), events)
    }
