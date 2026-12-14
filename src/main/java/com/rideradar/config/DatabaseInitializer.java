package com.rideradar.config;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

/**
 * DatabaseInitializer - Safely verifies that required tables and providers exist
 * without dropping or modifying any pre-existing tables or columns.
 */
public class DatabaseInitializer {

    public static void initialize() {
        try (Connection conn = DBConnection.getConnection()) {
            if (conn == null) {
                System.out.println("[DatabaseInitializer] Skipping auto-init: DB not reachable.");
                return;
            }

            try (Statement stmt = conn.createStatement()) {
                // Ensure default providers are present if table is empty
                try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM ride_providers")) {
                    if (rs.next() && rs.getInt(1) == 0) {
                        stmt.executeUpdate(
                            "INSERT INTO ride_providers (provider_id, provider_name, description, is_active) VALUES " +
                            "(1, 'Uber', 'Cab and ride booking service', 1)," +
                            "(2, 'Ola', 'Ride-hailing service', 1)," +
                            "(3, 'Rapido', 'Bike and cab ride service', 1)"
                        );
                        System.out.println("[DatabaseInitializer] Default ride_providers inserted.");
                    }
                }

                System.out.println("[DatabaseInitializer] Database verified successfully.");
            }
        } catch (Exception e) {
            System.err.println("[DatabaseInitializer] Notice: " + e.getMessage());
        }
    }
}
