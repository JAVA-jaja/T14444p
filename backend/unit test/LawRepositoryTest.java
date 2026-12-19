import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.ClassOrderer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestClassOrder;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.lawrepo.model.EditRecord;
import th.ac.ipm.auth.lawrepo.model.Law;
import th.ac.ipm.auth.lawrepo.model.LawSummary;
import th.ac.ipm.auth.lawrepo.model.LawVersion;
import th.ac.ipm.auth.lawrepo.model.PlantLink;
import th.ac.ipm.auth.lawrepo.model.SearchLog;
import th.ac.ipm.auth.lawrepo.model.Topic;
import th.ac.ipm.auth.lawrepo.model.Verification;
import th.ac.ipm.auth.lawrepo.service.LawImportService;
import th.ac.ipm.auth.lawrepo.service.LawService;
import th.ac.ipm.auth.lawrepo.service.LawService.LawInput;
import th.ac.ipm.auth.lawrepo.service.LawService.SummaryInput;
import th.ac.ipm.auth.lawrepo.service.LawService.VerificationInput;
import th.ac.ipm.auth.lawrepo.service.LawService.VersionInput;
import th.ac.ipm.auth.lawrepo.service.SearchService;
import th.ac.ipm.auth.lawrepo.service.SearchService.Criteria;
import th.ac.ipm.auth.lawrepo.service.SearchService.Scope;
import th.ac.ipm.auth.lawrepo.store.EditTable;
import th.ac.ipm.auth.lawrepo.store.LawTable;
import th.ac.ipm.auth.lawrepo.store.SearchLogTable;
import th.ac.ipm.auth.lawrepo.store.SummaryTable;
import th.ac.ipm.auth.lawrepo.store.TopicTable;
import th.ac.ipm.auth.lawrepo.store.VerificationTable;
import th.ac.ipm.auth.lawrepo.web.LawRepositoryController;
import th.ac.ipm.auth.lawrepo.web.LawRepositoryController.NameBody;
import th.ac.ipm.auth.lawrepo.web.LawRepositoryController.PlantLinkBody;
import th.ac.ipm.auth.lawrepo.web.LawRepositoryController.TopicLinkBody;
import th.ac.ipm.auth.platform.CurrentUser;
import th.ac.ipm.auth.platform.PlantDirectory;
import th.ac.ipm.auth.platform.Sequences;
import th.ac.ipm.auth.platform.TestCasePrinter;

/**
 * Unit Test ระบบคลังกฎหมายและมาตรฐาน ครบทุก System Use Case (U1–U11)
 *
 * ทดสอบโค้ดจริงของ controller และ service โดยจำลองเฉพาะส่วนที่ติดต่อฐานข้อมูล (LawTable, TopicTable, … และ Sequences)
 * ด้วย Mockito จึงไม่ต้องเปิด MongoDB และไม่แตะข้อมูลจริง
 *
 * รันเฉพาะไฟล์นี้: mvn test -Dtest=LawRepositoryTest
 */
@DisplayName("ระบบคลังกฎหมายและมาตรฐาน")
@TestClassOrder(ClassOrderer.OrderAnnotation.class)
@ExtendWith(TestCasePrinter.class)
class LawRepositoryTest {
    static final String RICE = "PLT-000123", DURIAN = "PLT-000502";
    static final String RELATION = "ใช้บังคับกับพันธุ์พืชนี้";

    /* ---------- ส่วนที่จำลองแทนฐานข้อมูล ---------- */
    final List<Law> lawRows = new ArrayList<>();
    final List<Topic> topicRows = new ArrayList<>();
    final List<LawSummary> summaryRows = new ArrayList<>();
    final List<Verification> verificationRows = new ArrayList<>();
    final List<EditRecord> editRows = new ArrayList<>();
    final List<SearchLog> searchRows = new ArrayList<>();
    final LawTable lawTable = mock(LawTable.class);
    final TopicTable topicTable = mock(TopicTable.class);
    final SummaryTable summaryTable = mock(SummaryTable.class);
    final VerificationTable verificationTable = mock(VerificationTable.class);
    final EditTable editTable = mock(EditTable.class);
    final SearchLogTable searchLogTable = mock(SearchLogTable.class);
    final Sequences sequences = mock(Sequences.class);

    /* ---------- โค้ดจริงที่ทดสอบ ---------- */
    final PlantDirectory plants = PlantDirectory.demo();
    final LawRepositoryController api = new LawRepositoryController(
            new LawService(lawTable, topicTable, summaryTable, verificationTable, editTable, plants, sequences),
            new SearchService(lawTable, topicTable, summaryTable, searchLogTable, plants),
            mock(LawImportService.class));

    @BeforeEach
    void setUp() {
        when(lawTable.findAll()).thenAnswer(i -> new ArrayList<>(lawRows));
        when(lawTable.findById(any())).thenAnswer(i -> lawRows.stream().filter(l -> l.id.equals(i.getArgument(0))).findFirst());
        when(lawTable.save(any())).thenAnswer(i -> { Law l = i.getArgument(0); if (!lawRows.contains(l)) lawRows.add(l); return l; });
        when(topicTable.findAll()).thenAnswer(i -> new ArrayList<>(topicRows));
        when(topicTable.findById(any())).thenAnswer(i -> topicRows.stream().filter(t -> t.id.equals(i.getArgument(0))).findFirst());
        when(topicTable.existsById(any())).thenAnswer(i -> topicRows.stream().anyMatch(t -> t.id.equals(i.getArgument(0))));
        when(topicTable.save(any())).thenAnswer(i -> { Topic t = i.getArgument(0); if (!topicRows.contains(t)) topicRows.add(t); return t; });
        when(summaryTable.findAll()).thenAnswer(i -> new ArrayList<>(summaryRows));
        doAnswer(i -> {
            LawSummary s = i.getArgument(0);
            summaryRows.removeIf(x -> x.lawId.equals(s.lawId) && x.versionNo == s.versionNo);
            return summaryRows.add(s);
        }).when(summaryTable).save(any(), any());
        when(verificationTable.findAll()).thenAnswer(i -> new ArrayList<>(verificationRows));
        doAnswer(i -> verificationRows.add(i.getArgument(0))).when(verificationTable).save(any());
        when(editTable.findAll()).thenAnswer(i -> new ArrayList<>(editRows));
        doAnswer(i -> editRows.add(i.getArgument(0))).when(editTable).save(any(), any(), any());
        doAnswer(i -> { searchRows.add(0, i.getArgument(0)); return null; }).when(searchLogTable).save(any());
        when(searchLogTable.findTop20ByUserIdOrderByAtDesc(any())).thenAnswer(i -> searchRows.stream().filter(s -> s.userId.equals(i.getArgument(0))).limit(20).toList());
        Map<String, AtomicInteger> counters = new LinkedHashMap<>();
        when(sequences.next(anyString(), any())).thenAnswer(i -> counters.computeIfAbsent(i.getArgument(0), k -> new AtomicInteger(100)).incrementAndGet());

        topicRows.add(new Topic("T1", "การขึ้นทะเบียนพันธุ์"));
        topicRows.add(new Topic("T2", "การส่งออก"));
        lawRows.add(law("L1", "พระราชบัญญัติพันธุ์พืช", "พระราชบัญญัติ", "ใช้บังคับ", "ห้ามมิให้ผู้ใดรวบรวมเมล็ดพันธุ์ควบคุมเพื่อการค้า"));
        lawRows.add(law("L2", "มาตรฐานการผลิตทุเรียน", "มาตรฐาน GAP", "ยกเลิกแล้ว", "แหล่งน้ำต้องสะอาด"));
    }

