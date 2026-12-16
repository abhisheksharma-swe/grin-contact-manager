package com.grin.contactmanager.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InputValidatorTest {

    @Test
    fun `valid emails pass`() {
        listOf("a@b.co", "first.last+tag@sub.example.com", " user@example.com ").forEach {
            assertNull(it, InputValidator.email(it))
        }
    }

    @Test
    fun `invalid emails are rejected`() {
        listOf("plain", "a@b", "@example.com", "a b@example.com", "a@@example.com").forEach {
            assertEquals(it, ValidationError.InvalidEmail, InputValidator.email(it))
        }
        assertEquals(ValidationError.Empty, InputValidator.email("  "))
    }

    @Test
    fun `new password needs length letter and digit`() {
        assertEquals(ValidationError.Empty, InputValidator.newPassword(""))
        assertEquals(ValidationError.PasswordTooShort, InputValidator.newPassword("abc123"))
        assertEquals(ValidationError.PasswordNeedsLetterAndDigit, InputValidator.newPassword("abcdefgh"))
        assertEquals(ValidationError.PasswordNeedsLetterAndDigit, InputValidator.newPassword("12345678"))
        assertNull(InputValidator.newPassword("abcdefg1"))
    }

    @Test
    fun `existing password only requires a value`() {
        assertEquals(ValidationError.Empty, InputValidator.existingPassword(""))
        assertNull(InputValidator.existingPassword("x"))
    }

    @Test
    fun `username rules`() {
        assertNull(InputValidator.username("john_doe.1"))
        assertEquals(ValidationError.InvalidUsername, InputValidator.username("ab"))
        assertEquals(ValidationError.InvalidUsername, InputValidator.username("a".repeat(21)))
        assertEquals(ValidationError.InvalidUsername, InputValidator.username("bad name"))
        assertEquals(ValidationError.InvalidUsername, InputValidator.username("bad@name"))
        assertEquals(ValidationError.Empty, InputValidator.username(""))
    }

    @Test
    fun `login identifier accepts email or username`() {
        assertNull(InputValidator.loginIdentifier("john_doe"))
        assertNull(InputValidator.loginIdentifier("john@example.com"))
        assertEquals(ValidationError.InvalidEmail, InputValidator.loginIdentifier("john@"))
        assertEquals(ValidationError.InvalidUsername, InputValidator.loginIdentifier("jo"))
    }

    @Test
    fun `usernames are normalized to lowercase`() {
        assertEquals("john_doe", InputValidator.normalizeUsername("  John_Doe "))
    }

    @Test
    fun `phone numbers need a country code`() {
        assertNull(InputValidator.phoneNumber("+91 98765 43210"))
        assertNull(InputValidator.phoneNumber("+1 (555) 010-0100"))
        assertEquals(ValidationError.InvalidPhoneNumber, InputValidator.phoneNumber("9876543210"))
        assertEquals(ValidationError.InvalidPhoneNumber, InputValidator.phoneNumber("+0123456789"))
        assertEquals(ValidationError.InvalidPhoneNumber, InputValidator.phoneNumber("+12345"))
        assertEquals(ValidationError.Empty, InputValidator.phoneNumber(" "))
    }

    @Test
    fun `phone numbers are normalized`() {
        assertEquals("+919876543210", InputValidator.normalizePhoneNumber("+91 (98765) 432-10"))
    }

    @Test
    fun `verification code must be six digits`() {
        assertNull(InputValidator.verificationCode("123456"))
        assertEquals(ValidationError.InvalidVerificationCode, InputValidator.verificationCode("12345"))
        assertEquals(ValidationError.InvalidVerificationCode, InputValidator.verificationCode("12345a"))
        assertEquals(ValidationError.Empty, InputValidator.verificationCode(""))
    }
}
