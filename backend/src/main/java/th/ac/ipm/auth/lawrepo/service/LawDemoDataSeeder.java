package th.ac.ipm.auth.lawrepo.service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import th.ac.ipm.auth.lawrepo.model.EditRecord;
import th.ac.ipm.auth.lawrepo.model.Law;
import th.ac.ipm.auth.lawrepo.model.LawSummary;
import th.ac.ipm.auth.lawrepo.model.LawVersion;
import th.ac.ipm.auth.lawrepo.model.PlantLink;
import th.ac.ipm.auth.lawrepo.model.SearchLog;
import th.ac.ipm.auth.lawrepo.model.Topic;
import th.ac.ipm.auth.lawrepo.model.Verification;
import th.ac.ipm.auth.lawrepo.store.EditTable;
import th.ac.ipm.auth.lawrepo.store.LawTable;
import th.ac.ipm.auth.lawrepo.store.SearchLogTable;
import th.ac.ipm.auth.lawrepo.store.SummaryTable;
import th.ac.ipm.auth.lawrepo.store.TopicTable;
import th.ac.ipm.auth.lawrepo.store.VerificationTable;

/** Puts DEMO data (ข้อมูลสาธิต — NOT official legal text; every name has "(ตัวอย่าง)") into an EMPTY database,
 *  the same data as the frontend demo (law-repository/mocks/seed.js). Turn off with LAW_REPOSITORY_SEED_DEMO=false. */
