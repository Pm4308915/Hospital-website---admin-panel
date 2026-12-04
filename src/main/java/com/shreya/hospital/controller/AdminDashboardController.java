package com.shreya.hospital.controller;

import com.shreya.hospital.entity.AppointmentStatus;
import com.shreya.hospital.entity.AuditLog;
import com.shreya.hospital.repository.*;
import com.shreya.hospital.service.AppointmentService;
import com.shreya.hospital.service.AuditLogService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/admin/api")
public class AdminDashboardController {

    private final DoctorRepository doctorRepository;
    private final SpecialtyRepository specialtyRepository;
    private final DepartmentRepository departmentRepository;
    private final HospitalServiceRepository serviceRepository;
    private final FacilityRepository facilityRepository;
    private final InsurancePanelRepository panelRepository;
    private final GalleryImageRepository galleryRepository;
    private final AppointmentRepository appointmentRepository;
    private final InquiryRepository inquiryRepository;
    private final AppointmentService appointmentService;
    private final AuditLogService auditLogService;

    public AdminDashboardController(DoctorRepository doctorRepository,
                                    SpecialtyRepository specialtyRepository,
                                    DepartmentRepository departmentRepository,
                                    HospitalServiceRepository serviceRepository,
                                    FacilityRepository facilityRepository,
                                    InsurancePanelRepository panelRepository,
                                    GalleryImageRepository galleryRepository,
                                    AppointmentRepository appointmentRepository,
                                    InquiryRepository inquiryRepository,
                                    AppointmentService appointmentService,
                                    AuditLogService auditLogService) {
        this.doctorRepository = doctorRepository;
        this.specialtyRepository = specialtyRepository;
        this.departmentRepository = departmentRepository;
        this.serviceRepository = serviceRepository;
        this.facilityRepository = facilityRepository;
        this.panelRepository = panelRepository;
        this.galleryRepository = galleryRepository;
        this.appointmentRepository = appointmentRepository;
        this.inquiryRepository = inquiryRepository;
        this.appointmentService = appointmentService;
        this.auditLogService = auditLogService;
    }

    @GetMapping("/stats")
    public Map<String, Object> dashboardStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("success", true);
        stats.put("totalDoctors", doctorRepository.count());
        stats.put("activeDoctors", doctorRepository.countByActiveTrue());
        stats.put("totalSpecialties", specialtyRepository.count());
        stats.put("totalDepartments", departmentRepository.count());
        stats.put("totalServices", serviceRepository.count());
        stats.put("totalFacilities", facilityRepository.count());
        stats.put("totalPanels", panelRepository.count());
        stats.put("totalGalleryImages", galleryRepository.count());

        stats.put("totalAppointments", appointmentRepository.count());
        stats.put("pendingAppointments", appointmentRepository.countByStatus(AppointmentStatus.PENDING));
        stats.put("confirmedAppointments", appointmentRepository.countByStatus(AppointmentStatus.CONFIRMED));
        stats.put("completedAppointments", appointmentRepository.countByStatus(AppointmentStatus.COMPLETED));
        stats.put("cancelledAppointments", appointmentRepository.countByStatus(AppointmentStatus.CANCELLED));

        stats.put("totalInquiries", inquiryRepository.count());
        stats.put("unreadInquiries", inquiryRepository.countByReadFalse());
        stats.put("unresolvedInquiries", inquiryRepository.countByResolvedFalse());

        stats.put("recentAppointments", appointmentRepository.findTop10ByOrderByCreatedAtDesc()
                .stream().map(appointmentService::toDto).toList());
        stats.put("recentActivity", auditLogService.findRecent());
        return stats;
    }

    @GetMapping("/audit-logs")
    public Page<AuditLog> auditLogs(@RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "25") int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return auditLogService.findAll(PageRequest.of(Math.max(page, 0), safeSize));
    }
}
