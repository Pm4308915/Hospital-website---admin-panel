package com.shreya.hospital.model;

import com.shreya.hospital.util.JsonParser;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;


/**
 * HospitalData manages JSON data models, hot-reloading, and private log persistence.
 */
public class HospitalData {
    private static final DateTimeFormatter TOKEN_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final Set<String> ALLOWED_STATUSES = Set.of("CONFIRMED", "COMPLETED", "CANCELLED");

    private static HospitalData instance;

    private Path webDir = Paths.get("web").toAbsolutePath().normalize();
    private Path dataDir = webDir.resolve("data");
    private Path privateDir = Paths.get("private").toAbsolutePath().normalize();

    private String hospitalInfoJson = "{}";
    private String doctorsJson = "[]";
    private String specialtiesJson = "[]";
    private String facilitiesJson = "[]";
    private String panelsJson = "{}";

    private long hospitalInfoModified = -1L;
    private long doctorsModified = -1L;
    private long specialtiesModified = -1L;
    private long facilitiesModified = -1L;
    private long panelsModified = -1L;

    private Map<String, Object> hospitalInfoMap = Collections.emptyMap();
    private List<Map<String, Object>> doctorsList = Collections.emptyList();
    private List<Map<String, Object>> specialtiesList = Collections.emptyList();
    private List<Map<String, Object>> facilitiesList = Collections.emptyList();
    private Map<String, Object> panelsMap = Collections.emptyMap();

    private final List<Map<String, Object>> appointments = new ArrayList<>();
    private final List<Map<String, Object>> inquiries = new ArrayList<>();
    private long appointmentsLogModified = -1L;
    private long inquiriesLogModified = -1L;

    private LocalDate tokenCounterDate = LocalDate.now();
    private int appointmentCounter = 0;
    private int inquiryCounter = 0;

    private HospitalData() {
        loadAll();
    }

    public static synchronized HospitalData getInstance() {
        if (instance == null) {
            instance = new HospitalData();
        }
        return instance;
    }

    /**
     * Configure web and private directory paths based on server arguments.
     */
    public synchronized void configure(String webRootPath, String privateRootPath) {
        Path resolvedWeb = Paths.get(webRootPath).toAbsolutePath().normalize();
        this.webDir = resolvedWeb;
        this.dataDir = resolvedWeb.resolve("data");

        if (privateRootPath != null && !privateRootPath.trim().isEmpty()) {
            this.privateDir = Paths.get(privateRootPath).toAbsolutePath().normalize();
        } else {
            Path parent = resolvedWeb.getParent();
            this.privateDir = (parent != null ? parent : Paths.get(".")).resolve("private").toAbsolutePath().normalize();
        }

        // Reset timestamps so everything reloads from the configured locations
        hospitalInfoModified = -1L;
        doctorsModified = -1L;
        specialtiesModified = -1L;
        facilitiesModified = -1L;
        panelsModified = -1L;
        appointmentsLogModified = -1L;
        inquiriesLogModified = -1L;

        loadAll();
    }

    public synchronized Path getWebDir() {
        return webDir;
    }

    public synchronized Path getDataDir() {
        return dataDir;
    }

    public synchronized Path getPrivateDir() {
        return privateDir;
    }

    private void loadAll() {
        reloadJsonIfNeeded();
        ensurePrivateDir();
        reloadLogsIfNeeded(true);
    }

    private void ensurePrivateDir() {
        try {
            Files.createDirectories(privateDir);
        } catch (IOException e) {
            System.err.println("Notice: Could not create private directory " + privateDir + ": " + e.getMessage());
        }
    }

