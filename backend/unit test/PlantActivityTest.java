import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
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
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.auth.plantcheck.model.Applicability;
import th.ac.ipm.auth.plantcheck.model.LegalReference;
import th.ac.ipm.auth.plantcheck.model.RequiredDocument;
import th.ac.ipm.auth.plantcheck.model.Requirement;
import th.ac.ipm.auth.plantcheck.model.RequirementVersion;
import th.ac.ipm.auth.plantcheck.model.SavedCheck;
import th.ac.ipm.auth.plantcheck.service.AdminService;
import th.ac.ipm.auth.plantcheck.service.AdminService.DraftFields;
import th.ac.ipm.auth.plantcheck.service.AdminService.EndInput;
import th.ac.ipm.auth.plantcheck.service.AdminService.ReferenceInput;
import th.ac.ipm.auth.plantcheck.service.CheckService;
import th.ac.ipm.auth.plantcheck.service.CheckService.CheckInput;
import th.ac.ipm.auth.plantcheck.service.CheckStore;
import th.ac.ipm.auth.plantcheck.service.LawReader;
import th.ac.ipm.auth.plantcheck.service.RequirementRules;
import th.ac.ipm.auth.plantcheck.service.RuleStore;
import th.ac.ipm.auth.plantcheck.web.PlantAdminController;
import th.ac.ipm.auth.plantcheck.web.PlantCheckController;
import th.ac.ipm.auth.platform.CurrentUser;
import th.ac.ipm.auth.platform.PlantDirectory;
import th.ac.ipm.auth.platform.PlantRegistryController;
import th.ac.ipm.auth.platform.Sequences;
import th.ac.ipm.auth.platform.TestCasePrinter;

/**
 * Unit Test ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม ครบทุก System Use Case (U1–U13)
 *
 * ทดสอบโค้ดจริงของ controller และ service โดยจำลองเฉพาะส่วนที่ติดต่อฐานข้อมูล (RuleStore, CheckStore, LawReader, Sequences)
 * ด้วย Mockito จึงไม่ต้องเปิด MongoDB และไม่แตะข้อมูลจริง
 *
 * รันเฉพาะไฟล์นี้: mvn test -Dtest=PlantActivityTest
 */
@DisplayName("ระบบตรวจสอบข้อกำหนดตามพืชและกิจกรรม")
@TestClassOrder(ClassOrderer.OrderAnnotation.class)
@ExtendWith(TestCasePrinter.class)
class PlantActivityTest {
    static final String RICE = "PLT-000123", CORN = "PLT-000311", CASSAVA = "PLT-000450", DURIAN = "PLT-000502";
    static final String RICE_A = "VAR-123-01", RICE_B = "VAR-123-02", DURIAN_A = "VAR-502-01";

    /* ---------- ส่วนที่จำลองแทนฐานข้อมูล ---------- */
    final List<Requirement> requirementTable = new ArrayList<>();
    final List<LegalReference> referenceTable = new ArrayList<>();
    final List<CheckStore.Stored> checkTable = new ArrayList<>();
    final RuleStore ruleStore = mock(RuleStore.class);
    final CheckStore checkStore = mock(CheckStore.class);
    final LawReader lawReader = mock(LawReader.class);
    final Sequences sequences = mock(Sequences.class);

    /* ---------- โค้ดจริงที่ทดสอบ ---------- */
    final PlantDirectory plants = PlantDirectory.demo();
    final PlantRegistryController registry = new PlantRegistryController(plants);
    final PlantCheckController check = new PlantCheckController(new CheckService(ruleStore, checkStore, plants, lawReader), plants);
    final PlantAdminController admin = new PlantAdminController(new AdminService(ruleStore, plants, new ObjectMapper(), sequences, lawReader));

    @BeforeEach
    void setUp() {
        when(ruleStore.findAll()).thenAnswer(i -> new ArrayList<>(requirementTable));
        when(ruleStore.findById(any())).thenAnswer(i -> requirementTable.stream().filter(r -> r.id.equals(i.getArgument(0))).findFirst());
        when(ruleStore.insert(any())).thenAnswer(i -> { requirementTable.add(stored(i.getArgument(0))); return i.getArgument(0); });
        when(ruleStore.save(any())).thenAnswer(i -> stored(i.getArgument(0)));
        when(ruleStore.findAllReferences()).thenAnswer(i -> new ArrayList<>(referenceTable));
        when(ruleStore.referenceExists(any())).thenAnswer(i -> reference(i.getArgument(0)) != null);
        when(ruleStore.lawExists(any())).thenAnswer(i -> "L1".equals(i.getArgument(0)));
        doAnswer(i -> referenceTable.add(i.getArgument(0))).when(ruleStore).insertReference(any());
        doAnswer(i -> { LegalReference x = i.getArgument(0); referenceTable.replaceAll(r -> r.id.equals(x.id) ? x : r); return null; }).when(ruleStore).saveReference(any());

        when(checkStore.save(any())).thenAnswer(i -> {
            CheckStore.Stored s = i.getArgument(0);
            s.record().id = "CHK-" + (checkTable.size() + 1);
            checkTable.add(0, s); // ใหม่สุดอยู่บนสุด เหมือนการเรียงของตารางจริง
            return s;
        });
        when(checkStore.findByUser(any())).thenAnswer(i -> checkTable.stream().filter(s -> s.record().userId.equals(i.getArgument(0))).toList());
        when(checkStore.find(any(), any())).thenAnswer(i -> checkTable.stream()
                .filter(s -> s.record().id.equals(i.getArgument(0)) && s.record().userId.equals(i.getArgument(1))).findFirst());

        Map<String, AtomicInteger> counters = new LinkedHashMap<>();
        when(sequences.next(anyString(), any())).thenAnswer(i -> counters.computeIfAbsent(i.getArgument(0), k -> new AtomicInteger(100)).incrementAndGet());
        when(lawReader.states()).thenReturn(Map.of());
        when(lawReader.law(any())).thenReturn(Optional.empty());

        LegalReference ref = new LegalReference();
        ref.id = "REF-1"; ref.kind = "external"; ref.title = "ประกาศกรมวิชาการเกษตร"; ref.url = "https://www.doa.go.th/notice"; ref.section = "ข้อ 3";
        referenceTable.add(ref);
    }

    /** ฐานข้อมูลจริงให้ key กับทุกเวอร์ชัน และเก็บสำเนาแหล่งอ้างอิงไว้กับเวอร์ชันที่เผยแพร่ */
    Requirement stored(Requirement r) {
        for (RequirementVersion v : r.versions) {
            if (v.uuid == null || r.versions.stream().anyMatch(o -> o != v && v.uuid.equals(o.uuid))) v.uuid = UUID.randomUUID().toString();
            if ("published".equals(v.status) && v.referenceCopies == null) v.referenceCopies = v.referenceIds.stream().map(this::reference).filter(Objects::nonNull).toList();
        }
        return r;
    }
    LegalReference reference(String id) { return referenceTable.stream().filter(r -> r.id.equals(id)).findFirst().orElse(null); }

    /* ---------- ตัวช่วย ---------- */
    static MockHttpServletRequest as(String id, String name, String role) {
        MockHttpServletRequest rq = new MockHttpServletRequest();
        rq.setAttribute(CurrentUser.ATTRIBUTE, new CurrentUser(id, name, role));
        return rq;
    }
    static final MockHttpServletRequest FARMER = as("U-0003", "ประยูร ทำนาดี", CurrentUser.FARMER);
    static final MockHttpServletRequest OTHER_FARMER = as("U-0009", "เกษตรกรคนอื่น", CurrentUser.FARMER);
    static final MockHttpServletRequest ADMIN = as("U-0001", "สมชาย ใจดี", CurrentUser.ADMIN);
    static final MockHttpServletRequest NOT_SIGNED_IN = new MockHttpServletRequest();

    static String days(int n) { return LocalDate.parse(RequirementRules.today()).plusDays(n).toString(); }

