package com.grin.contactmanager.presentation.contacts

import com.grin.contactmanager.domain.model.ContactError
import com.grin.contactmanager.domain.model.ContactFilter
import com.grin.contactmanager.presentation.auth.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ContactListViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val ada = contact("Ada", "+15550001")
    private val bob = contact("Bob", "+15550002")
    private val repo = FakeContactRepository(listOf(bob, ada))

    private fun viewModel() = ContactListViewModel(repo)

    @Test fun `loads and sorts contacts`() {
        val state = viewModel().state.value
        assertFalse(state.isLoading)
        assertEquals(listOf("Ada", "Bob"), state.visibleContacts.map { it.name })
    }

    @Test fun `empty repository is not an error`() {
        val state = ContactListViewModel(FakeContactRepository()).state.value
        assertTrue(state.allContacts.isEmpty())
        assertNull(state.error)
    }

    @Test fun `query narrows the visible list`() {
        val vm = viewModel()
        vm.onQueryChange("bo")
        assertEquals(listOf("Bob"), vm.state.value.visibleContacts.map { it.name })
        assertTrue(vm.state.value.hasActiveSearch)
    }

    @Test fun `new contacts appear while searching`() {
        val vm = viewModel()
        vm.onQueryChange("bo")
        repo.contacts.value += contact("Bobby", "+15550003")
        assertEquals(listOf("Bob", "Bobby"), vm.state.value.visibleContacts.map { it.name })
    }

    @Test fun `filter is applied`() {
        val vm = viewModel()
        vm.onFilterChange(ContactFilter.WITH_EMAIL)
        assertTrue(vm.state.value.visibleContacts.isEmpty())
    }

    @Test fun `delete needs confirmation`() {
        val vm = viewModel()
        vm.requestDelete(ada)
        assertTrue(repo.deleted.isEmpty())
        vm.dismissDelete()
        vm.confirmDelete()
        assertTrue(repo.deleted.isEmpty())
    }

    @Test fun `confirmed delete removes the contact`() {
        val vm = viewModel()
        vm.requestDelete(ada)
        vm.confirmDelete()
        assertEquals(listOf(ada.id), repo.deleted)
        assertEquals(listOf("Bob"), vm.state.value.visibleContacts.map { it.name })
        assertEquals(ContactMessage.Deleted("Ada"), vm.state.value.message)
        assertNull(vm.state.value.pendingDelete)
    }

    @Test fun `failed delete reports the error and keeps the contact`() {
        val vm = viewModel()
        repo.failure = ContactError.PermissionDenied
        vm.requestDelete(ada)
        vm.confirmDelete()
        assertEquals(ContactMessage.Failed(ContactError.PermissionDenied), vm.state.value.message)
        assertEquals(2, vm.state.value.allContacts.size)
        vm.messageShown()
        assertNull(vm.state.value.message)
    }
}
