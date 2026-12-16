package com.grin.contactmanager.domain

import com.grin.contactmanager.domain.model.SyncEvent
import com.grin.contactmanager.presentation.dashboard.FakeSyncRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SyncHistoryTest {
    private val repo = FakeSyncRepository()

    private fun event(success: Boolean, at: Long) = SyncEvent(id = "e$at", ownerId = "u1", success = success, count = 1, atMillis = at)

    @Test fun `last sync comes from history when nothing is stored on the device`() = runTest {
        repo.events.value = listOf(event(false, 900L), event(true, 500L))
        val history = repo.observeHistory {}.take(2).toList().last()
        assertEquals(500L, history.lastSyncMillis)
    }

    @Test fun `the newer of the two times wins`() = runTest {
        repo.last.value = 800L
        repo.events.value = listOf(event(true, 500L))
        assertEquals(800L, repo.observeHistory {}.take(2).toList().last().lastSyncMillis)
    }

    @Test fun `never synced stays empty`() = runTest {
        assertEquals(null, repo.observeHistory {}.first().lastSyncMillis)
    }
}
