package com.rideradar.service.routing;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.rideradar.service.RouteDistanceCalculator;

/**
 * OsmRoutingService - Integrates OpenStreetMap Nominatim for geocoding
 * and OSRM (Open Source Routing Machine) for actual road network distance and duration.
 * 
 * Features:
 * 1. Geocoding via OSM Nominatim API with custom User-Agent.
 * 2. Real road distance and travel duration via OSRM Driving profile.
 * 3. In-memory coordinate cache to respect Nominatim usage policy and optimize latency.
 * 4. Graceful fallback to verified Indian corridor database if routing service is unreachable.
 * 5. Transparent reporting: Distinguishes Live OSRM Road Distance from User Input and Fallback.
 */
public class OsmRoutingService {

    private static final String NOMINATIM_URL = "https://nominatim.openstreetmap.org/search";
    private static final String OSRM_URL = "https://router.project-osrm.org/route/v1/driving/";
    private static final String USER_AGENT = "RideRadar-Cab-Fare-Comparator/1.0 (academic-project; contact@rideradar.in)";

    // In-memory cache: normalized query -> [latitude, longitude]
    private static final Map<String, double[]> GEO_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, String> DISPLAY_NAME_CACHE = new ConcurrentHashMap<>();

    private final HttpClient httpClient;

