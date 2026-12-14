package com.rideradar.exception;

/**
 * Base custom application exception for RideRadar.
 * Demonstrates Java Exception hierarchy and custom exception handling.
 */
public class RideRadarException extends Exception {
    public RideRadarException(String message) {
        super(message);
    }

    public RideRadarException(String message, Throwable cause) {
        super(message, cause);
    }
}
