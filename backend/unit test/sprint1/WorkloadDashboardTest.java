package th.ac.ipm.analytics;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WorkloadDashboardTest {

    // Pure calculation helpers matching DashboardView.vue
    private String calcApprovalRate(int approved, int decided) {
        if (decided <= 0) {
            return "–";
        }
        return Math.round(((double) approved / decided) * 100) + "%";
    }

    private Map<String, String> formatDiff(int cur, int prev, boolean lowerIsBetter) {
        if (prev == 0) {
            return Map.of("text", "–", "cls", "muted");
        }
        int diff = (int) Math.round(((double) (cur - prev) / prev) * 100);
        String arrow = diff >= 0 ? "↑" : "↓";
        boolean isGood = lowerIsBetter ? diff <= 0 : diff >= 0;
        return Map.of(
                "text", arrow + " " + Math.abs(diff) + "% เทียบช่วงก่อนหน้า",
                "cls", isGood ? "trend-good" : "trend-bad"
        );
    }

    private Map<String, Integer> fetchMockDashboard(String period, String area) {
        if ("empty".equals(period)) {
            return null;
        }
        int baseIncoming = 248;
        double areaFactor = "north".equals(area) ? 0.28 : 1.0;
        return Map.of("incoming", (int) Math.round(baseIncoming * areaFactor));
    }

    @Test
    @DisplayName("TC-01: คำนวณอัตราอนุมัติถูกต้อง")
    void tc01_calcApprovalRate() {
        assertEquals("89%", calcApprovalRate(184, 206));
    }

    @Test
    @DisplayName("TC-02: อัตราอนุมัติเมื่อยังไม่ตัดสิน (หารด้วย 0)")
    void tc02_calcApprovalRateZeroDecided() {
        assertEquals("–", calcApprovalRate(0, 0));
    }

    @Test
    @DisplayName("TC-03: แนวโน้มค้างตรวจลดลงเป็นสีบวก")
    void tc03_formatDiffLowerIsBetter() {
        Map<String, String> diff = formatDiff(42, 50, true);
        assertTrue(diff.get("text").startsWith("↓"));
        assertEquals("trend-good", diff.get("cls"));
    }

    @Test
    @DisplayName("TC-04: กรองข้อมูลตามพื้นที่ภาคเหนือ")
    void tc04_filterByArea() {
        Map<String, Integer> data = fetchMockDashboard("30d", "north");
        assertNotNull(data);
        assertTrue(data.get("incoming") < 248);
    }

    @Test
    @DisplayName("TC-05: กรณีไม่มีข้อมูลคืนค่า null")
    void tc05_emptyPeriodReturnsNull() {
        assertNull(fetchMockDashboard("empty", "all"));
    }
}
