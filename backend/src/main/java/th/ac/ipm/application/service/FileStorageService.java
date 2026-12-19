package th.ac.ipm.application.service;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.application.dto.UploadedFileResponse;

/** Stores and serves uploaded application documents safely on local disk. */
@Service
public class FileStorageService {
    private static final Set<String> ALLOWED_EXT = Set.of("pdf", "jpg", "jpeg", "png");
    private static final long MAX_BYTES = 10L * 1024 * 1024;

    private final Path rootDir;

    public FileStorageService(@Value("${app.upload.dir:./uploads}") String uploadDir) {
        this.rootDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public UploadedFileResponse store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "กรุณาเลือกไฟล์เอกสารที่ต้องการอัปโหลด");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ขนาดไฟล์เกินกำหนด (สูงสุด 10 MB ต่อไฟล์)");
        }

        String originalName = Paths.get(file.getOriginalFilename() != null ? file.getOriginalFilename() : "document").getFileName().toString();
        String ext = extractExtension(originalName);
        if (!ALLOWED_EXT.contains(ext)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ชนิดไฟล์ไม่รองรับ กรุณาอัปโหลดไฟล์ PDF, JPG หรือ PNG เท่านั้น");
        }

        String normalizedType = "jpeg".equals(ext) ? "JPG" : ext.toUpperCase();
        String storedName = UUID.randomUUID() + "." + ext;

        try {
            Files.createDirectories(rootDir);
            Path target = rootDir.resolve(storedName).normalize();
            if (!target.startsWith(rootDir)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ชื่อไฟล์ไม่ถูกต้อง");
            }
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "ไม่สามารถบันทึกไฟล์เอกสารได้");
        }

        return new UploadedFileResponse(
                originalName,
                "/api/applications/files/" + storedName,
                normalizedType,
                Instant.now()
        );
    }

    public StoredFile load(String storedName) {
        if (storedName == null || storedName.isBlank() || storedName.contains("..") || storedName.contains("/") || storedName.contains("\\")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ชื่อไฟล์ไม่ถูกต้อง");
        }
        Path file = rootDir.resolve(storedName).normalize();
        if (!file.startsWith(rootDir) || !Files.exists(file) || !Files.isRegularFile(file)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "ไม่พบไฟล์เอกสารที่ร้องขอ");
        }
        try {
            Resource resource = new UrlResource(file.toUri());
            MediaType mediaType = mediaTypeFor(extractExtension(storedName));
            return new StoredFile(resource, mediaType, storedName);
        } catch (MalformedURLException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "ไม่สามารถเปิดไฟล์เอกสารได้");
        }
    }

    private String extractExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) return "";
        return filename.substring(idx + 1).toLowerCase();
    }

    private MediaType mediaTypeFor(String ext) {
        return switch (ext) {
            case "pdf" -> MediaType.APPLICATION_PDF;
            case "png" -> MediaType.IMAGE_PNG;
            case "jpg", "jpeg" -> MediaType.IMAGE_JPEG;
            default -> MediaType.APPLICATION_OCTET_STREAM;
        };
    }

    public record StoredFile(Resource resource, MediaType mediaType, String filename) {}
}
