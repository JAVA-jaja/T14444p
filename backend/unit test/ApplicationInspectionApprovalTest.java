import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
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
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.application.model.ApplicantInfo;
import th.ac.ipm.application.model.ApplicationDocumentItem;
import th.ac.ipm.application.model.ApplicationEntity;
import th.ac.ipm.application.model.ApplicationStatusLog;
import th.ac.ipm.application.model.PlantVarietyDetail;
import th.ac.ipm.application.repository.ApplicationRepository;
import th.ac.ipm.application.service.SequenceGeneratorService;
import th.ac.ipm.auth.platform.UseCaseTablePrinter;
import th.ac.ipm.inspection.controller.InspectionController;
import th.ac.ipm.inspection.dto.AssignTaskRequest;
import th.ac.ipm.inspection.dto.InspectionDecisionRequest;
import th.ac.ipm.inspection.dto.InspectionDetailResponse;
import th.ac.ipm.inspection.dto.InspectionQueueItemResponse;
import th.ac.ipm.inspection.dto.VerifyDocumentRequest;
import th.ac.ipm.inspection.model.ApprovalDecisionEntity;
import th.ac.ipm.inspection.model.DocumentRejectTypeEntity;
import th.ac.ipm.inspection.model.InspectionRecordEntity;
import th.ac.ipm.inspection.model.TaskAssignmentEntity;
import th.ac.ipm.inspection.repository.ApprovalDecisionRepository;
import th.ac.ipm.inspection.repository.DocumentRejectTypeRepository;
import th.ac.ipm.inspection.repository.InspectionRecordRepository;
import th.ac.ipm.inspection.repository.TaskAssignmentRepository;
import th.ac.ipm.inspection.service.InspectionService;

/**
 * Unit Tests for Subsystem 2: Application Inspection and Approval System (U1-U10)
 *
 * Run this suite: .\mvnw.cmd test -Dtest=ApplicationInspectionApprovalTest
 */
@DisplayName("Application Inspection and Approval System (U1-U10)")
@TestClassOrder(ClassOrderer.OrderAnnotation.class)
@ExtendWith(UseCaseTablePrinter.class)
class ApplicationInspectionApprovalTest {

    final List<ApplicationEntity> appRows = new ArrayList<>();
    final List<TaskAssignmentEntity> assignmentRows = new ArrayList<>();
    final List<InspectionRecordEntity> recordRows = new ArrayList<>();
    final List<ApprovalDecisionEntity> decisionRows = new ArrayList<>();
    final List<DocumentRejectTypeEntity> rejectTypeRows = new ArrayList<>();

    final ApplicationRepository applicationRepository = mock(ApplicationRepository.class);
    final TaskAssignmentRepository assignmentRepository = mock(TaskAssignmentRepository.class);
    final InspectionRecordRepository recordRepository = mock(InspectionRecordRepository.class);
    final ApprovalDecisionRepository decisionRepository = mock(ApprovalDecisionRepository.class);
    final DocumentRejectTypeRepository rejectTypeRepository = mock(DocumentRejectTypeRepository.class);
    final SequenceGeneratorService sequences = mock(SequenceGeneratorService.class);

    InspectionService service;
    InspectionController controller;

