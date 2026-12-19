package th.ac.ipm.notification.service;

import jakarta.annotation.PostConstruct;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import th.ac.ipm.notification.model.EmailTemplateEntity;
import th.ac.ipm.notification.model.EmailTemplateVersionEntity;
import th.ac.ipm.notification.repository.EmailTemplateRepository;
import th.ac.ipm.notification.repository.EmailTemplateVersionRepository;

@Service
public class EmailTemplateService {

    private static final Logger log = LoggerFactory.getLogger(EmailTemplateService.class);
    private static final Pattern VAR_PATTERN = Pattern.compile("\\{\\{\\s*([a-zA-Z0-9_]+)\\s*\\}\\}");

    public static final Set<String> ALLOWED_VARIABLES = Set.of(
            "certNo", "expiryDate", "daysLeft", "farmerName", "actionUrl"
    );

    private static final Map<String, String> SAMPLE_DATA = Map.of(
            "certNo", "PVP-2569-001",
            "expiryDate", "31 ธันวาคม 2569",
            "daysLeft", "30",
            "farmerName", "นายสมชาย ใจดี",
            "actionUrl", "http://localhost:5173/notifications"
    );

    private static final String EMAIL_HEADER = """
            <div style="font-family: Sarabun, sans-serif; color: #0D3243; max-width: 600px; margin: 0 auto; border: 1px solid #E2E8F0; border-radius: 8px; overflow: hidden;">
              <div style="background-color: #0D3243; color: #FFFFFF; padding: 16px 24px;">
                <h2 style="margin: 0; font-size: 18px;">ระบบสารสนเทศสิทธิพันธุ์พืช</h2>
              </div>
              <div style="padding: 24px;">
            """;

    private static final String EMAIL_FOOTER = """
              </div>
              <div style="background-color: #F8FAFC; color: #64748B; padding: 12px 24px; font-size: 12px; border-top: 1px solid #E2E8F0;">
                อีเมลฉบับนี้ส่งจากระบบอัตโนมัติ กรุณาอย่าตอบกลับ
              </div>
            </div>
            """;

    private final EmailTemplateRepository templateRepository;
    private final EmailTemplateVersionRepository versionRepository;

    public EmailTemplateService(
            EmailTemplateRepository templateRepository,
            EmailTemplateVersionRepository versionRepository
    ) {
        this.templateRepository = templateRepository;
        this.versionRepository = versionRepository;
    }

    @PostConstruct
    public void seedDefaults() {
        try {
            seedIfMissing("CERT_EXPIRY",
                    "แจ้งเตือนใบรับรองเลขที่ {{certNo}} ใกล้หมดอายุ",
                    EMAIL_HEADER
                            + "<p>เรียน {{farmerName}}</p>"
                            + "<p>ใบรับรองพันธุ์พืชเลขที่ <strong>{{certNo}}</strong> ของท่านจะหมดอายุในวันที่ <strong>{{expiryDate}}</strong> (เหลือเวลาอีก {{daysLeft}} วัน)</p>"
                            + "<p><a href=\"{{actionUrl}}\" style=\"color: #0D3243; font-weight: bold;\">คลิกที่นี่เพื่อดำเนินการต่ออายุ</a></p>"
                            + EMAIL_FOOTER);

            seedIfMissing("STATUS_CHANGE",
                    "แจ้งเตือนการเปลี่ยนแปลงสถานะคำขอ ({{certNo}})",
                    EMAIL_HEADER
                            + "<p>เรียน {{farmerName}}</p>"
                            + "<p>คำขอเลขที่ <strong>{{certNo}}</strong> ของท่านมีการเปลี่ยนแปลงสถานะในระบบแล้ว</p>"
                            + "<p><a href=\"{{actionUrl}}\" style=\"color: #0D3243; font-weight: bold;\">ตรวจสอบรายละเอียดคำขอ</a></p>"
                            + EMAIL_FOOTER);

            seedIfMissing("LAW_CHANGE",
                    "แจ้งเตือนการเปลี่ยนแปลงกฎหมายที่เกี่ยวข้องกับสิทธิพันธุ์พืช",
                    EMAIL_HEADER
                            + "<p>เรียน {{farmerName}}</p>"
                            + "<p>มีประกาศเปลี่ยนแปลงกฎหมายหรือระเบียบที่เกี่ยวข้องกับใบรับรองเลขที่ <strong>{{certNo}}</strong></p>"
                            + "<p><a href=\"{{actionUrl}}\" style=\"color: #0D3243; font-weight: bold;\">อ่านรายละเอียดเพิ่มเติม</a></p>"
                            + EMAIL_FOOTER);
        } catch (Exception e) {
            log.warn("Could not seed default email templates at startup: {}", e.getMessage());
        }
    }

