package com.shreya.hospital.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String uploadDir = "./uploads";
    private Cors cors = new Cors();
    private Seed seed = new Seed();
    private Pagination pagination = new Pagination();

    public String getUploadDir() {
        return uploadDir;
    }

    public void setUploadDir(String uploadDir) {
        this.uploadDir = uploadDir;
    }

    public Cors getCors() {
        return cors;
    }

    public void setCors(Cors cors) {
        this.cors = cors;
    }

    public Seed getSeed() {
        return seed;
    }

    public void setSeed(Seed seed) {
        this.seed = seed;
    }

    public Pagination getPagination() {
        return pagination;
    }

    public void setPagination(Pagination pagination) {
        this.pagination = pagination;
    }

    public static class Cors {
        private List<String> allowedOrigins = new ArrayList<>(List.of("http://localhost:8080"));

        public List<String> getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(List<String> allowedOrigins) {
            this.allowedOrigins = allowedOrigins;
        }
    }

    public static class Seed {
        private String webDataDir = "web/data";
        private String privateDir = "private";
        private String initAdminUser = "admin";
        private String initAdminPassword = "";
        private String initAdminEmail = "admin@shreyahospital.com";

        public String getWebDataDir() {
            return webDataDir;
        }

        public void setWebDataDir(String webDataDir) {
            this.webDataDir = webDataDir;
        }

        public String getPrivateDir() {
            return privateDir;
        }

        public void setPrivateDir(String privateDir) {
            this.privateDir = privateDir;
        }

        public String getInitAdminUser() {
            return initAdminUser;
        }

        public void setInitAdminUser(String initAdminUser) {
            this.initAdminUser = initAdminUser;
        }

        public String getInitAdminPassword() {
            return initAdminPassword;
        }

        public void setInitAdminPassword(String initAdminPassword) {
            this.initAdminPassword = initAdminPassword;
        }

        public String getInitAdminEmail() {
            return initAdminEmail;
        }

        public void setInitAdminEmail(String initAdminEmail) {
            this.initAdminEmail = initAdminEmail;
        }
    }

    public static class Pagination {
        private int defaultSize = 20;
        private int maxSize = 100;

        public int getDefaultSize() {
            return defaultSize;
        }

        public void setDefaultSize(int defaultSize) {
            this.defaultSize = defaultSize;
        }

        public int getMaxSize() {
            return maxSize;
        }

        public void setMaxSize(int maxSize) {
            this.maxSize = maxSize;
        }
    }
}
