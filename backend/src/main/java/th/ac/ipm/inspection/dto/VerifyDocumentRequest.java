package th.ac.ipm.inspection.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

public record VerifyDocumentRequest(
        @NotBlank(message = "กรุณาระบุผลการตรวจสอบเอกสาร")
        @JsonProperty("VerifyStatus")
        String verifyStatus,

        @JsonProperty("RejectionType_Id")
        Integer rejectionTypeId,

        @JsonProperty("OfficerRemark")
        String officerRemark
) {}
