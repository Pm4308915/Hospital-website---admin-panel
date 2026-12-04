package com.shreya.hospital.repository;

import com.shreya.hospital.entity.Appointment;
import com.shreya.hospital.entity.AppointmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    Optional<Appointment> findByTokenIgnoreCase(String token);
    long countByStatus(AppointmentStatus status);
    List<Appointment> findTop10ByOrderByCreatedAtDesc();

    @Query("SELECT a FROM Appointment a WHERE " +
           "(:status IS NULL OR a.status = :status) AND " +
           "(:date IS NULL OR a.appointmentDate = :date) AND " +
           "(:doctorId IS NULL OR a.doctor.id = :doctorId) AND " +
           "(:specialtySlug IS NULL OR a.specialtySlug = :specialtySlug) AND " +
           "(:q IS NULL OR LOWER(a.patientName) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "   OR LOWER(a.token) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "   OR a.phone LIKE CONCAT('%', :q, '%'))")
    Page<Appointment> searchAppointments(@Param("status") AppointmentStatus status,
                                         @Param("date") LocalDate date,
                                         @Param("doctorId") Long doctorId,
                                         @Param("specialtySlug") String specialtySlug,
                                         @Param("q") String q,
                                         Pageable pageable);
}
