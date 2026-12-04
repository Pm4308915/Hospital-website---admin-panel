package com.shreya.hospital.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shreya.hospital.entity.*;
import com.shreya.hospital.repository.*;
import com.shreya.hospital.service.SlugUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.*;

@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final PasswordEncoder passwordEncoder;

    private final AdminUserRepository adminUserRepository;
    private final DepartmentRepository departmentRepository;
    private final SpecialtyRepository specialtyRepository;
    private final DoctorRepository doctorRepository;
    private final HospitalServiceRepository serviceRepository;
    private final FacilityRepository facilityRepository;
    private final InsurancePanelRepository panelRepository;
    private final HospitalSettingRepository settingRepository;
    private final HomepageSectionRepository homepageRepository;
    private final TestimonialRepository testimonialRepository;
    private final GalleryImageRepository galleryRepository;
    private final WebsitePageRepository pageRepository;
    private final SeoSettingRepository seoRepository;
    private final AppointmentRepository appointmentRepository;
    private final InquiryRepository inquiryRepository;

    public DataSeeder(AppProperties appProperties,
                      ObjectMapper objectMapper,
                      PasswordEncoder passwordEncoder,
                      AdminUserRepository adminUserRepository,
                      DepartmentRepository departmentRepository,
                      SpecialtyRepository specialtyRepository,
                      DoctorRepository doctorRepository,
                      HospitalServiceRepository serviceRepository,
                      FacilityRepository facilityRepository,
                      InsurancePanelRepository panelRepository,
                      HospitalSettingRepository settingRepository,
                      HomepageSectionRepository homepageRepository,
                      TestimonialRepository testimonialRepository,
                      GalleryImageRepository galleryRepository,
                      WebsitePageRepository pageRepository,
                      SeoSettingRepository seoRepository,
                      AppointmentRepository appointmentRepository,
                      InquiryRepository inquiryRepository) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
        this.passwordEncoder = passwordEncoder;
        this.adminUserRepository = adminUserRepository;
        this.departmentRepository = departmentRepository;
        this.specialtyRepository = specialtyRepository;
        this.doctorRepository = doctorRepository;
        this.serviceRepository = serviceRepository;
        this.facilityRepository = facilityRepository;
        this.panelRepository = panelRepository;
        this.settingRepository = settingRepository;
        this.homepageRepository = homepageRepository;
        this.testimonialRepository = testimonialRepository;
        this.galleryRepository = galleryRepository;
        this.pageRepository = pageRepository;
        this.seoRepository = seoRepository;
        this.appointmentRepository = appointmentRepository;
        this.inquiryRepository = inquiryRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedInitialAdmin();
        Path dataDir = Paths.get(appProperties.getSeed().getWebDataDir()).toAbsolutePath().normalize();
        Path privateDir = Paths.get(appProperties.getSeed().getPrivateDir()).toAbsolutePath().normalize();

        seedHospitalSettings(dataDir);
        seedSpecialtiesAndDepartments(dataDir);
        seedDoctors(dataDir);
        seedFacilities(dataDir);
        seedServices();
        seedPanels(dataDir);
        seedHomepageSections();
        seedTestimonials();
        seedGallery();
        seedWebsitePages();
        seedSeoSettings();
        seedExistingAppointmentsAndInquiries(privateDir);
    }

    private void seedInitialAdmin() {
        String initPass = appProperties.getSeed().getInitAdminPassword();
        if (initPass == null || initPass.isBlank()) {
            if (adminUserRepository.count() == 0) {
                log.warn("No admin_users found and SHREYA_INIT_ADMIN_PASSWORD is not set. " +
                         "Set SHREYA_INIT_ADMIN_PASSWORD in .env to bootstrap the initial SUPER_ADMIN account.");
            }
            return;
        }
        String username = appProperties.getSeed().getInitAdminUser();
        if (username == null || username.isBlank()) username = "admin";
        String email = appProperties.getSeed().getInitAdminEmail();
        if (email == null || email.isBlank()) email = "admin@shreyahospital.com";

        final String finalUser = username.trim();
        final String finalEmail = email.trim();
        AdminUser admin = adminUserRepository.findByUsernameIgnoreCase(finalUser).orElseGet(() -> {
            AdminUser u = new AdminUser();
            u.setUsername(finalUser);
            u.setEmail(finalEmail);
            u.setFullName("Hospital Super Administrator");
            u.setRole(AdminRole.SUPER_ADMIN);
            u.setActive(true);
            return u;
        });
        admin.setPasswordHash(passwordEncoder.encode(initPass));
        admin.setActive(true);
        adminUserRepository.save(admin);
        log.info("Synchronized SUPER_ADMIN account '{}' from environment configuration.", finalUser);
    }

    private void seedHospitalSettings(Path dataDir) {
        if (settingRepository.count() > 0) return;
        Path infoPath = dataDir.resolve("hospital_info.json");
        Map<String, Object> json = new LinkedHashMap<>();
        if (Files.exists(infoPath)) {
            try {
                json = objectMapper.readValue(Files.readString(infoPath, StandardCharsets.UTF_8),
                        new TypeReference<Map<String, Object>>() {});
            } catch (Exception e) {
                log.warn("Could not parse hospital_info.json: {}", e.getMessage());
            }
        }

        Map<String, String> defaults = new LinkedHashMap<>();
        defaults.put("name", str(json.get("name"), "Shreya Hospital"));
        defaults.put("tagline", str(json.get("tagline"), "Best & Top Multi Speciality Hospital in Shalimar Garden, Ghaziabad"));
        defaults.put("accreditation", str(json.get("accreditation"), "NABH Accredited | CGHS Empanelled"));
        defaults.put("logo_url", "images/cropped-shreya-192x192.png");
        defaults.put("address", str(json.get("address"), "Plot No. 837, Shalimar Garden, Ext-I, Sahibabad, Ghaziabad, Uttar Pradesh - 201005"));
        defaults.put("short_address", str(json.get("short_address"), "Shalimar Garden Ext-I, Ghaziabad"));
        defaults.put("landmark", str(json.get("landmark"), "Near Shiv Chowk & Jagadamba Mandir"));
        defaults.put("base_url", str(json.get("base_url"), "http://localhost:8080"));
        defaults.put("helpline", str(json.get("helpline"), "0120-4775450 to 54"));
        defaults.put("emergency_phone", str(json.get("emergency_phone"), "0120-4775450"));
        defaults.put("appointment_mobile", str(json.get("appointment_mobile"), "+91-7838737363"));
        defaults.put("diagnostics_mobile", str(json.get("diagnostics_mobile"), "+91-7838353838"));
        defaults.put("whatsapp_number", str(json.get("whatsapp_number"), "917838737363"));
        defaults.put("email", str(json.get("email"), "info@shreyahospital.com"));
        defaults.put("tpa_email", str(json.get("tpa_email"), "tpa@shreyahospital.com"));
        defaults.put("opd_hours", str(json.get("opd_hours"), "Monday - Saturday: 8:00 AM - 9:00 PM | Sunday: On-Call & Emergency"));
        defaults.put("emergency_hours", str(json.get("emergency_hours"), "24 Hours x 365 Days Open"));
        defaults.put("about", str(json.get("about"), "Shreya Hospital is a premier NABH-accredited multispeciality hospital in Shalimar Garden, Ghaziabad."));
        defaults.put("mission", str(json.get("mission"), ""));
        defaults.put("vision", str(json.get("vision"), ""));
        defaults.put("quality_policy", str(json.get("quality_policy"), ""));
        defaults.put("history", "Established in 2010 in Shalimar Garden, Ghaziabad, Shreya Hospital has grown into a trusted 100-bed NABH-accredited multi-speciality healthcare center.");
        defaults.put("google_maps_url", "https://www.google.com/maps?q=Shreya+Hospital+Shalimar+Garden+Ghaziabad&output=embed");
        defaults.put("facebook_url", "https://facebook.com");
        defaults.put("youtube_url", "https://youtube.com");
        defaults.put("instagram_url", "");
        defaults.put("footer_text", "Shreya Hospital, Ghaziabad. All Rights Reserved. (NABH Accredited).");
        defaults.put("theme_primary_color", "#0f4c81");
        defaults.put("theme_accent_color", "#0d9488");

        for (Map.Entry<String, String> entry : defaults.entrySet()) {
            HospitalSetting s = new HospitalSetting();
            s.setSettingKey(entry.getKey());
            s.setSettingValue(entry.getValue());
            s.setSettingGroup(entry.getKey().startsWith("theme_") ? "THEME" : "GENERAL");
            settingRepository.save(s);
        }
        log.info("Seeded {} hospital settings.", defaults.size());
    }

    @SuppressWarnings("unchecked")
    private void seedSpecialtiesAndDepartments(Path dataDir) {
        if (specialtyRepository.count() > 0) return;
        Path specPath = dataDir.resolve("specialties.json");
        if (!Files.exists(specPath)) return;

        try {
            List<Map<String, Object>> list = objectMapper.readValue(Files.readString(specPath, StandardCharsets.UTF_8),
                    new TypeReference<List<Map<String, Object>>>() {});
            int order = 1;
            for (Map<String, Object> item : list) {
                String slug = SlugUtil.toSlug(str(item.get("id"), str(item.get("name"), "spec")), "spec");
                String name = str(item.get("name"), slug);

                Specialty s = new Specialty();
                s.setSlug(slug);
                s.setName(name);
                s.setIcon(str(item.get("icon"), "fa-stethoscope"));
                s.setImageUrl(str(item.get("image"), ""));
                s.setBadge(str(item.get("badge"), ""));
                s.setShortDescription(str(item.get("summary"), ""));
                s.setDetailedDescription(str(item.get("summary"), ""));
                Object procs = item.get("procedures");
                if (procs instanceof List) {
                    List<String> procStrings = ((List<Object>) procs).stream().map(String::valueOf).toList();
                    s.setProceduresJson(SlugUtil.toJsonList(procStrings));
                } else {
                    s.setProceduresJson("[]");
                }
                s.setOpdAvailable(!Boolean.FALSE.equals(item.get("opd_available")));
                s.setFeatured(Boolean.TRUE.equals(item.get("featured")));
                s.setActive(true);
                s.setDisplayOrder(order);
                specialtyRepository.save(s);

                if (departmentRepository.findBySlug(slug).isEmpty()) {
                    Department dept = new Department();
                    dept.setSlug(slug);
                    dept.setName(name);
                    dept.setDescription(str(item.get("summary"), ""));
                    dept.setActive(true);
                    dept.setDisplayOrder(order);
                    departmentRepository.save(dept);
                }
                order++;
            }
            log.info("Migrated {} specialties and departments from specialties.json.", order - 1);
        } catch (Exception e) {
            log.error("Failed to seed specialties: {}", e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private void seedDoctors(Path dataDir) {
        if (doctorRepository.count() > 0) return;
        Path docsPath = dataDir.resolve("doctors.json");
        if (!Files.exists(docsPath)) return;

        try {
            List<Map<String, Object>> list = objectMapper.readValue(Files.readString(docsPath, StandardCharsets.UTF_8),
                    new TypeReference<List<Map<String, Object>>>() {});
            int order = 1;
            for (Map<String, Object> item : list) {
                String slug = SlugUtil.toSlug(str(item.get("id"), str(item.get("name"), "dr")), "dr");
                String specSlug = str(item.get("specialty_id"), "");
                Specialty spec = specSlug.isEmpty() ? null : specialtyRepository.findBySlug(specSlug).orElse(null);
                Department dept = specSlug.isEmpty() ? null : departmentRepository.findBySlug(specSlug).orElse(null);

                Doctor d = new Doctor();
                d.setSlug(slug);
                d.setFullName(str(item.get("name"), "Doctor"));
                d.setQualification(str(item.get("qualification"), "MBBS"));
                d.setDepartmentName(str(item.get("department"), spec != null ? spec.getName() : "General OPD"));
                d.setSpecialization(spec != null ? spec.getName() : d.getDepartmentName());
                d.setSpecialty(spec);
                d.setDepartment(dept);
                d.setDesignation(str(item.get("designation"), "Consultant"));
                d.setExperience(str(item.get("experience"), ""));
                d.setRegNo(str(item.get("reg_no"), ""));
                d.setConsultationHours(str(item.get("consultation_time"), ""));
                d.setConsultationDays(str(item.get("days"), "Monday to Saturday"));
                d.setAvailableDaysJson(toJsonStrList(item.get("available_days")));
                d.setAvailableSlotsJson(toJsonStrList(item.get("available_slots")));
                d.setPhotoUrl(str(item.get("photo"), ""));
                d.setShortDescription(str(item.get("bio"), ""));
                d.setFullBiography(str(item.get("bio"), ""));
                d.setFeatured(Boolean.TRUE.equals(item.get("featured")));
                d.setActive(true);
                d.setDisplayOrder(order++);
                doctorRepository.save(d);
            }
            log.info("Migrated {} doctors from doctors.json.", order - 1);
        } catch (Exception e) {
            log.error("Failed to seed doctors: {}", e.getMessage());
        }
    }

    private void seedFacilities(Path dataDir) {
        if (facilityRepository.count() > 0) return;
        Path facPath = dataDir.resolve("facilities.json");
        if (!Files.exists(facPath)) return;

        try {
            List<Map<String, Object>> list = objectMapper.readValue(Files.readString(facPath, StandardCharsets.UTF_8),
                    new TypeReference<List<Map<String, Object>>>() {});
            int order = 1;
            for (Map<String, Object> item : list) {
                String title = str(item.get("title"), "Facility " + order);
                Facility f = new Facility();
                f.setSlug(SlugUtil.toSlug(title, "fac"));
                f.setTitle(title);
                f.setDescription(str(item.get("desc"), ""));
                f.setImageUrl(str(item.get("image"), ""));
                f.setHighlight(str(item.get("highlight"), ""));
                f.setFeatured(Boolean.TRUE.equals(item.get("featured")));
                f.setActive(true);
                f.setDisplayOrder(order++);
                facilityRepository.save(f);
            }
            log.info("Migrated {} facilities from facilities.json.", order - 1);
        } catch (Exception e) {
            log.error("Failed to seed facilities: {}", e.getMessage());
        }
    }

    private void seedServices() {
        if (serviceRepository.count() > 0) return;
        List<Object[]> defaults = List.of(
            new Object[]{"24x7 Emergency & Trauma Care", "Immediate triage, resuscitation, and trauma response round the clock.", "images/emergency-department_0.jpg", "fa-truck-medical", true},
            new Object[]{"Specialist OPD Consultations", "Outpatient consultations across Orthopaedics, Cardiology, Gynaecology, Paediatrics, ENT, Dental, Medicine, and Surgery.", "images/General-Medicine-Doctors-in-ghaziabad-1.png", "fa-user-doctor", true},
            new Object[]{"Modular Operation Theatres", "HEPA-filtered laminar airflow surgical suites for joint replacement, laparoscopic, and general surgeries.", "images/Operation-theaters.jpg", "fa-syringe", true},
            new Object[]{"24x7 Diagnostics & Pathology", "Multi-slice CT Scan, Ultrasound Colour Doppler, Digital X-Ray, 2D Echo, and automated lab testing.", "images/pathology-lab-test.png", "fa-microscope", true},
            new Object[]{"Cashless TPA & Insurance Desk", "Dedicated insurance desk supporting CGHS, Ayushman Bharat, ECHS, and 40+ TPA & insurance panels.", "images/panel.png", "fa-shield-halved", true}
        );
        int order = 1;
        for (Object[] row : defaults) {
            HospitalServiceItem s = new HospitalServiceItem();
            s.setTitle((String) row[0]);
            s.setSlug(SlugUtil.toSlug((String) row[0], "svc"));
            s.setShortDescription((String) row[1]);
            s.setDetailedDescription((String) row[1]);
            s.setImageUrl((String) row[2]);
            s.setIcon((String) row[3]);
            s.setFeatured((Boolean) row[4]);
            s.setActive(true);
            s.setDisplayOrder(order++);
            serviceRepository.save(s);
        }
    }

    @SuppressWarnings("unchecked")
    private void seedPanels(Path dataDir) {
        if (panelRepository.count() > 0) return;
        Path panelsPath = dataDir.resolve("panels.json");
        if (!Files.exists(panelsPath)) return;

        try {
            Map<String, Object> map = objectMapper.readValue(Files.readString(panelsPath, StandardCharsets.UTF_8),
                    new TypeReference<Map<String, Object>>() {});
            int count = 0;
            count += savePanelCategory((List<Object>) map.get("tpa"), "TPA");
            count += savePanelCategory((List<Object>) map.get("insurance"), "INSURANCE");
            count += savePanelCategory((List<Object>) map.get("corporate_govt"), "CORPORATE_GOVT");
            log.info("Migrated {} insurance/TPA panels from panels.json.", count);
        } catch (Exception e) {
            log.error("Failed to seed panels: {}", e.getMessage());
        }
    }

    private int savePanelCategory(List<Object> items, String category) {
        if (items == null) return 0;
        int order = 1;
        for (Object obj : items) {
            if (obj == null) continue;
            InsurancePanel p = new InsurancePanel();
            p.setName(String.valueOf(obj).trim());
            p.setCategory(category);
            p.setActive(true);
            p.setDisplayOrder(order++);
            panelRepository.save(p);
        }
        return order - 1;
    }

    private void seedHomepageSections() {
        if (homepageRepository.count() > 0) return;
        HomepageSection hero = new HomepageSection();
        hero.setSectionKey("hero");
        hero.setTitle("World-Class Healthcare with a Humane Touch in Ghaziabad");
        hero.setSubtitle("Trusted Multispeciality Care Since 2010");
        hero.setDescription("NABH-accredited multi-speciality hospital with specialist consultants, 24x7 emergency & trauma response, advanced modular OTs, and complete cashless facilities across leading insurance, TPA, and government panels.");
        hero.setCtaText("Book OPD Appointment");
        hero.setCtaLink("appointment");
        hero.setCtaSecondaryText("Find a Doctor");
        hero.setCtaSecondaryLink("doctors");
        hero.setImageUrl("images/our-hospital.png");
        hero.setActive(true);
        hero.setDisplayOrder(1);
        homepageRepository.save(hero);

        HomepageSection announcement = new HomepageSection();
        announcement.setSectionKey("announcement");
        announcement.setTitle("24x7 Emergency, ICU & Cashless TPA Desk Open");
        announcement.setSubtitle("NABH Accredited • CGHS & Ayushman Bharat Empanelled");
        announcement.setDescription("Walk-in emergency care, ambulance dispatch, and online OPD appointment booking available.");
        announcement.setCtaText("Book Now");
        announcement.setCtaLink("appointment");
        announcement.setActive(true);
        announcement.setDisplayOrder(2);
        homepageRepository.save(announcement);

        HomepageSection stats = new HomepageSection();
        stats.setSectionKey("stats");
        stats.setTitle("Clinical Excellence by the Numbers");
        stats.setExtraJson("{\"beds\":100,\"surgeriesPerYear\":2500,\"emergencyHours\":\"24/7\",\"patientSatisfaction\":\"98%\"}");
        stats.setActive(true);
        stats.setDisplayOrder(3);
        homepageRepository.save(stats);
    }

    private void seedTestimonials() {
        if (testimonialRepository.count() > 0) return;
        Testimonial t1 = new Testimonial();
        t1.setPatientName("Rajesh Kumar");
        t1.setTreatmentOrDepartment("Orthopaedics & Joint Replacement");
        t1.setRating(5);
        t1.setQuote("Very supportive doctors and clean wards. My father's knee surgery and recovery were handled with great care and transparency.");
        t1.setFeatured(true);
        t1.setActive(true);
        t1.setDisplayOrder(1);
        testimonialRepository.save(t1);

        Testimonial t2 = new Testimonial();
        t2.setPatientName("Sunita Verma");
        t2.setTreatmentOrDepartment("Obstetrics & Gynaecology");
        t2.setRating(5);
        t2.setQuote("We are grateful to the gynaecology and nursing team for their attentive maternity care and smooth cashless TPA processing.");
        t2.setFeatured(true);
        t2.setActive(true);
        t2.setDisplayOrder(2);
        testimonialRepository.save(t2);
    }

    private void seedGallery() {
        if (galleryRepository.count() > 0) return;
        List<String[]> items = List.of(
            new String[]{"Shreya Hospital Building", "Our NABH-accredited hospital campus in Shalimar Garden, Ghaziabad.", "Campus", "images/our-hospital.png"},
            new String[]{"Modular Operation Theatre", "Laminar airflow surgical suite with HEPA filtration.", "Infrastructure", "images/Operation-theaters.jpg"},
            new String[]{"Intensive Care Unit (ICU)", "24x7 critical care monitoring with modern ventilators.", "Critical Care", "images/ICU.jpg"},
            new String[]{"Multi-Slice CT Scan", "High-resolution diagnostic imaging facility.", "Diagnostics", "images/CT-Scan.jpg"},
            new String[]{"24x7 Emergency & Trauma", "Round-the-clock emergency triage and trauma response.", "Emergency", "images/Trauma-Centre.jpg"},
            new String[]{"24x7 Advanced Ambulance", "Life-support equipped patient transport across Delhi-NCR.", "Emergency", "images/Ambulance.jpg"}
        );
        int order = 1;
        for (String[] row : items) {
            GalleryImage g = new GalleryImage();
            g.setTitle(row[0]);
            g.setDescription(row[1]);
            g.setCategory(row[2]);
            g.setImageUrl(row[3]);
            g.setActive(true);
            g.setDisplayOrder(order++);
            galleryRepository.save(g);
        }
    }

    private void seedWebsitePages() {
        if (pageRepository.count() > 0) return;
        WebsitePage about = new WebsitePage();
        about.setSlug("about");
        about.setTitle("About Shreya Hospital");
        about.setSubtitle("NABH Accredited & CGHS Empanelled Multi-Speciality Hospital in Shalimar Garden, Ghaziabad");
        about.setContentHtml("<p>Shreya Hospital, a premier NABH-accredited multispeciality hospital in Shalimar Garden, Ghaziabad, offers clinical care at par with global excellence. Equipped with cutting-edge technology, modern modular operation theatres, intensive care monitoring, and advanced 24x7 diagnostics, Shreya Hospital brings together experienced specialist doctors providing expert, humane, and cost-effective treatment round-the-clock.</p>");
        about.setPublished(true);
        about.setSystemPage(true);
        pageRepository.save(about);

        WebsitePage privacy = new WebsitePage();
        privacy.setSlug("privacy");
        privacy.setTitle("Privacy Policy");
        privacy.setSubtitle("How Shreya Hospital protects patient and visitor information");
        privacy.setContentHtml("<p>Shreya Hospital respects your privacy. Personal details submitted through our online OPD appointment booking or inquiry forms are used strictly for scheduling consultations and responding to patient requests. We do not sell or share patient contact information with unauthorized third parties.</p>");
        privacy.setPublished(true);
        privacy.setSystemPage(true);
        pageRepository.save(privacy);

        WebsitePage terms = new WebsitePage();
        terms.setSlug("terms");
        terms.setTitle("Terms & Conditions");
        terms.setSubtitle("Website usage terms and appointment guidelines");
        terms.setContentHtml("<p>Online OPD appointment bookings are subject to specialist doctor availability and emergency clinical priorities. For medical emergencies, please visit our 24x7 Emergency & Trauma Center directly or call our emergency helpline.</p>");
        terms.setPublished(true);
        terms.setSystemPage(true);
        pageRepository.save(terms);
    }

    private void seedSeoSettings() {
        if (seoRepository.count() > 0) return;
        List<String[]> pages = List.of(
            new String[]{"home", "Shreya Hospital Ghaziabad | Best Multi Speciality Hospital in Shalimar Garden", "NABH Accredited & CGHS Empanelled Multi-Speciality Hospital in Shalimar Garden, Ghaziabad providing 24x7 Emergency, Specialist OPD, ICU, and Cashless TPA care."},
            new String[]{"about", "About Us | Shreya Hospital Ghaziabad", "Learn about Shreya Hospital's mission, vision, NABH accreditation, and clinical excellence in Ghaziabad."},
            new String[]{"doctors", "Doctors & OPD Timings | Shreya Hospital Ghaziabad", "Find specialist doctors and OPD consultation timings across Orthopaedics, Cardiology, Gynaecology, Paediatrics, Medicine, Surgery, ENT, and Dental."},
            new String[]{"specialties", "Clinical Specialties & Departments | Shreya Hospital Ghaziabad", "Explore our specialized medical and surgical departments at Shreya Hospital."},
            new String[]{"services", "Medical Services | Shreya Hospital Ghaziabad", "24x7 Emergency, Specialist OPD, Modular OTs, Diagnostics, and Cashless TPA services."},
            new String[]{"facilities", "Hospital Facilities & Infrastructure | Shreya Hospital Ghaziabad", "ICU, NICU, Modular OT, CT Scan, Ultrasound, Digital X-Ray, Pathology Lab, and 24x7 Pharmacy."},
            new String[]{"gallery", "Photo Gallery | Shreya Hospital Ghaziabad", "View Shreya Hospital's campus, operation theatres, ICU, and diagnostic facilities."},
            new String[]{"appointment", "Book OPD Appointment | Shreya Hospital Ghaziabad", "Book an outpatient consultation online with Shreya Hospital specialists."},
            new String[]{"contact", "Contact Us | Shreya Hospital Ghaziabad", "Address, emergency helpline, OPD contact numbers, and inquiry form for Shreya Hospital."}
        );
        for (String[] p : pages) {
            SeoSetting seo = new SeoSetting();
            seo.setPageSlug(p[0]);
            seo.setPageTitle(p[1]);
            seo.setMetaDescription(p[2]);
            seo.setOgTitle(p[1]);
            seo.setOgDescription(p[2]);
            seo.setOgImageUrl("images/our-hospital.png");
            seoRepository.save(seo);
        }
    }

    private void seedExistingAppointmentsAndInquiries(Path privateDir) {
        if (appointmentRepository.count() == 0) {
            Path apptLog = privateDir.resolve("appointments.log");
            if (Files.exists(apptLog)) {
                try {
                    for (String line : Files.readAllLines(apptLog, StandardCharsets.UTF_8)) {
                        if (line.isBlank()) continue;
                        Map<String, Object> rec = objectMapper.readValue(line, new TypeReference<Map<String, Object>>() {});
                        String token = str(rec.get("token"), "");
                        if (token.isEmpty() || appointmentRepository.findByTokenIgnoreCase(token).isPresent()) continue;

                        Appointment a = new Appointment();
                        a.setToken(token);
                        a.setPatientName(str(rec.get("patientName"), "Patient"));
                        a.setPhone(str(rec.get("phone"), "0000000000"));
                        a.setEmail(str(rec.get("email"), ""));
                        a.setGenderAge(str(rec.get("genderAge"), ""));
                        String docSlug = str(rec.get("doctorId"), "");
                        Doctor doc = docSlug.isEmpty() ? null : doctorRepository.findBySlug(docSlug).orElse(null);
                        a.setDoctor(doc);
                        a.setDoctorSlug(docSlug);
                        a.setDoctorNameSnapshot(doc != null ? doc.getFullName() : docSlug);
                        String specSlug = str(rec.get("specialty"), "");
                        Specialty spec = specSlug.isEmpty() ? null : specialtyRepository.findBySlug(specSlug).orElse(null);
                        a.setSpecialty(spec);
                        a.setSpecialtySlug(specSlug);
                        a.setSpecialtyNameSnapshot(spec != null ? spec.getName() : specSlug);
                        try {
                            a.setAppointmentDate(LocalDate.parse(str(rec.get("date"), LocalDate.now().toString())));
                        } catch (Exception e) {
                            a.setAppointmentDate(LocalDate.now());
                        }
                        a.setTimeSlot(str(rec.get("timeSlot"), "Morning"));
                        a.setNotes(str(rec.get("notes"), ""));
                        try {
                            a.setStatus(AppointmentStatus.valueOf(str(rec.get("status"), "CONFIRMED").toUpperCase(Locale.ENGLISH)));
                        } catch (Exception e) {
                            a.setStatus(AppointmentStatus.CONFIRMED);
                        }
                        appointmentRepository.save(a);
                    }
                    log.info("Migrated existing appointments from private/appointments.log.");
                } catch (Exception e) {
                    log.warn("Could not migrate appointments.log: {}", e.getMessage());
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private String toJsonStrList(Object obj) {
        if (obj instanceof List) {
            List<String> list = ((List<Object>) obj).stream().map(String::valueOf).toList();
            return SlugUtil.toJsonList(list);
        }
        return "[]";
    }

    private String str(Object obj, String fallback) {
        if (obj == null) return fallback;
        String s = String.valueOf(obj).trim();
        return s.isEmpty() ? fallback : s;
    }
}
