package th.ac.ipm.notification.controller;

import java.time.Instant;
import java.util.List;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import th.ac.ipm.notification.config.NotificationConfig;
import th.ac.ipm.notification.model.DeliveryLogEntity;
import th.ac.ipm.notification.model.NotificationPreferenceEntity;
import th.ac.ipm.notification.repository.DeliveryLogRepository;
import th.ac.ipm.notification.repository.NotificationPreferenceRepository;
import th.ac.ipm.notification.service.NotificationDispatchService;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationDispatchService dispatchService;
    private final NotificationPreferenceRepository preferenceRepository;
    private final DeliveryLogRepository deliveryLogRepository;

    public NotificationController(
            NotificationDispatchService dispatchService,
            NotificationPreferenceRepository preferenceRepository,
            DeliveryLogRepository deliveryLogRepository
    ) {
        this.dispatchService = dispatchService;
        this.preferenceRepository = preferenceRepository;
        this.deliveryLogRepository = deliveryLogRepository;
    }

    private boolean isAdmin(String role) {
        return role != null && "Admin".equalsIgnoreCase(role.trim());
    }

    @GetMapping("/preferences")
    public ResponseEntity<?> getPreferences(
            @RequestHeader(value = "X-User-Id", required = false) String userId
    ) {
        String effectiveUserId = (userId != null && !userId.isBlank()) ? userId : "farmer_1";
        List<NotificationPreferenceEntity> saved = preferenceRepository.findByUserId(effectiveUserId);
        Map<String, NotificationPreferenceEntity> byType = new java.util.HashMap<>();
        for (NotificationPreferenceEntity p : saved) {
            byType.put(p.getType(), p);
        }

        List<Map<String, Object>> result = NotificationConfig.ALL_TYPES.stream().map(type -> {
            boolean critical = NotificationConfig.isCritical(type);
            NotificationPreferenceEntity pref = byType.get(type);
            boolean webEnabled = critical || (pref != null ? pref.isWebEnabled() : true);
            boolean emailEnabled = critical || (pref != null ? pref.isEmailEnabled() : true);
            return Map.<String, Object>of(
                    "type", type,
                    "critical", critical,
                    "webEnabled", webEnabled,
                    "emailEnabled", emailEnabled
            );
        }).toList();

        return ResponseEntity.ok(result);
    }

    public record PreferenceUpdateRequest(String type, boolean webEnabled, boolean emailEnabled) {}

    @PutMapping("/preferences")
    public ResponseEntity<?> updatePreference(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestBody PreferenceUpdateRequest request
    ) {
        if (request == null || request.type() == null || request.type().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "message", "กรุณาระบุประเภทการแจ้งเตือน"));
        }
        if (NotificationConfig.isCritical(request.type())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("ok", false, "message", "ไม่สามารถปิดหรือแก้ไขประเภทแจ้งเตือนสำคัญได้"));
        }

        String effectiveUserId = (userId != null && !userId.isBlank()) ? userId : "farmer_1";
        NotificationPreferenceEntity pref = preferenceRepository.findByUserIdAndType(effectiveUserId, request.type())
                .orElseGet(() -> new NotificationPreferenceEntity(effectiveUserId, request.type(), true, true));

        pref.setWebEnabled(request.webEnabled());
        pref.setEmailEnabled(request.emailEnabled());
        preferenceRepository.save(pref);

        return ResponseEntity.ok(Map.of(
                "ok", true,
                "type", pref.getType(),
                "webEnabled", pref.isWebEnabled(),
                "emailEnabled", pref.isEmailEnabled()
        ));
    }

    @GetMapping("/delivery-logs")
    public ResponseEntity<?> getDeliveryLogs(
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to
    ) {
        if (!isAdmin(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("ok", false, "message", "อนุญาตเฉพาะผู้ดูแลระบบ (Admin) เท่านั้น"));
        }

        List<DeliveryLogEntity> logs = (status != null && !status.isBlank())
                ? deliveryLogRepository.findByStatusOrderByCreatedAtDesc(status.trim().toUpperCase())
                : deliveryLogRepository.findAllByOrderByCreatedAtDesc();

        Instant fromInstant = parseInstant(from);
        Instant toInstant = parseInstant(to);

        List<DeliveryLogEntity> filtered = logs.stream().filter(l -> {
            if (fromInstant != null && l.getCreatedAt() != null && l.getCreatedAt().isBefore(fromInstant)) {
                return false;
            }
            if (toInstant != null && l.getCreatedAt() != null && l.getCreatedAt().isAfter(toInstant)) {
                return false;
            }
            return true;
        }).toList();

        return ResponseEntity.ok(filtered);
    }

    @PostMapping("/delivery-logs/{id}/resend")
    public ResponseEntity<?> resendDeliveryLog(
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @PathVariable String id
    ) {
        if (!isAdmin(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("ok", false, "message", "อนุญาตเฉพาะผู้ดูแลระบบ (Admin) เท่านั้น"));
        }

        Map<String, Object> result = dispatchService.resendDeliveryLog(id);
        if (!Boolean.TRUE.equals(result.get("ok"))) {
            String reason = String.valueOf(result.get("reason"));
            if ("NOT_FOUND".equals(reason)) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(result);
            }
            return ResponseEntity.badRequest().body(result);
        }
        return ResponseEntity.ok(result);
    }

    public record DispatchTestRequest(String eventId, String recipientId, String type, Map<String, String> data) {}

    @PostMapping("/dispatch")
    public ResponseEntity<?> dispatchTest(
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestBody DispatchTestRequest request
    ) {
        if (!isAdmin(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("ok", false, "message", "อนุญาตเฉพาะผู้ดูแลระบบ (Admin) เท่านั้น"));
        }
        if (request == null || request.eventId() == null || request.recipientId() == null || request.type() == null) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "message", "กรุณาระบุ eventId, recipientId และ type"));
        }
        Map<String, Object> result = dispatchService.dispatch(
                request.eventId(),
                request.recipientId(),
                request.type(),
                request.data()
        );
        return ResponseEntity.ok(result);
    }

    private Instant parseInstant(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(value.trim());
        } catch (Exception e) {
            return null;
        }
    }
}
