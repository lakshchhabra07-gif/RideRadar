package com.rideradar.util.comparator;

import java.util.Comparator;
import com.rideradar.model.FareEstimate;

/**
 * Comparator to sort FareEstimate objects by total fare ascending (Cheapest first).
 * Demonstrates Java Collections Framework and custom Comparator interface.
 */
public class FarePriceComparator implements Comparator<FareEstimate> {
    @Override
    public int compare(FareEstimate f1, FareEstimate f2) {
        return Double.compare(f1.getTotalFare(), f2.getTotalFare());
    }
}
