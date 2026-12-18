package th.ac.ipm.inspection.dto;

import th.ac.ipm.application.model.ApplicationEntity;
import th.ac.ipm.inspection.model.ApprovalDecisionEntity;
import th.ac.ipm.inspection.model.InspectionRecordEntity;
import th.ac.ipm.inspection.model.TaskAssignmentEntity;

public record InspectionDetailResponse(
        ApplicationEntity application,
        TaskAssignmentEntity assignment,
        InspectionRecordEntity inspectionRecord,
        ApprovalDecisionEntity approvalDecision
) {}
