package com.shreya.hospital.repository;

import com.shreya.hospital.entity.InsurancePanel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InsurancePanelRepository extends JpaRepository<InsurancePanel, Long> {
    List<InsurancePanel> findByActiveTrueOrderByDisplayOrderAscNameAsc();
    List<InsurancePanel> findAllByOrderByCategoryAscDisplayOrderAscNameAsc();
    long countByActiveTrue();
}
