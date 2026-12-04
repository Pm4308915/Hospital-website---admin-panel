package com.shreya.hospital.repository;

import com.shreya.hospital.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
    Optional<Department> findBySlug(String slug);
    List<Department> findByActiveTrueOrderByDisplayOrderAscNameAsc();
    List<Department> findAllByOrderByDisplayOrderAscNameAsc();
}
