package th.ac.ipm.auth.plantcheck.service;

import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import th.ac.ipm.auth.plantcheck.model.Applicability;
import th.ac.ipm.auth.plantcheck.model.LegalReference;
import th.ac.ipm.auth.plantcheck.model.RequiredDocument;
import th.ac.ipm.auth.plantcheck.model.Requirement;
import th.ac.ipm.auth.plantcheck.model.RequirementVersion;

/** Puts DEMO data (ข้อมูลสาธิต — not real legal requirements; every title has "(ตัวอย่าง)") into an EMPTY database,
 *  the same data as the frontend demo (mocks/seed.js). Turn off with PLANT_CHECK_SEED_DEMO=false. */
@Component
@org.springframework.core.annotation.Order(30) // after the shared tables (MasterDataSeeder) and, for plant-check, the laws it refers to
@ConditionalOnProperty(name = "app.plant-check.seed-demo", havingValue = "true", matchIfMissing = true)
public class DemoDataSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);
    private static final String RICE = "PLT-000123", CORN = "PLT-000311", DURIAN = "PLT-000502", SOY = "PLT-000615";
    private static final String DEMO_ADMIN = "ผู้ดูแลระบบ (ข้อมูลสาธิต)";

    private final RuleStore rules;
    private final CheckService checkService;
    private final th.ac.ipm.auth.platform.DemoDataMark mark;

    public DemoDataSeeder(RuleStore rules, CheckService checkService, th.ac.ipm.auth.platform.DemoDataMark mark) {
        this.rules = rules; this.checkService = checkService; this.mark = mark;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!rules.findAll().isEmpty() || !rules.findAllReferences().isEmpty()) return;
        if (mark.removed()) { log.info("plant-check demo data not added: it was removed from this database (app_settings/demo-data)"); return; }
        List.of(
                ref("REF-1", "law", "L1", null, "พระราชบัญญัติคุ้มครองพันธุ์พืช (ตัวอย่าง)"),
                ref("REF-2", "law", "L7", null, "พระราชบัญญัติพันธุ์พืช (ตัวอย่าง)"),
                ref("REF-3", "law", "L5", null, "มาตรฐาน GAP สำหรับทุเรียน (ตัวอย่าง)"),
                ref("REF-4", "external", null, "https://example.org/demo-source/destination-rules", "ข้อกำหนดการนำเข้าของประเทศปลายทาง (ลิงก์ตัวอย่าง)"),
                ref("REF-5", "external", null, "https://example.org/demo-source/phyto", "คู่มือการขอใบรับรองสุขอนามัยพืช (ลิงก์ตัวอย่าง)")).forEach(rules::insertReference);

        List.of(
                req("R1", "PR-001", v(1, "published", "2025-01-01", "การเก็บเมล็ดพันธุ์ข้าวไว้ปลูกเอง (ตัวอย่าง)", "TH", "not_required", false,
                        "เก็บเมล็ดพันธุ์ไว้ปลูกในพื้นที่ของตนเองได้ และไม่นำไปจำหน่ายต่อ (ข้อความสาธิต)",
                        app(List.of(RICE), List.of("keep_seed"), null, null), List.of(), List.of("REF-1"), null)),
                req("R2", "PR-002",
                        v(1, "published", "2025-01-01", "การจำหน่ายเมล็ดพันธุ์ข้าว (ตัวอย่าง)", "TH", "conditional", true,
                                "ต้องมีฉลากระบุชื่อพันธุ์ (ข้อความสาธิต ฉบับเดิม)",
                                app(List.of(RICE), List.of("sell"), null, null), List.of(doc("ฉลากเมล็ดพันธุ์", "")), List.of("REF-2"), null),
                        v(2, "published", "2026-06-01", "การจำหน่ายเมล็ดพันธุ์ข้าว (ตัวอย่าง)", "TH", "conditional", true,
                                "ต้องมีฉลากระบุชื่อพันธุ์และแหล่งที่มาของเมล็ดพันธุ์ และพันธุ์ที่ได้รับความคุ้มครองต้องได้รับอนุญาตจากผู้ทรงสิทธิ (ข้อความสาธิต)",
                                app(List.of(RICE), List.of("sell"), null, null), List.of(doc("ฉลากเมล็ดพันธุ์ที่ระบุชื่อพันธุ์และแหล่งที่มา", "")),
                                List.of("REF-2", "REF-1"), "เพิ่มเงื่อนไขแหล่งที่มาของเมล็ดพันธุ์ (ข้อความสาธิต)"),
                        v(3, "draft", "2027-01-01", "การจำหน่ายเมล็ดพันธุ์ข้าว (ตัวอย่าง ร่าง)", "TH", "required", true,
                                "ร่างที่ยังไม่เผยแพร่ — ไม่ถูกใช้ตรวจสอบ (ข้อความสาธิต)",
                                app(List.of(RICE), List.of("sell"), null, null), List.of(), List.of("REF-2"), "ร่าง: เปลี่ยนเป็นต้องขออนุญาต (ข้อความสาธิต)")),
                req("R3", "PR-003", v(1, "published", "2025-03-01", "การจำหน่ายหรือแลกเปลี่ยนข้าวพันธุ์ที่ได้รับความคุ้มครอง (ตัวอย่าง)", "TH", "required", true,
                        "ต้องได้รับอนุญาตจากผู้ทรงสิทธิในพันธุ์พืชก่อนจำหน่ายหรือแลกเปลี่ยน (ข้อความสาธิต)",
                        app(List.of(RICE), List.of("sell", "exchange"), List.of("VAR-123-01"), null),
                        List.of(doc("หนังสืออนุญาตจากผู้ทรงสิทธิในพันธุ์พืช", "ฉบับจริงหรือสำเนาที่รับรองแล้ว")), List.of("REF-1"), null)),
                req("R4", "PR-004", v(1, "published", "2025-01-01", "การแลกเปลี่ยนเมล็ดพันธุ์ระหว่างเกษตรกร (ตัวอย่าง)", "TH", "conditional", false,
                        "แลกเปลี่ยนได้ในปริมาณที่ใช้เพาะปลูกเอง ไม่ใช่เพื่อการค้า (ข้อความสาธิต)",
                        app(List.of(RICE, CORN, SOY), List.of("exchange"), null, null), List.of(), List.of("REF-1"), null)),
                req("R5", "PR-005", v(1, "published", "2025-01-01", "การส่งออกเมล็ดพันธุ์ตามกฎหมายไทย (ตัวอย่าง)", "TH", "required", false,
                        "ต้องมีใบรับรองสุขอนามัยพืชก่อนส่งออก (ข้อความสาธิต)",
                        app(List.of(RICE, CORN, SOY), List.of("export"), null, null),
                        List.of(doc("ใบรับรองสุขอนามัยพืช", ""), doc("บัญชีรายการสินค้า", "")), List.of("REF-2", "REF-5"), null)),
                req("R6", "PR-006", v(1, "published", "2025-06-01", "ข้อกำหนดนำเข้าเมล็ดพันธุ์ข้าวของประเทศญี่ปุ่น (ตัวอย่าง)", "DEST", "required", false,
                        "ประเทศปลายทางกำหนดให้ผู้นำเข้าขอใบอนุญาตนำเข้าก่อนส่งสินค้า (ข้อความสาธิต)",
                        app(List.of(RICE), List.of("export"), null, List.of("JP")),
                        List.of(doc("สำเนาใบอนุญาตนำเข้าของประเทศปลายทาง", "ผู้นำเข้าเป็นผู้ขอ")), List.of("REF-4"), null)),
                req("R7", "PR-007", v(1, "published", "2025-01-01", "การส่งออกผลทุเรียนตามกฎหมายไทย (ตัวอย่าง)", "TH", "conditional", false,
                        "ผลผลิตต้องมาจากแปลงที่ได้รับการรับรอง GAP (ข้อความสาธิต)",
                        app(List.of(DURIAN), List.of("export"), null, null), List.of(doc("ใบรับรอง GAP ของแปลงปลูก", "")), List.of("REF-3"), null)),
                req("R8", "PR-008", v(1, "published", "2025-01-01", "ข้อกำหนดนำเข้าทุเรียนของประเทศจีน (ตัวอย่าง)", "DEST", "required", false,
                        "ต้องผ่านการตรวจศัตรูพืชตามข้อกำหนดของประเทศปลายทาง (ข้อความสาธิต)",
                        app(List.of(DURIAN), List.of("export"), null, List.of("CN")),
                        List.of(doc("ใบรับรองสุขอนามัยพืชตามแบบของประเทศปลายทาง", "")), List.of("REF-4"), null)),
                req("R9", "PR-009", v(1, "published", "2027-01-01", "การจำหน่ายเมล็ดพันธุ์ข้าวโพด (ตัวอย่าง ยังไม่ถึงวันมีผล)", "TH", "required", false,
                        "เผยแพร่แล้วแต่ยังไม่ถึงวันที่มีผลบังคับใช้ — ยังไม่ถูกใช้ตรวจสอบ (ข้อความสาธิต)",
                        app(List.of(CORN), List.of("sell"), null, null), List.of(), List.of("REF-2"), null)),
                req("R10", "PR-010", v(1, "draft", "2026-12-01", "การจำหน่ายเมล็ดพันธุ์ถั่วเหลือง (ตัวอย่าง ร่าง)", "TH", "conditional", false,
                        "ร่างที่ยังไม่เผยแพร่ — ไม่ถูกใช้ตรวจสอบ (ข้อความสาธิต)",
                        app(List.of(SOY), List.of("sell"), null, null), List.of(), List.of(), null))).forEach(r -> rules.write(r, true));

        // demo history: two checks of the demo farmer, one of another farmer (never shown to the demo farmer)
        saved("ประยูร ทำนาดี", "2026-11-12T10:20:00+07:00", new CheckService.CheckInput(RICE, "sell", "VAR-123-01", null));
        saved("ประยูร ทำนาดี", "2026-11-15T14:05:00+07:00", new CheckService.CheckInput(DURIAN, "export", null, "CN"));
        saved("สมศรี ตัวอย่าง (ผู้ใช้อื่น)", "2026-11-16T09:00:00+07:00", new CheckService.CheckInput(RICE, "keep_seed", null, null));
        log.info("plant-check: demo data (ข้อมูลสาธิต) added to an empty database");
    }

    private void saved(String owner, String at, CheckService.CheckInput input) {
        checkService.save(owner, input, at);
    }

    private static LegalReference ref(String id, String kind, String lawId, String url, String title) {
        LegalReference r = new LegalReference();
        r.id = id; r.kind = kind; r.lawId = lawId; r.url = url; r.title = title;
        return r;
    }
    private static Requirement req(String id, String code, RequirementVersion... versions) {
        Requirement r = new Requirement();
        r.id = id; r.code = code; r.versions = new ArrayList<>(List.of(versions));
        return r;
    }
    private static RequiredDocument doc(String name, String note) { return new RequiredDocument(name, note); }
    private static List<Applicability> app(List<String> plantIds, List<String> activities, List<String> varietyIds, List<String> countries) {
        return plantIds.stream().map(p -> {
            Applicability a = new Applicability();
            a.plantId = p; a.activities = activities; a.varietyIds = varietyIds; a.countries = countries;
            return a;
        }).toList();
    }
    private static RequirementVersion v(int no, String status, String effectiveFrom, String title, String jurisdiction, String permit,
                                        boolean checksVarietyStatus, String conditions, List<Applicability> applicability,
                                        List<RequiredDocument> documents, List<String> referenceIds, String note) {
        RequirementVersion v = new RequirementVersion();
        v.no = no; v.status = status; v.effectiveFrom = effectiveFrom; v.title = title; v.jurisdiction = jurisdiction; v.permit = permit;
        v.checksVarietyStatus = checksVarietyStatus; v.conditions = conditions;
        v.applicability = new ArrayList<>(applicability); v.documents = new ArrayList<>(documents); v.referenceIds = new ArrayList<>(referenceIds);
        v.note = note != null ? note : (no == 1 ? "ฉบับแรก" : "");
        v.createdAt = effectiveFrom + "T08:00:00+07:00"; v.createdBy = DEMO_ADMIN;
        v.publishedAt = "published".equals(status) ? effectiveFrom + "T09:00:00+07:00" : null;
        v.publishedBy = "published".equals(status) ? DEMO_ADMIN : null;
        return v;
    }
}
