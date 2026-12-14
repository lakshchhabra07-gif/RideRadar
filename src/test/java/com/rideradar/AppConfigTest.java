package com.rideradar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.rideradar.config.AppConfig;

/**
 * Unit tests verifying AppConfig settings.
 */
public class AppConfigTest {

    @Test
    public void testDefaultPortIs8081() {
        assertEquals(8081, AppConfig.DEFAULT_PORT);
        int port = AppConfig.getPort();
        assertTrue("Port must be a valid port number", port > 0 && port <= 65535);
    }
}
