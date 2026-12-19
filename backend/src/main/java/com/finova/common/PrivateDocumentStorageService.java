package com.finova.common;

import com.finova.exception.BadRequestException;
import com.finova.exception.ResourceNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class PrivateDocumentStorageService {

    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024L * 1024L; // 5 MB
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "jpg", "jpeg", "png");
    private static final Map<String, String> EXTENSION_TO_MIME = Map.of(
            "pdf", "application/pdf",
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "png", "image/png"
    );

    private final Path rootStoragePath;

    public PrivateDocumentStorageService(@Value("${finova.storage.kyc-path:./storage/kyc-documents}") String basePath) {
        this.rootStoragePath = Paths.get(basePath).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.rootStoragePath);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize private document storage directory", ex);
        }
    }

    public StoredDocumentResult store(MultipartFile file, String subFolder) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select a non-empty file to upload.");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException("File size exceeds maximum allowed limit of 5 MB.");
        }

        String rawName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "document";
        String sanitizedDisplay = sanitizeFilename(Paths.get(rawName).getFileName().toString());
        String extension = extractExtension(sanitizedDisplay);

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BadRequestException("Unsupported file format. Only PDF, JPG, and PNG files are allowed.");
        }

        validateMagicBytes(file, extension);

        String normalizedSub = subFolder.replaceAll("[^a-zA-Z0-9_-]", "");
        Path folderPath = rootStoragePath.resolve(normalizedSub).normalize();
        if (!folderPath.startsWith(rootStoragePath)) {
            throw new BadRequestException("Invalid storage destination.");
        }

        String storedFilename = normalizedSub + "/" + UUID.randomUUID() + "." + extension;
        Path targetPath = rootStoragePath.resolve(storedFilename).normalize();
        if (!targetPath.startsWith(rootStoragePath)) {
            throw new BadRequestException("Invalid target filename path.");
        }

        try {
            Files.createDirectories(folderPath);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded document safely", ex);
        }

        return new StoredDocumentResult(
                sanitizedDisplay,
                storedFilename,
                EXTENSION_TO_MIME.get(extension),
                file.getSize()
        );
    }

    public Resource loadAsResource(String storedFilename) {
        if (storedFilename == null || storedFilename.isBlank() || storedFilename.contains("..")) {
            throw new BadRequestException("Invalid document reference.");
        }
        Path filePath = rootStoragePath.resolve(storedFilename).normalize();
        if (!filePath.startsWith(rootStoragePath) || !Files.exists(filePath)) {
            throw new ResourceNotFoundException("Stored document file not found.");
        }
        try {
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Stored document file is unreadable.");
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Invalid stored document URI.");
        }
    }

    private String sanitizeFilename(String name) {
        String cleaned = name.replaceAll("[^a-zA-Z0-9._\\- ]", "_").trim();
        if (cleaned.isBlank()) {
            return "document";
        }
        return cleaned.length() > 180 ? cleaned.substring(cleaned.length() - 180) : cleaned;
    }

    private String extractExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) {
            return "";
        }
        return filename.substring(idx + 1).toLowerCase();
    }

    private void validateMagicBytes(MultipartFile file, String extension) {
        try (InputStream is = file.getInputStream()) {
            byte[] header = is.readNBytes(8);
            if (header.length < 4) {
                throw new BadRequestException("Uploaded file is corrupted or too small.");
            }
            if ("pdf".equals(extension)) {
                boolean isPdf = header[0] == '%' && header[1] == 'P' && header[2] == 'D' && header[3] == 'F';
                if (!isPdf) {
                    throw new BadRequestException("File content does not match a valid PDF signature.");
                }
            } else if ("jpg".equals(extension) || "jpeg".equals(extension)) {
                boolean isJpeg = (header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF;
                if (!isJpeg) {
                    throw new BadRequestException("File content does not match a valid JPEG signature.");
                }
            } else if ("png".equals(extension)) {
                boolean isPng = (header[0] & 0xFF) == 0x89 && header[1] == 'P' && header[2] == 'N' && header[3] == 'G';
                if (!isPng) {
                    throw new BadRequestException("File content does not match a valid PNG signature.");
                }
            }
        } catch (IOException ex) {
            throw new BadRequestException("Unable to inspect uploaded file.");
        }
    }

    public record StoredDocumentResult(
            String originalFilename,
            String storedFilename,
            String contentType,
            long fileSizeBytes
    ) {
    }
}
