package com.grin.contactmanager.data.repository

import com.grin.contactmanager.data.local.SyncPreferences
import com.grin.contactmanager.domain.model.ContactDraft
import com.grin.contactmanager.domain.model.ContactError
import com.grin.contactmanager.domain.model.ContactSource
import com.grin.contactmanager.domain.model.DeviceContact
import com.grin.contactmanager.domain.repository.ContactRepository
import com.grin.contactmanager.domain.repository.DeviceContactRepository
import com.grin.contactmanager.utils.PhoneNormalizer
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject

class DeviceContactUploader @Inject constructor(
    private val deviceContacts: DeviceContactRepository,
    private val contacts: ContactRepository,
    private val preferences: SyncPreferences,
) {
    /** Returns how many contacts were added. */
    suspend fun upload(uid: String, existingIds: Set<String>): Int {
        if (!preferences.uploadEnabled(uid).first()) return 0
        val device = try {
            deviceContacts.readContacts()
        } catch (e: SecurityException) {
            // Permission was revoked after the switch was turned on. Downloading still works.
            return 0
        }

        val handled = mutableSetOf<String>()
        try {
            return addMissing(device, existingIds, preferences.handledNumbers(uid), handled, contacts)
        } finally {
            withContext(NonCancellable) { preferences.addHandledNumbers(uid, handled) }
        }
    }
}

/**
 * Numbers in [previous] were dealt with by an earlier sync. They are skipped even if they are no longer
 * in [existingIds], otherwise a contact deleted in the app would come back on the next sync.
 */
internal suspend fun addMissing(
    device: List<DeviceContact>,
    existingIds: Set<String>,
    previous: Set<String>,
    handled: MutableSet<String>,
    contacts: ContactRepository,
): Int {
    val existing = existingIds.mapTo(HashSet()) { PhoneNormalizer.normalize(it) ?: it }
    val seen = previous.mapTo(HashSet()) { PhoneNormalizer.normalize(it) ?: it }
    var added = 0
    for (contact in device) {
        val number = PhoneNormalizer.normalize(contact.phoneNumber) ?: continue
        if (number in seen || number in handled) continue
        if (number in existing) {
            handled += number
            continue
        }
        contacts.addContact(ContactDraft(contact.name, contact.phoneNumber, null, ContactSource.DEVICE)).fold(
            onSuccess = {
                added++
                handled += number
            },
            onFailure = {
                when (it) {
                    ContactError.Duplicate -> handled += number
                    ContactError.Network, ContactError.PermissionDenied -> throw it
                    else -> Unit
                }
            },
        )
    }
    return added
}
