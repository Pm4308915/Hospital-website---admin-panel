package com.shreya.hospital.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class TestimonialDto {
    private Long id;
    @NotBlank(message = "Patient name is required")
    @Size(max = 120)
    private String patientName;
    @Size(max = 150)
    private String treatmentOrDepartment;
    @Min(1) @Max(5)
    private int rating = 5;
    @NotBlank(message = "Quote is required")
    @Size(max = 1500)
    private String quote;
    @Size(max = 500)
    private String avatarUrl;
    private boolean featured = true;
    private boolean active = true;
    private int displayOrder = 0;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }
    public String getTreatmentOrDepartment() { return treatmentOrDepartment; }
    public void setTreatmentOrDepartment(String treatmentOrDepartment) { this.treatmentOrDepartment = treatmentOrDepartment; }
    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }
    public String getQuote() { return quote; }
    public void setQuote(String quote) { this.quote = quote; }
    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public int getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
}
