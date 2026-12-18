import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.application.model.ApplicationDocumentItem;
import th.ac.ipm.application.model.ApplicationEntity;
import th.ac.ipm.application.model.ApplicationStatusLog;
import th.ac.ipm.application.repository.ApplicationRepository;
import th.ac.ipm.application.service.SequenceGeneratorService;
import th.ac.ipm.inspection.dto.AssignTaskRequest;
import th.ac.ipm.inspection.dto.InspectionDecisionRequest;
import th.ac.ipm.inspection.dto.InspectionDetailResponse;
import th.ac.ipm.inspection.dto.VerifyDocumentRequest;
import th.ac.ipm.inspection.model.ApprovalDecisionEntity;
import th.ac.ipm.inspection.model.InspectionRecordEntity;
import th.ac.ipm.inspection.model.TaskAssignmentEntity;
import th.ac.ipm.inspection.repository.ApprovalDecisionRepository;
import th.ac.ipm.inspection.repository.DocumentRejectTypeRepository;
import th.ac.ipm.inspection.repository.InspectionRecordRepository;
import th.ac.ipm.inspection.repository.TaskAssignmentRepository;
import th.ac.ipm.inspection.service.InspectionService;

class ApplicationInspectionApprovalTest {
    private ApplicationRepository applicationRepository;
    private TaskAssignmentRepository assignmentRepository;
    private InspectionRecordRepository recordRepository;
    private ApprovalDecisionRepository decisionRepository;
    private DocumentRejectTypeRepository rejectTypeRepository;
    private SequenceGeneratorService sequences;
    private InspectionService service;

    @BeforeEach
    void setUp() {
        applicationRepository = mock(ApplicationRepository.class);
        assignmentRepository = mock(TaskAssignmentRepository.class);
        recordRepository = mock(InspectionRecordRepository.class);
        decisionRepository = mock(ApprovalDecisionRepository.class);
        rejectTypeRepository = mock(DocumentRejectTypeRepository.class);
        sequences = mock(SequenceGeneratorService.class);
        service = new InspectionService(
                applicationRepository,
                assignmentRepository,
                recordRepository,
                decisionRepository,
                rejectTypeRepository,
                sequences
        );

        AtomicInteger seq = new AtomicInteger(500);
        when(sequences.nextSequence(anyString())).thenAnswer(call -> seq.incrementAndGet());
        when(applicationRepository.save(any(ApplicationEntity.class))).thenAnswer(call -> call.getArgument(0));
        when(assignmentRepository.save(any(TaskAssignmentEntity.class))).thenAnswer(call -> call.getArgument(0));
        when(recordRepository.save(any(InspectionRecordEntity.class))).thenAnswer(call -> call.getArgument(0));
        when(decisionRepository.save(any(ApprovalDecisionEntity.class))).thenAnswer(call -> call.getArgument(0));
    }

    private ApplicationEntity sampleApp(int id, String status) {
        ApplicationEntity app = new ApplicationEntity();
        app.setApplicationId(id);
        app.setApplicationNo("APP-2569-000" + id);
        app.setApplicantId(1001);
        app.setCurrentStatus(status);
        app.setDocuments(List.of(new ApplicationDocumentItem(
                10, id, "photo.jpg", "/api/applications/files/photo.jpg",
                "ภาพถ่ายพันธุ์พืช", "PENDING", "", Instant.now()
        )));
        app.setStatusLogs(List.of(new ApplicationStatusLog(
                1, id, "DRAFT", status, 1001, "ยื่นคำขอ", Instant.now()
        )));
        return app;
    }

    @Test
    @DisplayName("TC-01 มอบหมายงานตรวจสอบและกำหนดระดับความด่วน (U2)")
    void assignsTaskWithOfficerAndPriority() {
        when(applicationRepository.findByApplicationId(1)).thenReturn(Optional.of(sampleApp(1, "SUBMITTED")));
        when(assignmentRepository.findByApplicationId(1)).thenReturn(Optional.empty());

        TaskAssignmentEntity result = service.assignTask(1, new AssignTaskRequest(
                2001, "นายสมชาย ตรวจดี", "HIGH", 9001
        ));

        assertEquals(2001, result.getAssignedOfficerId());
        assertEquals("HIGH", result.getPriorityLevel());
        assertEquals("ASSIGNED", result.getAssignmentStatus());
        verify(assignmentRepository).save(same(result));
    }

