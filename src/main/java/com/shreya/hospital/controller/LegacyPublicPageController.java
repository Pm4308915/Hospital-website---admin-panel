package com.shreya.hospital.controller;

import com.shreya.hospital.dto.DoctorDto;
import com.shreya.hospital.dto.FacilityDto;
import com.shreya.hospital.dto.SpecialtyDto;
import com.shreya.hospital.repository.DoctorRepository;
import com.shreya.hospital.repository.InsurancePanelRepository;
import com.shreya.hospital.repository.SpecialtyRepository;
import com.shreya.hospital.service.CmsContentService;
import com.shreya.hospital.service.DoctorService;
import com.shreya.hospital.service.HospitalServiceManager;
import com.shreya.hospital.service.SpecialtyService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Renders the original public HTML templates under web/ while hydrating all
 * doctors, specialties, facilities, counts, and hospital settings dynamically from MySQL.
 */
@Controller
public class LegacyPublicPageController {

    private static final Pattern INCLUDE_PATTERN = Pattern.compile("\\{\\{include:([a-zA-Z0-9_-]+)\\}\\}");
    private static final Pattern ACTIVE_PATTERN = Pattern.compile("\\{\\{active:([a-zA-Z0-9_.-]+)\\}\\}");
    private static final Pattern RENDER_PATTERN = Pattern.compile("\\{\\{render:([a-zA-Z0-9_-]+)\\}\\}");
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\{\\{([a-zA-Z0-9_]+)\\}\\}");

    private final Path webRoot = Paths.get("web").toAbsolutePath().normalize();
    private final CmsContentService cmsService;
    private final DoctorService doctorService;
    private final SpecialtyService specialtyService;
    private final HospitalServiceManager serviceManager;
    private final DoctorRepository doctorRepository;
    private final SpecialtyRepository specialtyRepository;
    private final InsurancePanelRepository panelRepository;

    public LegacyPublicPageController(CmsContentService cmsService,
                                      DoctorService doctorService,
                                      SpecialtyService specialtyService,
                                      HospitalServiceManager serviceManager,
                                      DoctorRepository doctorRepository,
                                      SpecialtyRepository specialtyRepository,
                                      InsurancePanelRepository panelRepository) {
        this.cmsService = cmsService;
        this.doctorService = doctorService;
        this.specialtyService = specialtyService;
        this.serviceManager = serviceManager;
        this.doctorRepository = doctorRepository;
        this.specialtyRepository = specialtyRepository;
        this.panelRepository = panelRepository;
    }

    @GetMapping({"/", "/index.html"})
    public ResponseEntity<String> home() throws IOException { return renderPage("index.html"); }

    @GetMapping({"/about", "/about.html"})
    public ResponseEntity<String> about() throws IOException { return renderPage("about.html"); }

    @GetMapping({"/doctors", "/doctors.html"})
    public ResponseEntity<String> doctors() throws IOException { return renderPage("doctors.html"); }

    @GetMapping({"/specialties", "/specialties.html"})
    public ResponseEntity<String> specialties() throws IOException { return renderPage("specialties.html"); }

    @GetMapping({"/facilities", "/facilities.html"})
    public ResponseEntity<String> facilities() throws IOException { return renderPage("facilities.html"); }

    @GetMapping({"/panels", "/panels.html"})
    public ResponseEntity<String> panels() throws IOException { return renderPage("panels.html"); }

    @GetMapping({"/appointment", "/appointment.html"})
    public ResponseEntity<String> appointment() throws IOException { return renderPage("appointment.html"); }

    @GetMapping({"/contact", "/contact.html"})
    public ResponseEntity<String> contact() throws IOException { return renderPage("contact.html"); }

    @GetMapping({"/privacy", "/privacy.html"})
    public ResponseEntity<String> privacy() throws IOException { return renderPage("privacy.html"); }

