package th.ac.ipm.auth.certificate.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;

public record RenewalDecisionRequest(
        @NotBlank(message = "กรุณาระบุผลการพิจารณา")
        String decision,
        LocalDate expiryDate,
        String reason
) {
}
