package th.ac.ipm.application.config;

import java.time.Instant;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import th.ac.ipm.application.model.ApplicantInfo;
import th.ac.ipm.application.model.ApplicationDocumentItem;
import th.ac.ipm.application.model.ApplicationEntity;
import th.ac.ipm.application.model.ApplicationStatusLog;
import th.ac.ipm.application.model.PlantVarietyDetail;
import th.ac.ipm.application.repository.ApplicationRepository;
import th.ac.ipm.application.service.SequenceGeneratorService;

/** Seeds initial demo applications into MongoDB only when the collection is empty. */
@Configuration
public class ApplicationDataSeeder {
    @Bean
    CommandLineRunner seedApplications(ApplicationRepository repository, SequenceGeneratorService sequences) {
        return args -> {
            if (repository.count() > 0) return;

            ApplicantInfo prayoon = new ApplicantInfo(
                    1001, "ประยูร ทำนาดี", "1450900123456", "081-234-5678",
                    "99 หมู่ 4 ต.ดงมูลเหล็ก อ.เมือง จ.เพชรบูรณ์ 67000"
            );

            ApplicationEntity app1 = new ApplicationEntity();
            app1.setApplicationId(1);
            app1.setApplicationNo("APP-2569-0001");
            app1.setApplicantId(1001);
            app1.setApplicant(prayoon);
            app1.setApplicationType("ขึ้นทะเบียนพันธุ์พืชใหม่");
            app1.setCurrentStatus("NEED_REVISION");
            app1.setCancelReason("");
            app1.setCreatedAt(Instant.parse("2026-11-10T09:15:00Z"));
            app1.setSubmittedAt(Instant.parse("2026-11-12T10:30:00Z"));
            app1.setUpdatedAt(Instant.parse("2026-11-18T14:20:00Z"));
            app1.setPlantVarietyDetail(new PlantVarietyDetail(
                    11, 1, "ข้าว", "ข้าวหอมเพชรบูรณ์ 69 (ตัวอย่าง)", "Hom Phetchabun 69",
                    "คัดเลือกสายพันธุ์บริสุทธิ์จากการผสมระหว่างพันธุ์ขาวดอกมะลิ 105 และพันธุ์ กข15 ตั้งแต่ปี 2566–2569",
                    "ลำต้นสูง 115 ซม. กอตั้งตรง ใบสีเขียวเข้ม ข้าวเปลือกสีฟาง เมล็ดเรียวยาว มีกลิ่นหอมอ่อนๆ อายุเก็บเกี่ยว 120 วัน",
                    "แปลงทดลองบ้านดงมูลเหล็ก อ.เมือง จ.เพชรบูรณ์ (16.4189, 101.1592)"
            ));
            app1.setDocuments(List.of(
                    new ApplicationDocumentItem(1001, 1, "สำเนาบัตรประชาชน_prayoon.pdf", "#mock-file/id_card_prayoon.pdf", "สำเนาบัตรประจำตัวประชาชนผู้ยื่นคำขอ", "VERIFIED", "เอกสารชัดเจน ตรงตามข้อมูลผู้ยื่น", Instant.parse("2026-11-12T10:25:00Z")),
                    new ApplicationDocumentItem(1002, 1, "ภาพถ่ายลักษณะพันธุ์ข้าว_ไม่ชัด.jpg", "#mock-file/rice_traits_blur.jpg", "เอกสารแสดงลักษณะประจำพันธุ์ (DUS / ภาพถ่ายพันธุ์พืช)", "REJECTED", "ภาพถ่ายเมล็ดและรวงข้าวไม่ชัดเจน ไม่มีไม้บรรทัดเทียบขนาด กรุณาถ่ายและอัปโหลดใหม่", Instant.parse("2026-11-12T10:27:00Z")),
                    new ApplicationDocumentItem(1003, 1, "รายงานผลการทดสอบ_DUS_v1.pdf", "#mock-file/dus_test_report_v1.pdf", "แบบคำขอรับรอง/ขึ้นทะเบียน (พ.พ. 1)", "VERIFIED", "ข้อมูลครบถ้วน 2 รุ่นปลูก", Instant.parse("2026-11-12T10:28:00Z"))
            ));
            app1.setStatusLogs(List.of(
                    new ApplicationStatusLog(1, 1, "-", "DRAFT", 1001, "สร้างร่างคำขอขึ้นทะเบียนพันธุ์พืชใหม่", Instant.parse("2026-11-10T09:15:00Z")),
                    new ApplicationStatusLog(2, 1, "DRAFT", "SUBMITTED", 1001, "ยื่นคำขอและแนบเอกสารประกอบครบ 3 รายการ", Instant.parse("2026-11-12T10:30:00Z")),
                    new ApplicationStatusLog(3, 1, "SUBMITTED", "UNDER_REVIEW", 2001, "เจ้าหน้าที่รับเรื่องเข้าสู่กระบวนการตรวจสอบเอกสาร", Instant.parse("2026-11-14T09:00:00Z")),
                    new ApplicationStatusLog(4, 1, "UNDER_REVIEW", "NEED_REVISION", 2001, "ตีกลับให้แก้ไข: ภาพถ่ายลักษณะประจำพันธุ์ (รวงและเมล็ด) ไม่ชัดเจน กรุณาถ่ายใหม่พร้อมสเกลวัดขนาด", Instant.parse("2026-11-18T14:20:00Z"))
            ));

            ApplicationEntity app2 = new ApplicationEntity();
            app2.setApplicationId(2);
            app2.setApplicationNo("APP-2569-0002");
            app2.setApplicantId(1001);
            app2.setApplicant(prayoon);
            app2.setApplicationType("ขอรับรองพันธุ์พืชพื้นเมืองเฉพาะถิ่น");
            app2.setCurrentStatus("DRAFT");
            app2.setCancelReason("");
            app2.setCreatedAt(Instant.parse("2026-12-01T15:10:00Z"));
            app2.setUpdatedAt(Instant.parse("2026-12-03T11:05:00Z"));
            app2.setPlantVarietyDetail(new PlantVarietyDetail(
                    12, 2, "ทุเรียน", "ทุเรียนพันธุ์ตัวอย่าง ก (แปลงรับรอง)", "Durian Sample A",
                    "กิ่งพันธุ์ขยายจากต้นแม่พันธุ์รับรองในพื้นที่ จ.จันทบุรี",
                    "ทรงพุ่มโปร่ง ใบเรียวยาวปลายแหลม เนื้อผลสีเหลืองทอง ละเอียด ไม่มีเสี้ยน",
                    "สวนเกษตรอินทรีย์ อ.มะขาม จ.จันทบุรี"
            ));
            app2.setDocuments(List.of(
                    new ApplicationDocumentItem(2001, 2, "สมุดทะเบียนเกษตรกร_prayoon.pdf", "#mock-file/farmer_book_prayoon.pdf", "หนังสือรับรองแหล่งที่มา/หนังสือยินยอม (ถ้ามี)", "PENDING", "", Instant.parse("2026-12-03T11:00:00Z"))
            ));
            app2.setStatusLogs(List.of(
                    new ApplicationStatusLog(21, 2, "-", "DRAFT", 1001, "บันทึกร่างคำขอรับรองพันธุ์พืช (รอแนบเอกสารเพิ่มเติม)", Instant.parse("2026-12-01T15:10:00Z"))
            ));

            ApplicationEntity app3 = new ApplicationEntity();
            app3.setApplicationId(3);
            app3.setApplicationNo("APP-2569-0003");
            app3.setApplicantId(1001);
            app3.setApplicant(prayoon);
            app3.setApplicationType("ขอต่ออายุใบสำคัญการขึ้นทะเบียน");
            app3.setCurrentStatus("UNDER_REVIEW");
            app3.setCancelReason("");
            app3.setCreatedAt(Instant.parse("2026-11-20T08:40:00Z"));
            app3.setSubmittedAt(Instant.parse("2026-11-21T13:15:00Z"));
            app3.setUpdatedAt(Instant.parse("2026-11-24T10:00:00Z"));
            app3.setPlantVarietyDetail(new PlantVarietyDetail(
                    13, 3, "ข้าวโพด", "ข้าวโพดพันธุ์ตัวอย่าง ก", "Corn Sample A",
                    "ได้รับอนุญาตให้ใช้สิทธิเมล็ดพันธุ์จากผู้ทรงสิทธิเพื่อขยายพันธุ์จำหน่ายในภาคเหนือตอนล่าง",
                    "ฝักใหญ่ เมล็ดสีส้มเหลืองแข็ง ทนแล้งได้ดี อายุเก็บเกี่ยว 110 วัน",
                    "กลุ่มแปลงผลิตเมล็ดพันธุ์ ต.ท่าพล อ.เมือง จ.เพชรบูรณ์"
            ));
            app3.setDocuments(List.of(
                    new ApplicationDocumentItem(3001, 3, "บัตรประชาชน_prayoon.pdf", "#mock-file/id_prayoon.pdf", "สำเนาบัตรประจำตัวประชาชนผู้ยื่นคำขอ", "VERIFIED", "เอกสารครบถ้วน", Instant.parse("2026-11-21T13:10:00Z")),
                    new ApplicationDocumentItem(3002, 3, "สัญญาอนุญาตใช้สิทธิพันธุ์พืช.pdf", "#mock-file/license_agreement_signed.pdf", "แบบคำขอรับรอง/ขึ้นทะเบียน (พ.พ. 1)", "PENDING", "", Instant.parse("2026-11-21T13:12:00Z"))
            ));
            app3.setStatusLogs(List.of(
                    new ApplicationStatusLog(31, 3, "-", "DRAFT", 1001, "สร้างร่างคำขออนุญาตขยายพันธุ์และจำหน่าย", Instant.parse("2026-11-20T08:40:00Z")),
                    new ApplicationStatusLog(32, 3, "DRAFT", "SUBMITTED", 1001, "ยื่นคำขอเข้าสู่ระบบ", Instant.parse("2026-11-21T13:15:00Z")),
                    new ApplicationStatusLog(33, 3, "SUBMITTED", "UNDER_REVIEW", 2001, "เจ้าหน้าที่รับเรื่องตรวจสอบสัญญาอนุญาตให้ใช้สิทธิ", Instant.parse("2026-11-24T10:00:00Z"))
            ));

            ApplicationEntity app4 = new ApplicationEntity();
            app4.setApplicationId(4);
            app4.setApplicationNo("APP-2569-0004");
            app4.setApplicantId(1001);
            app4.setApplicant(prayoon);
            app4.setApplicationType("ขอรับรองพันธุ์พืชป่า");
            app4.setCurrentStatus("APPROVED");
            app4.setCancelReason("");
            app4.setCreatedAt(Instant.parse("2026-10-05T09:00:00Z"));
            app4.setSubmittedAt(Instant.parse("2026-10-06T10:20:00Z"));
            app4.setApprovedAt(Instant.parse("2026-10-28T16:45:00Z"));
            app4.setUpdatedAt(Instant.parse("2026-10-28T16:45:00Z"));
            app4.setPlantVarietyDetail(new PlantVarietyDetail(
                    14, 4, "มันสำปะหลัง", "มันสำปะหลังทนแล้ง 50 (สาธิต)", "Cassava Dry-Tolerant 50",
                    "ท่อนพันธุ์คัดจากแปลงพันธุ์หลักศูนย์วิจัยพืชไร่",
                    "ลำต้นสีน้ำตาลอมเขียว แตกกิ่งน้อย เปอร์เซ็นต์แป้ง 28% หัวดกสม่ำเสมอ",
                    "แปลงขยายพันธุ์ ต.วังชมภู อ.เมือง จ.เพชรบูรณ์"
            ));
            app4.setDocuments(List.of(
                    new ApplicationDocumentItem(4001, 4, "ทะเบียนเกษตรกร_และบัตรประชาชน.pdf", "#mock-file/id_and_farmer_reg.pdf", "สำเนาบัตรประจำตัวประชาชนผู้ยื่นคำขอ", "VERIFIED", "ผ่านการตรวจสอบ", Instant.parse("2026-10-06T10:15:00Z")),
                    new ApplicationDocumentItem(4002, 4, "แผนผังพิกัดแปลง_GPS.png", "#mock-file/gps_plot_map.png", "เอกสารแสดงลักษณะประจำพันธุ์ (DUS / ภาพถ่ายพันธุ์พืช)", "VERIFIED", "พิกัดแปลงชัดเจน", Instant.parse("2026-10-06T10:17:00Z")),
                    new ApplicationDocumentItem(4003, 4, "ใบรับรองแหล่งที่มาท่อนพันธุ์.pdf", "#mock-file/seed_origin_cert.pdf", "แบบคำขอรับรอง/ขึ้นทะเบียน (พ.พ. 1)", "VERIFIED", "เอกสารถูกต้องครบถ้วน", Instant.parse("2026-10-06T10:18:00Z"))
            ));
            app4.setStatusLogs(List.of(
                    new ApplicationStatusLog(41, 4, "-", "DRAFT", 1001, "สร้างร่างคำขอ", Instant.parse("2026-10-05T09:00:00Z")),
                    new ApplicationStatusLog(42, 4, "DRAFT", "SUBMITTED", 1001, "ยื่นคำขอรับรองพันธุ์พืช", Instant.parse("2026-10-06T10:20:00Z")),
                    new ApplicationStatusLog(43, 4, "SUBMITTED", "UNDER_REVIEW", 2001, "ตรวจสอบเอกสารครบถ้วน 3 รายการ", Instant.parse("2026-10-10T11:00:00Z")),
                    new ApplicationStatusLog(44, 4, "UNDER_REVIEW", "PENDING_APPROVAL", 2001, "ผ่านการตรวจสอบ ส่งต่อผู้อนุมัติพิจารณา", Instant.parse("2026-10-18T14:30:00Z")),
                    new ApplicationStatusLog(45, 4, "PENDING_APPROVAL", "APPROVED", 3001, "อนุมัติคำขอรับรองพันธุ์พืชเรียบร้อยแล้ว", Instant.parse("2026-10-28T16:45:00Z"))
            ));

            repository.saveAll(List.of(app1, app2, app3, app4));
            sequences.ensureAtLeast("application_id", 4);
            sequences.ensureAtLeast("detail_id", 20);
            sequences.ensureAtLeast("document_id", 5000);
            sequences.ensureAtLeast("log_id", 100);
        };
    }
}
