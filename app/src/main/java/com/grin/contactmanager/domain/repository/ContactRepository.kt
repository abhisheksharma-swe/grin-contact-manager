package com.grin.contactmanager.domain.repository

import com.grin.contactmanager.domain.model.Contact
import com.grin.contactmanager.domain.model.ContactDraft
import com.grin.contactmanager.domain.model.ImportResult
import kotlinx.coroutines.flow.Flow

/** Operates on the signed-in user's own contacts. Failures carry a [com.grin.contactmanager.domain.model.ContactError]. */
interface ContactRepository {
    fun observeContacts(): Flow<List<Contact>>

    /** Emits `null` when the contact does not exist (for example after it was deleted). */
    fun observeContact(id: String): Flow<Contact?>

    /** Fails with `ContactError.Duplicate` if the phone number is already used. */
    suspend fun addContact(draft: ContactDraft): Result<Contact>

    /** Changing the phone number moves the contact to its new id atomically. */
    suspend fun updateContact(id: String, draft: ContactDraft): Result<Unit>

    /** Adds each draft, skipping numbers that already exist. One failure does not stop the rest. */
    suspend fun importContacts(drafts: List<ContactDraft>): ImportResult

    suspend fun setFavorite(id: String, favorite: Boolean): Result<Unit>

    suspend fun deleteContact(id: String): Result<Unit>
}
