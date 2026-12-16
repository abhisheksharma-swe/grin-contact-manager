package com.grin.contactmanager.presentation.contacts

import androidx.lifecycle.SavedStateHandle
import com.grin.contactmanager.domain.model.ContactError
import com.grin.contactmanager.presentation.auth.MainDispatcherRule
import com.grin.contactmanager.utils.ValidationError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ContactFormViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val existing = contact("Ada", "+15550001", "ada@math.org")
    private val repo = FakeContactRepository(listOf(existing, contact("Bob", "+15550002")))

    private fun addVm() = ContactFormViewModel(SavedStateHandle(), repo)
    private fun editVm(id: String = existing.id) =
        ContactFormViewModel(SavedStateHandle(mapOf(ContactDetailViewModel.ARG_CONTACT_ID to id)), repo)

    @Test fun `empty form shows field errors and does not save`() {
        val vm = addVm()
        vm.save()
        val s = vm.state.value
        assertNotNull(s.nameError)
        assertNotNull(s.phoneError)
        assertNull(s.emailError)
        assertFalse(s.isSaved)
        assertEquals(2, repo.contacts.value.size)
    }

    @Test fun `invalid email is rejected`() {
        val vm = addVm()
        vm.onNameChange("Cy"); vm.onPhoneChange("+15550003"); vm.onEmailChange("nope")
        vm.save()
        assertNotNull(vm.state.value.emailError)
        assertFalse(vm.state.value.isSaved)
    }

    @Test fun `valid contact is added`() {
        val vm = addVm()
        vm.onNameChange("Cy"); vm.onPhoneChange("+1 555 0003 00")
        vm.save()
        assertTrue(vm.state.value.isSaved)
        assertEquals(3, repo.contacts.value.size)
    }

    @Test fun `duplicate phone is reported`() {
        val vm = addVm()
        vm.onNameChange("Other"); vm.onPhoneChange("+15550001")
        vm.save()
        assertEquals(ContactError.Duplicate, vm.state.value.error)
        assertFalse(vm.state.value.isSaved)
    }

    @Test fun `editing preloads the contact`() {
        val s = editVm().state.value
        assertTrue(s.isEditing)
        assertFalse(s.isLoading)
        assertEquals("Ada", s.name)
        assertEquals("ada@math.org", s.email)
    }

    @Test fun `editing a missing contact reports not found`() {
        assertEquals(ContactError.NotFound, editVm("+999999999").state.value.error)
    }

    @Test fun `editing saves changes`() {
        val vm = editVm()
        vm.onNameChange("Ada L")
        vm.save()
        assertTrue(vm.state.value.isSaved)
        assertEquals("Ada L", repo.contacts.value.first { it.id == existing.id }.name)
    }

    @Test fun `editing the phone onto another contact is a duplicate`() {
        val vm = editVm()
        vm.onPhoneChange("+15550002")
        vm.save()
        assertEquals(ContactError.Duplicate, vm.state.value.error)
    }

    @Test fun `typing clears the previous error`() {
        val vm = addVm()
        vm.save()
        vm.onNameChange("C")
        assertNull(vm.state.value.nameError)
    }

    @Test fun `name error type is validation`() {
        val vm = addVm()
        vm.onPhoneChange("+15550009")
        vm.save()
        assertTrue(vm.state.value.nameError is ValidationError)
    }

    @Test fun `typed input survives process recreation`() {
        val handle = SavedStateHandle()
        ContactFormViewModel(handle, repo).apply {
            onNameChange("Cy")
            onPhoneChange("+15550003")
        }
        val restored = ContactFormViewModel(handle, repo).state.value
        assertEquals("Cy", restored.name)
        assertEquals("+15550003", restored.phoneNumber)
        assertTrue(restored.hasUnsavedChanges)
    }

    @Test fun `unsaved edits win over the stored contact after recreation`() {
        val handle = SavedStateHandle(mapOf(ContactDetailViewModel.ARG_CONTACT_ID to existing.id))
        ContactFormViewModel(handle, repo).onNameChange("Ada L")
        val restored = ContactFormViewModel(handle, repo).state.value
        assertEquals("Ada L", restored.name)
        assertEquals("ada@math.org", restored.email)
        assertTrue(restored.hasUnsavedChanges)
    }
}
