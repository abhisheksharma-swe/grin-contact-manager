package com.grin.contactmanager.presentation.dashboard

import kotlinx.coroutines.test.runTest
import com.grin.contactmanager.domain.model.ContactError
import com.grin.contactmanager.domain.model.ContactSource
import com.grin.contactmanager.presentation.auth.MainDispatcherRule
import com.grin.contactmanager.presentation.contacts.FakeContactRepository
import com.grin.contactmanager.presentation.contacts.contact
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DashboardViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val sync = FakeSyncRepository()
    private fun vm(repo: com.grin.contactmanager.domain.repository.ContactRepository = FakeContactRepository()) =
        DashboardViewModel(repo, sync)

    @Test fun `counts by source and lists newest first`() {
        val repo = FakeContactRepository(
            listOf(
                contact("A", "+15550001", createdAt = 1),
                contact("B", "+15550002", source = ContactSource.DEVICE, createdAt = 4),
                contact("C", "+15550003", createdAt = 3),
                contact("D", "+15550004", createdAt = 2),
            ),
        )
        val s = vm(repo).state.value
        assertFalse(s.isLoading)
        assertEquals(4, s.total)
        assertEquals(3, s.manual)
        assertEquals(1, s.device)
        assertEquals(listOf("B", "C", "D"), s.recent.map { it.name })
    }

    @Test fun `updates live`() {
        val repo = FakeContactRepository()
        val vm = vm(repo)
        assertEquals(0, vm.state.value.total)
        repo.contacts.value = listOf(contact("A", "+15550001"))
        assertEquals(1, vm.state.value.total)
    }

    @Test fun `manual sync updates the last sync time`() {
        val vm = vm()
        vm.syncNow()
        assertEquals(1, sync.syncs)
        assertFalse(vm.state.value.syncFailed)
        assertEquals(1_000L, vm.state.value.lastSyncMillis)
        assertFalse(vm.state.value.isSyncing)
    }

    @Test fun `failed sync is shown and keeps the old time`() {
        sync.result = Result.failure(ContactError.Network)
        val vm = vm()
        vm.syncNow()
        assertTrue(vm.state.value.syncFailed)
        assertNull(vm.state.value.lastSyncMillis)
        assertFalse(vm.state.value.isSyncing)
    }

    @Test fun `a later successful sync from elsewhere clears the failure`() = runTest {
        sync.result = Result.failure(ContactError.Network)
        val vm = vm()
        vm.syncNow()
        assertTrue(vm.state.value.syncFailed)

        sync.result = Result.success(3)
        sync.sync()
        assertFalse(vm.state.value.syncFailed)
    }

    @Test fun `falls back to the synced snapshot when the live feed fails`() {
        sync.cached.value = listOf(contact("Cached", "+15550009"))
        val failing = object : com.grin.contactmanager.domain.repository.ContactRepository by FakeContactRepository() {
            override fun observeContacts(): Flow<List<com.grin.contactmanager.domain.model.Contact>> = flow { throw ContactError.Network }
        }
        val s = vm(failing).state.value
        assertTrue(s.isOffline)
        assertEquals(1, s.total)
        assertEquals(ContactError.Network, s.error)
    }
}
