package com.shreya.hospital.repository;

import com.shreya.hospital.entity.HomepageSection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HomepageSectionRepository extends JpaRepository<HomepageSection, Long> {
    Optional<HomepageSection> findBySectionKey(String sectionKey);
    List<HomepageSection> findByActiveTrueOrderByDisplayOrderAsc();
    List<HomepageSection> findAllByOrderByDisplayOrderAsc();
}
