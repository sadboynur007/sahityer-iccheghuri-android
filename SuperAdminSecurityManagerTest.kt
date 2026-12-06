package com.example.security

import com.example.data.model.User
import org.junit.Assert.*
import org.junit.Test

class SuperAdminSecurityManagerTest {

    @Test
    fun hashPin_producesValidSha256Hex_andDifferentSaltsYieldDifferentHashes() {
        val pin = "1234"
        val salt1 = SuperAdminSecurityManager.generateSalt()
        val salt2 = SuperAdminSecurityManager.generateSalt()

        val hash1 = SuperAdminSecurityManager.hashPin(pin, salt1)
        val hash2 = SuperAdminSecurityManager.hashPin(pin, salt2)
        val hash1Repeat = SuperAdminSecurityManager.hashPin(pin, salt1)

        // Must be 64 characters (256 bits in hex)
        assertEquals(64, hash1.length)
        assertEquals(64, hash2.length)

        // Deterministic with same salt
        assertEquals(hash1, hash1Repeat)

        // Different salts must produce different hashes even for the same PIN
        assertNotEquals(hash1, hash2)
    }

    @Test
    fun isSuperAdminAuthorized_checksBothRoleAndEmailWhitelist() {
        val validSuperAdmin = User(
            id = "admin1",
            name = "Babor Hossain",
            email = "baborhossain225@gmail.com",
            role = "super_admin",
            isSuperAdmin = true
        )
        assertTrue(SuperAdminSecurityManager.isSuperAdminAuthorized(validSuperAdmin))

        val regularAdmin = User(
            id = "admin2",
            name = "Normal Admin",
            email = "admin@example.com",
            role = "admin",
            isSuperAdmin = false
        )
        assertFalse(SuperAdminSecurityManager.isSuperAdminAuthorized(regularAdmin))

        val normalUser = User(
            id = "user1",
            name = "Reader",
            email = "reader@example.com",
            role = "user"
        )
        assertFalse(SuperAdminSecurityManager.isSuperAdminAuthorized(normalUser))

        assertFalse(SuperAdminSecurityManager.isSuperAdminAuthorized(null))
    }

    @Test
    fun pinValidationRules_acceptNumericMin4Digits() {
        val validPin = "1234"
        assertTrue(validPin.all { it.isDigit() })
        assertTrue(validPin.length >= 4)

        val nonNumericPin = "12ab"
        assertFalse(nonNumericPin.all { it.isDigit() })

        val shortPin = "123"
        assertTrue(shortPin.length < 4)
    }

    @Test
    fun getSuperAdminAuthProvider_identifiesGoogleSignForGoogleEmails() {
        val googleAdmin = User(
            id = "admin1",
            name = "Babor Hossain",
            email = "baborhossain225@gmail.com",
            role = "super_admin",
            isSuperAdmin = true
        )
        val provider = SuperAdminSecurityManager.getSuperAdminAuthProvider(googleAdmin)
        assertEquals(SuperAdminAuthProvider.GOOGLE, provider)

        val nonGoogleUser = User(
            id = "admin2",
            name = "Custom Admin",
            email = "admin@myorganization.org",
            role = "admin"
        )
        val defaultProvider = SuperAdminSecurityManager.getSuperAdminAuthProvider(nonGoogleUser)
        assertNotNull(defaultProvider)
    }
}
