package com.rideradar.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.rideradar.config.DBConnection;
import com.rideradar.model.RideProvider;

/**
 * ProviderDAO - Manages retrieval of ride providers from the existing MySQL database.
 * 
 * Reuses existing `ride_providers` table columns:
 * - provider_id (INT)
 * - provider_name (VARCHAR)
 * - description (VARCHAR)
 * - is_active (BIT / BOOLEAN)
 */
public class ProviderDAO {

    /**
     * Retrieves all active ride providers from the database.
     */
    public List<RideProvider> getActiveProviders() {
        List<RideProvider> providers = new ArrayList<>();
        String sql = "SELECT provider_id, provider_name, description, is_active " +
                     "FROM ride_providers WHERE is_active = 1 OR is_active IS TRUE " +
                     "ORDER BY provider_id ASC";

        try (Connection con = DBConnection.getConnection()) {
            if (con == null) {
                return getDefaultProviders(); // Graceful fallback
            }

            return getActiveProviders(con);
        } catch (SQLException e) {
            System.err.println("[ProviderDAO] Error loading providers: " + e.getMessage());
            return getDefaultProviders();
        }
    }

    public List<RideProvider> getActiveProviders(Connection con) throws SQLException {
        List<RideProvider> providers = new ArrayList<>();
        String sql = "SELECT provider_id, provider_name, description, is_active " +
                     "FROM ride_providers WHERE is_active = 1 OR is_active IS TRUE ORDER BY provider_id ASC";
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    int id = rs.getInt("provider_id");
                    String name = rs.getString("provider_name");

                    // Map provider baseline rates based on the provider identity
                    double rating = 4.5;
                    double baseFare = 45.0;
                    double perKm = 14.5;
                    double perMin = 2.5;

                    if ("Ola".equalsIgnoreCase(name)) {
                        rating = 4.2;
                        baseFare = 40.0;
                        perKm = 13.8;
                        perMin = 2.2;
                    } else if ("Rapido".equalsIgnoreCase(name)) {
                        rating = 4.4;
                        baseFare = 25.0;
                        perKm = 10.0;
                        perMin = 1.5;
                    }

                    RideProvider provider = new RideProvider(id, name, rating, baseFare, perKm, perMin);
                    providers.add(provider);
                }
            }

        if (providers.isEmpty()) {
            return getDefaultProviders();
        }

        return providers;
    }

    /**
     * In-memory fallback providers to ensure application stability.
     */
    public List<RideProvider> getDefaultProviders() {
        List<RideProvider> fallback = new ArrayList<>();
        fallback.add(new RideProvider(1, "Uber", 4.5, 45.0, 14.5, 2.5));
        fallback.add(new RideProvider(2, "Ola", 4.2, 40.0, 13.8, 2.2));
        fallback.add(new RideProvider(3, "Rapido", 4.4, 25.0, 10.0, 1.5));
        return fallback;
    }
}
