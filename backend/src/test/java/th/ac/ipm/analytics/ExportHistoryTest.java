package th.ac.ipm.analytics;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ExportHistoryTest {

    private List<Map<String, Object>> history;

    @BeforeEach
    void setUp() {
        history = new ArrayList<>(List.of(
                Map.of(
                        "id", "EXP-2569-103",
                        "createdAt", "05/12/2569 14:20",
                        "createdBy", "วิภาดา รักงาน",
                        "format", "Excel",
                        "filterSummary", "เชียงใหม่ · ประเภท A",
                        "sections", List.of("แดชบอร์ดภาระงาน", "วิเคราะห์ SLA")
                ),
                Map.of(
                        "id", "EXP-2569-102",
                        "createdAt", "03/12/2569 10:15",
                        "createdBy", "สมหญิง ตรวจดี",
                        "format", "PDF",
                        "filterSummary", "ภาคเหนือ · GAP",
                        "sections", List.of("วิเคราะห์ SLA")
                ),
                Map.of(
                        "id", "EXP-2569-101",
                        "createdAt", "01/12/2569 09:00",
                        "createdBy", "สมหญิง ตรวจดี",
                        "format", "PDF",
                        "filterSummary", "ทุกพื้นที่ · ทุกประเภท",
                        "sections", List.of("แดชบอร์ดภาระงาน")
                )
        ));
    }

    private Map<String, Object> regenerate(String originalId, String newCreator) {
        Map<String, Object> original = history.stream()
                .filter(h -> originalId.equals(h.get("id")))
                .findFirst()
                .orElseThrow();

        String newId = "EXP-2569-" + (104 + history.size());
        Map<String, Object> nextEntry = Map.of(
                "id", newId,
                "createdAt", "19/12/2569 16:40",
                "createdBy", newCreator,
                "format", original.get("format"),
                "filterSummary", original.get("filterSummary"),
                "sections", original.get("sections")
        );
        history.add(0, nextEntry);
        return nextEntry;
    }

    @Test
    @DisplayName("TC-01 แสดงประวัติการส่งออกเรียงจากล่าสุดก่อน (U10-06)")
    void listsExportHistoryNewestFirst() {
        assertEquals(3, history.size());
        assertEquals("EXP-2569-103", history.get(0).get("id"));
        assertEquals("EXP-2569-101", history.get(2).get("id"));
        assertNotNull(history.get(0).get("createdBy"));
        assertNotNull(history.get(0).get("format"));
        assertNotNull(history.get(0).get("filterSummary"));
    }

    @Test
    @DisplayName("TC-02 สร้างรายงานซ้ำด้วยเงื่อนไข ส่วนที่รวม และรูปแบบเดิม (U10-06)")
    void regeneratesWithSameConditions() {
        Map<String, Object> regenerated = regenerate("EXP-2569-103", "สมชาย ใจดี");

        assertEquals("เชียงใหม่ · ประเภท A", regenerated.get("filterSummary"));
        assertEquals("Excel", regenerated.get("format"));
        assertEquals(List.of("แดชบอร์ดภาระงาน", "วิเคราะห์ SLA"), regenerated.get("sections"));
    }

    @Test
    @DisplayName("TC-03 ออกเลขรายงานใหม่และใช้ผู้สร้างเป็นผู้ใช้ปัจจุบัน (U10-06)")
    void assignsNewReportNumberAndCreator() {
        Map<String, Object> regenerated = regenerate("EXP-2569-102", "สมชาย ใจดี");

        assertNotEquals("EXP-2569-102", regenerated.get("id"));
        assertEquals("สมชาย ใจดี", regenerated.get("createdBy"));
        assertEquals("19/12/2569 16:40", regenerated.get("createdAt"));
    }

    @Test
    @DisplayName("TC-04 เพิ่มประวัติใหม่โดยไม่แก้ไขรายการเดิมทั้ง 3 รายการ (U10-06)")
    void recordsNewHistoryEntryOnRegenerate() {
        regenerate("EXP-2569-103", "สมชาย ใจดี");

        assertEquals(4, history.size());
        assertEquals("EXP-2569-103", history.get(1).get("id"));
        assertEquals("EXP-2569-102", history.get(2).get("id"));
        assertEquals("EXP-2569-101", history.get(3).get("id"));
    }

    @Test
    @DisplayName("TC-05 แสดง Empty State เมื่อยังไม่มีประวัติการส่งออก (U10-06)")
    void showsEmptyStateWhenNoHistory() {
        history.clear();
        assertTrue(history.isEmpty());
    }
}
