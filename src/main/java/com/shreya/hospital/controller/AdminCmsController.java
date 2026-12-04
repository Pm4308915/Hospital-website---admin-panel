package com.shreya.hospital.controller;

import com.shreya.hospital.dto.*;
import com.shreya.hospital.service.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/api")
public class AdminCmsController {

    private final DoctorService doctorService;
    private final SpecialtyService specialtyService;
    private final DepartmentService departmentService;
    private final HospitalServiceManager serviceManager;
    private final PanelService panelService;
    private final CmsContentService cmsService;
    private final FileStorageService fileStorageService;
    private final AuditLogService auditLogService;

    public AdminCmsController(DoctorService doctorService,
                              SpecialtyService specialtyService,
                              DepartmentService departmentService,
                              HospitalServiceManager serviceManager,
                              PanelService panelService,
                              CmsContentService cmsService,
                              FileStorageService fileStorageService,
                              AuditLogService auditLogService) {
        this.doctorService = doctorService;
        this.specialtyService = specialtyService;
        this.departmentService = departmentService;
        this.serviceManager = serviceManager;
        this.panelService = panelService;
        this.cmsService = cmsService;
        this.fileStorageService = fileStorageService;
        this.auditLogService = auditLogService;
    }

    // --- Doctors ---
    @GetMapping("/doctors")
    public List<DoctorDto> listDoctors() {
        return doctorService.findAllAdmin();
    }