    private void seedIfMissing(String type, String subject, String bodyHtml) {
        if (templateRepository.findByType(type).isPresent()) {
            return;
        }
        EmailTemplateEntity entity = new EmailTemplateEntity();
        entity.setType(type);
        entity.setSubject(subject);
        entity.setBodyHtml(bodyHtml);
        entity.setVariables(extractVariables(subject + " " + bodyHtml));
        entity.setVersion(1);
        entity.setUpdatedBy("system");
        entity.setUpdatedAt(Instant.now());
        templateRepository.save(entity);
    }

    public List<EmailTemplateEntity> listAll() {
        return templateRepository.findAll();
    }

    public List<EmailTemplateVersionEntity> listVersions(String type) {
        return versionRepository.findByTypeOrderByVersionDesc(type);
    }

    public Map<String, Object> updateTemplate(String type, String subject, String bodyHtml, String updatedBy) {
        String validationError = validateTemplate(type, subject, bodyHtml);
        if (validationError != null) {
            return Map.of("ok", false, "message", validationError);
        }

        List<String> unknown = findUnknownVariables(subject, bodyHtml);
        if (!unknown.isEmpty()) {
            return Map.of(
                    "ok", false,
                    "message", "พบตัวแปรที่ไม่รู้จัก: " + String.join(", ", unknown),
                    "unknownVariables", unknown
            );
        }

        EmailTemplateEntity existing = templateRepository.findByType(type).orElse(null);
        if (existing != null) {
            versionRepository.save(new EmailTemplateVersionEntity(existing));
            existing.setVersion(existing.getVersion() + 1);
        } else {
            existing = new EmailTemplateEntity();
            existing.setType(type);
            existing.setVersion(1);
        }

        existing.setSubject(subject);
        existing.setBodyHtml(bodyHtml);
        existing.setVariables(extractVariables(subject + " " + bodyHtml));
        existing.setUpdatedBy(updatedBy != null && !updatedBy.isBlank() ? updatedBy : "Admin");
        existing.setUpdatedAt(Instant.now());

        EmailTemplateEntity saved = templateRepository.save(existing);
        return Map.of("ok", true, "template", saved);
    }

    public Map<String, Object> previewTemplate(String type, String customSubject, String customBodyHtml) {
        EmailTemplateEntity saved = templateRepository.findByType(type).orElse(null);
        String subject = (customSubject != null && !customSubject.isBlank())
                ? customSubject
                : (saved != null ? saved.getSubject() : "");
        String bodyHtml = (customBodyHtml != null && !customBodyHtml.isBlank())
                ? customBodyHtml
                : (saved != null ? saved.getBodyHtml() : "");

        if (subject.isBlank() && bodyHtml.isBlank()) {
            return Map.of("ok", false, "message", "ไม่พบเทมเพลตประเภท " + type);
        }

        List<String> unknown = findUnknownVariables(subject, bodyHtml);
        if (!unknown.isEmpty()) {
            return Map.of(
                    "ok", false,
                    "message", "พบตัวแปรที่ไม่รู้จัก: " + String.join(", ", unknown),
                    "unknownVariables", unknown
            );
        }

        return Map.of(
                "ok", true,
                "type", type,
                "subject", render(subject, SAMPLE_DATA),
                "html", render(bodyHtml, SAMPLE_DATA)
        );
    }

    private List<String> extractVariables(String text) {
        if (text == null) return List.of();
        Set<String> vars = new LinkedHashSet<>();
        Matcher m = VAR_PATTERN.matcher(text);
        while (m.find()) {
            vars.add(m.group(1));
        }
        return new ArrayList<>(vars);
    }

    private List<String> findUnknownVariables(String subject, String bodyHtml) {
        List<String> used = extractVariables((subject != null ? subject : "") + " " + (bodyHtml != null ? bodyHtml : ""));
        return used.stream().filter(v -> !ALLOWED_VARIABLES.contains(v)).toList();
    }

    private String validateTemplate(String type, String subject, String bodyHtml) {
        if (type == null || type.isBlank()) return "กรุณาระบุประเภทเทมเพลต";
        if (subject == null || subject.isBlank()) return "กรุณาระบุหัวข้ออีเมล";
        if (bodyHtml == null || bodyHtml.isBlank()) return "กรุณาระบุเนื้อหาอีเมล";

        String content = subject + " " + bodyHtml;
        if (content.matches("(?is).*<\\s*/?\\s*script\\b.*")) {
            return "เนื้อหาอีเมลมีแท็ก script ที่ไม่อนุญาต";
        }

        String withoutVariables = VAR_PATTERN.matcher(content).replaceAll("");
        if (withoutVariables.contains("{{") || withoutVariables.contains("}}")) {
            return "รูปแบบตัวแปรในเทมเพลตไม่ถูกต้อง";
        }
        return null;
    }

    private String render(String template, Map<String, String> data) {
        if (template == null) return "";
        String result = template;
        for (Map.Entry<String, String> entry : data.entrySet()) {
            result = result.replace("{{" + entry.getKey() + "}}", entry.getValue());
        }
        return result;
    }
}
