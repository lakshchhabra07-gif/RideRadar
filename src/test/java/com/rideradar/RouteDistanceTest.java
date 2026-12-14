package com.rideradar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.rideradar.service.RouteDistanceCalculator;

/**
 * Unit tests verifying RouteDistanceCalculator accuracy, symmetry, and boundary conditions.
 */
public class RouteDistanceTest {

    @Test
    public void testKnownCorridorsAccuracy() {
        // Delhi Airport to Connaught Place
        double distAirportToCP = RouteDistanceCalculator.calculateDistance("Indira Gandhi Airport", "Connaught Place");
        assertEquals(16.5, distAirportToCP, 0.1);

        // Chitkara University to Chandigarh Railway Station (Preserved from user database & verified road distance)
        double distChitkara = RouteDistanceCalculator.calculateDistance("Chitkara University", "Chandigarh Railway Station");
        assertEquals(30.0, distChitkara, 0.1);

        // Koramangala to Electronic City (Bengaluru)
        double distBlr = RouteDistanceCalculator.calculateDistance("Koramangala", "Electronic City");
        assertEquals(14.5, distBlr, 0.1);
    }

    @Test
    public void testBidirectionalDistanceSymmetry() {
        // Distance(A, B) must exactly equal Distance(B, A)
        double forward = RouteDistanceCalculator.calculateDistance("Airport Terminal 3", "Connaught Place New Delhi");
        double reverse = RouteDistanceCalculator.calculateDistance("Connaught Place New Delhi", "Airport Terminal 3");
        assertEquals("Route distance must be bidirectionally symmetric", forward, reverse, 0.001);

        double blrFwd = RouteDistanceCalculator.calculateDistance("Whitefield", "Koramangala Bengaluru");
        double blrRev = RouteDistanceCalculator.calculateDistance("Koramangala Bengaluru", "Whitefield");
        assertEquals(blrFwd, blrRev, 0.001);
    }

    @Test
    public void testIntraZoneShortTrips() {
        // Adjacent terminals or local blocks should not return huge highway distances
        double terminalDist = RouteDistanceCalculator.calculateDistance("Airport Terminal 1", "Airport Terminal 2");
        assertTrue("Intra-airport terminal distance must be realistic (< 5km)", terminalDist <= 5.0 && terminalDist > 0.0);
    }

    @Test
    public void testIdenticalPickupAndDrop() {
        double zeroDist = RouteDistanceCalculator.calculateDistance("Cyber Hub Gurgaon", "Cyber Hub Gurgaon");
        assertEquals(0.0, zeroDist, 0.01);
    }

    @Test
    public void testUnmappedLocationsReturnRealisticUrbanEstimate() {
        double dist = RouteDistanceCalculator.calculateDistance("Pocket B Mayur Vihar", "Sector 62 Institutional Area");
        assertTrue("Fallback urban distance must be realistic (5.0km - 30.0km)", dist >= 5.0 && dist <= 30.0);
    }
}
