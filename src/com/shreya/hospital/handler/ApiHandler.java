package com.shreya.hospital.handler;

import com.shreya.hospital.model.HospitalData;
import com.shreya.hospital.util.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * ApiHandler processes REST API calls for Shreya Hospital with body size limits,
 * proper JSON parsing, server-side validation, and per-IP rate limiting.
 */
public class ApiHandler implements HttpHandler {

    private static final int MAX_BODY_BYTES = 16 * 1024; // 16 KB limit
    private static final int RATE_LIMIT_MAX_REQUESTS = 5;
    private static final long RATE_LIMIT_WINDOW_MS = 60_000L;

    private static final Pattern PHONE_10_DIGIT = Pattern.compile("^[0-9]{10}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final HospitalData hospitalData;
    private final ConcurrentHashMap<String, Deque<Long>> rateLimitBuckets = new ConcurrentHashMap<>();
    private volatile long lastRateCleanup = System.currentTimeMillis();

    public ApiHandler() {
        this.hospitalData = HospitalData.getInstance();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();

        if ("OPTIONS".equalsIgnoreCase(method)) {
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.getResponseHeaders().set("Cache-Control", "no-store, no-cache, must-revalidate");

        try {
            if ("/api/hospital".equals(path) && "GET".equalsIgnoreCase(method)) {
                sendJson(exchange, 200, hospitalData.getHospitalInfoJson());
            } else if ("/api/doctors".equals(path) && "GET".equalsIgnoreCase(method)) {
                sendJson(exchange, 200, hospitalData.getDoctorsJson());
            } else if ("/api/specialties".equals(path) && "GET".equalsIgnoreCase(method)) {
                sendJson(exchange, 200, hospitalData.getSpecialtiesJson());
            } else if ("/api/facilities".equals(path) && "GET".equalsIgnoreCase(method)) {
                sendJson(exchange, 200, hospitalData.getFacilitiesJson());
            } else if ("/api/panels".equals(path) && "GET".equalsIgnoreCase(method)) {
                sendJson(exchange, 200, hospitalData.getPanelsJson());
            } else if ("/api/stats".equals(path) && "GET".equalsIgnoreCase(method)) {
                sendJson(exchange, 200, hospitalData.getStatsJson());
            } else if ("/api/appointments".equals(path) && "POST".equalsIgnoreCase(method)) {
                handleAppointmentBooking(exchange);
            } else if ("/api/contact".equals(path) && "POST".equalsIgnoreCase(method)) {
                handleContactSubmission(exchange);
            } else {
                sendError(exchange, 404, "Endpoint not found.");
            }
        } catch (PayloadTooLargeException e) {
            sendError(exchange, 413, e.getMessage());
        } catch (BadRequestException e) {
            sendError(exchange, 400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            sendError(exchange, 500, "Internal server error. Please try again later.");
        }
    }

    private void handleAppointmentBooking(HttpExchange exchange) throws IOException {
        if (!allowSubmission(getClientIp(exchange))) {
            exchange.getResponseHeaders().set("Retry-After", "60");
            sendError(exchange, 429, "Too many booking requests from your network. Please wait 1 minute and try again.");
            return;
        }

        String body = readRequestBody(exchange);
        Map<String, String> params = parseBody(body);

        String patientName = trimToEmpty(firstNonEmpty(params, "patientName", "name"));
        String rawPhone = trimToEmpty(params.get("phone"));
        String phone = rawPhone.replaceAll("[\\s-]+", "");
        String email = trimToEmpty(params.get("email"));
        String genderAge = trimToEmpty(firstNonEmpty(params, "genderAge", "gender"));
        String doctorId = trimToEmpty(firstNonEmpty(params, "doctorId", "doctor"));
        String specialty = trimToEmpty(firstNonEmpty(params, "specialty", "department"));
        String dateStr = trimToEmpty(params.get("date"));
        String timeSlot = trimToEmpty(firstNonEmpty(params, "timeSlot", "slot"));
        String notes = trimToEmpty(firstNonEmpty(params, "notes", "symptoms"));
        String consent = trimToEmpty(params.get("consent"));

        if (patientName.length() < 2 || patientName.length() > 100) {
            sendError(exchange, 400, "Please enter a valid patient name (2 to 100 characters).");
            return;
        }
        if (!PHONE_10_DIGIT.matcher(phone).matches()) {
            sendError(exchange, 400, "Please enter a valid 10-digit mobile number.");
            return;
        }
        if (!email.isEmpty()) {
            if (email.length() > 120 || !EMAIL_PATTERN.matcher(email).matches()) {
                sendError(exchange, 400, "Please enter a valid email address.");
                return;
            }
        }
        if (genderAge.length() > 60) {
            sendError(exchange, 400, "Gender & Age field must be 60 characters or fewer.");
            return;
        }
        if (notes.length() > 500) {
            sendError(exchange, 400, "Medical notes/symptoms must be 500 characters or fewer.");
            return;
        }
        if (!isTruthyConsent(consent)) {
            sendError(exchange, 400, "Please accept the Privacy Policy consent checkbox before booking.");
            return;
        }

        if (dateStr.isEmpty()) {
            sendError(exchange, 400, "Please select a consultation date.");
            return;
        }
        LocalDate parsedDate;
        try {
            parsedDate = LocalDate.parse(dateStr);
        } catch (DateTimeParseException e) {
            sendError(exchange, 400, "Invalid date format. Please select a valid date (YYYY-MM-DD).");
            return;
        }
        LocalDate today = LocalDate.now();
        if (parsedDate.isBefore(today)) {
            sendError(exchange, 400, "Appointment date cannot be in the past.");
            return;
        }
        if (parsedDate.isAfter(today.plusYears(1))) {
            sendError(exchange, 400, "Appointment date cannot be more than 1 year in advance.");
            return;
        }

        if (timeSlot.isEmpty() || timeSlot.length() > 80 || HospitalData.normalizeSlotKey(timeSlot) == null) {
            sendError(exchange, 400, "Please select a valid consultation time slot.");
            return;
        }

        // Resolve or validate specialty
        if (!doctorId.isEmpty() && !"Any Available Specialist".equalsIgnoreCase(doctorId)) {
            Map<String, Object> doc = hospitalData.findDoctorById(doctorId);
            if (doc != null && specialty.isEmpty()) {
                specialty = String.valueOf(doc.getOrDefault("specialty_id", "General OPD"));
            }
        } else {
            doctorId = "Any Available Specialist";
        }

        if (specialty.isEmpty()) {
            sendError(exchange, 400, "Please select a clinical specialty.");
            return;
        }
        if (!"General OPD".equalsIgnoreCase(specialty) && !hospitalData.isKnownSpecialty(specialty)) {
            sendError(exchange, 400, "Selected clinical specialty is invalid.");
            return;
        }

        String availabilityError = hospitalData.validateDoctorAvailability(doctorId, parsedDate, timeSlot);
        if (availabilityError != null) {
            sendError(exchange, 400, availabilityError);
            return;
        }

        String response = hospitalData.bookAppointment(
            patientName, phone, email, genderAge, doctorId, specialty, parsedDate.toString(), timeSlot, notes
        );
        sendJson(exchange, 201, response);
    }

    private void handleContactSubmission(HttpExchange exchange) throws IOException {
        if (!allowSubmission(getClientIp(exchange))) {
            exchange.getResponseHeaders().set("Retry-After", "60");
            sendError(exchange, 429, "Too many inquiry submissions from your network. Please wait 1 minute and try again.");
            return;
        }

        String body = readRequestBody(exchange);
        Map<String, String> params = parseBody(body);

        String name = trimToEmpty(params.get("name"));
        String phone = trimToEmpty(params.get("phone")).replaceAll("[\\s-]+", "");
        String email = trimToEmpty(params.get("email"));
        String subject = trimToEmpty(params.get("subject"));
        if (subject.isEmpty()) subject = "General Inquiry";
        String message = trimToEmpty(params.get("message"));
        String consent = trimToEmpty(params.get("consent"));

        if (name.length() < 2 || name.length() > 100) {
            sendError(exchange, 400, "Please enter your full name (2 to 100 characters).");
            return;
        }
        if (!PHONE_10_DIGIT.matcher(phone).matches()) {
            sendError(exchange, 400, "Please enter a valid 10-digit mobile number.");
            return;
        }
        if (!email.isEmpty()) {
            if (email.length() > 120 || !EMAIL_PATTERN.matcher(email).matches()) {
                sendError(exchange, 400, "Please enter a valid email address.");
                return;
            }
        }
        if (subject.length() > 120) {
            sendError(exchange, 400, "Subject must be 120 characters or fewer.");
            return;
        }
        if (message.isEmpty() || message.length() > 1000) {
            sendError(exchange, 400, "Please enter a message (maximum 1000 characters).");
            return;
        }
        if (!isTruthyConsent(consent)) {
            sendError(exchange, 400, "Please accept the Privacy Policy consent checkbox before submitting.");
            return;
        }

        String response = hospitalData.saveContact(name, phone, email, subject, message);
        sendJson(exchange, 200, response);
    }

    private String readRequestBody(HttpExchange exchange) throws IOException {
        String contentLengthHeader = exchange.getRequestHeaders().getFirst("Content-Length");
        if (contentLengthHeader != null) {
            try {
                long declaredLength = Long.parseLong(contentLengthHeader.trim());
                if (declaredLength > MAX_BODY_BYTES) {
                    throw new PayloadTooLargeException("Request payload exceeds maximum allowed size of 16 KB.");
                }
            } catch (NumberFormatException ignored) {}
        }

        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[2048];
        int totalRead = 0;
        try (InputStream is = exchange.getRequestBody()) {
            int read;
            while ((read = is.read(chunk)) != -1) {
                totalRead += read;
                if (totalRead > MAX_BODY_BYTES) {
                    throw new PayloadTooLargeException("Request payload exceeds maximum allowed size of 16 KB.");
                }
                buffer.write(chunk, 0, read);
            }
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }

    private Map<String, String> parseBody(String body) {
        Map<String, String> map = new HashMap<>();
        if (body == null || body.trim().isEmpty()) {
            return map;
        }

        String trimmed = body.trim();
        if (trimmed.startsWith("{")) {
            try {
                Map<String, Object> parsed = JsonParser.parseObject(trimmed);
                for (Map.Entry<String, Object> entry : parsed.entrySet()) {
                    if (entry.getValue() != null) {
                        map.put(entry.getKey(), String.valueOf(entry.getValue()));
                    }
                }
                return map;
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("Malformed JSON request body: " + e.getMessage());
            }
        }

        String[] pairs = body.split("&");
        for (String pair : pairs) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                try {
                    String key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                    String val = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                    map.put(key, val);
                } catch (Exception ignored) {}
            }
        }
        return map;
    }

    private boolean allowSubmission(String clientIp) {
        long now = System.currentTimeMillis();
        long cutoff = now - RATE_LIMIT_WINDOW_MS;

        if (now - lastRateCleanup > RATE_LIMIT_WINDOW_MS * 5) {
            cleanupRateBuckets(cutoff);
            lastRateCleanup = now;
        }

        Deque<Long> timestamps = rateLimitBuckets.computeIfAbsent(clientIp, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst() < cutoff) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= RATE_LIMIT_MAX_REQUESTS) {
                return false;
            }
            timestamps.addLast(now);
            return true;
        }
    }

