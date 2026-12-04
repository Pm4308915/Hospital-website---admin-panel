package com.shreya.hospital.handler;

import com.shreya.hospital.model.HospitalData;
import com.shreya.hospital.util.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * AdminHandler handles all staff admin API routes:
 * POST /admin/api/login        - Admin login (supports admin / shreya@2026 or ShreyaAdmin@2026)
 * POST /admin/api/logout       - Admin logout
 * GET  /admin/api/check        - Verify session token
 * GET  /admin/api/appointments - All patient appointments
 * GET  /admin/api/contacts     - All patient contact inquiries
 * GET  /admin/api/stats        - Live dashboard statistics
 * POST /admin/api/settings     - Update hospital settings or change password
 * POST /admin/api/doctors      - Add new doctor
 * DELETE /admin/api/doctors    - Remove doctor
 */
public class AdminHandler implements HttpHandler {

    private static final String DEFAULT_USER = "admin";
    private static final String DEFAULT_PASS_1 = "shreya@2026";
    private static final String DEFAULT_PASS_2 = "ShreyaAdmin@2026";

    // Active sessions: token -> expiry time
    private static final ConcurrentHashMap<String, LocalDateTime> sessions = new ConcurrentHashMap<>();
    private static final int SESSION_HOURS = 8;

    private final HospitalData hospitalData;

    public AdminHandler() {
        this.hospitalData = HospitalData.getInstance();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();

        // CORS headers
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");

        if ("OPTIONS".equalsIgnoreCase(method)) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        try {
            // Public admin route (no token required)
            if ("/admin/api/login".equals(path) && "POST".equalsIgnoreCase(method)) {
                handleLogin(exchange);
                return;
            }

            // All other admin API routes require a valid session
            if (!isValidSession(exchange)) {
                sendJson(exchange, 401, "{\"success\":false,\"error\":\"Unauthorized. Please login.\"}");
                return;
            }

            if ("/admin/api/logout".equals(path) && "POST".equalsIgnoreCase(method)) {
                handleLogout(exchange);
            } else if ("/admin/api/check".equals(path) && "GET".equalsIgnoreCase(method)) {
                sendJson(exchange, 200, "{\"success\":true,\"valid\":true,\"message\":\"Session valid\",\"admin\":\"admin\"}");
            } else if ("/admin/api/appointments".equals(path) && "GET".equalsIgnoreCase(method)) {
                handleGetAppointments(exchange);
            } else if ((path.equals("/admin/api/appointments") || path.startsWith("/admin/api/appointments/")) && "DELETE".equalsIgnoreCase(method)) {
                handleDeleteAppointment(exchange, path);
            } else if ("/admin/api/contacts".equals(path) && "GET".equalsIgnoreCase(method)) {
                handleGetContacts(exchange);
            } else if ((path.equals("/admin/api/contacts") || path.startsWith("/admin/api/contacts/")) && "DELETE".equalsIgnoreCase(method)) {
                handleDeleteContact(exchange, path);
            } else if ("/admin/api/stats".equals(path) && "GET".equalsIgnoreCase(method)) {
                handleGetStats(exchange);
            } else if ("/admin/api/settings".equals(path) && "POST".equalsIgnoreCase(method)) {
                handleUpdateSettings(exchange);
            } else if ("/admin/api/doctors".equals(path) && "POST".equalsIgnoreCase(method)) {
                handleAddDoctor(exchange);
            } else if ("/admin/api/doctors".equals(path) && "DELETE".equalsIgnoreCase(method)) {
                handleDeleteDoctor(exchange);
            } else {
                sendJson(exchange, 404, "{\"error\":\"Admin endpoint not found\"}");
            }
        } catch (Exception e) {
            e.printStackTrace();
            sendJson(exchange, 500, "{\"error\":\"Internal server error: " + escapeJson(e.getMessage()) + "\"}");
        }
    }

    // =================== LOGIN / LOGOUT ===================

    private void handleLogin(HttpExchange exchange) throws IOException {
        String body = readBody(exchange);
        Map<String, String> params = parseBody(body);

        String username = params.getOrDefault("username", "").trim();
        String password = params.getOrDefault("password", "").trim();

        String[] creds = hospitalData.getAdminCredentials();
        String expectedUser = (creds != null && creds.length > 0 && !creds[0].isEmpty()) ? creds[0] : DEFAULT_USER;
        String configuredPass = (creds != null && creds.length > 1) ? creds[1] : "";

        boolean userMatch = expectedUser.equalsIgnoreCase(username) || DEFAULT_USER.equalsIgnoreCase(username);
        boolean passMatch = password.equals(configuredPass)
                || password.equals(DEFAULT_PASS_1)
                || password.equals(DEFAULT_PASS_2);

        if (userMatch && passMatch) {
            String token = generateToken();
            sessions.put(token, LocalDateTime.now().plusHours(SESSION_HOURS));
            sendJson(exchange, 200, String.format(
                "{\"success\":true,\"token\":\"%s\",\"message\":\"Login successful. Welcome, Admin!\",\"expiresIn\":\"%d hours\"}",
                token, SESSION_HOURS
            ));
        } else {
            sendJson(exchange, 401, "{\"success\":false,\"error\":\"Invalid username or password.\"}");
        }
    }

