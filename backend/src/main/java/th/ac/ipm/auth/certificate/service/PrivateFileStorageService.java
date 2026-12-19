package th.ac.ipm.auth.certificate.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import th.ac.ipm.auth.certificate.exception.CertException;
import th.ac.ipm.auth.certificate.model.StoredFile;
import th.ac.ipm.auth.certificate.repository.StoredFileRepository;
import th.ac.ipm.auth.certificate.security.CertUserPrincipal;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class PrivateFileStorageService {

    public static final long MAX_FILE_BYTES = 10L * 1024 * 1024;
    public static final String INVALID_ATTACHMENT_MSG =
            "ไฟล์เอกสารแนบไม่ถูกต้อง กรุณาอัปโหลดไฟล์ PDF หรือ JPG/PNG ขนาดไม่เกิน 10MB";

    private final Path privateUploadDir;
    private final StoredFileRepository fileRepository;

    public PrivateFileStorageService(
            @Value("${app.upload-dir:uploads}") String uploadDir,
            StoredFileRepository fileRepository
    ) {
        // เก็บนอก static path (/uploads/plants/**) ตามกฎความปลอดภัยหัวข้อ 5.5
        this.privateUploadDir = Paths.get(uploadDir).toAbsolutePath().normalize().resolve("private");
        this.fileRepository = fileRepository;
    }

    public List<StoredFile> storeAttachments(MultipartFile[] files, String ownerId, String category) {
        if (files == null || files.length == 0) {
            return List.of();
        }
        List<MultipartFile> nonEmpty = new ArrayList<>();
        List<DetectedType> types = new ArrayList<>();
        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) {
                continue;
            }
            types.add(validateAndDetectType(file));
            nonEmpty.add(file);
        }
        if (nonEmpty.isEmpty()) {
            return List.of();
        }

        List<StoredFile> saved = new ArrayList<>();
        for (int i = 0; i < nonEmpty.size(); i++) {
            saved.add(persistFile(nonEmpty.get(i), types.get(i), ownerId, category));
        }
        return saved;
    }

    public StoredFile storeSingle(MultipartFile file, String ownerId, String category) {
        if (file == null || file.isEmpty()) {
            throw new CertException(HttpStatus.BAD_REQUEST, INVALID_ATTACHMENT_MSG);
        }
        DetectedType detected = validateAndDetectType(file);
        return persistFile(file, detected, ownerId, category);
    }

    public StoredFile authorizeAndGetMeta(String fileId, CertUserPrincipal user) {
        StoredFile meta = fileRepository.findById(fileId)
                .orElseThrow(() -> new CertException(HttpStatus.NOT_FOUND, "ไม่พบไฟล์เอกสารที่ต้องการ"));

        if (user.isVerifier()) {
            return meta;
        }
        if (user.isFarmer() && user.userId().equals(meta.getOwnerId())) {
            return meta;
        }
        throw new CertException(HttpStatus.FORBIDDEN, "ไม่มีสิทธิ์ดาวน์โหลดไฟล์เอกสารนี้");
    }

    public Resource loadAsResource(StoredFile meta) {
        try {
            Path target = privateUploadDir.resolve(meta.getStoredName()).normalize();
            if (!target.startsWith(privateUploadDir)) {
                throw new CertException(HttpStatus.FORBIDDEN, "เส้นทางไฟล์ไม่ถูกต้อง");
            }
            Resource resource = new UrlResource(target.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new CertException(HttpStatus.NOT_FOUND, "ไม่พบไฟล์เอกสารในระบบจัดเก็บ");
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw new CertException(HttpStatus.NOT_FOUND, "ไม่พบไฟล์เอกสารในระบบจัดเก็บ");
        }
    }

    public DetectedType validateAndDetectType(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > MAX_FILE_BYTES) {
            throw new CertException(HttpStatus.BAD_REQUEST, INVALID_ATTACHMENT_MSG);
        }
        byte[] header = new byte[8];
        int read;
        try (InputStream in = file.getInputStream()) {
            read = in.readNBytes(header, 0, header.length);
        } catch (IOException ex) {
            throw new CertException(HttpStatus.BAD_REQUEST, INVALID_ATTACHMENT_MSG);
        }

        if (isPdf(header, read)) {
            return new DetectedType(".pdf", "application/pdf");
        }
        if (isJpeg(header, read)) {
            return new DetectedType(".jpg", "image/jpeg");
        }
        if (isPng(header, read)) {
            return new DetectedType(".png", "image/png");
        }
        throw new CertException(HttpStatus.BAD_REQUEST, INVALID_ATTACHMENT_MSG);
    }

    private StoredFile persistFile(MultipartFile file, DetectedType detected, String ownerId, String category) {
        try {
            Files.createDirectories(privateUploadDir);
            String storedName = UUID.randomUUID() + detected.ext();
            Path target = privateUploadDir.resolve(storedName);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }

            StoredFile meta = new StoredFile();
            meta.setOwnerId(ownerId);
            meta.setCategory(category);
            meta.setOriginalName(StringUtils.cleanPath(
                    file.getOriginalFilename() != null ? file.getOriginalFilename() : storedName));
            meta.setStoredName(storedName);
            meta.setContentType(detected.contentType());
            meta.setSize(file.getSize());
            meta.setUploadedAt(Instant.now());
            return fileRepository.save(meta);
        } catch (IOException ex) {
            throw new RuntimeException("ไม่สามารถบันทึกไฟล์เอกสารได้", ex);
        }
    }

    private boolean isPdf(byte[] b, int len) {
        return len >= 5
                && b[0] == 0x25 // %
                && b[1] == 0x50 // P
                && b[2] == 0x44 // D
                && b[3] == 0x46 // F
                && b[4] == 0x2D; // -
    }

    private boolean isJpeg(byte[] b, int len) {
        return len >= 3
                && (b[0] & 0xFF) == 0xFF
                && (b[1] & 0xFF) == 0xD8
                && (b[2] & 0xFF) == 0xFF;
    }

    private boolean isPng(byte[] b, int len) {
        return len >= 8
                && (b[0] & 0xFF) == 0x89
                && b[1] == 0x50
                && b[2] == 0x4E
                && b[3] == 0x47
                && (b[4] & 0xFF) == 0x0D
                && (b[5] & 0xFF) == 0x0A
                && (b[6] & 0xFF) == 0x1A
                && (b[7] & 0xFF) == 0x0A;
    }

    public record DetectedType(String ext, String contentType) {
    }
}