    /* ---------- ตัวช่วย ---------- */
    static Law law(String id, String name, String type, String status, String content) {
        Law l = new Law();
        l.id = id; l.name = name; l.type = type; l.status = status; l.source = "สำนักงานคณะกรรมการกฤษฎีกา";
        l.sourceUrl = "https://searchlaw.ocs.go.th/" + id; l.createdAt = "2026-01-01T08:00:00+07:00";
        LawVersion v = new LawVersion();
        v.no = 1; v.publishedOn = "2026-01-01"; v.effectiveOn = "2026-01-02"; v.content = content; v.changeNote = "ฉบับแรก"; v.uuid = id + "-v1";
        l.versions.add(v);
        return l;
    }
    static MockHttpServletRequest as(String id, String name, String role) {
        MockHttpServletRequest rq = new MockHttpServletRequest();
        rq.setAttribute(CurrentUser.ATTRIBUTE, new CurrentUser(id, name, role));
        return rq;
    }
    static final MockHttpServletRequest ADMIN = as("U-0001", "สมชาย ใจดี", CurrentUser.ADMIN);
    static final MockHttpServletRequest VERIFIER = as("U-0002", "วิภา ตรวจดี", CurrentUser.VERIFIER);
    static final MockHttpServletRequest FARMER = as("U-0003", "ประยูร ทำนาดี", CurrentUser.FARMER);
    static final MockHttpServletRequest PUBLIC = as("U-0005", "กมลชนก แสงทอง", CurrentUser.PUBLIC);
    static final MockHttpServletRequest NOT_SIGNED_IN = new MockHttpServletRequest();

    Law law(String id) { return lawRows.stream().filter(l -> l.id.equals(id)).findFirst().orElseThrow(); }
    EditRecord lastEdit() { return editRows.get(editRows.size() - 1); }
    static LawInput input(String name, String type, String status, String source, String url) { return new LawInput(name, type, status, source, url, "รายละเอียด"); }
    static VersionInput text(String publishedOn, String effectiveOn, String content, String note) { return new VersionInput(publishedOn, effectiveOn, content, note); }
    static SummaryInput summary(String title, String body) { return new SummaryInput(List.of(new LawSummary.Section(title, body))); }
    static Criteria find(String keyword, Scope scope, String lawName, String plant, String topicId, String type) {
        return new Criteria(keyword, scope, lawName, plant, topicId, type, null, List.of());
    }
    /** ต้องเกิดข้อผิดพลาดตามรหัส HTTP และข้อความที่แจ้งผู้ใช้ */
    static void assertRejected(HttpStatus status, String message, Executable action) {
        ResponseStatusException e = assertThrows(ResponseStatusException.class, action);
        assertEquals(status, e.getStatusCode());
        assertTrue(e.getReason() != null && e.getReason().contains(message), () -> "ข้อความที่ได้: " + e.getReason());
    }
    void databaseCannotSaveLaws() { doThrow(new DataAccessResourceFailureException("database down")).when(lawTable).save(any()); }
    /** เวลาที่ระบบบันทึกต้องเป็นเวลาปัจจุบัน (คลาดเคลื่อนไม่เกิน 1 นาที) */
    static void assertJustNow(String at) { assertTrue(OffsetDateTime.parse(at).isAfter(OffsetDateTime.now().minusMinutes(1)) && OffsetDateTime.parse(at).isBefore(OffsetDateTime.now().plusMinutes(1)), at); }

    /* ================================ U1 ================================ */
    @Nested @Order(1) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U1 จัดการข้อมูลกฎหมายและมาตรฐาน")
    class U1 {
        // Input: ชื่อ ประเภท สถานะ แหล่งที่มา ครบ | Expected: เพิ่มเป็น L101 พร้อมเวอร์ชันที่ 1 และบันทึกผู้เพิ่ม
        @Test @DisplayName("TC-01 เพิ่มข้อมูลกฎหมายใหม่")
        void creates() {
            assertEquals("L101", api.createLaw(input(" ประกาศพืชสงวน ", "ประกาศ", "ใช้บังคับ", "ราชกิจจานุเบกษา", "https://ratchakitcha.soc.go.th/x"), ADMIN).get("id"));
            Law l = law("L101");
            assertEquals("ประกาศพืชสงวน", l.name);
            assertEquals("ประกาศ", l.type);
            assertEquals("ใช้บังคับ", l.status);
            assertEquals("ราชกิจจานุเบกษา", l.source);
            assertEquals("สมชาย ใจดี", l.createdBy);
            assertEquals(1, l.versions.size());
        }
        // Input: ประเภททั้ง 4 แบบ | Expected: เพิ่มได้ทุกประเภท
        @Test @DisplayName("TC-02 รองรับประเภทกฎหมายครบ 4 ประเภท")
        void allTypes() {
            for (String type : List.of("พระราชบัญญัติ", "กฎกระทรวง", "ประกาศ", "มาตรฐาน GAP")) {
                Object id = api.createLaw(input("ทดสอบ " + type, type, "ใช้บังคับ", "x", ""), ADMIN).get("id");
                assertEquals(type, law((String) id).type);
            }
        }
        // Input: แก้ชื่อและสถานะของ L1 | Expected: ข้อมูลเปลี่ยน และประวัติระบุว่าแก้ ชื่อ, สถานะ
        @Test @DisplayName("TC-03 แก้ไขข้อมูลกฎหมายเดิม")
        void edits() {
            api.updateLaw("L1", input("ชื่อใหม่", "พระราชบัญญัติ", "ยกเลิกแล้ว", "สำนักงานคณะกรรมการกฤษฎีกา", ""), ADMIN);
            assertEquals("ชื่อใหม่", law("L1").name);
            assertEquals("ยกเลิกแล้ว", law("L1").status);
            assertEquals("แก้ไข ชื่อ, สถานะ", lastEdit().detail);
        }
        // Input: ขาดชื่อ / ประเภท / สถานะ / แหล่งที่มา ทีละอย่าง | Expected: 400 บอกช่องที่ขาด และไม่บันทึก
        @Test @DisplayName("TC-04 ข้อมูลที่จำเป็นไม่ครบ")
        void incomplete() {
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณากรอกชื่อกฎหมาย", () -> api.createLaw(input(" ", "ประกาศ", "ใช้บังคับ", "x", ""), ADMIN));
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณาเลือกประเภทกฎหมาย", () -> api.createLaw(input("x", "อื่น ๆ", "ใช้บังคับ", "x", ""), ADMIN));
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณาเลือกสถานะ", () -> api.createLaw(input("x", "ประกาศ", "", "x", ""), ADMIN));
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณาระบุแหล่งที่มา", () -> api.createLaw(input("x", "ประกาศ", "ใช้บังคับ", " ", ""), ADMIN));
            verify(lawTable, never()).save(any());
        }
        // Input: ลิงก์ ftp://x | Expected: 400 รูปแบบลิงก์ไม่ถูกต้อง
        @Test @DisplayName("TC-05 ลิงก์แหล่งที่มาผิดรูปแบบ")
        void invalidUrl() { assertRejected(HttpStatus.BAD_REQUEST, "รูปแบบลิงก์ไม่ถูกต้อง", () -> api.createLaw(input("x", "ประกาศ", "ใช้บังคับ", "x", "ftp://x"), ADMIN)); }
        // Input: ฐานข้อมูลบันทึกไม่ได้ | Expected: เกิดข้อผิดพลาด และไม่มีประวัติว่าบันทึกสำเร็จ
        @Test @DisplayName("TC-06 บันทึกข้อมูลกฎหมายไม่สำเร็จ")
        void saveFails() {
            databaseCannotSaveLaws();
            assertThrows(DataAccessResourceFailureException.class, () -> api.createLaw(input("x", "ประกาศ", "ใช้บังคับ", "x", ""), ADMIN));
            assertTrue(editRows.isEmpty());
        }
        // Input: Verifier, Farmer, Public เพิ่มกฎหมาย | Expected: 403 ทุกบทบาท
        @Test @DisplayName("TC-07 บทบาทอื่นเพิ่มกฎหมายไม่ได้")
        void adminOnly() {
            for (var role : List.of(VERIFIER, FARMER, PUBLIC))
                assertRejected(HttpStatus.FORBIDDEN, "ไม่มีสิทธิ์", () -> api.createLaw(input("x", "ประกาศ", "ใช้บังคับ", "x", ""), role));
        }
    }

