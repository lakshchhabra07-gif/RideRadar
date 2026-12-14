package com.rideradar.service.calculator;

import com.rideradar.model.FareEstimate;
import com.rideradar.model.RideProvider;
import com.rideradar.model.VehicleCategory;

/**
 * UberFareCalculator - Implements Uber's Indian fare estimation model.
 * 
 * Mathematical Model:
 * 1. Base Tariff = provider.baseFare * category.fareMultiplier
 * 2. Distance Tariff = distanceKm * provider.perKmRate * category.fareMultiplier
 * 3. Ride Time Tariff = durationMin * provider.perMinRate * category.durationMultiplier
 * 4. Subtotal = Base + Distance + Time
 * 5. Surged Subtotal = Subtotal * surgeMultiplier
 * 6. Minimum Fare Rule = if (Surged Subtotal < minFare) total = minFare with explicit adjustment tracking.
 */
public class UberFareCalculator implements FareCalculator {

    @Override
    public FareEstimate calculate(RideProvider provider, double distanceKm, int durationMin, VehicleCategory category, double surgeMultiplier) {
        double categoryFareMultiplier = category.getFareMultiplier();
        double categoryDurationMultiplier = category.getDurationMultiplier();

        // 1. Base fare adjusted by category
        double baseFare = Math.round((provider.getBaseFare() * categoryFareMultiplier) * 100.0) / 100.0;

        // 2. Distance fare
        double distanceFare = Math.round((distanceKm * provider.getPerKmRate() * categoryFareMultiplier) * 100.0) / 100.0;

        // 3. Time fare
        double timeFare = Math.round((durationMin * provider.getPerMinRate() * categoryDurationMultiplier) * 100.0) / 100.0;

        // 4. Subtotal before surge
        double subtotal = Math.round((baseFare + distanceFare + timeFare) * 100.0) / 100.0;

        // 5. Surged subtotal
        double surgedSubtotal = Math.round((subtotal * surgeMultiplier) * 100.0) / 100.0;

        // 6. Minimum fare rule across all 4 categories
        double minFare = (category == VehicleCategory.BIKE) ? 25.0 : 
                        ((category == VehicleCategory.AUTO) ? 35.0 : 
                        ((category == VehicleCategory.CAB_PREMIUM) ? 75.0 : 50.0));

        double minFareAdjustment = 0.0;
        double totalFare = surgedSubtotal;
        if (surgedSubtotal < minFare) {
            minFareAdjustment = Math.round((minFare - surgedSubtotal) * 100.0) / 100.0;
            totalFare = minFare;
        }

        // Estimated ETA (arrival time in minutes)
        int estimatedTimeMin = Math.max(3, (int) Math.round(durationMin * categoryDurationMultiplier));
        String bookingUrl = "https://m.uber.com/looking";

        FareEstimate estimate = new FareEstimate(
            provider.getProviderId(),
            provider.getProviderName(),
            category.getDisplayName(),
            baseFare,
            distanceFare,
            timeFare,
            surgeMultiplier,
            totalFare,
            estimatedTimeMin,
            distanceKm,
            bookingUrl
        );
        estimate.setSubtotal(subtotal);
        estimate.setMinFareAdjustment(minFareAdjustment);
        estimate.setMinimumFareThreshold(minFare);
        return estimate;
    }
}
