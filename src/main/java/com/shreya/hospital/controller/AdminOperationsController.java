package com.shreya.hospital.controller;

import com.shreya.hospital.dto.AdminUserDto;
import com.shreya.hospital.dto.AppointmentDto;
import com.shreya.hospital.dto.InquiryDto;
import com.shreya.hospital.entity.AdminRole;
import com.shreya.hospital.entity.AdminUser;
import com.shreya.hospital.entity.AppointmentStatus;
import com.shreya.hospital.exception.BadRequestException;
import com.shreya.hospital.exception.ResourceNotFoundException;
import com.shreya.hospital.repository.AdminUserRepository;
import com.shreya.hospital.service.AppointmentService;
import com.shreya.hospital.service.AuditLogService;
import com.shreya.hospital.service.InquiryService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/api")
public class AdminOperationsController {

    private final AppointmentService appointmentService;
    private final InquiryService inquiryService;
    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public AdminOperationsController(AppointmentService appointmentService,
                                     InquiryService inquiryService,
                                     AdminUserRepository adminUserRepository,
                                     PasswordEncoder passwordEncoder,
                                     AuditLogService auditLogService) {
        this.appointmentService = appointmentService;
        this.inquiryService = inquiryService;
        this.adminUserRepository = adminUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    // --- Appointments ---
    @GetMapping("/appointments")
    public Page<AppointmentDto> listAppointments(
            @RequestParam(required = false) AppointmentStatus status,
            @RequestParam(required = false) LocalDate date,
            @RequestParam(required = false) Long doctorId,
            @RequestParam(required = false) String specialty,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return appointmentService.searchAdmin(status, date, doctorId, specialty, q,
                PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @GetMapping("/appointments/{id}")
    public AppointmentDto getAppointment(@PathVariable Long id) {
        return appointmentService.findById(id);
    }

    @PatchMapping("/appointments/{id}/status")
    public AppointmentDto updateAppointmentStatus(@PathVariable Long id,
                                                  @RequestBody StatusUpdateReq req,
                                                  Authentication auth,
                                                  HttpServletRequest httpReq) {
        if (req.status() == null) throw new BadRequestException("Status is required.");
        AppointmentDto updated = appointmentService.updateStatus(id, req.status(), req.adminNotes());
        auditLogService.log(auth.getName(), "APPOINTMENT_STATUS_UPDATED", "Appointment", String.valueOf(id),
                "Status changed to " + req.status(), httpReq.getRemoteAddr());
        return updated;
    }

    @DeleteMapping("/appointments/{id}")
    public Map<String, Object> deleteAppointment(@PathVariable Long id, Authentication auth, HttpServletRequest httpReq) {
        appointmentService.delete(id);
        auditLogService.log(auth.getName(), "APPOINTMENT_DELETED", "Appointment", String.valueOf(id),
                "Deleted appointment", httpReq.getRemoteAddr());
        return Map.of("success", true, "message", "Appointment deleted successfully.");
    }

    @GetMapping("/appointments/export")
    public ResponseEntity<byte[]> exportAppointmentsCsv(Authentication auth, HttpServletRequest httpReq) {
        auditLogService.log(auth.getName(), "APPOINTMENTS_EXPORTED", "Appointment", null,
                "Exported appointments CSV", httpReq.getRemoteAddr());
        byte[] bytes = appointmentService.exportCsv().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"shreya_appointments.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(bytes);
    }

    // --- Inquiries (and /contacts alias) ---
    @GetMapping({"/inquiries", "/contacts"})
    public Page<InquiryDto> listInquiries(
            @RequestParam(required = false) Boolean read,
            @RequestParam(required = false) Boolean resolved,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return inquiryService.searchAdmin(read, resolved, q,
                PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @PatchMapping({"/inquiries/{id}", "/contacts/{id}"})
    public InquiryDto updateInquiry(@PathVariable Long id,
                                    @RequestBody InquiryUpdateReq req,
                                    Authentication auth,
                                    HttpServletRequest httpReq) {
        InquiryDto updated = inquiryService.updateStatus(id, req.read(), req.resolved(), req.internalNotes());
        auditLogService.log(auth.getName(), "INQUIRY_UPDATED", "Inquiry", String.valueOf(id),
                "Updated inquiry state/notes", httpReq.getRemoteAddr());
        return updated;
    }

    @DeleteMapping({"/inquiries/{id}", "/contacts/{id}"})
    public Map<String, Object> deleteInquiry(@PathVariable Long id, Authentication auth, HttpServletRequest httpReq) {
        inquiryService.delete(id);
        auditLogService.log(auth.getName(), "INQUIRY_DELETED", "Inquiry", String.valueOf(id),
                "Deleted inquiry", httpReq.getRemoteAddr());
        return Map.of("success", true, "message", "Inquiry deleted successfully.");
    }

    @GetMapping({"/inquiries/export", "/contacts/export"})
    public ResponseEntity<byte[]> exportInquiriesCsv(Authentication auth, HttpServletRequest httpReq) {
        auditLogService.log(auth.getName(), "INQUIRIES_EXPORTED", "Inquiry", null,
                "Exported inquiries CSV", httpReq.getRemoteAddr());
        byte[] bytes = inquiryService.exportCsv().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"shreya_inquiries.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(bytes);
    }

    // --- Admin User Management (SUPER_ADMIN only via SecurityConfig) ---
    @GetMapping("/users")
    public List<AdminUserDto> listAdminUsers() {
        return adminUserRepository.findAll().stream().map(u -> {
            AdminUserDto dto = new AdminUserDto();
            dto.setId(u.getId());
            dto.setUsername(u.getUsername());
            dto.setEmail(u.getEmail());
            dto.setFullName(u.getFullName());
            dto.setRole(u.getRole());
            dto.setActive(u.isActive());
            dto.setLastLoginAt(u.getLastLoginAt());
            dto.setCreatedAt(u.getCreatedAt());
            return dto;
        }).toList();
    }

    @PostMapping("/users")
    public AdminUserDto createAdminUser(@Valid @RequestBody CreateUserReq req, Authentication auth, HttpServletRequest httpReq) {
        if (adminUserRepository.existsByUsernameIgnoreCase(req.username().trim())) {
            throw new BadRequestException("Username already exists.");
        }
        AdminUser u = new AdminUser();
        u.setUsername(req.username().trim());
        u.setEmail(req.email().trim());
        u.setFullName(req.fullName().trim());
        u.setPasswordHash(passwordEncoder.encode(req.password()));
        u.setRole(req.role() != null ? req.role() : AdminRole.ADMIN);
        u.setActive(true);
        AdminUser saved = adminUserRepository.save(u);
        auditLogService.log(auth.getName(), "ADMIN_USER_CREATED", "AdminUser", String.valueOf(saved.getId()),
                "Created admin user " + saved.getUsername() + " with role " + saved.getRole(), httpReq.getRemoteAddr());

        AdminUserDto dto = new AdminUserDto();
        dto.setId(saved.getId());
        dto.setUsername(saved.getUsername());
        dto.setEmail(saved.getEmail());
        dto.setFullName(saved.getFullName());
        dto.setRole(saved.getRole());
        dto.setActive(saved.isActive());
        dto.setCreatedAt(saved.getCreatedAt());
        return dto;
    }

    @PatchMapping("/users/{id}/toggle")
    public Map<String, Object> toggleAdminUser(@PathVariable Long id, Authentication auth, HttpServletRequest httpReq) {
        AdminUser u = adminUserRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found."));
        if (u.getUsername().equalsIgnoreCase(auth.getName())) {
            throw new BadRequestException("You cannot deactivate your own account.");
        }
        u.setActive(!u.isActive());
        adminUserRepository.save(u);
        auditLogService.log(auth.getName(), "ADMIN_USER_TOGGLED", "AdminUser", String.valueOf(id),
                "Active set to " + u.isActive(), httpReq.getRemoteAddr());
        return Map.of("success", true, "active", u.isActive());
    }

    public record StatusUpdateReq(AppointmentStatus status, String adminNotes) {}
    public record InquiryUpdateReq(Boolean read, Boolean resolved, String internalNotes) {}
    public record CreateUserReq(
            @NotBlank @Size(min = 3, max = 60) String username,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 2, max = 120) String fullName,
            @NotBlank @Size(min = 8, max = 100) String password,
            AdminRole role) {}
}
