package com.shreya.hospital.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final AppProperties appProperties;

    public WebMvcConfig(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        // Additional dynamic CMS pages
        registry.addViewController("/services").setViewName("forward:/services.html");
        registry.addViewController("/gallery").setViewName("forward:/gallery.html");
        registry.addViewController("/terms").setViewName("forward:/terms.html");
        registry.addViewController("/page").setViewName("forward:/page.html");

        // Admin clean URLs
        registry.addViewController("/admin").setViewName("forward:/admin/login.html");
        registry.addViewController("/admin/").setViewName("forward:/admin/login.html");
        registry.addViewController("/admin/login").setViewName("forward:/admin/login.html");
        registry.addViewController("/admin/dashboard").setViewName("forward:/admin/dashboard.html");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path uploadPath = Paths.get(appProperties.getUploadDir()).toAbsolutePath().normalize();
        String location = uploadPath.toUri().toString();
        if (!location.endsWith("/")) {
            location += "/";
        }
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(location);
    }
}
