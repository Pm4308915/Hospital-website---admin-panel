package com.shreya.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public class WebsitePageDto {
    private Long id;
    @NotBlank(message = "Slug is required")
    @Size(max = 100)
    private String slug;
    @NotBlank(message = "Title is required")
    @Size(max = 200)
    private String title;
    @Size(max = 500)
    private String subtitle;
    private String contentHtml;
    private boolean published = true;
    private boolean systemPage = false;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSubtitle() { return subtitle; }
    public void setSubtitle(String subtitle) { this.subtitle = subtitle; }
    public String getContentHtml() { return contentHtml; }
    public void setContentHtml(String contentHtml) { this.contentHtml = contentHtml; }
    public boolean isPublished() { return published; }
    public void setPublished(boolean published) { this.published = published; }
    public boolean isSystemPage() { return systemPage; }
    public void setSystemPage(boolean systemPage) { this.systemPage = systemPage; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