    /* ================================ U2 ================================ */
    @Nested @Order(2) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U2 จัดการเนื้อหากฎหมาย")
    class U2 {
        // Input: เนื้อหาฉบับเต็ม + วันประกาศ + วันมีผล | Expected: เก็บลงเวอร์ชัน 1 ครบทั้ง 3 ค่า
        @Test @DisplayName("TC-08 บันทึกเนื้อหาฉบับเต็มพร้อมวันที่")
        void saves() {
            api.saveContent("L1", 1, text("2026-03-01", "2026-04-01", " มาตรา 1 เนื้อหาใหม่ ", null), ADMIN);
            LawVersion v = law("L1").versions.get(0);
            assertEquals("มาตรา 1 เนื้อหาใหม่", v.content);
            assertEquals("2026-03-01", v.publishedOn);
            assertEquals("2026-04-01", v.effectiveOn);
            assertEquals("แก้ไขเนื้อหา", lastEdit().type);
        }
        // Input: L404 / ฉบับที่ 9 | Expected: 404 ไม่พบกฎหมาย / ไม่พบฉบับที่ 9
        @Test @DisplayName("TC-09 ไม่พบกฎหมายหรือเวอร์ชันที่ต้องการจัดการ")
        void notFound() {
            assertRejected(HttpStatus.NOT_FOUND, "ไม่พบกฎหมาย L404", () -> api.saveContent("L404", 1, text("2026-03-01", "2026-04-01", "x", null), ADMIN));
            assertRejected(HttpStatus.NOT_FOUND, "ไม่พบฉบับที่ 9", () -> api.saveContent("L1", 9, text("2026-03-01", "2026-04-01", "x", null), ADMIN));
        }
        // Input: ขาดเนื้อหา / วันประกาศ / วันมีผล ทีละอย่าง | Expected: 400 บอกช่องที่ขาด และไม่บันทึก
        @Test @DisplayName("TC-10 เนื้อหาหรือวันที่ไม่ครบถ้วน")
        void incomplete() {
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณากรอกเนื้อหากฎหมาย", () -> api.saveContent("L1", 1, text("2026-03-01", "2026-04-01", " ", null), ADMIN));
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณาระบุวันที่ประกาศ", () -> api.saveContent("L1", 1, text("", "2026-04-01", "x", null), ADMIN));
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณาระบุวันที่มีผลใช้บังคับ", () -> api.saveContent("L1", 1, text("2026-03-01", null, "x", null), ADMIN));
            verify(lawTable, never()).save(any());
        }
        // Input: วันมีผลก่อนวันประกาศ / วันเดียวกัน | Expected: 400 / บันทึกได้
        @Test @DisplayName("TC-11 วันที่มีผลต้องไม่ก่อนวันที่ประกาศ")
        void dateOrder() {
            assertRejected(HttpStatus.BAD_REQUEST, "ต้องไม่ก่อนวันที่ประกาศ", () -> api.saveContent("L1", 1, text("2026-03-02", "2026-03-01", "x", null), ADMIN));
            api.saveContent("L1", 1, text("2026-03-02", "2026-03-02", "x", null), ADMIN);
            assertEquals("2026-03-02", law("L1").versions.get(0).effectiveOn);
        }
        // Input: ฐานข้อมูลบันทึกไม่ได้ | Expected: เกิดข้อผิดพลาด และไม่มีประวัติว่าบันทึกสำเร็จ
        @Test @DisplayName("TC-12 บันทึกเนื้อหาไม่สำเร็จ")
        void saveFails() {
            databaseCannotSaveLaws();
            assertThrows(DataAccessResourceFailureException.class, () -> api.saveContent("L1", 1, text("2026-03-01", "2026-04-01", "x", null), ADMIN));
            assertTrue(editRows.isEmpty());
        }
    }

