package com.secu.app.domain

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class SaltBuilderTest {

    private val profile = SaltBuilder.PROFILE_V2

    @Test
    fun `build uses the v2 profile prefix`() {
        val salt = SaltBuilder.build("example.com")
        assertEquals("$profile::example.com:1", salt)
    }

    @Test
    fun `build without device component uses empty device field`() {
        val salt = SaltBuilder.build("google.com")
        assertTrue(salt.startsWith("$profile::"))
    }

    @Test
    fun `build with device component includes it after the profile`() {
        val device = "abc123device-id"
        val salt = SaltBuilder.build("google.com", device)
        assertEquals("$profile:$device:google.com:1", salt)
    }

    @Test
    fun `build uses normalized lowercased service name`() {
        val salt = SaltBuilder.build("Google.Com")
        assertTrue(salt.endsWith(":google.com:1"))
    }

    @Test
    fun `build throws when service name is blank after normalization`() {
        val exception = assertThrows<IllegalArgumentException> {
            SaltBuilder.build("   ")
        }
        assertEquals("Service name must not be blank", exception.message)
    }

    @Test
    fun `build throws when service name contains a colon`() {
        val exception = assertThrows<IllegalArgumentException> {
            SaltBuilder.build("evil:com")
        }
        assertTrue(exception.message?.contains(":") == true)
    }

    @Test
    fun `build throws when rotation version is out of range`() {
        assertThrows<IllegalArgumentException> { SaltBuilder.build("example.com", rotationVersion = 0) }
        assertThrows<IllegalArgumentException> { SaltBuilder.build("example.com", rotationVersion = 1000) }
    }

    @Test
    fun `build salt must not contain whitespace`() {
        val salt = SaltBuilder.build("example.com", "dev123")
        assertFalse(salt.contains(" "))
        assertFalse(salt.contains("\t"))
    }

    @Test
    fun `build produces four colon-separated parts`() {
        val salt = SaltBuilder.build("service", "device")
        val parts = salt.split(":")
        assertEquals(4, parts.size)
        assertEquals(profile, parts[0])
        assertEquals("device", parts[1])
        assertEquals("service", parts[2])
        assertEquals("1", parts[3])
    }

    @Test
    fun `build handles empty device component in full pattern`() {
        val salt = SaltBuilder.build("my.service")
        assertEquals("$profile::my.service:1", salt)
    }
}
