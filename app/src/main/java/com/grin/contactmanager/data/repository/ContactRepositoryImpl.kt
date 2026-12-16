package com.grin.contactmanager.data.repository

import com.google.firebase.firestore.Source
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.DocumentReference
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import com.grin.contactmanager.data.remote.observe
import com.grin.contactmanager.data.remote.observeList
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

import com.grin.contactmanager.data.remote.FirestorePaths
import com.grin.contactmanager.data.remote.toContact
import com.grin.contactmanager.data.remote.toContactError
import com.grin.contactmanager.domain.model.Contact
import com.grin.contactmanager.domain.model.ImportResult
import com.grin.contactmanager.domain.model.ContactDraft
import com.grin.contactmanager.domain.model.ContactError
import com.grin.contactmanager.domain.model.ContactSource
import com.grin.contactmanager.domain.repository.ContactRepository
import com.grin.contactmanager.utils.PhoneNormalizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

@Singleton
class ContactRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) : ContactRepository {

    private val ownerId: String
        get() = auth.currentUser?.uid ?: throw ContactError.PermissionDenied

    private val contacts: CollectionReference
        get() = firestore.collection(FirestorePaths.USERS).document(ownerId).collection(FirestorePaths.CONTACTS)

    // Built inside flow {} so a missing user fails the collector, not the caller.
    override fun observeContacts(): Flow<List<Contact>> = flow {
        emitAll(contacts.observeList({ it.toContactError() }) { it.toContact() })
    }

    override fun observeContact(id: String): Flow<Contact?> = flow {
        emitAll(contacts.document(id).observe({ it.toContactError() }) { it.toContact() })
    }

    override suspend fun addContact(draft: ContactDraft): Result<Contact> = runContact {
        val normalized = PhoneNormalizer.normalize(draft.phoneNumber) ?: throw ContactError.InvalidPhone
        val reference = contacts.document(normalized)

        // The transaction makes "check, then create" atomic, so two concurrent adds of the same
        // number cannot both succeed.
        val created = try {
            firestore.runTransaction { transaction ->
                val taken = (listOf(normalized) + PhoneNormalizer.legacyKeys(normalized))
                    .any { transaction.get(contacts.document(it)).exists() }
                if (taken) {
                    false
                } else {
                    transaction.set(reference, newContactData(normalized, draft, ownerId))
                    true
                }
            }.await()
        } catch (e: FirebaseFirestoreException) {
            if (e.code != FirebaseFirestoreException.Code.UNAVAILABLE) throw e
            return@runContact addOffline(normalized, draft)
        }

        if (!created) throw ContactError.Duplicate
        reference.get().await().toContact() ?: throw ContactError.Unknown
    }

    override suspend fun updateContact(id: String, draft: ContactDraft): Result<Unit> = runContact {
        val normalized = PhoneNormalizer.normalize(draft.phoneNumber) ?: throw ContactError.InvalidPhone
        val oldReference = contacts.document(id)
        val legacyKeys = PhoneNormalizer.legacyKeys(normalized)
        // A contact saved under an old spelling of the same number is edited where it is.
        val sameNumber = normalized == id || id in legacyKeys
        val newReference = contacts.document(normalized)

        val outcome = try {
            firestore.runTransaction { transaction ->
                // All reads must happen before any write.
                val old = transaction.get(oldReference)
                val taken = !sameNumber &&
                    (listOf(normalized) + legacyKeys).any { transaction.get(contacts.document(it)).exists() }
                when {
                    !old.exists() -> UpdateOutcome.NOT_FOUND
                    sameNumber -> {
                        transaction.update(
                            oldReference,
                            mapOf(
                                "name" to draft.name.trim(),
                                "phoneNumber" to draft.phoneNumber.trim(),
                                "email" to draft.email?.trim()?.ifEmpty { null },
                                "updatedAt" to FieldValue.serverTimestamp(),
                            ),
                        )
                        UpdateOutcome.UPDATED
                    }
                    taken -> UpdateOutcome.DUPLICATE
                    else -> {
                        // The phone number is the id, so changing it means moving the document.
                        transaction.delete(oldReference)
                        transaction.set(
                            newReference,
                            newContactData(normalized, draft, ownerId).toMutableMap().apply {
                                put("source", old.getString("source") ?: ContactSource.MANUAL.name)
                                old.getTimestamp("createdAt")?.let { put("createdAt", it) }
                                if (old.getBoolean("favorite") == true) put("favorite", true)
                            },
                        )
                        UpdateOutcome.UPDATED
                    }
                }
            }.await()
        } catch (e: FirebaseFirestoreException) {
            if (e.code != FirebaseFirestoreException.Code.UNAVAILABLE) throw e
            updateOffline(id, normalized, draft)
        }

        when (outcome) {
            UpdateOutcome.UPDATED -> Unit
            UpdateOutcome.DUPLICATE -> throw ContactError.Duplicate
            UpdateOutcome.NOT_FOUND -> throw ContactError.NotFound
        }
    }

