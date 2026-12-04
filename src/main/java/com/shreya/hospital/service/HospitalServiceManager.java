package com.shreya.hospital.service;

import com.shreya.hospital.dto.FacilityDto;
import com.shreya.hospital.dto.ServiceDto;
import com.shreya.hospital.entity.Facility;
import com.shreya.hospital.entity.HospitalServiceItem;
import com.shreya.hospital.exception.ResourceNotFoundException;
import com.shreya.hospital.repository.FacilityRepository;
import com.shreya.hospital.repository.HospitalServiceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class HospitalServiceManager {

    private final HospitalServiceRepository serviceRepository;
    private final FacilityRepository facilityRepository;

    public HospitalServiceManager(HospitalServiceRepository serviceRepository, FacilityRepository facilityRepository) {
        this.serviceRepository = serviceRepository;
        this.facilityRepository = facilityRepository;
    }

    // --- Services ---
    @Transactional(readOnly = true)
    public List<ServiceDto> findActiveServices(boolean featuredOnly) {
        List<HospitalServiceItem> items = featuredOnly
                ? serviceRepository.findByActiveTrueAndFeaturedTrueOrderByDisplayOrderAscTitleAsc()
                : serviceRepository.findByActiveTrueOrderByDisplayOrderAscTitleAsc();
        return items.stream().map(this::toServiceDto).toList();
    }

    @Transactional(readOnly = true)
    public List<ServiceDto> findAllServicesAdmin() {
        return serviceRepository.findAllByOrderByDisplayOrderAscTitleAsc().stream()
                .map(this::toServiceDto).toList();
    }

    @Transactional
    public ServiceDto createService(ServiceDto dto) {
        HospitalServiceItem item = new HospitalServiceItem();
        String baseSlug = (dto.getSlug() != null && !dto.getSlug().isBlank())
                ? SlugUtil.toSlug(dto.getSlug(), "svc")
                : SlugUtil.toSlug(dto.getTitle(), "svc");
        item.setSlug(ensureUniqueServiceSlug(baseSlug, null));
        applyServiceDto(item, dto);
        return toServiceDto(serviceRepository.save(item));
    }

    @Transactional
    public ServiceDto updateService(Long id, ServiceDto dto) {
        HospitalServiceItem item = serviceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Service not found."));
        applyServiceDto(item, dto);
        return toServiceDto(serviceRepository.save(item));
    }

    @Transactional
    public void deleteService(Long id) {
        HospitalServiceItem item = serviceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Service not found."));
        serviceRepository.delete(item);
    }

    private void applyServiceDto(HospitalServiceItem item, ServiceDto dto) {
        item.setTitle(dto.getTitle().trim());
        item.setShortDescription(dto.getShortDescription());
        item.setDetailedDescription(dto.getDetailedDescription());
        item.setImageUrl(dto.getImageUrl());
        item.setIcon(dto.getIcon());
        item.setFeatured(dto.isFeatured());
        item.setActive(dto.isActive());
        item.setDisplayOrder(dto.getDisplayOrder());
    }

    private String ensureUniqueServiceSlug(String candidate, Long currentId) {
        String slug = candidate;
        int i = 2;
        while (true) {
            var existing = serviceRepository.findBySlug(slug);
            if (existing.isEmpty() || (currentId != null && existing.get().getId().equals(currentId))) {
                return slug;
            }
            slug = candidate + "-" + i++;
        }
    }

    private ServiceDto toServiceDto(HospitalServiceItem item) {
        ServiceDto dto = new ServiceDto();
        dto.setId(item.getId());
        dto.setSlug(item.getSlug());
        dto.setTitle(item.getTitle());
        dto.setShortDescription(item.getShortDescription());
        dto.setDetailedDescription(item.getDetailedDescription());
        dto.setImageUrl(item.getImageUrl());
        dto.setIcon(item.getIcon());
        dto.setFeatured(item.isFeatured());
        dto.setActive(item.isActive());
        dto.setDisplayOrder(item.getDisplayOrder());
        return dto;
    }

    // --- Facilities ---
    @Transactional(readOnly = true)
    public List<FacilityDto> findActiveFacilities(boolean featuredOnly) {
        List<Facility> items = featuredOnly
                ? facilityRepository.findByActiveTrueAndFeaturedTrueOrderByDisplayOrderAscTitleAsc()
                : facilityRepository.findByActiveTrueOrderByDisplayOrderAscTitleAsc();
        return items.stream().map(this::toFacilityDto).toList();
    }

    @Transactional(readOnly = true)
    public List<FacilityDto> findAllFacilitiesAdmin() {
        return facilityRepository.findAllByOrderByDisplayOrderAscTitleAsc().stream()
                .map(this::toFacilityDto).toList();
    }

    @Transactional
    public FacilityDto createFacility(FacilityDto dto) {
        Facility f = new Facility();
        String baseSlug = (dto.getSlug() != null && !dto.getSlug().isBlank())
                ? SlugUtil.toSlug(dto.getSlug(), "fac")
                : SlugUtil.toSlug(dto.getTitle(), "fac");
        f.setSlug(ensureUniqueFacilitySlug(baseSlug, null));
        applyFacilityDto(f, dto);
        return toFacilityDto(facilityRepository.save(f));
    }

    @Transactional
    public FacilityDto updateFacility(Long id, FacilityDto dto) {
        Facility f = facilityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Facility not found."));
        applyFacilityDto(f, dto);
        return toFacilityDto(facilityRepository.save(f));
    }

    @Transactional
    public void deleteFacility(Long id) {
        Facility f = facilityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Facility not found."));
        facilityRepository.delete(f);
    }

    private void applyFacilityDto(Facility f, FacilityDto dto) {
        f.setTitle(dto.getTitle().trim());
        f.setDescription(dto.getDescription());
        f.setImageUrl(dto.getImageUrl());
        f.setHighlight(dto.getHighlight());
        f.setFeatured(dto.isFeatured());
        f.setActive(dto.isActive());
        f.setDisplayOrder(dto.getDisplayOrder());
    }

    private String ensureUniqueFacilitySlug(String candidate, Long currentId) {
        String slug = candidate;
        int i = 2;
        while (true) {
            var existing = facilityRepository.findBySlug(slug);
            if (existing.isEmpty() || (currentId != null && existing.get().getId().equals(currentId))) {
                return slug;
            }
            slug = candidate + "-" + i++;
        }
    }

    private FacilityDto toFacilityDto(Facility f) {
        FacilityDto dto = new FacilityDto();
        dto.setId(f.getId());
        dto.setSlug(f.getSlug());
        dto.setTitle(f.getTitle());
        dto.setDescription(f.getDescription());
        dto.setImageUrl(f.getImageUrl());
        dto.setHighlight(f.getHighlight());
        dto.setFeatured(f.isFeatured());
        dto.setActive(f.isActive());
        dto.setDisplayOrder(f.getDisplayOrder());
        return dto;
    }
}