    /* ================================ U3 ================================ */
    @Nested @Order(3) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U3 จัดการเวอร์ชันกฎหมาย")
    class U3 {
        // Input: แก้คำผิดในฉบับ 1 | Expected: ยังมี 1 เวอร์ชัน เนื้อหาเปลี่ยน มีประวัติ "แก้ไขเล็กน้อย"
        @Test @DisplayName("TC-13 เปลี่ยนแปลงเล็กน้อยแก้ในเวอร์ชันเดิม")
        void minorEdit() {
            api.editMinor("L1", 1, text("2026-01-01", "2026-01-02", "แก้คำผิดแล้ว", "แก้คำผิดมาตรา 2"), ADMIN);
            assertEquals(1, law("L1").versions.size());
            assertEquals("แก้คำผิดแล้ว", law("L1").versions.get(0).content);
            assertEquals("แก้ไขเล็กน้อย", lastEdit().type);
            assertEquals("แก้คำผิดมาตรา 2", lastEdit().detail);
        }
        // Input: เนื้อหาฉบับใหม่ | Expected: ได้ฉบับที่ 2 เชื่อมกับฉบับก่อนหน้า (ฉบับที่ 1)
        @Test @DisplayName("TC-14 เปลี่ยนแปลงสำคัญสร้างเวอร์ชันใหม่ที่เชื่อมกับเวอร์ชันก่อนหน้า")
        void newVersion() {
            assertEquals(2, api.createVersion("L1", text("2026-05-01", "2026-06-01", "เนื้อหาฉบับ 2", "เพิ่มมาตรา 5"), ADMIN).get("no"));
            LawVersion v2 = law("L1").versions.get(1);
            assertEquals(1, v2.previousNo);
            assertEquals("เนื้อหาฉบับ 2", v2.content);
            assertEquals("2026-05-01", v2.publishedOn);
            assertEquals("2026-06-01", v2.effectiveOn);
        }
        // Input: สร้างฉบับ 2 | Expected: เนื้อหาฉบับ 1 ไม่เปลี่ยน
        @Test @DisplayName("TC-15 เวอร์ชันเก่ายังคงอยู่ครบ")
        void oldVersionIsKept() {
            String before = law("L1").versions.get(0).content;
            api.createVersion("L1", text("2026-05-01", "2026-06-01", "เนื้อหาฉบับ 2", "เพิ่มมาตรา 5"), ADMIN);
            assertEquals(2, law("L1").versions.size());
            assertEquals(before, law("L1").versions.get(0).content);
        }
        // Input: L404 | Expected: 404 ไม่พบกฎหมาย
        @Test @DisplayName("TC-16 ไม่พบกฎหมายที่ต้องการสร้างเวอร์ชัน")
        void notFound() { assertRejected(HttpStatus.NOT_FOUND, "ไม่พบกฎหมาย", () -> api.createVersion("L404", text("2026-05-01", "2026-06-01", "x", "x"), ADMIN)); }
        // Input: ไม่ระบุสิ่งที่เปลี่ยน / ไม่มีเนื้อหา | Expected: 400 และไม่มีเวอร์ชันใหม่
        @Test @DisplayName("TC-17 ข้อมูลเวอร์ชันไม่ครบถ้วน")
        void incomplete() {
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณาระบุสิ่งที่เปลี่ยน", () -> api.createVersion("L1", text("2026-05-01", "2026-06-01", "x", " "), ADMIN));
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณาระบุสิ่งที่เปลี่ยน", () -> api.editMinor("L1", 1, text("2026-05-01", "2026-06-01", "x", null), ADMIN));
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณากรอกเนื้อหากฎหมาย", () -> api.createVersion("L1", text("2026-05-01", "2026-06-01", "", "x"), ADMIN));
            assertEquals(1, law("L1").versions.size());
        }
    }

    /* ================================ U4 ================================ */
    @Nested @Order(4) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U4 ดูเวอร์ชันและประวัติการแก้ไข")
    class U4 {
        // Input: L1 มี 2 เวอร์ชัน | Expected: อ่านเนื้อหาและวันที่ของฉบับ 1 และ 2 ได้
        @Test @DisplayName("TC-18 ดูเนื้อหาเวอร์ชันเก่าได้")
        void readsOldVersions() {
            api.createVersion("L1", text("2026-05-01", "2026-06-01", "เนื้อหาฉบับ 2", "เพิ่มมาตรา 5"), ADMIN);
            var versions = api.listLaws(ADMIN).get(0).versions;
            assertEquals(List.of(1, 2), versions.stream().map(v -> v.no).toList());
            assertTrue(versions.get(0).content.contains("เมล็ดพันธุ์ควบคุม"));
            assertEquals("2026-01-01", versions.get(0).publishedOn);
        }
        // Input: Admin แก้ L1 | Expected: ประวัติมี ผู้แก้ไข วันเวลา ประเภท และรายละเอียด
        @Test @DisplayName("TC-19 ประวัติแสดงผู้แก้ไข เวลา ประเภท และรายละเอียด")
        void editDetails() {
            api.editMinor("L1", 1, text("2026-01-01", "2026-01-02", "x", "แก้คำผิด"), ADMIN);
            EditRecord e = api.listEdits(ADMIN).get(0);
            assertEquals("L1", e.lawId);
            assertEquals(1, e.versionNo);
            assertEquals("สมชาย ใจดี", e.editedBy);
            assertJustNow(e.editedAt);
            assertEquals("แก้ไขเล็กน้อย", e.type);
            assertEquals("แก้คำผิด", e.detail);
        }
        // Input: บันทึกเนื้อหาใหม่ | Expected: ประวัติมีเนื้อหาก่อนและหลังให้เปรียบเทียบ
        @Test @DisplayName("TC-20 ประวัติแสดงข้อมูลก่อนและหลังแก้ไข")
        void beforeAndAfter() {
            api.saveContent("L2", 1, text("2026-01-01", "2026-01-02", "น้ำต้องผ่านการตรวจ", null), ADMIN);
            EditRecord e = api.listEdits(ADMIN).get(0);
            assertEquals("แหล่งน้ำต้องสะอาด", e.before);
            assertEquals("น้ำต้องผ่านการตรวจ", e.after);
        }
        // Input: ยังไม่เคยแก้ไข | Expected: รายการว่าง
        @Test @DisplayName("TC-21 ไม่มีประวัติการแก้ไข")
        void empty() { assertTrue(api.listEdits(ADMIN).isEmpty()); }
        // Input: Verifier, Farmer, Public ขอดูประวัติ / ไม่เข้าสู่ระบบ | Expected: ไม่ได้ข้อมูล / 401
        @Test @DisplayName("TC-22 ผู้ไม่มีสิทธิ์ไม่ได้รับประวัติการแก้ไข")
        void adminOnly() {
            api.editMinor("L1", 1, text("2026-01-01", "2026-01-02", "x", "แก้คำผิด"), ADMIN);
            for (var role : List.of(VERIFIER, FARMER, PUBLIC)) assertTrue(api.listEdits(role).isEmpty());
            assertRejected(HttpStatus.UNAUTHORIZED, "กรุณาเข้าสู่ระบบ", () -> api.listEdits(NOT_SIGNED_IN));
        }
    }

