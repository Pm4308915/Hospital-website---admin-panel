package com.shreya.hospital.repository;

import com.shreya.hospital.entity.WebsitePage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WebsitePageRepository extends JpaRepository<WebsitePage, Long> {
    Optional<WebsitePage> findBySlug(String slug);
    Optional<WebsitePage> findBySlugAndPublishedTrue(String slug);
    List<WebsitePage> findByPublishedTrueOrderByTitleAsc();
    List<WebsitePage> findAllByOrderByIdAsc();
}
