package com.rideradar.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

import com.rideradar.config.DBConnection;
import com.rideradar.model.FareEstimate;

/**
 * FareDAO - Data Access Object for persisting and retrieving fare estimates.
 * 
 * Preserves the original getFareEstimates(int searchId) method and matches
 * the exact MySQL table columns:
 * - estimate_id (INT)
 * - search_id (INT)
 * - provider_id (INT)
 * - base_fare (DECIMAL)
 * - surge_multiplier (DECIMAL)
 * - total_fare (DECIMAL)
 * - estimated_time_min (INT)
 * - created_at (TIMESTAMP)
 */
public class FareDAO {

    /**
     * Preserved original method: Retrieves fare estimates for a specific search ID.
     */
    public List<FareEstimate> getFareEstimates(int searchId) {

        List<FareEstimate> fares = new ArrayList<>();

        String sql = "SELECT fe.provider_id, rp.provider_name, fe.vehicle_type, fe.base_fare, " +
                     "fe.surge_multiplier, fe.total_fare, fe.estimated_time_min " +
                     "FROM fare_estimates fe " +
                     "JOIN ride_providers rp " +
                     "ON fe.provider_id = rp.provider_id " +
                     "WHERE fe.search_id = ? " +
                     "ORDER BY fe.total_fare ASC";

        try (Connection con = DBConnection.getConnection()) {
            if (con == null) return fares;
            try (PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = execute(ps, searchId)) {

                while (rs.next()) {

                FareEstimate fare = new FareEstimate(
                    rs.getString("provider_name"),
                    rs.getDouble("base_fare"),
                    rs.getDouble("surge_multiplier"),
                    rs.getDouble("total_fare"),
                    rs.getInt("estimated_time_min")
                );
                // Preserve metadata stored by the detailed fare persistence path.
                fare.setProviderId(rs.getInt("provider_id"));
                fare.setVehicleType(rs.getString("vehicle_type"));

                fares.add(fare);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return fares;
    }

    /**
     * Persists a single fare estimate into `fare_estimates` table matching exact columns.
     */
    public void saveFareEstimate(int searchId, FareEstimate fare) {
        try (Connection con = DBConnection.getConnection()) {
            if (con == null) return;
            saveFareEstimate(con, searchId, fare);
        } catch (Exception e) {
            System.err.println("[FareDAO] Notice while saving fare estimate: " + e.getMessage());
        }
    }

    /**
     * Saves a list of calculated fare estimates in batch for a search.
     */
    public void saveAllFareEstimates(int searchId, List<FareEstimate> estimates) {
        for (FareEstimate fare : estimates) {
            saveFareEstimate(searchId, fare);
        }
    }

    public void saveAllFareEstimates(Connection con, int searchId, List<FareEstimate> estimates) throws java.sql.SQLException {
        for (FareEstimate fare : estimates) saveFareEstimate(con, searchId, fare);
    }

    public void saveFareEstimate(Connection con, int searchId, FareEstimate fare) throws java.sql.SQLException {
        String sql = "INSERT INTO fare_estimates (search_id, provider_id, vehicle_type, base_fare, surge_multiplier, total_fare, estimated_time_min) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, searchId);
            ps.setInt(2, fare.getProviderId() > 0 ? fare.getProviderId() : 1);
            ps.setString(3, fare.getVehicleType());
            ps.setDouble(4, fare.getBaseFare());
            ps.setDouble(5, fare.getSurgeMultiplier());
            ps.setDouble(6, fare.getTotalFare());
            ps.setInt(7, fare.getEstimatedTimeMin());
            ps.executeUpdate();
        }
    }

    private ResultSet execute(PreparedStatement ps, int searchId) throws java.sql.SQLException {
        ps.setInt(1, searchId);
        return ps.executeQuery();
    }
}
