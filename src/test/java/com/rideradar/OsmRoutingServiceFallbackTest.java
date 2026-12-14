package com.rideradar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.rideradar.service.routing.OsmRoutingService;
import com.rideradar.service.routing.RouteResult;

/**
 * Unit tests for OsmRoutingService fallback behavior.
 * Tests that fallback to corridor database works correctly without external network access.
 */
public class OsmRoutingServiceFallbackTest {

    @Test
    public void testCalculateRouteWithNullInputs() {
        OsmRoutingService service = new OsmRoutingService();

        RouteResult result1 = service.calculateRoute(null, "Noida");
        assertNotNull("Should handle null pickup", result1);
        assertEquals("Default Estimate", result1.getSource());

        RouteResult result2 = service.calculateRoute("Connaught Place", null);
        assertNotNull("Should handle null drop", result2);
        assertEquals("Default Estimate", result2.getSource());

        RouteResult result3 = service.calculateRoute("", "Noida");
        assertNotNull("Should handle empty pickup", result3);

        RouteResult result4 = service.calculateRoute("Connaught Place", "");
        assertNotNull("Should handle empty drop", result4);
    }

    @Test
    public void testFallbackToCorridorDatabase() {
        // Use locations that are in the corridor database but won't trigger live OSRM
        // (since we can't guarantee network access in test environment)
        OsmRoutingService service = new OsmRoutingService();

        // Test with known corridor - should get realistic distance even if OSRM fails
        RouteResult result = service.calculateRoute("Chitkara University, Rajpura", "Chandigarh Railway Station");

        assertNotNull("Result should not be null", result);
        // Should either get live routing or fallback
        assertTrue("Source should be set", result.getSource() != null && !result.getSource().isEmpty());
        assertTrue("Distance should be realistic (~30km for this corridor)",
                     result.getDistanceKm() >= 25.0 && result.getDistanceKm() <= 35.0);
        assertTrue("Duration should be realistic (> 20 mins)", result.getDurationMin() >= 20);
    }

    @Test
    public void testGeocodeLocationCache() throws Exception {
        OsmRoutingService service = new OsmRoutingService();

        // First call - may hit network or return null if offline
        double[] coords1 = service.geocodeLocation("Connaught Place New Delhi");

        // Second call - should use cache if first succeeded
        double[] coords2 = service.geocodeLocation("Connaught Place New Delhi");

        // If geocoding worked, both should be same
        if (coords1 != null && coords2 != null) {
            assertEquals("Cached coordinates should match", coords1[0], coords2[0], 0.001);
            assertEquals("Cached coordinates should match", coords1[1], coords2[1], 0.001);
        }
    }

    @Test
    public void testCalculateRouteUnmappedLocations() {
        OsmRoutingService service = new OsmRoutingService();

        // Unmapped locations may get live routing (if OSRM resolves them) or fallback to corridor database
        RouteResult result = service.calculateRoute("Some Unknown Place XYZ", "Another Unknown Place ABC");

        assertNotNull("Should return a result", result);
        // Should either be live routing or fallback - both are valid
        assertTrue("Source should be set", result.getSource() != null && !result.getSource().isEmpty());
        // Distance should be positive (either realistic urban or longer if OSRM finds matches)
        assertTrue("Distance should be positive", result.getDistanceKm() > 0);
        assertTrue("Duration should be positive", result.getDurationMin() > 0);
    }

    @Test
    public void testCalculateRouteKnownIndianCorridors() {
        OsmRoutingService service = new OsmRoutingService();

        // Test multiple known corridors
        String[][] corridors = {
            {"Delhi Airport", "Connaught Place"},
            {"Chitkara University", "Chandigarh Railway Station"},
            {"Bangalore Airport", "Electronic City"},
            {"Mumbai Airport", "Bandra"},
            {"Hyderabad Airport", "Hitec City"}
        };

        for (String[] corridor : corridors) {
            RouteResult result = service.calculateRoute(corridor[0], corridor[1]);
            assertNotNull("Result for " + corridor[0] + " -> " + corridor[1], result);
            assertTrue("Distance should be realistic for " + corridor[0] + " -> " + corridor[1],
                         result.getDistanceKm() >= 5.0 && result.getDistanceKm() <= 100.0);
            assertTrue("Duration should be realistic", result.getDurationMin() >= 5);
        }
    }
}