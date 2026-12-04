package com.shreya.hospital.handler;

import com.shreya.hospital.model.HospitalData;
import com.shreya.hospital.util.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * StaticFileHandler serves allowlisted web files, injects partials and hospital_info placeholders,
 * sets active navigation state server-side, and renders SEO-important JSON-driven sections.
 */
public class StaticFileHandler implements HttpHandler {
    private static final Map<String, String> ALLOWED_MIME_TYPES = new HashMap<>();
    private static final Pattern INCLUDE_PATTERN = Pattern.compile("\\{\\{include:([a-zA-Z0-9_-]+)\\}\\}");
    private static final Pattern ACTIVE_PATTERN = Pattern.compile("\\{\\{active:([a-zA-Z0-9_.-]+)\\}\\}");
    private static final Pattern RENDER_PATTERN = Pattern.compile("\\{\\{render:([a-zA-Z0-9_-]+)\\}\\}");
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\{\\{([a-zA-Z0-9_]+)\\}\\}");

    static {
        ALLOWED_MIME_TYPES.put("html", "text/html; charset=UTF-8");
        ALLOWED_MIME_TYPES.put("htm", "text/html; charset=UTF-8");
        ALLOWED_MIME_TYPES.put("css", "text/css; charset=UTF-8");
        ALLOWED_MIME_TYPES.put("js", "application/javascript; charset=UTF-8");
        ALLOWED_MIME_TYPES.put("json", "application/json; charset=UTF-8");
        ALLOWED_MIME_TYPES.put("png", "image/png");
        ALLOWED_MIME_TYPES.put("jpg", "image/jpeg");
        ALLOWED_MIME_TYPES.put("jpeg", "image/jpeg");
        ALLOWED_MIME_TYPES.put("webp", "image/webp");
        ALLOWED_MIME_TYPES.put("gif", "image/gif");
        ALLOWED_MIME_TYPES.put("svg", "image/svg+xml");
        ALLOWED_MIME_TYPES.put("ico", "image/x-icon");
        ALLOWED_MIME_TYPES.put("xml", "application/xml; charset=UTF-8");
        ALLOWED_MIME_TYPES.put("txt", "text/plain; charset=UTF-8");
    }

    private final Path webRootPath;
    private final HospitalData hospitalData;

    public StaticFileHandler(String webRoot) {
        this.webRootPath = Paths.get(webRoot).toAbsolutePath().normalize();
        this.hospitalData = HospitalData.getInstance();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        if (!"GET".equalsIgnoreCase(method) && !"HEAD".equalsIgnoreCase(method)) {
            sendResponse(exchange, 405, "Method Not Allowed".getBytes(StandardCharsets.UTF_8), "text/plain; charset=UTF-8");
            return;
        }

        URI uri = exchange.getRequestURI();
        String rawPath = uri.getPath();
        if (rawPath == null || rawPath.isEmpty() || "/".equals(rawPath)) {
            rawPath = "/index.html";
        }

        // Normalize and strip leading slash so Path.resolve stays relative to webRoot
        String relativePath = rawPath.replace('\\', '/');
        while (relativePath.startsWith("/")) {
            relativePath = relativePath.substring(1);
        }
        if (relativePath.isEmpty()) {
            relativePath = "index.html";
        }

        Path targetPath = webRootPath.resolve(relativePath).toAbsolutePath().normalize();
        if (!targetPath.startsWith(webRootPath)) {
            sendResponse(exchange, 403, "403 Forbidden".getBytes(StandardCharsets.UTF_8), "text/plain; charset=UTF-8");
            return;
        }

        // Block internal partials directory and hidden dotfiles
        Path partialsDir = webRootPath.resolve("partials").toAbsolutePath().normalize();
        if (targetPath.startsWith(partialsDir) || isHiddenSegment(webRootPath.relativize(targetPath))) {
            sendResponse(exchange, 403, "403 Forbidden".getBytes(StandardCharsets.UTF_8), "text/plain; charset=UTF-8");
            return;
        }

        if (Files.isDirectory(targetPath)) {
            targetPath = targetPath.resolve("index.html");
        }

        if (!Files.exists(targetPath) || !Files.isRegularFile(targetPath)) {
            // Support Clean URLs: e.g. /about -> about.html, /doctors -> doctors.html
            Path htmlPath = targetPath.resolveSibling(targetPath.getFileName().toString() + ".html");
            if (Files.exists(htmlPath) && Files.isRegularFile(htmlPath)) {
                targetPath = htmlPath;
            } else {
                sendNotFound(exchange);
                return;
            }
        }

        String extension = getFileExtension(targetPath.getFileName().toString()).toLowerCase(Locale.ENGLISH);
        String contentType = ALLOWED_MIME_TYPES.get(extension);
        if (contentType == null) {
            // Strictly block unknown file extensions (.log, .properties, .bak, etc.)
            sendResponse(exchange, 403, "403 Forbidden - File type not permitted".getBytes(StandardCharsets.UTF_8), "text/plain; charset=UTF-8");
            return;
        }

        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.getResponseHeaders().set("X-Frame-Options", "SAMEORIGIN");
        exchange.getResponseHeaders().set("Referrer-Policy", "strict-origin-when-cross-origin");

        if (contentType.startsWith("image/") || contentType.startsWith("text/css") || contentType.contains("javascript")) {
            exchange.getResponseHeaders().set("Cache-Control", "public, max-age=86400");
        } else {
            exchange.getResponseHeaders().set("Cache-Control", "no-cache, no-store, must-revalidate");
        }

        if ("html".equals(extension) || "htm".equals(extension)) {
            String pageName = targetPath.getFileName().toString();
            String rawHtml = Files.readString(targetPath, StandardCharsets.UTF_8);
            String renderedHtml = renderHtmlTemplate(rawHtml, pageName);
            sendResponse(exchange, 200, renderedHtml.getBytes(StandardCharsets.UTF_8), contentType);
        } else {
            byte[] bytes = Files.readAllBytes(targetPath);
            sendResponse(exchange, 200, bytes, contentType);
        }
    }

