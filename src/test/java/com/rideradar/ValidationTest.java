package com.rideradar;

import org.junit.Test;

import com.rideradar.exception.ValidationException;
import com.rideradar.service.FareService;

/**
 * Unit tests verifying input validation and custom exceptions.
 */
public class ValidationTest {

    @Test(expected = ValidationException.class)
    public void testEmptyPickupThrowsValidationException() throws ValidationException {
        FareService service = new FareService();
        service.compareFares(null, "", "Connaught Place", 10.0, "ALL", 1.0);
    }

    @Test(expected = ValidationException.class)
    public void testSamePickupAndDropThrowsValidationException() throws ValidationException {
        FareService service = new FareService();
        service.compareFares(null, "Delhi Airport", "Delhi Airport", 5.0, "ALL", 1.0);
    }

    @Test(expected = ValidationException.class)
    public void testNonFiniteDistanceThrowsValidationException() throws ValidationException {
        new FareService().compareFares(null, "Delhi Airport", "Connaught Place", Double.NaN, "ALL", 1.0);
    }

    @Test(expected = ValidationException.class)
    public void testOutOfRangeSurgeThrowsValidationException() throws ValidationException {
        new FareService().compareFares(null, "Delhi Airport", "Connaught Place", 10.0, "ALL", 3.0);
    }
}
