package com.flames.web;

import com.flames.model.User;
import com.flames.service.FlamesService;
import com.flames.storage.SimpleJson;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.awt.Desktop;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class WebServer {
    public static final int DEFAULT_PORT = 8080;
    private static final String APP_URL = "http://localhost:" + DEFAULT_PORT;

    private final FlamesService flamesService;
    private final HttpServer server;

    public WebServer(FlamesService flamesService, int port) throws IOException {
        this.flamesService = flamesService;
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        registerRoutes();
        server.setExecutor(null);
    }

    public void start() {
        server.start();
        System.out.println();
        System.out.println("  FLAMES Chat Application is running");
        System.out.println("  Open in your browser:");
        System.out.println("  >>> " + APP_URL + " <<<");
        System.out.println();
        System.out.println("  Press Ctrl+C to stop.");
        System.out.println();
    }

    public void stop() {
        server.stop(0);
    }

    public static void openBrowser() {
        if (!Desktop.isDesktopSupported()) {
            return;
        }
        try {
            Desktop.getDesktop().browse(URI.create(APP_URL));
        } catch (IOException ignored) {
        }
    }

    private void registerRoutes() {
        server.createContext("/", new StaticHandler("index.html"));
        server.createContext("/style.css", new StaticHandler("style.css"));
        server.createContext("/app.js", new StaticHandler("app.js"));

        server.createContext("/api/register", exchange -> {
            if (!"POST".equals(exchange.getRequestMethod())) {
                sendJson(exchange, 405, error("Method not allowed"));
                return;
            }
            Map<String, String> form = readForm(exchange);
            sendJson(exchange, 200, flamesService.register(
                    form.getOrDefault("username", ""),
                    form.getOrDefault("password", "")
            ));
        });

        server.createContext("/api/login", exchange -> {
            if (!"POST".equals(exchange.getRequestMethod())) {
                sendJson(exchange, 405, error("Method not allowed"));
                return;
            }
            Map<String, String> form = readForm(exchange);
            sendJson(exchange, 200, flamesService.login(
                    form.getOrDefault("username", ""),
                    form.getOrDefault("password", "")
            ));
        });

        server.createContext("/api/me", exchange -> {
            Optional<User> user = authUser(exchange);
            if (user.isEmpty()) {
                sendJson(exchange, 401, error("Unauthorized"));
                return;
            }
            sendJson(exchange, 200, "{\"success\":true,\"user\":" + SimpleJson.userPublic(user.get()) + "}");
        });

        server.createContext("/api/profile", exchange -> {
            Optional<User> user = authUser(exchange);
            if (user.isEmpty()) {
                sendJson(exchange, 401, error("Unauthorized"));
                return;
            }
            if (!"PUT".equals(exchange.getRequestMethod()) && !"POST".equals(exchange.getRequestMethod())) {
                sendJson(exchange, 405, error("Method not allowed"));
                return;
            }
            Map<String, String> form = readForm(exchange);
            sendJson(exchange, 200, flamesService.updateProfile(
                    user.get(),
                    form.get("username"),
                    form.get("password"),
                    form.get("theme"),
                    form.get("profilePicture")
            ));
        });

        server.createContext("/api/user", exchange -> {
            Optional<User> current = authUser(exchange);
            if (current.isEmpty()) {
                sendJson(exchange, 401, error("Unauthorized"));
                return;
            }
            String userId = queryParam(exchange, "id");
            Optional<User> target = flamesService.findUserById(userId);
            if (target.isEmpty()) {
                sendJson(exchange, 404, error("User not found."));
                return;
            }
            sendJson(exchange, 200, "{\"success\":true,\"user\":" + SimpleJson.userPublic(target.get()) + "}");
        });

        server.createContext("/api/conversations", exchange -> {
            Optional<User> user = authUser(exchange);
            if (user.isEmpty()) {
                sendJson(exchange, 401, error("Unauthorized"));
                return;
            }
            sendJson(exchange, 200, flamesService.conversations(user.get()));
        });

        server.createContext("/api/messages", exchange -> {
            Optional<User> user = authUser(exchange);
            if (user.isEmpty()) {
                sendJson(exchange, 401, error("Unauthorized"));
                return;
            }

            if ("GET".equals(exchange.getRequestMethod())) {
                String otherUserId = queryParam(exchange, "userId");
                sendJson(exchange, 200, flamesService.messagesBetween(user.get(), otherUserId));
                return;
            }

            if ("POST".equals(exchange.getRequestMethod())) {
                Map<String, String> form = readForm(exchange);
                sendJson(exchange, 200, flamesService.sendMessage(
                        user.get(),
                        form.getOrDefault("receiverId", ""),
                        form.getOrDefault("content", ""),
                        form.getOrDefault("type", "text"),
                        form.getOrDefault("theme", "")
                ));
                return;
            }

            sendJson(exchange, 405, error("Method not allowed"));
        });

        server.createContext("/api/media", exchange -> {
            Optional<User> user = authUser(exchange);
            if (user.isEmpty()) {
                sendJson(exchange, 401, error("Unauthorized"));
                return;
            }
            sendJson(exchange, 200, flamesService.mediaCatalog());
        });

        // Returns all users (bots + humans) except the caller — used for suggestions
        server.createContext("/api/users", exchange -> {
            Optional<User> user = authUser(exchange);
            if (user.isEmpty()) {
                sendJson(exchange, 401, error("Unauthorized"));
                return;
            }
            sendJson(exchange, 200, flamesService.allUsers(user.get()));
        });
    }

    private Optional<User> authUser(HttpExchange exchange) {
        String auth = exchange.getRequestHeaders().getFirst("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            return flamesService.userFromToken(auth.substring(7));
        }
        return Optional.empty();
    }

    private static String queryParam(HttpExchange exchange, String key) {
        String query = exchange.getRequestURI().getRawQuery();
        if (query == null) {
            return "";
        }
        for (String pair : query.split("&")) {
            String[] parts = pair.split("=", 2);
            if (parts.length == 2 && parts[0].equals(key)) {
                return URLDecoder.decode(parts[1], StandardCharsets.UTF_8);
            }
        }
        return "";
    }

    private static Map<String, String> readForm(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> values = new HashMap<>();
        if (body.isBlank()) {
            return values;
        }
        for (String pair : body.split("&")) {
            String[] parts = pair.split("=", 2);
            if (parts.length == 2) {
                values.put(
                        URLDecoder.decode(parts[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(parts[1], StandardCharsets.UTF_8)
                );
            }
        }
        return values;
    }

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        Headers headers = exchange.getResponseHeaders();
        headers.set("Content-Type", "application/json; charset=UTF-8");
        headers.set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    private static String error(String message) {
        return "{\"success\":false,\"message\":" + SimpleJson.quote(message) + "}";
    }

    private static class StaticHandler implements HttpHandler {
        private final String resourceName;

        StaticHandler(String resourceName) {
            this.resourceName = resourceName;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }

            String contentType = switch (resourceName) {
                case "style.css" -> "text/css; charset=UTF-8";
                case "app.js" -> "application/javascript; charset=UTF-8";
                default -> "text/html; charset=UTF-8";
            };

            byte[] bytes = loadResource(resourceName);
            Headers headers = exchange.getResponseHeaders();
            headers.set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream output = exchange.getResponseBody()) {
                output.write(bytes);
            }
        }

        private static byte[] loadResource(String name) throws IOException {
            try (InputStream stream = WebServer.class.getResourceAsStream("/web/" + name)) {
                if (stream != null) {
                    return stream.readAllBytes();
                }
            }
            Path fallback = Path.of("src/main/resources/web", name);
            if (Files.exists(fallback)) {
                return Files.readAllBytes(fallback);
            }
            throw new IOException("Missing resource: " + name);
        }
    }
}
