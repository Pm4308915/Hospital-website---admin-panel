package com.shreya.hospital.controller;

import com.shreya.hospital.dto.*;
import com.shreya.hospital.exception.RateLimitException;
import com.shreya.hospital.repository.DoctorRepository;
import com.shreya.hospital.repository.InsurancePanelRepository;
import com.shreya.hospital.repository.SpecialtyRepository;
import com.shreya.hospital.security.RateLimitService;
import com.shreya.hospital.service.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
public class PublicApiController {

    private final DoctorService doctorService;
    private final SpecialtyService specialtyService;
    private final DepartmentService departmentService;
    private final HospitalServiceManager serviceManager;
    private final PanelService panelService;
    private final CmsContentService cmsService;
    private final AppointmentService appointmentService;
    private final InquiryService inquiryService;
    private final RateLimitService rateLimitService;
    private final DoctorRepository doctorRepository;
    private final SpecialtyRepository specialtyRepository;
    private final InsurancePanelRepository panelRepository;

    public PublicApiController(DoctorService doctorService,
                               SpecialtyService specialtyService,
                               DepartmentService departmentService,
                               HospitalServiceManager serviceManager,
                               PanelService panelService,
                               CmsContentService cmsService,
                               AppointmentService appointmentService,
                               InquiryService inquiryService,
                               RateLimitService rateLimitService,
                               DoctorRepository doctorRepository,
                               SpecialtyRepository specialtyRepository,
                               InsurancePanelRepository panelRepository) {
        this.doctorService = doctorService;
        this.specialtyService = specialtyService;
        this.departmentService = departmentService;
        this.serviceManager = serviceManager;
        this.panelService = panelService;
        this.cmsService = cmsService;
        this.appointmentService = appointmentService;
        this.inquiryService = inquiryService;
        this.rateLimitService = rateLimitService;
        this.doctorRepository = doctorRepository;
        this.specialtyRepository = specialtyRepository;
        this.panelRepository = panelRepository;
    }