    @BeforeEach
    void setUp() {
        appRows.clear();
        assignmentRows.clear();
        recordRows.clear();
        decisionRows.clear();
        rejectTypeRows.clear();

        service = new InspectionService(
                applicationRepository,
                assignmentRepository,
                recordRepository,
                decisionRepository,
                rejectTypeRepository,
                sequences
        );
        controller = new InspectionController(service);

        Map<String, AtomicInteger> counters = new LinkedHashMap<>();
        when(sequences.nextSequence(anyString())).thenAnswer(i ->
                counters.computeIfAbsent(i.getArgument(0), k -> new AtomicInteger(500)).incrementAndGet()
        );

        when(applicationRepository.findByApplicationId(any())).thenAnswer(i -> {
            Integer id = i.getArgument(0);
            return appRows.stream().filter(a -> id.equals(a.getApplicationId())).findFirst();
        });
        when(applicationRepository.findByCurrentStatusNotInOrderByUpdatedAtDesc(anyList())).thenAnswer(i -> {
            List<String> excluded = i.getArgument(0);
            return appRows.stream()
                    .filter(a -> !excluded.contains(a.getCurrentStatus()))
                    .sorted(Comparator.comparing(ApplicationEntity::getUpdatedAt,
                            Comparator.nullsLast(Comparator.reverseOrder())))
                    .toList();
        });
        when(applicationRepository.save(any(ApplicationEntity.class))).thenAnswer(i -> {
            ApplicationEntity e = i.getArgument(0);
            appRows.removeIf(x -> e.getApplicationId().equals(x.getApplicationId()));
            appRows.add(e);
            return e;
        });

        when(assignmentRepository.findAll()).thenAnswer(i -> new ArrayList<>(assignmentRows));
        when(assignmentRepository.findByApplicationId(any())).thenAnswer(i -> {
            Integer id = i.getArgument(0);
            return assignmentRows.stream().filter(x -> id.equals(x.getApplicationId())).findFirst();
        });
        when(assignmentRepository.save(any(TaskAssignmentEntity.class))).thenAnswer(i -> {
            TaskAssignmentEntity t = i.getArgument(0);
            assignmentRows.removeIf(x -> t.getApplicationId().equals(x.getApplicationId()));
            assignmentRows.add(t);
            return t;
        });

        when(recordRepository.findAllByOrderByInspectedAtDesc()).thenAnswer(i ->
                recordRows.stream()
                        .sorted(Comparator.comparing(InspectionRecordEntity::getInspectedAt,
                                Comparator.nullsLast(Comparator.reverseOrder())))
                        .toList()
        );
        when(recordRepository.findFirstByApplicationIdOrderByInspectedAtDesc(any())).thenAnswer(i -> {
            Integer id = i.getArgument(0);
            return recordRows.stream()
                    .filter(x -> id.equals(x.getApplicationId()))
                    .sorted(Comparator.comparing(InspectionRecordEntity::getInspectedAt,
                            Comparator.nullsLast(Comparator.reverseOrder())))
                    .findFirst();
        });
        when(recordRepository.save(any(InspectionRecordEntity.class))).thenAnswer(i -> {
            InspectionRecordEntity r = i.getArgument(0);
            recordRows.add(r);
            return r;
        });

        when(decisionRepository.findAll()).thenAnswer(i -> new ArrayList<>(decisionRows));
        when(decisionRepository.findByApplicationId(any())).thenAnswer(i -> {
            Integer id = i.getArgument(0);
            return decisionRows.stream().filter(x -> id.equals(x.getApplicationId())).findFirst();
        });
        when(decisionRepository.save(any(ApprovalDecisionEntity.class))).thenAnswer(i -> {
            ApprovalDecisionEntity d = i.getArgument(0);
            decisionRows.removeIf(x -> d.getApplicationId().equals(x.getApplicationId()));
            decisionRows.add(d);
            return d;
        });

        rejectTypeRows.addAll(List.of(
                new DocumentRejectTypeEntity(1, "DOC_INCOMPLETE", "เอกสารไม่ครบถ้วน", "ความครบถ้วน", true),
                new DocumentRejectTypeEntity(2, "DOC_BLURRY", "ไฟล์ไม่ชัดเจน / เบลอ", "คุณภาพไฟล์", true)
        ));
        when(rejectTypeRepository.findByIsActiveTrueOrderByRejectionTypeIdAsc()).thenAnswer(i ->
                rejectTypeRows.stream().filter(r -> Boolean.TRUE.equals(r.getIsActive())).toList()
        );
        when(rejectTypeRepository.findByRejectionTypeId(any())).thenAnswer(i -> {
            Integer id = i.getArgument(0);
            return rejectTypeRows.stream().filter(r -> id.equals(r.getRejectionTypeId())).findFirst();
        });
    }

