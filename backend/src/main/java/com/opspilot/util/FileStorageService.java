package com.opspilot.util;

import com.opspilot.exception.BusinessException;
import com.opspilot.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "png", "jpg", "jpeg", "gif", "webp",
            "pdf", "txt", "log", "csv", "json",
            "doc", "docx", "xls", "xlsx", "zip"
    );

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/png", "image/jpeg", "image/gif", "image/webp",
            "application/pdf", "text/plain", "text/csv", "application/json",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.ms-excel",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "application/zip", "application/x-zip-compressed"
    );

    private final Path rootLocation;
    private final long maxFileSizeBytes;

    public FileStorageService(
            @Value("${opspilot.storage.location:./uploads}") String storageLocation,
            @Value("${opspilot.storage.max-file-size-bytes:10485760}") long maxFileSizeBytes
    ) {
        this.rootLocation = Paths.get(storageLocation).toAbsolutePath().normalize();
        this.maxFileSizeBytes = maxFileSizeBytes;
        try {
            Files.createDirectories(this.rootLocation);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize attachment storage directory", ex);
        }
    }

    public StoredFileResult store(MultipartFile file, Long ticketId) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Uploaded file must not be empty", HttpStatus.BAD_REQUEST);
        }
        if (file.getSize() > maxFileSizeBytes) {
            throw new BusinessException("File exceeds maximum allowed size of " + (maxFileSizeBytes / (1024 * 1024)) + " MB",
                    HttpStatus.PAYLOAD_TOO_LARGE);
        }

        String originalName = StringUtils.cleanPath(file.getOriginalFilename() != null ? file.getOriginalFilename() : "file");
        if (originalName.contains("..") || originalName.contains("/") || originalName.contains("\\")) {
            throw new BusinessException("Invalid filename", HttpStatus.BAD_REQUEST);
        }

        String extension = extractExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException("Unsupported file extension: ." + extension, HttpStatus.BAD_REQUEST);
        }

        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase() : "application/octet-stream";
        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new BusinessException("Unsupported file content type: " + contentType, HttpStatus.BAD_REQUEST);
        }

        String storedFilename = UUID.randomUUID() + "." + extension;
        Path ticketDir = rootLocation.resolve("ticket-" + ticketId).normalize();
        if (!ticketDir.startsWith(rootLocation)) {
            throw new BusinessException("Invalid storage path", HttpStatus.BAD_REQUEST);
        }

        try {
            Files.createDirectories(ticketDir);
            Path targetFile = ticketDir.resolve(storedFilename).normalize();
            if (!targetFile.startsWith(ticketDir)) {
                throw new BusinessException("Path traversal detected", HttpStatus.BAD_REQUEST);
            }
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetFile, StandardCopyOption.REPLACE_EXISTING);
            }
            String relativePath = rootLocation.relativize(targetFile).toString();
            return new StoredFileResult(originalName, storedFilename, contentType, file.getSize(), relativePath);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store attachment", ex);
        }
    }

    public Resource loadAsResource(String relativePath) {
        try {
            Path resolved = rootLocation.resolve(relativePath).normalize();
            if (!resolved.startsWith(rootLocation)) {
                throw new BusinessException("Invalid file path", HttpStatus.FORBIDDEN);
            }
            Resource resource = new UrlResource(resolved.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Attachment file not found on storage");
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Attachment file not found");
        }
    }

    private String extractExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) {
            return "";
        }
        return filename.substring(idx + 1).toLowerCase();
    }

    public record StoredFileResult(
            String originalFilename,
            String storedFilename,
            String contentType,
            long fileSize,
            String relativeStoragePath
    ) {}
}
