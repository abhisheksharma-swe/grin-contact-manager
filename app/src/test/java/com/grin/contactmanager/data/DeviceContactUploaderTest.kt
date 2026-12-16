package com.grin.contactmanager.data

import com.grin.contactmanager.data.repository.addMissing
import com.grin.contactmanager.domain.model.ContactSource
import com.grin.contactmanager.domain.model.DeviceContact
import com.grin.contactmanager.presentation.contacts.FakeContactRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import com.grin.contactmanager.utils.PhoneNormalizer
import org.junit.After
import org.junit.Test

class DeviceContactUploaderTest {
    @After fun resetRegion() {
        PhoneNormalizer.defaultRegion = ""
    }

    private val repo = FakeContactRepository()
    private val handled = mutableSetOf<String>()
    private val ann = DeviceContact("Ann", "+1 555 000 100")
    private val ben = DeviceContact("Ben", "+1 555 000 200")

    @Test fun `new numbers are uploaded as device contacts`() = runTest {
        val added = addMissing(listOf(ann, ben), emptySet(), emptySet(), handled, repo)
        assertEquals(2, added)
        assertTrue(repo.contacts.value.all { it.source == ContactSource.DEVICE })
        assertEquals(setOf("+1555000100", "+1555000200"), handled)
    }

    @Test fun `numbers already in the account are skipped`() = runTest {
        val added = addMissing(listOf(ann), setOf("+1555000100"), emptySet(), handled, repo)
        assertEquals(0, added)
        assertTrue(repo.contacts.value.isEmpty())
        assertEquals(setOf("+1555000100"), handled)
    }

    @Test fun `a contact deleted in the app is not uploaded again`() = runTest {
        val added = addMissing(listOf(ann), emptySet(), setOf("+1555000100"), handled, repo)
        assertEquals(0, added)
        assertTrue(repo.contacts.value.isEmpty())
    }

    @Test fun `the same number written twice is uploaded once`() = runTest {
        val added = addMissing(listOf(ann, DeviceContact("Ann work", "+1-555-000-100")), emptySet(), emptySet(), handled, repo)
        assertEquals(1, added)
    }

    @Test fun `a contact saved without the country code is not uploaded again with it`() = runTest {
        PhoneNormalizer.defaultRegion = "IN"
        val phone = DeviceContact("Raj", "+91 98765 43210")
        val added = addMissing(listOf(phone), setOf("9876543210"), emptySet(), handled, repo)
        assertEquals(0, added)
        assertTrue(repo.contacts.value.isEmpty())
    }

    @Test fun `unusable numbers are ignored`() = runTest {
        val added = addMissing(listOf(DeviceContact("Short", "123")), emptySet(), emptySet(), handled, repo)
        assertEquals(0, added)
        assertTrue(handled.isEmpty())
    }
}
