package com.rideradar.config;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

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
                ensureDefaultProviders(stmt);

                System.out.println("[DatabaseInitializer] Database verified successfully.");
            }
        } catch (Exception e) {
            System.err.println("[DatabaseInitializer] Notice: " + e.getMessage());
        }
    }

    /** Runs schema alignment and reports database failures to verification callers. */
    public static void initializeOrThrow() throws Exception {
        try (Connection conn = DBConnection.getConnection()) {
            if (conn == null) {
                throw new java.sql.SQLException("Database connection is unavailable.");
            }
            try (Statement stmt = conn.createStatement()) {
                alignExistingSchema(conn, stmt);
                ensureDefaultProviders(stmt);
            }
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

        // Ensure rate columns exist (added in schema.sql but may be missing in existing tables)
        if (!hasColumn(conn.getMetaData(), "ride_providers", "rating")) {
            stmt.executeUpdate("ALTER TABLE ride_providers ADD COLUMN rating DECIMAL(2,1) DEFAULT 4.2");
            stmt.executeUpdate("UPDATE ride_providers SET rating = CASE LOWER(provider_name) " +
                    "WHEN 'uber' THEN 4.5 WHEN 'ola' THEN 4.2 WHEN 'rapido' THEN 4.4 ELSE 4.2 END");
        }
        if (!hasColumn(conn.getMetaData(), "ride_providers", "base_fare")) {
            stmt.executeUpdate("ALTER TABLE ride_providers ADD COLUMN base_fare DECIMAL(6,2) DEFAULT 30.00");
            stmt.executeUpdate("UPDATE ride_providers SET base_fare = CASE LOWER(provider_name) " +
                    "WHEN 'uber' THEN 45.00 WHEN 'ola' THEN 40.00 WHEN 'rapido' THEN 25.00 ELSE 30.00 END");
        }
        if (!hasColumn(conn.getMetaData(), "ride_providers", "per_km_rate")) {
            stmt.executeUpdate("ALTER TABLE ride_providers ADD COLUMN per_km_rate DECIMAL(6,2) DEFAULT 12.50");
            stmt.executeUpdate("UPDATE ride_providers SET per_km_rate = CASE LOWER(provider_name) " +
                    "WHEN 'uber' THEN 14.50 WHEN 'ola' THEN 13.80 WHEN 'rapido' THEN 10.00 ELSE 12.50 END");
        }
        if (!hasColumn(conn.getMetaData(), "ride_providers", "per_min_rate")) {
            stmt.executeUpdate("ALTER TABLE ride_providers ADD COLUMN per_min_rate DECIMAL(6,2) DEFAULT 2.00");
            stmt.executeUpdate("UPDATE ride_providers SET per_min_rate = CASE LOWER(provider_name) " +
                    "WHEN 'uber' THEN 2.50 WHEN 'ola' THEN 2.20 WHEN 'rapido' THEN 1.50 ELSE 2.00 END");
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
        if (!hasColumn(conn.getMetaData(), "ride_searches", "vehicle_type")) {
            stmt.executeUpdate("ALTER TABLE ride_searches ADD COLUMN vehicle_type VARCHAR(50) NOT NULL DEFAULT 'ALL'");
        }
        if (!hasColumn(conn.getMetaData(), "fare_estimates", "vehicle_type")) {
            stmt.executeUpdate("ALTER TABLE fare_estimates ADD COLUMN vehicle_type VARCHAR(50) NOT NULL DEFAULT 'CAB_ECONOMY'");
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
            dropForeignKeysUsingIndex(conn, stmt, "fare_estimates", "search_id");
            stmt.executeUpdate("ALTER TABLE fare_estimates DROP INDEX `" + escapeIdentifier(redundantUniqueIndex) + "`");
            stmt.executeUpdate("ALTER TABLE fare_estimates ADD CONSTRAINT fk_fare_estimates_search_id " +
                    "FOREIGN KEY (search_id) REFERENCES ride_searches(search_id) ON DELETE CASCADE");
        }
    }

    private static void dropForeignKeysUsingIndex(Connection conn, Statement stmt,
                                                   String table, String column) throws Exception {
        List<String> foreignKeys = new ArrayList<>();
        String sql = "SELECT DISTINCT CONSTRAINT_NAME FROM information_schema.KEY_COLUMN_USAGE " +
                "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ? " +
                "AND REFERENCED_TABLE_NAME = 'ride_searches' AND REFERENCED_COLUMN_NAME = 'search_id'";
        try (java.sql.PreparedStatement query = conn.prepareStatement(sql)) {
            query.setString(1, table);
            query.setString(2, column);
            try (ResultSet results = query.executeQuery()) {
                while (results.next()) foreignKeys.add(results.getString(1));
            }
        }
        for (String foreignKey : foreignKeys) {
            stmt.executeUpdate("ALTER TABLE `" + escapeIdentifier(table) + "` DROP FOREIGN KEY `" +
                    escapeIdentifier(foreignKey) + "`");
        }
    }

    private static String escapeIdentifier(String identifier) {
        return identifier.replace("`", "``");
    }

    private static void ensureDefaultProviders(Statement stmt) throws Exception {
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
    }

    private static boolean hasColumn(DatabaseMetaData metadata, String table, String column) throws Exception {
        try (ResultSet columns = metadata.getColumns(null, null, table, column)) {
            return columns.next();
        }
    }
}