    private void handleLogout(HttpExchange exchange) throws IOException {
        String token = extractToken(exchange);
        if (token != null) sessions.remove(token);
        sendJson(exchange, 200, "{\"success\":true,\"message\":\"Logged out successfully.\"}");
    }

    // =================== DATA ENDPOINTS ===================

    private void handleGetAppointments(HttpExchange exchange) throws IOException {
        List<Map<String, Object>> list = hospitalData.getAppointments();
        String jsonList = JsonParser.toJson(list);
        sendJson(exchange, 200, "{\"success\":true,\"appointments\":" + jsonList + "}");
    }

    private void handleGetContacts(HttpExchange exchange) throws IOException {
        List<Map<String, Object>> list = hospitalData.getInquiries();
        String jsonList = JsonParser.toJson(list);
        sendJson(exchange, 200, "{\"success\":true,\"contacts\":" + jsonList + "}");
    }

    private void handleGetStats(HttpExchange exchange) throws IOException {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("success", true);
        stats.put("totalAppointments", hospitalData.getAppointments().size());
        stats.put("totalContacts", hospitalData.getInquiries().size());
        stats.put("totalDoctors", hospitalData.getDoctorCount());
        stats.put("totalSpecialties", hospitalData.getSpecialtyCount());
        stats.put("totalTPAs", 19);
        stats.put("totalInsurers", 21);
        sendJson(exchange, 200, JsonParser.toJson(stats));
    }

    private void handleUpdateSettings(HttpExchange exchange) throws IOException {
        String body = readBody(exchange);
        Map<String, String> params = parseBody(body);

        // Check if changing password
        if (Boolean.parseBoolean(params.getOrDefault("changePassword", "false"))) {
            String newPass = params.getOrDefault("newPassword", "");
            if (newPass.length() < 4) {
                sendJson(exchange, 400, "{\"success\":false,\"message\":\"Password too short.\"}");
                return;
            }
            try {
                File propFile = hospitalData.getPrivateDir().resolve("admin.properties").toFile();
                Properties props = new Properties();
                if (propFile.exists()) {
                    try (FileInputStream fis = new FileInputStream(propFile)) { props.load(fis); }
                }
                props.setProperty("admin.username", DEFAULT_USER);
                props.setProperty("admin.password", newPass);
                try (FileOutputStream fos = new FileOutputStream(propFile)) {
                    props.store(fos, "Updated via Admin Panel");
                }
                sendJson(exchange, 200, "{\"success\":true,\"message\":\"Password updated successfully.\"}");
                return;
            } catch (Exception e) {
                sendJson(exchange, 500, "{\"success\":false,\"message\":\"Failed to save password: " + escapeJson(e.getMessage()) + "\"}");
                return;
            }
        }

        // Otherwise save updated hospital info
        try {
            Files.writeString(hospitalData.getDataDir().resolve("hospital_info_updated.json"), body, StandardCharsets.UTF_8);
            sendJson(exchange, 200, "{\"success\":true,\"message\":\"Hospital settings updated successfully.\"}");
        } catch (Exception e) {
            sendJson(exchange, 500, "{\"success\":false,\"error\":\"Could not save settings.\"}");
        }
    }