    /* ================================ U5 ================================ */
    @Nested @Order(5) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U5 ตรวจสอบความถูกต้องของข้อมูลกฎหมาย")
    class U5 {
        // Input: Verifier ตรวจข้อมูลหลัก ผ่าน พร้อมหมายเหตุ | Expected: เก็บผล หมายเหตุ ผู้ตรวจ และวันที่
        @Test @DisplayName("TC-23 ตรวจข้อมูลหลักและบันทึกผู้ตรวจกับวันที่")
        void verifiesMain() {
            api.recordVerification(new VerificationInput("L1", "main", null, "pass", " ตรงกับต้นฉบับ "), VERIFIER);
            Verification v = verificationRows.get(0);
            assertEquals("pass", v.result);
            assertEquals("ตรงกับต้นฉบับ", v.note);
            assertEquals("วิภา ตรวจดี", v.verifiedBy);
            assertJustNow(v.verifiedAt);
        }
        // Input: ตรวจเวอร์ชัน 1 และสรุปของเวอร์ชัน 1 | Expected: บันทึกแยกตามสิ่งที่ตรวจและเวอร์ชัน
        @Test @DisplayName("TC-24 ตรวจเนื้อหาเวอร์ชันและสรุปกฎหมาย")
        void verifiesVersionAndSummary() {
            api.saveSummary("L1", 1, summary("สาระสำคัญ", "ต้องขออนุญาต"), ADMIN);
            api.recordVerification(new VerificationInput("L1", "version", 1, "pass", ""), VERIFIER);
            api.recordVerification(new VerificationInput("L1", "summary", 1, "pass", ""), VERIFIER);
            assertEquals(List.of("version", "summary"), verificationRows.stream().map(v -> v.target).toList());
            assertTrue(verificationRows.stream().allMatch(v -> v.versionNo == 1));
        }
        // Input: Admin ตรวจ / Farmer และ Public ตรวจ | Expected: Admin ได้ คนอื่น 403
        @Test @DisplayName("TC-25 เฉพาะ Admin และ Verifier ตรวจสอบได้")
        void roles() {
            var in = new VerificationInput("L1", "main", null, "pass", "");
            api.recordVerification(in, ADMIN);
            assertRejected(HttpStatus.FORBIDDEN, "ไม่มีสิทธิ์", () -> api.recordVerification(in, FARMER));
            assertRejected(HttpStatus.FORBIDDEN, "ไม่มีสิทธิ์", () -> api.recordVerification(in, PUBLIC));
            assertEquals(1, verificationRows.size());
        }
        // Input: ไม่ผ่าน หมายเหตุ 4 ตัวอักษร / 5 ตัวอักษร | Expected: 400 / บันทึกได้
        @Test @DisplayName("TC-26 ผลไม่ผ่านต้องระบุหมายเหตุอย่างน้อย 5 ตัวอักษร")
        void failNeedsNote() {
            assertRejected(HttpStatus.BAD_REQUEST, "อย่างน้อย 5 ตัวอักษร", () -> api.recordVerification(new VerificationInput("L1", "main", null, "fail", "1234"), VERIFIER));
            api.recordVerification(new VerificationInput("L1", "main", null, "fail", "12345"), VERIFIER);
            assertEquals("fail", verificationRows.get(0).result);
        }
        // Input: L404 / ฉบับที่ 9 / สรุปที่ไม่มี | Expected: 404 และไม่บันทึก
        @Test @DisplayName("TC-27 ไม่พบข้อมูลที่ต้องการตรวจสอบ")
        void notFound() {
            assertRejected(HttpStatus.NOT_FOUND, "ไม่พบกฎหมาย", () -> api.recordVerification(new VerificationInput("L404", "main", null, "pass", ""), VERIFIER));
            assertRejected(HttpStatus.NOT_FOUND, "ไม่พบฉบับที่ 9", () -> api.recordVerification(new VerificationInput("L1", "version", 9, "pass", ""), VERIFIER));
            assertRejected(HttpStatus.NOT_FOUND, "ไม่พบสรุปของเวอร์ชันนี้", () -> api.recordVerification(new VerificationInput("L1", "summary", 1, "pass", ""), VERIFIER));
            assertTrue(verificationRows.isEmpty());
        }
        // Input: ไม่เลือกสิ่งที่ตรวจ / ผล / เวอร์ชัน | Expected: 400 บอกสิ่งที่ต้องเลือก
        @Test @DisplayName("TC-28 ข้อมูลการตรวจสอบไม่ครบถ้วน")
        void incomplete() {
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณาเลือกสิ่งที่ตรวจสอบ", () -> api.recordVerification(new VerificationInput("L1", "", null, "pass", ""), VERIFIER));
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณาเลือกผลการตรวจสอบ", () -> api.recordVerification(new VerificationInput("L1", "main", null, "", ""), VERIFIER));
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณาเลือกเวอร์ชัน", () -> api.recordVerification(new VerificationInput("L1", "version", null, "pass", ""), VERIFIER));
        }
        // Input: ฐานข้อมูลบันทึกไม่ได้ | Expected: เกิดข้อผิดพลาด ไม่แสดงว่าสำเร็จ
        @Test @DisplayName("TC-29 บันทึกผลการตรวจสอบไม่สำเร็จ")
        void saveFails() {
            doThrow(new DataAccessResourceFailureException("database down")).when(verificationTable).save(any());
            assertThrows(DataAccessResourceFailureException.class, () -> api.recordVerification(new VerificationInput("L1", "main", null, "pass", ""), VERIFIER));
        }
    }

