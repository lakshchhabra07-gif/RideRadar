package com.rideradar;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.Test;

import com.rideradar.model.RideSearch;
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
        FareService service = new FareService();
        RideSearch result = service.compareFares(null, "Connaught Place", "Noida", 10.0, "BIKE", 1.0);
        assertTrue(result.getSearchId() == 0);
        assertFalse(result.getEstimates().isEmpty());
    }
}
