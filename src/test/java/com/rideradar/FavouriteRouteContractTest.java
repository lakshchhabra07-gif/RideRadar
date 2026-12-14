package com.rideradar;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertTrue;

public class FavouriteRouteContractTest {
    @Test
    public void schemaDefinesOwnershipAndDuplicateProtection() throws Exception {
        String schema = Files.readString(Path.of("src/main/resources/schema.sql"), StandardCharsets.UTF_8);
        assertTrue(schema.contains("CREATE TABLE IF NOT EXISTS favourite_routes"));
        assertTrue(schema.contains("UNIQUE (user_id, source, destination)"));
        assertTrue(schema.contains("REFERENCES users(user_id) ON DELETE CASCADE"));
    }
}
