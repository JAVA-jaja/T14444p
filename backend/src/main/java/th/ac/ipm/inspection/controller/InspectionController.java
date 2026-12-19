package th.ac.ipm.inspection.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import th.ac.ipm.application.model.ApplicationDocumentItem;
import th.ac.ipm.inspection.dto.AssignTaskRequest;
import th.ac.ipm.inspection.dto.InspectionDecisionRequest;
import th.ac.ipm.inspection.dto.InspectionDetailResponse;
import th.ac.ipm.inspection.dto.InspectionQueueItemResponse;
import th.ac.ipm.inspection.dto.VerifyDocumentRequest;
import th.ac.ipm.inspection.model.DocumentRejectTypeEntity;
import th.ac.ipm.inspection.model.TaskAssignmentEntity;
import th.ac.ipm.inspection.service.InspectionService;

@RestController
@RequestMapping("/api/inspections")
public class InspectionController {
    private final InspectionService inspectionService;

    public InspectionController(InspectionService inspectionService) {
        this.inspectionService = inspectionService;
    }

    @GetMapping("/queue")
    public List<InspectionQueueItemResponse> listQueue() {
        return inspectionService.listQueue();
    }

    @GetMapping("/reject-types")
    public List<DocumentRejectTypeEntity> listRejectTypes() {
        return inspectionService.listRejectTypes();
    }

    @GetMapping("/{id}")
    public InspectionDetailResponse getDetail(@PathVariable Integer id) {
        return inspectionService.getDetail(id);
    }

    @PostMapping("/{id}/assign")
    public TaskAssignmentEntity assignTask(@PathVariable Integer id, @Valid @RequestBody AssignTaskRequest request) {
        return inspectionService.assignTask(id, request);
    }

    @PostMapping("/{id}/start-review")
    public InspectionDetailResponse startReview(@PathVariable Integer id) {
        return inspectionService.startReview(id);
    }

    @PutMapping("/{id}/documents/{docId}")
    public ApplicationDocumentItem verifyDocument(
            @PathVariable Integer id,
            @PathVariable Integer docId,
            @Valid @RequestBody VerifyDocumentRequest request
    ) {
        return inspectionService.verifyDocument(id, docId, request);
    }

    @PostMapping("/{id}/decision")
    public InspectionDetailResponse submitDecision(
            @PathVariable Integer id,
            @Valid @RequestBody InspectionDecisionRequest request
    ) {
        return inspectionService.submitDecision(id, request);
    }
}