    private void cleanupRateBuckets(long cutoff) {
        Iterator<Map.Entry<String, Deque<Long>>> it = rateLimitBuckets.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Deque<Long>> entry = it.next();
            Deque<Long> deque = entry.getValue();
            synchronized (deque) {
                while (!deque.isEmpty() && deque.peekFirst() < cutoff) {
                    deque.pollFirst();
                }
                if (deque.isEmpty()) {
                    it.remove();
                }
            }
        }
    }

    public static String getClientIp(HttpExchange exchange) {
        InetAddress remote = exchange.getRemoteAddress() != null ? exchange.getRemoteAddress().getAddress() : null;
        String directIp = remote != null ? remote.getHostAddress() : "unknown";

        // Trust forwarded headers only when coming from local reverse proxy (Nginx/Caddy)
        if (remote != null && remote.isLoopbackAddress()) {
            String xff = exchange.getRequestHeaders().getFirst("X-Forwarded-For");
            if (xff != null && !xff.trim().isEmpty()) {
                return xff.split(",")[0].trim();
            }
            String realIp = exchange.getRequestHeaders().getFirst("X-Real-IP");
            if (realIp != null && !realIp.trim().isEmpty()) {
                return realIp.trim();
            }
        }
        return directIp;
    }

    private static boolean isTruthyConsent(String consent) {
        if (consent == null) return false;
        String val = consent.trim().toLowerCase();
        return "true".equals(val) || "on".equals(val) || "yes".equals(val) || "1".equals(val);
    }

    private static String firstNonEmpty(Map<String, String> map, String... keys) {
        for (String key : keys) {
            String val = map.get(key);
            if (val != null && !val.trim().isEmpty()) {
                return val;
            }
        }
        return "";
    }

    private static String trimToEmpty(String s) {
        return s == null ? "" : s.trim();
    }

    private void sendError(HttpExchange exchange, int statusCode, String errorMessage) throws IOException {
        Map<String, Object> err = new HashMap<>();
        err.put("success", false);
        err.put("error", errorMessage);
        sendJson(exchange, statusCode, JsonParser.toJson(err));
    }

    private void sendJson(HttpExchange exchange, int statusCode, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static class PayloadTooLargeException extends RuntimeException {
        PayloadTooLargeException(String message) { super(message); }
    }

    private static class BadRequestException extends RuntimeException {
        BadRequestException(String message) { super(message); }
    }
}
