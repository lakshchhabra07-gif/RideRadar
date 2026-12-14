package com.rideradar.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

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

    /**
     * Retrieve database URL from environment variable DB_URL, or use default.
     */
    private static String getUrl() {
        String envUrl = System.getenv("DB_URL");
        return (envUrl != null && !envUrl.trim().isEmpty()) ? envUrl : DEFAULT_URL;
    }

    /**
     * Retrieve database user from environment variable DB_USER, or use default.
     */
    private static String getUser() {
        String envUser = System.getenv("DB_USER");
        return envUser;
    }

    /**
     * Retrieve database password from environment variable DB_PASSWORD.
     * No password fallback is used; credentials must come from the environment.
     */
    private static String getPassword() {
        String envPass = System.getenv("DB_PASSWORD");
        return envPass;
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
            if (user == null || user.isBlank() || password == null || password.isBlank()) {
                System.err.println("[DBConnection] DB_USER and DB_PASSWORD must be configured through environment variables.");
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
