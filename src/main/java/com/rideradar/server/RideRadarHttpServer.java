package com.rideradar.server;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.rideradar.config.AppConfig;
import com.rideradar.config.DBConnection;
import com.rideradar.config.DatabaseInitializer;
import com.rideradar.dao.ProviderDAO;
import com.rideradar.exception.DatabaseException;
import com.rideradar.exception.ValidationException;
import com.rideradar.model.RideProvider;
import com.rideradar.model.RideSearch;
import com.rideradar.model.User;
import com.rideradar.service.FareService;
import com.rideradar.service.FavouriteRouteService;
import com.rideradar.service.UserService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

/**
 * RideRadarHttpServer - Pure Java embedded HTTP web server and REST API.
 * 
 * Uses Java 17 built-in com.sun.net.httpserver.HttpServer (Zero external web frameworks).
 * Integrates:
 * - REST API endpoints (/api/health, /api/compare, /api/providers, /api/history, /api/auth/*)
 * - Static file serving (HTML, CSS, JS) from project resources
 * - Multithreaded ExecutorService with graceful shutdown
 * - Multiple server instance prevention
 */
public class RideRadarHttpServer {

    private static volatile RideRadarHttpServer activeInstance;

    private final int port;
    private HttpServer server;
    private ExecutorService executor;
    private final FareService fareService;
    private final UserService userService;
    private final FavouriteRouteService favouriteRouteService;
    private final ProviderDAO providerDAO;
    private volatile boolean isRunning = false;

    public RideRadarHttpServer(int port) {
        this.port = port;
        this.fareService = new FareService();
        this.userService = new UserService();
        this.favouriteRouteService = new FavouriteRouteService();
        this.providerDAO = new ProviderDAO();
    }

    /**
     * Starts the embedded HttpServer.
     */
    public synchronized void start() throws IOException {
        if (isRunning) {
            System.out.println("[RideRadarHttpServer] Server is already running on port " + port);
            return;
        }

        if (activeInstance != null && activeInstance != this && activeInstance.isRunning()) {
            System.err.println("[RideRadarHttpServer] Another instance is already active on port " + activeInstance.getPort() + ". Stopping it first.");
            activeInstance.stop();
        }

        // Initialize database tables if not already present
        DatabaseInitializer.initialize();

        // Create standard Java HttpServer bound to the configured port
        server = HttpServer.create(new InetSocketAddress(port), 0);

        // Assign fixed thread pool to handle concurrent requests
        executor = Executors.newFixedThreadPool(10);
        server.setExecutor(executor);

        // REST API Endpoints
        server.createContext("/api/health", new HealthHandler());
        server.createContext("/api/providers", new ProvidersHandler());
        server.createContext("/api/compare", new CompareHandler());
        server.createContext("/api/history", new HistoryHandler());
        server.createContext("/api/favourites", new FavouriteRoutesHandler());
        server.createContext("/api/auth/register", new RegisterHandler());
        server.createContext("/api/auth/login", new LoginHandler());
        server.createContext("/api/auth/logout", new LogoutHandler());
        server.createContext("/api/auth/me", new MeHandler());

        // Static Web Files Handler (Root context)
        server.createContext("/", new StaticFileHandler());

        server.start();
        isRunning = true;
        activeInstance = this;

        System.out.println("=================================================");
        System.out.println("   RideRadar Web Application Started Successfully!");
        System.out.println("   Frontend URL:   http://localhost:" + port);
        System.out.println("   Health API URL: http://localhost:" + port + "/api/health");
        System.out.println("=================================================");
    }

    /**
     * Gracefully stops the server and releases all associated resources.
     */
    public synchronized void stop() {
        if (!isRunning && server == null) {
            return;
        }

        System.out.println("[RideRadarHttpServer] Stopping HTTP server on port " + port + "...");
        if (server != null) {
            server.stop(0);
            server = null;
        }

        if (executor != null && !executor.isShutdown()) {
            System.out.println("[RideRadarHttpServer] Shutting down thread pool executor...");
            executor.shutdown();
        }

        // Fix MySQL abandoned-connection-cleanup thread warning
        try {
            com.mysql.cj.jdbc.AbandonedConnectionCleanupThread.checkedShutdown();
            System.out.println("[RideRadarHttpServer] MySQL cleanup thread stopped.");
        } catch (Throwable ignored) {}

        isRunning = false;
        if (activeInstance == this) {
            activeInstance = null;
        }
        System.out.println("[RideRadarHttpServer] Server stopped successfully.");
    }

    public boolean isRunning() {
        return isRunning;
    }

    public int getPort() {
        return port;
    }