    static ApplicationEntity sampleApp(int id, String status) {
        ApplicationEntity app = new ApplicationEntity();
        app.setApplicationId(id);
        app.setApplicationNo("APP-2569-000" + id);
        app.setApplicantId(1001);
        app.setApplicant(new ApplicantInfo(1001, "สมชาย ใจดี", "1450900123456", "081-234-5678", "99 หมู่ 4 จ.นนทบุรี"));
        app.setApplicationType("ขึ้นทะเบียนพันธุ์พืชใหม่");
        app.setCurrentStatus(status);
        app.setCreatedAt(Instant.parse("2026-11-10T08:00:00Z"));
        app.setSubmittedAt(Instant.parse("2026-11-11T09:00:00Z"));
        app.setUpdatedAt(Instant.parse("2026-11-12T09:00:00Z"));
        app.setPlantVarietyDetail(new PlantVarietyDetail(
                10, id, "ข้าว", "ข้าวหอมทดสอบ 69", "Hom Test 69",
                "คัดเลือกสายพันธุ์", "ลำต้นสูง 110 ซม.", "จ.นนทบุรี"
        ));
        app.setDocuments(new ArrayList<>(List.of(new ApplicationDocumentItem(
                10, id, "photo.jpg", "/api/applications/files/photo.jpg",
                "ภาพถ่ายพันธุ์พืช", "PENDING", "", Instant.now()
        ))));
        app.setStatusLogs(new ArrayList<>(List.of(new ApplicationStatusLog(
                1, id, "DRAFT", status, 1001, "ยื่นคำขอ", Instant.now()
        ))));
        return app;
    }

    static void assertRejected(HttpStatus status, String keyword, Executable action) {
        ResponseStatusException err = assertThrows(ResponseStatusException.class, action);
        assertEquals(status, err.getStatusCode());
        assertTrue(err.getReason() != null && err.getReason().contains(keyword),
                () -> "ข้อความที่ได้รับ: " + err.getReason());
    }

    /* ================================ U1 ================================ */
    @Nested @Order(1) @TestMethodOrder(MethodOrderer.DisplayName.class)
    @DisplayName("U1 Search and Filter Inspection Queue")
    class U1 {
        @Test @DisplayName("Lists queue excluding DRAFT/CANCELLED and attaches TaskAssignment")
        void listsQueueExcludingDraftAndCancelled() {
            appRows.add(sampleApp(1, "DRAFT"));
            appRows.add(sampleApp(2, "CANCELLED"));
            appRows.add(sampleApp(3, "SUBMITTED"));
            appRows.add(sampleApp(4, "APPROVED"));

            controller.assignTask(3, new AssignTaskRequest(2001, "นายสมชาย ตรวจดี", "HIGH", 9001));

            List<InspectionQueueItemResponse> queue = controller.listQueue();
            assertEquals(2, queue.size());
            assertTrue(queue.stream().noneMatch(q -> "DRAFT".equals(q.application().getCurrentStatus())));
            assertTrue(queue.stream().noneMatch(q -> "CANCELLED".equals(q.application().getCurrentStatus())));
            InspectionQueueItemResponse item3 = queue.stream()
                    .filter(q -> q.application().getApplicationId() == 3).findFirst().orElseThrow();
            assertEquals("HIGH", item3.taskAssignment().getPriorityLevel());
        }
    }

    /* ================================ U2 ================================ */
    @Nested @Order(2) @TestMethodOrder(MethodOrderer.DisplayName.class)
    @DisplayName("U2 Assign Inspection Task and Set Priority")
    class U2 {
        @Test @DisplayName("Assigns HIGH priority task and reassigns without duplicate")
        void assignsAndReassignsTaskWithoutDuplicate() {
            appRows.add(sampleApp(1, "SUBMITTED"));

            TaskAssignmentEntity first = controller.assignTask(
                    1, new AssignTaskRequest(2001, "นายสมชาย ตรวจดี", "high", null)
            );
            assertEquals(2001, first.getAssignedOfficerId());
            assertEquals("HIGH", first.getPriorityLevel());
            assertEquals("ASSIGNED", first.getAssignmentStatus());
            assertEquals(9001, first.getAssignedByAdminId());

            TaskAssignmentEntity updated = controller.assignTask(
                    1, new AssignTaskRequest(2002, "นางสาววิภาดา พิจารณา", "NORMAL", 9001)
            );
            assertEquals(1, assignmentRows.size());
            assertEquals(2002, updated.getAssignedOfficerId());
            assertEquals("NORMAL", updated.getPriorityLevel());
        }

