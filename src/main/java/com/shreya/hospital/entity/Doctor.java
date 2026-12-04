package com.shreya.hospital.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "doctors")
public class Doctor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String slug;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(name = "photo_url", length = 500)
    private String photoUrl;

    @Column(nullable = false, length = 255)
    private String qualification;

    @Column(length = 150)
    private String specialization;

    @Column(length = 80)
    private String experience;

    @Column(length = 150)
    private String designation;

    @Column(name = "short_description", columnDefinition = "TEXT")
    private String shortDescription;

    @Column(name = "full_biography", columnDefinition = "LONGTEXT")
    private String fullBiography;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "specialty_id")
    private Specialty specialty;

    @Column(name = "department_name", length = 150)
    private String departmentName;

    @Column(name = "reg_no", length = 60)
    private String regNo;

    @Column(name = "consultation_days", length = 150)
    private String consultationDays;

    @Column(name = "consultation_hours", length = 200)
    private String consultationHours;

    @Column(name = "available_days_json", length = 300)
    private String availableDaysJson;

    @Column(name = "available_slots_json", length = 200)
    private String availableSlotsJson;

    @Column(name = "public_contact", length = 100)
    private String publicContact;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private boolean featured = false;

    @Column(name = "display_order", nullable = false)
    private int displayOrder = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }
    public String getQualification() { return qualification; }
    public void setQualification(String qualification) { this.qualification = qualification; }
    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }
    public String getExperience() { return experience; }
    public void setExperience(String experience) { this.experience = experience; }
    public String getDesignation() { return designation; }
    public void setDesignation(String designation) { this.designation = designation; }
    public String getShortDescription() { return shortDescription; }
    public void setShortDescription(String shortDescription) { this.shortDescription = shortDescription; }
    public String getFullBiography() { return fullBiography; }
    public void setFullBiography(String fullBiography) { this.fullBiography = fullBiography; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
    public Specialty getSpecialty() { return specialty; }
    public void setSpecialty(Specialty specialty) { this.specialty = specialty; }
    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }
    public String getRegNo() { return regNo; }
    public void setRegNo(String regNo) { this.regNo = regNo; }
    public String getConsultationDays() { return consultationDays; }
    public void setConsultationDays(String consultationDays) { this.consultationDays = consultationDays; }
    public String getConsultationHours() { return consultationHours; }
    public void setConsultationHours(String consultationHours) { this.consultationHours = consultationHours; }
    public String getAvailableDaysJson() { return availableDaysJson; }
    public void setAvailableDaysJson(String availableDaysJson) { this.availableDaysJson = availableDaysJson; }
    public String getAvailableSlotsJson() { return availableSlotsJson; }
    public void setAvailableSlotsJson(String availableSlotsJson) { this.availableSlotsJson = availableSlotsJson; }
    public String getPublicContact() { return publicContact; }
    public void setPublicContact(String publicContact) { this.publicContact = publicContact; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }
    public int getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
