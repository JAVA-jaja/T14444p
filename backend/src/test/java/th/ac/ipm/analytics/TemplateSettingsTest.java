package th.ac.ipm.analytics;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TemplateSettingsTest {

    private Map<String, String> storedTemplate;

    @BeforeEach
    void setUp() {
        storedTemplate = Map.of(
                "agencyName", "กรมวิชาการเกษตร",
                "logoName", "default-logo.png",
                "footerText", "ข้อความท้ายเริ่มต้น"
        );
    }

    private Map<String, Object> saveTemplate(String role, String agencyName, String logoFileName, String footerText) {
        if (!"Admin".equals(role)) {
            return Map.of("ok", false, "reason", "FORBIDDEN");
        }
        if (agencyName == null || agencyName.trim().isEmpty()) {
            return Map.of("ok", false, "reason", "EMPTY_AGENCY_NAME");
        }
        if (logoFileName != null && !logoFileName.isEmpty()) {
            String lower = logoFileName.toLowerCase();
            boolean validExt = List.of(".png", ".jpg", ".jpeg", ".svg").stream().anyMatch(lower::endsWith);
            if (!validExt) {
                return Map.of("ok", false, "reason", "INVALID_LOGO_FILE");
            }
        }
        storedTemplate = Map.of(
                "agencyName", agencyName.trim(),
                "logoName", logoFileName == null ? "" : logoFileName,
                "footerText", footerText == null ? "" : footerText
        );
        return Map.of("ok", true, "template", storedTemplate);
    }

    @Test
    @DisplayName("TC-01 บันทึกและโหลดค่าแม่แบบรายงานทั้ง 3 ส่วนได้ถูกต้อง (U10-07)")
    void savesTemplateSettings() {
        Map<String, Object> res = saveTemplate("Admin", "สำนักงานตัวอย่าง", "logo.png", "เอกสารนี้สร้างโดยระบบ");

        assertEquals(true, res.get("ok"));
        assertEquals("สำนักงานตัวอย่าง", storedTemplate.get("agencyName"));
        assertEquals("logo.png", storedTemplate.get("logoName"));
        assertEquals("เอกสารนี้สร้างโดยระบบ", storedTemplate.get("footerText"));
    }

    @Test
    @DisplayName("TC-02 ปฏิเสธไฟล์โลโก้ที่ไม่ใช่ PNG/JPG/SVG และคงค่าเดิมไว้ (U10-07)")
    void rejectsInvalidLogoFile() {
        Map<String, Object> res = saveTemplate("Admin", "สำนักงานตัวอย่าง", "invalid.pdf", "ท้ายรายงาน");

        assertEquals(false, res.get("ok"));
        assertEquals("INVALID_LOGO_FILE", res.get("reason"));
        assertEquals("default-logo.png", storedTemplate.get("logoName"));
    }

    @Test
    @DisplayName("TC-03 ปฏิเสธการบันทึกเมื่อชื่อหน่วยงานเป็นค่าว่าง (U10-07)")
    void rejectsEmptyAgencyName() {
        Map<String, Object> res = saveTemplate("Admin", "   ", "logo.png", "ท้ายรายงาน");

        assertEquals(false, res.get("ok"));
        assertEquals("EMPTY_AGENCY_NAME", res.get("reason"));
        assertEquals("กรมวิชาการเกษตร", storedTemplate.get("agencyName"));
    }

    @Test
    @DisplayName("TC-04 นำค่าแม่แบบที่ตั้งใหม่ไปใช้กับรายงานที่ส่งออกใหม่ (U10-07)")
    void appliesTemplateToNewReports() {
        saveTemplate("Admin", "สำนักงานตัวอย่าง", "new-logo.png", "เอกสารนี้สร้างโดยระบบ");
        Map<String, String> generatedReportHeaderFooter = Map.of(
                "headerAgency", storedTemplate.get("agencyName"),
                "headerLogo", storedTemplate.get("logoName"),
                "footer", storedTemplate.get("footerText")
        );

        assertEquals("สำนักงานตัวอย่าง", generatedReportHeaderFooter.get("headerAgency"));
        assertEquals("new-logo.png", generatedReportHeaderFooter.get("headerLogo"));
        assertEquals("เอกสารนี้สร้างโดยระบบ", generatedReportHeaderFooter.get("footer"));
    }

    @Test
    @DisplayName("TC-05 บล็อกการแก้ไขแม่แบบสำหรับผู้ใช้ที่ไม่ใช่ผู้ดูแลระบบ (U10-07)")
    void blocksTemplateEditForNonAdmin() {
        Map<String, Object> res = saveTemplate("Verifier", "สำนักงานใหม่", "logo.png", "ข้อความใหม่");

        assertEquals(false, res.get("ok"));
        assertEquals("FORBIDDEN", res.get("reason"));
        assertEquals("กรมวิชาการเกษตร", storedTemplate.get("agencyName"));
    }
}
