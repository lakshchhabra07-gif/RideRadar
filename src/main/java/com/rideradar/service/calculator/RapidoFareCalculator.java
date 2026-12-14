package com.rideradar.service.calculator;

import com.rideradar.model.FareEstimate;
import com.rideradar.model.RideProvider;
import com.rideradar.model.VehicleCategory;

/**
 * RapidoFareCalculator - Implements Rapido's Indian fare estimation model.
 * 
 * Rapido specializes in Bike Taxi and Auto, with ultra-low base rates
 * and reduced surge sensitivity.
 */
public class RapidoFareCalculator implements FareCalculator {

    @Override
    public FareEstimate calculate(RideProvider provider, double distanceKm, int durationMin, VehicleCategory category, double surgeMultiplier) {
        double categoryFareMultiplier = category.getFareMultiplier();
        double categoryDurationMultiplier = category.getDurationMultiplier();

        // Rapido discount on 2-wheelers and 3-wheelers
        if (category == VehicleCategory.BIKE) {
            categoryFareMultiplier = 0.50; // Extra cheap for bike
        } else if (category == VehicleCategory.AUTO) {
            categoryFareMultiplier = 0.68;
        }

        // Rapido has lower surge intensity on average
        double rapidoSurge = Math.max(1.0, 1.0 + (surgeMultiplier - 1.0) * 0.75);
        rapidoSurge = Math.round(rapidoSurge * 100.0) / 100.0;

        double baseFare = Math.round((provider.getBaseFare() * categoryFareMultiplier) * 100.0) / 100.0;
        double distanceFare = Math.round((distanceKm * provider.getPerKmRate() * categoryFareMultiplier) * 100.0) / 100.0;
        double timeFare = Math.round((durationMin * provider.getPerMinRate() * categoryDurationMultiplier * 0.8) * 100.0) / 100.0;

        double subtotal = Math.round((baseFare + distanceFare + timeFare) * 100.0) / 100.0;
        double surgedSubtotal = Math.round((subtotal * rapidoSurge) * 100.0) / 100.0;

        // Minimum fare boundary across all 4 categories
        double minFare = (category == VehicleCategory.BIKE) ? 19.0 : 
                        ((category == VehicleCategory.AUTO) ? 29.0 : 
                        ((category == VehicleCategory.CAB_PREMIUM) ? 65.0 : 40.0));

        double minFareAdjustment = 0.0;
        double totalFare = surgedSubtotal;
        if (surgedSubtotal < minFare) {
            minFareAdjustment = Math.round((minFare - surgedSubtotal) * 100.0) / 100.0;
            totalFare = minFare;
        }

        int estimatedTimeMin = Math.max(2, (int) Math.round(durationMin * categoryDurationMultiplier * 0.95));
        String bookingUrl = "https://www.rapido.bike";

        FareEstimate estimate = new FareEstimate(
            provider.getProviderId(),
            provider.getProviderName(),
            category.getDisplayName(),
            baseFare,
            distanceFare,
            timeFare,
            rapidoSurge,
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
