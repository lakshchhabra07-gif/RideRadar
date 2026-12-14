package com.rideradar.exception;

/**
 * Thrown when database operations fail.
 */
public class DatabaseException extends RuntimeException {
    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
