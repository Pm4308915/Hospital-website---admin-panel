package com.shreya.hospital.service;

import com.shreya.hospital.dto.SpecialtyDto;
import com.shreya.hospital.entity.Specialty;
import com.shreya.hospital.exception.ResourceNotFoundException;
import com.shreya.hospital.repository.SpecialtyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SpecialtyService {

    private final SpecialtyRepository specialtyRepository;

    public SpecialtyService(SpecialtyRepository specialtyRepository) {
        this.specialtyRepository = specialtyRepository;
    }

    @Transactional(readOnly = true)
    public List<SpecialtyDto> findActivePublic(boolean featuredOnly) {
        List<Specialty> list = featuredOnly
                ? specialtyRepository.findByActiveTrueAndFeaturedTrueOrderByDisplayOrderAscNameAsc()
                : specialtyRepository.findByActiveTrueOrderByDisplayOrderAscNameAsc();
        return list.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<SpecialtyDto> findAllAdmin() {
        return specialtyRepository.findAllByOrderByDisplayOrderAscNameAsc().stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public SpecialtyDto findById(Long id) {
        Specialty s = specialtyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Specialty not found."));
        return toDto(s);
    }

    @Transactional
    public SpecialtyDto create(SpecialtyDto dto) {
        Specialty s = new Specialty();
        String baseSlug = (dto.getSlug() != null && !dto.getSlug().isBlank())
                ? SlugUtil.toSlug(dto.getSlug(), "spec")
                : SlugUtil.toSlug(dto.getName(), "spec");
        s.setSlug(ensureUniqueSlug(baseSlug, null));
        applyDto(s, dto);
        return toDto(specialtyRepository.save(s));
    }

    @Transactional
    public SpecialtyDto update(Long id, SpecialtyDto dto) {
        Specialty s = specialtyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Specialty not found."));
        if (dto.getSlug() != null && !dto.getSlug().isBlank()) {
            s.setSlug(ensureUniqueSlug(SlugUtil.toSlug(dto.getSlug(), "spec"), id));
        }
        applyDto(s, dto);
        return toDto(specialtyRepository.save(s));
    }

    @Transactional
    public void delete(Long id) {
        Specialty s = specialtyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Specialty not found."));
        specialtyRepository.delete(s);
    }

    @Transactional
    public SpecialtyDto toggleActive(Long id) {
        Specialty s = specialtyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Specialty not found."));
        s.setActive(!s.isActive());
        return toDto(specialtyRepository.save(s));
    }

    private void applyDto(Specialty s, SpecialtyDto dto) {
        s.setName(dto.getName().trim());
        s.setIcon(dto.getIcon());
        s.setImageUrl(dto.getImageUrl());
        s.setBadge(dto.getBadge());
        s.setShortDescription(dto.getShortDescription());
        s.setDetailedDescription(dto.getDetailedDescription());
        s.setProceduresJson(SlugUtil.toJsonList(dto.getProcedures()));
        s.setOpdAvailable(dto.isOpdAvailable());
        s.setFeatured(dto.isFeatured());
        s.setActive(dto.isActive());
        s.setDisplayOrder(dto.getDisplayOrder());
    }

    private String ensureUniqueSlug(String candidate, Long currentId) {
        String slug = candidate;
        int i = 2;
        while (true) {
            var existing = specialtyRepository.findBySlug(slug);
            if (existing.isEmpty() || (currentId != null && existing.get().getId().equals(currentId))) {
                return slug;
            }
            slug = candidate + "-" + i++;
        }
    }

    public SpecialtyDto toDto(Specialty s) {
        SpecialtyDto dto = new SpecialtyDto();
        dto.setId(s.getId());
        dto.setSlug(s.getSlug());
        dto.setName(s.getName());
        dto.setIcon(s.getIcon());
        dto.setImageUrl(s.getImageUrl());
        dto.setBadge(s.getBadge());
        dto.setShortDescription(s.getShortDescription());
        dto.setDetailedDescription(s.getDetailedDescription());
        dto.setProcedures(SlugUtil.fromJsonList(s.getProceduresJson()));
        dto.setOpdAvailable(s.isOpdAvailable());
        dto.setFeatured(s.isFeatured());
        dto.setActive(s.isActive());
        dto.setDisplayOrder(s.getDisplayOrder());
        return dto;
    }
}