    private ResponseEntity<String> renderPage(String pageName) throws IOException {
        Path file = webRoot.resolve(pageName).normalize();
        if (!file.startsWith(webRoot) || !Files.exists(file)) {
            return ResponseEntity.notFound().build();
        }
        String raw = Files.readString(file, StandardCharsets.UTF_8);
        String out = resolveIncludes(raw, 0);
        out = resolveRenders(out);
        out = resolveActiveLinks(out, pageName);
        out = resolvePlaceholders(out);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/html; charset=UTF-8"))
                .body(out);
    }

    private String resolveIncludes(String content, int depth) {
        if (depth > 2) return content;
        Matcher m = INCLUDE_PATTERN.matcher(content);
        StringBuilder sb = new StringBuilder();
        boolean found = false;
        while (m.find()) {
            found = true;
            Path p = webRoot.resolve("partials").resolve(m.group(1) + ".html").normalize();
            String rep = "";
            if (p.startsWith(webRoot.resolve("partials")) && Files.exists(p)) {
                try { rep = Files.readString(p, StandardCharsets.UTF_8); } catch (IOException ignored) {}
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(rep));
        }
        m.appendTail(sb);
        return found ? resolveIncludes(sb.toString(), depth + 1) : sb.toString();
    }

    private String resolveActiveLinks(String content, String pageName) {
        Matcher m = ACTIVE_PATTERN.matcher(content);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String rep = m.group(1).equalsIgnoreCase(pageName) ? " active" : "";
            m.appendReplacement(sb, Matcher.quoteReplacement(rep));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private String resolveRenders(String content) {
        Matcher m = RENDER_PATTERN.matcher(content);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String rep = switch (m.group(1)) {
                case "specialties_home" -> renderHomeSpecialties();
                case "specialties_full" -> renderFullSpecialties();
                case "featured_doctors" -> renderFeaturedDoctors();
                case "facilities_home" -> renderHomeFacilities();
                case "facilities_full" -> renderFullFacilities();
                default -> "";
            };
            m.appendReplacement(sb, Matcher.quoteReplacement(rep));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private String resolvePlaceholders(String content) {
        Map<String, String> vars = buildPlaceholders();
        Matcher m = PLACEHOLDER_PATTERN.matcher(content);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String val = vars.get(m.group(1));
            if (val != null) {
                m.appendReplacement(sb, Matcher.quoteReplacement(HtmlUtils.htmlEscape(val)));
            } else {
                m.appendReplacement(sb, Matcher.quoteReplacement(m.group(0)));
            }
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private Map<String, String> buildPlaceholders() {
        Map<String, String> s = cmsService.getAllSettings();
        Map<String, String> vars = new HashMap<>();
        String name = s.getOrDefault("name", "Shreya Hospital");
        String emergency = s.getOrDefault("emergency_phone", "0120-4775450");
        String apptMob = s.getOrDefault("appointment_mobile", "+91-7838737363");
        String diagMob = s.getOrDefault("diagnostics_mobile", "+91-7838353838");
        String acc = s.getOrDefault("accreditation", "NABH Accredited | CGHS Empanelled");

        vars.put("hospital_name", name);
        vars.put("hospital_name_upper", name.toUpperCase(Locale.ENGLISH));
        vars.put("tagline", s.getOrDefault("tagline", "Best & Top Multi Speciality Hospital in Shalimar Garden, Ghaziabad"));
        vars.put("accreditation", acc);
        vars.put("accreditation_dot", acc.replace("|", "\u2022").replace("  ", " "));
        vars.put("address", s.getOrDefault("address", ""));
        vars.put("short_address", s.getOrDefault("short_address", "Shalimar Garden Ext-I, Ghaziabad"));
        vars.put("landmark", s.getOrDefault("landmark", ""));
        vars.put("base_url", s.getOrDefault("base_url", "http://localhost:8080").replaceAll("/+$", ""));
        vars.put("year", String.valueOf(LocalDate.now().getYear()));
        vars.put("phone", emergency);
        vars.put("phone_href", emergency.replaceAll("[^0-9]", ""));
        vars.put("helpline", s.getOrDefault("helpline", "0120-4775450 to 54"));
        vars.put("phones_list", emergency);
        vars.put("appointment_mobile", apptMob);
        vars.put("appointment_mobile_href", apptMob.trim().replaceAll("[^0-9+]", ""));
        vars.put("whatsapp_number", s.getOrDefault("whatsapp_number", apptMob.replaceAll("[^0-9]", "")));
        vars.put("diagnostics_mobile", diagMob);
        vars.put("diagnostics_mobile_href", diagMob.trim().replaceAll("[^0-9+]", ""));
        vars.put("email", s.getOrDefault("email", "info@shreyahospital.com"));
        vars.put("tpa_email", s.getOrDefault("tpa_email", "tpa@shreyahospital.com"));
        vars.put("opd_hours", s.getOrDefault("opd_hours", ""));
        vars.put("emergency_hours", s.getOrDefault("emergency_hours", "24 Hours x 365 Days Open"));
        vars.put("about", s.getOrDefault("about", ""));
        vars.put("mission", s.getOrDefault("mission", ""));
        vars.put("vision", s.getOrDefault("vision", ""));
        vars.put("quality_policy", s.getOrDefault("quality_policy", ""));
        vars.put("doctor_count", String.valueOf(doctorRepository.countByActiveTrue()));
        vars.put("specialty_count", String.valueOf(specialtyRepository.countByActiveTrue()));
        vars.put("panel_count", String.valueOf(panelRepository.countByActiveTrue()));
        return vars;
    }

    private String renderHomeSpecialties() {
        List<SpecialtyDto> list = specialtyService.findActivePublic(true);
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (SpecialtyDto spec : list) {
            if (++count > 6) break;
            String id = esc(spec.getSlug());
            String name = esc(spec.getName());
            String badge = esc(nvl(spec.getBadge(), "Clinical Care"));
            String img = esc(nvl(spec.getImageUrl(), "images/Trauma-Centre.jpg"));
            String summary = esc(nvl(spec.getShortDescription(), ""));
            boolean isEmergency = "emergency".equalsIgnoreCase(id);

            sb.append("<div class=\"specialty-card\">\n");
            sb.append("  <img src=\"").append(img).append("\" alt=\"").append(name)
              .append("\" class=\"specialty-card-img\" onerror=\"this.src='images/Trauma-Centre.jpg'\">\n");
            sb.append("  <div class=\"specialty-card-body\">\n    <div>\n");
            sb.append("      <span class=\"specialty-badge\"").append(isEmergency ? " style=\"background:#fee2e2; color:#b91c1c;\"" : "").append(">")
              .append(badge).append("</span>\n");
            sb.append("      <h3>").append(name).append("</h3>\n");
            sb.append("      <p>").append(summary).append("</p>\n");
            sb.append("      <ul class=\"procedures-list\">\n");
            List<String> procs = spec.getProcedures();
            if (procs != null) {
                for (int i = 0; i < Math.min(3, procs.size()); i++) {
                    sb.append("        <li><i class=\"fa-solid fa-circle-check\"></i> ").append(esc(procs.get(i))).append("</li>\n");
                }
            }
            sb.append("      </ul>\n    </div>\n");
            if (isEmergency) {
                sb.append("    <a href=\"tel:{{phone_href}}\" class=\"btn btn-outline btn-sm\" style=\"color: var(--emergency); border-color: #fca5a5;\"><i class=\"fa-solid fa-phone\"></i> Emergency Desk</a>\n");
            } else {
                sb.append("    <a href=\"doctors.html?specialty=").append(id).append("\" class=\"btn btn-outline btn-sm\">View Specialists <i class=\"fa-solid fa-arrow-right\"></i></a>\n");
            }
            sb.append("  </div>\n</div>\n");
        }
        return sb.toString();
    }

    private String renderFullSpecialties() {
        List<SpecialtyDto> list = specialtyService.findActivePublic(false);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            SpecialtyDto spec = list.get(i);
            String id = esc(spec.getSlug());
            String name = esc(spec.getName());
            String badge = esc(nvl(spec.getBadge(), "Clinical Department"));
            String img = esc(nvl(spec.getImageUrl(), "images/Trauma-Centre.jpg"));
            String summary = esc(nvl(spec.getDetailedDescription(), nvl(spec.getShortDescription(), "")));
            boolean reverse = (i % 2 == 1);
            boolean isLast = (i == list.size() - 1);

            sb.append("<article id=\"").append(id).append("\" class=\"specialty-detail-row").append(isLast ? " is-last" : "").append("\">\n");
            sb.append("  <div").append(reverse ? " style=\"order: 2;\"" : "").append(">\n");
            sb.append("    <span class=\"specialty-badge\">").append(badge).append("</span>\n");
            sb.append("    <h2 style=\"font-size: 1.85rem; color: var(--primary); margin: 0.5rem 0 1rem;\">").append(name).append("</h2>\n");
            sb.append("    <p style=\"color: var(--text-body); margin-bottom: 1.25rem;\">").append(summary).append("</p>\n");
            sb.append("    <h4 style=\"font-size: 1rem; color: var(--text-dark); margin-bottom: 0.5rem;\">Key Procedures &amp; Treatments:</h4>\n");
            sb.append("    <ul class=\"procedures-list\" style=\"margin-bottom: 1.5rem;\">\n");
            if (spec.getProcedures() != null) {
                for (String p : spec.getProcedures()) {
                    sb.append("      <li><i class=\"fa-solid fa-check\"></i> ").append(esc(p)).append("</li>\n");
                }
            }
            sb.append("    </ul>\n    <div style=\"display: flex; gap: 0.75rem; flex-wrap: wrap;\">\n");
            if (spec.isOpdAvailable()) {
                sb.append("      <a href=\"appointment.html?specialty=").append(id).append("\" class=\"btn btn-secondary\"><i class=\"fa-regular fa-calendar-check\"></i> Book OPD Consultation</a>\n");
                sb.append("      <a href=\"doctors.html?specialty=").append(id).append("\" class=\"btn btn-outline\">View Doctors <i class=\"fa-solid fa-arrow-right\"></i></a>\n");
            } else if ("emergency".equalsIgnoreCase(id)) {
                sb.append("      <a href=\"tel:{{phone_href}}\" class=\"btn btn-emergency\"><i class=\"fa-solid fa-phone-volume\"></i> Call 24x7 Emergency: {{phone}}</a>\n");
            } else {
                sb.append("      <a href=\"tel:{{diagnostics_mobile_href}}\" class=\"btn btn-secondary\"><i class=\"fa-solid fa-phone\"></i> Call Diagnostics: {{diagnostics_mobile}}</a>\n");
            }
            sb.append("    </div>\n  </div>\n");
            sb.append("  <div").append(reverse ? " style=\"order: 1;\"" : "").append(">\n");
            sb.append("    <img src=\"").append(img).append("\" alt=\"").append(name).append("\" style=\"border-radius: var(--radius-lg); box-shadow: var(--shadow-lg); width:100%;\" onerror=\"this.src='images/Trauma-Centre.jpg'\">\n");
            sb.append("  </div>\n</article>\n");
        }
        return sb.toString();
    }

    private String renderFeaturedDoctors() {
        List<DoctorDto> docs = doctorService.findActivePublic(null, true);
        StringBuilder sb = new StringBuilder();
        for (DoctorDto doc : docs) {
            String id = esc(doc.getSlug());
            String name = esc(doc.getFullName());
            String dept = esc(nvl(doc.getDepartmentName(), nvl(doc.getSpecialtyName(), "")));
            String qual = esc(doc.getQualification());
            String exp = esc(nvl(doc.getExperience(), ""));
            String time = esc(nvl(doc.getConsultationHours(), ""));
            String days = esc(nvl(doc.getConsultationDays(), ""));
            String photo = esc(nvl(doc.getPhotoUrl(), "images/Doctor-icon-768x768@2x-150x150.png"));
            String bio = esc(nvl(doc.getShortDescription(), ""));
            String specId = esc(nvl(doc.getSpecialtySlug(), ""));

            sb.append("<div class=\"doctor-card\">\n");
            sb.append("  <img src=\"").append(photo).append("\" alt=\"").append(name)
              .append("\" class=\"doctor-avatar\" onerror=\"this.src='images/Doctor-icon-768x768@2x-150x150.png'\">\n");
            sb.append("  <h4>").append(name).append("</h4>\n");
            sb.append("  <div class=\"doctor-dept\">").append(dept).append("</div>\n");
            sb.append("  <div class=\"doctor-qual\">").append(qual);
            if (!exp.isEmpty()) sb.append(" &bull; ").append(exp);
            sb.append("</div>\n  <div class=\"doctor-details-box\">\n");
            sb.append("    <div class=\"detail-row\"><i class=\"fa-regular fa-clock\"></i><span><strong>OPD:</strong> ").append(time).append("</span></div>\n");
            sb.append("    <div class=\"detail-row\"><i class=\"fa-regular fa-calendar\"></i><span><strong>Days:</strong> ").append(days).append("</span></div>\n");
            sb.append("  </div>\n  <p style=\"font-size:0.85rem; color:#475569; margin-bottom:1rem; flex:1;\">").append(bio).append("</p>\n");
            sb.append("  <a href=\"appointment.html?doctor=").append(id).append("&amp;specialty=").append(specId).append("\" class=\"btn btn-secondary btn-sm\"><i class=\"fa-regular fa-calendar-check\"></i> Book Consultation</a>\n");
            sb.append("</div>\n");
        }
        return sb.toString();
    }

    private String renderHomeFacilities() {
        List<FacilityDto> list = serviceManager.findActiveFacilities(true);
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (FacilityDto f : list) {
            if (++count > 4) break;
            appendFacility(sb, f, false);
        }
        return sb.toString();
    }

    private String renderFullFacilities() {
        List<FacilityDto> list = serviceManager.findActiveFacilities(false);
        StringBuilder sb = new StringBuilder();
        for (FacilityDto f : list) {
            appendFacility(sb, f, true);
        }
        return sb.toString();
    }

    private void appendFacility(StringBuilder sb, FacilityDto f, boolean showBadge) {
        String title = esc(f.getTitle());
        String desc = esc(nvl(f.getDescription(), ""));
        String img = esc(nvl(f.getImageUrl(), "images/Trauma-Centre.jpg"));
        String highlight = esc(nvl(f.getHighlight(), ""));

        sb.append("<div class=\"facility-card\">\n");
        sb.append("  <img src=\"").append(img).append("\" alt=\"").append(title)
          .append("\" class=\"facility-img\" onerror=\"this.src='images/Trauma-Centre.jpg'\">\n");
        sb.append("  <div class=\"facility-body\">\n");
        if (showBadge && !highlight.isEmpty()) {
            sb.append("    <span class=\"specialty-badge\">").append(highlight).append("</span>\n");
        }
        sb.append("    <h4>").append(title).append("</h4>\n");
        sb.append("    <p>").append(desc).append("</p>\n");
        sb.append("  </div>\n</div>\n");
    }

    private static String esc(String s) { return HtmlUtils.htmlEscape(s == null ? "" : s); }
    private static String nvl(String s, String fb) { return (s == null || s.isBlank()) ? fb : s; }
}
