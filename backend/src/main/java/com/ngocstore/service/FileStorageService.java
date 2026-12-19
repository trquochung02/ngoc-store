package com.ngocstore.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_IMAGE_EXT = Set.of(".jpg", ".jpeg", ".png", ".webp", ".gif");
    private static final Set<String> ALLOWED_VIDEO_EXT = Set.of(".mp4", ".webm", ".mov");

    private final Path uploadLocation;

    public FileStorageService(@Value("${app.upload.dir:./uploads}") String uploadDir) {
        this.uploadLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadLocation);
        } catch (Exception ex) {
            throw new RuntimeException("Could not create upload directory", ex);
        }
    }

    public Map<String, String> storeMediaFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Tệp tải lên bị trống!");
        }

        String originalFilename = StringUtils.cleanPath(
                file.getOriginalFilename() != null ? file.getOriginalFilename() : "upload.jpg");
        if (originalFilename.contains("..")) {
            throw new IllegalArgumentException("Tên tệp không hợp lệ!");
        }

        String extension = "";
        int dotIndex = originalFilename.lastIndexOf('.');
        if (dotIndex >= 0) {
            extension = originalFilename.substring(dotIndex).toLowerCase();
        }

        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase() : "";
        boolean isImage = ALLOWED_IMAGE_EXT.contains(extension) && (contentType.isEmpty() || contentType.startsWith("image/"));
        boolean isVideo = ALLOWED_VIDEO_EXT.contains(extension) && (contentType.isEmpty() || contentType.startsWith("video/"));

        if (!isImage && !isVideo) {
            throw new IllegalArgumentException(
                    "Định dạng tệp không được hỗ trợ! Chỉ chấp nhận ảnh (.jpg, .png, .webp) hoặc video soi ngọc (.mp4, .webm, .mov).");
        }

        String storedFileName = UUID.randomUUID() + extension;

        try {
            Path targetLocation = this.uploadLocation.resolve(storedFileName).normalize();
            if (!targetLocation.startsWith(this.uploadLocation)) {
                throw new SecurityException("Đường dẫn lưu tệp không hợp lệ!");
            }
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetLocation, StandardCopyOption.REPLACE_EXISTING);
            }
            return Map.of(
                    "url", "/uploads/" + storedFileName,
                    "mediaType", isVideo ? "VIDEO" : "IMAGE"
            );
        } catch (IOException ex) {
            throw new RuntimeException("Không thể lưu tệp " + originalFilename, ex);
        }
    }
}