    static Applicability scope(String plantId, List<String> activities, List<String> varietyIds, List<String> countries) {
        Applicability a = new Applicability();
        a.plantId = plantId; a.activities = activities; a.varietyIds = varietyIds; a.countries = countries;
        return a;
    }
    static RequirementVersion version(int no, String status, String permit, String effectiveFrom, Applicability... scopes) {
        RequirementVersion v = new RequirementVersion();
        v.no = no; v.status = status; v.title = "ข้อกำหนดฉบับที่ " + no; v.conditions = "เงื่อนไขฉบับที่ " + no;
        v.jurisdiction = scopes.length > 0 && scopes[0].countries != null ? "DEST" : "TH";
        v.permit = permit; v.effectiveFrom = effectiveFrom; v.applicability = new ArrayList<>(List.of(scopes));
        v.documents = new ArrayList<>(List.of(new RequiredDocument("สำเนาบัตรประชาชน", "", true, "กรมการปกครอง")));
        v.referenceIds = new ArrayList<>(List.of("REF-1"));
        if ("published".equals(status)) v.publishedAt = days(-1) + "T08:00:00+07:00";
        return v;
    }
    /** เพิ่มข้อกำหนดลงตารางจำลอง: รหัส R{n} / PR-00{n} */
    Requirement given(int n, RequirementVersion... versions) {
        Requirement r = new Requirement();
        r.id = "R" + n; r.code = String.format("PR-%03d", n); r.versions = new ArrayList<>(List.of(versions));
        requirementTable.add(stored(r));
        return r;
    }
    /** ข้อกำหนดตามกฎหมายไทยที่เผยแพร่และมีผลแล้ว */
    Requirement givenInUse(int n, String permit, String plantId, String activity) {
        return given(n, version(1, "published", permit, days(-10), scope(plantId, List.of(activity), null, null)));
    }
    /** ข้อกำหนดของประเทศปลายทางที่เผยแพร่และมีผลแล้ว */
    Requirement givenDestination(int n, String plantId, String country) {
        return given(n, version(1, "published", "required", days(-10), scope(plantId, List.of("export"), null, List.of(country))));
    }
    Requirement givenDraft(int n) { return given(n, version(1, "draft", "required", days(-1), scope(RICE, List.of("sell"), null, null))); }

    Map<String, Object> evaluate(String plantId, String activity, String varietyId, String country) {
        return check.evaluate(new CheckInput(plantId, activity, varietyId, country), FARMER);
    }
    @SuppressWarnings("unchecked") static List<Map<String, Object>> rows(Map<String, Object> result, String key) { return (List<Map<String, Object>>) result.get(key); }
    @SuppressWarnings("unchecked") static Map<String, Object> map(Map<String, Object> result, String key) { return (Map<String, Object>) result.get(key); }
    @SuppressWarnings("unchecked") static List<String> warnings(Map<String, Object> result) { return (List<String>) result.get("warnings"); }
    static List<Object> codes(Map<String, Object> result) { return rows(result, "items").stream().map(i -> i.get("code")).toList(); }
    static void assertWarns(Map<String, Object> result, String text) {
        assertTrue(warnings(result).stream().anyMatch(w -> w.contains(text)), () -> "ไม่พบคำเตือน “" + text + "” ใน " + warnings(result));
    }
    /** ต้องเกิดข้อผิดพลาดตามรหัส HTTP และข้อความที่แจ้งผู้ใช้ */
    static void assertRejected(HttpStatus status, String message, Executable action) {
        ResponseStatusException e = assertThrows(ResponseStatusException.class, action);
        assertEquals(status, e.getStatusCode());
        assertTrue(e.getReason() != null && e.getReason().contains(message), () -> "ข้อความที่ได้: " + e.getReason());
    }
    static DraftFields fields(String title, String conditions, String permit, String effectiveFrom) {
        return new DraftFields(title, "TH", permit, false, conditions, effectiveFrom, "");
    }
    static final DraftFields VALID = fields("การขายเมล็ดพันธุ์ควบคุม", "ต้องมีใบอนุญาตขาย", "required", "2026-01-01");

    /* ================================ U1 ================================ */
    @Nested @Order(1) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U1 เลือกชนิดพืชและกิจกรรมที่ต้องการตรวจสอบ")
    class U1 {
        // Input: เกษตรกรเปิดหน้าตรวจสอบ | Expected: ได้รายการพืช 7 ชนิด พร้อมรหัสและชื่อ
        @Test @DisplayName("TC-01 แสดงรายการชนิดพืชที่เลือกได้")
        void listsPlants() {
            var list = registry.plants(FARMER);
            assertEquals(7, list.size());
            assertTrue(list.contains(Map.of("plantId", RICE, "name", "ข้าว")));
            assertTrue(list.contains(Map.of("plantId", DURIAN, "name", "ทุเรียน")));
            assertTrue(list.contains(Map.of("plantId", "PLT-000810", "name", "กัญชง")));
        }
        // Input: เกษตรกรเปิดรายการพืชให้เลือก | Expected: เฉพาะพืชที่มีพันธุ์ในทะเบียนพันธุ์พืช
        @Test @DisplayName("TC-09 รายการพืชให้เลือกมีเฉพาะพืชที่มีพันธุ์ในทะเบียน")
        void listsOnlyPlantsWithVarieties() {
            var all = registry.plants(FARMER);
            var shown = check.plants(FARMER);
            assertEquals(all.stream().filter(p -> plants.hasVarieties(p.get("plantId"))).toList(), shown);
            assertTrue(shown.contains(Map.of("plantId", RICE, "name", "ข้าว")));
            assertTrue(shown.size() < all.size());
        }
        // Input: พืช=ข้าว กับกิจกรรมทั้ง 4 | Expected: รายการกิจกรรมครบ 4 และรับได้ทุกกิจกรรม
        @Test @DisplayName("TC-02 เลือกกิจกรรมได้ครบ 4 กิจกรรม")
        void fourActivities() {
            assertEquals(List.of("keep_seed", "exchange", "sell", "export"), RequirementRules.ACTIVITIES);
            for (String a : RequirementRules.ACTIVITIES) assertEquals(a, map(evaluate(RICE, a, null, "export".equals(a) ? "CN" : null), "input").get("activity"));
        }
        // Input: ข้าว + ขาย | Expected: ระบบรับชนิดพืชและกิจกรรมที่เลือกไปใช้ตรวจสอบ
        @Test @DisplayName("TC-03 รับชนิดพืชและกิจกรรมที่เลือกไปใช้ตรวจสอบ")
        void acceptsSelection() {
            var input = map(evaluate(RICE, "sell", null, null), "input");
            assertEquals(RICE, input.get("plantId"));
            assertEquals("ข้าว", input.get("plantName"));
            assertEquals("sell", input.get("activity"));
        }
        // Input: ไม่เลือกพืช | Expected: 400 แจ้งให้เลือกชนิดพืชและกิจกรรม
        @Test @DisplayName("TC-04 ไม่ได้เลือกชนิดพืช")
        void plantMissing() { assertRejected(HttpStatus.BAD_REQUEST, "กรุณาเลือกชนิดพืชและกิจกรรม", () -> evaluate(null, "sell", null, null)); }
        // Input: ไม่เลือกกิจกรรม (ว่าง) | Expected: 400 แจ้งให้เลือกชนิดพืชและกิจกรรม
        @Test @DisplayName("TC-05 ไม่ได้เลือกกิจกรรม")
        void activityMissing() { assertRejected(HttpStatus.BAD_REQUEST, "กรุณาเลือกชนิดพืชและกิจกรรม", () -> evaluate(RICE, " ", null, null)); }
        // Input: กิจกรรม=import | Expected: 400 กิจกรรมไม่ถูกต้อง
        @Test @DisplayName("TC-06 กิจกรรมอยู่นอกรายการที่กำหนด")
        void unknownActivity() { assertRejected(HttpStatus.BAD_REQUEST, "กิจกรรมไม่ถูกต้อง", () -> evaluate(RICE, "import", null, null)); }
        // Input: อ่านตารางพืชจากฐานข้อมูลไม่ได้ | Expected: เกิดข้อผิดพลาด ไม่ส่งรายการว่างเหมือนสำเร็จ
        @Test @DisplayName("TC-07 โหลดรายการชนิดพืชไม่ได้")
        void plantListUnavailable() {
            MongoTemplate down = mock(MongoTemplate.class);
            when(down.findAll(any())).thenThrow(new DataAccessResourceFailureException("database down"));
            var broken = new PlantRegistryController(new PlantDirectory(down));
            assertThrows(DataAccessResourceFailureException.class, () -> broken.plants(FARMER));
        }
        // Input: ไม่ได้เข้าสู่ระบบ | Expected: 401 ให้เข้าสู่ระบบก่อน
        @Test @DisplayName("TC-08 ยังไม่ได้เข้าสู่ระบบ")
        void signInFirst() { assertRejected(HttpStatus.UNAUTHORIZED, "กรุณาเข้าสู่ระบบ", () -> registry.plants(NOT_SIGNED_IN)); }
    }

