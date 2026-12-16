package com.grin.contactmanager.presentation.contacts

import androidx.lifecycle.SavedStateHandle
import com.grin.contactmanager.presentation.auth.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ContactDetailViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val ada = contact("Ada", "+15550001")
    private val repo = FakeContactRepository(listOf(ada))

    private fun vm(id: String = ada.id) =
        ContactDetailViewModel(SavedStateHandle(mapOf(ContactDetailViewModel.ARG_CONTACT_ID to id)), repo)

    @Test fun `shows the contact`() {
        val s = vm().state.value
        assertEquals(ada, s.contact)
        assertFalse(s.isLoading)
    }

    @Test fun `unknown id is not found`() = assertTrue(vm("missing").state.value.isNotFound)

    @Test fun `delete requires confirmation then marks deleted`() {
        val vm = vm()
        vm.requestDelete()
        assertTrue(vm.state.value.showDeleteConfirmation)
        assertTrue(repo.deleted.isEmpty())
        vm.confirmDelete()
        assertEquals(listOf(ada.id), repo.deleted)
        assertTrue(vm.state.value.isDeleted)
        assertFalse(vm.state.value.isNotFound)
    }

    @Test fun `cancelling keeps the contact`() {
        val vm = vm()
        vm.requestDelete()
        vm.dismissDelete()
        assertFalse(vm.state.value.showDeleteConfirmation)
        assertTrue(repo.deleted.isEmpty())
    }
}
