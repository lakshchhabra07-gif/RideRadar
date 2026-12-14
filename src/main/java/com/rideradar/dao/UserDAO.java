package com.rideradar.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import com.rideradar.config.DBConnection;
import com.rideradar.exception.DatabaseException;
import com.rideradar.model.User;
import com.rideradar.util.PasswordUtil;

/**
 * UserDAO - Manages user registration, authentication, and retrieval in MySQL.
 */
public class UserDAO {

    /**
     * Registers a new user.
     * 
     * @param fullName User's full name
     * @param email User's unique email address
     * @param plainPassword Raw password (hashed via BCrypt)
     * @param phone Contact number
     * @return User object with generated userId
     * @throws DatabaseException if email exists or SQL error occurs
     */
    public User registerUser(String fullName, String email, String plainPassword, String phone) throws DatabaseException {
        String sql = "INSERT INTO users (full_name, email, password_hash, phone) VALUES (?, ?, ?, ?)";
        String passwordHash = PasswordUtil.hashPassword(plainPassword);

        try (Connection con = DBConnection.getConnection()) {
            if (con == null) {
                throw new DatabaseException("Database connection unavailable", null);
            }

            try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, fullName);
                String normalizedEmail = email.trim().toLowerCase();
                ps.setString(2, normalizedEmail);
                ps.setString(3, passwordHash);
                ps.setString(4, phone);

                int rows = ps.executeUpdate();
                if (rows > 0) {
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        if (rs.next()) {
                        int userId = rs.getInt(1);
                        return new User(userId, fullName, normalizedEmail, phone);
                        }
                    }
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Registration failed (Email may already exist): " + e.getMessage(), e);
        }

        return null;
    }

    /**
     * Authenticates a user by email and password.
     */
    public User authenticateUser(String email, String plainPassword) throws DatabaseException {
        String sql = "SELECT user_id, full_name, email, password_hash, phone, created_at FROM users WHERE email = ?";

        try (Connection con = DBConnection.getConnection()) {
            if (con == null) {
                throw new DatabaseException("Database connection unavailable", null);
            }

            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, email.trim().toLowerCase());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String storedHash = rs.getString("password_hash");
                        if (PasswordUtil.verifyPassword(plainPassword, storedHash)) {
                            if (PasswordUtil.isLegacySha256(storedHash)) {
                                migrateLegacyPassword(con, rs.getInt("user_id"), plainPassword);
                            }
                            User user = new User(
                                rs.getInt("user_id"),
                                rs.getString("full_name"),
                                rs.getString("email"),
                                rs.getString("phone")
                            );
                            user.setCreatedAt(rs.getString("created_at"));
                            return user;
                        }
                    }
                }
            }
        }
        catch (SQLException e) {
            throw new DatabaseException("Login failed: " + e.getMessage(), e);
        }

        return null; // Invalid credentials
    }

    private void migrateLegacyPassword(Connection con, int userId, String plainPassword) throws SQLException {
        String sql = "UPDATE users SET password_hash = ? WHERE user_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, PasswordUtil.hashPassword(plainPassword));
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    /**
     * Finds a user by ID.
     */
    public User findById(int userId) throws DatabaseException {
        String sql = "SELECT user_id, full_name, email, phone, created_at FROM users WHERE user_id = ?";

        try (Connection con = DBConnection.getConnection()) {
            if (con == null) {
                throw new DatabaseException("Database connection unavailable", null);
            }
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        User user = new User();
                        user.setUserId(rs.getInt("user_id"));
                        user.setFullName(rs.getString("full_name"));
                        user.setEmail(rs.getString("email"));
                        user.setPhone(rs.getString("phone"));
                        user.setCreatedAt(rs.getString("created_at"));
                        return user;
                    }
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to find user by ID: " + e.getMessage(), e);
        }
        return null;
    }
}