    /* ================================ U2 ================================ */
    @Nested @Order(2) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U2 ระบุข้อมูลเพิ่มเติมสำหรับการตรวจสอบ")
    class U2 {
        // Input: ขอรายชื่อประเทศ | Expected: มีจีน (CN) และไม่มีไทย (TH)
        @Test @DisplayName("TC-09 แสดงรายชื่อประเทศปลายทาง")
        void listsCountries() {
            var codes = check.countries(FARMER).stream().map(c -> c.get("code")).toList();
            assertTrue(codes.contains("CN"));
            assertFalse(codes.contains("TH"));
        }
        // Input: ทุเรียน + ส่งออก + CN | Expected: ผลเก็บประเทศปลายทางเป็น CN
        @Test @DisplayName("TC-10 ส่งออกพร้อมระบุประเทศปลายทาง")
        void exportWithCountry() {
            var input = map(evaluate(DURIAN, "export", null, "CN"), "input");
            assertEquals("CN", input.get("countryCode"));
            assertEquals("จีน", input.get("countryName"));
        }
        // Input: ทุเรียน + ส่งออก ไม่ระบุประเทศ | Expected: 400 กรุณาระบุประเทศปลายทาง
        @Test @DisplayName("TC-11 ส่งออกแต่ไม่ระบุประเทศปลายทาง")
        void exportWithoutCountry() { assertRejected(HttpStatus.BAD_REQUEST, "กรุณาระบุประเทศปลายทาง", () -> evaluate(DURIAN, "export", null, "")); }
        // Input: ประเทศ=ZZ | Expected: 400 ประเทศปลายทางไม่ถูกต้อง
        @Test @DisplayName("TC-12 ประเทศปลายทางไม่มีในรายการ")
        void unknownCountry() { assertRejected(HttpStatus.BAD_REQUEST, "ประเทศปลายทางไม่ถูกต้อง", () -> evaluate(DURIAN, "export", null, "ZZ")); }
        // Input: ข้อกำหนดเฉพาะพันธุ์ของข้าว | Expected: ข้าว needsVariety=true ข้าวโพด=false
        @Test @DisplayName("TC-13 ขอพันธุ์พืชเมื่อข้อกำหนดแตกต่างตามพันธุ์")
        void asksVarietyOnlyWhenNeeded() {
            given(1, version(1, "published", "required", days(-1), scope(RICE, List.of("sell"), List.of(RICE_A), null)));
            assertEquals(true, check.varietyDependence(RICE, "sell", FARMER).get("needsVariety"));
            assertEquals(false, check.varietyDependence(CORN, "sell", FARMER).get("needsVariety"));
        }
        // Input: ข้าว + ขาย + พันธุ์ ก | Expected: ผลเก็บพันธุ์ที่ระบุ
        @Test @DisplayName("TC-14 ระบุพันธุ์พืชเพิ่มเติม")
        void acceptsVariety() {
            assertTrue(registry.varieties(RICE, FARMER).stream().anyMatch(v -> RICE_A.equals(v.get("varietyId"))));
            var input = map(evaluate(RICE, "sell", RICE_A, null), "input");
            assertEquals(RICE_A, input.get("varietyId"));
            assertEquals("ข้าวพันธุ์ตัวอย่าง ก", input.get("varietyName"));
        }
        // Input: ข้อกำหนดใช้กับพันธุ์ ก แต่ระบุพันธุ์ ข | Expected: เตือนว่าข้อมูลอาจไม่เพียงพอ
        @Test @DisplayName("TC-15 พันธุ์ที่ระบุจับคู่กับข้อกำหนดไม่ได้")
        void varietyDoesNotMatch() {
            given(1, version(1, "published", "required", days(-1), scope(RICE, List.of("sell"), List.of(RICE_A), null)));
            var result = evaluate(RICE, "sell", RICE_B, null);
            assertTrue(rows(result, "items").isEmpty());
            assertWarns(result, "ข้อมูลอาจไม่เพียงพอต่อการตรวจสอบ");
        }
    }

    /* ================================ U3 ================================ */
    @Nested @Order(3) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U3 ตรวจสอบข้อกำหนดตามพืชและกิจกรรม")
    class U3 {
        // Input: ข้าว+ขาย ขณะมีข้อกำหนดของข้าว+ขาย, ข้าว+ส่งออก, ข้าวโพด+ขาย | Expected: ได้เฉพาะ PR-001
        @Test @DisplayName("TC-16 จับคู่ข้อกำหนดตามชนิดพืชและกิจกรรม")
        void matchesPlantAndActivity() {
            givenInUse(1, "required", RICE, "sell"); givenInUse(2, "required", RICE, "export"); givenInUse(3, "required", CORN, "sell");
            assertEquals(List.of("PR-001"), codes(evaluate(RICE, "sell", null, null)));
        }
        // Input: ข้อกำหนดเฉพาะพันธุ์ ก, ระบุพันธุ์ ก | Expected: พบข้อกำหนด
        @Test @DisplayName("TC-17 จับคู่ข้อกำหนดตามพันธุ์พืช")
        void matchesVariety() {
            given(1, version(1, "published", "required", days(-1), scope(RICE, List.of("sell"), List.of(RICE_A), null)));
            assertEquals(List.of("PR-001"), codes(evaluate(RICE, "sell", RICE_A, null)));
        }
        // Input: ทุเรียน+ส่งออก+CN มีทั้งกฎหมายไทยและของจีน | Expected: พบทั้ง TH และ DEST แต่ไม่พบของญี่ปุ่น
        @Test @DisplayName("TC-18 ส่งออกตรวจทั้งกฎหมายไทยและประเทศปลายทาง")
        void exportChecksBothSides() {
            givenInUse(1, "required", DURIAN, "export"); givenDestination(2, DURIAN, "CN"); givenDestination(3, DURIAN, "JP");
            var items = rows(evaluate(DURIAN, "export", null, "CN"), "items");
            assertEquals(java.util.Set.of("PR-001", "PR-002"), items.stream().map(i -> i.get("code")).collect(java.util.stream.Collectors.toSet()));
            assertTrue(items.stream().anyMatch(i -> "DEST".equals(i.get("jurisdiction")) && "จีน".equals(i.get("countryName"))));
        }
        // Input: ข้อกำหนดที่ตรวจสถานะพันธุ์ + พันธุ์ข้าว ก | Expected: ขึ้นทะเบียน=true คุ้มครอง=true
        @Test @DisplayName("TC-19 ตรวจสถานะการขึ้นทะเบียนและคุ้มครองพันธุ์")
        void checksVarietyStatus() {
            givenInUse(1, "conditional", RICE, "keep_seed").versions.get(0).checksVarietyStatus = true;
            var status = map(evaluate(RICE, "keep_seed", RICE_A, null), "varietyStatus");
            assertEquals(true, status.get("registered"));
            assertEquals(true, status.get("protected"));
        }
        // Input: ข้อกำหนดที่ยังเป็นร่าง, ยังไม่ถึงวันมีผล, สิ้นสุดแล้ว | Expected: ไม่ใช้ทั้ง 3 รายการ
        @Test @DisplayName("TC-20 ไม่ใช้ข้อกำหนดที่ยังไม่มีผลหรือสิ้นสุดแล้ว")
        void ignoresNotInUse() {
            givenDraft(1);
            given(2, version(1, "published", "required", days(1), scope(RICE, List.of("sell"), null, null)));
            givenInUse(3, "required", RICE, "sell").versions.get(0).endsOn = days(-1);
            assertTrue(rows(evaluate(RICE, "sell", null, null), "items").isEmpty());
        }
        // Input: มันสำปะหลัง+ขาย ไม่มีข้อกำหนดเลย | Expected: overall=none (ไม่ใช่ "ไม่ต้องขออนุญาต")
        @Test @DisplayName("TC-21 ไม่พบข้อกำหนดที่เกี่ยวข้อง")
        void nothingFound() {
            var result = evaluate(CASSAVA, "sell", null, null);
            assertEquals("none", result.get("overall"));
            assertTrue(rows(result, "items").isEmpty());
        }
        // Input: ข้อกำหนดแยกตามพันธุ์ แต่ไม่ระบุพันธุ์ | Expected: เตือนว่าผลอาจไม่ครบ
        @Test @DisplayName("TC-22 ข้อมูลไม่เพียงพอเพราะไม่ระบุพันธุ์")
        void needsMoreInformation() {
            given(1, version(1, "published", "required", days(-1), scope(RICE, List.of("sell"), List.of(RICE_A), null)));
            assertWarns(evaluate(RICE, "sell", null, null), "ไม่ได้ระบุพันธุ์");
        }
        // Input: ทุเรียน+ส่งออก+JP ไม่มีข้อกำหนดของญี่ปุ่น | Expected: เตือนว่าไม่มีข้อมูลประเทศปลายทาง
        @Test @DisplayName("TC-23 ไม่มีข้อมูลข้อกำหนดของประเทศปลายทาง")
        void destinationUnknown() {
            givenInUse(1, "required", DURIAN, "export");
            assertWarns(evaluate(DURIAN, "export", null, "JP"), "ยังไม่มีข้อมูลข้อกำหนดของประเทศปลายทาง");
        }
        // Input: Admin เรียกตรวจสอบ | Expected: 403 (เป็นหน้าที่ของเกษตรกร)
        @Test @DisplayName("TC-24 บทบาทอื่นตรวจสอบแทนเกษตรกรไม่ได้")
        void farmerOnly() { assertRejected(HttpStatus.FORBIDDEN, "ไม่มีสิทธิ์", () -> check.evaluate(new CheckInput(RICE, "sell", null, null), ADMIN)); }
    }

