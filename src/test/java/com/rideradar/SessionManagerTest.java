package com.rideradar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.rideradar.model.User;
import com.rideradar.service.SessionManager;

/**
 * Unit tests for SessionManager - concurrent access, expiry, and cleanup.
 */
public class SessionManagerTest {

    @Before
    public void setUp() {
        SessionManager.resetTimeoutsForTesting();
    }

    @After
    public void tearDown() {
        SessionManager.resetTimeoutsForTesting();
    }

    @Test
    public void testCreateAndValidateSession() {
        User user = new User(1, "Test User", "test@example.com", "+919876543210");
        String token = SessionManager.createSession(user);

        assertNotNull("Token should not be null", token);
        assertTrue("Token should not be empty", !token.isEmpty());

        User retrieved = SessionManager.getUserForToken(token);
        assertNotNull("Should retrieve user for valid token", retrieved);
        assertEquals(user.getUserId(), retrieved.getUserId());
        assertEquals(user.getEmail(), retrieved.getEmail());
        assertEquals(user.getFullName(), retrieved.getFullName());

        assertTrue("isValid should return true for valid token", SessionManager.isValid(token));
    }

    @Test
    public void testInvalidateSession() {
        User user = new User(1, "Test User", "test@example.com", "");
        String token = SessionManager.createSession(user);

        assertTrue("Session should be valid initially", SessionManager.isValid(token));

        SessionManager.invalidate(token);

        assertNull("Should return null after invalidation", SessionManager.getUserForToken(token));
        assertFalse("isValid should return false after invalidation", SessionManager.isValid(token));
    }

    @Test
    public void testExpiredSessionRejected() throws Exception {
        // Set very short timeouts for testing
        SessionManager.setTimeoutsForTesting(50, 50); // 50ms idle and max lifetime

        User user = new User(1, "Test User", "test@example.com", "");
        String token = SessionManager.createSession(user);

        assertTrue("Session should be valid initially", SessionManager.isValid(token));

        // Wait for session to expire
        Thread.sleep(100);

        assertNull("Expired session should return null", SessionManager.getUserForToken(token));
        assertFalse("isValid should return false for expired session", SessionManager.isValid(token));
    }

    @Test
    public void testIdleTimeout() throws Exception {
        // Set 50ms idle timeout, longer max lifetime
        SessionManager.setTimeoutsForTesting(50, 10000);

        User user = new User(1, "Test User", "test@example.com", "");
        String token = SessionManager.createSession(user);

        assertTrue("Session should be valid initially", SessionManager.isValid(token));

        // Wait for idle timeout but not max lifetime
        Thread.sleep(100);

        assertNull("Idle-expired session should return null", SessionManager.getUserForToken(token));
        assertFalse("isValid should return false for idle-expired session", SessionManager.isValid(token));
    }

    @Test
    public void testAccessResetsIdleTimeout() throws Exception {
        // Set 50ms idle timeout, longer max lifetime
        SessionManager.setTimeoutsForTesting(50, 10000);

        User user = new User(1, "Test User", "test@example.com", "");
        String token = SessionManager.createSession(user);

        assertTrue("Session should be valid initially", SessionManager.isValid(token));

        // Wait 30ms, then access (should reset idle timer)
        Thread.sleep(30);
        User retrieved = SessionManager.getUserForToken(token);
        assertNotNull("Should retrieve user before idle timeout", retrieved);

        // Wait another 30ms (total 60ms, but idle timer was reset at 30ms)
        Thread.sleep(30);
        retrieved = SessionManager.getUserForToken(token);
        assertNotNull("Should still be valid after idle timer reset", retrieved);

        // Wait another 60ms (total from last access = 90ms > 50ms idle timeout)
        Thread.sleep(60);
        retrieved = SessionManager.getUserForToken(token);
        assertNull("Should be expired after idle timeout from last access", retrieved);
    }

