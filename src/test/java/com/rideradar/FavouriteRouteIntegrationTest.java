package com.rideradar;

import com.rideradar.config.DBConnection;
import com.rideradar.config.DatabaseInitializer;
import com.rideradar.dao.FavouriteRouteDAO;
import com.rideradar.model.FavouriteRoute;
import org.junit.Assume;
import org.junit.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * MySQL-backed integration test for the FavouriteRouteDAO.
 *
 * The test is skipped when credentials are not configured. Once credentials
 * are configured, a failed connection is a real test failure.
 */
public class FavouriteRouteIntegrationTest {
    private static final String TEST_EMAIL_PREFIX = "rideradar.integration.";

    @Test
    public void favouriteRouteCrudWorksAgainstMySql() throws Exception {
        Assume.assumeTrue(
                "Skipping MySQL integration test: DB_USER and DB_PASSWORD are not configured.",
                DBConnection.hasConfiguredCredentials());

        assertTrue("Configured MySQL credentials must connect successfully.", DBConnection.testConnection());
        DatabaseInitializer.initializeOrThrow();

        String email = TEST_EMAIL_PREFIX + UUID.randomUUID() + "@example.test";
        int userId = -1;
        FavouriteRoute savedRoute = null;

        try (Connection connection = requireConnection()) {
            assertFavouriteRoutesTableExists(connection);
            userId = createTestUser(connection, email);

            FavouriteRouteDAO dao = new FavouriteRouteDAO();
            savedRoute = dao.addFavouriteRoute(new FavouriteRoute(userId, "Integration Source", "Integration Destination"));

            assertTrue("DAO must return the generated favourite ID.", savedRoute.getFavouriteId() > 0);
            List<FavouriteRoute> routes = dao.getFavouriteRoutesByUserId(userId);
            assertEquals(1, routes.size());
            assertEquals("Integration Source", routes.get(0).getSource());
            assertEquals("Integration Destination", routes.get(0).getDestination());
            assertTrue(dao.isFavouriteRoute(userId, "Integration Source", "Integration Destination"));

            assertTrue(dao.removeFavouriteRoute(userId, savedRoute.getFavouriteId()));
            assertFalse(dao.isFavouriteRoute(userId, "Integration Source", "Integration Destination"));
            assertTrue(dao.getFavouriteRoutesByUserId(userId).isEmpty());
        } finally {
            deleteTestData(userId, email);
        }
    }

    private static Connection requireConnection() throws SQLException {
        Connection connection = DBConnection.getConnection();
        assertNotNull("Database connection failed with configured credentials.", connection);
        return connection;
    }

    private static void assertFavouriteRoutesTableExists(Connection connection) throws SQLException {
        String sql = "SELECT COUNT(*) FROM information_schema.tables " +
                "WHERE table_schema = DATABASE() AND table_name = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, "favourite_routes");
            try (ResultSet results = statement.executeQuery()) {
                assertTrue(results.next());
                assertEquals(1, results.getInt(1));
            }
        }
    }

    private static int createTestUser(Connection connection, String email) throws SQLException {
        String sql = "INSERT INTO users (full_name, email, password_hash, phone) VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, "RideRadar Integration Test User");
            statement.setString(2, email);
            statement.setString(3, "integration-test-placeholder-hash");
            statement.setString(4, null);
            assertEquals(1, statement.executeUpdate());
            try (ResultSet keys = statement.getGeneratedKeys()) {
                assertTrue(keys.next());
                return keys.getInt(1);
            }
        }
    }

    private static void deleteTestData(int userId, String email) {
        try (Connection connection = DBConnection.getConnection()) {
            if (connection == null) return;

            if (userId > 0) {
                try (PreparedStatement statement = connection.prepareStatement(
                        "DELETE FROM favourite_routes WHERE user_id = ?")) {
                    statement.setInt(1, userId);
                    statement.executeUpdate();
                }
            }

            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM users WHERE email = ?")) {
                statement.setString(1, email);
                statement.executeUpdate();
            }
        } catch (SQLException cleanupFailure) {
            throw new AssertionError("Unable to clean up MySQL integration-test data.", cleanupFailure);
        }
    }
}