    /* ================================ U4 ================================ */
    @Nested @Order(4) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U4 แสดงผลการตรวจสอบข้อกำหนด")
    class U4 {
        // Input: ข้อกำหนด not_required, conditional, required พร้อมกัน | Expected: overall=required และ required อยู่บนสุด
        @Test @DisplayName("TC-25 สรุปผลการขออนุญาตตามข้อกำหนดที่เข้มที่สุด")
        void strictestWins() {
            givenInUse(1, "not_required", RICE, "sell");
            assertEquals("not_required", evaluate(RICE, "sell", null, null).get("overall"));
            givenInUse(2, "conditional", RICE, "sell");
            assertEquals("conditional", evaluate(RICE, "sell", null, null).get("overall"));
            givenInUse(3, "required", RICE, "sell");
            var result = evaluate(RICE, "sell", null, null);
            assertEquals("required", result.get("overall"));
            assertEquals(List.of("PR-003", "PR-002", "PR-001"), codes(result));
        }
        // Input: ข้อกำหนด 1 รายการ | Expected: มีชื่อ เงื่อนไข และเลขเวอร์ชัน
        @Test @DisplayName("TC-26 แสดงเงื่อนไขและข้อกำหนดที่ต้องปฏิบัติ")
        void showsConditions() {
            givenInUse(1, "required", RICE, "sell");
            var item = rows(evaluate(RICE, "sell", null, null), "items").get(0);
            assertEquals("ข้อกำหนดฉบับที่ 1", item.get("title"));
            assertEquals("เงื่อนไขฉบับที่ 1", item.get("conditions"));
            assertEquals(1, item.get("versionNo"));
        }
        // Input: 2 ข้อกำหนดใช้เอกสารเดียวกัน | Expected: แสดงเอกสาร 1 รายการ บอกที่มา 2 ข้อกำหนด
        @Test @DisplayName("TC-27 แสดงรายการเอกสารโดยไม่ซ้ำกัน")
        void showsDocumentsOnce() {
            givenInUse(1, "required", RICE, "sell"); givenInUse(2, "required", RICE, "sell");
            var docs = rows(evaluate(RICE, "sell", null, null), "documents");
            assertEquals(1, docs.size());
            assertEquals("สำเนาบัตรประชาชน", docs.get(0).get("name"));
            assertEquals(List.of("PR-001", "PR-002"), docs.get(0).get("from"));
        }
        // Input: ข้อกำหนดอ้างอิง REF-1 | Expected: แสดงชื่อ ลิงก์ และข้อที่อ้างอิง
        @Test @DisplayName("TC-28 แสดงแหล่งอ้างอิงกฎหมาย")
        void showsReferences() {
            givenInUse(1, "required", RICE, "sell");
            var ref = rows(rows(evaluate(RICE, "sell", null, null), "items").get(0), "references").get(0);
            assertEquals("ประกาศกรมวิชาการเกษตร", ref.get("title"));
            assertEquals("https://www.doa.go.th/notice", ref.get("url"));
            assertEquals("ข้อ 3", ref.get("section"));
        }
        // Input: ข้อกำหนดไม่มีเอกสาร | Expected: เตือนว่าไม่มีข้อมูลเอกสาร
        @Test @DisplayName("TC-29 ไม่มีรายการเอกสารที่เกี่ยวข้อง")
        void noDocuments() {
            givenInUse(1, "required", RICE, "sell").versions.get(0).documents = List.of();
            assertWarns(evaluate(RICE, "sell", null, null), "ยังไม่มีข้อมูลเอกสาร");
        }
        // Input: ข้อกำหนดไม่มีแหล่งอ้างอิง | Expected: เตือนว่าไม่มีข้อมูลแหล่งอ้างอิง
        @Test @DisplayName("TC-30 ไม่มีแหล่งอ้างอิงกฎหมาย")
        void noReferences() {
            givenInUse(1, "required", RICE, "sell").versions.get(0).referenceCopies = List.of();
            assertWarns(evaluate(RICE, "sell", null, null), "ยังไม่มีข้อมูลแหล่งอ้างอิง");
        }
    }

    /* ================================ U5 ================================ */
    @Nested @Order(5) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U5 บันทึกผลการตรวจสอบ")
    class U5 {
        // Input: ผลตรวจ ทุเรียน+ส่งออก+CN | Expected: บันทึกพืช กิจกรรม ผล และเจ้าของ แล้วคืนรหัสรายการ
        @Test @DisplayName("TC-31 บันทึกชนิดพืช กิจกรรม และผลการตรวจสอบ")
        void savesResult() {
            givenDestination(1, DURIAN, "CN");
            assertEquals("CHK-1", check.save(evaluate(DURIAN, "export", null, "CN"), FARMER).get("id"));
            var saved = checkTable.get(0);
            assertEquals("U-0003", saved.record().userId);
            assertEquals(DURIAN, saved.record().plantId);
            assertEquals("export", saved.record().activityType);
            assertEquals("required", saved.result().overallStatus);
            assertNotNull(saved.record().savedAt);
        }
        // Input: ข้อกำหนดที่มีฉบับ 1 และ 2 เผยแพร่แล้ว | Expected: บันทึกอ้างฉบับที่ 2 ที่ใช้ตรวจ
        @Test @DisplayName("TC-32 บันทึกเวอร์ชันข้อกำหนดที่ใช้ตรวจสอบ")
        void savesVersionUsed() {
            var r = given(1, version(1, "published", "required", days(-20), scope(RICE, List.of("sell"), null, null)),
                    version(2, "published", "conditional", days(-5), scope(RICE, List.of("sell"), null, null)));
            check.save(evaluate(RICE, "sell", null, null), FARMER);
            assertEquals(1, checkTable.get(0).items().size());
            assertEquals(r.versions.get(1).uuid, checkTable.get(0).items().get(0).ruleVersionId);
        }
        // Input: ผลที่ถูกแก้ overall เป็น not_required ก่อนส่ง | Expected: ระบบตรวจใหม่และบันทึก required
        @Test @DisplayName("TC-33 ไม่เชื่อผลที่ถูกแก้ไขจากหน้าเว็บ")
        void checksAgainOnSave() {
            givenInUse(1, "required", RICE, "sell");
            Map<String, Object> tampered = new LinkedHashMap<>(evaluate(RICE, "sell", null, null));
            tampered.put("overall", "not_required");
            check.save(tampered, FARMER);
            assertEquals("required", checkTable.get(0).result().overallStatus);
        }
        // Input: ไม่มีข้อมูลที่ตรวจ / ไม่มีกิจกรรม | Expected: 400 ข้อมูลไม่ครบ และไม่บันทึก
        @Test @DisplayName("TC-34 ข้อมูลผลการตรวจสอบไม่ครบถ้วน")
        void incomplete() {
            assertRejected(HttpStatus.BAD_REQUEST, "ข้อมูลผลการตรวจสอบไม่ครบ", () -> check.save(Map.of(), FARMER));
            assertRejected(HttpStatus.BAD_REQUEST, "ข้อมูลผลการตรวจสอบไม่ครบ", () -> check.save(Map.of("input", Map.of("plantId", RICE)), FARMER));
            verify(checkStore, never()).save(any());
        }
        // Input: ฐานข้อมูลบันทึกไม่ได้ | Expected: เกิดข้อผิดพลาด ไม่คืนรหัสเหมือนสำเร็จ
        @Test @DisplayName("TC-35 บันทึกผลการตรวจสอบไม่สำเร็จ")
        void saveFails() {
            var result = evaluate(RICE, "sell", null, null);
            doThrow(new DataAccessResourceFailureException("database down")).when(checkStore).save(any());
            assertThrows(DataAccessResourceFailureException.class, () -> check.save(result, FARMER));
        }
    }

