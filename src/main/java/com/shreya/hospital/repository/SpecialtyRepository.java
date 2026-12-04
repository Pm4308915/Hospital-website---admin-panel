package com.shreya.hospital.repository;

import com.shreya.hospital.entity.Specialty;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SpecialtyRepository extends JpaRepository<Specialty, Long> {
    Optional<Specialty> findBySlug(String slug);
    List<Specialty> findByActiveTrueOrderByDisplayOrderAscNameAsc();
    List<Specialty> findByActiveTrueAndFeaturedTrueOrderByDisplayOrderAscNameAsc();
    List<Specialty> findAllByOrderByDisplayOrderAscNameAsc();
    long countByActiveTrue();
}
