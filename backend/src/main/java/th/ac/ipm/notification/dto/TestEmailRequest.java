package th.ac.ipm.notification.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record TestEmailRequest(
        @NotBlank(message = "กรุณาระบุอีเมลผู้รับ")
        @Email(message = "รูปแบบอีเมลไม่ถูกต้อง")
        String to
) {
}
