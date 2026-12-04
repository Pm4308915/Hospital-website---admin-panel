package com.shreya.hospital.service;

import com.shreya.hospital.dto.PanelDto;
import com.shreya.hospital.entity.InsurancePanel;
import com.shreya.hospital.exception.ResourceNotFoundException;
import com.shreya.hospital.repository.InsurancePanelRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class PanelService {

    private final InsurancePanelRepository panelRepository;

    public PanelService(InsurancePanelRepository panelRepository) {
        this.panelRepository = panelRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, List<String>> getGroupedPublicPanels() {
        List<InsurancePanel> all = panelRepository.findByActiveTrueOrderByDisplayOrderAscNameAsc();
        Map<String, List<String>> grouped = new LinkedHashMap<>();
        grouped.put("tpa", all.stream().filter(p -> "TPA".equalsIgnoreCase(p.getCategory())).map(InsurancePanel::getName).toList());
        grouped.put("insurance", all.stream().filter(p -> "INSURANCE".equalsIgnoreCase(p.getCategory())).map(InsurancePanel::getName).toList());
        grouped.put("corporate_govt", all.stream().filter(p -> "CORPORATE_GOVT".equalsIgnoreCase(p.getCategory())).map(InsurancePanel::getName).toList());
        return grouped;
    }

    @Transactional(readOnly = true)
    public List<PanelDto> findAllAdmin() {
        return panelRepository.findAllByOrderByCategoryAscDisplayOrderAscNameAsc().stream()
                .map(this::toDto).toList();
    }

    @Transactional
    public PanelDto create(PanelDto dto) {
        InsurancePanel p = new InsurancePanel();
        applyDto(p, dto);
        return toDto(panelRepository.save(p));
    }

    @Transactional
    public PanelDto update(Long id, PanelDto dto) {
        InsurancePanel p = panelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Panel not found."));
        applyDto(p, dto);
        return toDto(panelRepository.save(p));
    }

    @Transactional
    public void delete(Long id) {
        InsurancePanel p = panelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Panel not found."));
        panelRepository.delete(p);
    }

    private void applyDto(InsurancePanel p, PanelDto dto) {
        p.setName(dto.getName().trim());
        p.setCategory(dto.getCategory().trim().toUpperCase(Locale.ENGLISH));
        p.setLogoUrl(dto.getLogoUrl());
        p.setActive(dto.isActive());
        p.setDisplayOrder(dto.getDisplayOrder());
    }

    private PanelDto toDto(InsurancePanel p) {
        PanelDto dto = new PanelDto();
        dto.setId(p.getId());
        dto.setName(p.getName());
        dto.setCategory(p.getCategory());
        dto.setLogoUrl(p.getLogoUrl());
        dto.setActive(p.isActive());
        dto.setDisplayOrder(p.getDisplayOrder());
        return dto;
    }
}