    private void sendNotFound(HttpExchange exchange) throws IOException {
        Path notFoundPath = webRootPath.resolve("404.html");
        if (Files.exists(notFoundPath) && Files.isRegularFile(notFoundPath)) {
            String raw = Files.readString(notFoundPath, StandardCharsets.UTF_8);
            String rendered = renderHtmlTemplate(raw, "404.html");
            sendResponse(exchange, 404, rendered.getBytes(StandardCharsets.UTF_8), "text/html; charset=UTF-8");
        } else {
            sendResponse(exchange, 404, "404 Not Found - Shreya Hospital".getBytes(StandardCharsets.UTF_8), "text/plain; charset=UTF-8");
        }
    }

    private String renderHtmlTemplate(String html, String pageName) {
        String result = resolveIncludes(html, 0);
        result = resolveRenders(result);
        result = resolveActiveLinks(result, pageName);
        result = resolvePlaceholders(result);
        return result;
    }

    private String resolveIncludes(String content, int depth) {
        if (depth > 2) return content;
        Matcher matcher = INCLUDE_PATTERN.matcher(content);
        StringBuffer sb = new StringBuffer();
        boolean found = false;
        while (matcher.find()) {
            found = true;
            String partialName = matcher.group(1);
            Path partialPath = webRootPath.resolve("partials").resolve(partialName + ".html").toAbsolutePath().normalize();
            String replacement = "";
            if (partialPath.startsWith(webRootPath.resolve("partials")) && Files.exists(partialPath)) {
                try {
                    replacement = Files.readString(partialPath, StandardCharsets.UTF_8);
                } catch (IOException ignored) {}
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return found ? resolveIncludes(sb.toString(), depth + 1) : sb.toString();
    }

    private String resolveActiveLinks(String content, String pageName) {
        Matcher matcher = ACTIVE_PATTERN.matcher(content);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String targetPage = matcher.group(1);
            String replacement = targetPage.equalsIgnoreCase(pageName) ? " active" : "";
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private String resolveRenders(String content) {
        Matcher matcher = RENDER_PATTERN.matcher(content);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String renderKey = matcher.group(1);
            String replacement;
            switch (renderKey) {
                case "specialties_home":
                    replacement = renderHomeSpecialties();
                    break;
                case "specialties_full":
                    replacement = renderFullSpecialties();
                    break;
                case "featured_doctors":
                    replacement = renderFeaturedDoctors();
                    break;
                case "facilities_home":
                    replacement = renderHomeFacilities();
                    break;
                case "facilities_full":
                    replacement = renderFullFacilities();
                    break;
                default:
                    replacement = "";
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private String resolvePlaceholders(String content) {
        Map<String, String> vars = hospitalData.getTemplatePlaceholders();
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(content);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String key = matcher.group(1);
            String val = vars.get(key);
            if (val != null) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(JsonParser.escapeHtml(val)));
            } else {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
            }
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private String renderHomeSpecialties() {
        List<Map<String, Object>> list = hospitalData.getSpecialtiesList();
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (Map<String, Object> spec : list) {
            boolean featured = Boolean.TRUE.equals(spec.get("featured"));
            if (!featured) continue;
            count++;
            if (count > 6) break;

            String id = JsonParser.escapeHtml(str(spec.get("id"), ""));
            String name = JsonParser.escapeHtml(str(spec.get("name"), ""));
            String badge = JsonParser.escapeHtml(str(spec.get("badge"), "Clinical Care"));
            String image = JsonParser.escapeHtml(str(spec.get("image"), "images/Trauma-Centre.jpg"));
            String summary = JsonParser.escapeHtml(str(spec.get("summary"), ""));
            boolean isEmergency = "emergency".equalsIgnoreCase(id);

            sb.append("<div class=\"specialty-card\">\n");
            sb.append("  <img src=\"").append(image).append("\" alt=\"").append(name)
              .append("\" class=\"specialty-card-img\" onerror=\"this.src='images/Trauma-Centre.jpg'\">\n");
            sb.append("  <div class=\"specialty-card-body\">\n");
            sb.append("    <div>\n");
            if (isEmergency) {
                sb.append("      <span class=\"specialty-badge\" style=\"background:#fee2e2; color:#b91c1c;\">")
                  .append(badge).append("</span>\n");
            } else {
                sb.append("      <span class=\"specialty-badge\">").append(badge).append("</span>\n");
            }
            sb.append("      <h3>").append(name).append("</h3>\n");
            sb.append("      <p>").append(summary).append("</p>\n");
            sb.append("      <ul class=\"procedures-list\">\n");
            Object procsObj = spec.get("procedures");
            if (procsObj instanceof List) {
                List<Object> procs = (List<Object>) procsObj;
                for (int i = 0; i < Math.min(3, procs.size()); i++) {
                    sb.append("        <li><i class=\"fa-solid fa-circle-check\"></i> ")
                      .append(JsonParser.escapeHtml(String.valueOf(procs.get(i)))).append("</li>\n");
                }
            }
            sb.append("      </ul>\n");
            sb.append("    </div>\n");
            if (isEmergency) {
                sb.append("    <a href=\"tel:{{phone_href}}\" class=\"btn btn-outline btn-sm\" style=\"color: var(--emergency); border-color: #fca5a5;\">\n");
                sb.append("      <i class=\"fa-solid fa-phone\"></i> Emergency Desk\n");
                sb.append("    </a>\n");
            } else {
                sb.append("    <a href=\"doctors.html?specialty=").append(id).append("\" class=\"btn btn-outline btn-sm\">\n");
                sb.append("      View Specialists <i class=\"fa-solid fa-arrow-right\"></i>\n");
                sb.append("    </a>\n");
            }
            sb.append("  </div>\n");
            sb.append("</div>\n");
        }
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private String renderFullSpecialties() {
        List<Map<String, Object>> list = hospitalData.getSpecialtiesList();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            Map<String, Object> spec = list.get(i);
            String id = JsonParser.escapeHtml(str(spec.get("id"), ""));
            String name = JsonParser.escapeHtml(str(spec.get("name"), ""));
            String badge = JsonParser.escapeHtml(str(spec.get("badge"), "Clinical Department"));
            String image = JsonParser.escapeHtml(str(spec.get("image"), "images/Trauma-Centre.jpg"));
            String summary = JsonParser.escapeHtml(str(spec.get("summary"), ""));
            boolean opdAvailable = !Boolean.FALSE.equals(spec.get("opd_available"));
            boolean reverse = (i % 2 == 1);
            boolean isLast = (i == list.size() - 1);

            sb.append("<article id=\"").append(id).append("\" class=\"specialty-detail-row");
            if (isLast) sb.append(" is-last");
            sb.append("\">\n");

            sb.append("  <div").append(reverse ? " style=\"order: 2;\"" : "").append(">\n");
            sb.append("    <span class=\"specialty-badge\">").append(badge).append("</span>\n");
            sb.append("    <h2 style=\"font-size: 1.85rem; color: var(--primary); margin: 0.5rem 0 1rem;\">").append(name).append("</h2>\n");
            sb.append("    <p style=\"color: var(--text-body); margin-bottom: 1.25rem;\">").append(summary).append("</p>\n");
            sb.append("    <h4 style=\"font-size: 1rem; color: var(--text-dark); margin-bottom: 0.5rem;\">Key Procedures &amp; Treatments:</h4>\n");
            sb.append("    <ul class=\"procedures-list\" style=\"margin-bottom: 1.5rem;\">\n");
            Object procsObj = spec.get("procedures");
            if (procsObj instanceof List) {
                for (Object p : (List<Object>) procsObj) {
                    sb.append("      <li><i class=\"fa-solid fa-check\"></i> ")
                      .append(JsonParser.escapeHtml(String.valueOf(p))).append("</li>\n");
                }
            }
            sb.append("    </ul>\n");
            sb.append("    <div style=\"display: flex; gap: 0.75rem; flex-wrap: wrap;\">\n");
            if (opdAvailable) {
                sb.append("      <a href=\"appointment.html?specialty=").append(id).append("\" class=\"btn btn-secondary\">\n");
                sb.append("        <i class=\"fa-regular fa-calendar-check\"></i> Book OPD Consultation\n");
                sb.append("      </a>\n");
                sb.append("      <a href=\"doctors.html?specialty=").append(id).append("\" class=\"btn btn-outline\">\n");
                sb.append("        View Doctors <i class=\"fa-solid fa-arrow-right\"></i>\n");
                sb.append("      </a>\n");
            } else if ("emergency".equalsIgnoreCase(id)) {
                sb.append("      <a href=\"tel:{{phone_href}}\" class=\"btn btn-emergency\">\n");
                sb.append("        <i class=\"fa-solid fa-phone-volume\"></i> Call 24x7 Emergency: {{phone}}\n");
                sb.append("      </a>\n");
            } else {
                sb.append("      <a href=\"tel:{{diagnostics_mobile_href}}\" class=\"btn btn-secondary\">\n");
                sb.append("        <i class=\"fa-solid fa-phone\"></i> Call Diagnostics: {{diagnostics_mobile}}\n");
                sb.append("      </a>\n");
            }
            sb.append("    </div>\n");
            sb.append("  </div>\n");

            sb.append("  <div").append(reverse ? " style=\"order: 1;\"" : "").append(">\n");
            sb.append("    <img src=\"").append(image).append("\" alt=\"").append(name)
              .append("\" style=\"border-radius: var(--radius-lg); box-shadow: var(--shadow-lg); width:100%;\" onerror=\"this.src='images/Trauma-Centre.jpg'\">\n");
            sb.append("  </div>\n");
            sb.append("</article>\n");
        }
        return sb.toString();
    }

    private String renderFeaturedDoctors() {
        List<Map<String, Object>> docs = hospitalData.getDoctorsList();
        StringBuilder sb = new StringBuilder();
        for (Map<String, Object> doc : docs) {
            if (!Boolean.TRUE.equals(doc.get("featured"))) continue;
            String id = JsonParser.escapeHtml(str(doc.get("id"), ""));
            String name = JsonParser.escapeHtml(str(doc.get("name"), ""));
            String dept = JsonParser.escapeHtml(str(doc.get("department"), ""));
            String qual = JsonParser.escapeHtml(str(doc.get("qualification"), ""));
            String exp = JsonParser.escapeHtml(str(doc.get("experience"), ""));
            String time = JsonParser.escapeHtml(str(doc.get("consultation_time"), ""));
            String days = JsonParser.escapeHtml(str(doc.get("days"), ""));
            String photo = JsonParser.escapeHtml(str(doc.get("photo"), "images/Doctor-icon-768x768@2x-150x150.png"));
            String bio = JsonParser.escapeHtml(str(doc.get("bio"), ""));
            String specId = JsonParser.escapeHtml(str(doc.get("specialty_id"), ""));

            sb.append("<div class=\"doctor-card\">\n");
            sb.append("  <img src=\"").append(photo).append("\" alt=\"").append(name)
              .append("\" class=\"doctor-avatar\" onerror=\"this.src='images/Doctor-icon-768x768@2x-150x150.png'\">\n");
            sb.append("  <h4>").append(name).append("</h4>\n");
            sb.append("  <div class=\"doctor-dept\">").append(dept).append("</div>\n");
            sb.append("  <div class=\"doctor-qual\">").append(qual);
            if (!exp.isEmpty()) sb.append(" &bull; ").append(exp);
            sb.append("</div>\n");
            sb.append("  <div class=\"doctor-details-box\">\n");
            sb.append("    <div class=\"detail-row\"><i class=\"fa-regular fa-clock\"></i><span><strong>OPD:</strong> ").append(time).append("</span></div>\n");
            sb.append("    <div class=\"detail-row\"><i class=\"fa-regular fa-calendar\"></i><span><strong>Days:</strong> ").append(days).append("</span></div>\n");
            sb.append("  </div>\n");
            sb.append("  <p style=\"font-size:0.85rem; color:#475569; margin-bottom:1rem; flex:1;\">").append(bio).append("</p>\n");
            sb.append("  <a href=\"appointment.html?doctor=").append(id).append("&amp;specialty=").append(specId).append("\" class=\"btn btn-secondary btn-sm\">\n");
            sb.append("    <i class=\"fa-regular fa-calendar-check\"></i> Book Consultation\n");
            sb.append("  </a>\n");
            sb.append("</div>\n");
        }
        return sb.toString();
    }

    private String renderHomeFacilities() {
        List<Map<String, Object>> list = hospitalData.getFacilitiesList();
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (Map<String, Object> fac : list) {
            if (!Boolean.TRUE.equals(fac.get("featured"))) continue;
            count++;
            if (count > 4) break;
            appendFacilityCard(sb, fac, false);
        }
        return sb.toString();
    }

    private String renderFullFacilities() {
        List<Map<String, Object>> list = hospitalData.getFacilitiesList();
        StringBuilder sb = new StringBuilder();
        for (Map<String, Object> fac : list) {
            appendFacilityCard(sb, fac, true);
        }
        return sb.toString();
    }

    private void appendFacilityCard(StringBuilder sb, Map<String, Object> fac, boolean showBadge) {
        String title = JsonParser.escapeHtml(str(fac.get("title"), ""));
        String desc = JsonParser.escapeHtml(str(fac.get("desc"), ""));
        String image = JsonParser.escapeHtml(str(fac.get("image"), "images/Trauma-Centre.jpg"));
        String highlight = JsonParser.escapeHtml(str(fac.get("highlight"), ""));

        sb.append("<div class=\"facility-card\">\n");
        sb.append("  <img src=\"").append(image).append("\" alt=\"").append(title)
          .append("\" class=\"facility-img\" onerror=\"this.src='images/Trauma-Centre.jpg'\">\n");
        sb.append("  <div class=\"facility-body\">\n");
        if (showBadge && !highlight.isEmpty()) {
            boolean isUrgent = highlight.toLowerCase(Locale.ENGLISH).contains("24x7")
                || highlight.toLowerCase(Locale.ENGLISH).contains("emergency");
            if (isUrgent) {
                sb.append("    <span class=\"specialty-badge\" style=\"background:#fee2e2; color:#b91c1c;\">").append(highlight).append("</span>\n");
            } else {
                sb.append("    <span class=\"specialty-badge\">").append(highlight).append("</span>\n");
            }
        }
        sb.append("    <h4>").append(title).append("</h4>\n");
        sb.append("    <p>").append(desc).append("</p>\n");
        sb.append("  </div>\n");
        sb.append("</div>\n");
    }

    private boolean isHiddenSegment(Path rel) {
        for (Path part : rel) {
            if (part.toString().startsWith(".")) {
                return true;
            }
        }
        return false;
    }

    private void sendResponse(HttpExchange exchange, int statusCode, byte[] body, String contentType) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(statusCode, body.length);
        if (!"HEAD".equalsIgnoreCase(exchange.getRequestMethod())) {
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        }
    }

    private String getFileExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx > 0 && idx < filename.length() - 1) {
            return filename.substring(idx + 1);
        }
        return "";
    }

    private static String str(Object obj, String fallback) {
        if (obj == null) return fallback;
        String s = String.valueOf(obj);
        return s.isEmpty() ? fallback : s;
    }
}
