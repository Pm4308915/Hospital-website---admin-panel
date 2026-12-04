package com.shreya.hospital.repository;

import com.shreya.hospital.entity.Inquiry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface InquiryRepository extends JpaRepository<Inquiry, Long> {
    Optional<Inquiry> findByInquiryCodeIgnoreCase(String inquiryCode);
    long countByReadFalse();
    long countByResolvedFalse();

    @Query("SELECT i FROM Inquiry i WHERE " +
           "(:read IS NULL OR i.read = :read) AND " +
           "(:resolved IS NULL OR i.resolved = :resolved) AND " +
           "(:q IS NULL OR LOWER(i.name) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "   OR LOWER(i.subject) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "   OR LOWER(i.inquiryCode) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "   OR i.phone LIKE CONCAT('%', :q, '%'))")
    Page<Inquiry> searchInquiries(@Param("read") Boolean read,
                                  @Param("resolved") Boolean resolved,
                                  @Param("q") String q,
                                  Pageable pageable);
}
