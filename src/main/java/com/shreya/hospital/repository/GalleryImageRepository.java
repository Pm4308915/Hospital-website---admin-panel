package com.shreya.hospital.repository;

import com.shreya.hospital.entity.GalleryImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GalleryImageRepository extends JpaRepository<GalleryImage, Long> {
    List<GalleryImage> findByActiveTrueOrderByDisplayOrderAscIdDesc();
    List<GalleryImage> findAllByOrderByDisplayOrderAscIdDesc();
}
