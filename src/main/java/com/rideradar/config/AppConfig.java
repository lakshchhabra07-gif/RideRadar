package com.rideradar.config;

/**
 * AppConfig - Centralized configuration manager for RideRadar.
 * 
 * Provides:
 * - Default port setting (8081) to avoid conflicts with other local services (such as Apache Tomcat on 8080).
 * - Configurable override via the PORT environment variable.
 */
public class AppConfig {

    public static final int DEFAULT_PORT = 8081;

    /**
     * Determines the active server port.
     * Checks the "PORT" environment variable; if not present or invalid, returns DEFAULT_PORT (8081).
     * 
     * @return active port number
     */
    public static int getPort() {
        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.trim().isEmpty()) {
            try {
                int parsed = Integer.parseInt(envPort.trim());
                if (parsed > 0 && parsed <= 65535) {
                    return parsed;
                }
            } catch (NumberFormatException e) {
                System.err.println("[AppConfig] Warning: Invalid PORT value '" + envPort + "'. Using default port " + DEFAULT_PORT);
            }
        }
        return DEFAULT_PORT;
    }
}
