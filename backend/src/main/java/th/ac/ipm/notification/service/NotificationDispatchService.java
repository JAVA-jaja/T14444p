package th.ac.ipm.notification.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import th.ac.ipm.notification.config.NotificationConfig;
import th.ac.ipm.notification.config.NotificationConfig.UserContact;
import th.ac.ipm.notification.dto.EmailSendResult;
import th.ac.ipm.notification.model.DeliveryLogEntity;
import th.ac.ipm.notification.model.NotificationEntity;
import th.ac.ipm.notification.model.NotificationPreferenceEntity;
import th.ac.ipm.notification.repository.DeliveryLogRepository;
import th.ac.ipm.notification.repository.NotificationPreferenceRepository;
import th.ac.ipm.notification.repository.NotificationRepository;

@Service
public class NotificationDispatchService {

    private static final Logger log = LoggerFactory.getLogger(NotificationDispatchService.class);

    private final NotificationRepository notificationRepository;
    private final NotificationPreferenceRepository preferenceRepository;
    private final DeliveryLogRepository deliveryLogRepository;
    private final EmailSender emailSender;

    @Value("${notifications.email.max-attempts:3}")
    private int maxAttempts;

    @Value("${notifications.email.retry-delay-seconds:300}")
    private long retryDelaySeconds;

    public NotificationDispatchService(
            NotificationRepository notificationRepository,
            NotificationPreferenceRepository preferenceRepository,
            DeliveryLogRepository deliveryLogRepository,
            EmailSender emailSender
    ) {
        this.notificationRepository = notificationRepository;
        this.preferenceRepository = preferenceRepository;
        this.deliveryLogRepository = deliveryLogRepository;
        this.emailSender = emailSender;
    }

    public Map<String, Object> dispatch(String eventId, String recipientId, String type, Map<String, String> templateData) {
        // 1. ตรวจซ้ำ (eventId, recipientId)
        if (notificationRepository.findByEventIdAndRecipientId(eventId, recipientId).isPresent()) {
            log.info("Duplicate notification skipped for eventId={}, recipientId={}", eventId, recipientId);
            return Map.of("ok", true, "duplicate", true, "message", "แจ้งเตือนซ้ำ: ข้ามการสร้าง");
        }

        // 2. อ่าน preference และตรวจประเภทสำคัญ
        boolean critical = NotificationConfig.isCritical(type);
        NotificationPreferenceEntity pref = preferenceRepository.findByUserIdAndType(recipientId, type)
                .orElseGet(() -> new NotificationPreferenceEntity(recipientId, type, true, true));

        boolean sendWeb = critical || pref.isWebEnabled();
        boolean sendEmail = critical || pref.isEmailEnabled();

        // 3. ถ้าปิดทุกช่องทางและไม่สำคัญ -> SKIPPED
        if (!sendWeb && !sendEmail) {
            saveLog(null, recipientId, null, null, null, "WEB", "SKIPPED", 0, null, "ผู้ใช้ปิดการแจ้งเตือนทุกช่องทาง");
            saveLog(null, recipientId, null, null, null, "EMAIL", "SKIPPED", 0, null, "ผู้ใช้ปิดการแจ้งเตือนทุกช่องทาง");
            return Map.of("ok", true, "skipped", true, "reason", "ผู้ใช้ปิดการแจ้งเตือนทุกช่องทาง");
        }

        // 4. เติมข้อความจากเทมเพลตพร้อมข้อความสำรอง
        String title = renderTemplate(type, templateData, true);
        String body = renderTemplate(type, templateData, false);

        List<String> channelsDelivered = new ArrayList<>();
        NotificationEntity entity = new NotificationEntity();
        entity.setEventId(eventId);
        entity.setRecipientId(recipientId);
        entity.setType(type);
        entity.setTitle(title);
        entity.setBody(body);
        entity.setChannelsDelivered(channelsDelivered);
        entity.setCreatedAt(Instant.now());

        // 5. ช่องทางเว็บ
        if (sendWeb) {
            channelsDelivered.add("WEB");
            entity = notificationRepository.save(entity);
            saveLog(entity.getId(), recipientId, null, title, body, "WEB", "SENT", 1, null, null);
        } else {
            entity = notificationRepository.save(entity);
            saveLog(entity.getId(), recipientId, null, title, body, "WEB", "SKIPPED", 0, null, "ผู้ใช้ปิดการแจ้งเตือนบนเว็บ");
        }

        // 6. ช่องทางอีเมล
        if (sendEmail) {
            UserContact contact = NotificationConfig.SAMPLE_USERS.get(recipientId);
            if (contact == null || contact.email() == null || contact.email().isBlank() || !contact.emailVerified()) {
                String reason = (contact == null || contact.email() == null || contact.email().isBlank())
                        ? "ไม่มีอีเมลของผู้รับ"
                        : "อีเมลยังไม่ได้รับการยืนยัน (emailVerified=false)";
                saveLog(entity.getId(), recipientId, contact != null ? contact.email() : null, title, body, "EMAIL", "SKIPPED", 0, null, reason);
            } else {
                String htmlBody = "<div style=\"font-family: Sarabun, sans-serif; color: #0D3243; padding: 16px;\">"
                        + "<h3>" + title + "</h3><p>" + body + "</p></div>";
                DeliveryLogEntity emailLog = saveLog(entity.getId(), recipientId, contact.email(), title, htmlBody, "EMAIL", "RETRYING", 0, null, null);
                sendEmailAsync(emailLog.getId(), entity.getId());
            }
        } else {
            saveLog(entity.getId(), recipientId, null, title, body, "EMAIL", "SKIPPED", 0, null, "ผู้ใช้ปิดการแจ้งเตือนทางอีเมล");
        }

        return Map.of("ok", true, "notificationId", entity.getId(), "channels", channelsDelivered);
    }