        @Test @DisplayName("Rejects invalid priority level or closed application assignment")
        void rejectsInvalidPriorityOrClosedApplication() {
            appRows.add(sampleApp(1, "SUBMITTED"));
            assertRejected(HttpStatus.BAD_REQUEST, "ระดับความเร่งด่วน",
                    () -> controller.assignTask(1, new AssignTaskRequest(2001, "นายสมชาย", "URGENT", 9001)));

            appRows.add(sampleApp(2, "APPROVED"));
            assertRejected(HttpStatus.BAD_REQUEST, "ไม่สามารถมอบหมายงาน",
                    () -> controller.assignTask(2, new AssignTaskRequest(2001, "นายสมชาย", "NORMAL", 9001)));
        }
    }

    /* ================================ U3 ================================ */
    @Nested @Order(3) @TestMethodOrder(MethodOrderer.DisplayName.class)
    @DisplayName("U3 Start Review Process")
    class U3 {
        @Test @DisplayName("Starts review to UNDER_REVIEW/ACCEPTED and rejects terminal status")
        void startsReviewAndRejectsTerminalApplication() {
            appRows.add(sampleApp(1, "SUBMITTED"));
            controller.assignTask(1, new AssignTaskRequest(2001, "นายสมชาย ตรวจดี", "NORMAL", 9001));

            InspectionDetailResponse detail = controller.startReview(1);
            assertEquals("UNDER_REVIEW", detail.application().getCurrentStatus());
            assertEquals("ACCEPTED", detail.assignment().getAssignmentStatus());
            assertNotNull(detail.assignment().getAcceptedAt());

            appRows.add(sampleApp(2, "REJECTED"));
            assertRejected(HttpStatus.BAD_REQUEST, "ไม่สามารถรับเรื่องตรวจสอบ", () -> controller.startReview(2));
        }
    }

    /* ================================ U4 ================================ */
    @Nested @Order(4) @TestMethodOrder(MethodOrderer.DisplayName.class)
    @DisplayName("U4 View Inspection Detail and Document Preview")
    class U4 {
        @Test @DisplayName("Retrieves full inspection detail and returns 404 when missing")
        void retrievesDetailAndThrowsNotFoundWhenMissing() {
            appRows.add(sampleApp(1, "UNDER_REVIEW"));
            controller.assignTask(1, new AssignTaskRequest(2001, "นายสมชาย ตรวจดี", "HIGH", 9001));

            InspectionDetailResponse detail = controller.getDetail(1);
            assertEquals("APP-2569-0001", detail.application().getApplicationNo());
            assertNotNull(detail.assignment());
            assertEquals(1, detail.application().getDocuments().size());

            assertRejected(HttpStatus.NOT_FOUND, "ไม่พบข้อมูลใบคำขอ", () -> controller.getDetail(999));
        }
    }

    /* ================================ U5 ================================ */
    @Nested @Order(5) @TestMethodOrder(MethodOrderer.DisplayName.class)
    @DisplayName("U5 Verify Document and Categorize Rejection Type")
    class U5 {
        @Test @DisplayName("Verifies document as VERIFIED or REJECTED with DocumentRejectType")
        void verifiesAndRejectsDocumentWithRejectType() {
            appRows.add(sampleApp(1, "UNDER_REVIEW"));

            ApplicationDocumentItem rejected = controller.verifyDocument(
                    1, 10, new VerifyDocumentRequest("REJECTED", 2, "ภาพถ่ายเบลอ")
            );
            assertEquals("REJECTED", rejected.getVerifyStatus());
            assertEquals(2, rejected.getRejectionTypeId());
            assertEquals("ภาพถ่ายเบลอ", rejected.getOfficerRemark());

            ApplicationDocumentItem verified = controller.verifyDocument(
                    1, 10, new VerifyDocumentRequest("VERIFIED", null, "เอกสารชัดเจน")
            );
            assertEquals("VERIFIED", verified.getVerifyStatus());
            assertNull(verified.getRejectionTypeId());
        }