@Component
@org.springframework.core.annotation.Order(20) // after the shared tables (MasterDataSeeder) and, for plant-check, the laws it refers to
@ConditionalOnProperty(name = "app.law-repository.seed-demo", havingValue = "true", matchIfMissing = true)
public class LawDemoDataSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(LawDemoDataSeeder.class);
    private static final List<String> RELS = LawRules.PLANT_RELATIONS;
    private static final List<String> T = List.of("กฎหมายนี้เกี่ยวกับอะไร", "ใครต้องปฏิบัติตาม", "เกษตรกรทำอะไรได้บ้าง / ต้องระวังอะไร", "เปลี่ยนจากฉบับก่อนอย่างไร");
    private static final String W = "วิภา ตรวจดี", A = "สมชาย ใจดี";

    private final LawTable laws;
    private final TopicTable topics;
    private final SummaryTable summaries;
    private final VerificationTable verifications;
    private final EditTable edits;
    private final SearchLogTable searchLogs;
    private final th.ac.ipm.auth.platform.DemoDataMark mark;

    public LawDemoDataSeeder(LawTable laws, TopicTable topics, SummaryTable summaries, VerificationTable verifications,
                             EditTable edits, SearchLogTable searchLogs, th.ac.ipm.auth.platform.DemoDataMark mark) {
        this.laws = laws; this.topics = topics; this.summaries = summaries; this.verifications = verifications;
        this.edits = edits; this.searchLogs = searchLogs; this.mark = mark;
    }

    private static String legal(String title, int no, String... points) {
        StringBuilder s = new StringBuilder(title + "\nฉบับที่ " + no + "\n\nมาตรา 1  กฎหมายนี้เรียกว่า “" + title + "”\n\nมาตรา 2  ให้ใช้บังคับตั้งแต่วันที่กำหนดไว้ในประกาศ\n\n");
        s.append(String.join("\n\n", IntStream.range(0, points.length).mapToObj(i -> "มาตรา " + (i + 3) + "  " + points[i]).toList()));
        return s.append("\n\n[ข้อความสาธิตสำหรับต้นแบบเท่านั้น ไม่ใช่ตัวบทกฎหมายทางการ]").toString();
    }
    private static LawVersion version(int no, String publishedOn, String effectiveOn, Integer previousNo, String changeNote, String content, String updatedAt) {
        LawVersion v = new LawVersion();
        v.no = no; v.publishedOn = publishedOn; v.effectiveOn = effectiveOn; v.previousNo = previousNo; v.changeNote = changeNote; v.content = content;
        v.updatedAt = updatedAt != null ? updatedAt : publishedOn + "T09:00:00+07:00";
        return v;
    }
    private static Law law(String id, String name, String type, String status, String source, List<String> topicIds, List<PlantLink> plants,
                           String updatedAt, String description, LawVersion... versions) {
        Law l = new Law();
        l.id = id; l.name = name; l.type = type; l.status = status; l.source = source; l.sourceUrl = "https://example.org/demo-source/" + id.toLowerCase();
        l.description = description; l.topicIds = new ArrayList<>(topicIds); l.updatedAt = updatedAt; l.versions = new ArrayList<>(List.of(versions));
        l.plants = new ArrayList<>(plants);
        l.createdBy = A; l.createdAt = versions[0].updatedAt;
        return l;
    }
    private static PlantLink p(String plantId, int rel) { return new PlantLink(plantId, RELS.get(rel)); }

    @Override
    public void run(ApplicationArguments args) {
        if (laws.count() > 0 || topics.count() > 0) return;
        if (mark.removed()) { log.info("law-repository demo data not added: it was removed from this database (app_settings/demo-data)"); return; }
        String n1 = "พระราชบัญญัติคุ้มครองพันธุ์พืช (ตัวอย่าง)", n2 = "กฎกระทรวงว่าด้วยการขอจดทะเบียนพันธุ์พืชใหม่ (ตัวอย่าง)",
               n3 = "ประกาศ เรื่อง หลักเกณฑ์การตรวจสอบลักษณะประจำพันธุ์ข้าว (ตัวอย่าง)", n4 = "มาตรฐาน GAP สำหรับข้าว (ตัวอย่าง)",
               n5 = "มาตรฐาน GAP สำหรับทุเรียน (ตัวอย่าง)", n6 = "ประกาศ เรื่อง การนำเข้าเมล็ดพันธุ์ข้าวโพด (ตัวอย่าง)", n7 = "พระราชบัญญัติพันธุ์พืช (ตัวอย่าง)";
        String gazette = "ราชกิจจานุเบกษา (ตัวอย่างอ้างอิง)", acfs = "สำนักงานมาตรฐานสินค้าเกษตร (ตัวอย่างอ้างอิง)";

        topics.saveAll(List.of(new Topic("T1", "การขึ้นทะเบียนพันธุ์"), new Topic("T2", "สิทธิผู้ปรับปรุงพันธุ์"), new Topic("T3", "การคุ้มครองพันธุ์พืชใหม่"),
                new Topic("T4", "การตรวจสอบลักษณะพันธุ์"), new Topic("T5", "การผลิตที่ดี (GAP)"), new Topic("T6", "การนำเข้าเมล็ดพันธุ์")));

        laws.saveAll(List.of(
            law("L1", n1, "พระราชบัญญัติ", "ใช้บังคับ", gazette, List.of("T1", "T2", "T3"), List.of(p("PLT-000123", 0), p("PLT-000311", 1)), "2026-10-28T14:05:00+07:00",
                "กฎหมายหลักว่าด้วยการคุ้มครองพันธุ์พืชใหม่และสิทธิของผู้ปรับปรุงพันธุ์",
                version(1, "2020-07-20", "2020-08-01", null, "ฉบับแรกที่บันทึกในระบบ", legal(n1, 1, "ผู้ปรับปรุงพันธุ์พืชใหม่มีสิทธิยื่นคำขอจดทะเบียนพันธุ์ต่อพนักงานเจ้าหน้าที่", "เกษตรกรอาจเก็บส่วนขยายพันธุ์ไว้เพาะปลูกในพื้นที่ของตนได้ตามเงื่อนไขที่กำหนด"), null),
                version(2, "2022-12-20", "2023-01-01", 1, "ปรับหลักเกณฑ์การยื่นคำขอจดทะเบียน", legal(n1, 2, "ผู้ปรับปรุงพันธุ์พืชใหม่มีสิทธิยื่นคำขอจดทะเบียนพันธุ์ต่อพนักงานเจ้าหน้าที่ พร้อมเอกสารแสดงลักษณะประจำพันธุ์", "เกษตรกรอาจเก็บส่วนขยายพันธุ์ไว้เพาะปลูกในพื้นที่ของตนได้ตามเงื่อนไขที่กำหนด", "ให้พนักงานเจ้าหน้าที่พิจารณาคำขอภายในระยะเวลาที่อธิบดีประกาศกำหนด"), null),
                version(3, "2024-06-15", "2024-07-01", 2, "เพิ่มการยื่นคำขอผ่านระบบออนไลน์ และปรับระยะเวลาพิจารณา", legal(n1, 3, "ผู้ปรับปรุงพันธุ์พืชใหม่มีสิทธิยื่นคำขอจดทะเบียนพันธุ์ต่อพนักงานเจ้าหน้าที่ หรือยื่นผ่านระบบอิเล็กทรอนิกส์", "เกษตรกรอาจเก็บส่วนขยายพันธุ์ไว้เพาะปลูกในพื้นที่ของตนได้ตามเงื่อนไขที่กำหนด แต่ห้ามจำหน่ายต่อโดยไม่ได้รับอนุญาต", "ให้พนักงานเจ้าหน้าที่พิจารณาคำขอภายใน 90 วันนับแต่วันที่ได้รับคำขอครบถ้วน"), "2026-10-28T14:05:00+07:00")),
            law("L2", n2, "กฎกระทรวง", "ใช้บังคับ", gazette, List.of("T1"), List.of(p("PLT-000123", 1)), "2026-10-05T10:20:00+07:00",
                "กำหนดเอกสารและขั้นตอนการขอจดทะเบียนพันธุ์พืชใหม่",
                version(1, "2023-03-10", "2023-04-01", null, "ฉบับแรก", legal(n2, 1, "คำขอจดทะเบียนให้ใช้แบบที่อธิบดีกำหนด", "ผู้ยื่นคำขอต้องแนบตัวอย่างเมล็ดพันธุ์ตามจำนวนที่กำหนด"), null),
                version(2, "2026-09-20", "2026-10-01", 1, "ปรับจำนวนตัวอย่างเมล็ดพันธุ์และเพิ่มช่องทางออนไลน์", legal(n2, 2, "คำขอจดทะเบียนให้ใช้แบบที่อธิบดีกำหนด ยื่นได้ทั้งที่สำนักงานและทางอิเล็กทรอนิกส์", "ผู้ยื่นคำขอต้องแนบตัวอย่างเมล็ดพันธุ์ไม่น้อยกว่า 500 กรัม"), "2026-10-05T10:20:00+07:00")),
            law("L3", n3, "ประกาศ", "ใช้บังคับ", "เว็บไซต์หน่วยงาน (ตัวอย่างอ้างอิง)", List.of("T4", "T1"), List.of(p("PLT-000123", 0)), "2026-10-22T09:00:00+07:00",
                "หลักเกณฑ์การตรวจลักษณะประจำพันธุ์ข้าวก่อนขึ้นทะเบียน",
                version(1, "2026-09-01", "2026-09-15", null, "ฉบับแรก", legal(n3, 1, "การตรวจลักษณะประจำพันธุ์ให้ทำอย่างน้อยสองฤดูปลูก", "ผลการตรวจให้บันทึกตามแบบฟอร์มท้ายประกาศนี้"), "2026-10-22T09:00:00+07:00")),
            law("L4", n4, "มาตรฐาน GAP", "ใช้บังคับ", acfs, List.of("T5"), List.of(p("PLT-000123", 2)), "2026-10-20T11:00:00+07:00",
                "แนวปฏิบัติการผลิตข้าวที่ดีและปลอดภัย",
                version(1, "2026-10-01", "2026-11-01", null, "ฉบับแรก", legal(n4, 1, "แหล่งน้ำที่ใช้ในการเพาะปลูกต้องไม่ปนเปื้อนสารอันตราย", "ให้บันทึกการใช้ปัจจัยการผลิตทุกครั้ง"), "2026-10-20T11:00:00+07:00")),
            law("L5", n5, "มาตรฐาน GAP", "ใช้บังคับ", acfs, List.of("T5"), List.of(p("PLT-000502", 2)), "2026-10-20T16:10:00+07:00",
                "แนวปฏิบัติการผลิตทุเรียนเพื่อคุณภาพและความปลอดภัย",
                version(1, "2024-12-01", "2025-01-01", null, "ฉบับแรก", legal(n5, 1, "ต้องตรวจความสุกแก่ของผลก่อนเก็บเกี่ยว", "ให้มีพื้นที่คัดแยกผลผลิตที่สะอาด"), null),
                version(2, "2026-10-15", "2026-12-01", 1, "เพิ่มข้อกำหนดการตรวจวัดน้ำหนักแห้งของเนื้อ", legal(n5, 2, "ต้องตรวจความสุกแก่ของผลก่อนเก็บเกี่ยว โดยวัดน้ำหนักแห้งของเนื้อตามเกณฑ์ที่กำหนด", "ให้มีพื้นที่คัดแยกผลผลิตที่สะอาดและมีหลังคา"), "2026-10-20T16:10:00+07:00")),
            law("L6", n6, "ประกาศ", "ยกเลิกแล้ว", gazette, List.of("T6"), List.of(p("PLT-000311", 3)), "2025-03-01T08:00:00+07:00",
                "ประกาศเดิมที่ถูกยกเลิกแล้ว เก็บไว้เพื่ออ้างอิง",
                version(1, "2021-05-01", "2021-06-01", null, "ฉบับแรก", legal(n6, 1, "ผู้นำเข้าต้องแสดงใบรับรองสุขอนามัยพืช"), null)),
            law("L7", n7, "พระราชบัญญัติ", "ยังไม่มีผลใช้บังคับ", gazette, List.of("T6", "T1"), List.of(p("PLT-000311", 3), p("PLT-000615", 3)), "2026-10-28T09:30:00+07:00",
                "ว่าด้วยการรวบรวม ขาย และนำเข้าพันธุ์พืช",
                version(1, "2026-09-01", "2027-01-01", null, "ฉบับแรก", legal(n7, 1, "ผู้รวบรวมหรือขายเมล็ดพันธุ์ควบคุมต้องได้รับใบอนุญาต", "การนำเข้าเมล็ดพันธุ์ควบคุมต้องแจ้งพนักงานเจ้าหน้าที่ล่วงหน้า"), "2026-09-01T09:00:00+07:00"))));


        summaries.saveAll(A, List.of(
            summary("L1", 1, "2020-08-20", "คุ้มครองพันธุ์พืชใหม่ที่มีผู้ปรับปรุงพันธุ์ขึ้น ให้ผู้พัฒนาพันธุ์ได้รับสิทธิ", "ผู้ปรับปรุงพันธุ์ ผู้ขายเมล็ดพันธุ์ และเกษตรกรที่ใช้พันธุ์ที่ได้รับความคุ้มครอง", "• เก็บเมล็ดพันธุ์ไว้ปลูกเองในพื้นที่ของตนได้ตามเงื่อนไข", "เป็นฉบับแรกในระบบ"),
            summary("L1", 2, "2023-02-01", "คุ้มครองพันธุ์พืชใหม่ และกำหนดวิธียื่นคำขอจดทะเบียนพันธุ์", "ผู้ปรับปรุงพันธุ์ ผู้ขายเมล็ดพันธุ์ และเกษตรกรที่ใช้พันธุ์ที่ได้รับความคุ้มครอง", "• เก็บเมล็ดพันธุ์ไว้ปลูกเองในพื้นที่ของตนได้ตามเงื่อนไข\n• ยื่นคำขอได้ที่สำนักงานเท่านั้น", "ต้องแนบเอกสารลักษณะประจำพันธุ์ และมีกำหนดเวลาพิจารณาคำขอ"),
            summary("L1", 3, "2026-10-30", "ใช้คุ้มครองพันธุ์พืชใหม่ที่มีผู้ปรับปรุงพันธุ์ขึ้น ให้ผู้พัฒนาพันธุ์ได้รับสิทธิ และบอกว่าเกษตรกรทำอะไรได้กับเมล็ดพันธุ์ที่ได้รับความคุ้มครอง", "ผู้ปรับปรุงพันธุ์ ผู้ขายเมล็ดพันธุ์ และเกษตรกรที่นำพันธุ์ที่ได้รับความคุ้มครองไปใช้", "• เก็บเมล็ดพันธุ์ไว้ปลูกเองในพื้นที่ของตนได้ตามเงื่อนไขที่กฎหมายกำหนด\n• ไม่ควรนำเมล็ดพันธุ์ที่ได้รับความคุ้มครองไปขายต่อโดยไม่ได้รับอนุญาต\n• หากไม่แน่ใจ ให้สอบถามหน่วยงานที่เกี่ยวข้องก่อน", "ยื่นคำขอผ่านระบบออนไลน์ได้ และเจ้าหน้าที่ต้องพิจารณาภายใน 90 วัน"),
            summary("L2", 1, "2023-04-20", "บอกขั้นตอนและเอกสารที่ต้องใช้เมื่อขอจดทะเบียนพันธุ์พืชใหม่", "ผู้ที่ต้องการจดทะเบียนพันธุ์พืชใหม่", "• ใช้แบบฟอร์มที่กำหนด\n• ต้องส่งตัวอย่างเมล็ดพันธุ์", "เป็นฉบับแรกในระบบ"),
            summary("L2", 2, "2026-10-06", "บอกขั้นตอนและเอกสารที่ต้องใช้เมื่อขอจดทะเบียนพันธุ์พืชใหม่", "ผู้ที่ต้องการจดทะเบียนพันธุ์พืชใหม่", "• ยื่นได้ทั้งที่สำนักงานและออนไลน์\n• ส่งตัวอย่างเมล็ดพันธุ์อย่างน้อย 500 กรัม", "เพิ่มช่องทางออนไลน์ และกำหนดปริมาณตัวอย่างชัดเจนขึ้น"),
            summary("L5", 1, "2025-01-05", "แนวทางผลิตทุเรียนให้ได้คุณภาพและปลอดภัย", "เกษตรกรผู้ปลูกทุเรียนที่ต้องการรับรอง GAP", "• ตรวจความแก่ของผลก่อนตัด\n• คัดแยกผลผลิตในที่สะอาด", "เป็นฉบับแรกในระบบ"),
            summary("L4", 1, "2026-10-21", "แนวทางปลูกข้าวให้ปลอดภัยและมีคุณภาพตามมาตรฐาน GAP", "เกษตรกรผู้ปลูกข้าวที่ต้องการรับรอง GAP", "• ใช้น้ำสะอาด\n• จดบันทึกการใช้ปุ๋ยและสารเคมีทุกครั้ง", "เป็นฉบับแรกในระบบ")));

        List<Verification> vs = new ArrayList<>();
        Object[][] v = {
            {"L1", "main", null, "pass", "ข้อมูลหลักตรงกับแหล่งที่มาต้นฉบับ", W, "2026-11-02T10:15:00+07:00"},
            {"L1", "version", 3, "pass", "ตรวจเทียบเนื้อหากับต้นฉบับครบทุกมาตรา", W, "2026-11-02T10:40:00+07:00"},
            {"L1", "summary", 3, "pass", "สรุปถูกต้อง ใช้ภาษาเข้าใจง่าย", W, "2026-11-02T11:05:00+07:00"},
            {"L1", "version", 2, "pass", "ตรวจแล้ว", A, "2024-02-14T09:00:00+07:00"},
            {"L1", "summary", 2, "pass", "ตรวจแล้ว", A, "2024-02-14T09:30:00+07:00"},
            {"L1", "version", 1, "pass", "ตรวจแล้ว", A, "2020-09-02T09:00:00+07:00"},
            {"L1", "summary", 1, "pass", "ตรวจแล้ว", A, "2020-09-02T09:20:00+07:00"},
            {"L2", "main", null, "pass", "ข้อมูลหลักถูกต้อง", W, "2026-10-10T13:00:00+07:00"},
            {"L2", "version", 2, "pass", "เนื้อหาตรงกับต้นฉบับ", W, "2026-10-10T13:30:00+07:00"},
            {"L2", "version", 1, "pass", "ตรวจแล้ว", W, "2023-05-01T10:00:00+07:00"},
            {"L2", "summary", 1, "pass", "ตรวจแล้ว", W, "2023-05-01T10:30:00+07:00"},
            {"L3", "main", null, "fail", "วันที่มีผลใช้บังคับไม่ตรงกับเอกสารต้นฉบับ กรุณาแก้ไขก่อนตรวจซ้ำ", W, "2026-10-25T15:00:00+07:00"},
            {"L5", "main", null, "pass", "ข้อมูลหลักถูกต้อง", W, "2026-08-01T10:00:00+07:00"},
            {"L5", "version", 1, "pass", "ตรวจแล้ว", W, "2025-01-10T10:00:00+07:00"},
            {"L5", "summary", 1, "pass", "ตรวจแล้ว", W, "2025-01-10T10:20:00+07:00"},
            {"L6", "main", null, "pass", "ตรวจแล้ว สถานะยกเลิกถูกต้อง", W, "2025-03-03T09:00:00+07:00"},
            {"L6", "version", 1, "pass", "ตรวจแล้ว", W, "2025-03-03T09:10:00+07:00"},
            {"L7", "main", null, "pass", "ตรวจแล้ว", W, "2026-09-15T14:00:00+07:00"},
            {"L7", "version", 1, "pass", "ตรวจแล้ว", W, "2026-09-15T14:20:00+07:00"}};
        for (int i = 0; i < v.length; i++) {
            Verification x = new Verification();
            x.id = "V" + (i + 1); x.lawId = (String) v[i][0]; x.target = (String) v[i][1]; x.versionNo = (Integer) v[i][2];
            x.result = (String) v[i][3]; x.note = (String) v[i][4]; x.verifiedBy = (String) v[i][5]; x.verifiedAt = (String) v[i][6];
            vs.add(x);
        }
        verifications.saveAll(vs);

        List<EditRecord> es = new ArrayList<>();
        Object[][] e = {
            {"L1", 3, A, "2026-10-28T14:05:00+07:00", "แก้ไขเล็กน้อย", "แก้คำพิมพ์ผิดในมาตรา 4", "…ตามเงื่อนไขที่กำหนด แต่ห้ามจำหน่ายต่อโดยไม่ได้รับอนุณาต", "…ตามเงื่อนไขที่กำหนด แต่ห้ามจำหน่ายต่อโดยไม่ได้รับอนุญาต"},
            {"L1", 3, A, "2024-06-20T10:00:00+07:00", "สร้างเวอร์ชันใหม่", "สร้างฉบับที่ 3 ต่อจากฉบับที่ 2 (ข้อกำหนดสำคัญเปลี่ยน)", "ฉบับที่ 2 เป็นฉบับปัจจุบัน", "ฉบับที่ 3 เป็นฉบับปัจจุบัน"},
            {"L1", null, A, "2024-06-20T10:10:00+07:00", "แก้ไขข้อมูลหลัก", "เพิ่มหัวข้อ “การคุ้มครองพันธุ์พืชใหม่”", "หัวข้อ: การขึ้นทะเบียนพันธุ์, สิทธิผู้ปรับปรุงพันธุ์", "หัวข้อ: การขึ้นทะเบียนพันธุ์, สิทธิผู้ปรับปรุงพันธุ์, การคุ้มครองพันธุ์พืชใหม่"},
            {"L2", 2, A, "2026-10-05T10:20:00+07:00", "แก้ไขเนื้อหา", "ปรับปริมาณตัวอย่างเมล็ดพันธุ์ในมาตรา 4", "…ไม่น้อยกว่า 300 กรัม", "…ไม่น้อยกว่า 500 กรัม"},
            {"L2", 2, A, "2026-09-25T09:00:00+07:00", "สร้างเวอร์ชันใหม่", "สร้างฉบับที่ 2 ต่อจากฉบับที่ 1", "ฉบับที่ 1 เป็นฉบับปัจจุบัน", "ฉบับที่ 2 เป็นฉบับปัจจุบัน"},
            {"L3", 1, A, "2026-10-22T09:00:00+07:00", "แก้ไขข้อมูลหลัก", "แก้วันที่มีผลใช้บังคับหลังผลตรวจไม่ผ่าน", "วันที่มีผลใช้บังคับ: 1 ก.ย. 2569", "วันที่มีผลใช้บังคับ: 15 ก.ย. 2569"},
            {"L4", 1, A, "2026-10-20T11:00:00+07:00", "เพิ่มกฎหมาย", "เพิ่มมาตรฐาน GAP สำหรับข้าว", "–", "เพิ่มข้อมูลหลักและเนื้อหาฉบับที่ 1"},
            {"L5", 2, A, "2026-10-20T16:10:00+07:00", "สร้างเวอร์ชันใหม่", "สร้างฉบับที่ 2 ต่อจากฉบับที่ 1", "ฉบับที่ 1 เป็นฉบับปัจจุบัน", "ฉบับที่ 2 เป็นฉบับปัจจุบัน"},
            {"L7", null, A, "2026-10-28T09:30:00+07:00", "เชื่อมโยงพืช", "เพิ่มการเชื่อมโยง plantId PLT-000615", "–", "PLT-000615 · อ้างอิงทั่วไป"}};
        for (int i = 0; i < e.length; i++) {
            EditRecord x = new EditRecord();
            x.id = "E" + (i + 1); x.lawId = (String) e[i][0]; x.versionNo = (Integer) e[i][1]; x.editedBy = (String) e[i][2]; x.editedAt = (String) e[i][3];
            x.type = (String) e[i][4]; x.detail = (String) e[i][5]; x.before = (String) e[i][6]; x.after = (String) e[i][7];
            es.add(x);
        }
        edits.saveAll(es);

        // demo search log of each demo user (the frontend demo shows the same two rows to everyone)
        for (String user : List.of("U-0001", "U-0002", "U-0003", "U-0005")) { // demo account ids, see UserAccountSeeder
            searchLogs.save(searchLog(user, "2026-11-09T16:40:00+07:00", null, "plant + topic", List.of("ชื่อพืช: ข้าว", "หัวข้อ: การขึ้นทะเบียนพันธุ์"), 3));
            searchLogs.save(searchLog(user, "2026-11-10T09:12:00+07:00", "GAP", "keyword", List.of("คำค้น: GAP"), 2));
        }
        log.info("law-repository: demo data (ข้อมูลสาธิต) added to an empty database");
    }

    private static LawSummary summary(String lawId, int versionNo, String updatedAt, String... bodies) {
        LawSummary s = new LawSummary();
        s.lawId = lawId; s.versionNo = versionNo; s.updatedAt = updatedAt;
        s.sections = IntStream.range(0, bodies.length).mapToObj(i -> new LawSummary.Section(T.get(i), bodies[i])).toList();
        return s;
    }
    private static SearchLog searchLog(String userId, String at, String keyword, String searchType, List<String> conditions, int resultCount) {
        SearchLog s = new SearchLog();
        s.userId = userId; s.at = at; s.keyword = keyword; s.searchType = searchType; s.conditions = conditions; s.resultCount = resultCount;
        return s;
    }
}
