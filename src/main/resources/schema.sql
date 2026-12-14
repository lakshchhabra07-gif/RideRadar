-- ==========================================================
-- RideRadar Database Schema (MySQL)
-- Safe, Non-destructive schema definition for university CE3
-- Reuses: users, ride_providers, ride_searches, fare_estimates
-- ==========================================================

CREATE DATABASE IF NOT EXISTS rideradar_db;
USE rideradar_db;

-- 1. Users Table (for Authentication & Session Management)
CREATE TABLE IF NOT EXISTS users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    phone VARCHAR(20),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. Ride Providers Table (Uber, Ola, Rapido)
CREATE TABLE IF NOT EXISTS ride_providers (
    provider_id INT AUTO_INCREMENT PRIMARY KEY,
    provider_name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(255),
    rating DECIMAL(2,1) DEFAULT 4.2,
    base_fare DECIMAL(6,2) DEFAULT 30.00,
    per_km_rate DECIMAL(6,2) DEFAULT 12.50,
    per_min_rate DECIMAL(6,2) DEFAULT 2.00,
    is_active BOOLEAN DEFAULT TRUE
);

-- 3. Ride Searches Table (Stores search history / routes)
CREATE TABLE IF NOT EXISTS ride_searches (
    search_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NULL,
    pickup_location VARCHAR(255) NOT NULL,
    drop_location VARCHAR(255) NOT NULL,
    distance_km DECIMAL(6,2) NOT NULL,
    estimated_duration_min INT NOT NULL,
    vehicle_type VARCHAR(50) NOT NULL DEFAULT 'ALL',
    search_timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE SET NULL
);

-- 4. Fare Estimates Table (Preserves and stores comparison results)
CREATE TABLE IF NOT EXISTS fare_estimates (
    estimate_id INT AUTO_INCREMENT PRIMARY KEY,
    search_id INT NOT NULL,
    provider_id INT NOT NULL,
    vehicle_type VARCHAR(50) DEFAULT 'CAB_ECONOMY',
    base_fare DECIMAL(8,2) NOT NULL,
    surge_multiplier DECIMAL(4,2) DEFAULT 1.00,
    total_fare DECIMAL(8,2) NOT NULL,
    estimated_time_min INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (search_id) REFERENCES ride_searches(search_id) ON DELETE CASCADE,
    FOREIGN KEY (provider_id) REFERENCES ride_providers(provider_id) ON DELETE CASCADE,
    INDEX idx_fare_estimates_search_id (search_id)
);

CREATE TABLE IF NOT EXISTS favourite_routes (
    favourite_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    source VARCHAR(255) NOT NULL,
    destination VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_favourite_route_user UNIQUE (user_id, source, destination),
    CONSTRAINT fk_favourite_routes_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    INDEX idx_favourite_routes_user_id (user_id)
);

-- Seed Initial Default Providers (using INSERT IGNORE to preserve existing data)
INSERT IGNORE INTO ride_providers (provider_id, provider_name, rating, base_fare, per_km_rate, per_min_rate)
VALUES 
    (1, 'Uber', 4.5, 45.00, 14.50, 2.50),
    (2, 'Ola', 4.2, 40.00, 13.80, 2.20),
    (3, 'Rapido', 4.4, 25.00, 10.00, 1.50);

-- User records are intentionally not seeded. Register through the application
-- so passwords are always stored as BCrypt hashes.
