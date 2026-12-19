package th.ac.ipm.auth.plant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import th.ac.ipm.auth.TestSummaryExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import th.ac.ipm.auth.plant.dto.PlantVarietyRequest;
import th.ac.ipm.auth.plant.exception.PlantException;
import th.ac.ipm.auth.plant.model.PlantStatus;
import th.ac.ipm.auth.plant.model.PlantVariety;
import th.ac.ipm.auth.plant.model.PlantVarietyHistory;
import th.ac.ipm.auth.plant.repository.PlantVarietyHistoryRepository;
import th.ac.ipm.auth.plant.repository.PlantVarietyRepository;
import th.ac.ipm.auth.plant.security.DefaultPlantAuthResolver;
import th.ac.ipm.auth.plant.security.PlantOfficerPrincipal;
import th.ac.ipm.auth.plant.service.PlantCodeGenerator;
import th.ac.ipm.auth.plant.service.PlantPhotoStorageService;
import th.ac.ipm.auth.plant.service.PlantVarietyService;
import th.ac.ipm.auth.service.TokenSessionStore;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Use Case U1 (Plant Variety Registration System): Manage Plant Variety Data and Status.
 */
@ExtendWith(TestSummaryExtension.class)
class PlantU1ManageVarietyTest {

    @TempDir
    Path tempDir;

