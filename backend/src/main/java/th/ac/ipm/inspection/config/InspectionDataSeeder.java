package th.ac.ipm.inspection.config;

import java.time.Instant;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import th.ac.ipm.inspection.model.DocumentRejectTypeEntity;
import th.ac.ipm.inspection.model.InspectionRecordEntity;
import th.ac.ipm.inspection.model.TaskAssignmentEntity;
import th.ac.ipm.inspection.repository.DocumentRejectTypeRepository;
import th.ac.ipm.inspection.repository.InspectionRecordRepository;
import th.ac.ipm.inspection.repository.TaskAssignmentRepository;

/** Seeds default DocumentRejectType lookup values and initial inspection data when collections are empty. */
@Configuration
public class InspectionDataSeeder {
    @Bean
    CommandLineRunner seedInspectionData(
            DocumentRejectTypeRepository rejectTypeRepo,
            TaskAssignmentRepository assignmentRepo,
            InspectionRecordRepository recordRepo
    ) {
        return args -> {
            if (rejectTypeRepo.count() == 0) {
                rejectTypeRepo.saveAll(List.of(
                        new DocumentRejectTypeEntity(1, "DOC_INCOMPLETE", "เอกสารไม่ครบถ้วน / ขาดหน้าสำคัญ", "ความครบถ้วน", true),
                        new DocumentRejectTypeEntity(2, "DOC_BLURRY", "ไฟล์ไม่ชัดเจน / ภาพเบลอ / อ่านข้อความไม่ได้", "คุณภาพไฟล์", true),
                        new DocumentRejectTypeEntity(3, "DOC_EXPIRED", "เอกสารหมดอายุหรือยังไม่ได้รับรองสำเนา", "ความถูกต้อง", true),
                        new DocumentRejectTypeEntity(4, "DOC_MISMATCH", "ข้อมูลในเอกสารไม่ตรงกับคำขอที่กรอก", "ความสอดคล้อง", true),
                        new DocumentRejectTypeEntity(5, "DOC_OTHER", "เหตุผลอื่นๆ (ระบุในหมายเหตุ)", "อื่นๆ", true)
                ));
            }

            if (assignmentRepo.count() == 0 && recordRepo.count() == 0) {
                TaskAssignmentEntity a1 = new TaskAssignmentEntity();
                a1.setAssignmentId(5001);
                a1.setApplicationId(1);
                a1.setAssignedOfficerId(2001);
                a1.setAssignedOfficerName("นายสมชาย ตรวจดี (เจ้าหน้าที่ตรวจพันธุ์พืช)");
                a1.setAssignedByAdminId(9001);
                a1.setPriorityLevel("HIGH");
                a1.setAssignmentStatus("COMPLETED");
                a1.setAssignedAt(Instant.parse("2026-11-13T08:30:00Z"));
                a1.setAcceptedAt(Instant.parse("2026-11-13T09:15:00Z"));
                assignmentRepo.save(a1);

                InspectionRecordEntity r1 = new InspectionRecordEntity();
                r1.setInspectionId(6001);
                r1.setApplicationId(1);
                r1.setOfficerId(2001);
                r1.setIsDocumentComplete(false);
                r1.setIsQualificationPassed(true);
                r1.setInspectionResult("NEED_REVISION");
                r1.setAdditionalDocRequest("กรุณาแนบภาพถ่ายแสดงลักษณะประจำพันธุ์ให้ครบทั้งต้น ใบ ดอก และเมล็ด");
                r1.setOfficerComment("รายละเอียดพันธุ์พืชครบถ้วน แต่ภาพถ่ายประกอบยังไม่ชัดเจน");
                r1.setInspectedAt(Instant.parse("2026-11-18T14:20:00Z"));
                recordRepo.save(r1);
            }
        };
    }
}
