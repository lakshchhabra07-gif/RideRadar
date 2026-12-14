package com.rideradar.util.comparator;

import java.util.Comparator;
import com.rideradar.model.FareEstimate;

/**
 * Comparator to sort FareEstimate objects by lowest surge multiplier.
 */
public class FareSurgeComparator implements Comparator<FareEstimate> {
    @Override
    public int compare(FareEstimate f1, FareEstimate f2) {
        return Double.compare(f1.getSurgeMultiplier(), f2.getSurgeMultiplier());
    }
}
