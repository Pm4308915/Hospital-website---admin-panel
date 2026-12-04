package com.shreya.hospital.service;

import com.shreya.hospital.dto.DoctorDto;
import com.shreya.hospital.entity.Department;
import com.shreya.hospital.entity.Doctor;
import com.shreya.hospital.entity.Specialty;
import com.shreya.hospital.exception.ResourceNotFoundException;
import com.shreya.hospital.repository.DepartmentRepository;
import com.shreya.hospital.repository.DoctorRepository;
import com.shreya.hospital.repository.SpecialtyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final SpecialtyRepository specialtyRepository;
    private final DepartmentRepository departmentRepository;

    public DoctorService(DoctorRepository doctorRepository,
                         SpecialtyRepository specialtyRepository,
                         DepartmentRepository departmentRepository) {
        this.doctorRepository = doctorRepository;
        this.specialtyRepository = specialtyRepository;
        this.departmentRepository = departmentRepository;
    }

    @Transactional(readOnly = true)
    public List<DoctorDto> findActivePublic(String specialtySlug, boolean featuredOnly) {
        List<Doctor> list;
        if (specialtySlug != null && !specialtySlug.isBlank()) {
            list = doctorRepository.findActiveBySpecialtySlug(specialtySlug.trim());
        } else if (featuredOnly) {
            list = doctorRepository.findByActiveTrueAndFeaturedTrueOrderByDisplayOrderAscFullNameAsc();
        } else {
            list = doctorRepository.findByActiveTrueOrderByDisplayOrderAscFullNameAsc();
        }
        return list.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<DoctorDto> findAllAdmin() {
        return doctorRepository.findAllByOrderByDisplayOrderAscFullNameAsc().stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public DoctorDto findById(Long id) {
        Doctor doc = doctorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found."));
        return toDto(doc);
    }

    @Transactional
    public DoctorDto create(DoctorDto dto) {
        Doctor doc = new Doctor();
        String baseSlug = (dto.getSlug() != null && !dto.getSlug().isBlank())
                ? SlugUtil.toSlug(dto.getSlug(), "dr")
                : SlugUtil.toSlug(dto.getFullName(), "dr");
        doc.setSlug(ensureUniqueSlug(baseSlug, null));
        applyDto(doc, dto);
        return toDto(doctorRepository.save(doc));
    }

    @Transactional
    public DoctorDto update(Long id, DoctorDto dto) {
        Doctor doc = doctorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found."));
        if (dto.getSlug() != null && !dto.getSlug().isBlank()) {
            doc.setSlug(ensureUniqueSlug(SlugUtil.toSlug(dto.getSlug(), "dr"), id));
        }
        applyDto(doc, dto);
        return toDto(doctorRepository.save(doc));
    }

    @Transactional
    public void delete(Long id) {
        Doctor doc = doctorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found."));
        doctorRepository.delete(doc);
    }

    @Transactional
    public DoctorDto toggleActive(Long id) {
        Doctor doc = doctorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found."));
        doc.setActive(!doc.isActive());
        return toDto(doctorRepository.save(doc));
    }

    private void applyDto(Doctor doc, DoctorDto dto) {
        doc.setFullName(dto.getFullName().trim());
        doc.setPhotoUrl(dto.getPhotoUrl());
        doc.setQualification(dto.getQualification().trim());
        doc.setSpecialization(dto.getSpecialization());
        doc.setExperience(dto.getExperience());
        doc.setDesignation(dto.getDesignation());
        doc.setShortDescription(dto.getShortDescription());
        doc.setFullBiography(dto.getFullBiography());
        doc.setRegNo(dto.getRegNo());
        doc.setConsultationDays(dto.getConsultationDays());
        doc.setConsultationHours(dto.getConsultationHours());
        doc.setAvailableDaysJson(SlugUtil.toJsonList(dto.getAvailableDays()));
        doc.setAvailableSlotsJson(SlugUtil.toJsonList(dto.getAvailableSlots()));
        doc.setPublicContact(dto.getPublicContact());
        doc.setActive(dto.isActive());
        doc.setFeatured(dto.isFeatured());
        doc.setDisplayOrder(dto.getDisplayOrder());

        Specialty spec = null;
        if (dto.getSpecialtyId() != null) {
            spec = specialtyRepository.findById(dto.getSpecialtyId()).orElse(null);
        } else if (dto.getSpecialtySlug() != null && !dto.getSpecialtySlug().isBlank()) {
            spec = specialtyRepository.findBySlug(dto.getSpecialtySlug().trim()).orElse(null);
        }
        doc.setSpecialty(spec);

        Department dept = null;
        if (dto.getDepartmentId() != null) {
            dept = departmentRepository.findById(dto.getDepartmentId()).orElse(null);
        }
        doc.setDepartment(dept);
        if (dto.getDepartmentName() != null && !dto.getDepartmentName().isBlank()) {
            doc.setDepartmentName(dto.getDepartmentName().trim());
        } else if (dept != null) {
            doc.setDepartmentName(dept.getName());
        } else if (spec != null) {
            doc.setDepartmentName(spec.getName());
        }
    }

    private String ensureUniqueSlug(String candidate, Long currentId) {
        String slug = candidate;
        int i = 2;
        while (true) {
            var existing = doctorRepository.findBySlug(slug);
            if (existing.isEmpty() || (currentId != null && existing.get().getId().equals(currentId))) {
                return slug;
            }
            slug = candidate + "-" + i++;
        }
    }

    public DoctorDto toDto(Doctor doc) {
        DoctorDto dto = new DoctorDto();
        dto.setId(doc.getId());
        dto.setSlug(doc.getSlug());
        dto.setFullName(doc.getFullName());
        dto.setPhotoUrl(doc.getPhotoUrl());
        dto.setQualification(doc.getQualification());
        dto.setSpecialization(doc.getSpecialization());
        dto.setExperience(doc.getExperience());
        dto.setDesignation(doc.getDesignation());
        dto.setShortDescription(doc.getShortDescription());
        dto.setFullBiography(doc.getFullBiography());
        if (doc.getDepartment() != null) {
            dto.setDepartmentId(doc.getDepartment().getId());
        }
        if (doc.getSpecialty() != null) {
            dto.setSpecialtyId(doc.getSpecialty().getId());
            dto.setSpecialtySlug(doc.getSpecialty().getSlug());
            dto.setSpecialtyName(doc.getSpecialty().getName());
        }
        dto.setDepartmentName(doc.getDepartmentName());
        dto.setRegNo(doc.getRegNo());
        dto.setConsultationDays(doc.getConsultationDays());
        dto.setConsultationHours(doc.getConsultationHours());
        dto.setAvailableDays(SlugUtil.fromJsonList(doc.getAvailableDaysJson()));
        dto.setAvailableSlots(SlugUtil.fromJsonList(doc.getAvailableSlotsJson()));
        dto.setPublicContact(doc.getPublicContact());
        dto.setActive(doc.isActive());
        dto.setFeatured(doc.isFeatured());
        dto.setDisplayOrder(doc.getDisplayOrder());
        return dto;
    }
}