    private synchronized void reloadJsonIfNeeded() {
        Path infoPath = dataDir.resolve("hospital_info.json");
        long infoMod = getModifiedTime(infoPath);
        if (infoMod != hospitalInfoModified || hospitalInfoMap.isEmpty()) {
            String raw = readFile(infoPath, getDefaultHospitalInfo());
            try {
                hospitalInfoMap = JsonParser.parseObject(raw);
                hospitalInfoJson = raw;
                hospitalInfoModified = infoMod;
            } catch (Exception e) {
                System.err.println("Warning: Invalid hospital_info.json, keeping cached copy: " + e.getMessage());
                if (hospitalInfoMap.isEmpty()) {
                    hospitalInfoJson = getDefaultHospitalInfo();
                    hospitalInfoMap = JsonParser.parseObject(hospitalInfoJson);
                }
            }
        }

        Path docsPath = dataDir.resolve("doctors.json");
        long docsMod = getModifiedTime(docsPath);
        if (docsMod != doctorsModified) {
            String raw = readFile(docsPath, "[]");
            try {
                doctorsList = toMapList(JsonParser.parseArray(raw));
                doctorsJson = raw;
                doctorsModified = docsMod;
            } catch (Exception e) {
                System.err.println("Warning: Invalid doctors.json, keeping cached copy: " + e.getMessage());
            }
        }

        Path specPath = dataDir.resolve("specialties.json");
        long specMod = getModifiedTime(specPath);
        if (specMod != specialtiesModified) {
            String raw = readFile(specPath, "[]");
            try {
                specialtiesList = toMapList(JsonParser.parseArray(raw));
                specialtiesJson = raw;
                specialtiesModified = specMod;
            } catch (Exception e) {
                System.err.println("Warning: Invalid specialties.json, keeping cached copy: " + e.getMessage());
            }
        }

        Path facPath = dataDir.resolve("facilities.json");
        long facMod = getModifiedTime(facPath);
        if (facMod != facilitiesModified) {
            String raw = readFile(facPath, "[]");
            try {
                facilitiesList = toMapList(JsonParser.parseArray(raw));
                facilitiesJson = raw;
                facilitiesModified = facMod;
            } catch (Exception e) {
                System.err.println("Warning: Invalid facilities.json, keeping cached copy: " + e.getMessage());
            }
        }

        Path panelsPath = dataDir.resolve("panels.json");
        long panMod = getModifiedTime(panelsPath);
        if (panMod != panelsModified) {
            String raw = readFile(panelsPath, "{}");
            try {
                panelsMap = JsonParser.parseObject(raw);
                panelsJson = raw;
                panelsModified = panMod;
            } catch (Exception e) {
                System.err.println("Warning: Invalid panels.json, keeping cached copy: " + e.getMessage());
            }
        }
    }

