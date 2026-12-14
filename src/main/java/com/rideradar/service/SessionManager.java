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
    // Maps token -> User
    private static final Map<String, User> ACTIVE_SESSIONS = new ConcurrentHashMap<>();

    /**
     * Creates and registers a new session token for the given authenticated user.
     * @param user Authenticated user
     * @return Cryptographically secure session token
     */
    public static String createSession(User user) {
        if (user == null) {
            return null;
        }
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        ACTIVE_SESSIONS.put(token, user);
        return token;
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
        return ACTIVE_SESSIONS.get(token.trim());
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
}
