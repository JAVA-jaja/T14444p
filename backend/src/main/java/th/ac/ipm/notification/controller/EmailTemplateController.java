package th.ac.ipm.notification.controller;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import th.ac.ipm.notification.service.EmailTemplateService;

@RestController
@RequestMapping("/api/notifications/templates")
public class EmailTemplateController {

    private final EmailTemplateService templateService;

    public EmailTemplateController(EmailTemplateService templateService) {
        this.templateService = templateService;
    }

    private boolean isAdmin(String role) {
        return role != null && "Admin".equalsIgnoreCase(role.trim());
    }

    private ResponseEntity<?> forbidden() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("ok", false, "message", "อนุญาตเฉพาะผู้ดูแลระบบ (Admin) เท่านั้น"));
    }

    @GetMapping
    public ResponseEntity<?> listTemplates(
            @RequestHeader(value = "X-User-Role", required = false) String role
    ) {
        if (!isAdmin(role)) return forbidden();
        return ResponseEntity.ok(templateService.listAll());
    }

    @GetMapping("/{type}/versions")
    public ResponseEntity<?> listVersions(
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @PathVariable String type
    ) {
        if (!isAdmin(role)) return forbidden();
        return ResponseEntity.ok(templateService.listVersions(type));
    }

    public record TemplateUpdateRequest(String type, String subject, String bodyHtml) {}

    @PutMapping
    public ResponseEntity<?> updateTemplateFromBody(
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestBody TemplateUpdateRequest request
    ) {
        if (!isAdmin(role)) return forbidden();
        if (request == null || request.type() == null || request.type().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "message", "กรุณาระบุ type ของเทมเพลต"));
        }
        return doUpdate(request.type(), request.subject(), request.bodyHtml(), userId);
    }

    @PutMapping("/{type}")
    public ResponseEntity<?> updateTemplateByPath(
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @PathVariable String type,
            @RequestBody TemplateUpdateRequest request
    ) {
        if (!isAdmin(role)) return forbidden();
        if (request == null) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "message", "กรุณาส่งข้อมูลเทมเพลต"));
        }
        return doUpdate(type, request.subject(), request.bodyHtml(), userId);
    }

    private ResponseEntity<?> doUpdate(String type, String subject, String bodyHtml, String userId) {
        Map<String, Object> result = templateService.updateTemplate(type, subject, bodyHtml, userId);
        if (!Boolean.TRUE.equals(result.get("ok"))) {
            return ResponseEntity.badRequest().body(result);
        }
        return ResponseEntity.ok(result);
    }

    public record TemplatePreviewRequest(String subject, String bodyHtml) {}

    @PostMapping("/{type}/preview")
    public ResponseEntity<?> previewTemplate(
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @PathVariable String type,
            @RequestBody(required = false) TemplatePreviewRequest request
    ) {
        if (!isAdmin(role)) return forbidden();
        String subject = request != null ? request.subject() : null;
        String bodyHtml = request != null ? request.bodyHtml() : null;
        Map<String, Object> result = templateService.previewTemplate(type, subject, bodyHtml);
        if (!Boolean.TRUE.equals(result.get("ok"))) {
            return ResponseEntity.badRequest().body(result);
        }
        return ResponseEntity.ok(result);
    }
}