    /* ================================ U6 ================================ */
    @Nested @Order(6) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U6 เรียกดูประวัติการตรวจสอบ")
    class U6 {
        // Input: บันทึก ข้าว แล้ว ทุเรียน | Expected: ประวัติ 2 รายการ ทุเรียนอยู่บนสุด
        @Test @DisplayName("TC-36 แสดงรายการประวัติของตนเอง")
        void listsOwnHistory() {
            check.save(evaluate(RICE, "sell", null, null), FARMER);
            check.save(evaluate(DURIAN, "sell", null, null), FARMER);
            check.save(evaluate(CORN, "sell", null, null), OTHER_FARMER);
            var history = check.mine(FARMER);
            assertEquals(List.of("ทุเรียน", "ข้าว"), history.stream().map(h -> map(h.result, "input").get("plantName")).toList());
        }
        // Input: เลือกรายการที่บันทึกไว้ | Expected: ได้ผล เงื่อนไข และเอกสารครบ
        @Test @DisplayName("TC-37 ดูรายละเอียดรายการที่เลือก")
        void opensOne() {
            givenInUse(1, "required", RICE, "sell");
            String id = (String) check.save(evaluate(RICE, "sell", null, null), FARMER).get("id");
            SavedCheck one = check.one(id, FARMER);
            assertEquals("required", one.result.get("overall"));
            assertEquals("เงื่อนไขฉบับที่ 1", rows(one.result, "items").get(0).get("conditions"));
        }
        // Input: บันทึกด้วยฉบับ 1 แล้วมีฉบับ 2 เผยแพร่ | Expected: ประวัติยังแสดงฉบับ 1
        @Test @DisplayName("TC-38 ประวัติยังแสดงเวอร์ชันเดิมหลังมีเวอร์ชันใหม่")
        void historyKeepsOldVersion() {
            Requirement r = givenInUse(1, "required", RICE, "sell");
            check.save(evaluate(RICE, "sell", null, null), FARMER);
            r.versions.add(version(2, "published", "not_required", days(-1), scope(RICE, List.of("sell"), null, null)));
            stored(r);
            assertEquals("not_required", evaluate(RICE, "sell", null, null).get("overall"));
            var old = check.mine(FARMER).get(0).result;
            assertEquals("required", old.get("overall"));
            assertEquals(1, rows(old, "items").get(0).get("versionNo"));
        }
        // Input: ยังไม่เคยบันทึก | Expected: รายการว่าง
        @Test @DisplayName("TC-39 ยังไม่มีประวัติการตรวจสอบ")
        void empty() { assertTrue(check.mine(FARMER).isEmpty()); }
        // Input: เปิดรายการของเกษตรกรคนอื่น | Expected: 404 ไม่พบในประวัติของคุณ
        @Test @DisplayName("TC-40 ดูประวัติของผู้อื่นไม่ได้")
        void othersAreHidden() {
            String id = (String) check.save(evaluate(RICE, "sell", null, null), OTHER_FARMER).get("id");
            assertRejected(HttpStatus.NOT_FOUND, "ไม่พบผลการตรวจสอบนี้ในประวัติของคุณ", () -> check.one(id, FARMER));
        }
        // Input: ฐานข้อมูลอ่านไม่ได้ | Expected: เกิดข้อผิดพลาด ไม่แสดงเป็นประวัติว่าง
        @Test @DisplayName("TC-41 เรียกดูประวัติไม่สำเร็จ")
        void readFails() {
            doThrow(new DataAccessResourceFailureException("database down")).when(checkStore).findByUser(any());
            assertThrows(DataAccessResourceFailureException.class, () -> check.mine(FARMER));
        }
    }

    /* ================================ U7 ================================ */
    @Nested @Order(7) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U7 พิมพ์ผลการตรวจสอบ")
    class U7 {
        // Input: รหัสผลที่บันทึกไว้ | Expected: มีข้อมูลที่หน้าพิมพ์ใช้ครบทุกส่วน
        @Test @DisplayName("TC-42 จัดเตรียมข้อมูลครบสำหรับหน้าพิมพ์")
        void printData() {
            givenInUse(1, "required", DURIAN, "export"); givenDestination(2, DURIAN, "CN");
            String id = (String) check.save(evaluate(DURIAN, "export", null, "CN"), FARMER).get("id");
            SavedCheck print = check.one(id, FARMER);
            assertNotNull(print.savedAt);
            assertNotNull(print.result.get("checkedAt"));
            assertEquals("ทุเรียน", map(print.result, "input").get("plantName"));
            assertEquals("จีน", map(print.result, "input").get("countryName"));
            assertEquals("required", print.result.get("overall"));
            assertEquals(2, rows(print.result, "items").size());
            assertEquals(1, rows(print.result, "documents").size());
            assertFalse(rows(rows(print.result, "items").get(0), "references").isEmpty());
        }
        // Input: ผลที่มีคำเตือน | Expected: คำเตือนติดไปในหน้าพิมพ์ด้วย
        @Test @DisplayName("TC-43 หน้าพิมพ์มีคำเตือนตามผลตรวจ")
        void printKeepsWarnings() {
            givenInUse(1, "required", DURIAN, "export");
            String id = (String) check.save(evaluate(DURIAN, "export", null, "JP"), FARMER).get("id");
            assertWarns(check.one(id, FARMER).result, "ยังไม่มีข้อมูลข้อกำหนดของประเทศปลายทาง");
        }
        // Input: รหัสที่ไม่มีอยู่ | Expected: 404 ไม่พบผลการตรวจสอบ
        @Test @DisplayName("TC-44 ไม่พบผลการตรวจสอบที่จะพิมพ์")
        void notFound() { assertRejected(HttpStatus.NOT_FOUND, "ไม่พบผลการตรวจสอบ", () -> check.one("CHK-404", FARMER)); }
    }

    /* ================================ U8 ================================ */
    @Nested @Order(8) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U8 เพิ่มและแก้ไขข้อมูลข้อกำหนด")
    class U8 {
        // Input: มีข้อกำหนด 2 รายการ | Expected: แสดงครบ เรียงตามรหัส พร้อมสถานะ
        @Test @DisplayName("TC-45 แสดงรายการข้อกำหนดที่มีอยู่")
        void lists() {
            givenDraft(2); givenInUse(1, "required", RICE, "sell");
            var list = admin.list(ADMIN);
            assertEquals(List.of("PR-001", "PR-002"), list.stream().map(x -> x.get("code")).toList());
            assertEquals(List.of("active", "unpublished"), list.stream().map(x -> x.get("state")).toList());
        }
        // Input: ชื่อ เงื่อนไข ผลการอนุญาต วันมีผล ครบ | Expected: สร้างเป็นร่างฉบับที่ 1 บันทึกผู้สร้าง
        @Test @DisplayName("TC-46 เพิ่มข้อกำหนดใหม่")
        void creates() {
            assertEquals("R101", admin.create(VALID, ADMIN).get("id"));
            Requirement r = requirementTable.get(0);
            assertEquals("PR-101", r.code);
            assertEquals(1, r.versions.size());
            assertEquals("draft", r.versions.get(0).status);
            assertEquals("การขายเมล็ดพันธุ์ควบคุม", r.versions.get(0).title);
            assertEquals("สมชาย ใจดี", r.versions.get(0).createdBy);
        }
        // Input: แก้ชื่อและผลการอนุญาตของร่าง | Expected: ค่าที่ส่งเปลี่ยน ค่าที่ไม่ส่งคงเดิม
        @Test @DisplayName("TC-47 แก้ไขข้อมูลข้อกำหนดเดิม")
        void edits() {
            var v = givenDraft(1).versions.get(0);
            admin.updateDraft("R1", new DraftFields("ชื่อใหม่", null, "conditional", null, null, null, null), ADMIN);
            assertEquals("ชื่อใหม่", v.title);
            assertEquals("conditional", v.permit);
            assertEquals("เงื่อนไขฉบับที่ 1", v.conditions);
            verify(ruleStore).save(any());
        }
        // Input: ไม่กรอกชื่อ / ไม่กรอกเงื่อนไข / ไม่เลือกผลการอนุญาต | Expected: 400 ข้อมูลไม่ครบถ้วน และไม่บันทึก
        @Test @DisplayName("TC-48 กรอกข้อมูลข้อกำหนดไม่ครบถ้วน")
        void incomplete() {
            assertRejected(HttpStatus.BAD_REQUEST, "ข้อมูลข้อกำหนดไม่ครบถ้วน", () -> admin.create(fields(" ", "x", "required", ""), ADMIN));
            assertRejected(HttpStatus.BAD_REQUEST, "ข้อมูลข้อกำหนดไม่ครบถ้วน", () -> admin.create(fields("x", "", "required", ""), ADMIN));
            assertRejected(HttpStatus.BAD_REQUEST, "ข้อมูลข้อกำหนดไม่ครบถ้วน", () -> admin.create(fields("x", "x", null, ""), ADMIN));
            verify(ruleStore, never()).insert(any());
        }
        // Input: ผลการอนุญาต=maybe | Expected: 400 ข้อมูลไม่ถูกต้อง
        @Test @DisplayName("TC-49 ผลการอนุญาตอยู่นอกรายการที่กำหนด")
        void invalidPermit() { assertRejected(HttpStatus.BAD_REQUEST, "ข้อมูลข้อกำหนดไม่ถูกต้อง", () -> admin.create(fields("x", "x", "maybe", ""), ADMIN)); }
        // Input: แก้ R404 | Expected: 404 ไม่พบข้อมูลข้อกำหนด
        @Test @DisplayName("TC-50 ไม่พบข้อกำหนดที่ต้องการแก้ไข")
        void notFound() { assertRejected(HttpStatus.NOT_FOUND, "ไม่พบข้อมูลข้อกำหนด", () -> admin.updateDraft("R404", VALID, ADMIN)); }
        // Input: ฐานข้อมูลบันทึกไม่ได้ | Expected: เกิดข้อผิดพลาด ไม่คืนรหัสเหมือนสำเร็จ
        @Test @DisplayName("TC-51 บันทึกข้อกำหนดไม่สำเร็จ")
        void saveFails() {
            doThrow(new DataAccessResourceFailureException("database down")).when(ruleStore).insert(any());
            assertThrows(DataAccessResourceFailureException.class, () -> admin.create(VALID, ADMIN));
        }
        // Input: เกษตรกรเพิ่มข้อกำหนด | Expected: 403 และไม่บันทึก
        @Test @DisplayName("TC-52 เกษตรกรจัดการข้อกำหนดไม่ได้")
        void adminOnly() {
            assertRejected(HttpStatus.FORBIDDEN, "ไม่มีสิทธิ์", () -> admin.create(VALID, FARMER));
            verify(ruleStore, never()).insert(any());
        }
    }

