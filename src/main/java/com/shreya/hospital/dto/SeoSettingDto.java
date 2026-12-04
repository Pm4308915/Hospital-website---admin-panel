package com.shreya.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SeoSettingDto {
    private Long id;
    @NotBlank(message = "Page slug is required")
    @Size(max = 100)
    private String pageSlug;
    @NotBlank(message = "Page title is required")
    @Size(max = 255)
    private String pageTitle;
    @Size(max = 500)
    private String metaDescription;
    @Size(max = 500)
    private String metaKeywords;
    @Size(max = 255)
    private String ogTitle;
    @Size(max = 500)
    private String ogDescription;
    @Size(max = 500)
    private String ogImageUrl;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPageSlug() { return pageSlug; }
    public void setPageSlug(String pageSlug) { this.pageSlug = pageSlug; }
    public String getPageTitle() { return pageTitle; }
    public void setPageTitle(String pageTitle) { this.pageTitle = pageTitle; }
    public String getMetaDescription() { return metaDescription; }
    public void setMetaDescription(String metaDescription) { this.metaDescription = metaDescription; }
    public String getMetaKeywords() { return metaKeywords; }
    public void setMetaKeywords(String metaKeywords) { this.metaKeywords = metaKeywords; }
    public String getOgTitle() { return ogTitle; }
    public void setOgTitle(String ogTitle) { this.ogTitle = ogTitle; }
    public String getOgDescription() { return ogDescription; }
    public void setOgDescription(String ogDescription) { this.ogDescription = ogDescription; }
    public String getOgImageUrl() { return ogImageUrl; }
    public void setOgImageUrl(String ogImageUrl) { this.ogImageUrl = ogImageUrl; }
}
