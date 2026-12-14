package com.rideradar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import com.rideradar.model.FareEstimate;
import com.rideradar.model.RideProvider;
import com.rideradar.model.VehicleCategory;
import com.rideradar.service.calculator.FareCalculator;
import com.rideradar.service.calculator.FareCalculatorFactory;
import com.rideradar.service.calculator.OlaFareCalculator;
import com.rideradar.service.calculator.RapidoFareCalculator;
import com.rideradar.service.calculator.UberFareCalculator;

/**
 * Unit tests verifying fare calculation engines across Uber, Ola, and Rapido.
 */
public class FareCalculatorTest {

    private RideProvider uberProvider;
    private RideProvider olaProvider;
    private RideProvider rapidoProvider;

    @Before
    public void setUp() {
        uberProvider = new RideProvider(1, "Uber", 4.5, 45.0, 14.5, 2.5);
        olaProvider = new RideProvider(2, "Ola", 4.2, 40.0, 13.8, 2.2);
        rapidoProvider = new RideProvider(3, "Rapido", 4.4, 25.0, 10.0, 1.5);
    }

    @Test
    public void testFactoryReturnsCorrectCalculators() {
        FareCalculator uberCalc = FareCalculatorFactory.getCalculator("Uber");
        assertTrue(uberCalc instanceof UberFareCalculator);

        FareCalculator olaCalc = FareCalculatorFactory.getCalculator("Ola");
        assertTrue(olaCalc instanceof OlaFareCalculator);

        FareCalculator rapidoCalc = FareCalculatorFactory.getCalculator("Rapido");
        assertTrue(rapidoCalc instanceof RapidoFareCalculator);
    }

    @Test
    public void testUberStandardFareCalculation() {
        FareCalculator calc = new UberFareCalculator();
        double distanceKm = 10.0;
        int durationMin = 25;

        FareEstimate estimate = calc.calculate(uberProvider, distanceKm, durationMin, VehicleCategory.CAB_ECONOMY, 1.0);

        assertNotNull(estimate);
        assertEquals("Uber", estimate.getProviderName());
        assertEquals(45.0, estimate.getBaseFare(), 0.01);
        assertEquals(145.0, estimate.getDistanceFare(), 0.01);
        assertEquals(62.5, estimate.getTimeFare(), 0.01);
        assertEquals(252.5, estimate.getTotalFare(), 0.01);
        assertTrue(estimate.getTotalFare() > estimate.getBaseFare());
    }

    @Test
    public void testRapidoBikeDiscountFare() {
        FareCalculator calc = new RapidoFareCalculator();
        double distanceKm = 8.0;
        int durationMin = 20;

        FareEstimate estimate = calc.calculate(rapidoProvider, distanceKm, durationMin, VehicleCategory.BIKE, 1.0);

        assertNotNull(estimate);
        assertEquals("Rapido", estimate.getProviderName());
        assertTrue(estimate.getTotalFare() < 100.0);
    }

    @Test
    public void testSurgePricingMultiplierApplied() {
        FareCalculator calc = new UberFareCalculator();
        double distance = 10.0;
        int time = 20;

        FareEstimate normal = calc.calculate(uberProvider, distance, time, VehicleCategory.CAB_ECONOMY, 1.0);
        FareEstimate surged = calc.calculate(uberProvider, distance, time, VehicleCategory.CAB_ECONOMY, 1.5);

        assertTrue("Surged total fare must be greater than normal fare", surged.getTotalFare() > normal.getTotalFare());
        assertEquals(1.5, surged.getSurgeMultiplier(), 0.01);
    }
}
