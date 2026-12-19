package th.ac.ipm.inspection.dto;

import jakarta.validation.constraints.NotBlank;

public record InspectionDecisionRequest(
        @NotBlank(message = "กรุณาระบุผลการพิจารณา")
        String action,

        Boolean isDocumentComplete,
        Boolean isQualificationPassed,
        String additionalDocRequest,
        String remark,
        Integer officerId
) {}
