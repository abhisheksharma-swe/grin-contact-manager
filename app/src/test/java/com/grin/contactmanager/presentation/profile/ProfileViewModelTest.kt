package com.grin.contactmanager.presentation.profile

import com.grin.contactmanager.presentation.auth.MainDispatcherRule
import com.grin.contactmanager.domain.model.AuthError
import com.grin.contactmanager.domain.model.AuthSession
import com.grin.contactmanager.domain.model.Role
import com.grin.contactmanager.domain.model.UserProfile
import com.grin.contactmanager.presentation.admin.FakeUserRepository
import com.grin.contactmanager.presentation.auth.FakeAuthRepository
import com.grin.contactmanager.utils.ValidationError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ProfileViewModelTest {
    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val auth = FakeAuthRepository().apply {
        session.value = AuthSession("u1", "u1@example.com", null, isAnonymous = false)
    }
    private val users = FakeUserRepository().apply {
        users.value = listOf(UserProfile("u1", "Asha", "u1@example.com", "asha", null, "password", Role.USER, 0L, city = "Pune"))
    }
    private val viewModel by lazy { ProfileViewModel(auth, users) }

    @Test
    fun `fields show the stored profile until edited`() {
        assertEquals("Asha", viewModel.state.value.value(ProfileField.NAME))
        assertEquals("Pune", viewModel.state.value.value(ProfileField.CITY))
        assertFalse(viewModel.state.value.hasUnsavedChanges)
    }

    @Test
    fun `only changed fields are written`() {
        viewModel.onFieldChange(ProfileField.COMPANY, "  GRIN  ")
        viewModel.onFieldChange(ProfileField.CITY, "Pune")
        viewModel.save()

        assertEquals(mapOf("company" to "GRIN"), users.profileChanges)
        assertTrue(viewModel.state.value.isSaved)
    }

    @Test
    fun `an optional field can be cleared`() {
        viewModel.onFieldChange(ProfileField.CITY, "")
        viewModel.save()

        assertEquals(mapOf("city" to ""), users.profileChanges)
    }

    @Test
    fun `saving with no changes writes nothing`() {
        viewModel.save()

        assertNull(users.profileChanges)
        assertTrue(viewModel.state.value.isSaved)
    }

    @Test
    fun `a blank name is rejected`() {
        viewModel.onFieldChange(ProfileField.NAME, "   ")
        viewModel.save()

        assertEquals(ValidationError.Empty, viewModel.state.value.nameError)
        assertNull(users.profileChanges)
    }

    @Test
    fun `an invalid phone number is rejected`() {
        viewModel.onFieldChange(ProfileField.PHONE, "12")
        viewModel.save()

        assertEquals(ValidationError.InvalidPhoneNumber, viewModel.state.value.phoneError)
        assertNull(users.profileChanges)
    }

    @Test
    fun `input is capped at the length the rules allow`() {
        viewModel.onFieldChange(ProfileField.BIO, "a".repeat(400))

        assertEquals(300, viewModel.state.value.value(ProfileField.BIO).length)
    }

    @Test
    fun `a rejected save keeps the form and shows the error`() {
        users.profileFailure = AuthError.PermissionDenied
        viewModel.onFieldChange(ProfileField.JOB_TITLE, "Engineer")
        viewModel.save()

        assertFalse(viewModel.state.value.isSaved)
        assertEquals(AuthError.PermissionDenied, viewModel.state.value.error)
        assertEquals("Engineer", viewModel.state.value.value(ProfileField.JOB_TITLE))
    }
}
