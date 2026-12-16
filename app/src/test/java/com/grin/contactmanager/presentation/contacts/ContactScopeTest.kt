package com.grin.contactmanager.presentation.contacts

import com.grin.contactmanager.domain.model.Contact
import com.grin.contactmanager.domain.model.ContactDraft
import com.grin.contactmanager.domain.model.ContactSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactScopeTest {
    private val day = 24L * 60 * 60 * 1000
    private val now = 1_000 * day

    private fun contact(id: String, createdDaysAgo: Int, updatedDaysAgo: Int = createdDaysAgo, favorite: Boolean = false) =
        Contact(id, id, id, id, null, ContactSource.MANUAL, "u", now - createdDaysAgo * day, now - updatedDaysAgo * day, favorite)

    @Test
    fun `favoriting an old contact does not make it recent`() {
        val old = contact("old", createdDaysAgo = 200, updatedDaysAgo = 0, favorite = true)
        assertTrue(listOf(old).inScope(ContactScope.RECENT, now).isEmpty())
    }

    @Test
    fun `recent is newest first`() {
        val list = listOf(contact("a", 10), contact("b", 2), contact("c", 40))
        assertEquals(listOf("b", "a"), list.inScope(ContactScope.RECENT, now).map { it.id })
    }

    @Test
    fun `favorites contains only favorites`() {
        val list = listOf(contact("a", 1), contact("b", 1, favorite = true))
        assertEquals(listOf("b"), list.inScope(ContactScope.FAVORITES, now).map { it.id })
    }

    @Test
    fun sections() {
        assertEquals("A", sectionOf("ada"))
        assertEquals("B", sectionOf("  Bob"))
        assertEquals("#", sectionOf("42 Taxi"))
        assertEquals("#", sectionOf(""))
    }

    @Test
    fun `an untouched form has no unsaved changes`() {
        assertFalse(ContactFormUiState().hasUnsavedChanges)
        val original = ContactDraft("Ada", "+1415", null)
        assertFalse(ContactFormUiState(isEditing = true, name = "Ada", phoneNumber = "+1415", original = original).hasUnsavedChanges)
    }

    @Test
    fun `typing makes the form dirty and saving clears it`() {
        assertTrue(ContactFormUiState(name = "A").hasUnsavedChanges)
        assertFalse(ContactFormUiState(name = "A", isSaved = true).hasUnsavedChanges)
    }
}