    /*
     * Transactions need the server, so offline the duplicate check uses the local cache and the write
     * is queued. If the number turns out to exist on the server, the security rules reject the queued
     * write, so an existing contact is never overwritten.
     */
    private suspend fun addOffline(normalized: String, draft: ContactDraft): Contact {
        if (isCached(listOf(normalized) + PhoneNormalizer.legacyKeys(normalized))) throw ContactError.Duplicate
        contacts.document(normalized).set(newContactData(normalized, draft, ownerId))
        val now = System.currentTimeMillis()
        return Contact(
            id = normalized,
            name = draft.name.trim(),
            phoneNumber = draft.phoneNumber.trim(),
            normalizedPhone = normalized,
            email = draft.email?.trim()?.ifEmpty { null },
            source = draft.source,
            ownerId = ownerId,
            createdAtMillis = now,
            updatedAtMillis = now,
        )
    }

    private suspend fun updateOffline(id: String, normalized: String, draft: ContactDraft): UpdateOutcome {
        val oldReference = contacts.document(id)
        val old = cached(oldReference) ?: throw ContactError.Network
        if (!old.exists()) return UpdateOutcome.NOT_FOUND

        val legacyKeys = PhoneNormalizer.legacyKeys(normalized)
        if (normalized == id || id in legacyKeys) {
            oldReference.update(
                mapOf(
                    "name" to draft.name.trim(),
                    "phoneNumber" to draft.phoneNumber.trim(),
                    "email" to draft.email?.trim()?.ifEmpty { null },
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            return UpdateOutcome.UPDATED
        }
        if (isCached(listOf(normalized) + legacyKeys)) return UpdateOutcome.DUPLICATE

        val moved = newContactData(normalized, draft, ownerId).toMutableMap().apply {
            put("source", old.getString("source") ?: ContactSource.MANUAL.name)
            old.getTimestamp("createdAt")?.let { put("createdAt", it) }
            if (old.getBoolean("favorite") == true) put("favorite", true)
        }
        firestore.batch().delete(oldReference).set(contacts.document(normalized), moved).commit()
        return UpdateOutcome.UPDATED
    }

    private suspend fun isCached(ids: List<String>): Boolean =
        ids.any { cached(contacts.document(it))?.exists() == true }

    /** Null when the local cache knows nothing about this document. */
    private suspend fun cached(reference: DocumentReference): DocumentSnapshot? = try {
        reference.get(Source.CACHE).await()
    } catch (e: FirebaseFirestoreException) {
        null
    }

    override suspend fun importContacts(drafts: List<ContactDraft>): ImportResult {
        var added = 0
        var duplicates = 0
        var failed = 0
        for (draft in drafts) {
            addContact(draft).fold(
                onSuccess = { added++ },
                onFailure = { if (it == ContactError.Duplicate) duplicates++ else failed++ },
            )
        }
        return ImportResult(added, duplicates, failed)
    }

    override suspend fun setFavorite(id: String, favorite: Boolean): Result<Unit> = runContact {
        val write = contacts.document(id)
            .update(mapOf("favorite" to favorite, "updatedAt" to FieldValue.serverTimestamp()))
        // Offline, the write is queued and applied locally; its task only completes after reconnecting.
        withTimeoutOrNull(WRITE_ACK_TIMEOUT_MS) { write.await() }
    }

    override suspend fun deleteContact(id: String): Result<Unit> = runContact {
        val write = contacts.document(id).delete()
        withTimeoutOrNull(WRITE_ACK_TIMEOUT_MS) { write.await() }
    }

    private fun newContactData(normalized: String, draft: ContactDraft, ownerId: String): Map<String, Any?> = mapOf(
        "id" to normalized,
        "name" to draft.name.trim(),
        "phoneNumber" to draft.phoneNumber.trim(),
        "normalizedPhone" to normalized,
        "email" to draft.email?.trim()?.ifEmpty { null },
        "source" to draft.source.name,
        "ownerId" to ownerId,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private inline fun <T> runContact(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Contact operation failed", e)
        Result.failure(e.toContactError())
    }

    private enum class UpdateOutcome { UPDATED, DUPLICATE, NOT_FOUND }

    private companion object {
        const val TAG = "ContactRepository"
        const val WRITE_ACK_TIMEOUT_MS = 4_000L
    }
}
