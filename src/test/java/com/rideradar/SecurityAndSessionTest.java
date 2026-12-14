package com.rideradar;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Test;

import com.google.gson.Gson;
import com.rideradar.model.User;
import com.rideradar.service.SessionManager;
import com.rideradar.util.PasswordUtil;

/** Regression tests for credential handling, response safety, and session expiry. */
public class SecurityAndSessionTest {

    @After
    public void resetSessionConfiguration() {
        SessionManager.resetTimeoutsForTesting();
    }

    @Test
    public void legacySha256PasswordsRemainVerifiableForMigration() {
        String legacyHash = "ef92b778bafe771e89245b89ecbc08a44a4e166c06659911881f383d4473e94f";
        assertTrue(PasswordUtil.isLegacySha256(legacyHash));
        assertTrue(PasswordUtil.verifyPassword("password123", legacyHash));
        assertFalse(PasswordUtil.verifyPassword("wrong", legacyHash));
    }

    @Test
    public void userJsonDoesNotContainPasswordHash() {
        User user = new User(7, "Demo User", "demo@example.com", "+911234567890");
        String json = new Gson().toJson(user);
        assertFalse(json.contains("passwordHash"));
        assertFalse(json.contains("password_hash"));
    }

    @Test
    public void expiredSessionsAreRejected() throws Exception {
        SessionManager.setTimeoutsForTesting(20, 10_000);
        String token = SessionManager.createSession(new User(1, "Test", "test@example.com", ""));
        assertNotNull(token);
        Thread.sleep(40);
        assertNull(SessionManager.getUserForToken(token));
    }
}
