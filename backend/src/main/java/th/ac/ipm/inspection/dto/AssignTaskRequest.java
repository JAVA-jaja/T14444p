package th.ac.ipm.inspection.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

public record AssignTaskRequest(
        @NotNull(message = "กรุณาเลือกเจ้าหน้าที่ผู้ตรวจสอบ")
        @JsonProperty("AssignedOfficer_Id")
        Integer assignedOfficerId,

        @JsonProperty("AssignedOfficerName")
        String assignedOfficerName,

        @JsonProperty("PriorityLevel")
        String priorityLevel,

        @JsonProperty("AssignedByAdmin_Id")
        Integer assignedByAdminId
) {}
