package com.shreya.hospital.service;

import com.shreya.hospital.config.AppProperties;
import com.shreya.hospital.exception.FileValidationException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final long MAX_FILE_BYTES = 5L * 1024 * 1024; // 5 MB
    private static final Set<String> ALLOWED_FOLDERS = Set.of(
        "doctors", "specialties", "services", "facilities", "gallery", "branding", "banners", "general"
    );

    private final Path uploadRoot;

    public FileStorageService(AppProperties appProperties) {
        this.uploadRoot = Paths.get(appProperties.getUploadDir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadRoot);
        } catch (IOException e) {
            throw new IllegalStateException("Could not initialize upload directory: " + this.uploadRoot, e);
        }
    }

    public String storeImage(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new FileValidationException("Please select an image file to upload.");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new FileValidationException("Image size must not exceed 5 MB.");
        }

        String safeFolder = sanitizeFolder(folder);
        String detectedExt = detectImageExtension(file);
        if (detectedExt == null) {
            throw new FileValidationException("Invalid image file. Only PNG, JPEG, GIF, and WEBP images are allowed.");
        }

        String filename = UUID.randomUUID().toString().replace("-", "") + "." + detectedExt;
        Path folderPath = uploadRoot.resolve(safeFolder).normalize();
        if (!folderPath.startsWith(uploadRoot)) {
            throw new FileValidationException("Invalid upload folder.");
        }

        try {
            Files.createDirectories(folderPath);
            Path target = folderPath.resolve(filename).normalize();
            if (!target.startsWith(folderPath)) {
                throw new FileValidationException("Invalid target path.");
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return "/uploads/" + safeFolder + "/" + filename;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to store uploaded image.", e);
        }
    }

    public boolean deleteUploadedFile(String urlPath) {
        if (urlPath == null || !urlPath.startsWith("/uploads/")) {
            return false;
        }
        String rel = urlPath.substring("/uploads/".length());
        Path target = uploadRoot.resolve(rel).normalize();
        if (!target.startsWith(uploadRoot)) {
            return false;
        }
        try {
            return Files.deleteIfExists(target);
        } catch (IOException e) {
            return false;
        }
    }

    private String sanitizeFolder(String folder) {
        if (folder == null || folder.isBlank()) return "general";
        String clean = folder.trim().toLowerCase(Locale.ENGLISH).replaceAll("[^a-z0-9_-]", "");
        return ALLOWED_FOLDERS.contains(clean) ? clean : "general";
    }

    /**
     * Validates actual file magic bytes rather than trusting filename extension or Content-Type.
     */
    private String detectImageExtension(MultipartFile file) {
        try (InputStream is = file.getInputStream()) {
            byte[] header = new byte[12];
            int read = is.read(header);
            if (read < 4) return null;

            // PNG: 89 50 4E 47 0D 0A 1A 0A
            if (read >= 8
                    && (header[0] & 0xFF) == 0x89 && header[1] == 0x50
                    && header[2] == 0x4E && header[3] == 0x47
                    && header[4] == 0x0D && header[5] == 0x0A
                    && header[6] == 0x1A && header[7] == 0x0A) {
                return "png";
            }
            // JPEG: FF D8 FF
            if ((header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF) {
                return "jpg";
            }
            // GIF: GIF87a or GIF89a
            if (read >= 6 && header[0] == 'G' && header[1] == 'I' && header[2] == 'F' && header[3] == '8'
                    && (header[4] == '7' || header[4] == '9') && header[5] == 'a') {
                return "gif";
            }
            // WEBP: RIFF....WEBP
            if (read >= 12 && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                    && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P') {
                return "webp";
            }
            return null;
        } catch (IOException e) {
            return null;
        }
    }
}
