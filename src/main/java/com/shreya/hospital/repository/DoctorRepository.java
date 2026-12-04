package com.shreya.hospital.repository;

import com.shreya.hospital.entity.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    Optional<Doctor> findBySlug(String slug);
    List<Doctor> findByActiveTrueOrderByDisplayOrderAscFullNameAsc();
    List<Doctor> findByActiveTrueAndFeaturedTrueOrderByDisplayOrderAscFullNameAsc();
    List<Doctor> findAllByOrderByDisplayOrderAscFullNameAsc();
    long countByActiveTrue();

    @Query("SELECT d FROM Doctor d WHERE d.active = true AND (:specialtySlug IS NULL OR d.specialty.slug = :specialtySlug) ORDER BY d.displayOrder ASC, d.fullName ASC")
    List<Doctor> findActiveBySpecialtySlug(@Param("specialtySlug") String specialtySlug);
}
