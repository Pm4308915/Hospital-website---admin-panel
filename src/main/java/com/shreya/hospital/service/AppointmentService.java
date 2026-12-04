package com.shreya.hospital.service;

import com.shreya.hospital.dto.AppointmentDto;
import com.shreya.hospital.dto.AppointmentRequest;
import com.shreya.hospital.entity.Appointment;
import com.shreya.hospital.entity.AppointmentStatus;
import com.shreya.hospital.entity.Doctor;
import com.shreya.hospital.entity.Specialty;
import com.shreya.hospital.exception.BadRequestException;
import com.shreya.hospital.exception.ResourceNotFoundException;
import com.shreya.hospital.repository.AppointmentRepository;
import com.shreya.hospital.repository.DoctorRepository;
import com.shreya.hospital.repository.SpecialtyRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AppointmentService {

    private static final DateTimeFormatter TOKEN_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final SpecialtyRepository specialtyRepository;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              DoctorRepository doctorRepository,
                              SpecialtyRepository specialtyRepository) {
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.specialtyRepository = specialtyRepository;
    }

    @Transactional
    public AppointmentDto bookPublicAppointment(AppointmentRequest req) {
        if (!req.isConsent()) {
            throw new BadRequestException("Please accept the Privacy Policy consent checkbox before booking.");
        }
        String phone = req.getPhone().replaceAll("[\\s-]+", "");
        if (!phone.matches("^[0-9]{10}$")) {
            throw new BadRequestException("Please enter a valid 10-digit mobile number.");
        }

        LocalDate date;
        try {
            date = LocalDate.parse(req.getDate().trim());
        } catch (DateTimeParseException e) {
            throw new BadRequestException("Invalid date format. Please use YYYY-MM-DD.");
        }
        LocalDate today = LocalDate.now();
        if (date.isBefore(today)) {
            throw new BadRequestException("Appointment date cannot be in the past.");
        }
        if (date.isAfter(today.plusYears(1))) {
            throw new BadRequestException("Appointment date cannot be more than 1 year in advance.");
        }

        String slotKey = normalizeSlotKey(req.getTimeSlot());
        if (slotKey == null) {
            throw new BadRequestException("Please select a valid consultation time slot (Morning, Afternoon, or Evening).");
        }

        Doctor doctor = null;
        String docInput = req.getDoctorId() == null ? "" : req.getDoctorId().trim();
        if (!docInput.isEmpty() && !"Any Available Specialist".equalsIgnoreCase(docInput)) {
            doctor = doctorRepository.findBySlug(docInput).orElse(null);
            if (doctor == null) {
                try {
                    doctor = doctorRepository.findById(Long.parseLong(docInput)).orElse(null);
                } catch (NumberFormatException ignored) {}
            }
            if (doctor == null || !doctor.isActive()) {
                throw new BadRequestException("Selected doctor is not available. Please choose another doctor.");
            }
            validateDoctorAvailability(doctor, date, slotKey);
        } else {
            if (date.getDayOfWeek() == DayOfWeek.SUNDAY) {
                throw new BadRequestException("Routine OPD consultations are closed on Sundays. Please select Monday to Saturday.");
            }
        }

        String specSlug = req.getSpecialty().trim();
        Specialty specialty = specialtyRepository.findBySlug(specSlug).orElse(null);
        if (specialty == null && !"General OPD".equalsIgnoreCase(specSlug)) {
            if (doctor != null && doctor.getSpecialty() != null) {
                specialty = doctor.getSpecialty();
            } else {
                throw new BadRequestException("Selected clinical specialty is invalid.");
            }
        }

        Appointment appt = new Appointment();
        appt.setToken(generateToken());
        appt.setPatientName(req.getPatientName().trim());
        appt.setPhone(phone);
        appt.setEmail(req.getEmail() != null ? req.getEmail().trim() : "");
        appt.setGenderAge(req.getGenderAge() != null ? req.getGenderAge().trim() : "");
        appt.setDoctor(doctor);
        appt.setDoctorSlug(doctor != null ? doctor.getSlug() : "any");
        appt.setDoctorNameSnapshot(doctor != null ? doctor.getFullName() : "Any Available Specialist");
        appt.setSpecialty(specialty);
        appt.setSpecialtySlug(specialty != null ? specialty.getSlug() : specSlug);
        appt.setSpecialtyNameSnapshot(specialty != null ? specialty.getName() : specSlug);
        appt.setAppointmentDate(date);
        appt.setTimeSlot(req.getTimeSlot().trim());
        appt.setNotes(req.getNotes() != null ? req.getNotes().trim() : "");
        appt.setStatus(AppointmentStatus.CONFIRMED);

        return toDto(appointmentRepository.save(appt));
    }

    @Transactional(readOnly = true)
    public Page<AppointmentDto> searchAdmin(AppointmentStatus status, LocalDate date, Long doctorId,
                                            String specialtySlug, String q, Pageable pageable) {
        String cleanQ = (q == null || q.isBlank()) ? null : q.trim();
        String cleanSpec = (specialtySlug == null || specialtySlug.isBlank()) ? null : specialtySlug.trim();
        return appointmentRepository.searchAppointments(status, date, doctorId, cleanSpec, cleanQ, pageable)
                .map(this::toDto);
    }

    @Transactional(readOnly = true)
    public AppointmentDto findById(Long id) {
        Appointment appt = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found."));
        return toDto(appt);
    }

    @Transactional
    public AppointmentDto updateStatus(Long id, AppointmentStatus status, String adminNotes) {
        Appointment appt = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found."));
        appt.setStatus(status);
        if (adminNotes != null) {
            appt.setAdminNotes(adminNotes.trim());
        }
        return toDto(appointmentRepository.save(appt));
    }

    @Transactional
    public void delete(Long id) {
        Appointment appt = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found."));
        appointmentRepository.delete(appt);
    }

    @Transactional(readOnly = true)
    public String exportCsv() {
        List<Appointment> all = appointmentRepository.findAll();
        StringBuilder sb = new StringBuilder();
        sb.append("Token,Patient Name,Phone,Email,Gender/Age,Specialty,Doctor,Date,Time Slot,Status,Notes,Created At\n");
        for (Appointment a : all) {
            sb.append(csv(a.getToken())).append(',')
              .append(csv(a.getPatientName())).append(',')
              .append(csv(a.getPhone())).append(',')
              .append(csv(a.getEmail())).append(',')
              .append(csv(a.getGenderAge())).append(',')
              .append(csv(a.getSpecialtyNameSnapshot())).append(',')
              .append(csv(a.getDoctorNameSnapshot())).append(',')
              .append(csv(a.getAppointmentDate() != null ? a.getAppointmentDate().toString() : "")).append(',')
              .append(csv(a.getTimeSlot())).append(',')
              .append(csv(a.getStatus().name())).append(',')
              .append(csv(a.getNotes())).append(',')
              .append(csv(a.getCreatedAt() != null ? a.getCreatedAt().toString() : ""))
              .append('\n');
        }
        return sb.toString();
    }

    private void validateDoctorAvailability(Doctor doctor, LocalDate date, String slotKey) {
        List<String> days = SlugUtil.fromJsonList(doctor.getAvailableDaysJson());
        if (!days.isEmpty()) {
            String reqDay = date.getDayOfWeek().name();
            boolean match = days.stream().anyMatch(d -> d.trim().equalsIgnoreCase(reqDay));
            if (!match) {
                String readableDay = date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
                throw new BadRequestException(doctor.getFullName() + " is not available on " + readableDay
                        + ". Available days: " + (doctor.getConsultationDays() != null ? doctor.getConsultationDays() : "scheduled OPD days") + ".");
            }
        }
        List<String> slots = SlugUtil.fromJsonList(doctor.getAvailableSlotsJson());
        if (!slots.isEmpty()) {
            boolean match = slots.stream().anyMatch(s -> s.trim().equalsIgnoreCase(slotKey));
            if (!match) {
                throw new BadRequestException(doctor.getFullName() + " is not available in the " + slotKey
                        + " slot. OPD Timings: " + (doctor.getConsultationHours() != null ? doctor.getConsultationHours() : "listed timings") + ".");
            }
        }
    }

    public static String normalizeSlotKey(String timeSlot) {
        if (timeSlot == null) return null;
        String lower = timeSlot.toLowerCase(Locale.ENGLISH);
        if (lower.contains("morning")) return "morning";
        if (lower.contains("afternoon")) return "afternoon";
        if (lower.contains("evening")) return "evening";
        return null;
    }

    private String generateToken() {
        String datePart = LocalDate.now().format(TOKEN_DATE_FMT);
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ENGLISH);
        return "SHR-" + datePart + "-" + suffix;
    }

    private String csv(String val) {
        if (val == null) return "\"\"";
        String clean = val.replace("\r", " ").replace("\n", " ");
        // Neutralize CSV formula injection
        if (!clean.isEmpty() && (clean.charAt(0) == '=' || clean.charAt(0) == '+' || clean.charAt(0) == '-' || clean.charAt(0) == '@')) {
            clean = "'" + clean;
        }
        return "\"" + clean.replace("\"", "\"\"") + "\"";
    }

    public AppointmentDto toDto(Appointment a) {
        AppointmentDto dto = new AppointmentDto();
        dto.setId(a.getId());
        dto.setToken(a.getToken());
        dto.setPatientName(a.getPatientName());
        dto.setPhone(a.getPhone());
        dto.setEmail(a.getEmail());
        dto.setGenderAge(a.getGenderAge());
        if (a.getDoctor() != null) dto.setDoctorId(a.getDoctor().getId());
        dto.setDoctorSlug(a.getDoctorSlug());
        dto.setDoctorName(a.getDoctorNameSnapshot());
        if (a.getSpecialty() != null) dto.setSpecialtyId(a.getSpecialty().getId());
        dto.setSpecialtySlug(a.getSpecialtySlug());
        dto.setSpecialtyName(a.getSpecialtyNameSnapshot());
        dto.setAppointmentDate(a.getAppointmentDate());
        dto.setTimeSlot(a.getTimeSlot());
        dto.setNotes(a.getNotes());
        dto.setStatus(a.getStatus());
        dto.setAdminNotes(a.getAdminNotes());
        dto.setCreatedAt(a.getCreatedAt());
        dto.setUpdatedAt(a.getUpdatedAt());
        return dto;
    }
}
