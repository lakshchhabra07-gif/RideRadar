package com.rideradar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.UUID;

import org.junit.After;
import org.junit.Before;
import org.junit.Assume;
import org.junit.Test;

import com.rideradar.config.DBConnection;
import com.rideradar.config.DatabaseInitializer;
import com.rideradar.dao.UserDAO;
import com.rideradar.exception.DatabaseException;
import com.rideradar.model.User;

/**
 * Integration tests for UserDAO - registration, login, and findById.
 * Skipped when database credentials are not configured.
 */
public class UserDAOTest {
    private UserDAO userDAO;
    private String testEmail;
    private int testUserId;

    @Before
    public void setUp() throws Exception {
        userDAO = new UserDAO();
    }

    @After
    public void tearDown() throws Exception {
        if (testUserId > 0 && DBConnection.hasConfiguredCredentials()) {
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement("DELETE FROM users WHERE user_id = ?")) {
                ps.setInt(1, testUserId);
                ps.executeUpdate();
            }
        }
    }

    @Test
    public void testRegisterAndLoginUser() throws Exception {
        // This test requires database credentials
        Assume.assumeTrue("DB credentials are not configured", DBConnection.hasConfiguredCredentials());

        DatabaseInitializer.initializeOrThrow();

        testEmail = "rideradar.test." + UUID.randomUUID() + "@example.test";
        String password = "TestPass123!";
        String fullName = "Test User";
        String phone = "+919876543210";

        // Register
        User registered = userDAO.registerUser(fullName, testEmail, password, phone);
        assertNotNull("Registration should return user", registered);
        assertTrue("User ID should be positive", registered.getUserId() > 0);
        assertEquals(fullName, registered.getFullName());
        assertEquals(testEmail.toLowerCase(), registered.getEmail());
        assertEquals(phone, registered.getPhone());
        testUserId = registered.getUserId();

        // Login
        User loggedIn = userDAO.authenticateUser(testEmail, password);
        assertNotNull("Login should return user", loggedIn);
        assertEquals(testUserId, loggedIn.getUserId());
        assertEquals(fullName, loggedIn.getFullName());

        // Wrong password should fail
        User failedLogin = userDAO.authenticateUser(testEmail, "wrongpassword");
        assertNull("Wrong password should return null", failedLogin);
    }

    @Test
    public void testFindById() throws Exception {
        Assume.assumeTrue("DB credentials are not configured", DBConnection.hasConfiguredCredentials());

        DatabaseInitializer.initializeOrThrow();

        testEmail = "rideradar.findbyid." + UUID.randomUUID() + "@example.test";
        String password = "TestPass123!";

        User registered = userDAO.registerUser("FindById User", testEmail, password, "");
        assertNotNull(registered);
        testUserId = registered.getUserId();

        // Find by ID
        User found = userDAO.findById(testUserId);
        assertNotNull("findById should return user", found);
        assertEquals(testUserId, found.getUserId());
        assertEquals("FindById User", found.getFullName());
        assertEquals(testEmail.toLowerCase(), found.getEmail());

        // Find non-existent ID
        User notFound = userDAO.findById(999999);
        assertNull("findById should return null for non-existent user", notFound);
    }

    @Test(expected = DatabaseException.class)
    public void testDuplicateEmailRegistrationFails() throws Exception {
        Assume.assumeTrue("DB credentials are not configured", DBConnection.hasConfiguredCredentials());

        DatabaseInitializer.initializeOrThrow();

        String email = "rideradar.dup." + UUID.randomUUID() + "@example.test";
        User firstUser = userDAO.registerUser("User One", email, "pass123", "");
        testUserId = firstUser.getUserId();

        // Second registration with same email should fail
        userDAO.registerUser("User Two", email, "pass456", "");
    }
}
