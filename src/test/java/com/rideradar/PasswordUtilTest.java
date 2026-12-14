package com.rideradar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.rideradar.util.PasswordUtil;

/**
 * Unit tests verifying BCrypt password hashing and credential verification.
 */
public class PasswordUtilTest {

    @Test
    public void testPasswordHashingGeneratesValidHash() {
        String plain = "studentPass123";
        String hash = PasswordUtil.hashPassword(plain);

        assertNotNull(hash);
        assertEquals(60, hash.length()); // BCrypt hashes are 60 characters.
        assertTrue(hash.startsWith("$2a$") || hash.startsWith("$2b$") || hash.startsWith("$2y$"));
    }

    @Test
    public void testPasswordVerificationSuccess() {
        String plain = "securePassword!99";
        String hash = PasswordUtil.hashPassword(plain);

        assertTrue(PasswordUtil.verifyPassword(plain, hash));
        assertFalse(PasswordUtil.verifyPassword("wrongPassword", hash));
    }

    @Test
    public void differentSaltsProduceDifferentHashes() {
        String first = PasswordUtil.hashPassword("samePassword");
        String second = PasswordUtil.hashPassword("samePassword");
        assertFalse(first.equals(second));
        assertTrue(PasswordUtil.verifyPassword("samePassword", first));
        assertTrue(PasswordUtil.verifyPassword("samePassword", second));
    }
}
