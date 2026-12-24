package th.ac.ipm.inspection.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.application.model.ApplicationDocumentItem;
import th.ac.ipm.application.model.ApplicationEntity;
import th.ac.ipm.application.model.ApplicationStatusLog;
import th.ac.ipm.application.repository.ApplicationRepository;
import th.ac.ipm.application.service.SequenceGeneratorService;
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

/** Business logic & state transitions for System 4 (Inspection & Approval). */
@Service
public class InspectionService {
    private static final List<String> EXCLUDED_QUEUE_STATUSES = List.of("DRAFT", "CANCELLED");
    private static final Set<String> INSPECTABLE_STATUSES = Set.of(
            "SUBMITTED", "RESUBMITTED", "UNDER_REVIEW", "PENDING_APPROVAL"
    );
    private static final Set<String> STARTABLE_STATUSES = Set.of("SUBMITTED", "RESUBMITTED");
    private static final Set<String> VALID_PRIORITIES = Set.of("HIGH", "NORMAL", "LOW");
    private static final Set<String> VALID_DOC_STATUSES = Set.of("PENDING", "PASSED", "VERIFIED", "REJECTED");
    private static final Set<String> VALID_ACTIONS = Set.of(
            "NEED_REVISION", "PENDING_APPROVAL", "APPROVED", "REJECTED"
    );
    private static final int DEFAULT_ADMIN_ID = 9001;
    private static final int DEFAULT_OFFICER_ID = 2001;

    private final ApplicationRepository applicationRepository;
    private final TaskAssignmentRepository assignmentRepository;
    private final InspectionRecordRepository recordRepository;
    private final ApprovalDecisionRepository decisionRepository;
    private final DocumentRejectTypeRepository rejectTypeRepository;
    private final SequenceGeneratorService sequences;

    public InspectionService(
            ApplicationRepository applicationRepository,
            TaskAssignmentRepository assignmentRepository,
            InspectionRecordRepository recordRepository,
            ApprovalDecisionRepository decisionRepository,
            DocumentRejectTypeRepository rejectTypeRepository,
            SequenceGeneratorService sequences
    ) {
        this.applicationRepository = applicationRepository;
        this.assignmentRepository = assignmentRepository;
        this.recordRepository = recordRepository;
        this.decisionRepository = decisionRepository;
        this.rejectTypeRepository = rejectTypeRepository;
        this.sequences = sequences;
    }

    public List<InspectionQueueItemResponse> listQueue() {
        List<ApplicationEntity> apps = applicationRepository.findByCurrentStatusNotInOrderByUpdatedAtDesc(EXCLUDED_QUEUE_STATUSES);
        Map<Integer, TaskAssignmentEntity> assignmentsByApp = assignmentRepository.findAll().stream()
                .collect(Collectors.toMap(TaskAssignmentEntity::getApplicationId, Function.identity(), (a, b) -> b));
        Map<Integer, InspectionRecordEntity> recordsByApp = recordRepository.findAllByOrderByInspectedAtDesc().stream()
                .collect(Collectors.toMap(InspectionRecordEntity::getApplicationId, Function.identity(), (first, dup) -> first));
        Map<Integer, ApprovalDecisionEntity> decisionsByApp = decisionRepository.findAll().stream()
                .collect(Collectors.toMap(ApprovalDecisionEntity::getApplicationId, Function.identity(), (a, b) -> b));

        return apps.stream()
                .map(app -> new InspectionQueueItemResponse(
                        app,
                        assignmentsByApp.get(app.getApplicationId()),
                        recordsByApp.get(app.getApplicationId()),
                        decisionsByApp.get(app.getApplicationId())
                ))
                .toList();
    }

    public InspectionDetailResponse getDetail(Integer applicationId) {
        ApplicationEntity app = findApplication(applicationId);
        return buildDetailResponse(app);
    }

    public List<DocumentRejectTypeEntity> listRejectTypes() {
        return rejectTypeRepository.findByIsActiveTrueOrderByRejectionTypeIdAsc();
    }