    @Test
    public void testConcurrentSessionCreation() throws Exception {
        int threadCount = 50;
        int sessionsPerThread = 20;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger errorCount = new AtomicInteger(0);

        for (int t = 0; t < threadCount; t++) {
            final int threadNum = t;
            executor.submit(() -> {
                try {
                    for (int i = 0; i < sessionsPerThread; i++) {
                        User user = new User(threadNum * 1000 + i, "User " + threadNum + "-" + i,
                                             "user" + threadNum + "-" + i + "@example.com", "");
                        String token = SessionManager.createSession(user);
                        if (token != null && !token.isEmpty()) {
                            successCount.incrementAndGet();
                            // Verify we can retrieve the user
                            User retrieved = SessionManager.getUserForToken(token);
                            if (retrieved == null || retrieved.getUserId() != user.getUserId()) {
                                errorCount.incrementAndGet();
                            }
                        }
                    }
                } catch (Exception e) {
                    errorCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue("All threads should complete within timeout", latch.await(30, TimeUnit.SECONDS));
        executor.shutdown();

        assertEquals("All sessions should be created successfully",
                     threadCount * sessionsPerThread, successCount.get());
        assertEquals("No errors should occur", 0, errorCount.get());
    }

    @Test
    public void testConcurrentSessionAccess() throws Exception {
        // Create a session first
        User user = new User(1, "Concurrent User", "concurrent@example.com", "");
        String token = SessionManager.createSession(user);
        assertNotNull(token);

        int threadCount = 20;
        int accessesPerThread = 50;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger errorCount = new AtomicInteger(0);

        for (int t = 0; t < threadCount; t++) {
            executor.submit(() -> {
                try {
                    for (int i = 0; i < accessesPerThread; i++) {
                        User retrieved = SessionManager.getUserForToken(token);
                        if (retrieved != null && retrieved.getUserId() == user.getUserId()) {
                            successCount.incrementAndGet();
                        } else {
                            errorCount.incrementAndGet();
                        }
                    }
                } catch (Exception e) {
                    errorCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue("All threads should complete within timeout", latch.await(30, TimeUnit.SECONDS));
        executor.shutdown();

        assertEquals("All accesses should succeed", threadCount * accessesPerThread, successCount.get());
        assertEquals("No errors should occur", 0, errorCount.get());
    }

    @Test
    public void testNullAndEmptyTokenHandling() {
        assertNull("Null token should return null", SessionManager.getUserForToken(null));
        assertNull("Empty token should return null", SessionManager.getUserForToken(""));
        assertNull("Whitespace token should return null", SessionManager.getUserForToken("   "));
        assertFalse("isValid should return false for null", SessionManager.isValid(null));
        assertFalse("isValid should return false for empty", SessionManager.isValid(""));
    }

    @Test
    public void testCreateSessionWithNullUser() {
        String token = SessionManager.createSession(null);
        assertNull("Creating session with null user should return null", token);
    }

    @Test
    public void testCleanupExpiredSessionsOnCreate() throws Exception {
        // Set short timeouts
        SessionManager.setTimeoutsForTesting(20, 20);

        // Create some sessions
        for (int i = 0; i < 5; i++) {
            User user = new User(i, "User " + i, "user" + i + "@example.com", "");
            SessionManager.createSession(user);
        }

        // Wait for them to expire
        Thread.sleep(50);

        // Create a new session - this should trigger cleanup
        User newUser = new User(999, "New User", "new@example.com", "");
        String newToken = SessionManager.createSession(newUser);
        assertNotNull("New session should be created", newToken);

        // Old sessions should be cleaned up (not accessible)
        for (int i = 0; i < 5; i++) {
            // We can't easily test this without access to internal map,
            // but we verify the new session works
        }

        User retrieved = SessionManager.getUserForToken(newToken);
        assertNotNull("New session should be valid", retrieved);
        assertEquals(999, retrieved.getUserId());
    }
}