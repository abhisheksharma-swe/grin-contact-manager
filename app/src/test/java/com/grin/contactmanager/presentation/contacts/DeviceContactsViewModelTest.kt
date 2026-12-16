package com.grin.contactmanager.presentation.contacts

import kotlinx.coroutines.CompletableDeferred
import com.grin.contactmanager.domain.model.ContactSource
import com.grin.contactmanager.domain.model.DeviceContact
import com.grin.contactmanager.domain.repository.DeviceContactRepository
import com.grin.contactmanager.presentation.auth.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DeviceContactsViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private class FakeDevice(var contacts: List<DeviceContact>, var fail: Exception? = null) : DeviceContactRepository {
        var reads = 0
        var gate: CompletableDeferred<Unit>? = null
        override suspend fun readContacts(): List<DeviceContact> {
            reads++
            gate?.await()
            fail?.let { throw it }
            return contacts
        }
    }

    private val device = FakeDevice(
        listOf(DeviceContact("Ann", "+1 555 0001 00"), DeviceContact("Ben", "+1 555 0002 00"), DeviceContact("Cat", "bad")),
    )
    private val repo = FakeContactRepository()
    private fun vm() = DeviceContactsViewModel(device, repo)

    @Test fun `nothing is read before permission`() {
        val vm = vm()
        assertEquals(DeviceAccess.NEEDS_CONSENT, vm.state.value.access)
        assertEquals(0, device.reads)
    }

    @Test fun `denied permission never reads contacts`() {
        val vm = vm()
        vm.onPermissionResult(false)
        assertEquals(DeviceAccess.DENIED, vm.state.value.access)
        assertEquals(0, device.reads)
    }

    @Test fun `granted permission loads and drops unusable numbers`() {
        val vm = vm()
        vm.onPermissionResult(true)
        assertEquals(listOf("Ann", "Ben"), vm.state.value.items.map { it.contact.name })
    }

    @Test fun `security exception moves to denied`() {
        device.fail = SecurityException("revoked")
        val vm = vm()
        vm.onPermissionResult(true)
        assertEquals(DeviceAccess.DENIED, vm.state.value.access)
        assertTrue(vm.state.value.loadFailed)
    }

    @Test fun `only selected contacts are imported as device source`() {
        val vm = vm()
        vm.onPermissionResult(true)
        vm.toggle(vm.state.value.items[0])
        vm.importSelected()
        assertEquals(1, repo.contacts.value.size)
        assertEquals(ContactSource.DEVICE, repo.contacts.value[0].source)
        assertEquals(1, vm.state.value.result?.added)
        assertTrue(vm.state.value.selected.isEmpty())
    }

    @Test fun `import with empty selection does nothing`() {
        val vm = vm()
        vm.onPermissionResult(true)
        vm.importSelected()
        assertTrue(repo.contacts.value.isEmpty())
    }

    @Test fun `already added contacts cannot be selected`() {
        repo.contacts.value = listOf(contact("Ann", "+15550001" + "00"))
        val vm = vm()
        vm.onPermissionResult(true)
        val ann = vm.state.value.items.first { it.contact.name == "Ann" }
        assertTrue(ann.alreadyAdded)
        vm.toggle(ann)
        assertFalse(ann.key in vm.state.value.selected)
    }

    @Test fun `select all skips already added and respects search`() {
        val vm = vm()
        vm.onPermissionResult(true)
        vm.onQueryChange("ben")
        vm.selectAllVisible()
        assertEquals(1, vm.state.value.selected.size)
    }

    @Test fun `filter splits added and not added contacts`() {
        repo.contacts.value = listOf(contact("Ann", "+15550001" + "00"))
        val vm = vm()
        vm.onPermissionResult(true)
        vm.onFilterChange(DeviceFilter.ADDED)
        assertEquals(listOf("Ann"), vm.state.value.visibleItems.map { it.contact.name })
        vm.onFilterChange(DeviceFilter.NOT_ADDED)
        assertEquals(listOf("Ben"), vm.state.value.visibleItems.map { it.contact.name })
    }

    @Test fun `a repeated grant while loading does not read again`() {
        device.gate = CompletableDeferred()
        val vm = vm()
        vm.onPermissionResult(true)
        vm.onPermissionResult(true)
        device.gate?.complete(Unit)
        assertEquals(1, device.reads)
        assertFalse(vm.state.value.isLoading)
    }
}