    public TaskAssignmentEntity assignTask(Integer applicationId, AssignTaskRequest req) {
        ApplicationEntity app = findApplication(applicationId);
        ensureInspectable(app, "ไม่สามารถมอบหมายงานสำหรับคำขอในสถานะนี้ได้");

        String priority = safe(req.priorityLevel()).isEmpty() ? "NORMAL" : req.priorityLevel().trim().toUpperCase();
        if (!VALID_PRIORITIES.contains(priority)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ระดับความเร่งด่วนไม่ถูกต้อง");
        }

        Instant now = Instant.now();
        TaskAssignmentEntity assignment = assignmentRepository.findByApplicationId(applicationId)
                .orElseGet(() -> {
                    TaskAssignmentEntity created = new TaskAssignmentEntity();
                    created.setAssignmentId(sequences.nextSequence("assignment_id"));
                    created.setApplicationId(applicationId);
                    return created;
                });

        assignment.setAssignedOfficerId(req.assignedOfficerId());
        assignment.setAssignedOfficerName(safe(req.assignedOfficerName()));
        assignment.setAssignedByAdminId(req.assignedByAdminId() != null ? req.assignedByAdminId() : DEFAULT_ADMIN_ID);
        assignment.setPriorityLevel(priority);
        assignment.setAssignmentStatus("ASSIGNED");
        assignment.setAssignedAt(now);
        assignment.setAcceptedAt(null);
        return assignmentRepository.save(assignment);
    }

    public InspectionDetailResponse startReview(Integer applicationId) {
        ApplicationEntity app = findApplication(applicationId);
        ensureInspectable(app, "ไม่สามารถรับเรื่องตรวจสอบคำขอในสถานะนี้ได้");

        Instant now = Instant.now();
        String prevStatus = app.getCurrentStatus();
        if (STARTABLE_STATUSES.contains(prevStatus)) {
            app.setCurrentStatus("UNDER_REVIEW");
            app.setUpdatedAt(now);
            appendStatusLog(app, prevStatus, "UNDER_REVIEW", resolveOfficerId(applicationId, null),
                    "เจ้าหน้าที่รับเรื่องและเริ่มดำเนินการตรวจสอบคำขอ", now);
            applicationRepository.save(app);
        }

        assignmentRepository.findByApplicationId(applicationId).ifPresent(assignment -> {
            if ("ASSIGNED".equals(assignment.getAssignmentStatus())
                    || ("RESUBMITTED".equals(prevStatus) && "COMPLETED".equals(assignment.getAssignmentStatus()))) {
                assignment.setAssignmentStatus("ACCEPTED");
                assignment.setAcceptedAt(now);
                assignmentRepository.save(assignment);
            }
        });

        return buildDetailResponse(app);
    }

    public ApplicationDocumentItem verifyDocument(Integer applicationId, Integer documentId, VerifyDocumentRequest req) {
        ApplicationEntity app = findApplication(applicationId);
        ensureInspectable(app, "ไม่สามารถแก้ไขผลตรวจเอกสารของคำขอที่ปิดการพิจารณาแล้วได้");

        String verifyStatus = req.verifyStatus().trim().toUpperCase();
        if (!VALID_DOC_STATUSES.contains(verifyStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "สถานะการตรวจเอกสารไม่ถูกต้อง");
        }

        String remark = safe(req.officerRemark());
        if ("REJECTED".equals(verifyStatus) && remark.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "กรุณาระบุหมายเหตุเมื่อเอกสารไม่ผ่านการตรวจสอบ");
        }

