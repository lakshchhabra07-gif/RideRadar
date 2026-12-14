package com.rideradar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

import com.rideradar.model.FareEstimate;
import com.rideradar.util.comparator.FareDurationComparator;
import com.rideradar.util.comparator.FarePriceComparator;
import com.rideradar.util.comparator.FareSurgeComparator;

/**
 * Unit tests verifying Java Collections Framework & Comparator sorting.
 */
public class ComparatorTest {

    @Test
    public void testFarePriceComparatorSortsCheapestFirst() {
        List<FareEstimate> list = new ArrayList<>();
        list.add(new FareEstimate("Uber", 50, 1.0, 320.0, 30));
        list.add(new FareEstimate("Rapido", 25, 1.0, 140.0, 22));
        list.add(new FareEstimate("Ola", 40, 1.0, 280.0, 28));

        Collections.sort(list, new FarePriceComparator());

        assertEquals("Rapido", list.get(0).getProviderName());
        assertEquals(140.0, list.get(0).getTotalFare(), 0.01);
        assertEquals("Uber", list.get(2).getProviderName());
    }

    @Test
    public void testFareDurationComparatorSortsFastestFirst() {
        List<FareEstimate> list = new ArrayList<>();
        list.add(new FareEstimate("Uber", 50, 1.0, 320.0, 35));
        list.add(new FareEstimate("Rapido", 25, 1.0, 140.0, 18));
        list.add(new FareEstimate("Ola", 40, 1.0, 280.0, 25));

        Collections.sort(list, new FareDurationComparator());

        assertEquals("Rapido", list.get(0).getProviderName());
        assertEquals(18, list.get(0).getEstimatedTimeMin());
    }

    @Test
    public void testFareSurgeComparatorSortsLowestSurgeFirst() {
        List<FareEstimate> list = new ArrayList<>();
        list.add(new FareEstimate("Uber", 50, 1.5, 350.0, 25));
        list.add(new FareEstimate("Ola", 40, 1.1, 260.0, 25));
        list.add(new FareEstimate("Rapido", 25, 1.0, 150.0, 20));

        Collections.sort(list, new FareSurgeComparator());

        assertEquals(1.0, list.get(0).getSurgeMultiplier(), 0.01);
        assertEquals(1.5, list.get(2).getSurgeMultiplier(), 0.01);
    }
}
