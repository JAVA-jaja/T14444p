package th.ac.ipm.analytics;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ExportReportTest {

    private List<Map<String, Object>> history;

    @BeforeEach
    void setUp() {
        history = new ArrayList<>();
    }

    private Map<String, Object> exportReport(
            String creator,
            String period,
            String area,
            String certType,
            List<String> sections,
            String format,
            boolean simulateError
    ) {
        if (simulateError) {
            return Map.of("ok", false, "reason", "GENERATION_FAILED");
        }
        if ("empty".equals(period)) {
            return Map.of("ok", false, "reason", "NO_DATA");
        }
        String reportNo = "EXP-2569-" + String.format("%03d", 104 + history.size());
        String condition = period + " · " + area + " · " + certType;
        String fileExt = "Excel".equals(format) ? ".xlsx" : ".pdf";

        Map<String, Object> entry = Map.of(
                "id", reportNo,
                "createdBy", creator,
                "createdAt", "19/12/2569 16:30",
                "filterSummary", condition,
                "sections", List.copyOf(sections),
                "format", format,
                "fileName", reportNo + fileExt
        );
        history.add(0, entry);
        return Map.of("ok", true, "entry", entry);
    }

    @Test
    @DisplayName("TC-01 สร้างหัวรายงานพร้อมเงื่อนไข วันที่ ผู้สร้าง และเลขรายงาน (U10-05)")
    void createsReportWithHeader() {
        Map<String, Object> res = exportReport(
                "สมชาย ใจดี", "เดือนนี้", "เชียงใหม่", "ประเภท A",
                List.of("แดชบอร์ดภาระงาน"), "PDF", false
        );

        assertEquals(true, res.get("ok"));
        @SuppressWarnings("unchecked")
        Map<String, Object> entry = (Map<String, Object>) res.get("entry");
        assertEquals("สมชาย ใจดี", entry.get("createdBy"));
        assertTrue(entry.get("filterSummary").toString().contains("เชียงใหม่"));
        assertNotNull(entry.get("createdAt"));
        assertTrue(entry.get("id").toString().startsWith("EXP-2569-"));
    }

    @Test
    @DisplayName("TC-02 ส่งออกเฉพาะส่วนที่เลือกในรูปแบบ Excel (.xlsx) (U10-05)")
    void exportsSelectedSectionsInSelectedFormat() {
        List<String> selected = List.of("แดชบอร์ดภาระงาน", "วิเคราะห์ SLA");
        Map<String, Object> res = exportReport(
                "สมชาย ใจดี", "30 วันที่ผ่านมา", "ทุกพื้นที่", "ทุกประเภท",
                selected, "Excel", false
        );

        @SuppressWarnings("unchecked")
        Map<String, Object> entry = (Map<String, Object>) res.get("entry");
        assertEquals("Excel", entry.get("format"));
        assertTrue(entry.get("fileName").toString().endsWith(".xlsx"));
        assertEquals(2, ((List<?>) entry.get("sections")).size());
    }

    @Test
    @DisplayName("TC-03 บันทึกประวัติการส่งออกและดาวน์โหลดไฟล์ได้ (U10-05)")
    void recordsExportHistory() {
        exportReport("สมชาย ใจดี", "30 วันที่ผ่านมา", "ทุกพื้นที่", "GAP", List.of("วิเคราะห์ SLA"), "PDF", false);

        assertEquals(1, history.size());
        assertEquals("สมชาย ใจดี", history.get(0).get("createdBy"));
        assertNotNull(history.get(0).get("fileName"));
    }

    @Test
    @DisplayName("TC-04 ปฏิเสธการส่งออกและไม่บันทึกประวัติเมื่อไม่มีข้อมูล (U10-05)")
    void rejectsExportWhenNoData() {
        Map<String, Object> res = exportReport(
                "สมชาย ใจดี", "empty", "ทุกพื้นที่", "ทุกประเภท",
                List.of("แดชบอร์ดภาระงาน"), "PDF", false
        );

        assertEquals(false, res.get("ok"));
        assertEquals("NO_DATA", res.get("reason"));
        assertTrue(history.isEmpty());
    }

    @Test
    @DisplayName("TC-05 ไม่บันทึกประวัติและไม่มีไฟล์เมื่อสร้างรายงานล้มเหลว (U10-05)")
    void skipsHistoryWhenGenerationFails() {
        Map<String, Object> res = exportReport(
                "สมชาย ใจดี", "30 วันที่ผ่านมา", "ทุกพื้นที่", "ทุกประเภท",
                List.of("แดชบอร์ดภาระงาน"), "Excel", true
        );

        assertEquals(false, res.get("ok"));
        assertEquals("GENERATION_FAILED", res.get("reason"));
        assertTrue(history.isEmpty());
    }
}