        Integer rejectTypeId = null;
        if ("REJECTED".equals(verifyStatus) && req.rejectionTypeId() != null) {
            rejectTypeRepository.findByRejectionTypeId(req.rejectionTypeId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "ไม่พบประเภทเหตุผลที่ระบุ"));
            rejectTypeId = req.rejectionTypeId();
        }

        List<ApplicationDocumentItem> docs = app.getDocuments();
        if (docs == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "ไม่พบไฟล์เอกสารที่ระบุ");
        }

        ApplicationDocumentItem target = docs.stream()
                .filter(d -> documentId.equals(d.getDocumentId()))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "ไม่พบไฟล์เอกสารที่ระบุ"));

        target.setVerifyStatus(verifyStatus);
        target.setOfficerRemark(remark);
        target.setRejectionTypeId(rejectTypeId);
        app.setUpdatedAt(Instant.now());
        applicationRepository.save(app);
        return target;
    }

    public InspectionDetailResponse submitDecision(Integer applicationId, InspectionDecisionRequest req) {
        ApplicationEntity app = findApplication(applicationId);
        ensureInspectable(app, "คำขอนี้ปิดการพิจารณาแล้ว ไม่สามารถบันทึกคำตัดสินซ้ำได้");

        String action = req.action().trim().toUpperCase();
        if (!VALID_ACTIONS.contains(action)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ผลการพิจารณาไม่ถูกต้อง");
        }

        String remark = safe(req.remark());
        if (("NEED_REVISION".equals(action) || "REJECTED".equals(action)) && remark.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "กรุณาระบุเหตุผลหรือหมายเหตุแจ้งผู้ยื่นคำขอ");
        }

        Instant now = Instant.now();
        String prevStatus = app.getCurrentStatus();
        int officerId = resolveOfficerId(applicationId, req.officerId());

        app.setCurrentStatus(action);
        app.setUpdatedAt(now);
        if ("APPROVED".equals(action)) {
            app.setApprovedAt(now);
        }
        String logRemark = remark.isEmpty() ? "บันทึกผลการพิจารณาเป็น " + action : remark;
        appendStatusLog(app, prevStatus, action, officerId, logRemark, now);
        applicationRepository.save(app);

        InspectionRecordEntity record = new InspectionRecordEntity();
        record.setInspectionId(sequences.nextSequence("inspection_id"));
        record.setApplicationId(applicationId);
        record.setOfficerId(officerId);
        record.setIsDocumentComplete(req.isDocumentComplete() != null ? req.isDocumentComplete() : Boolean.TRUE);
        record.setIsQualificationPassed(req.isQualificationPassed() != null ? req.isQualificationPassed() : Boolean.TRUE);
        record.setInspectionResult(mapInspectionResult(action));
        record.setAdditionalDocRequest(safe(req.additionalDocRequest()));
        record.setOfficerComment(logRemark);
        record.setInspectedAt(now);
        recordRepository.save(record);

        if ("APPROVED".equals(action) || "REJECTED".equals(action)) {
            ApprovalDecisionEntity decision = decisionRepository.findByApplicationId(applicationId)
                    .orElseGet(() -> {
                        ApprovalDecisionEntity created = new ApprovalDecisionEntity();
                        created.setApprovalId(sequences.nextSequence("approval_id"));
                        created.setApplicationId(applicationId);
                        return created;
                    });
            decision.setOfficerId(officerId);
            decision.setDecision(action);
            decision.setDecisionReason(logRemark);
            decision.setDecidedAt(now);
            decisionRepository.save(decision);
        }

        assignmentRepository.findByApplicationId(applicationId).ifPresent(assignment -> {
            assignment.setAssignmentStatus("PENDING_APPROVAL".equals(action) ? "ACCEPTED" : "COMPLETED");
            if (assignment.getAcceptedAt() == null) {
                assignment.setAcceptedAt(now);
            }
            assignmentRepository.save(assignment);
        });

        return buildDetailResponse(app);
    }

    private ApplicationEntity findApplication(Integer applicationId) {
        return applicationRepository.findByApplicationId(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "ไม่พบข้อมูลใบคำขอที่ระบุ"));
    }

    private void ensureInspectable(ApplicationEntity app, String errorMessage) {
        if (!INSPECTABLE_STATUSES.contains(app.getCurrentStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, errorMessage);
        }
    }

    private InspectionDetailResponse buildDetailResponse(ApplicationEntity app) {
        Integer id = app.getApplicationId();
        return new InspectionDetailResponse(
                app,
                assignmentRepository.findByApplicationId(id).orElse(null),
                recordRepository.findFirstByApplicationIdOrderByInspectedAtDesc(id).orElse(null),
                decisionRepository.findByApplicationId(id).orElse(null)
        );
    }

    private int resolveOfficerId(Integer applicationId, Integer explicitOfficerId) {
        if (explicitOfficerId != null) return explicitOfficerId;
        return assignmentRepository.findByApplicationId(applicationId)
                .map(TaskAssignmentEntity::getAssignedOfficerId)
                .orElse(DEFAULT_OFFICER_ID);
    }

    private void appendStatusLog(ApplicationEntity app, String fromStatus, String toStatus,
                                 int userId, String remark, Instant now) {
        List<ApplicationStatusLog> logs = app.getStatusLogs() != null
                ? new ArrayList<>(app.getStatusLogs())
                : new ArrayList<>();
        logs.add(new ApplicationStatusLog(
                sequences.nextSequence("log_id"),
                app.getApplicationId(),
                fromStatus,
                toStatus,
                userId,
                remark,
                now
        ));
        app.setStatusLogs(logs);
    }

    private static String mapInspectionResult(String action) {
        if ("NEED_REVISION".equals(action)) return "NEED_REVISION";
        if ("REJECTED".equals(action)) return "FAILED";
        return "PASSED";
    }

    private static String safe(String s) {
        return s != null ? s.trim() : "";
    }
}
