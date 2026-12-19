package th.ac.ipm.notification.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import th.ac.ipm.notification.dto.EmailSendResult;
import th.ac.ipm.notification.dto.TestEmailRequest;
import th.ac.ipm.notification.service.EmailSender;

@RestController
@RequestMapping("/api/notifications/email")
public class NotificationEmailController {

    private final EmailSender emailSender;

    public NotificationEmailController(EmailSender emailSender) {
        this.emailSender = emailSender;
    }

    @PostMapping("/test")
    public ResponseEntity<EmailSendResult> sendTestEmail(
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @Valid @RequestBody TestEmailRequest request
    ) {
        if (role != null && !role.isBlank() && !"Admin".equalsIgnoreCase(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(EmailSendResult.fail("อนุญาตเฉพาะผู้ดูแลระบบ (Admin) เท่านั้น"));
        }

        String subject = "ทดสอบการส่งอีเมล — ระบบสารสนเทศสิทธิพันธุ์พืช";
        String htmlBody = """
                <div style="font-family: Sarabun, sans-serif; color: #0D3243; padding: 16px;">
                  <h2>ทดสอบระบบแจ้งเตือนทางอีเมล</h2>
                  <p>ข้อความนี้ส่งจากระบบสารสนเทศสิทธิพันธุ์พืช (โมดูล U9) เพื่อยืนยันว่าระบบสามารถส่งอีเมลภาษาไทยได้ถูกต้อง</p>
                </div>
                """;

        EmailSendResult result = emailSender.send(request.to(), subject, htmlBody);
        if (!result.success()) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(result);
        }
        return ResponseEntity.ok(result);
    }
}
