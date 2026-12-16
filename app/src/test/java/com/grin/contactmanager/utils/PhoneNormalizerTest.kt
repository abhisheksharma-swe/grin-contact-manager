package com.grin.contactmanager.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.After
import org.junit.Before
import org.junit.Test

class PhoneNormalizerTest {
    @Before fun indianPhone() {
        PhoneNormalizer.defaultRegion = "IN"
    }

    @After fun resetRegion() {
        PhoneNormalizer.defaultRegion = ""
    }

    @Test fun `outside india a local number is never assumed to be indian`() {
        PhoneNormalizer.defaultRegion = "US"
        assertEquals("6502530000", PhoneNormalizer.normalize("650 253 0000"))
        assertEquals("+916502530000", PhoneNormalizer.normalize("+91 6502530000"))
        assertEquals(emptyList<String>(), PhoneNormalizer.legacyKeys("+916502530000"))
    }

    @Test fun `formatting is stripped`() = assertEquals("+919876543210", PhoneNormalizer.normalize("+91 (98765) 43-210"))

    @Test fun `double zero prefix becomes plus`() = assertEquals("+919876543210", PhoneNormalizer.normalize("0091 98765 43210"))

    @Test fun `local numbers keep digits only`() = assertEquals("5550100", PhoneNormalizer.normalize("555-0100"))

    @Test fun `indian mobile numbers match with or without the country code`() {
        listOf("98765 43210", "098765 43210", "91 98765 43210", "+91 98765 43210").forEach {
            assertEquals(it, "+919876543210", PhoneNormalizer.normalize(it))
        }
    }

    @Test fun `a ten digit number that cannot be an indian mobile is left alone`() = assertEquals("2025550143", PhoneNormalizer.normalize("202-555-0143"))

    @Test fun `legacy keys cover the old local spellings`() {
        assertEquals(listOf("9876543210", "09876543210", "919876543210"), PhoneNormalizer.legacyKeys("+919876543210"))
        assertEquals(emptyList<String>(), PhoneNormalizer.legacyKeys("+15550100123"))
    }

    @Test fun `extension is ignored`() = assertEquals("+15550100123", PhoneNormalizer.normalize("+1 555 0100 123 x45"))

    @Test fun `too short is rejected`() = assertNull(PhoneNormalizer.normalize("123456"))

    @Test fun `too long is rejected`() = assertNull(PhoneNormalizer.normalize("+1234567890123456"))

    @Test fun `letters only is rejected`() = assertNull(PhoneNormalizer.normalize("call me"))

    @Test fun `blank is rejected`() = assertNull(PhoneNormalizer.normalize("   "))
}
