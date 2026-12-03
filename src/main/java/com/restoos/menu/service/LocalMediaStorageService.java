package com.restoos.menu.service;

import com.restoos.shared.domain.DomainException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;

/**
 * Local file storage for menu item photography with size, MIME, magic-byte, and path-traversal checks (ADR-010).
 */
@Service
public class LocalMediaStorageService implements MediaStorage {

    private static final long MAX_BYTES = 2L * 1024L * 1024L;
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of("image/png", "image/jpeg", "image/webp");

    private final Path uploadRoot;

    public LocalMediaStorageService(@Value("${restoos.media.upload-dir:./uploads/menu}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Override
    public String storeMenuImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw DomainException.badRequest("EMPTY_MEDIA_FILE", "Uploaded image file must not be empty");
        }
        if (file.getSize() > MAX_BYTES) {
            throw DomainException.badRequest("MEDIA_TOO_LARGE", "Menu image must be 2 MB or smaller");
        }
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase() : "";
        if (!ALLOWED_MIME_TYPES.contains(contentType)) {
            throw DomainException.badRequest("UNSUPPORTED_MEDIA_TYPE", "Only PNG, JPEG, and WebP images are supported");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read uploaded menu image", ex);
        }

        String safeExtension = detectSafeImageExtension(bytes);
        if (safeExtension == null || !matchesDeclaredMime(contentType, safeExtension)) {
            throw DomainException.badRequest("INVALID_MEDIA_SIGNATURE", "File contents do not match an allowed image signature");
        }

        String filename = UUID.randomUUID() + "." + safeExtension;
        try {
            Files.createDirectories(uploadRoot);
            Path destination = uploadRoot.resolve(filename).normalize();
            if (!destination.startsWith(uploadRoot)) {
                throw DomainException.badRequest("INVALID_MEDIA_PATH", "Invalid storage destination");
            }
            Files.write(destination, bytes);
            return "/images/menu/" + filename;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to persist uploaded menu image", ex);
        }
    }

    @Override
    public Resource loadMenuImage(String filename) {
        if (filename == null || filename.isBlank() || filename.contains("/") || filename.contains("\\") || filename.contains("..")) {
            throw DomainException.badRequest("INVALID_MEDIA_NAME", "Invalid image filename");
        }
        Path candidate = uploadRoot.resolve(filename).normalize();
        if (!candidate.startsWith(uploadRoot) || !Files.exists(candidate) || !Files.isRegularFile(candidate)) {
            throw DomainException.notFound("MEDIA_NOT_FOUND", "Menu image not found");
        }
        try {
            return new UrlResource(candidate.toUri());
        } catch (MalformedURLException ex) {
            throw DomainException.notFound("MEDIA_NOT_FOUND", "Menu image not found");
        }
    }

    private static String detectSafeImageExtension(byte[] bytes) {
        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47
                && bytes[4] == 0x0D && bytes[5] == 0x0A && bytes[6] == 0x1A && bytes[7] == 0x0A) {
            return "png";
        }
        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return "webp";
        }
        return null;
    }

    private static boolean matchesDeclaredMime(String contentType, String ext) {
        return switch (ext) {
            case "png" -> "image/png".equals(contentType);
            case "jpg" -> "image/jpeg".equals(contentType);
            case "webp" -> "image/webp".equals(contentType);
            default -> false;
        };
    }
}
