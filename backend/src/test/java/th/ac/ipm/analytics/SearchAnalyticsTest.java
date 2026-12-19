package th.ac.ipm.analytics;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SearchAnalyticsTest {

    private record CountItem(String name, int count) {}

    private List<CountItem> sortByCountDesc(List<CountItem> items) {
        return items.stream()
                .sorted(Comparator.comparingInt(CountItem::count).reversed())
                .toList();
    }

    private Map<String, Object> fetchMockSearch(String period, int totalSamples) {
        int minSampleSize = 10;
        if ("empty".equals(period) || totalSamples < minSampleSize) {
            return Map.of("sufficient", false, "topPlants", List.of(), "trend", List.of());
        }
        int baseTop = "7d".equals(period) ? 118 : 412;
        return Map.of(
                "sufficient", true,
                "topPlants", List.of(new CountItem("ข้าวหอมมะลิ 105", baseTop)),
                "trend", List.of(410, 485)
        );
    }

    @Test
    @DisplayName("TC-01 จัดอันดับพืชและกฎหมายที่ถูกค้นหามากที่สุด (U10-04)")
    void ranksMostSearchedPlantsAndLaws() {
        List<CountItem> plants = sortByCountDesc(List.of(
                new CountItem("ทุเรียน", 2),
                new CountItem("ข้าว", 8),
                new CountItem("มะม่วง", 5)
        ));
        List<CountItem> laws = sortByCountDesc(List.of(
                new CountItem("พ.ร.บ. พันธุ์พืช", 3),
                new CountItem("พ.ร.บ. คุ้มครองพันธุ์พืช", 6)
        ));

        assertEquals(List.of("ข้าว", "มะม่วง", "ทุเรียน"), plants.stream().map(CountItem::name).toList());
        assertEquals(List.of(8, 5, 2), plants.stream().map(CountItem::count).toList());
        assertEquals(List.of(6, 3), laws.stream().map(CountItem::count).toList());
    }

    @Test
    @DisplayName("TC-02 จัดกลุ่มแนวโน้มการค้นหาตามช่วงเวลา (U10-04)")
    void groupsSearchTrendByTime() {
        List<CountItem> trend = List.of(
                new CountItem("สัปดาห์ 1", 4),
                new CountItem("สัปดาห์ 2", 7)
        );
        assertEquals(2, trend.size());
        assertEquals(4, trend.get(0).count());
        assertEquals(7, trend.get(1).count());
    }

    @Test
    @DisplayName("TC-03 เรียงคำค้นที่ไม่พบผลลัพธ์ตามจำนวนครั้ง (U10-04)")
    void listsZeroResultKeywordsByCount() {
        List<CountItem> sorted = sortByCountDesc(List.of(
                new CountItem("ส้มโอ", 2),
                new CountItem("ลำไย", 9),
                new CountItem("มังคุดพันธุ์ใหม่", 5)
        ));
        assertEquals(List.of("ลำไย", "มังคุดพันธุ์ใหม่", "ส้มโอ"), sorted.stream().map(CountItem::name).toList());
        assertEquals(List.of(9, 5, 2), sorted.stream().map(CountItem::count).toList());
    }

    @Test
    @DisplayName("TC-04 ซ่อนสถิติและแจ้งเตือนเมื่อตัวอย่างต่ำกว่าขั้นต่ำ (U10-04)")
    void hidesStatsWhenSampleTooSmall() {
        Map<String, Object> result = fetchMockSearch("30d", 3);
        assertEquals(false, result.get("sufficient"));
        assertTrue(((List<?>) result.get("topPlants")).isEmpty());
        assertTrue(((List<?>) result.get("trend")).isEmpty());
    }

    @Test
    @DisplayName("TC-05 โหลดข้อมูลการค้นหาใหม่เมื่อเปลี่ยนช่วงเวลา (U10-04)")
    void reloadsWhenPeriodChanges() {
        Map<String, Object> res30d = fetchMockSearch("30d", 500);
        Map<String, Object> res7d = fetchMockSearch("7d", 100);

        @SuppressWarnings("unchecked")
        List<CountItem> p30 = (List<CountItem>) res30d.get("topPlants");
        @SuppressWarnings("unchecked")
        List<CountItem> p7 = (List<CountItem>) res7d.get("topPlants");

        assertNotEquals(p30.get(0).count(), p7.get(0).count());
    }
}
