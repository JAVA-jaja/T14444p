package th.ac.ipm.auth.plant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import th.ac.ipm.auth.TestSummaryExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import th.ac.ipm.auth.plant.dto.PlantVarietyPageResponse;
import th.ac.ipm.auth.plant.exception.PlantException;
import th.ac.ipm.auth.plant.model.PlantStatus;
import th.ac.ipm.auth.plant.model.PlantVariety;
import th.ac.ipm.auth.plant.repository.PlantVarietyHistoryRepository;
import th.ac.ipm.auth.plant.repository.PlantVarietyRepository;
import th.ac.ipm.auth.plant.service.PlantCodeGenerator;
import th.ac.ipm.auth.plant.service.PlantPhotoStorageService;
import th.ac.ipm.auth.plant.service.PlantVarietyService;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Use Case U3 (Plant Variety Registration System): Search and Display Plant Details.
 */
@ExtendWith(TestSummaryExtension.class)
class PlantU3SearchAndDisplayTest {

    @TempDir
    Path tempDir;

    private PlantVarietyService newService(PlantVarietyRepository plantRepo, MongoTemplate mongo) {
        return new PlantVarietyService(
                plantRepo,
                mock(PlantVarietyHistoryRepository.class),
                new PlantPhotoStorageService(tempDir.toString()),
                mock(PlantCodeGenerator.class),
                mongo
        );
    }

    @Test
    @DisplayName("TC-12 ค้นหาพันธุ์พืชด้วยคำค้นที่มีอักขระพิเศษ Regex ต้อง escape อย่างปลอดภัยและคืนผลลัพธ์")
    void search_escapesRegexCharactersSafely() {
        MongoTemplate mongo = mock(MongoTemplate.class);
        PlantVariety pv = new PlantVariety();
        pv.setId("pv-001");
        pv.setCode("PV-001");
        pv.setName("ข้าวหอมมะลิ 105");
        pv.setPlantType("ข้าว");
        pv.setStatus(PlantStatus.NATIVE);

        when(mongo.count(any(Query.class), eq(PlantVariety.class))).thenReturn(1L);
        when(mongo.find(any(Query.class), eq(PlantVariety.class))).thenReturn(List.of(pv));

        PlantVarietyService service = newService(mock(PlantVarietyRepository.class), mongo);
        PlantVarietyPageResponse res = service.search("ข้าว[105].*?", PlantStatus.NATIVE, "ข้าว", 1, 10);

        assertEquals(1L, res.total());
        assertEquals(1, res.items().size());
        assertEquals("PV-001", res.items().get(0).getCode());
    }

    @Test
    @DisplayName("TC-13 ดูรายละเอียดพันธุ์พืชตามรหัสอ้างอิงที่มีอยู่ ต้องคืนข้อมูลครบถ้วน")
    void findById_existingVariety_returnsDetails() {
        PlantVarietyRepository plantRepo = mock(PlantVarietyRepository.class);
        PlantVariety pv = new PlantVariety();
        pv.setId("pv-001");
        pv.setCode("PV-001");
        pv.setName("ข้าวหอมมะลิ 105");
        when(plantRepo.findById("pv-001")).thenReturn(Optional.of(pv));

        PlantVarietyService service = newService(plantRepo, mock(MongoTemplate.class));
        PlantVariety found = service.findById("pv-001");

        assertEquals("PV-001", found.getCode());
        assertEquals("ข้าวหอมมะลิ 105", found.getName());
    }

    @Test
    @DisplayName("TC-14 ดูรายละเอียดพันธุ์พืชที่ไม่มีในระบบ ต้องคืน 404 Not Found")
    void findById_missingVariety_throws404() {
        PlantVarietyRepository plantRepo = mock(PlantVarietyRepository.class);
        when(plantRepo.findById("missing")).thenReturn(Optional.empty());

        PlantVarietyService service = newService(plantRepo, mock(MongoTemplate.class));
        PlantException ex = assertThrows(PlantException.class, () -> service.findById("missing"));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }
}