    /* ================================ U9 ================================ */
    @Nested @Order(9) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U9 กำหนดความสัมพันธ์ระหว่างข้อกำหนด พืช และกิจกรรม")
    class U9 {
        // Input: ข้าว(ขาย,แลกเปลี่ยน) ทุเรียน(ขาย) | Expected: เก็บความสัมพันธ์ครบ 2 พืช
        @Test @DisplayName("TC-53 กำหนดหลายพืชและหลายกิจกรรม")
        void saves() {
            var v = givenDraft(1).versions.get(0);
            admin.applicability("R1", List.of(scope(RICE, List.of("sell", "exchange"), null, null), scope(DURIAN, List.of("sell"), null, null)), ADMIN);
            assertEquals(List.of(RICE, DURIAN), v.applicability.stream().map(a -> a.plantId).toList());
            assertEquals(List.of("sell", "exchange"), v.applicability.get(0).activities);
        }
        // Input: ข้าวพันธุ์ ก / พันธุ์ทุเรียนใส่ในข้าว | Expected: พันธุ์ถูกเก็บได้ พันธุ์ผิดพืช 400
        @Test @DisplayName("TC-54 กำหนดพันธุ์ต้องเป็นพันธุ์ของพืชนั้น")
        void varietyMustBelongToPlant() {
            var v = givenDraft(1).versions.get(0);
            admin.applicability("R1", List.of(scope(RICE, List.of("sell"), List.of(RICE_A), null)), ADMIN);
            assertEquals(List.of(RICE_A), v.applicability.get(0).varietyIds);
            assertRejected(HttpStatus.BAD_REQUEST, "พันธุ์พืชไม่อยู่ในทะเบียน", () -> admin.applicability("R1", List.of(scope(RICE, List.of("sell"), List.of(DURIAN_A), null)), ADMIN));
        }
        // Input: ข้อกำหนดประเทศปลายทาง ไม่ระบุประเทศ / เลือกกิจกรรมขาย | Expected: 400 ต้องเป็นส่งออกและระบุประเทศ
        @Test @DisplayName("TC-55 ข้อกำหนดประเทศปลายทางต้องเป็นส่งออกและระบุประเทศ")
        void destinationRules() {
            var v = givenDraft(1).versions.get(0); v.jurisdiction = "DEST";
            assertRejected(HttpStatus.BAD_REQUEST, "ต้องเป็นกิจกรรมส่งออกและระบุประเทศ", () -> admin.applicability("R1", List.of(scope(RICE, List.of("export"), null, null)), ADMIN));
            assertRejected(HttpStatus.BAD_REQUEST, "ต้องเป็นกิจกรรมส่งออกและระบุประเทศ", () -> admin.applicability("R1", List.of(scope(RICE, List.of("sell"), null, List.of("CN"))), ADMIN));
            admin.applicability("R1", List.of(scope(RICE, List.of("export"), null, List.of("CN"))), ADMIN);
            assertEquals(List.of("CN"), v.applicability.get(0).countries);
        }
        // Input: R404 | Expected: 404 ไม่พบข้อมูลข้อกำหนด
        @Test @DisplayName("TC-56 ไม่พบข้อกำหนดที่ต้องการกำหนดความสัมพันธ์")
        void notFound() { assertRejected(HttpStatus.NOT_FOUND, "ไม่พบข้อมูลข้อกำหนด", () -> admin.applicability("R404", List.of(scope(RICE, List.of("sell"), null, null)), ADMIN)); }
        // Input: ไม่เลือกอะไรเลย / ไม่เลือกพืช / ไม่เลือกกิจกรรม | Expected: 400 ให้กำหนดให้ครบ
        @Test @DisplayName("TC-57 ไม่ได้เลือกชนิดพืชหรือกิจกรรม")
        void incomplete() {
            givenDraft(1);
            assertRejected(HttpStatus.BAD_REQUEST, "อย่างน้อย 1 รายการ", () -> admin.applicability("R1", List.of(), ADMIN));
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณาเลือกชนิดพืชและกิจกรรมให้ครบถ้วน", () -> admin.applicability("R1", List.of(scope(null, List.of("sell"), null, null)), ADMIN));
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณาเลือกชนิดพืชและกิจกรรมให้ครบถ้วน", () -> admin.applicability("R1", List.of(scope(RICE, List.of(), null, null)), ADMIN));
            verify(ruleStore, never()).save(any());
        }
        // Input: เลือกข้าวซ้ำ 2 แถว | Expected: 400 ชนิดพืชซ้ำกัน
        @Test @DisplayName("TC-58 เลือกชนิดพืชซ้ำกัน")
        void duplicatePlant() {
            givenDraft(1);
            assertRejected(HttpStatus.BAD_REQUEST, "ชนิดพืชซ้ำกัน", () -> admin.applicability("R1", List.of(scope(RICE, List.of("sell"), null, null), scope(RICE, List.of("exchange"), null, null)), ADMIN));
        }
        // Input: ฐานข้อมูลบันทึกไม่ได้ | Expected: เกิดข้อผิดพลาด ไม่แสดงว่าสำเร็จ
        @Test @DisplayName("TC-59 บันทึกความสัมพันธ์ไม่สำเร็จ")
        void saveFails() {
            givenDraft(1);
            doThrow(new DataAccessResourceFailureException("database down")).when(ruleStore).save(any());
            assertThrows(DataAccessResourceFailureException.class, () -> admin.applicability("R1", List.of(scope(RICE, List.of("sell"), null, null)), ADMIN));
        }
    }

