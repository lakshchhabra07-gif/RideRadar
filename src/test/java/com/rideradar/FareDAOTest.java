package com.rideradar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.After;
import org.junit.Before;
import org.junit.Assume;
import org.junit.Test;

import com.rideradar.config.DBConnection;
import com.rideradar.config.DatabaseInitializer;
import com.rideradar.dao.FareDAO;
import com.rideradar.dao.ProviderDAO;
import com.rideradar.dao.SearchDAO;
import com.rideradar.model.FareEstimate;
import com.rideradar.model.RideProvider;
import com.rideradar.model.RideSearch;
import com.rideradar.model.VehicleCategory;
import com.rideradar.service.calculator.FareCalculatorFactory;

/**
 * Integration tests for FareDAO - save and retrieve with complete fare breakdown.
 * Skipped when database credentials are not configured.
 */
public class FareDAOTest {
    private FareDAO fareDAO;
    private SearchDAO searchDAO;
    private ProviderDAO providerDAO;
    private int testSearchId;

    @Before
    public void setUp() {
        fareDAO = new FareDAO();
        searchDAO = new SearchDAO();
        providerDAO = new ProviderDAO();
    }

    @After
    public void tearDown() throws Exception {
        if (testSearchId > 0 && DBConnection.hasConfiguredCredentials()) {
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement("DELETE FROM fare_estimates WHERE search_id = ?")) {
                ps.setInt(1, testSearchId);
                ps.executeUpdate();
            }
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement("DELETE FROM ride_searches WHERE search_id = ?")) {
                ps.setInt(1, testSearchId);
                ps.executeUpdate();
            }
        }
    }

    @Test
    public void testSaveAndRetrieveFareEstimates() throws Exception {
        Assume.assumeTrue("DB credentials are not configured", DBConnection.hasConfiguredCredentials());

        DatabaseInitializer.initializeOrThrow();

        // Get providers
        List<RideProvider> providers = providerDAO.getActiveProviders();
        assertTrue("Should have providers", providers.size() >= 3);

        // Create a search
        RideSearch search = new RideSearch("Test Pickup", "Test Drop", 15.0, 30, VehicleCategory.ALL.name());
        testSearchId = searchDAO.saveSearch(search);
        assertTrue("Search should be persisted", testSearchId > 0);

        // Calculate fare estimates using the calculator factory
        List<FareEstimate> estimates = new ArrayList<>();
        for (RideProvider provider : providers) {
            for (VehicleCategory cat : VehicleCategory.values()) {
                if (cat == VehicleCategory.ALL) continue;
                var calc = FareCalculatorFactory.getCalculator(provider.getProviderName());
                FareEstimate estimate = calc.calculate(provider, 15.0, 30, cat, 1.25);
                estimate.setProviderId(provider.getProviderId());
                estimates.add(estimate);
            }
        }

        assertTrue("Should have estimates for all providers and categories", estimates.size() >= 9);

        // Save all estimates
        fareDAO.saveAllFareEstimates(testSearchId, estimates);

        // Retrieve estimates
        List<FareEstimate> retrieved = fareDAO.getFareEstimates(testSearchId);
        assertNotNull("Retrieved list should not be null", retrieved);
        assertEquals("Should have same number of estimates", estimates.size(), retrieved.size());

        // Verify fare breakdown data is preserved
        for (FareEstimate fe : retrieved) {
            assertNotNull("Provider name should not be null", fe.getProviderName());
            assertTrue("Provider ID should be positive", fe.getProviderId() > 0);
            assertNotNull("Vehicle type should not be null", fe.getVehicleType());
            assertTrue("Base fare should be positive", fe.getBaseFare() > 0);
            assertTrue("Total fare should be positive", fe.getTotalFare() > 0);
            assertTrue("Surge multiplier should be >= 1.0", fe.getSurgeMultiplier() >= 1.0);
            assertTrue("Estimated time should be positive", fe.getEstimatedTimeMin() > 0);

            // Verify subtotal is approximately totalFare / surgeMultiplier
            double expectedSubtotal = fe.getTotalFare() / fe.getSurgeMultiplier();
            double actualSubtotal = fe.getSubtotal();
            assertEquals("Subtotal should approximate totalFare/surgeMultiplier",
                         expectedSubtotal, actualSubtotal, 1.0); // Allow 1 rupee tolerance
        }
    }

    @Test
    public void testFareEstimateBreakdownFields() throws Exception {
        Assume.assumeTrue("DB credentials are not configured", DBConnection.hasConfiguredCredentials());

        DatabaseInitializer.initializeOrThrow();

        RideSearch search = new RideSearch("Breakdown Test A", "Breakdown Test B", 10.0, 20, VehicleCategory.CAB_ECONOMY.name());
        testSearchId = searchDAO.saveSearch(search);
        assertTrue(testSearchId > 0);

        List<RideProvider> providers = providerDAO.getActiveProviders();
        List<FareEstimate> estimates = new ArrayList<>();

        for (RideProvider provider : providers) {
            var calc = FareCalculatorFactory.getCalculator(provider.getProviderName());
            FareEstimate estimate = calc.calculate(provider, 10.0, 20, VehicleCategory.CAB_ECONOMY, 1.0);
            estimate.setProviderId(provider.getProviderId());
            estimates.add(estimate);
        }

        fareDAO.saveAllFareEstimates(testSearchId, estimates);
        List<FareEstimate> retrieved = fareDAO.getFareEstimates(testSearchId);

        // When loaded via 5-param constructor, distanceFare, timeFare, minFareAdjustment won't be available
        // but subtotal should be computable as totalFare/surgeMultiplier
        for (FareEstimate fe : retrieved) {
            assertTrue("Subtotal should be computable", fe.getSubtotal() >= 0);
            // Vehicle type is set to display name by FareCalculator (e.g., "Economy Cab (Mini / Go)")
            assertNotNull("Vehicle type should not be null", fe.getVehicleType());
            assertTrue("Vehicle type should not be empty", !fe.getVehicleType().isEmpty());
        }
    }
}
