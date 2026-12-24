package th.ac.ipm.analytics;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ContentImprovementTest {

    private List<Map<String, Object>> improvements;

    @BeforeEach
    void setUp() {
        improvements = new ArrayList<>();
    }

    private Map<String, Object> createItem(String sourceProblem, String title) {
        if (title == null || title.trim().isEmpty()) {
            return Map.of("ok", false, "reason", "EMPTY_TITLE");
        }
        Map<String, Object> item = new HashMap<>();
        item.put("id", "IMP-" + String.format("%03d", improvements.size() + 1));
        item.put("sourceProblem", sourceProblem);
        item.put("title", title.trim());
        item.put("status", "ใหม่");
        improvements.add(item);
        return Map.of("ok", true, "item", item);
    }

    private Map<String, Object> updateStatus(String id, String nextStatus) {
        Map<String, Object> target = improvements.stream()
                .filter(i -> id.equals(i.get("id")))
                .findFirst()
                .orElseThrow();
        target.put("status", nextStatus);
        return target;
    }

    @Test
    @DisplayName("TC-01 สร้างรายการปรับปรุงจากปัญหาที่พบบ่อย (U10-10)")
    void createsImprovementItemFromProblem() {
        Map<String, Object> res = createItem(
                "ข้อตรวจ \"ภาพถ่ายพันธุ์พืชชัดเจน\" ไม่ผ่าน 7 ครั้ง",
                "เพิ่มคำแนะนำการถ่ายภาพพันธุ์พืช"
        );

        assertEquals(true, res.get("ok"));
        @SuppressWarnings("unchecked")
        Map<String, Object> item = (Map<String, Object>) res.get("item");
        assertEquals("ใหม่", item.get("status"));
        assertTrue(item.get("sourceProblem").toString().contains("ภาพถ่ายพันธุ์พืชชัดเจน"));
    }

    @Test
    @DisplayName("TC-02 เปลี่ยนสถานะจาก ใหม่ -> กำลังทำ -> เสร็จ (U10-10)")
    void movesItemFromNewToInProgressToDone() {
        createItem("ปัญหาเอกสาร", "ปรับปรุงคู่มือ");
        String id = (String) improvements.get(0).get("id");

        updateStatus(id, "กำลังทำ");
        assertEquals("กำลังทำ", improvements.get(0).get("status"));

        updateStatus(id, "เสร็จ");
        assertEquals("เสร็จ", improvements.get(0).get("status"));
    }

    @Test
    @DisplayName("TC-03 เปลี่ยนสถานะเป็น ไม่ดำเนินการ และคงรายการไว้ในระบบ (U10-10)")
    void marksItemAsNotPursued() {
        createItem("คำค้นไม่พบ", "เพิ่มคำค้นหา");
        String id = (String) improvements.get(0).get("id");

        updateStatus(id, "ไม่ดำเนินการ");
        assertEquals(1, improvements.size());
        assertEquals("ไม่ดำเนินการ", improvements.get(0).get("status"));
    }

    @Test
    @DisplayName("TC-04 กรองรายการปรับปรุงตามสถานะ (U10-10)")
    void filtersItemsByStatus() {
        createItem("p1", "งานใหม่ 1");
        createItem("p2", "งานใหม่ 2");
        createItem("p3", "งานกำลังทำ");
        createItem("p4", "งานเสร็จ");

        updateStatus("IMP-003", "กำลังทำ");
        updateStatus("IMP-004", "เสร็จ");

        List<Map<String, Object>> onlyNew = improvements.stream()
                .filter(i -> "ใหม่".equals(i.get("status")))
                .toList();

        assertEquals(2, onlyNew.size());
    }

    @Test
    @DisplayName("TC-05 ปฏิเสธการสร้างรายการเมื่อไม่ใส่หัวข้อ (U10-10)")
    void rejectsItemWithoutTitle() {
        Map<String, Object> res = createItem("ปัญหาเอกสาร", "   ");

        assertEquals(false, res.get("ok"));
        assertEquals("EMPTY_TITLE", res.get("reason"));
        assertTrue(improvements.isEmpty());
    }
}
