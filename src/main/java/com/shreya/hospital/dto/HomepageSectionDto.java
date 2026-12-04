package com.shreya.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class HomepageSectionDto {
    private Long id;
    @NotBlank(message = "Section key is required")
    @Size(max = 80)
    private String sectionKey;
    @Size(max = 255)
    private String title;
    @Size(max = 500)
    private String subtitle;
    private String description;
    @Size(max = 120)
    private String ctaText;
    @Size(max = 300)
    private String ctaLink;
    @Size(max = 120)
    private String ctaSecondaryText;
    @Size(max = 300)
    private String ctaSecondaryLink;
    @Size(max = 500)
    private String imageUrl;
    private String extraJson;
    private boolean active = true;
    private int displayOrder = 0;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSectionKey() { return sectionKey; }
    public void setSectionKey(String sectionKey) { this.sectionKey = sectionKey; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSubtitle() { return subtitle; }
    public void setSubtitle(String subtitle) { this.subtitle = subtitle; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCtaText() { return ctaText; }
    public void setCtaText(String ctaText) { this.ctaText = ctaText; }
    public String getCtaLink() { return ctaLink; }
    public void setCtaLink(String ctaLink) { this.ctaLink = ctaLink; }
    public String getCtaSecondaryText() { return ctaSecondaryText; }
    public void setCtaSecondaryText(String ctaSecondaryText) { this.ctaSecondaryText = ctaSecondaryText; }
    public String getCtaSecondaryLink() { return ctaSecondaryLink; }
    public void setCtaSecondaryLink(String ctaSecondaryLink) { this.ctaSecondaryLink = ctaSecondaryLink; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getExtraJson() { return extraJson; }
    public void setExtraJson(String extraJson) { this.extraJson = extraJson; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public int getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
}
