package com.rideradar.service.calculator;

import com.rideradar.model.FareEstimate;
import com.rideradar.model.RideProvider;
import com.rideradar.model.VehicleCategory;

/**
 * OlaFareCalculator - Implements Ola's Indian fare estimation model.
 * 
 * Mathematical Model:
 * 1. Base Tariff = provider.baseFare * category.fareMultiplier
 * 2. Distance Tariff = distanceKm * provider.perKmRate * category.fareMultiplier
 * 3. Ride Time Tariff = durationMin * provider.perMinRate * category.durationMultiplier
 * 4. Subtotal = Base + Distance + Time
 * 5. Surged Subtotal = Subtotal * surgeMultiplier
 * 6. Minimum Fare Rule = if (Surged Subtotal < minFare) total = minFare with explicit adjustment tracking.
 */
public class OlaFareCalculator implements FareCalculator {

    @Override
    public FareEstimate calculate(RideProvider provider, double distanceKm, int durationMin, VehicleCategory category, double surgeMultiplier) {
        double categoryFareMultiplier = category.getFareMultiplier();
        double categoryDurationMultiplier = category.getDurationMultiplier();

        // Ola has specialized economical Auto pricing in Indian cities
        if (category == VehicleCategory.AUTO) {
            categoryFareMultiplier = 0.70;
        }

        double baseFare = Math.round((provider.getBaseFare() * categoryFareMultiplier) * 100.0) / 100.0;
        double distanceFare = Math.round((distanceKm * provider.getPerKmRate() * categoryFareMultiplier) * 100.0) / 100.0;
        double timeFare = Math.round((durationMin * provider.getPerMinRate() * categoryDurationMultiplier) * 100.0) / 100.0;

        double subtotal = Math.round((baseFare + distanceFare + timeFare) * 100.0) / 100.0;
        double surgedSubtotal = Math.round((subtotal * surgeMultiplier) * 100.0) / 100.0;

        // Minimum fare boundary across all 4 categories
        double minFare = (category == VehicleCategory.BIKE) ? 20.0 : 
                        ((category == VehicleCategory.AUTO) ? 30.0 : 
                        ((category == VehicleCategory.CAB_PREMIUM) ? 70.0 : 45.0));

        double minFareAdjustment = 0.0;
        double totalFare = surgedSubtotal;
        if (surgedSubtotal < minFare) {
            minFareAdjustment = Math.round((minFare - surgedSubtotal) * 100.0) / 100.0;
            totalFare = minFare;
        }

        int estimatedTimeMin = Math.max(4, (int) Math.round(durationMin * categoryDurationMultiplier));
        String bookingUrl = "https://book.olacabs.com";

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