    @Async
    public void sendEmailAsync(String deliveryLogId, String notificationId) {
        deliveryLogRepository.findById(deliveryLogId).ifPresent(logEntry -> {
            int nextAttempt = logEntry.getAttempts() + 1;
            logEntry.setAttempts(nextAttempt);
            logEntry.setUpdatedAt(Instant.now());

            EmailSendResult result = emailSender.send(logEntry.getRecipientEmail(), logEntry.getSubject(), logEntry.getHtmlBody());
            if (result.success()) {
                logEntry.setStatus("SENT");
                logEntry.setLastError(null);
                logEntry.setNextRetryAt(null);
                deliveryLogRepository.save(logEntry);

                if (notificationId != null) {
                    notificationRepository.findById(notificationId).ifPresent(n -> {
                        if (n.getChannelsDelivered() != null && !n.getChannelsDelivered().contains("EMAIL")) {
                            n.getChannelsDelivered().add("EMAIL");
                            notificationRepository.save(n);
                        }
                    });
                }
            } else {
                logEntry.setLastError(result.error());
                if (nextAttempt >= maxAttempts) {
                    logEntry.setStatus("FAILED");
                    logEntry.setNextRetryAt(null);
                } else {
                    logEntry.setStatus("RETRYING");
                    logEntry.setNextRetryAt(Instant.now().plusSeconds(retryDelaySeconds));
                }
                deliveryLogRepository.save(logEntry);
            }
        });
    }

    @Scheduled(fixedDelay = 10000)
    public void retryFailedEmails() {
        List<DeliveryLogEntity> dueLogs = deliveryLogRepository.findByStatusAndNextRetryAtLessThanEqual("RETRYING", Instant.now());
        for (DeliveryLogEntity logEntry : dueLogs) {
            sendEmailAsync(logEntry.getId(), logEntry.getNotificationId());
        }
    }

    public Map<String, Object> resendDeliveryLog(String logId) {
        DeliveryLogEntity logEntry = deliveryLogRepository.findById(logId).orElse(null);
        if (logEntry == null) {
            return Map.of("ok", false, "reason", "NOT_FOUND");
        }
        if (!"FAILED".equals(logEntry.getStatus())) {
            return Map.of("ok", false, "reason", "ONLY_FAILED_ALLOWED");
        }
        logEntry.setStatus("RETRYING");
        logEntry.setAttempts(0);
        logEntry.setUpdatedAt(Instant.now());
        deliveryLogRepository.save(logEntry);
        sendEmailAsync(logEntry.getId(), logEntry.getNotificationId());
        return Map.of("ok", true, "message", "ส่งคำสั่งส่งอีเมลซ้ำแล้ว");
    }

    private String renderTemplate(String type, Map<String, String> data, boolean isTitle) {
        Map<String, String> safeData = data != null ? data : Map.of();
        String plant = safeData.getOrDefault("plantName", "");
        String refNo = safeData.getOrDefault("refNo", "");
        if (plant.isBlank() || refNo.isBlank()) {
            log.warn("Missing template variables for type={}: using fallback text", type);
        }
        String safePlant = plant.isBlank() ? "พันธุ์พืชที่ยื่นคำขอ" : plant;
        String safeRef = refNo.isBlank() ? "ไม่ระบุเลขที่คำขอ" : refNo;

        if (isTitle) {
            return switch (type) {
                case "CERT_EXPIRY" -> "แจ้งเตือนใบรับรองใกล้หมดอายุ (" + safeRef + ")";
                case "LAW_CHANGE" -> "แจ้งเตือนการเปลี่ยนแปลงกฎหมายที่เกี่ยวข้อง";
                case "STATUS_REJECTED" -> "แจ้งผลการพิจารณาคำขอไม่ผ่าน (" + safeRef + ")";
                default -> "แจ้งเตือนระบบสารสนเทศสิทธิพันธุ์พืช (" + safeRef + ")";
            };
        }
        return "รายละเอียดสำหรับ " + safePlant + " (อ้างอิง: " + safeRef + ")";
    }

    private DeliveryLogEntity saveLog(
            String notificationId, String recipientId, String email, String subject, String htmlBody,
            String channel, String status, int attempts, String lastError, String reason
    ) {
        DeliveryLogEntity entry = new DeliveryLogEntity();
        entry.setNotificationId(notificationId);
        entry.setRecipientId(recipientId);
        entry.setRecipientEmail(email);
        entry.setSubject(subject);
        entry.setHtmlBody(htmlBody);
        entry.setChannel(channel);
        entry.setStatus(status);
        entry.setAttempts(attempts);
        entry.setLastError(lastError);
        entry.setReason(reason);
        entry.setCreatedAt(Instant.now());
        entry.setUpdatedAt(Instant.now());
        return deliveryLogRepository.save(entry);
    }
}
