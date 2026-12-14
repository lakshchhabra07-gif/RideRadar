package com.rideradar;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;

import org.junit.Test;

import com.rideradar.model.RideSearch;
import com.rideradar.config.DBConnection;
import com.rideradar.config.DatabaseInitializer;
import com.rideradar.service.FareService;

/** Regression coverage for the non-destructive schema and offline persistence contract. */
public class DatabaseContractTest {

    @Test
    public void schemaUsesTheColumnNamesConsumedByDaos() throws Exception {
        String schema = Files.readString(Path.of("src/main/resources/schema.sql"));
        assertTrue(schema.contains("description VARCHAR(255)"));
        assertTrue(schema.contains("search_timestamp TIMESTAMP"));
        assertTrue(schema.contains("estimated_duration_min INT"));
        assertTrue(schema.contains("INDEX idx_fare_estimates_search_id (search_id)"));
        assertFalse(schema.contains("password123"));
    }

    @Test
    public void databaseUnavailableDoesNotInventAReservableSearchId() throws Exception {
        boolean databaseAvailable = DBConnection.hasConfiguredCredentials();
        if (databaseAvailable) {
            assertTrue("Configured MySQL credentials must connect successfully.", DBConnection.testConnection());
            DatabaseInitializer.initializeOrThrow();
        }
        RideSearch result = new FareService().compareFares(null, "Connaught Place", "Noida", 10.0, "BIKE", 1.0);
        try {
            if (databaseAvailable) {
                assertTrue("A persisted search must have a generated ID.", result.getSearchId() > 0);
            } else {
                assertTrue("Offline fallback must not invent a database ID.", result.getSearchId() == 0);
            }
            assertFalse(result.getEstimates().isEmpty());
        } finally {
            if (databaseAvailable && result.getSearchId() > 0) {
                deleteCreatedSearch(result.getSearchId());
            }
        }
    }

    private static void deleteCreatedSearch(int searchId) throws Exception {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM ride_searches WHERE search_id = ?")) {
            statement.setInt(1, searchId);
            statement.executeUpdate();
        }
    }
}