    /* ================================ U6 ================================ */
    @Nested @Order(6) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U6 จัดการหัวข้อกฎหมาย")
    class U6 {
        // Input: หัวข้อ "การนำเข้า" แล้วเปลี่ยนชื่อ | Expected: เพิ่มเป็น T101 และชื่อเปลี่ยน
        @Test @DisplayName("TC-30 เพิ่มและแก้ไขหัวข้อ")
        void createsAndRenames() {
            assertEquals("T101", api.createTopic(new NameBody(" การนำเข้า "), ADMIN).get("id"));
            assertEquals(List.of("การขึ้นทะเบียนพันธุ์", "การส่งออก", "การนำเข้า"), api.listTopics(ADMIN).stream().map(t -> t.name).toList());
            api.renameTopic("T101", new NameBody("การนำเข้าเมล็ดพันธุ์"), ADMIN);
            assertEquals("การนำเข้าเมล็ดพันธุ์", api.listTopics(ADMIN).get(2).name);
        }
        // Input: L1↔T1, L1↔T2, L2↔T1 | Expected: กฎหมายมีหลายหัวข้อ และหัวข้อมีหลายกฎหมาย
        @Test @DisplayName("TC-31 กฎหมายและหัวข้อเชื่อมกันแบบหลายต่อหลาย")
        void manyToMany() {
            api.linkTopic("L1", new TopicLinkBody("T1"), ADMIN);
            api.linkTopic("L1", new TopicLinkBody("T2"), ADMIN);
            api.linkTopic("L2", new TopicLinkBody("T1"), ADMIN);
            assertEquals(List.of("T1", "T2"), law("L1").topicIds);
            assertEquals(List.of("T1"), law("L2").topicIds);
        }
        // Input: นำ L1 ออกจาก T1 | Expected: ไม่มีหัวข้อ T1 และมีประวัติการแก้ไข
        @Test @DisplayName("TC-32 ยกเลิกความสัมพันธ์กับหัวข้อ")
        void unlinks() {
            api.linkTopic("L1", new TopicLinkBody("T1"), ADMIN);
            api.unlinkTopic("L1", "T1", ADMIN);
            assertTrue(law("L1").topicIds.isEmpty());
            assertTrue(lastEdit().detail.contains("นำออกจากหัวข้อ"));
        }
        // Input: L404 / หัวข้อ T404 | Expected: 404
        @Test @DisplayName("TC-33 ไม่พบกฎหมายหรือหัวข้อที่ต้องการเชื่อมโยง")
        void notFound() {
            assertRejected(HttpStatus.NOT_FOUND, "ไม่พบกฎหมาย", () -> api.linkTopic("L404", new TopicLinkBody("T1"), ADMIN));
            assertRejected(HttpStatus.NOT_FOUND, "ไม่พบหัวข้อนี้", () -> api.linkTopic("L1", new TopicLinkBody("T404"), ADMIN));
        }
        // Input: ชื่อว่าง / ชื่อซ้ำ | Expected: 400 / 409 และไม่เพิ่มหัวข้อ
        @Test @DisplayName("TC-34 ชื่อหัวข้อว่างหรือซ้ำ")
        void invalidName() {
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณากรอกชื่อหัวข้อ", () -> api.createTopic(new NameBody(" "), ADMIN));
            assertRejected(HttpStatus.CONFLICT, "มีหัวข้อชื่อนี้แล้ว", () -> api.createTopic(new NameBody("การส่งออก"), ADMIN));
            assertEquals(2, topicRows.size());
        }
        // Input: ฐานข้อมูลบันทึกไม่ได้ | Expected: เกิดข้อผิดพลาด และไม่มีประวัติว่าบันทึกสำเร็จ
        @Test @DisplayName("TC-35 จัดเก็บความสัมพันธ์กับหัวข้อไม่สำเร็จ")
        void saveFails() {
            databaseCannotSaveLaws();
            assertThrows(DataAccessResourceFailureException.class, () -> api.linkTopic("L1", new TopicLinkBody("T1"), ADMIN));
            assertTrue(editRows.isEmpty());
        }
    }

    /* ================================ U7 ================================ */
    @Nested @Order(7) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U7 เชื่อมโยงกฎหมายกับข้อมูลพืช")
    class U7 {
        // Input: L1 + PLT-000123 + ความสัมพันธ์ | Expected: เก็บ plantId และความสัมพันธ์ ชื่อพืชอ่านจากทะเบียน
        @Test @DisplayName("TC-36 เชื่อมโยงกฎหมายกับพืชด้วย plantId")
        void links() {
            api.linkPlant("L1", new PlantLinkBody(RICE, RELATION), ADMIN);
            PlantLink link = api.listLaws(ADMIN).get(0).plants.get(0);
            assertEquals(RICE, link.plantId);
            assertEquals(RELATION, link.relation);
            assertEquals("ข้าว", link.plantName);
        }
        // Input: เชื่อม L1 กับทุเรียน แล้วค้นด้วยชื่อพืช | Expected: พบ L1
        @Test @DisplayName("TC-37 ใช้ความสัมพันธ์ค้นหาตามชื่อพืชได้")
        void searchable() {
            api.linkPlant("L1", new PlantLinkBody(DURIAN, RELATION), ADMIN);
            assertEquals(List.of("L1"), api.search(find(null, null, null, "ทุเรียน", null, null), FARMER));
        }
        // Input: ยกเลิกการเชื่อมโยงข้าว | Expected: ไม่มีพืชเชื่อมโยง
        @Test @DisplayName("TC-38 ยกเลิกการเชื่อมโยงพืช")
        void unlinks() {
            api.linkPlant("L1", new PlantLinkBody(RICE, RELATION), ADMIN);
            api.unlinkPlant("L1", RICE, ADMIN);
            assertTrue(law("L1").plants.isEmpty());
        }
        // Input: ไม่มี plantId / PLT-999999 | Expected: 400 ไม่พบ plantId ในทะเบียนพืช
        @Test @DisplayName("TC-39 ไม่มี plantId หรือไม่พบในทะเบียนพืช")
        void unknownPlant() {
            assertRejected(HttpStatus.BAD_REQUEST, "ไม่พบ plantId", () -> api.linkPlant("L1", new PlantLinkBody(null, RELATION), ADMIN));
            assertRejected(HttpStatus.BAD_REQUEST, "ไม่พบ plantId", () -> api.linkPlant("L1", new PlantLinkBody("PLT-999999", RELATION), ADMIN));
            assertTrue(law("L1").plants.isEmpty());
        }
        // Input: ไม่เลือกความสัมพันธ์ / เชื่อมพืชเดิมซ้ำ | Expected: 400 / 409
        @Test @DisplayName("TC-40 ไม่เลือกความสัมพันธ์หรือเชื่อมโยงซ้ำ")
        void invalidRelationOrDuplicate() {
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณาเลือกความสัมพันธ์", () -> api.linkPlant("L1", new PlantLinkBody(RICE, "อื่น ๆ"), ADMIN));
            api.linkPlant("L1", new PlantLinkBody(RICE, RELATION), ADMIN);
            assertRejected(HttpStatus.CONFLICT, "เชื่อมโยงกับกฎหมายนี้อยู่แล้ว", () -> api.linkPlant("L1", new PlantLinkBody(RICE, RELATION), ADMIN));
        }
        // Input: ฐานข้อมูลบันทึกไม่ได้ | Expected: เกิดข้อผิดพลาด และไม่มีประวัติว่าบันทึกสำเร็จ
        @Test @DisplayName("TC-41 จัดเก็บความสัมพันธ์กับพืชไม่สำเร็จ")
        void saveFails() {
            databaseCannotSaveLaws();
            assertThrows(DataAccessResourceFailureException.class, () -> api.linkPlant("L1", new PlantLinkBody(RICE, RELATION), ADMIN));
            assertTrue(editRows.isEmpty());
        }
    }

