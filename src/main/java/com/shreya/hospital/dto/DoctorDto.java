package com.shreya.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public class DoctorDto {
    private Long id;

    @Size(max = 100)
    private String slug;

    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 150)
    private String fullName;

    @Size(max = 500)
    private String photoUrl;

    @NotBlank(message = "Qualification is required")
    @Size(max = 255)
    private String qualification;

    @Size(max = 150)
    private String specialization;

    @Size(max = 80)
    private String experience;

    @Size(max = 150)
    private String designation;

    @Size(max = 1000)
    private String shortDescription;

    private String fullBiography;

    private Long departmentId;
    private Long specialtyId;
    private String specialtySlug;
    private String specialtyName;

    @Size(max = 150)
    private String departmentName;

    @Size(max = 60)
    private String regNo;

    @Size(max = 150)
    private String consultationDays;

    @Size(max = 200)
    private String consultationHours;

    private List<String> availableDays;
    private List<String> availableSlots;

    @Size(max = 100)
    private String publicContact;

    private boolean active = true;
    private boolean featured = false;
    private int displayOrder = 0;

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
    public Long getDepartmentId() { return departmentId; }
    public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }
    public Long getSpecialtyId() { return specialtyId; }
    public void setSpecialtyId(Long specialtyId) { this.specialtyId = specialtyId; }
    public String getSpecialtySlug() { return specialtySlug; }
    public void setSpecialtySlug(String specialtySlug) { this.specialtySlug = specialtySlug; }
    public String getSpecialtyName() { return specialtyName; }
    public void setSpecialtyName(String specialtyName) { this.specialtyName = specialtyName; }
    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }
    public String getRegNo() { return regNo; }
    public void setRegNo(String regNo) { this.regNo = regNo; }
    public String getConsultationDays() { return consultationDays; }
    public void setConsultationDays(String consultationDays) { this.consultationDays = consultationDays; }
    public String getConsultationHours() { return consultationHours; }
    public void setConsultationHours(String consultationHours) { this.consultationHours = consultationHours; }
    public List<String> getAvailableDays() { return availableDays; }
    public void setAvailableDays(List<String> availableDays) { this.availableDays = availableDays; }
    public List<String> getAvailableSlots() { return availableSlots; }
    public void setAvailableSlots(List<String> availableSlots) { this.availableSlots = availableSlots; }
    public String getPublicContact() { return publicContact; }
    public void setPublicContact(String publicContact) { this.publicContact = publicContact; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }
    public int getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
}
