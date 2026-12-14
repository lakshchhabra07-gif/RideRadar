package com.rideradar.util.comparator;

import java.util.Comparator;
import com.rideradar.model.FareEstimate;

/**
 * Comparator to sort FareEstimate objects by estimated time ascending (Fastest first).
 */
public class FareDurationComparator implements Comparator<FareEstimate> {
    @Override
    public int compare(FareEstimate f1, FareEstimate f2) {
        return Integer.compare(f1.getEstimatedTimeMin(), f2.getEstimatedTimeMin());
    }
}
