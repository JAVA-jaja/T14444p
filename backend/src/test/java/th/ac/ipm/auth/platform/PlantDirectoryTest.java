package th.ac.ipm.auth.platform;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.mapping.event.AfterSaveEvent;
import th.ac.ipm.auth.platform.master.MasterDemoData;
import th.ac.ipm.auth.platform.master.PlantRecord;
import th.ac.ipm.auth.platform.master.PlantVarietyRecord;

/** Varieties of ระบบทะเบียนพันธุ์พืช as the other systems see them. */
class PlantDirectoryTest {
    private static final String RICE = "PLT-000123";
    private final MongoTemplate mongo = mock(MongoTemplate.class);
    private final PlantDirectory directory = new PlantDirectory(mongo);

    private static PlantVarietyRecord variety(String id, String code, String plantType, String plantId, String status) {
        PlantVarietyRecord v = new PlantVarietyRecord();
        v.id = id; v.code = code; v.name = "พันธุ์ " + code; v.plantType = plantType; v.plantId = plantId; v.status = status;
        return v;
    }

    @BeforeEach void tables() {
        when(mongo.findAll(PlantRecord.class)).thenReturn(MasterDemoData.plants());
        when(mongo.findAll(PlantVarietyRecord.class)).thenReturn(List.of(
                variety("b", "PV-002", "ข้าว", null, "NEW_REGISTERED"),
                variety("a", "PV-001", "ข้าว", RICE, "NATIVE"),
                variety("c", "PV-003", "พืชควบคุม", null, "CONTROLLED")));
    }

    @Test void usesPlantIdOrElseThePlantName() {
        assertEquals(List.of("a", "b"), directory.varieties(RICE).stream().map(PlantDirectory.Variety::varietyId).toList());
        assertTrue(directory.varietyOfPlant(RICE, "b"));
        assertTrue(directory.variety("c").isEmpty()); // its plant is not in table Plant
    }

    @Test void usesTheVarietyNameOnlyWhenTheTypeIsAGroup() {
        PlantVarietyRecord hemp = variety("h", "PV-005", "พืชควบคุม", null, "CONTROLLED"), durian = variety("d", "PV-004", "ผลไม้", null, "CONTROLLED"),
                sorghum = variety("s", "PV-006", "ข้าวฟ่าง", null, "NATIVE");
        hemp.name = "กัญชงพันธุ์อาร์พีเอฟ 3"; durian.name = "ทุเรียนหมอนทองคัดพิเศษ"; sorghum.name = "ข้าวฟ่างแดง";
        when(mongo.findAll(PlantVarietyRecord.class)).thenReturn(List.of(hemp, durian, sorghum));
        assertTrue(directory.varietyOfPlant("PLT-000810", "h"));
        assertTrue(directory.varietyOfPlant("PLT-000502", "d"));
        assertTrue(directory.variety("s").isEmpty()); // another plant, not ข้าว
    }

    @Test void saysUnknownInsteadOfNo() {
        PlantDirectory.Variety registered = directory.variety("b").orElseThrow(), nativeOne = directory.variety("a").orElseThrow();
        assertEquals(Boolean.TRUE, registered.isProtected());
        assertNull(registered.registered());
        assertNull(nativeOne.isProtected());
        assertEquals("พันธุ์พื้นเมือง", nativeOne.registryStatus());
    }

    @Test void readsAgainAfterTheRegistrySaves() {
        assertEquals(2, directory.varieties(RICE).size());
        when(mongo.findAll(PlantVarietyRecord.class)).thenReturn(List.of(variety("a", "PV-001", "ข้าว", RICE, "NATIVE")));
        PlantDirectoryRefresh refresh = new PlantDirectoryRefresh(directory);
        refresh.onAfterSave(new AfterSaveEvent<>(new Object(), null, "laws"));
        assertEquals(2, directory.varieties(RICE).size());
        refresh.onAfterSave(new AfterSaveEvent<>(new Object(), null, "plant_varieties"));
        assertEquals(1, directory.varieties(RICE).size());
    }
}
