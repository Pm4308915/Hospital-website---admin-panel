package com.shreya.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class DepartmentDto {
    private Long id;
    @Size(max = 80)
    private String slug;
    @NotBlank(message = "Department name is required")
    @Size(max = 150)
    private String name;
    private String description;
    @Size(max = 150)
    private String headDoctorName;
    @Size(max = 100)
    private String floorLocation;
    @Size(max = 40)
    private String phoneExt;
    private boolean active = true;
    private int displayOrder = 0;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getHeadDoctorName() { return headDoctorName; }
    public void setHeadDoctorName(String headDoctorName) { this.headDoctorName = headDoctorName; }
    public String getFloorLocation() { return floorLocation; }
    public void setFloorLocation(String floorLocation) { this.floorLocation = floorLocation; }
    public String getPhoneExt() { return phoneExt; }
    public void setPhoneExt(String phoneExt) { this.phoneExt = phoneExt; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public int getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
}