    /* ================================ U8 ================================ */
    @Nested @Order(8) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U8 ค้นหากฎหมายและมาตรฐาน")
    class U8 {
        @BeforeEach void links() {
            law("L1").topicIds.add("T1");
            law("L1").plants.add(new PlantLink(RICE, RELATION));
            law("L2").plants.add(new PlantLink(DURIAN, RELATION));
        }
        // Input: ชื่อกฎหมาย "พันธุ์พืช" | Expected: พบ L1
        @Test @DisplayName("TC-42 ค้นหาด้วยชื่อกฎหมาย")
        void byName() { assertEquals(List.of("L1"), api.search(find(null, null, "พันธุ์พืช", null, null, null), PUBLIC)); }
        // Input: พืช "ข้าว" / หัวข้อ T1 | Expected: พบ L1 ทั้งสองแบบ
        @Test @DisplayName("TC-43 ค้นหาด้วยชื่อพืชหรือหัวข้อ")
        void byPlantOrTopic() {
            assertEquals(List.of("L1"), api.search(find(null, null, null, "ข้าว", null, null), FARMER));
            assertEquals(List.of("L1"), api.search(find(null, null, null, null, "T1", null), FARMER));
        }
        // Input: คำในตัวบท "น้ำต้องสะอาด" เลือกค้นเฉพาะเนื้อหา / เฉพาะชื่อ | Expected: พบ L2 / ไม่พบ
        @Test @DisplayName("TC-44 ค้นหาจากเนื้อหาฉบับเต็ม")
        void byContent() {
            assertEquals(List.of("L2"), api.search(find("น้ำต้องสะอาด", new Scope(false, true, false), null, null, null, null), FARMER));
            assertEquals(List.of(), api.search(find("น้ำต้องสะอาด", new Scope(true, false, false), null, null, null, null), FARMER));
        }
        // Input: คำในสรุป "ขออนุญาตก่อนขาย" เลือกค้นเฉพาะสรุป | Expected: พบ L1
        @Test @DisplayName("TC-45 ค้นหาจากเนื้อหาสรุป")
        void bySummary() {
            api.saveSummary("L1", 1, summary("สาระสำคัญ", "ต้องขออนุญาตก่อนขาย"), ADMIN);
            assertEquals(List.of("L1"), api.search(find("ขออนุญาตก่อนขาย", new Scope(false, false, true), null, null, null, null), FARMER));
        }
        // Input: พืช=ข้าว + ประเภท พ.ร.บ. / พืช=ข้าว + ประเภท GAP | Expected: พบ L1 / ไม่พบ (ต้องตรงทุกเงื่อนไข)
        @Test @DisplayName("TC-46 ค้นหาหลายเงื่อนไขร่วมกัน")
        void combined() {
            assertEquals(List.of("L1"), api.search(find("เมล็ดพันธุ์", null, "พันธุ์พืช", "ข้าว", "T1", "พระราชบัญญัติ"), FARMER));
            assertEquals(List.of(), api.search(find(null, null, null, "ข้าว", null, "มาตรฐาน GAP"), FARMER));
        }
        // Input: ค้นพร้อมเงื่อนไข 1 ข้อ | Expected: บันทึกเงื่อนไข จำนวนผล และเห็นเฉพาะของตนเอง
        @Test @DisplayName("TC-47 บันทึกประวัติการค้นหา เงื่อนไข และจำนวนผลลัพธ์")
        void logs() {
            api.search(new Criteria(null, null, null, "ข้าว", null, null, null, List.of("ชื่อพืช: ข้าว")), FARMER);
            SearchLog log = api.mySearchLog(FARMER).get(0);
            assertEquals(List.of("ชื่อพืช: ข้าว"), log.conditions);
            assertEquals(1, log.resultCount);
            assertJustNow(log.at);
            assertTrue(api.mySearchLog(PUBLIC).isEmpty());
        }
        // Input: คำที่ไม่มีในระบบ | Expected: ผลว่าง และบันทึกจำนวนผล 0
        @Test @DisplayName("TC-48 ไม่พบข้อมูลที่ตรงกับเงื่อนไข")
        void nothingFound() {
            assertEquals(List.of(), api.search(find("ไม่มีคำนี้แน่นอน", null, null, null, null, null), FARMER));
            assertEquals(0, api.mySearchLog(FARMER).get(0).resultCount);
        }
        // Input: ไม่ระบุเงื่อนไข | Expected: 400 ให้ระบุเงื่อนไข และไม่บันทึกประวัติ
        @Test @DisplayName("TC-49 ไม่ได้ระบุเงื่อนไขการค้นหา")
        void noCondition() {
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณาระบุเงื่อนไขการค้นหาอย่างน้อย 1 ข้อ", () -> api.search(find(" ", null, null, null, null, null), FARMER));
            assertTrue(searchRows.isEmpty());
        }
        // Input: ฐานข้อมูลอ่านไม่ได้ | Expected: เกิดข้อผิดพลาด ไม่แสดงเป็น "ไม่พบข้อมูล"
        @Test @DisplayName("TC-50 ค้นหาไม่สำเร็จ")
        void searchFails() {
            doThrow(new DataAccessResourceFailureException("database down")).when(lawTable).findAll();
            assertThrows(DataAccessResourceFailureException.class, () -> api.search(find("x", null, null, null, null, null), FARMER));
        }
    }

    /* ================================ U9 ================================ */
    @Nested @Order(9) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U9 ดูสรุปกฎหมาย")
    class U9 {
        // Input: สรุป 2 หัวข้อ | Expected: เกษตรกรอ่านได้ครบตามลำดับ
        @Test @DisplayName("TC-51 เกษตรกรอ่านสรุปกฎหมาย")
        void reads() {
            api.saveSummary("L1", 1, new SummaryInput(List.of(new LawSummary.Section("สาระสำคัญ", "ต้องขออนุญาต"), new LawSummary.Section("ข้อยกเว้น", "ใช้ในแปลงตนเอง"))), ADMIN);
            LawSummary s = api.listSummaries(FARMER).get(0);
            assertEquals(List.of("สาระสำคัญ", "ข้อยกเว้น"), s.sections.stream().map(LawSummary.Section::title).toList());
        }
        // Input: สรุปของฉบับ 1 และ 2 | Expected: ได้แยกตามเวอร์ชัน อ่านของฉบับเก่าได้
        @Test @DisplayName("TC-52 สรุปแยกตามเวอร์ชันและอ่านของเวอร์ชันเก่าได้")
        void perVersion() {
            api.createVersion("L1", text("2026-05-01", "2026-06-01", "ฉบับ 2", "แก้"), ADMIN);
            api.saveSummary("L1", 1, summary("สาระสำคัญ", "สรุปฉบับ 1"), ADMIN);
            api.saveSummary("L1", 2, summary("สาระสำคัญ", "สรุปฉบับ 2"), ADMIN);
            Map<Integer, String> byVersion = new LinkedHashMap<>();
            api.listSummaries(FARMER).forEach(s -> byVersion.put(s.versionNo, s.sections.get(0).body()));
            assertEquals(Map.of(1, "สรุปฉบับ 1", 2, "สรุปฉบับ 2"), byVersion);
        }
        // Input: สรุปฉบับ 1 ผ่าน ฉบับ 2 ยังไม่ตรวจ | Expected: เกษตรกรได้ผลตรวจที่บอกว่าผ่านเฉพาะฉบับ 1
        @Test @DisplayName("TC-53 แยกได้ว่าสรุปของเวอร์ชันใดผ่านการตรวจสอบ")
        void verifiedSummary() {
            api.createVersion("L1", text("2026-05-01", "2026-06-01", "ฉบับ 2", "แก้"), ADMIN);
            api.saveSummary("L1", 1, summary("ก", "1"), ADMIN);
            api.saveSummary("L1", 2, summary("ก", "2"), ADMIN);
            api.recordVerification(new VerificationInput("L1", "summary", 1, "pass", ""), VERIFIER);
            var passed = api.listVerifications(FARMER).stream().filter(v -> "summary".equals(v.target) && "pass".equals(v.result)).map(v -> v.versionNo).toList();
            assertEquals(List.of(1), passed);
        }
        // Input: เปิดกฎหมาย L1 | Expected: มีลิงก์ต้นฉบับ
        @Test @DisplayName("TC-54 มีลิงก์ไปยังต้นฉบับกฎหมาย")
        void sourceLink() { assertEquals("https://searchlaw.ocs.go.th/L1", api.listLaws(FARMER).get(0).sourceUrl); }
        // Input: ยังไม่มีสรุป | Expected: รายการว่าง
        @Test @DisplayName("TC-55 ไม่มีสรุปของเวอร์ชันที่เลือก")
        void empty() { assertTrue(api.listSummaries(FARMER).isEmpty()); }
        // Input: บุคคลทั่วไปขอสรุป | Expected: ไม่ได้ข้อมูลสรุป
        @Test @DisplayName("TC-56 บุคคลทั่วไปไม่ได้รับข้อมูลสรุป")
        void publicCannotRead() {
            api.saveSummary("L1", 1, summary("ก", "1"), ADMIN);
            assertTrue(api.listSummaries(PUBLIC).isEmpty());
        }
    }

