package th.ac.ipm.notification.service;

import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import th.ac.ipm.notification.dto.EmailSendResult;

@Service
public class EmailSender {

    private final JavaMailSender mailSender;
    private final String fromAddress;

    public EmailSender(
            JavaMailSender mailSender,
            @Value("${app.mail.from:no-reply@plantrights.local}") String fromAddress
    ) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    public EmailSendResult send(String to, String subject, String htmlBody) {
        if (to == null || to.isBlank()) {
            return EmailSendResult.fail("ไม่พบอีเมลผู้รับ");
        }
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(to.trim());
            helper.setSubject(subject != null ? subject : "");
            helper.setText(htmlBody != null ? htmlBody : "", true);

            mailSender.send(mimeMessage);
            return EmailSendResult.ok("ส่งอีเมลไปยัง " + to.trim() + " สำเร็จ");
        } catch (Exception ex) {
            return EmailSendResult.fail(ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName());
        }
    }
}
