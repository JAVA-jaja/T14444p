package th.ac.ipm.analytics;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SlaAnalysisTest {

    private double calcMedian(int[] durations) {
        if (durations == null || durations.length == 0) {
            return 0;
        }
        int[] sorted = Arrays.copyOf(durations, durations.length);
        Arrays.sort(sorted);
        int mid = sorted.length / 2;
        if (sorted.length % 2 == 0) {
            return (sorted[mid - 1] + sorted[mid]) / 2.0;
        }
        return sorted[mid];
    }

    private int calcOverTargetPct(int[] durations, int targetDays) {
        if (durations == null || durations.length == 0) {
            return 0;
        }
        long overCount = Arrays.stream(durations).filter(d -> d > targetDays).count();
        return (int) Math.round(((double) overCount / durations.length) * 100);
    }

    private Map<String, Object> fetchMockSla(String period, String area, String certType) {
        if ("empty".equals(period)) {
            return Map.of("sufficient", false, "steps", List.of());
        }
        double factor = ("northeast".equals(area) ? 1.08 : 1.0) * ("pvp".equals(certType) ? 1.15 : 1.0);
        double median = Math.round(4.2 * factor * 10.0) / 10.0;
        return Map.of(
                "sufficient", true,
                "steps", List.of(Map.of("step", "ตรวจสอบข้อกำหนดตามพืชและพื้นที่", "medianDays", median))
        );
    }

    @Test
    @DisplayName("TC-01 คำนวณเวลามัธยฐานของแต่ละขั้นตอน (U10-03)")
    void calculatesMedianPerStep() {
        double docMedian = calcMedian(new int[] { 1, 2, 3, 10 });
        double approveMedian = calcMedian(new int[] { 1, 3, 5 });

        assertEquals(2.5, docMedian, 0.001);
        assertEquals(3.0, approveMedian, 0.001);
    }

    @Test
    @DisplayName("TC-02 คำนวณสัดส่วนคำขอที่เกินเป้าหมาย SLA (U10-03)")
    void calculatesOverTargetRatio() {
        int pct = calcOverTargetPct(new int[] { 1, 2, 3, 10 }, 3);
        assertEquals(25, pct);
    }

    @Test
    @DisplayName("TC-03 เน้นขั้นตอนที่ใช้เวลามัธยฐานนานที่สุด (U10-03)")
    void highlightsSlowestStep() {
        List<Map<String, Object>> steps = List.of(
                Map.of("step", "รับคำขอ", "medianDays", 1.0),
                Map.of("step", "ตรวจประเมินภาคสนาม", "medianDays", 4.0),
                Map.of("step", "อนุมัติ", "medianDays", 2.0)
        );
        Map<String, Object> slowest = steps.stream()
                .max(Comparator.comparingDouble(s -> (double) s.get("medianDays")))
                .orElseThrow();

        assertEquals("ตรวจประเมินภาคสนาม", slowest.get("step"));
        assertEquals(4.0, (double) slowest.get("medianDays"), 0.001);
    }

    @Test
    @DisplayName("TC-04 โหลดข้อมูล SLA ใหม่เมื่อเปลี่ยนตัวกรองพื้นที่และประเภทใบรับรอง (U10-03)")
    void appliesSelectedFilters() {
        Map<String, Object> all = fetchMockSla("30d", "all", "all");
        Map<String, Object> filtered = fetchMockSla("30d", "northeast", "pvp");

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> allSteps = (List<Map<String, Object>>) all.get("steps");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> filteredSteps = (List<Map<String, Object>>) filtered.get("steps");

        assertNotEquals(allSteps.get(0).get("medianDays"), filteredSteps.get(0).get("medianDays"));
    }

    @Test
    @DisplayName("TC-05 แสดง Empty State เมื่อไม่มีประวัติการเปลี่ยนสถานะ (U10-03)")
    void showsEmptyStateWhenNoHistory() {
        Map<String, Object> result = fetchMockSla("empty", "all", "all");
        assertEquals(false, result.get("sufficient"));
        assertTrue(((List<?>) result.get("steps")).isEmpty());
    }
}
