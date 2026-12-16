package com.grin.contactmanager.domain

import com.grin.contactmanager.domain.model.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoleTest {

    @Test
    fun `only admins can manage users`() {
        assertTrue(Role.ADMIN.canManageUsers)
        assertFalse(Role.USER.canManageUsers)
    }

    @Test
    fun `unknown or missing roles fall back to USER`() {
        assertEquals(Role.ADMIN, Role.fromString("ADMIN"))
        assertEquals(Role.USER, Role.fromString("USER"))
        assertEquals(Role.USER, Role.fromString(null))
        assertEquals(Role.USER, Role.fromString("admin"))
        assertEquals(Role.USER, Role.fromString("SUPERUSER"))
        assertEquals(Role.USER, Role.fromString(""))
    }
}
