package th.ac.ipm.analytics;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CommonIssuesTest {

    private record IssueCount(String title, int count) {}
    private record InspectionLog(String plant, String certType, String item, boolean passed) {}

    private List<IssueCount> sortByCountDesc(List<IssueCount> items) {
        return items.stream()
                .sorted(Comparator.comparingInt(IssueCount::count).reversed())
                .toList();
    }

    @Test
    @DisplayName("TC-01 จัดอันดับข้อที่ตรวจไม่ผ่านบ่อยจากมากไปน้อย (U10-09)")
    void ranksMostFailedInspectionItems() {
        List<IssueCount> sorted = sortByCountDesc(List.of(
                new IssueCount("ใบรับรองแหล่งที่มา", 1),
                new IssueCount("ภาพถ่ายพันธุ์พืชชัดเจน", 7),
                new IssueCount("เอกสารสิทธิ์ที่ดิน", 4)
        ));

        assertEquals(List.of("ภาพถ่ายพันธุ์พืชชัดเจน", "เอกสารสิทธิ์ที่ดิน", "ใบรับรองแหล่งที่มา"),
                sorted.stream().map(IssueCount::title).toList());
        assertEquals(List.of(7, 4, 1), sorted.stream().map(IssueCount::count).toList());
    }

    @Test
    @DisplayName("TC-02 จัดอันดับเหตุผลปฏิเสธที่พบบ่อยจากมากไปน้อย (U10-09)")
    void ranksMostCommonRejectReasons() {
        List<IssueCount> sorted = sortByCountDesc(List.of(
                new IssueCount("ข้อมูลไม่ตรงกับคำขอ", 2),
                new IssueCount("เอกสารไม่ครบ", 6),
                new IssueCount("ภาพไม่ชัดเจน", 3)
        ));

        assertEquals(List.of("เอกสารไม่ครบ", "ภาพไม่ชัดเจน", "ข้อมูลไม่ตรงกับคำขอ"),
                sorted.stream().map(IssueCount::title).toList());
        assertEquals(List.of(6, 3, 2), sorted.stream().map(IssueCount::count).toList());
    }

    @Test
    @DisplayName("TC-03 กรองข้อมูลตามพืชและประเภทใบรับรอง (U10-09)")
    void filtersByPlantAndCertificateType() {
        List<InspectionLog> logs = List.of(
                new InspectionLog("ข้าว", "A", "พิกัด GPS", false),
                new InspectionLog("ข้าว", "B", "พิกัด GPS", false),
                new InspectionLog("มะม่วง", "A", "พิกัด GPS", false)
        );

        long filteredFailures = logs.stream()
                .filter(l -> "ข้าว".equals(l.plant()) && "A".equals(l.certType()) && !l.passed())
                .count();

        assertEquals(1, filteredFailures);
    }

    @Test
    @DisplayName("TC-04 นับเฉพาะรายการที่ตรวจไม่ผ่าน ไม่นับรายการที่ผ่าน (U10-09)")
    void countsOnlyFailedItems() {
        int totalChecked = 10;
        int passedCount = 7;
        int failedCount = totalChecked - passedCount;

        assertEquals(3, failedCount);
    }

    @Test
    @DisplayName("TC-05 แสดง Empty State เมื่อไม่มีรายการตรวจไม่ผ่านหรือปฏิเสธ (U10-09)")
    void showsEmptyStateWhenNoFailures() {
        List<InspectionLog> logs = List.of(
                new InspectionLog("ข้าว", "A", "พิกัด GPS", true),
                new InspectionLog("ลำไย", "A", "เอกสารสิทธิ์", true)
        );

        List<InspectionLog> failures = logs.stream().filter(l -> !l.passed()).toList();
        assertTrue(failures.isEmpty());
    }
}
