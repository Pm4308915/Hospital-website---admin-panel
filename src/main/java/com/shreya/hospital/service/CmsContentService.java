package com.shreya.hospital.service;

import com.shreya.hospital.dto.*;
import com.shreya.hospital.entity.*;
import com.shreya.hospital.exception.ResourceNotFoundException;
import com.shreya.hospital.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CmsContentService {

    private final HospitalSettingRepository settingRepository;
    private final HomepageSectionRepository homepageRepository;
    private final TestimonialRepository testimonialRepository;
    private final GalleryImageRepository galleryRepository;
    private final WebsitePageRepository pageRepository;
    private final SeoSettingRepository seoRepository;

    public CmsContentService(HospitalSettingRepository settingRepository,
                             HomepageSectionRepository homepageRepository,
                             TestimonialRepository testimonialRepository,
                             GalleryImageRepository galleryRepository,
                             WebsitePageRepository pageRepository,
                             SeoSettingRepository seoRepository) {
        this.settingRepository = settingRepository;
        this.homepageRepository = homepageRepository;
        this.testimonialRepository = testimonialRepository;
        this.galleryRepository = galleryRepository;
        this.pageRepository = pageRepository;
        this.seoRepository = seoRepository;
    }

    // --- Hospital Settings ---
    @Transactional(readOnly = true)
    public Map<String, String> getAllSettings() {
        Map<String, String> map = new LinkedHashMap<>();
        for (HospitalSetting s : settingRepository.findAll()) {
            map.put(s.getSettingKey(), s.getSettingValue() != null ? s.getSettingValue() : "");
        }
        return map;
    }

    @Transactional
    public Map<String, String> saveSettings(Map<String, String> updates) {
        for (Map.Entry<String, String> e : updates.entrySet()) {
            String key = e.getKey() == null ? "" : e.getKey().trim();
            if (key.isEmpty()) continue;
            HospitalSetting setting = settingRepository.findBySettingKey(key).orElseGet(() -> {
                HospitalSetting hs = new HospitalSetting();
                hs.setSettingKey(key);
                hs.setSettingGroup("GENERAL");
                return hs;
            });
            setting.setSettingValue(e.getValue() != null ? e.getValue() : "");
            settingRepository.save(setting);
        }
        return getAllSettings();
    }

    // --- Homepage Sections ---
    @Transactional(readOnly = true)
    public List<HomepageSectionDto> getActiveHomepageSections() {
        return homepageRepository.findByActiveTrueOrderByDisplayOrderAsc().stream()
                .map(this::toHomepageDto).toList();
    }

    @Transactional(readOnly = true)
    public List<HomepageSectionDto> getAllHomepageSectionsAdmin() {
        return homepageRepository.findAllByOrderByDisplayOrderAsc().stream()
                .map(this::toHomepageDto).toList();
    }

    @Transactional
    public HomepageSectionDto saveHomepageSection(HomepageSectionDto dto) {
        HomepageSection sec = (dto.getId() != null)
                ? homepageRepository.findById(dto.getId()).orElse(new HomepageSection())
                : homepageRepository.findBySectionKey(dto.getSectionKey().trim()).orElse(new HomepageSection());
        sec.setSectionKey(dto.getSectionKey().trim());
        sec.setTitle(dto.getTitle());
        sec.setSubtitle(dto.getSubtitle());
        sec.setDescription(dto.getDescription());
        sec.setCtaText(dto.getCtaText());
        sec.setCtaLink(dto.getCtaLink());
        sec.setCtaSecondaryText(dto.getCtaSecondaryText());
        sec.setCtaSecondaryLink(dto.getCtaSecondaryLink());
        sec.setImageUrl(dto.getImageUrl());
        sec.setExtraJson(dto.getExtraJson());
        sec.setActive(dto.isActive());
        sec.setDisplayOrder(dto.getDisplayOrder());
        return toHomepageDto(homepageRepository.save(sec));
    }

    @Transactional
    public void deleteHomepageSection(Long id) {
        HomepageSection sec = homepageRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Homepage section not found."));
        homepageRepository.delete(sec);
    }

    private HomepageSectionDto toHomepageDto(HomepageSection sec) {
        HomepageSectionDto dto = new HomepageSectionDto();
        dto.setId(sec.getId());
        dto.setSectionKey(sec.getSectionKey());
        dto.setTitle(sec.getTitle());
        dto.setSubtitle(sec.getSubtitle());
        dto.setDescription(sec.getDescription());
        dto.setCtaText(sec.getCtaText());
        dto.setCtaLink(sec.getCtaLink());
        dto.setCtaSecondaryText(sec.getCtaSecondaryText());
        dto.setCtaSecondaryLink(sec.getCtaSecondaryLink());
        dto.setImageUrl(sec.getImageUrl());
        dto.setExtraJson(sec.getExtraJson());
        dto.setActive(sec.isActive());
        dto.setDisplayOrder(sec.getDisplayOrder());
        return dto;
    }

    // --- Testimonials ---
    @Transactional(readOnly = true)
    public List<TestimonialDto> getActiveTestimonials() {
        return testimonialRepository.findByActiveTrueOrderByDisplayOrderAscIdDesc().stream()
                .map(this::toTestimonialDto).toList();
    }

    @Transactional(readOnly = true)
    public List<TestimonialDto> getAllTestimonialsAdmin() {
        return testimonialRepository.findAllByOrderByDisplayOrderAscIdDesc().stream()
                .map(this::toTestimonialDto).toList();
    }

    @Transactional
    public TestimonialDto createTestimonial(TestimonialDto dto) {
        Testimonial t = new Testimonial();
        applyTestimonialDto(t, dto);
        return toTestimonialDto(testimonialRepository.save(t));
    }

    @Transactional
    public TestimonialDto updateTestimonial(Long id, TestimonialDto dto) {
        Testimonial t = testimonialRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Testimonial not found."));
        applyTestimonialDto(t, dto);
        return toTestimonialDto(testimonialRepository.save(t));
    }

    @Transactional
    public void deleteTestimonial(Long id) {
        Testimonial t = testimonialRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Testimonial not found."));
        testimonialRepository.delete(t);
    }

    private void applyTestimonialDto(Testimonial t, TestimonialDto dto) {
        t.setPatientName(dto.getPatientName().trim());
        t.setTreatmentOrDepartment(dto.getTreatmentOrDepartment());
        t.setRating(dto.getRating());
        t.setQuote(dto.getQuote().trim());
        t.setAvatarUrl(dto.getAvatarUrl());
        t.setFeatured(dto.isFeatured());
        t.setActive(dto.isActive());
        t.setDisplayOrder(dto.getDisplayOrder());
    }

    private TestimonialDto toTestimonialDto(Testimonial t) {
        TestimonialDto dto = new TestimonialDto();
        dto.setId(t.getId());
        dto.setPatientName(t.getPatientName());
        dto.setTreatmentOrDepartment(t.getTreatmentOrDepartment());
        dto.setRating(t.getRating());
        dto.setQuote(t.getQuote());
        dto.setAvatarUrl(t.getAvatarUrl());
        dto.setFeatured(t.isFeatured());
        dto.setActive(t.isActive());
        dto.setDisplayOrder(t.getDisplayOrder());
        return dto;
    }

    // --- Gallery ---
    @Transactional(readOnly = true)
    public List<GalleryImageDto> getActiveGallery() {
        return galleryRepository.findByActiveTrueOrderByDisplayOrderAscIdDesc().stream()
                .map(this::toGalleryDto).toList();
    }

    @Transactional(readOnly = true)
    public List<GalleryImageDto> getAllGalleryAdmin() {
        return galleryRepository.findAllByOrderByDisplayOrderAscIdDesc().stream()
                .map(this::toGalleryDto).toList();
    }

    @Transactional
    public GalleryImageDto createGalleryImage(GalleryImageDto dto) {
        GalleryImage img = new GalleryImage();
        applyGalleryDto(img, dto);
        return toGalleryDto(galleryRepository.save(img));
    }

    @Transactional
    public GalleryImageDto updateGalleryImage(Long id, GalleryImageDto dto) {
        GalleryImage img = galleryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Gallery image not found."));
        applyGalleryDto(img, dto);
        return toGalleryDto(galleryRepository.save(img));
    }

    @Transactional
    public void deleteGalleryImage(Long id) {
        GalleryImage img = galleryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Gallery image not found."));
        galleryRepository.delete(img);
    }

    private void applyGalleryDto(GalleryImage img, GalleryImageDto dto) {
        img.setTitle(dto.getTitle().trim());
        img.setDescription(dto.getDescription());
        img.setCategory(dto.getCategory().trim());
        img.setImageUrl(dto.getImageUrl().trim());
        img.setActive(dto.isActive());
        img.setDisplayOrder(dto.getDisplayOrder());
    }

    private GalleryImageDto toGalleryDto(GalleryImage img) {
        GalleryImageDto dto = new GalleryImageDto();
        dto.setId(img.getId());
        dto.setTitle(img.getTitle());
        dto.setDescription(img.getDescription());
        dto.setCategory(img.getCategory());
        dto.setImageUrl(img.getImageUrl());
        dto.setActive(img.isActive());
        dto.setDisplayOrder(img.getDisplayOrder());
        return dto;
    }

    // --- Website Pages ---
    @Transactional(readOnly = true)
    public List<WebsitePageDto> getPublishedPages() {
        return pageRepository.findByPublishedTrueOrderByTitleAsc().stream()
                .map(this::toPageDto).toList();
    }

    @Transactional(readOnly = true)
    public WebsitePageDto getPublishedPageBySlug(String slug) {
        WebsitePage page = pageRepository.findBySlugAndPublishedTrue(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Page not found."));
        return toPageDto(page);
    }

    @Transactional(readOnly = true)
    public List<WebsitePageDto> getAllPagesAdmin() {
        return pageRepository.findAllByOrderByIdAsc().stream()
                .map(this::toPageDto).toList();
    }

    @Transactional
    public WebsitePageDto createPage(WebsitePageDto dto) {
        WebsitePage page = new WebsitePage();
        page.setSlug(SlugUtil.toSlug(dto.getSlug(), "page"));
        applyPageDto(page, dto);
        return toPageDto(pageRepository.save(page));
    }

    @Transactional
    public WebsitePageDto updatePage(Long id, WebsitePageDto dto) {
        WebsitePage page = pageRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Website page not found."));
        if (!page.isSystemPage() && dto.getSlug() != null && !dto.getSlug().isBlank()) {
            page.setSlug(SlugUtil.toSlug(dto.getSlug(), "page"));
        }
        applyPageDto(page, dto);
        return toPageDto(pageRepository.save(page));
    }

    @Transactional
    public void deletePage(Long id) {
        WebsitePage page = pageRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Website page not found."));
        pageRepository.delete(page);
    }

    private void applyPageDto(WebsitePage page, WebsitePageDto dto) {
        page.setTitle(dto.getTitle().trim());
        page.setSubtitle(dto.getSubtitle());
        page.setContentHtml(dto.getContentHtml());
        page.setPublished(dto.isPublished());
    }

    private WebsitePageDto toPageDto(WebsitePage p) {
        WebsitePageDto dto = new WebsitePageDto();
        dto.setId(p.getId());
        dto.setSlug(p.getSlug());
        dto.setTitle(p.getTitle());
        dto.setSubtitle(p.getSubtitle());
        dto.setContentHtml(p.getContentHtml());
        dto.setPublished(p.isPublished());
        dto.setSystemPage(p.isSystemPage());
        dto.setUpdatedAt(p.getUpdatedAt());
        return dto;
    }

    // --- SEO Settings ---
    @Transactional(readOnly = true)
    public SeoSettingDto getSeoBySlug(String pageSlug) {
        return seoRepository.findByPageSlug(pageSlug).map(this::toSeoDto).orElse(null);
    }

    @Transactional(readOnly = true)
    public List<SeoSettingDto> getAllSeoAdmin() {
        return seoRepository.findAllByOrderByPageSlugAsc().stream().map(this::toSeoDto).toList();
    }

    @Transactional
    public SeoSettingDto saveSeo(SeoSettingDto dto) {
        SeoSetting seo = (dto.getId() != null)
                ? seoRepository.findById(dto.getId()).orElse(new SeoSetting())
                : seoRepository.findByPageSlug(dto.getPageSlug().trim()).orElse(new SeoSetting());
        seo.setPageSlug(dto.getPageSlug().trim().toLowerCase());
        seo.setPageTitle(dto.getPageTitle().trim());
        seo.setMetaDescription(dto.getMetaDescription());
        seo.setMetaKeywords(dto.getMetaKeywords());
        seo.setOgTitle(dto.getOgTitle());
        seo.setOgDescription(dto.getOgDescription());
        seo.setOgImageUrl(dto.getOgImageUrl());
        return toSeoDto(seoRepository.save(seo));
    }

    @Transactional
    public void deleteSeo(Long id) {
        SeoSetting seo = seoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SEO setting not found."));
        seoRepository.delete(seo);
    }

    private SeoSettingDto toSeoDto(SeoSetting s) {
        SeoSettingDto dto = new SeoSettingDto();
        dto.setId(s.getId());
        dto.setPageSlug(s.getPageSlug());
        dto.setPageTitle(s.getPageTitle());
        dto.setMetaDescription(s.getMetaDescription());
        dto.setMetaKeywords(s.getMetaKeywords());
        dto.setOgTitle(s.getOgTitle());
        dto.setOgDescription(s.getOgDescription());
        dto.setOgImageUrl(s.getOgImageUrl());
        return dto;
    }
}
