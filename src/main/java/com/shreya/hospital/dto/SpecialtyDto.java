package com.shreya.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public class SpecialtyDto {
    private Long id;

    @Size(max = 80)
    private String slug;

    @NotBlank(message = "Specialty name is required")
    @Size(min = 2, max = 150)
    private String name;

    @Size(max = 80)
    private String icon;

    @Size(max = 500)
    private String imageUrl;

    @Size(max = 100)
    private String badge;

    @Size(max = 1000)
    private String shortDescription;

    private String detailedDescription;
    private List<String> procedures;
    private boolean opdAvailable = true;
    private boolean featured = false;
    private boolean active = true;
    private int displayOrder = 0;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getBadge() { return badge; }
    public void setBadge(String badge) { this.badge = badge; }
    public String getShortDescription() { return shortDescription; }
    public void setShortDescription(String shortDescription) { this.shortDescription = shortDescription; }
    public String getDetailedDescription() { return detailedDescription; }
    public void setDetailedDescription(String detailedDescription) { this.detailedDescription = detailedDescription; }
    public List<String> getProcedures() { return procedures; }
    public void setProcedures(List<String> procedures) { this.procedures = procedures; }
    public boolean isOpdAvailable() { return opdAvailable; }
    public void setOpdAvailable(boolean opdAvailable) { this.opdAvailable = opdAvailable; }
    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public int getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
}