        @Test @DisplayName("Requires remark for REJECTED and rejects unknown type or document ID")
        void enforcesRemarkAndValidatesRejectTypeAndDocId() {
            appRows.add(sampleApp(1, "UNDER_REVIEW"));
            assertEquals(2, controller.listRejectTypes().size());

            assertRejected(HttpStatus.BAD_REQUEST, "กรุณาระบุหมายเหตุ",
                    () -> controller.verifyDocument(1, 10, new VerifyDocumentRequest("REJECTED", 2, "")));
            assertRejected(HttpStatus.BAD_REQUEST, "ไม่พบประเภทเหตุผล",
                    () -> controller.verifyDocument(1, 10, new VerifyDocumentRequest("REJECTED", 99, "เหตุผล")));
            assertRejected(HttpStatus.NOT_FOUND, "ไม่พบไฟล์เอกสาร",
                    () -> controller.verifyDocument(1, 999, new VerifyDocumentRequest("VERIFIED", null, "")));
        }
    }

    /* ================================ U6 ================================ */
    @Nested @Order(6) @TestMethodOrder(MethodOrderer.DisplayName.class)
    @DisplayName("U6 Record Inspection and Forward for Approval")
    class U6 {
        @Test @DisplayName("Saves PASSED InspectionRecord to PENDING_APPROVAL and rejects bad action")
        void forwardsToPendingApprovalAndRejectsBadAction() {
            appRows.add(sampleApp(1, "UNDER_REVIEW"));
            controller.assignTask(1, new AssignTaskRequest(2001, "นายสมชาย ตรวจดี", "NORMAL", 9001));

            InspectionDetailResponse res = controller.submitDecision(1, new InspectionDecisionRequest(
                    "PENDING_APPROVAL", true, true, "", "เอกสารและคุณสมบัติครบถ้วน", 2001
            ));
            assertEquals("PENDING_APPROVAL", res.application().getCurrentStatus());
            assertEquals("PASSED", res.inspectionRecord().getInspectionResult());
            assertEquals("ACCEPTED", res.assignment().getAssignmentStatus());

            assertRejected(HttpStatus.BAD_REQUEST, "ผลการพิจารณาไม่ถูกต้อง",
                    () -> controller.submitDecision(1, new InspectionDecisionRequest("INVALID", true, true, "", "ok", 2001)));
        }
    }

    /* ================================ U7 ================================ */
    @Nested @Order(7) @TestMethodOrder(MethodOrderer.DisplayName.class)
    @DisplayName("U7 Request Revision from Applicant")
    class U7 {
        @Test @DisplayName("Sends back as NEED_REVISION with requested docs and requires remark")
        void requestsRevisionAndRequiresRemark() {
            appRows.add(sampleApp(1, "UNDER_REVIEW"));
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณาระบุเหตุผล",
                    () -> controller.submitDecision(1, new InspectionDecisionRequest("NEED_REVISION", false, true, "", "", 2001)));