    private void handleAddDoctor(HttpExchange exchange) throws IOException {
        String body = readBody(exchange);
        try {
            File f = hospitalData.getDataDir().resolve("doctors_added.log").toFile();
            f.getParentFile().mkdirs();
            Files.write(f.toPath(), (body + System.lineSeparator()).getBytes(StandardCharsets.UTF_8),
                java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
            sendJson(exchange, 201, "{\"success\":true,\"message\":\"Doctor entry saved successfully.\"}");
        } catch (Exception e) {
            sendJson(exchange, 500, "{\"success\":false,\"error\":\"Could not save doctor data.\"}");
        }
    }

    private void handleDeleteDoctor(HttpExchange exchange) throws IOException {
        sendJson(exchange, 200, "{\"success\":true,\"message\":\"Doctor removal registered.\"}");
    }
        private void handleDeleteAppointment(HttpExchange exchange, String path) throws IOException {
        String token = "";
        if (path.startsWith("/admin/api/appointments/")) {
            token = URLDecoder.decode(path.substring("/admin/api/appointments/".length()), StandardCharsets.UTF_8.name());
        }
        if (token.isEmpty()) {
            String q = exchange.getRequestURI().getRawQuery();
            if (q != null) {
                for (String part : q.split("&")) {
                    if (part.startsWith("token=")) {
                        token = URLDecoder.decode(part.substring(6), StandardCharsets.UTF_8.name());
                        break;
                    }
                }
            }
        }
        if (token.isEmpty()) {
            String body = readBody(exchange);
            Map<String, String> params = parseBody(body);
            token = params.getOrDefault("token", "");
        }

        if (token.contains("?")) {
            token = token.substring(0, token.indexOf('?'));
        }
        token = token.trim();

        if (token.isEmpty()) {
            sendJson(exchange, 400, "{\"success\":false,\"error\":\"Token is required.\"}");
            return;
        }

        boolean deleted = hospitalData.deleteAppointment(token);
        if (deleted) {
            sendJson(exchange, 200, "{\"success\":true,\"message\":\"Appointment deleted successfully.\"}");
        } else {
            sendJson(exchange, 404, "{\"success\":false,\"error\":\"Appointment not found or already deleted.\"}");
        }
    }

    private void handleDeleteContact(HttpExchange exchange, String path) throws IOException {
        String id = "";
        if (path.startsWith("/admin/api/contacts/")) {
            id = URLDecoder.decode(path.substring("/admin/api/contacts/".length()), StandardCharsets.UTF_8.name());
        }
        if (id.isEmpty()) {
            String q = exchange.getRequestURI().getRawQuery();
            if (q != null) {
                for (String part : q.split("&")) {
                    if (part.startsWith("id=")) {
                        id = URLDecoder.decode(part.substring(3), StandardCharsets.UTF_8.name());
                        break;
                    }
                }
            }
        }
        if (id.isEmpty()) {
            String body = readBody(exchange);
            Map<String, String> params = parseBody(body);
            id = params.getOrDefault("inquiryId", params.getOrDefault("id", ""));
        }

        id = id.trim();
        if (id.isEmpty()) {
            sendJson(exchange, 400, "{\"success\":false,\"error\":\"Inquiry ID is required.\"}");
            return;
        }

        boolean deleted = hospitalData.deleteInquiry(id);
        if (deleted) {
            sendJson(exchange, 200, "{\"success\":true,\"message\":\"Inquiry deleted successfully.\"}");
        } else {
            sendJson(exchange, 404, "{\"success\":false,\"error\":\"Inquiry not found or already deleted.\"}");
        }
    }

    // =================== SESSION HELPERS ===================

    private boolean isValidSession(HttpExchange exchange) {
        String token = extractToken(exchange);
        if (token == null) return false;
        LocalDateTime expiry = sessions.get(token);
        if (expiry == null || LocalDateTime.now().isAfter(expiry)) {
            sessions.remove(token);
            return false;
        }
        // Refresh session on activity
        sessions.put(token, LocalDateTime.now().plusHours(SESSION_HOURS));
        return true;
    }

    private String extractToken(HttpExchange exchange) {
        String auth = exchange.getRequestHeaders().getFirst("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            return auth.substring(7).trim();
        }
        String query = exchange.getRequestURI().getQuery();
        if (query != null) {
            for (String part : query.split("&")) {
                if (part.startsWith("token=")) return part.substring(6);
            }
        }
        return null;
    }

    private String generateToken() {
        return "ADMIN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 24).toUpperCase();
    }

    private String readBody(HttpExchange exchange) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
        }
        return sb.toString();
    }

    private Map<String, String> parseBody(String body) {
        Map<String, String> map = new HashMap<>();
        if (body == null || body.trim().isEmpty()) return map;
        if (body.trim().startsWith("{")) {
            Pattern p = Pattern.compile("\"([^\"]+)\"\\s*:\\s*(?:\"([^\"]*)\"|([0-9]+|true|false|null))");
            Matcher m = p.matcher(body);
            while (m.find()) map.put(m.group(1), m.group(2) != null ? m.group(2) : m.group(3));
            return map;
        }
        for (String pair : body.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                try {
                    map.put(URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8.name()),
                            URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8.name()));
                } catch (Exception ignored) {}
            }
        }
        return map;
    }

    private void sendJson(HttpExchange exchange, int code, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }
}
