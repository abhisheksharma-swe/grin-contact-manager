package com.grin.contactmanager.presentation.contacts

import com.grin.contactmanager.domain.model.Contact
import com.grin.contactmanager.domain.model.ContactDraft
import com.grin.contactmanager.domain.model.ContactError
import com.grin.contactmanager.domain.model.ContactSource
import com.grin.contactmanager.domain.model.ImportResult
import com.grin.contactmanager.domain.repository.ContactRepository
import com.grin.contactmanager.utils.PhoneNormalizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

fun contact(
    name: String,
    phone: String = "+1555000${name.length}${name.first().code}",
    email: String? = null,
    source: ContactSource = ContactSource.MANUAL,
    createdAt: Long = 0L,
) = Contact(
    id = phone,
    name = name,
    phoneNumber = phone,
    normalizedPhone = phone,
    email = email,
    source = source,
    ownerId = "u1",
    createdAtMillis = createdAt,
    updatedAtMillis = createdAt,
)

/** In-memory repository that enforces the same duplicate rule as the real one. */
class FakeContactRepository(initial: List<Contact> = emptyList()) : ContactRepository {
    val contacts = MutableStateFlow(initial)
    var failure: ContactError? = null
    val deleted = mutableListOf<String>()

    override fun observeContacts(): Flow<List<Contact>> = contacts

    override fun observeContact(id: String): Flow<Contact?> = contacts.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun addContact(draft: ContactDraft): Result<Contact> {
        failure?.let { return Result.failure(it) }
        val id = PhoneNormalizer.normalize(draft.phoneNumber) ?: return Result.failure(ContactError.InvalidPhone)
        if (contacts.value.any { it.id == id }) return Result.failure(ContactError.Duplicate)
        val created = contact(draft.name, id, draft.email, draft.source)
        contacts.value += created
        return Result.success(created)
    }

    override suspend fun updateContact(id: String, draft: ContactDraft): Result<Unit> {
        failure?.let { return Result.failure(it) }
        val newId = PhoneNormalizer.normalize(draft.phoneNumber) ?: return Result.failure(ContactError.InvalidPhone)
        if (newId != id && contacts.value.any { it.id == newId }) return Result.failure(ContactError.Duplicate)
        contacts.value = contacts.value.map { if (it.id == id) contact(draft.name, newId, draft.email) else it }
        return Result.success(Unit)
    }

    override suspend fun importContacts(drafts: List<ContactDraft>): ImportResult {
        var added = 0; var dup = 0; var failed = 0
        for (d in drafts) addContact(d).fold({ added++ }, { if (it == ContactError.Duplicate) dup++ else failed++ })
        return ImportResult(added, dup, failed)
    }

    override suspend fun setFavorite(id: String, favorite: Boolean): Result<Unit> {
        failure?.let { return Result.failure(it) }
        contacts.value = contacts.value.map { if (it.id == id) it.copy(favorite = favorite) else it }
        return Result.success(Unit)
    }

    override suspend fun deleteContact(id: String): Result<Unit> {
        failure?.let { return Result.failure(it) }
        deleted += id
        contacts.value = contacts.value.filterNot { it.id == id }
        return Result.success(Unit)
    }
}