    /* ================================ U10 ================================ */
    @Nested @Order(10) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U10 ดูวันที่ตรวจสอบความถูกต้องล่าสุด")
    class U10 {
        // Input: L1 ตรวจแล้ว | Expected: ทั้ง 4 บทบาทเห็นวันที่ตรวจ
        @Test @DisplayName("TC-57 ทุกบทบาทเห็นวันที่ตรวจสอบล่าสุด")
        void everyRole() {
            api.recordVerification(new VerificationInput("L1", "main", null, "pass", ""), VERIFIER);
            for (var role : List.of(ADMIN, VERIFIER, FARMER, PUBLIC)) assertJustNow(api.listVerifications(role).get(0).verifiedAt);
        }
        // Input: เคยตรวจปี 2025 แล้วตรวจใหม่วันนี้ | Expected: วันที่ล่าสุดคือวันนี้
        @Test @DisplayName("TC-58 วันที่ล่าสุดเปลี่ยนเมื่อตรวจสอบใหม่")
        void newest() {
            Verification old = new Verification(); old.id = "V1"; old.lawId = "L1"; old.target = "main"; old.result = "pass"; old.verifiedAt = "2025-01-01T08:00:00+07:00";
            verificationRows.add(old);
            api.recordVerification(new VerificationInput("L1", "main", null, "pass", ""), VERIFIER);
            assertJustNow(api.listVerifications(FARMER).stream().map(v -> v.verifiedAt).max(String::compareTo).orElseThrow());
        }
        // Input: L2 ยังไม่เคยตรวจ | Expected: ไม่มีวันที่ของ L2
        @Test @DisplayName("TC-59 กฎหมายที่ยังไม่เคยตรวจสอบไม่มีวันที่")
        void neverVerified() {
            api.recordVerification(new VerificationInput("L1", "main", null, "pass", ""), VERIFIER);
            assertTrue(api.listVerifications(FARMER).stream().noneMatch(v -> "L2".equals(v.lawId)));
        }
        // Input: ไม่ได้เข้าสู่ระบบ | Expected: 401 ให้เข้าสู่ระบบก่อน
        @Test @DisplayName("TC-60 ยังไม่เข้าสู่ระบบดูวันที่ตรวจสอบไม่ได้")
        void signInFirst() { assertRejected(HttpStatus.UNAUTHORIZED, "กรุณาเข้าสู่ระบบ", () -> api.listVerifications(NOT_SIGNED_IN)); }
    }

    /* ================================ U11 ================================ */
    @Nested @Order(11) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U11 ดูประวัติการตรวจสอบความถูกต้อง")
    class U11 {
        // Input: ตรวจไม่ผ่าน แล้วตรวจใหม่ผ่าน | Expected: เก็บครบ 2 ครั้ง ผลเดิมไม่ถูกทับ
        @Test @DisplayName("TC-61 เก็บประวัติการตรวจสอบทุกครั้ง")
        void keepsAll() {
            api.recordVerification(new VerificationInput("L1", "main", null, "fail", "ชื่อไม่ตรงต้นฉบับ"), VERIFIER);
            api.recordVerification(new VerificationInput("L1", "main", null, "pass", "แก้ไขแล้ว"), ADMIN);
            assertEquals(List.of("fail", "pass"), api.listVerifications(FARMER).stream().map(v -> v.result).toList());
        }
        // Input: ดูประวัติของ L1 | Expected: มีผล หมายเหตุ ผู้ตรวจ และวันที่
        @Test @DisplayName("TC-62 ประวัติแสดงผล หมายเหตุ ผู้ตรวจ และวันที่")
        void details() {
            api.recordVerification(new VerificationInput("L1", "version", 1, "fail", "วันที่ไม่ตรงต้นฉบับ"), VERIFIER);
            Verification v = api.listVerifications(PUBLIC).get(0);
            assertEquals("fail", v.result);
            assertEquals("วันที่ไม่ตรงต้นฉบับ", v.note);
            assertEquals("วิภา ตรวจดี", v.verifiedBy);
            assertEquals(1, v.versionNo);
            assertJustNow(v.verifiedAt);
        }
        // Input: ยังไม่เคยตรวจ | Expected: รายการว่าง
        @Test @DisplayName("TC-63 ไม่มีประวัติการตรวจสอบ")
        void empty() { assertTrue(api.listVerifications(FARMER).isEmpty()); }
        // Input: ไม่ได้เข้าสู่ระบบ | Expected: 401 ไม่ให้เรียกดู
        @Test @DisplayName("TC-64 ผู้ไม่มีสิทธิ์ดูประวัติการตรวจสอบไม่ได้")
        void signInFirst() {
            api.recordVerification(new VerificationInput("L1", "main", null, "pass", ""), VERIFIER);
            assertRejected(HttpStatus.UNAUTHORIZED, "กรุณาเข้าสู่ระบบ", () -> api.listVerifications(NOT_SIGNED_IN));
        }
    }
}
