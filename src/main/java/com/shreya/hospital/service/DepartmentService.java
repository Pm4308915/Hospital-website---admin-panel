package com.shreya.hospital.service;

import com.shreya.hospital.dto.DepartmentDto;
import com.shreya.hospital.entity.Department;
import com.shreya.hospital.exception.ResourceNotFoundException;
import com.shreya.hospital.repository.DepartmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;

    public DepartmentService(DepartmentRepository departmentRepository) {
        this.departmentRepository = departmentRepository;
    }

    @Transactional(readOnly = true)
    public List<DepartmentDto> findActivePublic() {
        return departmentRepository.findByActiveTrueOrderByDisplayOrderAscNameAsc().stream()
                .map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<DepartmentDto> findAllAdmin() {
        return departmentRepository.findAllByOrderByDisplayOrderAscNameAsc().stream()
                .map(this::toDto).toList();
    }

    @Transactional
    public DepartmentDto create(DepartmentDto dto) {
        Department d = new Department();
        String baseSlug = (dto.getSlug() != null && !dto.getSlug().isBlank())
                ? SlugUtil.toSlug(dto.getSlug(), "dept")
                : SlugUtil.toSlug(dto.getName(), "dept");
        d.setSlug(ensureUniqueSlug(baseSlug, null));
        applyDto(d, dto);
        return toDto(departmentRepository.save(d));
    }

    @Transactional
    public DepartmentDto update(Long id, DepartmentDto dto) {
        Department d = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
        applyDto(d, dto);
        return toDto(departmentRepository.save(d));
    }

    @Transactional
    public void delete(Long id) {
        Department d = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
        departmentRepository.delete(d);
    }

    private void applyDto(Department d, DepartmentDto dto) {
        d.setName(dto.getName().trim());
        d.setDescription(dto.getDescription());
        d.setHeadDoctorName(dto.getHeadDoctorName());
        d.setFloorLocation(dto.getFloorLocation());
        d.setPhoneExt(dto.getPhoneExt());
        d.setActive(dto.isActive());
        d.setDisplayOrder(dto.getDisplayOrder());
    }

    private String ensureUniqueSlug(String candidate, Long currentId) {
        String slug = candidate;
        int i = 2;
        while (true) {
            var existing = departmentRepository.findBySlug(slug);
            if (existing.isEmpty() || (currentId != null && existing.get().getId().equals(currentId))) {
                return slug;
            }
            slug = candidate + "-" + i++;
        }
    }

    private DepartmentDto toDto(Department d) {
        DepartmentDto dto = new DepartmentDto();
        dto.setId(d.getId());
        dto.setSlug(d.getSlug());
        dto.setName(d.getName());
        dto.setDescription(d.getDescription());
        dto.setHeadDoctorName(d.getHeadDoctorName());
        dto.setFloorLocation(d.getFloorLocation());
        dto.setPhoneExt(d.getPhoneExt());
        dto.setActive(d.isActive());
        dto.setDisplayOrder(d.getDisplayOrder());
        return dto;
    }
}
