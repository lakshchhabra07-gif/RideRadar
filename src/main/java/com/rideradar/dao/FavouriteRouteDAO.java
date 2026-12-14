package com.rideradar.dao;

import com.rideradar.config.DBConnection;
import com.rideradar.exception.DatabaseException;
import com.rideradar.model.FavouriteRoute;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** JDBC data access for user-owned favourite routes. */
public class FavouriteRouteDAO {
    public FavouriteRoute addFavouriteRoute(FavouriteRoute route) {
        String sql = "INSERT INTO favourite_routes (user_id, source, destination) VALUES (?, ?, ?)";
        try (Connection connection = requireConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, route.getUserId());
            statement.setString(2, route.getSource());
            statement.setString(3, route.getDestination());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) route.setFavouriteId(keys.getInt(1));
            }
            return route;
        } catch (Exception e) {
            throw new DatabaseException("Unable to save favourite route.", e);
        }
    }

    public List<FavouriteRoute> getFavouriteRoutesByUserId(int userId) {
        List<FavouriteRoute> routes = new ArrayList<>();
        String sql = "SELECT favourite_id, user_id, source, destination, created_at " +
                "FROM favourite_routes WHERE user_id = ? ORDER BY created_at DESC, favourite_id DESC";
        try (Connection connection = requireConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) routes.add(map(results));
            }
            return routes;
        } catch (Exception e) {
            throw new DatabaseException("Unable to load favourite routes.", e);
        }
    }

    public FavouriteRoute getFavouriteRouteById(int userId, int favouriteId) {
        String sql = "SELECT favourite_id, user_id, source, destination, created_at " +
                "FROM favourite_routes WHERE user_id = ? AND favourite_id = ?";
        try (Connection connection = requireConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setInt(2, favouriteId);
            try (ResultSet results = statement.executeQuery()) {
                return results.next() ? map(results) : null;
            }
        } catch (Exception e) {
            throw new DatabaseException("Unable to load favourite route.", e);
        }
    }

    public boolean removeFavouriteRoute(int userId, int favouriteId) {
        try (Connection connection = requireConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM favourite_routes WHERE user_id = ? AND favourite_id = ?")) {
            statement.setInt(1, userId);
            statement.setInt(2, favouriteId);
            return statement.executeUpdate() == 1;
        } catch (Exception e) {
            throw new DatabaseException("Unable to remove favourite route.", e);
        }
    }

    public boolean isFavouriteRoute(int userId, String source, String destination) {
        try (Connection connection = requireConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT 1 FROM favourite_routes WHERE user_id = ? AND source = ? AND destination = ? LIMIT 1")) {
            statement.setInt(1, userId);
            statement.setString(2, source);
            statement.setString(3, destination);
            try (ResultSet results = statement.executeQuery()) { return results.next(); }
        } catch (Exception e) {
            throw new DatabaseException("Unable to check favourite route.", e);
        }
    }

    private Connection requireConnection() {
        Connection connection = DBConnection.getConnection();
        if (connection == null) throw new DatabaseException("Database connection is unavailable.", null);
        return connection;
    }

    private FavouriteRoute map(ResultSet results) throws java.sql.SQLException {
        return new FavouriteRoute(results.getInt("favourite_id"), results.getInt("user_id"),
                results.getString("source"), results.getString("destination"), results.getString("created_at"));
    }
}
