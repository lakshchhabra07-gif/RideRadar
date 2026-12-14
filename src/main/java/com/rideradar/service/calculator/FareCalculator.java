package com.rideradar.service.calculator;

import com.rideradar.model.FareEstimate;
import com.rideradar.model.RideProvider;
import com.rideradar.model.VehicleCategory;

/**
 * Strategy interface for calculating ride fares.
 * Demonstrates OOP Abstraction and Polymorphism.
 */
public interface FareCalculator {
    /**
     * Calculates an estimated fare for a given provider, route, and vehicle category.
     * 
     * @param provider Ride provider configuration (base fare, per-km rate, per-min rate)
     * @param distanceKm Route distance in kilometers
     * @param durationMin Estimated trip duration in minutes
     * @param category Vehicle tier (Bike, Auto, Economy Cab, Premium Cab)
     * @param surgeMultiplier Surge multiplier (e.g., 1.0 = standard, 1.3 = moderate peak)
     * @return Detailed FareEstimate object
     */
    FareEstimate calculate(RideProvider provider, double distanceKm, int durationMin, VehicleCategory category, double surgeMultiplier);
}
