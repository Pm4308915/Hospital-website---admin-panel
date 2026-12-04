package com.shreya.hospital.repository;

import com.shreya.hospital.entity.HospitalServiceItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HospitalServiceRepository extends JpaRepository<HospitalServiceItem, Long> {
    Optional<HospitalServiceItem> findBySlug(String slug);
    List<HospitalServiceItem> findByActiveTrueOrderByDisplayOrderAscTitleAsc();
    List<HospitalServiceItem> findByActiveTrueAndFeaturedTrueOrderByDisplayOrderAscTitleAsc();
    List<HospitalServiceItem> findAllByOrderByDisplayOrderAscTitleAsc();
}
