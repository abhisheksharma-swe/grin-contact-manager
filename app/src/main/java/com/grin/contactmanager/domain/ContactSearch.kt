package com.grin.contactmanager.domain

import com.grin.contactmanager.domain.model.Contact
import com.grin.contactmanager.domain.model.ContactFilter
import com.grin.contactmanager.domain.model.ContactSort

/** Search, filter and sort run on the already-loaded list; Firestore has no substring search. */
object ContactSearch {

    fun apply(contacts: List<Contact>, query: String, filter: ContactFilter, sort: ContactSort): List<Contact> {
        val filtered = contacts.filter { filter.matches(it) && matchesQuery(it, query) }
        return when (sort) {
            ContactSort.NAME -> filtered.sortedBy { it.name.lowercase() }
            ContactSort.RECENT -> filtered.sortedByDescending { it.createdAtMillis }
        }
    }

    private fun matchesQuery(contact: Contact, query: String): Boolean {
        val text = query.trim()
        if (text.isEmpty()) return true
        if (contact.name.contains(text, ignoreCase = true)) return true
        if (contact.email?.contains(text, ignoreCase = true) == true) return true
        // Match phone numbers by digits so "98765 43" finds "+91 (98765) 43210".
        val digits = text.filter(Char::isDigit)
        return digits.isNotEmpty() && contact.normalizedPhone.filter(Char::isDigit).contains(digits)
    }
}