    @Test
    @DisplayName("TC-02 รับเรื่องเข้าสู่การตรวจสอบเป็น UNDER_REVIEW และ ACCEPTED (U3)")
    void startsReviewAndUpdatesStatus() {
        ApplicationEntity app = sampleApp(1, "SUBMITTED");
        TaskAssignmentEntity assignment = new TaskAssignmentEntity();
        assignment.setApplicationId(1);
        assignment.setAssignedOfficerId(2001);
        assignment.setAssignmentStatus("ASSIGNED");

        when(applicationRepository.findByApplicationId(1)).thenReturn(Optional.of(app));
        when(assignmentRepository.findByApplicationId(1)).thenReturn(Optional.of(assignment));

        InspectionDetailResponse detail = service.startReview(1);

        assertEquals("UNDER_REVIEW", detail.application().getCurrentStatus());
        assertEquals("ACCEPTED", assignment.getAssignmentStatus());
        assertNotNull(assignment.getAcceptedAt());
    }

    @Test
    @DisplayName("TC-03 ปฏิเสธผลตรวจเอกสาร REJECTED เมื่อไม่ระบุหมายเหตุ (U5)")
    void rejectsDocumentVerificationWithoutRemark() {
        when(applicationRepository.findByApplicationId(1)).thenReturn(Optional.of(sampleApp(1, "UNDER_REVIEW")));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.verifyDocument(1, 10, new VerifyDocumentRequest("REJECTED", 2, "")));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(applicationRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC-04 ส่งกลับคำขอให้ผู้ยื่นแก้ไขเป็น NEED_REVISION (U7)")
    void requestsRevisionWithComment() {
        ApplicationEntity app = sampleApp(1, "UNDER_REVIEW");
        when(applicationRepository.findByApplicationId(1)).thenReturn(Optional.of(app));
        when(assignmentRepository.findByApplicationId(1)).thenReturn(Optional.empty());

        InspectionDetailResponse detail = service.submitDecision(1, new InspectionDecisionRequest(
                "NEED_REVISION", false, true, "แนบภาพถ่ายเมล็ดเพิ่ม", "ภาพถ่ายยังไม่ชัดเจน", 2001
        ));

        assertEquals("NEED_REVISION", detail.application().getCurrentStatus());
        verify(recordRepository).save(argThat(r ->
                "NEED_REVISION".equals(r.getInspectionResult()) && !r.getIsDocumentComplete()
        ));
    }

    @Test
    @DisplayName("TC-05 อนุมัติคำขอเป็น APPROVED พร้อมบันทึก ApprovalDecision และปิดงาน COMPLETED (U8)")
    void approvesApplicationAndCompletesAssignment() {
        ApplicationEntity app = sampleApp(1, "PENDING_APPROVAL");
        TaskAssignmentEntity assignment = new TaskAssignmentEntity();
        assignment.setApplicationId(1);
        assignment.setAssignedOfficerId(2003);
        assignment.setAssignmentStatus("ACCEPTED");

        when(applicationRepository.findByApplicationId(1)).thenReturn(Optional.of(app));
        when(assignmentRepository.findByApplicationId(1)).thenReturn(Optional.of(assignment));
        when(decisionRepository.findByApplicationId(1)).thenReturn(Optional.empty());

        InspectionDetailResponse detail = service.submitDecision(1, new InspectionDecisionRequest(
                "APPROVED", true, true, "", "เอกสารและคุณสมบัติผ่านเกณฑ์ อนุมัติคำขอ", 2003
        ));

        assertEquals("APPROVED", detail.application().getCurrentStatus());
        assertNotNull(detail.application().getApprovedAt());
        assertEquals("COMPLETED", assignment.getAssignmentStatus());
        verify(decisionRepository).save(argThat(d -> "APPROVED".equals(d.getDecision())));
    }
}