            controller.assignTask(1, new AssignTaskRequest(2001, "นายสมชาย ตรวจดี", "NORMAL", 9001));
            InspectionDetailResponse res = controller.submitDecision(1, new InspectionDecisionRequest(
                    "NEED_REVISION", false, true, "ภาพถ่ายเมล็ดคมชัด", "กรุณาอัปโหลดภาพถ่ายเมล็ดใหม่", 2001
            ));
            assertEquals("NEED_REVISION", res.application().getCurrentStatus());
            assertEquals("NEED_REVISION", res.inspectionRecord().getInspectionResult());
            assertEquals("ภาพถ่ายเมล็ดคมชัด", res.inspectionRecord().getAdditionalDocRequest());
            assertEquals("COMPLETED", res.assignment().getAssignmentStatus());
        }
    }

    /* ================================ U8 ================================ */
    @Nested @Order(8) @TestMethodOrder(MethodOrderer.DisplayName.class)
    @DisplayName("U8 Approve Application")
    class U8 {
        @Test @DisplayName("Approves application to APPROVED with ApprovalDecision and ApprovedAt")
        void approvesApplicationAndSavesDecision() {
            appRows.add(sampleApp(1, "PENDING_APPROVAL"));
            controller.assignTask(1, new AssignTaskRequest(2003, "ดร.ปิยะ อนุมัติสิทธิ์", "HIGH", 9001));

            InspectionDetailResponse res = controller.submitDecision(1, new InspectionDecisionRequest(
                    "APPROVED", true, true, "", "ผ่านเกณฑ์ครบถ้วน อนุมัติขึ้นทะเบียน", 2003
            ));
            assertEquals("APPROVED", res.application().getCurrentStatus());
            assertNotNull(res.application().getApprovedAt());
            assertEquals("APPROVED", res.approvalDecision().getDecision());
            assertEquals("COMPLETED", res.assignment().getAssignmentStatus());
        }

        @Test @DisplayName("Rejects duplicate decision after application is closed")
        void rejectsDuplicateDecisionAfterApproval() {
            appRows.add(sampleApp(1, "APPROVED"));
            assertRejected(HttpStatus.BAD_REQUEST, "ปิดการพิจารณาแล้ว",
                    () -> controller.submitDecision(1, new InspectionDecisionRequest("APPROVED", true, true, "", "ซ้ำ", 2003)));
        }
    }

    /* ================================ U9 ================================ */
    @Nested @Order(9) @TestMethodOrder(MethodOrderer.DisplayName.class)
    @DisplayName("U9 Reject Application")
    class U9 {
        @Test @DisplayName("Rejects application to REJECTED with ApprovalDecision")
        void rejectsApplicationWithReason() {
            appRows.add(sampleApp(1, "UNDER_REVIEW"));
            controller.assignTask(1, new AssignTaskRequest(2003, "ดร.ปิยะ อนุมัติสิทธิ์", "NORMAL", 9001));

            InspectionDetailResponse res = controller.submitDecision(1, new InspectionDecisionRequest(
                    "REJECTED", false, false, "", "พันธุ์พืชซ้ำซ้อนกับพันธุ์ที่มีอยู่แล้ว", 2003
            ));
            assertEquals("REJECTED", res.application().getCurrentStatus());
            assertEquals("FAILED", res.inspectionRecord().getInspectionResult());
            assertEquals("REJECTED", res.approvalDecision().getDecision());
            assertEquals("COMPLETED", res.assignment().getAssignmentStatus());
        }

        @Test @DisplayName("Requires reason when rejecting application")
        void requiresReasonWhenRejectingApplication() {
            appRows.add(sampleApp(1, "UNDER_REVIEW"));
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณาระบุเหตุผล",
                    () -> controller.submitDecision(1, new InspectionDecisionRequest("REJECTED", false, false, "", "", 2003)));
        }
    }

    /* ================================ U10 ================================ */
    @Nested @Order(10) @TestMethodOrder(MethodOrderer.DisplayName.class)
    @DisplayName("U10 View Inspection Audit Log and Status History")
    class U10 {
        @Test @DisplayName("Tracks complete StatusLogs, InspectionRecord, and ApprovalDecision trail")
        void tracksFullInspectionAndApprovalAuditTrail() {
            appRows.add(sampleApp(1, "SUBMITTED"));
            controller.startReview(1);
            controller.submitDecision(1, new InspectionDecisionRequest(
                    "PENDING_APPROVAL", true, true, "", "ผ่านตรวจเอกสาร", 2001
            ));
            controller.submitDecision(1, new InspectionDecisionRequest(
                    "APPROVED", true, true, "", "อนุมัติขึ้นทะเบียนเรียบร้อย", 2003
            ));

            InspectionDetailResponse detail = controller.getDetail(1);
            List<String> statuses = detail.application().getStatusLogs().stream()
                    .map(ApplicationStatusLog::getToStatus).toList();
            assertEquals(List.of("SUBMITTED", "UNDER_REVIEW", "PENDING_APPROVAL", "APPROVED"), statuses);
            assertEquals(2, recordRows.size());
            assertEquals("APPROVED", detail.approvalDecision().getDecision());
        }
    }
}
