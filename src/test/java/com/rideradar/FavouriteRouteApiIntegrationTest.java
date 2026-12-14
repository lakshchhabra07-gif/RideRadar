package com.rideradar;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.rideradar.config.DBConnection;
import com.rideradar.config.DatabaseInitializer;
import com.rideradar.server.RideRadarHttpServer;
import org.junit.Assume;
import org.junit.Test;

import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** End-to-end HTTP verification for authenticated Favourite Routes operations. */
public class FavouriteRouteApiIntegrationTest {
    private String firstEmail;
    private String secondEmail;
    private int firstUserId;
    private int secondUserId;
    private final String testPassword = UUID.randomUUID().toString() + "!Aa1";

    @Test
    public void favouriteRoutesAreAvailableThroughAuthenticatedApi() throws Exception {
        Assume.assumeTrue("Skipping MySQL API integration test: database credentials are unavailable.",
                DBConnection.hasConfiguredCredentials());
        assertTrue("Configured MySQL credentials must connect successfully.", DBConnection.testConnection());
        DatabaseInitializer.initializeOrThrow();

        RideRadarHttpServer server = null;
        try {
            int port = findFreePort();
            server = new RideRadarHttpServer(port);
            server.start();
            HttpClient client = HttpClient.newHttpClient();
            String baseUrl = "http://localhost:" + port;

            JsonObject first = register(client, baseUrl, "First API Test User");
            JsonObject second = register(client, baseUrl, "Second API Test User");
            String firstToken = first.get("token").getAsString();
            String secondToken = second.get("token").getAsString();
            firstUserId = first.getAsJsonObject("user").get("userId").getAsInt();
            secondUserId = second.getAsJsonObject("user").get("userId").getAsInt();

            HttpResponse<String> add = request(client, baseUrl + "/api/favourites", "POST", firstToken,
                    "{\"source\":\"API Source\",\"destination\":\"API Destination\"}");
            assertEquals(201, add.statusCode());
            int favouriteId = JsonParser.parseString(add.body()).getAsJsonObject().get("favouriteId").getAsInt();

            HttpResponse<String> list = request(client, baseUrl + "/api/favourites", "GET", firstToken, null);
            assertEquals(200, list.statusCode());
            assertTrue(list.body().contains("API Source"));

            HttpResponse<String> get = request(client, baseUrl + "/api/favourites/" + favouriteId, "GET", firstToken, null);
            assertEquals(200, get.statusCode());
            assertEquals("API Destination", JsonParser.parseString(get.body()).getAsJsonObject().get("destination").getAsString());

            String checkUrl = baseUrl + "/api/favourites/check?source=API%20Source&destination=API%20Destination";
            HttpResponse<String> check = request(client, checkUrl, "GET", firstToken, null);
            assertEquals(200, check.statusCode());
            assertTrue(JsonParser.parseString(check.body()).getAsJsonObject().get("isFavourite").getAsBoolean());

            assertEquals(404, request(client, baseUrl + "/api/favourites/" + favouriteId, "GET", secondToken, null).statusCode());
            assertEquals(404, request(client, baseUrl + "/api/favourites/" + favouriteId, "DELETE", secondToken, null).statusCode());

            assertEquals(200, request(client, baseUrl + "/api/favourites/" + favouriteId, "DELETE", firstToken, null).statusCode());
            HttpResponse<String> afterDelete = request(client, checkUrl, "GET", firstToken, null);
            assertFalse(JsonParser.parseString(afterDelete.body()).getAsJsonObject().get("isFavourite").getAsBoolean());
        } finally {
            if (server != null) server.stop();
            deleteTestUsers();
        }
    }

    private JsonObject register(HttpClient client, String baseUrl, String name) throws Exception {
        String email = "rideradar.api." + UUID.randomUUID() + "@example.test";
        if (firstEmail == null) firstEmail = email;
        else secondEmail = email;
        HttpResponse<String> response = request(client, baseUrl + "/api/auth/register", "POST", null,
                "{\"fullName\":\"" + name + "\",\"email\":\"" + email + "\",\"password\":\"" + testPassword + "\",\"phone\":\"\"}");
        assertEquals(201, response.statusCode());
        return JsonParser.parseString(response.body()).getAsJsonObject();
    }

    private HttpResponse<String> request(HttpClient client, String url, String method, String token, String body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/json");
        if (token != null) builder.header("Authorization", "Bearer " + token);
        HttpRequest.BodyPublisher publisher = body == null
                ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body);
        return client.send(builder.method(method, publisher).build(), HttpResponse.BodyHandlers.ofString());
    }

    private int findFreePort() throws Exception {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    private void deleteTestUsers() throws Exception {
        try (Connection connection = DBConnection.getConnection()) {
            if (connection == null) return;
            deleteUser(connection, firstUserId, firstEmail);
            deleteUser(connection, secondUserId, secondEmail);
        }
    }

    private void deleteUser(Connection connection, int userId, String email) throws Exception {
        if (userId > 0) {
            try (PreparedStatement statement = connection.prepareStatement("DELETE FROM favourite_routes WHERE user_id = ?")) {
                statement.setInt(1, userId);
                statement.executeUpdate();
            }
        }
        if (email != null) {
            try (PreparedStatement statement = connection.prepareStatement("DELETE FROM users WHERE email = ?")) {
                statement.setString(1, email);
                statement.executeUpdate();
            }
        }
    }
}
