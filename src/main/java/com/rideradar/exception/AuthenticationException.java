package com.rideradar.exception;

/**
 * Thrown when authentication or registration fails.
 */
public class AuthenticationException extends RideRadarException {
    public AuthenticationException(String message) {
        super(message);
    }
}
