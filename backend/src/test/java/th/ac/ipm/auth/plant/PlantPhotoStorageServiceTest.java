package th.ac.ipm.auth.plant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import th.ac.ipm.auth.plant.exception.PlantException;
import th.ac.ipm.auth.plant.service.PlantPhotoStorageService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PlantPhotoStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void storeAll_validPngAndJpeg_savesWithUuidNames() {
        PlantPhotoStorageService service = new PlantPhotoStorageService(tempDir.toString());

        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00};
        byte[] jpgBytes = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00};

        MockMultipartFile png = new MockMultipartFile("photos", "leaf.png", "image/png", pngBytes);
        MockMultipartFile jpg = new MockMultipartFile("photos", "rice.jpeg", "image/jpeg", jpgBytes);

        List<String> urls = service.storeAll(new MultipartFile[]{png, jpg});

        assertEquals(2, urls.size());
        assertTrue(urls.get(0).matches("^/uploads/plants/[0-9a-f\\-]+\\.png$"));
        assertTrue(urls.get(1).matches("^/uploads/plants/[0-9a-f\\-]+\\.jpg$"));
        assertTrue(Files.exists(service.getPlantUploadDir().resolve(urls.get(0).replace("/uploads/plants/", ""))));
    }

    @Test
    void storeAll_spoofedExtensionWithTextContent_throws400() {
        PlantPhotoStorageService service = new PlantPhotoStorageService(tempDir.toString());
        MockMultipartFile fakeJpg = new MockMultipartFile(
                "photos", "fake.jpg", "image/jpeg", "not-an-image".getBytes()
        );

        PlantException ex = assertThrows(PlantException.class, () -> service.storeAll(new MultipartFile[]{fakeJpg}));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals("ไฟล์รูปภาพไม่รองรับหรือขนาดเกินกำหนด (รองรับ JPG/PNG ไม่เกิน 5MB)", ex.getMessage());
    }

    @Test
    void storeAll_oversizedFile_throws400() {
        PlantPhotoStorageService service = new PlantPhotoStorageService(tempDir.toString());
        byte[] tooBig = new byte[(int) PlantPhotoStorageService.MAX_PHOTO_BYTES + 1];
        tooBig[0] = (byte) 0xFF;
        tooBig[1] = (byte) 0xD8;
        tooBig[2] = (byte) 0xFF;
        MockMultipartFile bigFile = new MockMultipartFile("photos", "big.jpg", "image/jpeg", tooBig);

        PlantException ex = assertThrows(PlantException.class, () -> service.storeAll(new MultipartFile[]{bigFile}));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }
}