    private long getModifiedTime(Path path) {
        File f = path.toFile();
        return f.exists() ? f.lastModified() : 0L;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> toMapList(List<Object> raw) {
        List<Map<String, Object>> result = new ArrayList<>(raw.size());
        for (Object item : raw) {
            if (item instanceof Map) {
                result.add((Map<String, Object>) item);
            }
        }
        return Collections.unmodifiableList(result);
    }

    private String readFile(Path path, String fallback) {
        try {
            if (Files.exists(path)) {
                return Files.readString(path, StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            System.err.println("Notice: Could not read " + path + " - " + e.getMessage());
        }
        return fallback;
    }

    public synchronized String getHospitalInfoJson() {
        reloadJsonIfNeeded();
        return hospitalInfoJson;
    }

    public synchronized String getDoctorsJson() {
        reloadJsonIfNeeded();
        return doctorsJson;
    }

    public synchronized String getSpecialtiesJson() {
        reloadJsonIfNeeded();
        return specialtiesJson;
    }

    public synchronized String getFacilitiesJson() {
        reloadJsonIfNeeded();
        return facilitiesJson;
    }

    public synchronized String getPanelsJson() {
        reloadJsonIfNeeded();
        return panelsJson;
    }

    public synchronized List<Map<String, Object>> getDoctorsList() {
        reloadJsonIfNeeded();
        return doctorsList;
    }

    public synchronized List<Map<String, Object>> getSpecialtiesList() {
        reloadJsonIfNeeded();
        return specialtiesList;
    }

    public synchronized List<Map<String, Object>> getFacilitiesList() {
        reloadJsonIfNeeded();
        return facilitiesList;
    }

    public synchronized Map<String, Object> getHospitalInfoMap() {
        reloadJsonIfNeeded();
        return hospitalInfoMap;
    }

    public synchronized int getDoctorCount() {
        reloadJsonIfNeeded();
        return doctorsList.size();
    }

    public synchronized int getSpecialtyCount() {
        reloadJsonIfNeeded();
        return specialtiesList.size();
    }

    @SuppressWarnings("unchecked")
    public synchronized int getPanelCount() {
        reloadJsonIfNeeded();
        int total = 0;
        for (String key : new String[]{"tpa", "insurance", "corporate_govt"}) {
            Object val = panelsMap.get(key);
            if (val instanceof List) {
                total += ((List<Object>) val).size();
            }
        }
        return total;
    }

    public synchronized String getStatsJson() {
        reloadJsonIfNeeded();
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("doctors", getDoctorCount());
        stats.put("beds", 100);
        stats.put("surgeriesPerYear", 2500);
        stats.put("tpaPanels", getPanelCount());
        stats.put("departments", getSpecialtyCount());
        stats.put("emergencyHours", "24/7");
        stats.put("patientSatisfaction", "98%");
        return JsonParser.toJson(stats);
    }

    /**
     * Returns placeholder values derived dynamically from hospital_info.json and doctors/panels/specialties JSONs.
     */
    @SuppressWarnings("unchecked")
    public synchronized Map<String, String> getTemplatePlaceholders() {
        reloadJsonIfNeeded();
        Map<String, String> vars = new HashMap<>();

        String name = str(hospitalInfoMap.get("name"), "Shreya Hospital");
        String tagline = str(hospitalInfoMap.get("tagline"), "Best & Top Multi Speciality Hospital in Shalimar Garden, Ghaziabad");
        String accreditation = str(hospitalInfoMap.get("accreditation"), "NABH Accredited | CGHS Empanelled");
        String address = str(hospitalInfoMap.get("address"), "Plot No. 837, Shalimar Garden, Ext-I, Sahibabad, Ghaziabad, Uttar Pradesh \u2013 201005");
        String shortAddress = str(hospitalInfoMap.get("short_address"), "Shalimar Garden Ext-I, Ghaziabad");
        String landmark = str(hospitalInfoMap.get("landmark"), "Near Shiv Chowk & Jagadamba Mandir");
        String baseUrl = str(hospitalInfoMap.get("base_url"), "https://shreyahospital.com").replaceAll("/+$", "");
        String year = str(hospitalInfoMap.get("year"), String.valueOf(LocalDate.now().getYear()));
        String helpline = str(hospitalInfoMap.get("helpline"), "0120-4775450 to 54");
        String emergencyPhone = str(hospitalInfoMap.get("emergency_phone"), "0120-4775450");
        String appointmentMobile = str(hospitalInfoMap.get("appointment_mobile"), "+91-7838737363");
        String diagnosticsMobile = str(hospitalInfoMap.get("diagnostics_mobile"), "+91-7838353838");
        String whatsapp = str(hospitalInfoMap.get("whatsapp_number"), digitsOnly(appointmentMobile));
        String email = str(hospitalInfoMap.get("email"), "info@shreyahospital.com");
        String tpaEmail = str(hospitalInfoMap.get("tpa_email"), "tpa@shreyahospital.com");
        String opdHours = str(hospitalInfoMap.get("opd_hours"), "Monday \u2013 Saturday: 8:00 AM \u2013 9:00 PM | Sunday: On-Call & Emergency");
        String emergencyHours = str(hospitalInfoMap.get("emergency_hours"), "24 Hours x 365 Days Open");

        String phonesList = emergencyPhone;
        Object phonesObj = hospitalInfoMap.get("phones");
        if (phonesObj instanceof List && !((List<Object>) phonesObj).isEmpty()) {
            List<String> list = new ArrayList<>();
            for (Object p : (List<Object>) phonesObj) {
                if (p != null) list.add(String.valueOf(p));
            }
            phonesList = String.join(", ", list);
        }

        vars.put("hospital_name", name);
        vars.put("hospital_name_upper", name.toUpperCase(Locale.ENGLISH));
        vars.put("tagline", tagline);
        vars.put("accreditation", accreditation);
        vars.put("accreditation_dot", accreditation.replace("|", "\u2022").replace("  ", " "));
        vars.put("address", address);
        vars.put("short_address", shortAddress);
        vars.put("landmark", landmark);
        vars.put("base_url", baseUrl);
        vars.put("year", year);
        vars.put("phone", emergencyPhone);
        vars.put("phone_href", digitsOnly(emergencyPhone));
        vars.put("helpline", helpline);
        vars.put("phones_list", phonesList);
        vars.put("appointment_mobile", appointmentMobile);
        vars.put("appointment_mobile_href", telHref(appointmentMobile));
        vars.put("whatsapp_number", whatsapp);
        vars.put("diagnostics_mobile", diagnosticsMobile);
        vars.put("diagnostics_mobile_href", telHref(diagnosticsMobile));
        vars.put("email", email);
        vars.put("tpa_email", tpaEmail);
        vars.put("opd_hours", opdHours);
        vars.put("emergency_hours", emergencyHours);
        vars.put("about", str(hospitalInfoMap.get("about"), ""));
        vars.put("mission", str(hospitalInfoMap.get("mission"), ""));
        vars.put("vision", str(hospitalInfoMap.get("vision"), ""));
        vars.put("quality_policy", str(hospitalInfoMap.get("quality_policy"), ""));

        vars.put("doctor_count", String.valueOf(getDoctorCount()));
        vars.put("specialty_count", String.valueOf(getSpecialtyCount()));
        vars.put("panel_count", String.valueOf(getPanelCount()));
        return vars;
    }

    /**
     * Validates whether a given doctor is available on the requested date and time slot.
     * Returns null if valid, or a human-readable error message if invalid.
     */
    @SuppressWarnings("unchecked")
    public synchronized String validateDoctorAvailability(String doctorId, LocalDate date, String timeSlot) {
        reloadJsonIfNeeded();
        if (doctorId == null || doctorId.trim().isEmpty() || "Any Available Specialist".equalsIgnoreCase(doctorId.trim())) {
            // Even for Any Available Specialist, hospital routine OPD is Monday-Saturday
            if (date.getDayOfWeek() == DayOfWeek.SUNDAY) {
                return "Routine OPD consultations are closed on Sundays. Please select Monday to Saturday (for emergencies, call "
                    + str(hospitalInfoMap.get("emergency_phone"), "0120-4775450") + ").";
            }
            return null;
        }

        Map<String, Object> doctor = findDoctorById(doctorId.trim());
        if (doctor == null) {
            return "Selected doctor could not be found. Please choose a valid doctor.";
        }

        String docName = str(doctor.get("name"), doctorId);
        String requestedDay = date.getDayOfWeek().name(); // e.g. MONDAY

        Object daysObj = doctor.get("available_days");
        if (daysObj instanceof List) {
            List<Object> daysList = (List<Object>) daysObj;
            boolean dayAllowed = false;
            for (Object d : daysList) {
                if (requestedDay.equalsIgnoreCase(String.valueOf(d).trim())) {
                    dayAllowed = true;
                    break;
                }
            }
            if (!dayAllowed) {
                String readableDay = date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
                String docDays = str(doctor.get("days"), "scheduled OPD days");
                return docName + " is not available on " + readableDay + ". Available days: " + docDays + ".";
            }
        }

        String slotKey = normalizeSlotKey(timeSlot);
        if (slotKey == null) {
            return "Please select a valid consultation time slot (Morning, Afternoon, or Evening).";
        }

        Object slotsObj = doctor.get("available_slots");
        if (slotsObj instanceof List) {
            List<Object> slotsList = (List<Object>) slotsObj;
            boolean slotAllowed = false;
            for (Object s : slotsList) {
                if (slotKey.equalsIgnoreCase(String.valueOf(s).trim())) {
                    slotAllowed = true;
                    break;
                }
            }
            if (!slotAllowed) {
                String timings = str(doctor.get("consultation_time"), "listed OPD timings");
                return docName + " is not available in the " + capitalize(slotKey) + " slot. OPD Timings: " + timings + ".";
            }
        }

        return null;
    }

    public synchronized Map<String, Object> findDoctorById(String doctorId) {
        reloadJsonIfNeeded();
        for (Map<String, Object> doc : doctorsList) {
            if (doctorId.equals(str(doc.get("id"), ""))) {
                return doc;
            }
        }
        return null;
    }

    public synchronized boolean isKnownSpecialty(String specialtyId) {
        reloadJsonIfNeeded();
        if (specialtyId == null || specialtyId.trim().isEmpty()) return false;
        for (Map<String, Object> spec : specialtiesList) {
            if (specialtyId.trim().equals(str(spec.get("id"), ""))) {
                return true;
            }
        }
        return false;
    }

    public static String normalizeSlotKey(String timeSlot) {
        if (timeSlot == null) return null;
        String lower = timeSlot.toLowerCase(Locale.ENGLISH);
        if (lower.contains("morning")) return "morning";
        if (lower.contains("afternoon")) return "afternoon";
        if (lower.contains("evening")) return "evening";
        return null;
    }

    public synchronized String bookAppointment(String patientName, String phone, String email,
                                                String genderAge, String doctorId, String specialty,
                                                String date, String timeSlot, String notes) {
        reloadJsonIfNeeded();
        ensurePrivateDir();
        reloadLogsIfNeeded(false);

        String token = nextToken("SHR", true);

        Map<String, Object> recordMap = new LinkedHashMap<>();
        recordMap.put("token", token);
        recordMap.put("patientName", patientName);
        recordMap.put("phone", phone);
        recordMap.put("email", email == null ? "" : email);
        recordMap.put("genderAge", genderAge == null ? "" : genderAge);
        recordMap.put("doctorId", doctorId);
        recordMap.put("specialty", specialty);
        recordMap.put("date", date);
        recordMap.put("timeSlot", timeSlot);
        recordMap.put("notes", notes == null ? "" : notes);
        recordMap.put("status", "CONFIRMED");
        recordMap.put("createdAt", LocalDateTime.now().toString());

        String record = JsonParser.toJson(recordMap);
        Path logPath = privateDir.resolve("appointments.log");
        appendRecord(logPath, record);
        appointments.add(recordMap);
        appointmentsLogModified = getModifiedTime(logPath);

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("success", true);
        resp.put("token", token);
        resp.put("message", "OPD Appointment confirmed successfully!");
        resp.put("helpline", str(hospitalInfoMap.get("emergency_phone"), "0120-4775450"));
        resp.put("whatsappHelpline", str(hospitalInfoMap.get("appointment_mobile"), "+91-7838737363"));
        resp.put("whatsappNumber", str(hospitalInfoMap.get("whatsapp_number"), "917838737363"));
        return JsonParser.toJson(resp);
    }

    public synchronized String saveContact(String name, String phone, String email, String subject, String message) {
        reloadJsonIfNeeded();
        ensurePrivateDir();
        reloadLogsIfNeeded(false);

        String inquiryId = nextToken("INQ", false);

        Map<String, Object> recordMap = new LinkedHashMap<>();
        recordMap.put("inquiryId", inquiryId);
        recordMap.put("name", name);
        recordMap.put("phone", phone);
        recordMap.put("email", email == null ? "" : email);
        recordMap.put("subject", subject);
        recordMap.put("message", message);
        recordMap.put("createdAt", LocalDateTime.now().toString());

        String record = JsonParser.toJson(recordMap);
        Path logPath = privateDir.resolve("inquiries.log");
        appendRecord(logPath, record);
        inquiries.add(recordMap);
        inquiriesLogModified = getModifiedTime(logPath);

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("success", true);
        resp.put("inquiryId", inquiryId);
        resp.put("message", "Your message has been received. Our team will contact you shortly.");
        resp.put("helpline", str(hospitalInfoMap.get("emergency_phone"), "0120-4775450"));
        return JsonParser.toJson(resp);
    }

    public synchronized List<Map<String, Object>> getAppointments() {
        reloadLogsIfNeeded(false);
        return new ArrayList<>(appointments);
    }

    public synchronized List<Map<String, Object>> getInquiries() {
        reloadLogsIfNeeded(false);
        return new ArrayList<>(inquiries);
    }

    public synchronized boolean updateAppointmentStatus(String token, String newStatus) {
        if (token == null || newStatus == null) return false;
        String normalizedStatus = newStatus.trim().toUpperCase(Locale.ENGLISH);
        if (!ALLOWED_STATUSES.contains(normalizedStatus)) {
            return false;
        }

        reloadLogsIfNeeded(false);
        boolean updated = false;
        for (Map<String, Object> appt : appointments) {
            if (token.trim().equals(str(appt.get("token"), ""))) {
                appt.put("status", normalizedStatus);
                appt.put("updatedAt", LocalDateTime.now().toString());
                updated = true;
                break;
            }
        }
        if (updated) {
            rewriteLog(privateDir.resolve("appointments.log"), appointments);
            appointmentsLogModified = getModifiedTime(privateDir.resolve("appointments.log"));
        }
        return updated;
    }

    public synchronized boolean deleteAppointment(String token) {
        if (token == null || token.trim().isEmpty()) return false;
        reloadLogsIfNeeded(false);
        boolean removed = appointments.removeIf(appt -> token.trim().equalsIgnoreCase(str(appt.get("token"), "")));
        if (removed) {
            rewriteLog(privateDir.resolve("appointments.log"), appointments);
            appointmentsLogModified = getModifiedTime(privateDir.resolve("appointments.log"));
        }
        return removed;
    }

    public synchronized boolean deleteInquiry(String inquiryId) {
        if (inquiryId == null || inquiryId.trim().isEmpty()) return false;
        reloadLogsIfNeeded(false);
        boolean removed = inquiries.removeIf(inq -> inquiryId.trim().equalsIgnoreCase(str(inq.get("inquiryId"), "")));
        if (removed) {
            rewriteLog(privateDir.resolve("inquiries.log"), inquiries);
            inquiriesLogModified = getModifiedTime(privateDir.resolve("inquiries.log"));
        }
        return removed;
    }

    /**
     * Reads admin username and password from environment variables (optional override) or private/admin.properties.
     */
    public synchronized String[] getAdminCredentials() {
        String envUser = System.getenv("SHREYA_ADMIN_USER");
        String envPass = System.getenv("SHREYA_ADMIN_PASSWORD");
        if (envPass != null && !envPass.isEmpty()) {
            return new String[]{
                (envUser != null && !envUser.isEmpty()) ? envUser : "admin",
                envPass
            };
        }

        Properties props = new Properties();
        Path propsPath = privateDir.resolve("admin.properties");
        if (Files.exists(propsPath)) {
            try (FileInputStream fis = new FileInputStream(propsPath.toFile())) {
                props.load(fis);
            } catch (IOException e) {
                System.err.println("Could not read admin.properties: " + e.getMessage());
            }
        }
        String user = props.getProperty("admin.username", "admin").trim();
        String pass = props.getProperty("admin.password", "").trim();
        return new String[]{user, pass};
    }

    private String nextToken(String prefix, boolean isAppointment) {
        LocalDate today = LocalDate.now();
        if (!today.equals(tokenCounterDate)) {
            tokenCounterDate = today;
            appointmentCounter = 0;
            inquiryCounter = 0;
        }
        String datePart = today.format(TOKEN_DATE_FMT);
        int nextSeq;
        if (isAppointment) {
            appointmentCounter++;
            nextSeq = appointmentCounter;
        } else {
            inquiryCounter++;
            nextSeq = inquiryCounter;
        }
        return String.format("%s-%s-%04d", prefix, datePart, nextSeq);
    }

    private void reloadLogsIfNeeded(boolean force) {
        Path apptPath = privateDir.resolve("appointments.log");
        long apptMod = getModifiedTime(apptPath);
        if (force || apptMod != appointmentsLogModified) {
            appointments.clear();
            readLogLines(apptPath, appointments);
            appointmentsLogModified = apptMod;
            syncCounterFromRecords(appointments, "token", "SHR", true);
        }

        Path inqPath = privateDir.resolve("inquiries.log");
        long inqMod = getModifiedTime(inqPath);
        if (force || inqMod != inquiriesLogModified) {
            inquiries.clear();
            readLogLines(inqPath, inquiries);
            inquiriesLogModified = inqMod;
            syncCounterFromRecords(inquiries, "inquiryId", "INQ", false);
        }
    }

    private void syncCounterFromRecords(List<Map<String, Object>> records, String key, String prefix, boolean isAppointment) {
        LocalDate today = LocalDate.now();
        if (!today.equals(tokenCounterDate)) {
            tokenCounterDate = today;
            appointmentCounter = 0;
            inquiryCounter = 0;
        }
        String expectedPrefix = prefix + "-" + today.format(TOKEN_DATE_FMT) + "-";
        int maxSeq = isAppointment ? appointmentCounter : inquiryCounter;

        for (Map<String, Object> rec : records) {
            String tok = str(rec.get(key), "");
            if (tok.startsWith(expectedPrefix)) {
                try {
                    int seq = Integer.parseInt(tok.substring(expectedPrefix.length()));
                    if (seq > maxSeq) maxSeq = seq;
                } catch (NumberFormatException ignored) {}
            }
        }
        if (isAppointment) {
            appointmentCounter = maxSeq;
        } else {
            inquiryCounter = maxSeq;
        }
    }

    private void readLogLines(Path path, List<Map<String, Object>> dest) {
        if (!Files.exists(path)) return;
        try {
            List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
            for (String line : lines) {
                String trimmed = line.trim();
                if (trimmed.isEmpty()) continue;
                try {
                    dest.add(JsonParser.parseObject(trimmed));
                } catch (Exception e) {
                    System.err.println("Notice: Skipping malformed log line in " + path.getFileName());
                }
            }
        } catch (IOException e) {
            System.err.println("Could not read log " + path + ": " + e.getMessage());
        }
    }

    private void appendRecord(Path path, String record) {
        try {
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }
            Files.writeString(path, record + System.lineSeparator(), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("Could not log to " + path + ": " + e.getMessage());
        }
    }

    private void rewriteLog(Path path, List<Map<String, Object>> records) {
        try {
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }
            StringBuilder sb = new StringBuilder();
            for (Map<String, Object> rec : records) {
                sb.append(JsonParser.toJson(rec)).append(System.lineSeparator());
            }
            Path tmp = path.resolveSibling(path.getFileName().toString() + ".tmp");
            Files.writeString(tmp, sb.toString(), StandardCharsets.UTF_8);
            try {
                Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicUnsupported) {
                Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            System.err.println("Could not update log " + path + ": " + e.getMessage());
        }
    }

    private static String str(Object obj, String fallback) {
        if (obj == null) return fallback;
        String s = String.valueOf(obj);
        return s.isEmpty() ? fallback : s;
    }

    private static String digitsOnly(String value) {
        if (value == null) return "";
        return value.replaceAll("[^0-9]", "");
    }

    private static String telHref(String value) {
        if (value == null) return "";
        return value.trim().replaceAll("[^0-9+]", "");
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return "";
        return Character.toUpperCase(s.charAt(0)) + s.substring(1).toLowerCase(Locale.ENGLISH);
    }

    private String getDefaultHospitalInfo() {
        return "{\"name\":\"Shreya Hospital\",\"address\":\"Plot No. 837, Shalimar Garden, Ext-I, Sahibabad, Ghaziabad, UP 201005\",\"helpline\":\"0120-4775450 to 54\",\"emergency_phone\":\"0120-4775450\",\"appointment_mobile\":\"+91-7838737363\",\"diagnostics_mobile\":\"+91-7838353838\",\"email\":\"info@shreyahospital.com\",\"tpa_email\":\"tpa@shreyahospital.com\"}";
    }
}
