package com.shreya.hospital.repository;

import com.shreya.hospital.entity.Facility;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FacilityRepository extends JpaRepository<Facility, Long> {
    Optional<Facility> findBySlug(String slug);
    List<Facility> findByActiveTrueOrderByDisplayOrderAscTitleAsc();
    List<Facility> findByActiveTrueAndFeaturedTrueOrderByDisplayOrderAscTitleAsc();
    List<Facility> findAllByOrderByDisplayOrderAscTitleAsc();
}