    private static final byte[] VALID_PNG = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00
    };

    @SuppressWarnings("unchecked")
    private DefaultPlantAuthResolver newAuthResolver() {
        ObjectProvider<org.springframework.data.mongodb.core.MongoTemplate> emptyProvider = mock(ObjectProvider.class);
        TokenSessionStore store = new TokenSessionStore(emptyProvider);
        store.create("verifier-tok", "U-0002", "วิภา ตรวจดี", "Verifier", false);
        store.create("farmer-tok", "U-0003", "ประยูร ทำนาดี", "Farmer", false);
        return new DefaultPlantAuthResolver(store);
    }

    private PlantVarietyService newService(
            PlantVarietyRepository plantRepo,
            PlantVarietyHistoryRepository historyRepo,
            PlantCodeGenerator codeGen
    ) {
        PlantPhotoStorageService photoStorage = new PlantPhotoStorageService(tempDir.toString());
        return new PlantVarietyService(plantRepo, historyRepo, photoStorage, codeGen, null);
    }

    private PlantVarietyRequest validRequest(String name, PlantStatus status) {
        PlantVarietyRequest req = new PlantVarietyRequest();
        req.setName(name);
        req.setPlantType("ข้าว");
        req.setTraits("เมล็ดเรียวยาว หอม");
        req.setOrigin("ฉะเชิงเทรา");
        req.setStatus(status);
        return req;
    }

    @Test
    @DisplayName("TC-01 ไม่มี token เมื่อสร้างพันธุ์พืช ต้องคืน 401 Unauthorized")
    void create_missingToken_returns401() {
        DefaultPlantAuthResolver auth = newAuthResolver();
        PlantException ex = assertThrows(PlantException.class, () -> auth.requireVerifier(null));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
    }

    @Test
    @DisplayName("TC-02 ผู้ใช้ไม่ใช่ Verifier เมื่อสร้างพันธุ์พืช ต้องคืน 403 Forbidden")
    void create_nonVerifierToken_returns403() {
        DefaultPlantAuthResolver auth = newAuthResolver();
        PlantException ex = assertThrows(PlantException.class, () -> auth.requireVerifier("Bearer farmer-tok"));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    @DisplayName("TC-03 รหัสพันธุ์พืชซ้ำ ต้องคืน 409 Conflict")
    void create_duplicateCode_throws409() {
        PlantVarietyRepository plantRepo = mock(PlantVarietyRepository.class);
        PlantVarietyHistoryRepository historyRepo = mock(PlantVarietyHistoryRepository.class);
        PlantCodeGenerator codeGen = mock(PlantCodeGenerator.class);
        when(codeGen.nextCode()).thenReturn("PV-001");
        when(plantRepo.existsByCode("PV-001")).thenReturn(true);

        PlantVarietyService service = newService(plantRepo, historyRepo, codeGen);
        PlantOfficerPrincipal officer = new PlantOfficerPrincipal("U-0002", "วิภา ตรวจดี", "Verifier");

        PlantException ex = assertThrows(PlantException.class,
                () -> service.create(validRequest("ข้าวหอมมะลิ", PlantStatus.NATIVE), null, officer));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    @DisplayName("TC-04 Verifier เพิ่มพันธุ์พืชพร้อมรูปภาพถูกต้อง สร้างรหัส PV-xxx และประวัติ CREATE สำเร็จ")
    void create_validDataWithPhoto_autoGeneratesCodeAndSavesHistory() {
        PlantVarietyRepository plantRepo = mock(PlantVarietyRepository.class);
        PlantVarietyHistoryRepository historyRepo = mock(PlantVarietyHistoryRepository.class);
        PlantCodeGenerator codeGen = mock(PlantCodeGenerator.class);
        when(codeGen.nextCode()).thenReturn("PV-006");
        when(plantRepo.existsByCode("PV-006")).thenReturn(false);
        when(plantRepo.save(any(PlantVariety.class))).thenAnswer(inv -> {
            PlantVariety p = inv.getArgument(0);
            p.setId("pv-006");
            return p;
        });
        when(historyRepo.save(any(PlantVarietyHistory.class))).thenAnswer(inv -> inv.getArgument(0));

        PlantVarietyService service = newService(plantRepo, historyRepo, codeGen);
        PlantOfficerPrincipal officer = newAuthResolver().requireVerifier("Bearer verifier-tok");
        MockMultipartFile photo = new MockMultipartFile("photos", "rice.png", "image/png", VALID_PNG);

        PlantVariety saved = service.create(validRequest("ข้าวใหม่ 69", PlantStatus.NEW_REGISTERED), new MultipartFile[]{photo}, officer);

        assertEquals("PV-006", saved.getCode());
        assertEquals(1, saved.getPhotoUrls().size());
        assertTrue(saved.getPhotoUrls().get(0).startsWith("/uploads/plants/"));
        verify(historyRepo).save(any(PlantVarietyHistory.class));
    }

    @Test
    @DisplayName("TC-05 อัปโหลดรูปปลอมนามสกุลหรือขนาดเกิน 5MB ต้องคืน 400 Bad Request")
    void create_invalidOrOversizedPhoto_throws400() {
        PlantPhotoStorageService storage = new PlantPhotoStorageService(tempDir.toString());
        MockMultipartFile spoofed = new MockMultipartFile("photos", "fake.png", "image/png", "not-a-png".getBytes());
        PlantException spoofEx = assertThrows(PlantException.class, () -> storage.storeAll(new MultipartFile[]{spoofed}));
        assertEquals(HttpStatus.BAD_REQUEST, spoofEx.getStatus());

        byte[] oversizedBytes = new byte[5 * 1024 * 1024 + 10];
        System.arraycopy(VALID_PNG, 0, oversizedBytes, 0, VALID_PNG.length);
        MockMultipartFile oversized = new MockMultipartFile("photos", "big.png", "image/png", oversizedBytes);
        PlantException sizeEx = assertThrows(PlantException.class, () -> storage.storeAll(new MultipartFile[]{oversized}));
        assertEquals(HttpStatus.BAD_REQUEST, sizeEx.getStatus());
    }

    @Test
    @DisplayName("TC-06 แก้ไขข้อมูลด้วย version เก่าไม่ตรงกัน ต้องคืน 409 Conflict")
    void update_versionMismatch_throws409() {
        PlantVarietyRepository plantRepo = mock(PlantVarietyRepository.class);
        PlantVarietyHistoryRepository historyRepo = mock(PlantVarietyHistoryRepository.class);
        PlantCodeGenerator codeGen = mock(PlantCodeGenerator.class);

        PlantVariety existing = new PlantVariety();
        existing.setId("pv-001");
        existing.setCode("PV-001");
        existing.setVersion(2L);
        when(plantRepo.findById("pv-001")).thenReturn(Optional.of(existing));

        PlantVarietyService service = newService(plantRepo, historyRepo, codeGen);
        PlantVarietyRequest req = validRequest("ข้าวหอมมะลิ 105", PlantStatus.NATIVE);
        req.setVersion(1L);
        PlantOfficerPrincipal officer = new PlantOfficerPrincipal("U-0002", "วิภา ตรวจดี", "Verifier");

        PlantException ex = assertThrows(PlantException.class, () -> service.update("pv-001", req, null, officer));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    @DisplayName("TC-07 กดบันทึกโดยไม่มีข้อมูลเปลี่ยนแปลง ต้องไม่บันทึกซ้ำและไม่สร้างประวัติ")
    void update_noChanges_doesNotCreateHistory() {
        PlantVarietyRepository plantRepo = mock(PlantVarietyRepository.class);
        PlantVarietyHistoryRepository historyRepo = mock(PlantVarietyHistoryRepository.class);
        PlantCodeGenerator codeGen = mock(PlantCodeGenerator.class);

        PlantVariety existing = new PlantVariety();
        existing.setId("pv-001");
        existing.setCode("PV-001");
        existing.setName("ข้าวหอมมะลิ 105");
        existing.setPlantType("ข้าว");
        existing.setTraits("เมล็ดเรียวยาว หอม");
        existing.setOrigin("ฉะเชิงเทรา");
        existing.setStatus(PlantStatus.NATIVE);
        existing.setVersion(2L);
        when(plantRepo.findById("pv-001")).thenReturn(Optional.of(existing));

        PlantVarietyService service = newService(plantRepo, historyRepo, codeGen);
        PlantVarietyRequest req = validRequest("ข้าวหอมมะลิ 105", PlantStatus.NATIVE);
        req.setVersion(2L);
        PlantOfficerPrincipal officer = new PlantOfficerPrincipal("U-0002", "วิภา ตรวจดี", "Verifier");

        service.update("pv-001", req, null, officer);
        verify(plantRepo, never()).save(any());
        verify(historyRepo, never()).save(any());
    }

    @Test
    @DisplayName("TC-08 เปลี่ยนสถานะและอัปเดตรูปภาพพันธุ์พืช ต้องอัปเดตและบันทึกประวัติ STATUS_CHANGE")
    void update_statusAndPhotoChange_updatesAndRecordsStatusChangeHistory() {
        PlantVarietyRepository plantRepo = mock(PlantVarietyRepository.class);
        PlantVarietyHistoryRepository historyRepo = mock(PlantVarietyHistoryRepository.class);
        PlantCodeGenerator codeGen = mock(PlantCodeGenerator.class);

        PlantVariety existing = new PlantVariety();
        existing.setId("pv-001");
        existing.setCode("PV-001");
        existing.setName("ข้าวหอมมะลิ 105");
        existing.setPlantType("ข้าว");
        existing.setTraits("เมล็ดเรียวยาว หอม");
        existing.setOrigin("ฉะเชิงเทรา");
        existing.setStatus(PlantStatus.NATIVE);
        existing.setPhotoUrls(List.of("/uploads/plants/old.png"));
        existing.setUpdatedAt(Instant.now());
        existing.setVersion(2L);
        when(plantRepo.findById("pv-001")).thenReturn(Optional.of(existing));
        when(plantRepo.save(any(PlantVariety.class))).thenAnswer(inv -> inv.getArgument(0));
        when(historyRepo.save(any(PlantVarietyHistory.class))).thenAnswer(inv -> inv.getArgument(0));

        PlantVarietyService service = newService(plantRepo, historyRepo, codeGen);
        PlantVarietyRequest req = validRequest("ข้าวหอมมะลิ 105", PlantStatus.CONTROLLED);
        req.setVersion(2L);
        req.setRemovePhotoUrls(List.of("/uploads/plants/old.png"));
        MockMultipartFile newPhoto = new MockMultipartFile("photos", "new.png", "image/png", VALID_PNG);
        PlantOfficerPrincipal officer = new PlantOfficerPrincipal("U-0002", "วิภา ตรวจดี", "Verifier");

        PlantVariety updated = service.update("pv-001", req, new MultipartFile[]{newPhoto}, officer);

        assertEquals(PlantStatus.CONTROLLED, updated.getStatus());
        assertFalse(updated.getPhotoUrls().contains("/uploads/plants/old.png"));
        assertEquals(1, updated.getPhotoUrls().size());
        verify(historyRepo).save(any(PlantVarietyHistory.class));
    }
}
