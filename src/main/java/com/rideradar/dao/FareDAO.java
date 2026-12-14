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
 * - estimated_at (TIMESTAMP)
 */
public class FareDAO {

    /**
     * Preserved original method: Retrieves fare estimates for a specific search ID.
     */
    public List<FareEstimate> getFareEstimates(int searchId) {

        List<FareEstimate> fares = new ArrayList<>();

        String sql = "SELECT rp.provider_name, fe.base_fare, " +
                     "fe.surge_multiplier, fe.total_fare, " +
                     "fe.estimated_time_min " +
                     "FROM fare_estimates fe " +
                     "JOIN ride_providers rp " +
                     "ON fe.provider_id = rp.provider_id " +
                     "WHERE fe.search_id = ? " +
                     "ORDER BY fe.total_fare ASC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, searchId);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {

                FareEstimate fare = new FareEstimate(
                    rs.getString("provider_name"),
                    rs.getDouble("base_fare"),
                    rs.getDouble("surge_multiplier"),
                    rs.getDouble("total_fare"),
                    rs.getInt("estimated_time_min")
                );

                fares.add(fare);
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
        String sql = "INSERT INTO fare_estimates (search_id, provider_id, base_fare, surge_multiplier, total_fare, estimated_time_min) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection con = DBConnection.getConnection()) {
            if (con == null) return;

            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, searchId);
                ps.setInt(2, fare.getProviderId() > 0 ? fare.getProviderId() : 1);
                ps.setDouble(3, fare.getBaseFare());
                ps.setDouble(4, fare.getSurgeMultiplier());
                ps.setDouble(5, fare.getTotalFare());
                ps.setInt(6, fare.getEstimatedTimeMin());
                ps.executeUpdate();
            }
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
}
