package com.grin.contactmanager.domain.model

enum class ContactSource { MANUAL, DEVICE }

data class Contact(
    /** Equal to [normalizedPhone]; this is what makes duplicates impossible. */
    val id: String,
    val name: String,
    val phoneNumber: String,
    val normalizedPhone: String,
    val email: String?,
    val source: ContactSource,
    val ownerId: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val favorite: Boolean = false,
)

data class ContactDraft(
    val name: String,
    val phoneNumber: String,
    val email: String?,
    val source: ContactSource = ContactSource.MANUAL,
)

/** A contact read from the phone's address book. Never uploaded unless the user selects and imports it. */
data class DeviceContact(val name: String, val phoneNumber: String)

data class ImportResult(val added: Int, val skippedDuplicates: Int, val failed: Int)
