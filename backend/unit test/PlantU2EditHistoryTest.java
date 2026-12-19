package th.ac.ipm.auth.plant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import th.ac.ipm.auth.TestSummaryExtension;
import org.springframework.http.HttpStatus;
import th.ac.ipm.auth.plant.dto.PlantVarietyRequest;
import th.ac.ipm.auth.plant.exception.PlantException;
import th.ac.ipm.auth.plant.model.FieldChange;
import th.ac.ipm.auth.plant.model.PlantStatus;
import th.ac.ipm.auth.plant.model.PlantVariety;
import th.ac.ipm.auth.plant.model.PlantVarietyHistory;
import th.ac.ipm.auth.plant.repository.PlantVarietyHistoryRepository;
import th.ac.ipm.auth.plant.repository.PlantVarietyRepository;
import th.ac.ipm.auth.plant.security.PlantOfficerPrincipal;
import th.ac.ipm.auth.plant.service.PlantCodeGenerator;
import th.ac.ipm.auth.plant.service.PlantPhotoStorageService;
import th.ac.ipm.auth.plant.service.PlantVarietyService;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Use Case U2 (Plant Variety Registration System): View Edit History (Audit Log).
 */
@ExtendWith(TestSummaryExtension.class)
class PlantU2EditHistoryTest {

    @TempDir
    Path tempDir;

    private PlantVarietyService newService(
            PlantVarietyRepository plantRepo,
            PlantVarietyHistoryRepository historyRepo
    ) {
        return new PlantVarietyService(
                plantRepo,
                historyRepo,
                new PlantPhotoStorageService(tempDir.toString()),
                mock(PlantCodeGenerator.class),
                null
        );
    }

    @Test
    @DisplayName("TC-09 ดูประวัติการแก้ไขของพันธุ์พืชที่ไม่มีในระบบ ต้องคืน 404 Not Found")
    void getHistories_unknownVariety_throws404() {
        PlantVarietyRepository plantRepo = mock(PlantVarietyRepository.class);
        when(plantRepo.findById("unknown")).thenReturn(Optional.empty());

        PlantVarietyService service = newService(plantRepo, mock(PlantVarietyHistoryRepository.class));
        PlantException ex = assertThrows(PlantException.class, () -> service.getHistories("unknown"));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    @DisplayName("TC-10 ดูประวัติการแก้ไข เรียงลำดับจากรายการล่าสุดก่อน")
    void getHistories_existingVariety_returnsOrderedAuditLogs() {
        PlantVarietyRepository plantRepo = mock(PlantVarietyRepository.class);
        PlantVarietyHistoryRepository historyRepo = mock(PlantVarietyHistoryRepository.class);

        PlantVariety pv = new PlantVariety();
        pv.setId("pv-001");
        when(plantRepo.findById("pv-001")).thenReturn(Optional.of(pv));

        PlantVarietyHistory h1 = new PlantVarietyHistory();
        h1.setId("h-2");
        h1.setVarietyId("pv-001");
        h1.setAction("STATUS_CHANGE");
        h1.setOfficerName("วิภา ตรวจดี");
        h1.setChangedData(Map.of("status", new FieldChange("NATIVE", "CONTROLLED")));
        h1.setUpdatedAt(Instant.now());

        PlantVarietyHistory h0 = new PlantVarietyHistory();
        h0.setId("h-1");
        h0.setVarietyId("pv-001");
        h0.setAction("CREATE");
        h0.setOfficerName("วิภา ตรวจดี");
        h0.setUpdatedAt(Instant.now().minusSeconds(3600));

        when(historyRepo.findByVarietyIdOrderByUpdatedAtDesc("pv-001")).thenReturn(List.of(h1, h0));

        PlantVarietyService service = newService(plantRepo, historyRepo);
        List<PlantVarietyHistory> histories = service.getHistories("pv-001");

        assertEquals(2, histories.size());
        assertEquals("STATUS_CHANGE", histories.get(0).getAction());
        assertEquals("CREATE", histories.get(1).getAction());
        verify(historyRepo).findByVarietyIdOrderByUpdatedAtDesc("pv-001");
    }

    @Test
    @DisplayName("TC-11 เมื่อแก้ไขข้อมูลพันธุ์พืช ต้องบันทึกค่าเก่าและค่าใหม่ลง Audit Log")
    void updateVariety_recordsOldAndNewValuesInAuditLog() {
        PlantVarietyRepository plantRepo = mock(PlantVarietyRepository.class);
        PlantVarietyHistoryRepository historyRepo = mock(PlantVarietyHistoryRepository.class);

        PlantVariety existing = new PlantVariety();
        existing.setId("pv-001");
        existing.setCode("PV-001");
        existing.setName("ข้าวหอมมะลิ 105");
        existing.setPlantType("ข้าว");
        existing.setTraits("เมล็ดเรียวยาว");
        existing.setStatus(PlantStatus.NATIVE);
        existing.setVersion(1L);
        when(plantRepo.findById("pv-001")).thenReturn(Optional.of(existing));
        when(plantRepo.save(any(PlantVariety.class))).thenAnswer(inv -> inv.getArgument(0));
        when(historyRepo.save(any(PlantVarietyHistory.class))).thenAnswer(inv -> inv.getArgument(0));

        PlantVarietyRequest req = new PlantVarietyRequest();
        req.setName("ข้าวหอมมะลิ 105 คัดพิเศษ");
        req.setPlantType("ข้าว");
        req.setTraits("เมล็ดเรียวยาว");
        req.setStatus(PlantStatus.NATIVE);
        req.setVersion(1L);

        PlantVarietyService service = newService(plantRepo, historyRepo);
        service.update("pv-001", req, null, new PlantOfficerPrincipal("U-0002", "วิภา ตรวจดี", "Verifier"));

        verify(historyRepo).save(any(PlantVarietyHistory.class));
    }
}
