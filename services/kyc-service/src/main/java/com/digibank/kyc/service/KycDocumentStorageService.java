package com.digibank.kyc.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

/** Stores KYC files outside MongoDB and returns opaque, request-scoped storage keys. */
@Service
public class KycDocumentStorageService {

    private static final long MAX_BYTES = 10L * 1024 * 1024;
    private final Path root;

    public KycDocumentStorageService(
            @Value("${app.kyc.storage-dir:./data/kyc-documents}") String directory) {
        this.root = Path.of(directory).toAbsolutePath().normalize();
    }

    public StoredDocument store(String requestId, MultipartFile upload) throws IOException {
        if (upload == null || upload.isEmpty()) {
            throw new IllegalArgumentException("Choose a document file before uploading.");
        }
        if (upload.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("The document must be 10 MB or smaller.");
        }

        String originalName = StringUtils.cleanPath(upload.getOriginalFilename() == null
                ? "identity-document" : upload.getOriginalFilename());
        String safeName = Path.of(originalName).getFileName().toString();
        if (safeName.isBlank()) {
            safeName = "identity-document";
        }
        String extension = extension(safeName);
        byte[] bytes = upload.getBytes();
        validateContent(extension, bytes);

        String storedName = UUID.randomUUID() + "." + extension;
        Path requestDirectory = root.resolve(requestId).normalize();
        if (!requestDirectory.startsWith(root)) {
            throw new IllegalArgumentException("Invalid KYC request identifier.");
        }
        Files.createDirectories(requestDirectory);
        Path destination = requestDirectory.resolve(storedName).normalize();
        if (!destination.startsWith(root)) {
            throw new IllegalArgumentException("Invalid document path.");
        }
        Files.copy(new java.io.ByteArrayInputStream(bytes), destination, StandardCopyOption.REPLACE_EXISTING);
        return new StoredDocument(safeName, requestId + "/" + storedName, destination);
    }

    public Path resolve(String storagePath) {
        Path file = root.resolve(storagePath).normalize();
        if (!file.startsWith(root)) {
            throw new IllegalArgumentException("Invalid document path.");
        }
        return file;
    }

    public void delete(String storagePath) throws IOException {
        Files.deleteIfExists(resolve(storagePath));
    }

    public void deleteRequest(String requestId) throws IOException {
        Path directory = root.resolve(requestId).normalize();
        if (directory.startsWith(root) && Files.exists(directory)) {
            try (var paths = Files.walk(directory)) {
                for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    private String extension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        String extension = dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!java.util.Set.of("pdf", "jpg", "jpeg", "png").contains(extension)) {
            throw new IllegalArgumentException("Upload a PDF, JPG, or PNG document.");
        }
        return extension;
    }

    private void validateContent(String extension, byte[] bytes) {
        boolean valid = switch (extension) {
            case "pdf" -> bytes.length >= 5 && bytes[0] == '%' && bytes[1] == 'P'
                    && bytes[2] == 'D' && bytes[3] == 'F' && bytes[4] == '-';
            case "jpg", "jpeg" -> bytes.length >= 3 && (bytes[0] & 0xff) == 0xff
                    && (bytes[1] & 0xff) == 0xd8 && (bytes[2] & 0xff) == 0xff;
            case "png" -> bytes.length >= 8 && (bytes[0] & 0xff) == 0x89 && bytes[1] == 'P'
                    && bytes[2] == 'N' && bytes[3] == 'G';
            default -> false;
        };
        if (!valid) {
            throw new IllegalArgumentException("The file contents do not match its PDF or image type.");
        }
    }

    public record StoredDocument(String fileName, String storagePath, Path absolutePath) { }
}
