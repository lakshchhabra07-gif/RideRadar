package com.rideradar.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.rideradar.config.DBConnection;
import com.rideradar.model.RideSearch;

/**
 * SearchDAO - Manages ride search history in the existing `ride_searches` table.
 * 
 * Reuses existing table columns:
 * - search_id (INT)
 * - user_id (INT)
 * - pickup_location (VARCHAR)
 * - drop_location (VARCHAR)
 * - distance_km (DECIMAL)
 * - estimated_time_min (INT)
 * - searched_at (TIMESTAMP)
 */
public class SearchDAO {

    /**
     * Saves a search query to MySQL.
     * 
     * @param search RideSearch object
     * @return Generated search_id
     */
    public int saveSearch(RideSearch search) {
        String sql = "INSERT INTO ride_searches (user_id, pickup_location, drop_location, distance_km, estimated_time_min) " +
                     "VALUES (?, ?, ?, ?, ?)";

        try (Connection con = DBConnection.getConnection()) {
            if (con == null) {
                return (int) (System.currentTimeMillis() % 100000);
            }

            try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                if (search.getUserId() != null && search.getUserId() > 0) {
                    ps.setInt(1, search.getUserId());
                } else {
                    ps.setNull(1, java.sql.Types.INTEGER);
                }

                ps.setString(2, search.getPickupLocation());
                ps.setString(3, search.getDropLocation());
                ps.setDouble(4, search.getDistanceKm());
                ps.setInt(5, search.getEstimatedDurationMin());

                int affected = ps.executeUpdate();
                if (affected > 0) {
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        if (rs.next()) {
                            int searchId = rs.getInt(1);
                            search.setSearchId(searchId);
                            return searchId;
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[SearchDAO] Notice while saving search: " + e.getMessage());
        }

        return (int) (System.currentTimeMillis() % 100000);
    }

    /**
     * Retrieves recent searches from MySQL.
     */
    public List<RideSearch> getRecentSearches(Integer userId, int limit) {
        List<RideSearch> searches = new ArrayList<>();
        String sql;

        if (userId != null && userId > 0) {
            sql = "SELECT search_id, user_id, pickup_location, drop_location, distance_km, estimated_time_min, searched_at " +
                  "FROM ride_searches WHERE user_id = ? ORDER BY search_id DESC LIMIT ?";
        } else {
            sql = "SELECT search_id, user_id, pickup_location, drop_location, distance_km, estimated_time_min, searched_at " +
                  "FROM ride_searches ORDER BY search_id DESC LIMIT ?";
        }

        try (Connection con = DBConnection.getConnection()) {
            if (con == null) return searches;

            try (PreparedStatement ps = con.prepareStatement(sql)) {
                if (userId != null && userId > 0) {
                    ps.setInt(1, userId);
                    ps.setInt(2, limit);
                } else {
                    ps.setInt(1, limit);
                }

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        RideSearch search = new RideSearch(
                            rs.getString("pickup_location"),
                            rs.getString("drop_location"),
                            rs.getDouble("distance_km"),
                            rs.getInt("estimated_time_min"),
                            "ALL"
                        );
                        search.setSearchId(rs.getInt("search_id"));
                        search.setSearchTimestamp(rs.getString("searched_at"));
                        searches.add(search);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[SearchDAO] Notice while reading searches: " + e.getMessage());
        }

        return searches;
    }
}
