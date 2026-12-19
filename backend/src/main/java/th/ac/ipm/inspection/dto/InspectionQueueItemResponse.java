package th.ac.ipm.inspection.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import th.ac.ipm.application.model.ApplicationEntity;
import th.ac.ipm.inspection.model.ApprovalDecisionEntity;
import th.ac.ipm.inspection.model.InspectionRecordEntity;
import th.ac.ipm.inspection.model.TaskAssignmentEntity;

public record InspectionQueueItemResponse(
        @JsonUnwrapped
        ApplicationEntity application,

        @JsonProperty("TaskAssignment")
        TaskAssignmentEntity taskAssignment,

        @JsonProperty("InspectionRecord")
        InspectionRecordEntity inspectionRecord,

        @JsonProperty("ApprovalDecision")
        ApprovalDecisionEntity approvalDecision
) {}