    /* ================================ U10 ================================ */
    @Nested @Order(10) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U10 กำหนดเอกสารที่จำเป็นตามข้อกำหนด")
    class U10 {
        // Input: เอกสาร 2 รายการ (จำเป็น/ไม่จำเป็น) | Expected: เก็บครบตามลำดับ พร้อมหน่วยงานและลิงก์แบบฟอร์ม
        @Test @DisplayName("TC-60 กำหนดรายการเอกสาร")
        void saves() {
            var v = givenDraft(1).versions.get(0);
            admin.documents("R1", List.of(new RequiredDocument(" คำขออนุญาต ", "ฉบับจริง", true, "กรมวิชาการเกษตร", "https://www.doa.go.th/form"),
                    new RequiredDocument("แผนที่แปลง", null, false, null)), ADMIN);
            assertEquals(List.of("คำขออนุญาต", "แผนที่แปลง"), v.documents.stream().map(d -> d.name).toList());
            assertEquals("กรมวิชาการเกษตร", v.documents.get(0).issuingAgency);
            assertEquals("https://www.doa.go.th/form", v.documents.get(0).formUrl);
            assertTrue(v.documents.get(0).mandatory);
            assertFalse(v.documents.get(1).mandatory);
        }
        // Input: R404 | Expected: 404 ไม่พบข้อมูลข้อกำหนด
        @Test @DisplayName("TC-61 ไม่พบข้อกำหนดที่ต้องการกำหนดเอกสาร")
        void notFound() { assertRejected(HttpStatus.NOT_FOUND, "ไม่พบข้อมูลข้อกำหนด", () -> admin.documents("R404", List.of(new RequiredDocument("x", "")), ADMIN)); }
        // Input: ชื่อเอกสารว่าง | Expected: 400 ให้ระบุชื่อเอกสารให้ครบ
        @Test @DisplayName("TC-62 ไม่ได้ระบุชื่อเอกสาร")
        void nameMissing() {
            givenDraft(1);
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณาระบุชื่อเอกสารให้ครบ", () -> admin.documents("R1", List.of(new RequiredDocument(" ", "")), ADMIN));
            verify(ruleStore, never()).save(any());
        }
        // Input: รายการเอกสารว่าง | Expected: บันทึกได้ แต่แจ้งเตือนว่ายังไม่มีเอกสารก่อนเผยแพร่
        @Test @DisplayName("TC-63 ไม่มีรายการเอกสาร ระบบเตือนก่อนเผยแพร่")
        void emptyListWarns() {
            givenDraft(1);
            admin.documents("R1", List.of(), ADMIN);
            assertWarns(admin.drafts(ADMIN).get(0), "ยังไม่มีรายการเอกสาร");
        }
        // Input: ชื่อเอกสารซ้ำกัน | Expected: 400 ชื่อเอกสารซ้ำกัน
        @Test @DisplayName("TC-64 ชื่อเอกสารซ้ำกัน")
        void duplicateName() {
            givenDraft(1);
            assertRejected(HttpStatus.BAD_REQUEST, "ชื่อเอกสารซ้ำกัน", () -> admin.documents("R1", List.of(new RequiredDocument("ก", ""), new RequiredDocument(" ก ", "")), ADMIN));
        }
        // Input: ลิงก์แบบฟอร์ม https://example.com | Expected: 400 ต้องเป็นเว็บหน่วยงานรัฐ .go.th
        @Test @DisplayName("TC-65 ลิงก์แบบฟอร์มไม่ใช่เว็บหน่วยงานรัฐ")
        void unofficialForm() {
            givenDraft(1);
            assertRejected(HttpStatus.BAD_REQUEST, ".go.th", () -> admin.documents("R1", List.of(new RequiredDocument("ก", "", true, "", "https://example.com/f")), ADMIN));
        }
        // Input: ฐานข้อมูลบันทึกไม่ได้ | Expected: เกิดข้อผิดพลาด ไม่แสดงว่าสำเร็จ
        @Test @DisplayName("TC-66 บันทึกรายการเอกสารไม่สำเร็จ")
        void saveFails() {
            givenDraft(1);
            doThrow(new DataAccessResourceFailureException("database down")).when(ruleStore).save(any());
            assertThrows(DataAccessResourceFailureException.class, () -> admin.documents("R1", List.of(new RequiredDocument("ก", "")), ADMIN));
        }
    }

    /* ================================ U11 ================================ */
    @Nested @Order(11) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U11 เพิ่มและแก้ไขแหล่งอ้างอิงกฎหมาย")
    class U11 {
        // Input: REF-1 ถูกใช้โดย PR-001 | Expected: แสดงรายการพร้อมข้อกำหนดที่ใช้
        @Test @DisplayName("TC-67 แสดงรายการแหล่งอ้างอิงที่มีอยู่")
        void lists() {
            givenInUse(1, "required", RICE, "sell");
            var list = admin.listReferences(ADMIN);
            assertEquals("REF-1", list.get(0).get("id"));
            assertEquals(List.of("PR-001"), list.get(0).get("usedBy"));
        }
        // Input: อ้างอิงกฎหมาย L1 มาตรา 14 | Expected: เพิ่มเป็น REF-101 เก็บรหัสกฎหมายและมาตรา
        @Test @DisplayName("TC-68 เพิ่มแหล่งอ้างอิงจากคลังกฎหมาย")
        void createsLawReference() {
            assertEquals("REF-101", admin.createReference(new ReferenceInput("law", "พ.ร.บ. พันธุ์พืช", "L1", null, "มาตรา 14"), ADMIN).get("id"));
            assertEquals("L1", reference("REF-101").lawId);
            assertEquals("มาตรา 14", reference("REF-101").section);
        }
        // Input: ลิงก์ภายนอก https://... | Expected: เพิ่มได้ เก็บลิงก์
        @Test @DisplayName("TC-69 เพิ่มแหล่งอ้างอิงจากลิงก์ภายนอก")
        void createsExternalReference() {
            admin.createReference(new ReferenceInput("external", "คู่มือส่งออก", null, "https://www.doa.go.th/export"), ADMIN);
            assertEquals("https://www.doa.go.th/export", reference("REF-101").url);
        }
        // Input: แก้ชื่อ REF-1 | Expected: ชื่อเปลี่ยน รหัสเดิม
        @Test @DisplayName("TC-70 แก้ไขแหล่งอ้างอิงเดิม")
        void edits() {
            admin.updateReference("REF-1", new ReferenceInput("external", "ประกาศฉบับแก้ไข", null, "https://www.doa.go.th/new"), ADMIN);
            assertEquals(1, referenceTable.size());
            assertEquals("ประกาศฉบับแก้ไข", reference("REF-1").title);
        }
        // Input: เลือก REF-1 ให้ข้อกำหนด / เลือกรหัสที่ไม่มี | Expected: เก็บความสัมพันธ์ / 400
        @Test @DisplayName("TC-71 เชื่อมแหล่งอ้างอิงกับข้อกำหนด")
        void attachesToRequirement() {
            var v = givenDraft(1).versions.get(0); v.referenceIds = new ArrayList<>();
            admin.references("R1", List.of("REF-1"), ADMIN);
            assertEquals(List.of("REF-1"), v.referenceIds);
            assertRejected(HttpStatus.BAD_REQUEST, "ไม่พบแหล่งอ้างอิงที่เลือก", () -> admin.references("R1", List.of("REF-404"), ADMIN));
        }
        // Input: ไม่มีชื่อ / ไม่มีลิงก์ / ลิงก์ผิดรูปแบบ | Expected: 400 และไม่บันทึก
        @Test @DisplayName("TC-72 กรอกข้อมูลแหล่งอ้างอิงไม่ครบถ้วน")
        void incomplete() {
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณาระบุชื่อแหล่งอ้างอิง", () -> admin.createReference(new ReferenceInput("law", " ", "L1", null), ADMIN));
            assertRejected(HttpStatus.BAD_REQUEST, "ข้อมูลแหล่งอ้างอิงไม่ครบถ้วน", () -> admin.createReference(new ReferenceInput("external", "x", null, null), ADMIN));
            assertRejected(HttpStatus.BAD_REQUEST, "ข้อมูลแหล่งอ้างอิงไม่ครบถ้วน", () -> admin.createReference(new ReferenceInput("external", "x", null, "doa"), ADMIN));
            verify(ruleStore, never()).insertReference(any());
        }
        // Input: แก้ REF-404 / อ้างกฎหมาย L404 | Expected: 404 ไม่พบแหล่งอ้างอิง / 400 ไม่พบกฎหมาย
        @Test @DisplayName("TC-73 ไม่พบแหล่งอ้างอิงหรือกฎหมายที่อ้างถึง")
        void notFound() {
            assertRejected(HttpStatus.NOT_FOUND, "ไม่พบแหล่งอ้างอิงที่ต้องการแก้ไข", () -> admin.updateReference("REF-404", new ReferenceInput("law", "x", "L1", null), ADMIN));
            assertRejected(HttpStatus.BAD_REQUEST, "ไม่พบกฎหมายนี้ในระบบคลังกฎหมาย", () -> admin.createReference(new ReferenceInput("law", "x", "L404", null), ADMIN));
        }
        // Input: ฐานข้อมูลบันทึกไม่ได้ | Expected: เกิดข้อผิดพลาด ไม่คืนรหัสเหมือนสำเร็จ
        @Test @DisplayName("TC-74 บันทึกแหล่งอ้างอิงไม่สำเร็จ")
        void saveFails() {
            doThrow(new DataAccessResourceFailureException("database down")).when(ruleStore).insertReference(any());
            assertThrows(DataAccessResourceFailureException.class, () -> admin.createReference(new ReferenceInput("law", "x", "L1", null), ADMIN));
        }
    }

