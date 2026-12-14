package com.rideradar.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * DBConnection - Database Connection Manager for RideRadar.
 * 
 * Demonstrates:
 * 1. JDBC Driver Loading & Connection Management.
 * 2. Secure credential loading via Environment Variables (preventing sensitive credential exposure in GitHub).
 * 3. Robust SQLException handling.
 */
public class DBConnection {

    // Default configuration with fallback (with 2-second connection timeout to prevent startup hangs)
    private static final String DEFAULT_URL = 
        "jdbc:mysql://localhost:3306/rideradar_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&connectTimeout=2000&socketTimeout=2000";

    /** Retrieve DB_URL from the process environment, then local .env, or use the safe default. */
    private static String getUrl() {
        String envUrl = getConfigValue("DB_URL");
        return (envUrl != null && !envUrl.trim().isEmpty()) ? envUrl : DEFAULT_URL;
    }

    /** Retrieve DB_USER from the process environment or local .env. */
    private static String getUser() {
        return getConfigValue("DB_USER");
    }

    /** Retrieve DB_PASSWORD from the process environment or local .env. */
    private static String getPassword() {
        return getConfigValue("DB_PASSWORD");
    }

    private static String getConfigValue(String key) {
        String processValue = System.getenv(key);
        if (processValue != null && !processValue.isBlank()) {
            return processValue.trim();
        }

        Path envFile = Path.of(".env");
        if (!Files.isRegularFile(envFile)) return null;

        try {
            for (String line : Files.readAllLines(envFile)) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                int separator = trimmed.indexOf('=');
                if (separator <= 0 || !key.equals(trimmed.substring(0, separator).trim())) continue;
                String value = trimmed.substring(separator + 1).trim();
                if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
                    value = value.substring(1, value.length() - 1);
                }
                return value;
            }
        } catch (IOException ignored) {
            // Missing/unreadable local configuration is handled as unavailable credentials.
        }
        return null;
    }

    /** Returns whether both database credential values are configured without exposing them. */
    public static boolean hasConfiguredCredentials() {
        String user = getUser();
        String password = getPassword();
        return user != null && !user.isBlank() && password != null && !password.isBlank();
    }

    /**
     * Obtains a new database connection using JDBC DriverManager.
     * 
     * @return Connection object, or null if connection fails
     */
    public static Connection getConnection() {
        try {
            // Explicitly load the MySQL JDBC Driver class
            Class.forName("com.mysql.cj.jdbc.Driver");

            String user = getUser();
            String password = getPassword();
            if (!hasConfiguredCredentials()) {
                System.err.println("[DBConnection] DB_USER and DB_PASSWORD must be configured through environment variables or .env.");
                return null;
            }
            Connection con = DriverManager.getConnection(getUrl(), user, password);
            return con;

        } catch (ClassNotFoundException e) {
            System.err.println("[DBConnection] MySQL JDBC Driver not found in classpath!");
            e.printStackTrace();
            return null;
        } catch (SQLException e) {
            System.err.println("[DBConnection] Database Connection Failed: " + e.getMessage());
            return null;
        }
    }

    /**
     * Utility method to test database connectivity.
     */
    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }
}