    @PostMapping("/doctors")
    public ResponseEntity<DoctorDto> createDoctor(@Valid @RequestBody DoctorDto dto, Authentication auth, HttpServletRequest req) {
        DoctorDto created = doctorService.create(dto);
        auditLogService.log(auth.getName(), "DOCTOR_CREATED", "Doctor", String.valueOf(created.getId()),
                "Created doctor: " + created.getFullName(), req.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/doctors/{id}")
    public DoctorDto updateDoctor(@PathVariable Long id, @Valid @RequestBody DoctorDto dto, Authentication auth, HttpServletRequest req) {
        DoctorDto updated = doctorService.update(id, dto);
        auditLogService.log(auth.getName(), "DOCTOR_UPDATED", "Doctor", String.valueOf(id),
                "Updated doctor: " + updated.getFullName(), req.getRemoteAddr());
        return updated;
    }

    @PatchMapping("/doctors/{id}/toggle")
    public DoctorDto toggleDoctor(@PathVariable Long id, Authentication auth, HttpServletRequest req) {
        DoctorDto updated = doctorService.toggleActive(id);
        auditLogService.log(auth.getName(), "DOCTOR_TOGGLED", "Doctor", String.valueOf(id),
                "Active set to " + updated.isActive(), req.getRemoteAddr());
        return updated;
    }

    @DeleteMapping("/doctors/{id}")
    public Map<String, Object> deleteDoctor(@PathVariable Long id, Authentication auth, HttpServletRequest req) {
        doctorService.delete(id);
        auditLogService.log(auth.getName(), "DOCTOR_DELETED", "Doctor", String.valueOf(id),
                "Deleted doctor", req.getRemoteAddr());
        return Map.of("success", true, "message", "Doctor deleted successfully.");
    }

    // --- Specialties ---
    @GetMapping("/specialties")
    public List<SpecialtyDto> listSpecialties() {
        return specialtyService.findAllAdmin();
    }

    @PostMapping("/specialties")
    public ResponseEntity<SpecialtyDto> createSpecialty(@Valid @RequestBody SpecialtyDto dto, Authentication auth, HttpServletRequest req) {
        SpecialtyDto created = specialtyService.create(dto);
        auditLogService.log(auth.getName(), "SPECIALTY_CREATED", "Specialty", String.valueOf(created.getId()),
                "Created specialty: " + created.getName(), req.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/specialties/{id}")
    public SpecialtyDto updateSpecialty(@PathVariable Long id, @Valid @RequestBody SpecialtyDto dto, Authentication auth, HttpServletRequest req) {
        SpecialtyDto updated = specialtyService.update(id, dto);
        auditLogService.log(auth.getName(), "SPECIALTY_UPDATED", "Specialty", String.valueOf(id),
                "Updated specialty: " + updated.getName(), req.getRemoteAddr());
        return updated;
    }

    @PatchMapping("/specialties/{id}/toggle")
    public SpecialtyDto toggleSpecialty(@PathVariable Long id, Authentication auth, HttpServletRequest req) {
        SpecialtyDto updated = specialtyService.toggleActive(id);
        auditLogService.log(auth.getName(), "SPECIALTY_TOGGLED", "Specialty", String.valueOf(id),
                "Active set to " + updated.isActive(), req.getRemoteAddr());
        return updated;
    }

    @DeleteMapping("/specialties/{id}")
    public Map<String, Object> deleteSpecialty(@PathVariable Long id, Authentication auth, HttpServletRequest req) {
        specialtyService.delete(id);
        auditLogService.log(auth.getName(), "SPECIALTY_DELETED", "Specialty", String.valueOf(id),
                "Deleted specialty", req.getRemoteAddr());
        return Map.of("success", true, "message", "Specialty deleted successfully.");
    }

    // --- Departments ---
    @GetMapping("/departments")
    public List<DepartmentDto> listDepartments() {
        return departmentService.findAllAdmin();
    }

    @PostMapping("/departments")
    public ResponseEntity<DepartmentDto> createDepartment(@Valid @RequestBody DepartmentDto dto, Authentication auth, HttpServletRequest req) {
        DepartmentDto created = departmentService.create(dto);
        auditLogService.log(auth.getName(), "DEPARTMENT_CREATED", "Department", String.valueOf(created.getId()),
                "Created department: " + created.getName(), req.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/departments/{id}")
    public DepartmentDto updateDepartment(@PathVariable Long id, @Valid @RequestBody DepartmentDto dto, Authentication auth, HttpServletRequest req) {
        DepartmentDto updated = departmentService.update(id, dto);
        auditLogService.log(auth.getName(), "DEPARTMENT_UPDATED", "Department", String.valueOf(id),
                "Updated department: " + updated.getName(), req.getRemoteAddr());
        return updated;
    }

    @DeleteMapping("/departments/{id}")
    public Map<String, Object> deleteDepartment(@PathVariable Long id, Authentication auth, HttpServletRequest req) {
        departmentService.delete(id);
        auditLogService.log(auth.getName(), "DEPARTMENT_DELETED", "Department", String.valueOf(id),
                "Deleted department", req.getRemoteAddr());
        return Map.of("success", true, "message", "Department deleted successfully.");
    }

    // --- Services ---
    @GetMapping("/services")
    public List<ServiceDto> listServices() {
        return serviceManager.findAllServicesAdmin();
    }

    @PostMapping("/services")
    public ResponseEntity<ServiceDto> createService(@Valid @RequestBody ServiceDto dto, Authentication auth, HttpServletRequest req) {
        ServiceDto created = serviceManager.createService(dto);
        auditLogService.log(auth.getName(), "SERVICE_CREATED", "Service", String.valueOf(created.getId()),
                "Created service: " + created.getTitle(), req.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/services/{id}")
    public ServiceDto updateService(@PathVariable Long id, @Valid @RequestBody ServiceDto dto, Authentication auth, HttpServletRequest req) {
        ServiceDto updated = serviceManager.updateService(id, dto);
        auditLogService.log(auth.getName(), "SERVICE_UPDATED", "Service", String.valueOf(id),
                "Updated service: " + updated.getTitle(), req.getRemoteAddr());
        return updated;
    }

    @DeleteMapping("/services/{id}")
    public Map<String, Object> deleteService(@PathVariable Long id, Authentication auth, HttpServletRequest req) {
        serviceManager.deleteService(id);
        auditLogService.log(auth.getName(), "SERVICE_DELETED", "Service", String.valueOf(id),
                "Deleted service", req.getRemoteAddr());
        return Map.of("success", true, "message", "Service deleted successfully.");
    }

    // --- Facilities ---
    @GetMapping("/facilities")
    public List<FacilityDto> listFacilities() {
        return serviceManager.findAllFacilitiesAdmin();
    }

    @PostMapping("/facilities")
    public ResponseEntity<FacilityDto> createFacility(@Valid @RequestBody FacilityDto dto, Authentication auth, HttpServletRequest req) {
        FacilityDto created = serviceManager.createFacility(dto);
        auditLogService.log(auth.getName(), "FACILITY_CREATED", "Facility", String.valueOf(created.getId()),
                "Created facility: " + created.getTitle(), req.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/facilities/{id}")
    public FacilityDto updateFacility(@PathVariable Long id, @Valid @RequestBody FacilityDto dto, Authentication auth, HttpServletRequest req) {
        FacilityDto updated = serviceManager.updateFacility(id, dto);
        auditLogService.log(auth.getName(), "FACILITY_UPDATED", "Facility", String.valueOf(id),
                "Updated facility: " + updated.getTitle(), req.getRemoteAddr());
        return updated;
    }

    @DeleteMapping("/facilities/{id}")
    public Map<String, Object> deleteFacility(@PathVariable Long id, Authentication auth, HttpServletRequest req) {
        serviceManager.deleteFacility(id);
        auditLogService.log(auth.getName(), "FACILITY_DELETED", "Facility", String.valueOf(id),
                "Deleted facility", req.getRemoteAddr());
        return Map.of("success", true, "message", "Facility deleted successfully.");
    }

    // --- Insurance Panels ---
    @GetMapping("/panels")
    public List<PanelDto> listPanels() {
        return panelService.findAllAdmin();
    }

    @PostMapping("/panels")
    public ResponseEntity<PanelDto> createPanel(@Valid @RequestBody PanelDto dto, Authentication auth, HttpServletRequest req) {
        PanelDto created = panelService.create(dto);
        auditLogService.log(auth.getName(), "PANEL_CREATED", "InsurancePanel", String.valueOf(created.getId()),
                "Created panel: " + created.getName(), req.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/panels/{id}")
    public PanelDto updatePanel(@PathVariable Long id, @Valid @RequestBody PanelDto dto, Authentication auth, HttpServletRequest req) {
        PanelDto updated = panelService.update(id, dto);
        auditLogService.log(auth.getName(), "PANEL_UPDATED", "InsurancePanel", String.valueOf(id),
                "Updated panel: " + updated.getName(), req.getRemoteAddr());
        return updated;
    }

    @DeleteMapping("/panels/{id}")
    public Map<String, Object> deletePanel(@PathVariable Long id, Authentication auth, HttpServletRequest req) {
        panelService.delete(id);
        auditLogService.log(auth.getName(), "PANEL_DELETED", "InsurancePanel", String.valueOf(id),
                "Deleted panel", req.getRemoteAddr());
        return Map.of("success", true, "message", "Panel deleted successfully.");
    }

    // --- Homepage Sections ---
    @GetMapping("/homepage")
    public List<HomepageSectionDto> listHomepage() {
        return cmsService.getAllHomepageSectionsAdmin();
    }

    @PostMapping("/homepage")
    public HomepageSectionDto saveHomepage(@Valid @RequestBody HomepageSectionDto dto, Authentication auth, HttpServletRequest req) {
        HomepageSectionDto saved = cmsService.saveHomepageSection(dto);
        auditLogService.log(auth.getName(), "HOMEPAGE_UPDATED", "HomepageSection", saved.getSectionKey(),
                "Saved homepage section: " + saved.getSectionKey(), req.getRemoteAddr());
        return saved;
    }

    @DeleteMapping("/homepage/{id}")
    public Map<String, Object> deleteHomepage(@PathVariable Long id, Authentication auth, HttpServletRequest req) {
        cmsService.deleteHomepageSection(id);
        auditLogService.log(auth.getName(), "HOMEPAGE_DELETED", "HomepageSection", String.valueOf(id),
                "Deleted homepage section", req.getRemoteAddr());
        return Map.of("success", true, "message", "Homepage section deleted.");
    }

    // --- Testimonials ---
    @GetMapping("/testimonials")
    public List<TestimonialDto> listTestimonials() {
        return cmsService.getAllTestimonialsAdmin();
    }

    @PostMapping("/testimonials")
    public ResponseEntity<TestimonialDto> createTestimonial(@Valid @RequestBody TestimonialDto dto, Authentication auth, HttpServletRequest req) {
        TestimonialDto created = cmsService.createTestimonial(dto);
        auditLogService.log(auth.getName(), "TESTIMONIAL_CREATED", "Testimonial", String.valueOf(created.getId()),
                "Created testimonial by " + created.getPatientName(), req.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/testimonials/{id}")
    public TestimonialDto updateTestimonial(@PathVariable Long id, @Valid @RequestBody TestimonialDto dto, Authentication auth, HttpServletRequest req) {
        TestimonialDto updated = cmsService.updateTestimonial(id, dto);
        auditLogService.log(auth.getName(), "TESTIMONIAL_UPDATED", "Testimonial", String.valueOf(id),
                "Updated testimonial", req.getRemoteAddr());
        return updated;
    }

    @DeleteMapping("/testimonials/{id}")
    public Map<String, Object> deleteTestimonial(@PathVariable Long id, Authentication auth, HttpServletRequest req) {
        cmsService.deleteTestimonial(id);
        auditLogService.log(auth.getName(), "TESTIMONIAL_DELETED", "Testimonial", String.valueOf(id),
                "Deleted testimonial", req.getRemoteAddr());
        return Map.of("success", true, "message", "Testimonial deleted.");
    }

    // --- Gallery ---
    @GetMapping("/gallery")
    public List<GalleryImageDto> listGallery() {
        return cmsService.getAllGalleryAdmin();
    }

    @PostMapping("/gallery")
    public ResponseEntity<GalleryImageDto> createGallery(@Valid @RequestBody GalleryImageDto dto, Authentication auth, HttpServletRequest req) {
        GalleryImageDto created = cmsService.createGalleryImage(dto);
        auditLogService.log(auth.getName(), "GALLERY_CREATED", "GalleryImage", String.valueOf(created.getId()),
                "Added gallery image: " + created.getTitle(), req.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/gallery/{id}")
    public GalleryImageDto updateGallery(@PathVariable Long id, @Valid @RequestBody GalleryImageDto dto, Authentication auth, HttpServletRequest req) {
        GalleryImageDto updated = cmsService.updateGalleryImage(id, dto);
        auditLogService.log(auth.getName(), "GALLERY_UPDATED", "GalleryImage", String.valueOf(id),
                "Updated gallery image: " + updated.getTitle(), req.getRemoteAddr());
        return updated;
    }

    @DeleteMapping("/gallery/{id}")
    public Map<String, Object> deleteGallery(@PathVariable Long id, Authentication auth, HttpServletRequest req) {
        cmsService.deleteGalleryImage(id);
        auditLogService.log(auth.getName(), "GALLERY_DELETED", "GalleryImage", String.valueOf(id),
                "Deleted gallery image", req.getRemoteAddr());
        return Map.of("success", true, "message", "Gallery image deleted.");
    }

    // --- Website Pages ---
    @GetMapping("/pages")
    public List<WebsitePageDto> listPages() {
        return cmsService.getAllPagesAdmin();
    }

    @PostMapping("/pages")
    public ResponseEntity<WebsitePageDto> createPage(@Valid @RequestBody WebsitePageDto dto, Authentication auth, HttpServletRequest req) {
        WebsitePageDto created = cmsService.createPage(dto);
        auditLogService.log(auth.getName(), "PAGE_CREATED", "WebsitePage", created.getSlug(),
                "Created page: " + created.getTitle(), req.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/pages/{id}")
    public WebsitePageDto updatePage(@PathVariable Long id, @Valid @RequestBody WebsitePageDto dto, Authentication auth, HttpServletRequest req) {
        WebsitePageDto updated = cmsService.updatePage(id, dto);
        auditLogService.log(auth.getName(), "PAGE_UPDATED", "WebsitePage", updated.getSlug(),
                "Updated page: " + updated.getTitle(), req.getRemoteAddr());
        return updated;
    }

    @DeleteMapping("/pages/{id}")
    public Map<String, Object> deletePage(@PathVariable Long id, Authentication auth, HttpServletRequest req) {
        cmsService.deletePage(id);
        auditLogService.log(auth.getName(), "PAGE_DELETED", "WebsitePage", String.valueOf(id),
                "Deleted page", req.getRemoteAddr());
        return Map.of("success", true, "message", "Page deleted.");
    }

    // --- SEO Settings ---
    @GetMapping("/seo")
    public List<SeoSettingDto> listSeo() {
        return cmsService.getAllSeoAdmin();
    }

    @PostMapping("/seo")
    public SeoSettingDto saveSeo(@Valid @RequestBody SeoSettingDto dto, Authentication auth, HttpServletRequest req) {
        SeoSettingDto saved = cmsService.saveSeo(dto);
        auditLogService.log(auth.getName(), "SEO_UPDATED", "SeoSetting", saved.getPageSlug(),
                "Updated SEO for: " + saved.getPageSlug(), req.getRemoteAddr());
        return saved;
    }

    @DeleteMapping("/seo/{id}")
    public Map<String, Object> deleteSeo(@PathVariable Long id, Authentication auth, HttpServletRequest req) {
        cmsService.deleteSeo(id);
        auditLogService.log(auth.getName(), "SEO_DELETED", "SeoSetting", String.valueOf(id),
                "Deleted SEO setting", req.getRemoteAddr());
        return Map.of("success", true, "message", "SEO setting deleted.");
    }

    // --- Hospital Settings ---
    @GetMapping("/settings")
    public Map<String, String> getSettings() {
        return cmsService.getAllSettings();
    }

    @PostMapping("/settings")
    public Map<String, Object> saveSettings(@RequestBody Map<String, String> updates, Authentication auth, HttpServletRequest req) {
        Map<String, String> saved = cmsService.saveSettings(updates);
        auditLogService.log(auth.getName(), "SETTINGS_UPDATED", "HospitalSetting", "general",
                "Updated hospital settings (" + updates.size() + " keys)", req.getRemoteAddr());
        return Map.of("success", true, "message", "Hospital settings saved successfully.", "settings", saved);
    }

    // --- Media Upload ---
    @PostMapping("/media/upload")
    public Map<String, Object> uploadMedia(@RequestParam("file") MultipartFile file,
                                           @RequestParam(defaultValue = "general") String folder,
                                           Authentication auth,
                                           HttpServletRequest req) {
        String url = fileStorageService.storeImage(file, folder);
        auditLogService.log(auth.getName(), "MEDIA_UPLOADED", "Media", folder,
                "Uploaded image: " + url, req.getRemoteAddr());
        return Map.of("success", true, "url", url);
    }
}
