package com.rideradar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.rideradar.service.RouteDistanceCalculator;

/**
 * Unit tests verifying RouteDistanceCalculator symmetry, repeatability, and consistency.
 * These tests verify deterministic behavior across multiple calls.
 */
public class RouteDistanceCalculatorSymmetryTest {

    @Test
    public void testBidirectionalSymmetry() {
        // Distance(A, B) must exactly equal Distance(B, A) for all test pairs
        String[][] pairs = {
            {"Airport Terminal 1", "Connaught Place New Delhi"},
            {"Whitefield", "Koramangala Bengaluru"},
            {"Chitkara University", "Chandigarh Railway Station"},
            {"Mumbai Airport", "Bandra West"},
            {"Hyderabad Airport", "Hitec City"},
            {"Bangalore Airport", "Electronic City"},
            {"Delhi Airport", "Gurgaon Cyber Hub"},
            {"Sector 17 Chandigarh", "Chandigarh Railway Station"}
        };

        for (String[] pair : pairs) {
            double forward = RouteDistanceCalculator.calculateDistance(pair[0], pair[1]);
            double reverse = RouteDistanceCalculator.calculateDistance(pair[1], pair[0]);

            assertEquals("Distance must be symmetric for: " + pair[0] + " <-> " + pair[1],
                         forward, reverse, 0.001);
        }
    }

    @Test
    public void testRepeatabilityAcrossCalls() {
        // Multiple calls with same inputs must return identical results
        String pickup = "Chitkara University, Rajpura";
        String drop = "Chandigarh Railway Station";

        double first = RouteDistanceCalculator.calculateDistance(pickup, drop);

        // Call 10 times
        for (int i = 0; i < 10; i++) {
            double result = RouteDistanceCalculator.calculateDistance(pickup, drop);
            assertEquals("Repeated calls must return identical distance (call " + (i+1) + ")",
                         first, result, 0.001);
        }
    }

    @Test
    public void testKnownCorridorsReturnExactValues() {
        // Known corridors should return exact predefined distances
        assertEquals("Delhi Airport to CP", 16.5, RouteDistanceCalculator.calculateDistance("Indira Gandhi Airport", "Connaught Place"), 0.1);
        assertEquals("Chitkara to Chandigarh RS", 30.0, RouteDistanceCalculator.calculateDistance("Chitkara University", "Chandigarh Railway Station"), 0.1);
        assertEquals("Koramangala to Electronic City", 14.5, RouteDistanceCalculator.calculateDistance("Koramangala", "Electronic City"), 0.1);
        assertEquals("Mumbai Airport to Bandra", 9.5, RouteDistanceCalculator.calculateDistance("Mumbai Airport", "Bandra"), 0.1);
        assertEquals("Terminal 1 to Terminal 3", 6.5, RouteDistanceCalculator.calculateDistance("Terminal 1", "Terminal 3"), 0.1);
    }

    @Test
    public void testIntraZoneShortTrips() {
        // Adjacent terminals or local blocks should return short distances
        double terminalDist = RouteDistanceCalculator.calculateDistance("Airport Terminal 1", "Airport Terminal 2");
        assertTrue("Intra-airport terminal distance must be realistic (< 5km)", terminalDist <= 5.0 && terminalDist > 0.0);
    }

    @Test
    public void testIdenticalPickupAndDrop() {
        double zeroDist = RouteDistanceCalculator.calculateDistance("Cyber Hub Gurgaon", "Cyber Hub Gurgaon");
        assertEquals("Identical locations should return 0 distance", 0.0, zeroDist, 0.01);
    }

    @Test
    public void testUnmappedLocationsReturnRealisticUrbanEstimate() {
        // Unmapped locations should return realistic urban distances (5-30 km)
        double dist = RouteDistanceCalculator.calculateDistance("Pocket B Mayur Vihar", "Sector 62 Institutional Area");
        assertTrue("Fallback urban distance must be realistic (5.0km - 30.0km)", dist >= 5.0 && dist <= 30.0);

        // Multiple calls should return same value (deterministic)
        for (int i = 0; i < 5; i++) {
            double d = RouteDistanceCalculator.calculateDistance("Pocket B Mayur Vihar", "Sector 62 Institutional Area");
            assertEquals("Fallback must be deterministic", dist, d, 0.001);
        }
    }

    @Test
    public void testCaseInsensitivity() {
        // Distance calculation should be case insensitive
        double lower = RouteDistanceCalculator.calculateDistance("airport", "connaught place");
        double upper = RouteDistanceCalculator.calculateDistance("AIRPORT", "CONNAUGHT PLACE");
        double mixed = RouteDistanceCalculator.calculateDistance("Airport", "Connaught Place");

        assertEquals(lower, upper, 0.001);
        assertEquals(lower, mixed, 0.001);
    }

    @Test
    public void testExtraWhitespaceHandling() {
        // Extra whitespace should not affect distance
        double normal = RouteDistanceCalculator.calculateDistance("Airport", "Connaught Place");
        double spaced = RouteDistanceCalculator.calculateDistance("  Airport  ", "  Connaught Place  ");
        double tabs = RouteDistanceCalculator.calculateDistance("\tAirport\t", "\tConnaught Place\t");

        assertEquals(normal, spaced, 0.001);
        assertEquals(normal, tabs, 0.001);
    }
}