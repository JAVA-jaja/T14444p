package th.ac.ipm.auth.plant.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import th.ac.ipm.auth.plant.exception.PlantException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class PlantPhotoStorageService {

    public static final long MAX_PHOTO_BYTES = 5L * 1024 * 1024;
    private static final String INVALID_PHOTO_MSG =
            "ไฟล์รูปภาพไม่รองรับหรือขนาดเกินกำหนด (รองรับ JPG/PNG ไม่เกิน 5MB)";

    private final Path plantUploadDir;

    public PlantPhotoStorageService(@Value("${app.upload-dir:uploads}") String uploadDir) {
        this.plantUploadDir = Paths.get(uploadDir).toAbsolutePath().normalize().resolve("plants");
    }

    public List<String> storeAll(MultipartFile[] photos) {
        if (photos == null || photos.length == 0) {
            return List.of();
        }
        List<MultipartFile> nonEmpty = new ArrayList<>();
        List<String> extensions = new ArrayList<>();
        for (MultipartFile photo : photos) {
            if (photo == null || photo.isEmpty()) {
                continue;
            }
            extensions.add(validateAndDetectExtension(photo));
            nonEmpty.add(photo);
        }
        if (nonEmpty.isEmpty()) {
            return List.of();
        }

        List<String> urls = new ArrayList<>();
        try {
            Files.createDirectories(plantUploadDir);
            for (int i = 0; i < nonEmpty.size(); i++) {
                String filename = UUID.randomUUID() + extensions.get(i);
                Path target = plantUploadDir.resolve(filename);
                try (InputStream in = nonEmpty.get(i).getInputStream()) {
                    Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
                }
                urls.add("/uploads/plants/" + filename);
            }
            return urls;
        } catch (IOException ex) {
            throw new RuntimeException("ไม่สามารถบันทึกรูปภาพได้", ex);
        }
    }

    public String validateAndDetectExtension(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > MAX_PHOTO_BYTES) {
            throw new PlantException(HttpStatus.BAD_REQUEST, INVALID_PHOTO_MSG);
        }
        byte[] header = new byte[8];
        int read;
        try (InputStream in = file.getInputStream()) {
            read = in.readNBytes(header, 0, header.length);
        } catch (IOException ex) {
            throw new PlantException(HttpStatus.BAD_REQUEST, INVALID_PHOTO_MSG);
        }

        if (isJpeg(header, read)) {
            return ".jpg";
        }
        if (isPng(header, read)) {
            return ".png";
        }
        throw new PlantException(HttpStatus.BAD_REQUEST, INVALID_PHOTO_MSG);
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

    public Path getPlantUploadDir() {
        return plantUploadDir;
    }
}