    // ----------------- Handlers -----------------

    /**
     * Health check endpoint: GET /api/health
     */
    private class HealthHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (HttpHelper.handleOptions(exchange)) return;

            Map<String, Object> resp = new HashMap<>();
            resp.put("status", "UP");
            resp.put("application", "RideRadar");
            resp.put("port", port);
            resp.put("databaseConnected", DBConnection.testConnection());
            resp.put("timestamp", System.currentTimeMillis());
            HttpHelper.sendJsonResponse(exchange, 200, resp);
        }
    }

    /**
     * Returns list of supported ride providers: GET /api/providers
     */
    private class ProvidersHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (HttpHelper.handleOptions(exchange)) return;

            List<RideProvider> providers = providerDAO.getActiveProviders();
            HttpHelper.sendJsonResponse(exchange, 200, providers);
        }
    }

    /**
     * Extracts authenticated User from Authorization header or Cookie.
     */
    private static User resolveAuthenticatedUser(HttpExchange exchange) {
        String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
        String token = null;
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7).trim();
        } else if (authHeader != null) {
            token = authHeader.trim();
        }

        if (token == null) {
            String cookie = exchange.getRequestHeaders().getFirst("Cookie");
            if (cookie != null && cookie.contains("rr_token=")) {
                for (String part : cookie.split(";")) {
                    String p = part.trim();
                    if (p.startsWith("rr_token=")) {
                        token = p.substring("rr_token=".length()).trim();
                        break;
                    }
                }
            }
        }

        return com.rideradar.service.SessionManager.getUserForToken(token);
    }

    /**
     * Fare comparison endpoint: POST /api/compare
     * STRICT AUTHENTICATION REQUIRED: Unauthenticated requests receive HTTP 401.
     */
    private class CompareHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (HttpHelper.handleOptions(exchange)) return;

            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                HttpHelper.sendError(exchange, 405, "Method Not Allowed. Use POST.");
                return;
            }

            // Server-side authentication check
            User authUser = resolveAuthenticatedUser(exchange);
            if (authUser == null) {
                HttpHelper.sendError(exchange, 401, "Authentication required. Please sign in to compare ride fares.");
                return;
            }

            try {
                String body = HttpHelper.readRequestBody(exchange);
                JsonObject json = JsonParser.parseString(body).getAsJsonObject();

                String pickup = json.has("pickup") ? json.get("pickup").getAsString() : "";
                String drop = json.has("drop") ? json.get("drop").getAsString() : "";
                double distanceKm = json.has("distanceKm") ? json.get("distanceKm").getAsDouble() : 0.0;
                String category = json.has("category") ? json.get("category").getAsString() : "ALL";
                double customSurge = json.has("surge") ? json.get("surge").getAsDouble() : 0.0;

                RideSearch result = fareService.compareFares(authUser.getUserId(), pickup, drop, distanceKm, category, customSurge);
                HttpHelper.sendJsonResponse(exchange, 200, result);

            } catch (Exception e) {
                HttpHelper.sendError(exchange, 400, e.getMessage());
            }
        }
    }

    /**
     * Search history endpoint: GET /api/history
     * STRICT AUTHENTICATION REQUIRED.
     */
    private class HistoryHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (HttpHelper.handleOptions(exchange)) return;

            User authUser = resolveAuthenticatedUser(exchange);
            if (authUser == null) {
                HttpHelper.sendError(exchange, 401, "Authentication required to access ride history.");
                return;
            }

            List<RideSearch> history = fareService.getRecentSearches(authUser.getUserId(), 15);
            HttpHelper.sendJsonResponse(exchange, 200, history);
        }
    }

    /** Authenticated favourite-route CRUD and reuse endpoint: /api/favourites. */
    private class FavouriteRoutesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (HttpHelper.handleOptions(exchange)) return;
            User authUser = resolveAuthenticatedUser(exchange);
            if (authUser == null) {
                HttpHelper.sendError(exchange, 401, "Authentication required to access favourite routes.");
                return;
            }

            String path = exchange.getRequestURI().getPath();
            String suffix = path.substring("/api/favourites".length());
            try {
                if (suffix.isEmpty() || "/".equals(suffix)) {
                    handleCollection(exchange, authUser.getUserId());
                    return;
                }
                if ("/check".equals(suffix) && "GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                    Map<String, String> query = parseQuery(exchange.getRequestURI().getRawQuery());
                    boolean isFavourite = favouriteRouteService.isFavouriteRoute(
                            authUser.getUserId(), query.get("source"), query.get("destination"));
                    HttpHelper.sendJsonResponse(exchange, 200, Map.of("isFavourite", isFavourite));
                    return;
                }
                int favouriteId = Integer.parseInt(suffix.substring(1));
                if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                    com.rideradar.model.FavouriteRoute route = favouriteRouteService.getFavouriteRoute(authUser.getUserId(), favouriteId);
                    if (route == null) HttpHelper.sendError(exchange, 404, "Favourite route not found.");
                    else HttpHelper.sendJsonResponse(exchange, 200, route);
                } else if ("DELETE".equalsIgnoreCase(exchange.getRequestMethod())) {
                    if (!favouriteRouteService.removeFavouriteRoute(authUser.getUserId(), favouriteId)) {
                        HttpHelper.sendError(exchange, 404, "Favourite route not found.");
                    } else {
                        HttpHelper.sendJsonResponse(exchange, 200, Map.of("success", true));
                    }
                } else {
                    HttpHelper.sendError(exchange, 405, "Method Not Allowed");
                }
            } catch (NumberFormatException e) {
                HttpHelper.sendError(exchange, 400, "Favourite route ID must be a number.");
            } catch (ValidationException e) {
                HttpHelper.sendError(exchange, 400, e.getMessage());
            } catch (DatabaseException e) {
                HttpHelper.sendError(exchange, 500, e.getMessage());
            } catch (Exception e) {
                HttpHelper.sendError(exchange, 500, "Unable to process favourite route request.");
            }
        }

        private void handleCollection(HttpExchange exchange, int userId) throws IOException, ValidationException {
            if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                HttpHelper.sendJsonResponse(exchange, 200, favouriteRouteService.getFavouriteRoutes(userId));
            } else if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                String body = HttpHelper.readRequestBody(exchange);
                JsonObject json = JsonParser.parseString(body).getAsJsonObject();
                String source = json.has("source") ? json.get("source").getAsString() : "";
                String destination = json.has("destination") ? json.get("destination").getAsString() : "";
                HttpHelper.sendJsonResponse(exchange, 201, favouriteRouteService.addFavouriteRoute(userId, source, destination));
            } else {
                HttpHelper.sendError(exchange, 405, "Method Not Allowed");
            }
        }

        private Map<String, String> parseQuery(String rawQuery) {
            Map<String, String> values = new HashMap<>();
            if (rawQuery == null || rawQuery.isBlank()) return values;
            for (String pair : rawQuery.split("&")) {
                String[] parts = pair.split("=", 2);
                if (parts.length == 2) {
                    values.put(java.net.URLDecoder.decode(parts[0], StandardCharsets.UTF_8),
                            java.net.URLDecoder.decode(parts[1], StandardCharsets.UTF_8));
                }
            }
            return values;
        }
    }

    /**
     * User registration handler: POST /api/auth/register
     */
    private class RegisterHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (HttpHelper.handleOptions(exchange)) return;

            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                HttpHelper.sendError(exchange, 405, "Method Not Allowed");
                return;
            }

            try {
                String body = HttpHelper.readRequestBody(exchange);
                JsonObject json = JsonParser.parseString(body).getAsJsonObject();

                String fullName = json.has("fullName") ? json.get("fullName").getAsString() : "";
                String email = json.has("email") ? json.get("email").getAsString() : "";
                String password = json.has("password") ? json.get("password").getAsString() : "";
                String phone = json.has("phone") ? json.get("phone").getAsString() : "";

                User user = userService.register(fullName, email, password, phone);
                String token = com.rideradar.service.SessionManager.createSession(user);

                Map<String, Object> resp = new HashMap<>();
                resp.put("success", true);
                resp.put("token", token);
                resp.put("user", user);
                HttpHelper.sendJsonResponse(exchange, 201, resp);

            } catch (Exception e) {
                HttpHelper.sendError(exchange, 400, e.getMessage());
            }
        }
    }

    /**
     * User login handler: POST /api/auth/login
     */
    private class LoginHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (HttpHelper.handleOptions(exchange)) return;

            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                HttpHelper.sendError(exchange, 405, "Method Not Allowed");
                return;
            }

            try {
                String body = HttpHelper.readRequestBody(exchange);
                JsonObject json = JsonParser.parseString(body).getAsJsonObject();

                String email = json.has("email") ? json.get("email").getAsString() : "";
                String password = json.has("password") ? json.get("password").getAsString() : "";

                User user = userService.login(email, password);
                String token = com.rideradar.service.SessionManager.createSession(user);

                Map<String, Object> resp = new HashMap<>();
                resp.put("success", true);
                resp.put("token", token);
                resp.put("user", user);
                HttpHelper.sendJsonResponse(exchange, 200, resp);

            } catch (Exception e) {
                HttpHelper.sendError(exchange, 401, e.getMessage());
            }
        }
    }

    /**
     * User logout handler: POST /api/auth/logout
     */
    private class LogoutHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (HttpHelper.handleOptions(exchange)) return;

            String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
            String token = null;
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                token = authHeader.substring(7).trim();
            } else if (authHeader != null) {
                token = authHeader.trim();
            }

            if (token != null) {
                com.rideradar.service.SessionManager.invalidate(token);
            }

            Map<String, Object> resp = new HashMap<>();
            resp.put("success", true);
            resp.put("message", "Logged out successfully.");
            HttpHelper.sendJsonResponse(exchange, 200, resp);
        }
    }

    /**
     * User profile validation: GET /api/auth/me
     */
    private class MeHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (HttpHelper.handleOptions(exchange)) return;

            User authUser = resolveAuthenticatedUser(exchange);
            if (authUser == null) {
                HttpHelper.sendError(exchange, 401, "Not authenticated.");
                return;
            }

            Map<String, Object> resp = new HashMap<>();
            resp.put("authenticated", true);
            resp.put("user", authUser);
            HttpHelper.sendJsonResponse(exchange, 200, resp);
        }
    }

    /**
     * Serves static web frontend assets (index.html, style.css, app.js).
     */
    private class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path == null || path.equals("/") || path.isEmpty()) {
                path = "/index.html";
            } else if ("/compare".equals(path) || "/compare/".equals(path)) {
                path = "/compare.html";
            } else if ("/history".equals(path) || "/history/".equals(path)) {
                path = "/history.html";
            } else if ("/login".equals(path) || "/login/".equals(path)) {
                path = "/login.html";
            }

            // Map content type
            String contentType = "text/html; charset=UTF-8";
            if (path.endsWith(".css")) {
                contentType = "text/css; charset=UTF-8";
            } else if (path.endsWith(".js")) {
                contentType = "application/javascript; charset=UTF-8";
            } else if (path.endsWith(".png")) {
                contentType = "image/png";
            } else if (path.endsWith(".jpg") || path.endsWith(".jpeg")) {
                contentType = "image/jpeg";
            } else if (path.endsWith(".svg")) {
                contentType = "image/svg+xml";
            } else if (path.endsWith(".ico")) {
                contentType = "image/x-icon";
            }

            // Path sanitization
            path = path.replace("\\", "/");
            if (path.contains("..")) {
                HttpHelper.sendError(exchange, 403, "Forbidden");
                return;
            }

            byte[] fileBytes = null;

            // 1. Try classpath first (target/classes/web or packaged jar) - works in all environments
            try (InputStream is = getClass().getResourceAsStream("/web" + path)) {
                if (is != null) {
                    fileBytes = is.readAllBytes();
                }
            }

            // 2. Fallback to filesystem src/main/resources/web (allows instant UI edits in dev mode)
            if (fileBytes == null) {
                File localFile = new File("src/main/resources/web" + path);
                if (localFile.exists() && !localFile.isDirectory()) {
                    try (InputStream is = new FileInputStream(localFile)) {
                        fileBytes = is.readAllBytes();
                    }
                }
            }

            // 3. Fallback to index.html if navigating directly to root or HTML sub-routes
            if (fileBytes == null && (path.endsWith(".html") || !path.contains("."))) {
                try (InputStream is = getClass().getResourceAsStream("/web/index.html")) {
                    if (is != null) {
                        fileBytes = is.readAllBytes();
                        contentType = "text/html; charset=UTF-8";
                    }
                }
                // Final fallback to filesystem index.html
                if (fileBytes == null) {
                    File fallbackIndex = new File("src/main/resources/web/index.html");
                    if (fallbackIndex.exists()) {
                        try (InputStream is = new FileInputStream(fallbackIndex)) {
                            fileBytes = is.readAllBytes();
                            contentType = "text/html; charset=UTF-8";
                        }
                    }
                }
            }

            if (fileBytes == null) {
                String notFound = "<html><body><h2>404 - RideRadar Asset Not Found</h2><p>Path: " + path + "</p></body></html>";
                byte[] bytes = notFound.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                exchange.sendResponseHeaders(404, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
                return;
            }

            exchange.getResponseHeaders().set("Content-Type", contentType);
            // Disable caching during development to immediately see updates
            exchange.getResponseHeaders().set("Cache-Control", "no-cache, no-store, must-revalidate");
            exchange.sendResponseHeaders(200, fileBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(fileBytes);
            }
        }
    }
}
