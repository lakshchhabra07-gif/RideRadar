package com.rideradar;

import java.sql.Connection;
import com.rideradar.config.AppConfig;
import com.rideradar.config.DBConnection;
import com.rideradar.server.RideRadarHttpServer;

/**
 * App - Main Application Entry Point for RideRadar.
 * 
 * Demonstrates:
 * - Centralized port management (AppConfig) defaulting to port 8081 to avoid conflict with Tomcat (8080).
 * - Graceful JVM shutdown hook handling.
 * - Server lifecycle management keeping the process alive to serve requests.
 */
public class App {

    public static void main(String[] args) {

        System.out.println("=================================================");
        System.out.println("   Starting RideRadar Platform (Java 17 / JDBC)  ");
        System.out.println("=================================================");

        // 1. Verify MySQL Database Connection (Preserved from original code)
        // The startup probe is only a health check; do not retain a connection
        // that the HTTP server does not own or need.
        try (Connection con = DBConnection.getConnection()) {
            if (con != null) {
                System.out.println("[App] MySQL Database Connected & Ready.");
            } else {
                System.out.println("[App] MySQL Database not reachable. Operating with in-memory fallbacks.");
            }
        } catch (java.sql.SQLException e) {
            System.err.println("[App] Database health check could not be closed cleanly: " + e.getMessage());
        }

        // 2. Determine active server port (default 8081, overridable by PORT env var)
        int port = AppConfig.getPort();

        try {
            RideRadarHttpServer server = new RideRadarHttpServer(port);

            // Register JVM shutdown hook for graceful termination (Ctrl+C / SIGTERM)
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("\n[App] Shutdown signal received. Stopping server...");
                server.stop();
            }, "RideRadar-Shutdown-Hook"));

            // Start the server
            server.start();

            // Keep main thread alive so the HTTP server continues to serve web requests
            System.out.println("[App] RideRadar is actively listening on port " + port + ". Press Ctrl+C to terminate.");
            
            // Wait indefinitely until the application is stopped
            Thread.currentThread().join();

        } catch (InterruptedException e) {
            System.out.println("[App] Main thread interrupted. Exiting.");
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            System.err.println("[App] FATAL: Failed to start RideRadar HTTP Server: " + e.getMessage());
            e.printStackTrace();
            System.exit(1); // Ensure non-zero exit code so failure is visible
        }
    }
}
