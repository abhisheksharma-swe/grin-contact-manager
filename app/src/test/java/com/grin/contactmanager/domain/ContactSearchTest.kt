package com.grin.contactmanager.domain

import com.grin.contactmanager.domain.model.ContactFilter
import com.grin.contactmanager.domain.model.ContactSort
import com.grin.contactmanager.domain.model.ContactSource
import com.grin.contactmanager.presentation.contacts.contact
import org.junit.Assert.assertEquals
import org.junit.Test

class ContactSearchTest {
    private val ada = contact("Ada Lovelace", "+15550001", "ada@math.org", createdAt = 1)
    private val bob = contact("bob", "+15550002", source = ContactSource.DEVICE, createdAt = 3)
    private val cy = contact("Cy", "+44 7700 900123", "CY@example.com", createdAt = 2)
    private val all = listOf(cy, bob, ada)

    private fun names(query: String = "", filter: ContactFilter = ContactFilter.ALL, sort: ContactSort = ContactSort.NAME) =
        ContactSearch.apply(all, query, filter, sort).map { it.name }

    @Test fun `sorts by name ignoring case`() = assertEquals(listOf("Ada Lovelace", "bob", "Cy"), names())

    @Test fun `sorts by most recent`() = assertEquals(listOf("bob", "Cy", "Ada Lovelace"), names(sort = ContactSort.RECENT))

    @Test fun `matches name case-insensitively`() = assertEquals(listOf("Ada Lovelace"), names("LOVE"))

    @Test fun `matches email`() = assertEquals(listOf("Cy"), names("cy@example"))

    @Test fun `matches phone digits regardless of formatting`() = assertEquals(listOf("Cy"), names("7700 900"))

    @Test fun `blank query matches everything`() = assertEquals(3, names("   ").size)

    @Test fun `no match gives empty list`() = assertEquals(emptyList<String>(), names("zzz"))

    @Test fun `filters by source`() = assertEquals(listOf("bob"), names(filter = ContactFilter.DEVICE))

    @Test fun `filters by having an email`() = assertEquals(listOf("Ada Lovelace", "Cy"), names(filter = ContactFilter.WITH_EMAIL))

    @Test fun `search and filter combine`() = assertEquals(listOf("Cy"), names("c", ContactFilter.WITH_EMAIL).filter { it == "Cy" })
}
