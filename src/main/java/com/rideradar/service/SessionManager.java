package com.rideradar.service;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.rideradar.model.User;

/**
 * SessionManager - Thread-safe in-memory session manager for authenticated users.
 * Generates secure cryptographically-random tokens and associates active sessions with User accounts.
 */
public class SessionManager {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final long DEFAULT_IDLE_TIMEOUT_MILLIS = 30L * 60L * 1000L;
    private static final long DEFAULT_MAX_LIFETIME_MILLIS = 8L * 60L * 60L * 1000L;
    private static volatile long idleTimeoutMillis = DEFAULT_IDLE_TIMEOUT_MILLIS;
    private static volatile long maxLifetimeMillis = DEFAULT_MAX_LIFETIME_MILLIS;
    private static final Map<String, SessionRecord> ACTIVE_SESSIONS = new ConcurrentHashMap<>();

    /**
     * Creates and registers a new session token for the given authenticated user.
     * Also cleans up expired sessions to prevent memory leaks.
     * @param user Authenticated user
     * @return Cryptographically secure session token
     */
    public static String createSession(User user) {
        if (user == null) {
            return null;
        }
        // Clean up expired sessions before creating new one
        cleanupExpiredSessions();

        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        long now = System.currentTimeMillis();
        ACTIVE_SESSIONS.put(token, new SessionRecord(user, now, now));
        return token;
    }

    /**
     * Removes expired sessions from the map to prevent memory leaks.
     * Called automatically when creating new sessions.
     */
    private static void cleanupExpiredSessions() {
        long now = System.currentTimeMillis();
        ACTIVE_SESSIONS.entrySet().removeIf(entry -> {
            SessionRecord session = entry.getValue();
            return (now - session.createdAt >= maxLifetimeMillis) || (now - session.lastAccessAt >= idleTimeoutMillis);
        });
    }

    /**
     * Resolves the user for the given session token.
     * @param token Session token
     * @return User if session is valid, null otherwise
     */
    public static User getUserForToken(String token) {
        if (token == null || token.trim().isEmpty()) {
            return null;
        }
        String normalizedToken = token.trim();
        SessionRecord session = ACTIVE_SESSIONS.get(normalizedToken);
        if (session == null) return null;
        long now = System.currentTimeMillis();
        if (now - session.createdAt >= maxLifetimeMillis || now - session.lastAccessAt >= idleTimeoutMillis) {
            ACTIVE_SESSIONS.remove(normalizedToken, session);
            return null;
        }
        session.lastAccessAt = now;
        return session.user;
    }

    /**
     * Verifies if the session token is valid and active.
     */
    public static boolean isValid(String token) {
        return getUserForToken(token) != null;
    }

    /**
     * Invalidates and terminates the active session.
     */
    public static void invalidate(String token) {
        if (token != null) {
            ACTIVE_SESSIONS.remove(token.trim());
        }
    }

    /** Test hook used to verify expiry without waiting for production timeouts. */
    public static void setTimeoutsForTesting(long idleTimeout, long maxLifetime) {
        idleTimeoutMillis = idleTimeout;
        maxLifetimeMillis = maxLifetime;
    }

    public static void resetTimeoutsForTesting() {
        idleTimeoutMillis = DEFAULT_IDLE_TIMEOUT_MILLIS;
        maxLifetimeMillis = DEFAULT_MAX_LIFETIME_MILLIS;
    }

    private static final class SessionRecord {
        private final User user;
        private final long createdAt;
        private volatile long lastAccessAt;

        private SessionRecord(User user, long createdAt, long lastAccessAt) {
            this.user = user;
            this.createdAt = createdAt;
            this.lastAccessAt = lastAccessAt;
        }
    }
}
