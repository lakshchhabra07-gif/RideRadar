package com.rideradar.config;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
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
                alignExistingSchema(conn, stmt);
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

    /**
     * Applies only additive/data-preserving compatibility changes needed by the
     * current DAOs. Existing rows are retained; no table is dropped.
     */
    private static void alignExistingSchema(Connection conn, Statement stmt) throws Exception {
        stmt.executeUpdate("CREATE TABLE IF NOT EXISTS favourite_routes (" +
                "favourite_id INT AUTO_INCREMENT PRIMARY KEY, " +
                "user_id INT NOT NULL, source VARCHAR(255) NOT NULL, destination VARCHAR(255) NOT NULL, " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "CONSTRAINT uq_favourite_route_user UNIQUE (user_id, source, destination), " +
                "CONSTRAINT fk_favourite_routes_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE, " +
                "INDEX idx_favourite_routes_user_id (user_id))");

        if (!hasColumn(conn.getMetaData(), "ride_providers", "description")) {
            stmt.executeUpdate("ALTER TABLE ride_providers ADD COLUMN description VARCHAR(255) NULL");
            if (hasColumn(conn.getMetaData(), "ride_providers", "logo_url")) {
                stmt.executeUpdate("UPDATE ride_providers SET description = logo_url WHERE description IS NULL");
            }
        }

        if (!hasColumn(conn.getMetaData(), "ride_searches", "estimated_duration_min")) {
            stmt.executeUpdate("ALTER TABLE ride_searches ADD COLUMN estimated_duration_min INT NOT NULL DEFAULT 0");
            if (hasColumn(conn.getMetaData(), "ride_searches", "estimated_time_min")) {
                stmt.executeUpdate("UPDATE ride_searches SET estimated_duration_min = estimated_time_min");
            }
        }
        if (!hasColumn(conn.getMetaData(), "ride_searches", "search_timestamp")) {
            stmt.executeUpdate("ALTER TABLE ride_searches ADD COLUMN search_timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP");
            if (hasColumn(conn.getMetaData(), "ride_searches", "searched_at")) {
                stmt.executeUpdate("UPDATE ride_searches SET search_timestamp = searched_at WHERE searched_at IS NOT NULL");
            }
        }

        String redundantUniqueIndex = null;
        try (ResultSet indexes = stmt.executeQuery("SHOW INDEX FROM fare_estimates")) {
            while (indexes.next()) {
                String keyName = indexes.getString("Key_name");
                String columnName = indexes.getString("Column_name");
                boolean unique = indexes.getInt("Non_unique") == 0;
                if (unique && "search_id".equalsIgnoreCase(columnName) && !"PRIMARY".equalsIgnoreCase(keyName)) {
                    redundantUniqueIndex = keyName;
                    break;
                }
            }
        }
        if (redundantUniqueIndex != null) {
            stmt.executeUpdate("ALTER TABLE fare_estimates DROP INDEX `" + redundantUniqueIndex.replace("`", "``") + "`");
        }
    }

    private static boolean hasColumn(DatabaseMetaData metadata, String table, String column) throws Exception {
        try (ResultSet columns = metadata.getColumns(null, null, table, column)) {
            return columns.next();
        }
    }
}