    @GetMapping({"/api/csrf", "/admin/api/csrf"})
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("token", token.getToken(), "headerName", token.getHeaderName());
    }

    @GetMapping("/api/hospital")
    public Map<String, String> hospitalInfo() {
        return cmsService.getAllSettings();
    }

    @GetMapping("/api/doctors")
    public List<Map<String, Object>> doctors(@RequestParam(required = false) String specialty,
                                             @RequestParam(defaultValue = "false") boolean featured) {
        return doctorService.findActivePublic(specialty, featured).stream().map(d -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("dbId", d.getId());
            m.put("id", d.getSlug());
            m.put("slug", d.getSlug());
            m.put("name", d.getFullName());
            m.put("fullName", d.getFullName());
            m.put("qualification", d.getQualification());
            m.put("specialization", d.getSpecialization());
            m.put("department", d.getDepartmentName() != null ? d.getDepartmentName() : d.getSpecialtyName());
            m.put("departmentName", d.getDepartmentName());
            m.put("specialty_id", d.getSpecialtySlug() != null ? d.getSpecialtySlug() : "");
            m.put("specialtySlug", d.getSpecialtySlug());
            m.put("specialtyName", d.getSpecialtyName());
            m.put("designation", d.getDesignation());
            m.put("experience", d.getExperience());
            m.put("reg_no", d.getRegNo());
            m.put("consultation_time", d.getConsultationHours());
            m.put("consultationHours", d.getConsultationHours());
            m.put("days", d.getConsultationDays());
            m.put("consultationDays", d.getConsultationDays());
            m.put("available_days", d.getAvailableDays());
            m.put("available_slots", d.getAvailableSlots());
            m.put("featured", d.isFeatured());
            m.put("photo", d.getPhotoUrl() != null ? d.getPhotoUrl() : "images/Doctor-icon-768x768@2x-150x150.png");
            m.put("photoUrl", d.getPhotoUrl());
            m.put("bio", d.getShortDescription());
            m.put("shortDescription", d.getShortDescription());
            return m;
        }).toList();
    }

    @GetMapping("/api/specialties")
    public List<Map<String, Object>> specialties(@RequestParam(defaultValue = "false") boolean featured) {
        return specialtyService.findActivePublic(featured).stream().map(s -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("dbId", s.getId());
            m.put("id", s.getSlug());
            m.put("slug", s.getSlug());
            m.put("name", s.getName());
            m.put("icon", s.getIcon());
            m.put("image", s.getImageUrl());
            m.put("imageUrl", s.getImageUrl());
            m.put("badge", s.getBadge());
            m.put("featured", s.isFeatured());
            m.put("opd_available", s.isOpdAvailable());
            m.put("opdAvailable", s.isOpdAvailable());
            m.put("summary", s.getShortDescription());
            m.put("shortDescription", s.getShortDescription());
            m.put("procedures", s.getProcedures());
            return m;
        }).toList();
    }

    @GetMapping("/api/departments")
    public List<DepartmentDto> departments() {
        return departmentService.findActivePublic();
    }

    @GetMapping("/api/services")
    public List<ServiceDto> services(@RequestParam(defaultValue = "false") boolean featured) {
        return serviceManager.findActiveServices(featured);
    }

    @GetMapping("/api/facilities")
    public List<FacilityDto> facilities(@RequestParam(defaultValue = "false") boolean featured) {
        return serviceManager.findActiveFacilities(featured);
    }

    @GetMapping("/api/panels")
    public Map<String, List<String>> panels() {
        return panelService.getGroupedPublicPanels();
    }

    @GetMapping("/api/testimonials")
    public List<TestimonialDto> testimonials() {
        return cmsService.getActiveTestimonials();
    }

    @GetMapping("/api/gallery")
    public List<GalleryImageDto> gallery() {
        return cmsService.getActiveGallery();
    }

    @GetMapping("/api/pages")
    public List<WebsitePageDto> pages() {
        return cmsService.getPublishedPages();
    }

    @GetMapping("/api/pages/{slug}")
    public WebsitePageDto pageBySlug(@PathVariable String slug) {
        return cmsService.getPublishedPageBySlug(slug);
    }

    @GetMapping("/api/seo/{slug}")
    public ResponseEntity<SeoSettingDto> seoBySlug(@PathVariable String slug) {
        SeoSettingDto dto = cmsService.getSeoBySlug(slug);
        return dto != null ? ResponseEntity.ok(dto) : ResponseEntity.notFound().build();
    }

    @GetMapping("/api/stats")
    public Map<String, Object> stats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("doctors", doctorRepository.countByActiveTrue());
        stats.put("departments", specialtyRepository.countByActiveTrue());
        stats.put("tpaPanels", panelRepository.countByActiveTrue());
        stats.put("beds", 100);
        stats.put("surgeriesPerYear", 2500);
        stats.put("emergencyHours", "24/7");
        stats.put("patientSatisfaction", "98%");
        return stats;
    }

    @GetMapping("/api/homepage")
    public Map<String, Object> homepageBundle() {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("hospital", cmsService.getAllSettings());
        res.put("sections", cmsService.getActiveHomepageSections());
        res.put("featuredDoctors", doctorService.findActivePublic(null, true));
        res.put("featuredSpecialties", specialtyService.findActivePublic(true));
        res.put("featuredServices", serviceManager.findActiveServices(true));
        res.put("featuredFacilities", serviceManager.findActiveFacilities(true));
        res.put("testimonials", cmsService.getActiveTestimonials());
        res.put("stats", stats());
        return res;
    }

    @PostMapping("/api/appointments")
    public ResponseEntity<Map<String, Object>> bookAppointment(@Valid @RequestBody AppointmentRequest req,
                                                               HttpServletRequest httpReq) {
        String ip = clientIp(httpReq);
        if (!rateLimitService.allowPublicSubmission(ip)) {
            throw new RateLimitException("Too many booking requests from your network. Please wait 1 minute and try again.");
        }
        AppointmentDto created = appointmentService.bookPublicAppointment(req);
        Map<String, String> settings = cmsService.getAllSettings();

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("success", true);
        resp.put("token", created.getToken());
        resp.put("message", "OPD Appointment confirmed successfully!");
        resp.put("helpline", settings.getOrDefault("emergency_phone", "0120-4775450"));
        resp.put("whatsappHelpline", settings.getOrDefault("appointment_mobile", "+91-7838737363"));
        resp.put("whatsappNumber", settings.getOrDefault("whatsapp_number", "917838737363"));
        return ResponseEntity.status(HttpStatus.CREATED).body(resp);
    }

    @PostMapping("/api/contact")
    public ResponseEntity<Map<String, Object>> submitContact(@Valid @RequestBody InquiryRequest req,
                                                             HttpServletRequest httpReq) {
        String ip = clientIp(httpReq);
        if (!rateLimitService.allowPublicSubmission(ip)) {
            throw new RateLimitException("Too many inquiry submissions from your network. Please wait 1 minute and try again.");
        }
        InquiryDto created = inquiryService.submitPublicInquiry(req);
        Map<String, String> settings = cmsService.getAllSettings();

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("success", true);
        resp.put("inquiryId", created.getInquiryCode());
        resp.put("message", "Your message has been received. Our team will contact you shortly.");
        resp.put("helpline", settings.getOrDefault("emergency_phone", "0120-4775450"));
        return ResponseEntity.ok(resp);
    }

    private String clientIp(HttpServletRequest req) {
        return req.getRemoteAddr() != null ? req.getRemoteAddr() : "unknown";
    }
}
