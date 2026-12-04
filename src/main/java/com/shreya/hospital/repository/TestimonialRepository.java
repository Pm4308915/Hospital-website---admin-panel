package com.shreya.hospital.repository;

import com.shreya.hospital.entity.Testimonial;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TestimonialRepository extends JpaRepository<Testimonial, Long> {
    List<Testimonial> findByActiveTrueOrderByDisplayOrderAscIdDesc();
    List<Testimonial> findAllByOrderByDisplayOrderAscIdDesc();
}
