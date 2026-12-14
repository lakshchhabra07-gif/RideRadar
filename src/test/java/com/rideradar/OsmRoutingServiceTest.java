package com.rideradar;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.rideradar.model.RideSearch;
import com.rideradar.config.DBConnection;
import com.rideradar.config.DatabaseInitializer;
import com.rideradar.service.FareService;
import com.rideradar.service.routing.OsmRoutingService;
import com.rideradar.service.routing.RouteResult;

/**
 * Unit tests verifying OpenStreetMap geocoding, OSRM routing, and FareService integration.
 */
public class OsmRoutingServiceTest {

    @Test
    public void testChitkaraToChandigarhRoutingAccuracy() {
        OsmRoutingService service = new OsmRoutingService();
        RouteResult result = service.calculateRoute("Chitkara University, Rajpura", "Chandigarh Railway Station");

        assertNotNull(result);
        assertTrue("Distance must be realistic (~30 km road distance, never 8.2 km)", 
            result.getDistanceKm() >= 27.0 && result.getDistanceKm() <= 33.0);
        assertTrue("Duration must be realistic (> 20 mins)", result.getDurationMin() >= 20);
        assertNotNull(result.getSource());
    }

    @Test
    public void testManualDistanceOverridesAutomaticRouting() throws Exception {
        if (DBConnection.hasConfiguredCredentials()) {
            org.junit.Assert.assertTrue("Configured MySQL credentials must connect successfully.", DBConnection.testConnection());
            DatabaseInitializer.initializeOrThrow();
        }
        FareService fareService = new FareService();
        // User explicitly inputs 15.0 km
        RideSearch search = fareService.compareFares(null, "Chitkara University, Rajpura", "Chandigarh Railway Station", 15.0, "ALL", 1.0);

        assertTrue("Must respect manually specified distance", search.isCustomDistance());
        assertTrue("Distance source must indicate user entered distance", search.getDistanceSource().contains("User"));
        org.junit.Assert.assertEquals(15.0, search.getDistanceKm(), 0.01);
    }
}
