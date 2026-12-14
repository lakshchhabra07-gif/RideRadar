package com.rideradar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.rideradar.util.PasswordUtil;

/**
 * Unit tests verifying SHA-256 password hashing and credential verification.
 */
public class PasswordUtilTest {

    @Test
    public void testPasswordHashingGeneratesValidHash() {
        String plain = "studentPass123";
        String hash = PasswordUtil.hashPassword(plain);

        assertNotNull(hash);
        assertEquals(64, hash.length()); // SHA-256 is 64 hex characters
    }

    @Test
    public void testPasswordVerificationSuccess() {
        String plain = "securePassword!99";
        String hash = PasswordUtil.hashPassword(plain);

        assertTrue(PasswordUtil.verifyPassword(plain, hash));
        assertFalse(PasswordUtil.verifyPassword("wrongPassword", hash));
    }
}