    /* ================================ U12 ================================ */
    @Nested @Order(12) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U12 จัดการเวอร์ชันและวันที่มีผลบังคับใช้ของข้อกำหนด")
    class U12 {
        // Input: สร้างร่างใหม่จากฉบับ 1 ที่เผยแพร่แล้ว | Expected: ได้ร่างฉบับ 2 คัดลอกเนื้อหา ฉบับ 1 ไม่เปลี่ยน
        @Test @DisplayName("TC-75 สร้างเวอร์ชันใหม่จากเวอร์ชันล่าสุด")
        void createsDraft() {
            Requirement r = givenInUse(1, "required", RICE, "sell");
            admin.createDraft("R1", ADMIN);
            assertEquals(2, r.versions.size());
            assertEquals(2, r.versions.get(1).no);
            assertEquals("draft", r.versions.get(1).status);
            assertEquals("เงื่อนไขฉบับที่ 1", r.versions.get(1).conditions);
            assertNull(r.versions.get(1).publishedAt);
            assertEquals("published", r.versions.get(0).status);
        }
        // Input: ตั้งวันมีผล 2027-01-01 | Expected: ร่างเก็บวันที่ที่กำหนด
        @Test @DisplayName("TC-76 กำหนดวันที่มีผลบังคับใช้")
        void setsEffectiveDate() {
            var v = givenDraft(1).versions.get(0);
            admin.updateDraft("R1", new DraftFields(null, null, null, null, null, "2027-01-01", null), ADMIN);
            assertEquals("2027-01-01", v.effectiveFrom);
        }
        // Input: วันมีผล 01/01/2027 | Expected: 400 วันที่ไม่ถูกต้อง
        @Test @DisplayName("TC-77 วันที่มีผลบังคับใช้ผิดรูปแบบ")
        void invalidDate() {
            givenDraft(1);
            assertRejected(HttpStatus.BAD_REQUEST, "วันที่มีผลบังคับใช้ไม่ถูกต้อง", () -> admin.updateDraft("R1", new DraftFields(null, null, null, null, null, "01/01/2027", null), ADMIN));
        }
        // Input: ฉบับ 2 มีผลพรุ่งนี้ / มีผลวันนี้ | Expected: ใช้ฉบับ 1 จนถึงวันมีผล แล้วใช้ฉบับ 2
        @Test @DisplayName("TC-78 เวอร์ชันใหม่เริ่มใช้เมื่อถึงวันที่มีผล")
        void newVersionStartsOnItsDate() {
            Requirement r = givenInUse(1, "required", RICE, "sell");
            var v2 = version(2, "published", "not_required", days(1), scope(RICE, List.of("sell"), null, null));
            r.versions.add(v2); stored(r);
            assertEquals("required", evaluate(RICE, "sell", null, null).get("overall"));
            assertEquals("scheduled", RequirementRules.versionState(r, v2));
            v2.effectiveFrom = days(0);
            assertEquals("not_required", evaluate(RICE, "sell", null, null).get("overall"));
            assertEquals("superseded", RequirementRules.versionState(r, r.versions.get(0)));
        }
        // Input: มีร่างอยู่แล้ว | Expected: 409 มีร่างอยู่แล้ว
        @Test @DisplayName("TC-79 มีร่างได้ครั้งละหนึ่งฉบับ")
        void onlyOneDraft() {
            givenInUse(1, "required", RICE, "sell");
            admin.createDraft("R1", ADMIN);
            assertRejected(HttpStatus.CONFLICT, "อยู่แล้ว", () -> admin.createDraft("R1", ADMIN));
        }
        // Input: แก้ฉบับที่เผยแพร่แล้วโดยไม่สร้างร่าง | Expected: 409 แก้ไขไม่ได้
        @Test @DisplayName("TC-80 แก้ไขเวอร์ชันที่เผยแพร่แล้วไม่ได้")
        void publishedIsReadOnly() {
            var v = givenInUse(1, "required", RICE, "sell").versions.get(0);
            assertRejected(HttpStatus.CONFLICT, "เวอร์ชันที่เผยแพร่แล้วแก้ไขไม่ได้", () -> admin.updateDraft("R1", VALID, ADMIN));
            assertEquals("ข้อกำหนดฉบับที่ 1", v.title);
        }
        // Input: สิ้นสุดเมื่อวาน พร้อมเหตุผล / ไม่มีเหตุผล | Expected: เลิกใช้ตรวจสอบ / 400
        @Test @DisplayName("TC-81 กำหนดวันสิ้นสุดการใช้ข้อกำหนด")
        void endsRequirement() {
            givenInUse(1, "required", RICE, "sell");
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณาระบุเหตุผล", () -> admin.setEnd("R1", new EndInput(days(-1), " "), ADMIN));
            assertEquals("ended", admin.setEnd("R1", new EndInput(days(-1), "กฎหมายถูกยกเลิก"), ADMIN).get("state"));
            assertEquals("none", evaluate(RICE, "sell", null, null).get("overall"));
        }
        // Input: ยกเลิกร่างฉบับ 2 / ยกเลิกร่างเดียวที่มี | Expected: เหลือฉบับ 1 / 409
        @Test @DisplayName("TC-82 ยกเลิกร่างเวอร์ชันใหม่")
        void discardsDraft() {
            Requirement r = givenInUse(1, "required", RICE, "sell"); givenDraft(2);
            admin.createDraft("R1", ADMIN);
            admin.discardDraft("R1", ADMIN);
            assertEquals(List.of(1), r.versions.stream().map(v -> v.no).toList());
            assertRejected(HttpStatus.CONFLICT, "ต้องมีร่างอย่างน้อย 1 ฉบับ", () -> admin.discardDraft("R2", ADMIN));
        }
    }

    /* ================================ U13 ================================ */
    @Nested @Order(13) @TestMethodOrder(MethodOrderer.DisplayName.class) @DisplayName("U13 เผยแพร่ข้อกำหนดเวอร์ชันใหม่")
    class U13 {
        // Input: ร่างที่ข้อมูลครบ → ตรวจทาน → เผยแพร่ | Expected: สถานะ published บันทึกผู้เผยแพร่และเวลา
        @Test @DisplayName("TC-83 ตรวจทานแล้วเผยแพร่")
        void publishes() {
            var v = givenDraft(1).versions.get(0);
            admin.review("R1", ADMIN);
            assertEquals("reviewed", v.status);
            admin.publish("R1", ADMIN);
            assertEquals("published", v.status);
            assertEquals("สมชาย ใจดี", v.publishedBy);
            assertNotNull(v.publishedAt);
        }
        // Input: ตรวจสอบ ข้าว+ขาย ก่อนและหลังเผยแพร่ | Expected: none → required
        @Test @DisplayName("TC-84 ข้อกำหนดที่เผยแพร่ถูกนำไปใช้ตรวจสอบ")
        void usedAfterPublish() {
            givenDraft(1);
            assertEquals("none", evaluate(RICE, "sell", null, null).get("overall"));
            admin.review("R1", ADMIN); admin.publish("R1", ADMIN);
            assertEquals("required", evaluate(RICE, "sell", null, null).get("overall"));
        }
        // Input: เผยแพร่ร่างที่ยังไม่ตรวจทาน | Expected: 409 ให้ยืนยันการตรวจทานก่อน
        @Test @DisplayName("TC-85 เผยแพร่โดยยังไม่ตรวจทานไม่ได้")
        void reviewFirst() {
            var v = givenDraft(1).versions.get(0);
            assertRejected(HttpStatus.CONFLICT, "กรุณายืนยันการตรวจทาน", () -> admin.publish("R1", ADMIN));
            assertEquals("draft", v.status);
        }
        // Input: ตรวจทานแล้วแก้เอกสาร จากนั้นเผยแพร่ | Expected: กลับเป็นร่าง ต้องตรวจทานใหม่ (409)
        @Test @DisplayName("TC-86 แก้ไขหลังตรวจทานต้องตรวจทานใหม่")
        void editAfterReview() {
            var v = givenDraft(1).versions.get(0);
            admin.review("R1", ADMIN);
            admin.documents("R1", List.of(new RequiredDocument("เอกสารใหม่", "")), ADMIN);
            assertEquals("draft", v.status);
            assertRejected(HttpStatus.CONFLICT, "กรุณายืนยันการตรวจทาน", () -> admin.publish("R1", ADMIN));
        }
        // Input: ร่างไม่มีพืช/กิจกรรม และไม่มีวันมีผล | Expected: 400 บอกสิ่งที่ขาด
        @Test @DisplayName("TC-87 ข้อมูลไม่ครบเผยแพร่ไม่ได้")
        void incomplete() {
            var v = givenDraft(1).versions.get(0); v.applicability = new ArrayList<>(); v.effectiveFrom = "";
            assertRejected(HttpStatus.BAD_REQUEST, "ยังไม่ได้กำหนดชนิดพืชและกิจกรรม", () -> admin.review("R1", ADMIN));
            assertRejected(HttpStatus.BAD_REQUEST, "ยังไม่ได้กำหนดวันที่มีผลบังคับใช้", () -> admin.review("R1", ADMIN));
        }
        // Input: เกษตรกรสั่งเผยแพร่ | Expected: 403 สถานะไม่เปลี่ยน
        @Test @DisplayName("TC-88 เกษตรกรเผยแพร่ข้อกำหนดไม่ได้")
        void adminOnly() {
            var v = givenDraft(1).versions.get(0); v.status = "reviewed";
            assertRejected(HttpStatus.FORBIDDEN, "ไม่มีสิทธิ์", () -> admin.publish("R1", FARMER));
            assertEquals("reviewed", v.status);
        }
    }
}