    public OsmRoutingService() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(4))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    // Constructor with injected HttpClient for unit testing
    public OsmRoutingService(HttpClient httpClient) {
        this.httpClient = httpClient;
    }

    /**
     * Calculates actual road distance and travel duration between pickup and drop.
     * 
     * @param pickup Starting address or landmark
     * @param drop Destination address or landmark
     * @return RouteResult with road distance in km, duration in min, and source description
     */
    public RouteResult calculateRoute(String pickup, String drop) {
        if (pickup == null || drop == null || pickup.trim().isEmpty() || drop.trim().isEmpty()) {
            return new RouteResult(10.0, 25, "Default Estimate", false, pickup, drop);
        }

        double[] pickupCoords = null;
        double[] dropCoords = null;

        try {
            // Step 1: Geocode pickup location
            pickupCoords = geocodeLocation(pickup.trim());
            // Step 2: Geocode drop location
            dropCoords = geocodeLocation(drop.trim());

            if (pickupCoords != null && dropCoords != null) {
                // Step 3: Call OSRM routing service with (lon, lat) order
                RouteResult liveRoute = fetchOsrmRoute(pickupCoords, dropCoords, pickup, drop);
                if (liveRoute != null) {
                    return liveRoute;
                }
            }
        } catch (Exception e) {
            System.err.println("[OsmRoutingService] Notice: OSM service unavailable: " + e.getMessage() + ". Using corridor engine.");
        }

        // Step 4: Fallback to verified corridor database if network / API unavailable
        double fallbackDist = RouteDistanceCalculator.calculateDistance(pickup, drop);
        int fallbackDuration = Math.max(8, (int) Math.round(5.0 + fallbackDist * 2.3));
        String pickName = DISPLAY_NAME_CACHE.getOrDefault(pickup.toLowerCase().trim(), pickup);
        String dropName = DISPLAY_NAME_CACHE.getOrDefault(drop.toLowerCase().trim(), drop);
        return new RouteResult(fallbackDist, fallbackDuration, "Corridor Database (OSM Offline)", false, 
                               pickName, dropName, pickupCoords, dropCoords, null);
    }

    /**
     * Geocodes a text location query into [latitude, longitude].
     * Retries up to 2 times with exponential backoff on transient failures.
     */
    public double[] geocodeLocation(String query) {
        String cacheKey = query.toLowerCase().replaceAll("[^a-z0-9]", " ").replaceAll("\\s+", " ").trim();
        if (GEO_CACHE.containsKey(cacheKey)) {
            return GEO_CACHE.get(cacheKey);
        }

        // Append India context if not already present to improve accuracy for Indian landmarks
        String searchQuery = query;
        String lowerQuery = query.toLowerCase();
        if (!lowerQuery.contains("india") && !lowerQuery.contains("punjab")
            && !lowerQuery.contains("delhi") && !lowerQuery.contains("chandigarh")
            && !lowerQuery.contains("mumbai") && !lowerQuery.contains("bangalore")
            && !lowerQuery.contains("hyderabad") && !lowerQuery.contains("chennai")
            && !lowerQuery.contains("kolkata") && !lowerQuery.contains("pune")
            && !lowerQuery.contains("ahmedabad") && !lowerQuery.contains("jaipur")) {
            searchQuery = query + ", India";
        }

        String url = NOMINATIM_URL + "?q=" + URLEncoder.encode(searchQuery, StandardCharsets.UTF_8)
                + "&format=json&limit=1&countrycodes=in";

        int maxRetries = 2;
        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .header("User-Agent", USER_AGENT)
                        .header("Accept", "application/json")
                        .timeout(Duration.ofSeconds(4))
                        .GET()
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() == 200) {
                    JsonArray array = JsonParser.parseString(response.body()).getAsJsonArray();
                    if (array.size() > 0) {
                        JsonObject first = array.get(0).getAsJsonObject();
                        double lat = first.get("lat").getAsDouble();
                        double lon = first.get("lon").getAsDouble();
                        String displayName = first.has("display_name") ? first.get("display_name").getAsString() : query;

                        double[] coords = new double[]{lat, lon};
                        GEO_CACHE.put(cacheKey, coords);
                        DISPLAY_NAME_CACHE.put(cacheKey, displayName);
                        return coords;
                    }
                } else if (response.statusCode() == 429) {
                    // Rate limited - wait before retry
                    if (attempt < maxRetries) {
                        Thread.sleep(1000L * (attempt + 1));
                        continue;
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                if (attempt == maxRetries) {
                    System.err.println("[OsmRoutingService] Geocoding failed for '" + query + "' after " + (maxRetries + 1) + " attempts: " + e.getMessage());
                }
            }
        }

        return null;
    }

    /**
     * Calls OSRM Driving Route API using coordinates: lon1,lat1;lon2,lat2
     * Retries up to 2 times with exponential backoff on transient failures.
     */
    private RouteResult fetchOsrmRoute(double[] pickupCoords, double[] dropCoords, String pickup, String drop) {
        double lat1 = pickupCoords[0];
        double lon1 = pickupCoords[1];
        double lat2 = dropCoords[0];
        double lon2 = dropCoords[1];

        // OSRM format: /route/v1/driving/{lon1},{lat1};{lon2},{lat2}?overview=full&geometries=geojson
        String osrmEndpoint = OSRM_URL + lon1 + "," + lat1 + ";" + lon2 + "," + lat2 + "?overview=full&geometries=geojson";

        int maxRetries = 2;
        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(osrmEndpoint))
                        .header("User-Agent", USER_AGENT)
                        .header("Accept", "application/json")
                        .timeout(Duration.ofSeconds(4))
                        .GET()
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() == 200) {
                    JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
                    if ("Ok".equalsIgnoreCase(json.get("code").getAsString())) {
                        JsonArray routes = json.getAsJsonArray("routes");
                        if (routes.size() > 0) {
                            JsonObject primaryRoute = routes.get(0).getAsJsonObject();
                            double distanceMeters = primaryRoute.get("distance").getAsDouble();
                            double durationSeconds = primaryRoute.get("duration").getAsDouble();

                            double distanceKm = Math.round((distanceMeters / 1000.0) * 100.0) / 100.0;
                            int durationMin = (int) Math.round(durationSeconds / 60.0);

                            String pickName = DISPLAY_NAME_CACHE.getOrDefault(pickup.toLowerCase().trim(), pickup);
                            String dropName = DISPLAY_NAME_CACHE.getOrDefault(drop.toLowerCase().trim(), drop);

                            String geometryJson = null;
                            if (primaryRoute.has("geometry")) {
                                geometryJson = primaryRoute.get("geometry").toString();
                            }

                            System.out.println("[OsmRoutingService] OSRM Route: " + distanceKm + " km, " + durationMin + " mins");
                            return new RouteResult(distanceKm, durationMin, "OpenStreetMap / OSRM Live Road Routing", true,
                                                   pickName, dropName, pickupCoords, dropCoords, geometryJson);
                        }
                    }
                } else if (response.statusCode() == 429 || response.statusCode() >= 500) {
                    // Rate limited or server error - wait before retry
                    if (attempt < maxRetries) {
                        Thread.sleep(1000L * (attempt + 1));
                        continue;
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                if (attempt == maxRetries) {
                    System.err.println("[OsmRoutingService] OSRM route fetch failed after " + (maxRetries + 1) + " attempts: " + e.getMessage());
                }
            }
        }
        return null;
    }
}
