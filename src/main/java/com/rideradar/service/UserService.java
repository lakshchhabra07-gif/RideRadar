package com.rideradar.service;

import com.rideradar.dao.UserDAO;
import com.rideradar.exception.AuthenticationException;
import com.rideradar.exception.DatabaseException;
import com.rideradar.exception.ValidationException;
import com.rideradar.model.User;

/**
 * UserService - Handles user account registration and authentication logic.
 */
public class UserService {

    private final UserDAO userDAO;

    public UserService() {
        this.userDAO = new UserDAO();
    }

    public UserService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    /**
     * Registers a new user with input validation.
     */
    public User register(String fullName, String email, String password, String phone) throws ValidationException, AuthenticationException {
        if (fullName == null || fullName.trim().length() < 2) {
            throw new ValidationException("Full name must be at least 2 characters.");
        }
        if (email == null || !email.matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
            throw new ValidationException("Please provide a valid email address.");
        }
        if (password == null || password.length() < 6) {
            throw new ValidationException("Password must be at least 6 characters long.");
        }

        try {
            User user = userDAO.registerUser(fullName.trim(), email.trim(), password, (phone != null ? phone.trim() : ""));
            if (user == null) {
                throw new AuthenticationException("Could not complete registration. Please try another email.");
            }
            return user;
        } catch (DatabaseException e) {
            throw new AuthenticationException(e.getMessage());
        }
    }

    /**
     * Authenticates user credentials.
     */
    public User login(String email, String password) throws ValidationException, AuthenticationException {
        if (email == null || email.trim().isEmpty()) {
            throw new ValidationException("Email is required.");
        }
        if (password == null || password.isEmpty()) {
            throw new ValidationException("Password is required.");
        }

        try {
            User user = userDAO.authenticateUser(email, password);
            if (user == null) {
                throw new AuthenticationException("Invalid email or password.");
            }
            return user;
        } catch (DatabaseException e) {
            throw new AuthenticationException("Login error: " + e.getMessage());
        }
    }
}
