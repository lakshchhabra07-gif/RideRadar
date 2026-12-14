package com.rideradar.exception;

/**
 * Thrown when an input validation check fails (e.g., negative distance, empty locations).
 */
public class ValidationException extends RideRadarException {
    public ValidationException(String message) {
        super(message);
    }
}
