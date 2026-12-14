package com.rideradar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import com.rideradar.model.FareEstimate;
import com.rideradar.model.RideProvider;
import com.rideradar.model.VehicleCategory;
import com.rideradar.service.calculator.FareCalculator;
import com.rideradar.service.calculator.OlaFareCalculator;
import com.rideradar.service.calculator.RapidoFareCalculator;
import com.rideradar.service.calculator.UberFareCalculator;

/**
 * Unit tests verifying mathematical consistency across all 4 vehicle categories
 * and all 3 ride providers (Uber, Ola, Rapido).
 */
public class FareConsistencyTest {

    private RideProvider uber;
    private RideProvider ola;
    private RideProvider rapido;

    @Before
    public void setUp() {
        uber = new RideProvider(1, "Uber", 4.5, 45.0, 14.5, 2.5);
        ola = new RideProvider(2, "Ola", 4.2, 40.0, 13.8, 2.2);
        rapido = new RideProvider(3, "Rapido", 4.4, 25.0, 10.0, 1.5);
    }

    @Test
    public void testMathematicalConsistencyAllProvidersAndCategories() {
        FareCalculator[] calculators = {
            new UberFareCalculator(),
            new OlaFareCalculator(),
            new RapidoFareCalculator()
        };

        RideProvider[] providers = { uber, ola, rapido };
        VehicleCategory[] categories = {
            VehicleCategory.BIKE,
            VehicleCategory.AUTO,
            VehicleCategory.CAB_ECONOMY,
            VehicleCategory.CAB_PREMIUM
        };

        double testDistance = 14.5;
        int testDuration = 35;
        double testSurge = 1.25;

        for (int i = 0; i < calculators.length; i++) {
            FareCalculator calc = calculators[i];
            RideProvider prov = providers[i];

            for (VehicleCategory cat : categories) {
                FareEstimate estimate = calc.calculate(prov, testDistance, testDuration, cat, testSurge);

                // 1. Verify subtotal equals baseFare + distanceFare + timeFare
                double expectedSubtotal = Math.round((estimate.getBaseFare() + estimate.getDistanceFare() + estimate.getTimeFare()) * 100.0) / 100.0;
                assertEquals("Subtotal must equal sum of base, distance and time tariff", 
                    expectedSubtotal, estimate.getSubtotal(), 0.02);

                // 2. Verify totalFare equals (subtotal * surge) + minFareAdjustment
                double expectedTotal = Math.round((estimate.getSubtotal() * estimate.getSurgeMultiplier()) * 100.0) / 100.0;
                if (estimate.getMinFareAdjustment() > 0) {
                    expectedTotal += estimate.getMinFareAdjustment();
                }
                assertEquals("Total fare must equal surged subtotal plus min fare adjustment", 
                    expectedTotal, estimate.getTotalFare(), 0.02);

                // 3. Verify total fare is always positive and exceeds minimum threshold
                assertTrue("Total fare must exceed zero", estimate.getTotalFare() > 0);
                assertTrue("Total fare must satisfy minimum fare threshold", 
                    estimate.getTotalFare() >= estimate.getMinimumFareThreshold());
            }
        }
    }

    @Test
    public void testMinimumFareThresholdEnforcementOnShortRides() {
        FareCalculator calc = new UberFareCalculator();
        // Short 0.5 km ride with 2 min duration
        FareEstimate shortRide = calc.calculate(uber, 0.5, 2, VehicleCategory.CAB_ECONOMY, 1.0);

        assertTrue("Minimum fare must be applied on very short rides", shortRide.getTotalFare() >= 50.0);
        assertTrue("Minimum fare adjustment must be recorded for transparency", shortRide.getMinFareAdjustment() >= 0.0);
        assertEquals(shortRide.getTotalFare(), 
            Math.round((shortRide.getSubtotal() * shortRide.getSurgeMultiplier() + shortRide.getMinFareAdjustment()) * 100.0) / 100.0, 0.01);
    }
}
