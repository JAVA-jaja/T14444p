package th.ac.ipm.auth.plant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import th.ac.ipm.auth.plant.dto.PlantVarietyPageResponse;
import th.ac.ipm.auth.plant.dto.PlantVarietyRequest;
import th.ac.ipm.auth.plant.exception.PlantException;
import th.ac.ipm.auth.plant.model.PlantStatus;
import th.ac.ipm.auth.plant.model.PlantVariety;
import th.ac.ipm.auth.plant.model.PlantVarietyHistory;
import th.ac.ipm.auth.plant.repository.PlantVarietyHistoryRepository;
import th.ac.ipm.auth.plant.repository.PlantVarietyRepository;
import th.ac.ipm.auth.plant.security.PlantOfficerPrincipal;
import th.ac.ipm.auth.plant.service.PlantCodeGenerator;
import th.ac.ipm.auth.plant.service.PlantPhotoStorageService;
import th.ac.ipm.auth.plant.service.PlantVarietyService;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlantVarietyServiceTest {

    @Mock
    private PlantVarietyRepository plantRepository;
    @Mock
    private PlantVarietyHistoryRepository historyRepository;
    @Mock
    private PlantPhotoStorageService photoStorageService;
    @Mock
    private PlantCodeGenerator codeGenerator;
    @Mock
    private MongoTemplate mongoTemplate;

    @InjectMocks
    private PlantVarietyService service;

    private PlantVariety existingPlant;
    private PlantOfficerPrincipal verifier;

    @BeforeEach
    void setUp() {
        verifier = new PlantOfficerPrincipal("VERIFIER-001", "วิภา ตรวจดี", "Verifier");

        existingPlant = new PlantVariety();
        existingPlant.setId("pv-001");
        existingPlant.setCode("PV-001");
        existingPlant.setName("ข้าวหอมมะลิ 105");
        existingPlant.setPlantType("ข้าว");
        existingPlant.setTraits("เมล็ดเรียวยาว หอม");
        existingPlant.setOrigin("ฉะเชิงเทรา");
        existingPlant.setStatus(PlantStatus.NATIVE);
        existingPlant.setPhotoUrls(List.of("/uploads/plants/old.jpg"));
        existingPlant.setCreatedAt(Instant.now());
        existingPlant.setUpdatedAt(Instant.now());
        existingPlant.setVersion(2L);
    }

    @Test
    void search_escapesRegexCharactersSafely() {
        when(mongoTemplate.count(any(Query.class), eq(PlantVariety.class))).thenReturn(1L);
        when(mongoTemplate.find(any(Query.class), eq(PlantVariety.class))).thenReturn(List.of(existingPlant));

        PlantVarietyPageResponse res = service.search("ข้าว[105].*?", PlantStatus.NATIVE, "ข้าว", 1, 10);

        assertEquals(1L, res.total());
        assertEquals(1, res.items().size());
        assertEquals(1, res.page());
    }

    @Test
    void findById_notFound_throws404() {
        when(plantRepository.findById("missing")).thenReturn(Optional.empty());

        PlantException ex = assertThrows(PlantException.class, () -> service.findById("missing"));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
        assertEquals("ไม่พบข้อมูลพันธุ์พืช", ex.getMessage());
    }

    @Test
    void create_generatedCodeCollision_throws409() {
        PlantVarietyRequest req = buildRequest(null, "ข้าวหอมมะลิ 105", PlantStatus.NATIVE);
        when(codeGenerator.nextCode()).thenReturn("PV-001");
        when(plantRepository.existsByCode("PV-001")).thenReturn(true);

        PlantException ex = assertThrows(PlantException.class, () -> service.create(req, null, verifier));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("รหัสพันธุ์พืชนี้มีอยู่แล้ว", ex.getMessage());
    }

    @Test
    void create_withoutCode_autoGeneratesCodeAndCreatesHistory() {
        PlantVarietyRequest req = buildRequest("IGNORED-999", "ข้าวใหม่", PlantStatus.NEW_REGISTERED);
        when(codeGenerator.nextCode()).thenReturn("PV-006");
        when(plantRepository.existsByCode("PV-006")).thenReturn(false);
        when(photoStorageService.storeAll(any())).thenReturn(List.of("/uploads/plants/uuid.jpg"));
        when(plantRepository.save(any(PlantVariety.class))).thenAnswer(inv -> {
            PlantVariety p = inv.getArgument(0);
            p.setId("new-id");
            return p;
        });

        PlantVariety saved = service.create(req, null, verifier);

        assertEquals("new-id", saved.getId());
        assertEquals("PV-006", saved.getCode());
        ArgumentCaptor<PlantVarietyHistory> captor = ArgumentCaptor.forClass(PlantVarietyHistory.class);
        verify(historyRepository).save(captor.capture());
        assertEquals("CREATE", captor.getValue().getAction());
        assertEquals("PV-006", captor.getValue().getChangedData().get("code").getNewVal());
        assertEquals("วิภา ตรวจดี", captor.getValue().getOfficerName());
        assertTrue(captor.getValue().getChangedData().containsKey("photoUrls"));
    }

    @Test
    void update_versionMismatch_throws409() {
        PlantVarietyRequest req = buildRequest("PV-001", "ชื่อใหม่", PlantStatus.NATIVE);
        req.setVersion(1L);
        when(plantRepository.findById("pv-001")).thenReturn(Optional.of(existingPlant));

        PlantException ex = assertThrows(PlantException.class, () -> service.update("pv-001", req, null, verifier));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("ข้อมูลถูกแก้ไขโดยผู้อื่น กรุณาโหลดใหม่", ex.getMessage());
    }

    @Test
    void update_noChanges_preservesExistingCodeAndDoesNotCreateHistory() {
        PlantVarietyRequest req = buildRequest("PV-999", "ข้าวหอมมะลิ 105", PlantStatus.NATIVE);
        req.setPlantType("ข้าว");
        req.setTraits("เมล็ดเรียวยาว หอม");
        req.setOrigin("ฉะเชิงเทรา");
        req.setVersion(2L);

        when(plantRepository.findById("pv-001")).thenReturn(Optional.of(existingPlant));
        when(photoStorageService.storeAll(any())).thenReturn(List.of());

        PlantVariety result = service.update("pv-001", req, null, verifier);

        assertSame(existingPlant, result);
        assertEquals("PV-001", result.getCode());
        verify(plantRepository, never()).save(any());
        verify(historyRepository, never()).save(any());
    }

    @Test
    void update_statusAndPhotoChange_recordsStatusChangeHistory() {
        PlantVarietyRequest req = buildRequest("PV-001", "ข้าวหอมมะลิ 105", PlantStatus.CONTROLLED);
        req.setPlantType("ข้าว");
        req.setTraits("เมล็ดเรียวยาว หอม");
        req.setOrigin("ฉะเชิงเทรา");
        req.setVersion(2L);
        req.setRemovePhotoUrls(List.of("/uploads/plants/old.jpg"));

        when(plantRepository.findById("pv-001")).thenReturn(Optional.of(existingPlant));
        when(photoStorageService.storeAll(any())).thenReturn(List.of("/uploads/plants/new.png"));
        when(plantRepository.save(any(PlantVariety.class))).thenAnswer(inv -> inv.getArgument(0));

        PlantVariety updated = service.update("pv-001", req, null, verifier);

        assertEquals(PlantStatus.CONTROLLED, updated.getStatus());
        assertEquals(List.of("/uploads/plants/new.png"), updated.getPhotoUrls());

        ArgumentCaptor<PlantVarietyHistory> captor = ArgumentCaptor.forClass(PlantVarietyHistory.class);
        verify(historyRepository).save(captor.capture());
        PlantVarietyHistory history = captor.getValue();
        assertEquals("STATUS_CHANGE", history.getAction());
        assertEquals("NATIVE", history.getChangedData().get("status").getOldVal());
        assertEquals("CONTROLLED", history.getChangedData().get("status").getNewVal());
        assertTrue(history.getChangedData().containsKey("photoUrls"));
    }

    private PlantVarietyRequest buildRequest(String code, String name, PlantStatus status) {
        PlantVarietyRequest req = new PlantVarietyRequest();
        req.setCode(code);
        req.setName(name);
        req.setPlantType("ข้าว");
        req.setTraits("เมล็ดเรียวยาว หอม");
        req.setStatus(status);
        return req;
    }
}
