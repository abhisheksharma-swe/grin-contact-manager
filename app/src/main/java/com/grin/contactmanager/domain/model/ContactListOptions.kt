package com.grin.contactmanager.domain.model

enum class ContactFilter {
    ALL, MANUAL, DEVICE, WITH_EMAIL;

    fun matches(contact: Contact): Boolean = when (this) {
        ALL -> true
        MANUAL -> contact.source == ContactSource.MANUAL
        DEVICE -> contact.source == ContactSource.DEVICE
        WITH_EMAIL -> !contact.email.isNullOrBlank()
    }
}

enum class ContactSort { NAME, RECENT }
