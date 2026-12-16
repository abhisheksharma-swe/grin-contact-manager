package com.grin.contactmanager.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class UserProfileTest {
    private fun profile(name: String = "", email: String? = null, provider: String = "anonymous") =
        UserProfile(
            uid = "abc123", name = name, email = email, username = null, phoneNumber = null,
            authProvider = provider, role = Role.USER, createdAtMillis = null,
        )

    @Test
    fun `guest without a name is shown as Guest, not as the uid`() {
        assertEquals("Guest", profile().displayName)
    }

    @Test
    fun `name and email take priority`() {
        assertEquals("Asha", profile(name = "Asha", email = "a@example.com").displayName)
        assertEquals("a@example.com", profile(email = "a@example.com").displayName)
    }

    @Test
    fun `non-guest with no other identity falls back to the uid`() {
        assertEquals("abc123", profile(provider = "password").displayName)
    }
}
