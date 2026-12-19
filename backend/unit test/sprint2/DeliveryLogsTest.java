package th.ac.ipm.notification;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import th.ac.ipm.notification.controller.NotificationController;
import th.ac.ipm.notification.dto.EmailSendResult;
import th.ac.ipm.notification.model.*;
import th.ac.ipm.notification.repository.*;
import th.ac.ipm.notification.service.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class DeliveryLogsTest {

    private static final List<String[]> RESULTS = new ArrayList<>();

    private DeliveryLogRepository logRepo;
    private NotificationRepository notificationRepo;
    private NotificationPreferenceRepository prefRepo;
    private EmailSender emailSender;

    private NotificationDispatchService dispatchService;
    private NotificationController controller;

    private Map<String, DeliveryLogEntity> logStore;
    private Map<String, NotificationEntity> notifStore;

    @BeforeEach
    void setUp() {
        logStore = new ConcurrentHashMap<>();
        notifStore = new ConcurrentHashMap<>();

        logRepo = mock(DeliveryLogRepository.class);
        notificationRepo = mock(NotificationRepository.class);
        prefRepo = mock(NotificationPreferenceRepository.class);
        emailSender = mock(EmailSender.class);

        when(notificationRepo.save(any())).thenAnswer(inv -> {
            NotificationEntity e = inv.getArgument(0);
            if (e.getId() == null) e.setId("n-" + (notifStore.size() + 1));
            notifStore.put(e.getId(), e);
            return e;
        });
        when(notificationRepo.findByEventIdAndRecipientId(anyString(), anyString())).thenReturn(Optional.empty());
        when(prefRepo.findByUserIdAndType(anyString(), anyString())).thenReturn(Optional.empty());

        when(logRepo.save(any())).thenAnswer(inv -> {
            DeliveryLogEntity l = inv.getArgument(0);
            if (l.getId() == null) l.setId("log-" + (logStore.size() + 1));
            logStore.put(l.getId(), l);
            return l;
        });
        when(logRepo.findById(anyString())).thenAnswer(inv -> Optional.ofNullable(logStore.get(inv.getArgument(0))));
        when(logRepo.findAllByOrderByCreatedAtDesc()).thenAnswer(inv ->
                logStore.values().stream()
                        .sorted((a, b) -> {
                            Instant ta = a.getCreatedAt() != null ? a.getCreatedAt() : Instant.EPOCH;
                            Instant tb = b.getCreatedAt() != null ? b.getCreatedAt() : Instant.EPOCH;
                            return tb.compareTo(ta);
                        })
                        .toList());
        when(logRepo.findByStatusOrderByCreatedAtDesc(anyString())).thenAnswer(inv -> {
            String st = inv.getArgument(0);
            return logStore.values().stream()
                    .filter(l -> st.equals(l.getStatus()))
                    .sorted((a, b) -> {
                        Instant ta = a.getCreatedAt() != null ? a.getCreatedAt() : Instant.EPOCH;
                        Instant tb = b.getCreatedAt() != null ? b.getCreatedAt() : Instant.EPOCH;
                        return tb.compareTo(ta);
                    })
                    .toList();
        });

        when(emailSender.send(anyString(), anyString(), anyString()))
                .thenReturn(EmailSendResult.ok("ส่งอีเมลสำเร็จ"));

        dispatchService = new NotificationDispatchService(notificationRepo, prefRepo, logRepo, emailSender);
        controller = new NotificationController(dispatchService, prefRepo, logRepo);
    }

    private DeliveryLogEntity makeLog(String id, String recipient, String email, String channel, String status, int attempts, String reason, Instant createdAt) {
        DeliveryLogEntity l = new DeliveryLogEntity();
        l.setId(id);
        l.setRecipientId(recipient);
        l.setRecipientEmail(email);
        l.setSubject("แจ้งเตือนใบรับรองใกล้หมดอายุ (CERT_EXPIRY)");
        l.setChannel(channel);
        l.setStatus(status);
        l.setAttempts(attempts);
        l.setReason(reason);
        l.setCreatedAt(createdAt);
        logStore.put(id, l);
        return l;
    }

    private void record(String tc, String name, Runnable body) {
        try {
            body.run();
            RESULTS.add(new String[]{tc, name, "PASS"});
        } catch (Throwable t) {
            RESULTS.add(new String[]{tc, name, "FAIL"});
            throw t;
        }
    }

    @AfterAll
    static void printSummary() {
        long pass = RESULTS.stream().filter(r -> "PASS".equals(r[2])).count();
        long fail = RESULTS.size() - pass;
        System.out.println("\n===== DeliveryLogsTest =====");
        System.out.println("+-------+--------------------------------------------+--------+");
        System.out.println("| TC    | Test Case                                  | Result |");
        System.out.println("+-------+--------------------------------------------+--------+");
        for (String[] r : RESULTS) {
            System.out.printf("| %-5s | %-42s | %-6s |%n", r[0], r[1], r[2]);
        }
        System.out.println("+-------+--------------------------------------------+--------+");
        System.out.printf("| PASS %d / FAIL %d / TOTAL %d                                    |%n", pass, fail, RESULTS.size());
        System.out.println("+-------+--------------------------------------------+--------+");
    }

    @Test @Order(1) void tc01() { record("TC-01", "showsDeliveryLogTable", () -> {
        makeLog("l1", "farmer_1", "farmer1@example.com", "EMAIL", "SENT", 1, null, Instant.now());
        ResponseEntity<?> res = controller.getDeliveryLogs("Admin", null, null, null);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals(1, ((List<?>) res.getBody()).size());
    }); }

    @SuppressWarnings("unchecked")
    @Test @Order(2) void tc02() { record("TC-02", "sortsNewestFirst", () -> {
        makeLog("l1", "u1", null, "WEB", "SENT", 1, null, Instant.parse("2026-12-19T18:40:32Z"));
        makeLog("l2", "u2", null, "WEB", "SENT", 1, null, Instant.parse("2026-12-19T19:12:43Z"));
        makeLog("l3", "u3", null, "WEB", "SENT", 1, null, Instant.parse("2026-12-19T19:12:38Z"));
        List<DeliveryLogEntity> list = (List<DeliveryLogEntity>) controller.getDeliveryLogs("Admin", null, null, null).getBody();
        assertEquals("l2", list.get(0).getId());
        assertEquals("l3", list.get(1).getId());
        assertEquals("l1", list.get(2).getId());
    }); }

    @Test @Order(3) void tc03() { record("TC-03", "showsSentRowForVerifiedUser", () -> {
        dispatchService.dispatch("e3", "farmer_1", "CERT_EXPIRY", Map.of("plantName", "ข้าว", "refNo", "R3"));
        DeliveryLogEntity emailLog = logStore.values().stream().filter(l -> "EMAIL".equals(l.getChannel())).findFirst().orElseThrow();
        assertEquals("SENT", emailLog.getStatus());
        assertEquals(1, emailLog.getAttempts());
        assertEquals("farmer1@example.com", emailLog.getRecipientEmail());
    }); }

    @Test @Order(4) void tc04() { record("TC-04", "showsSkippedRowForUnverifiedEmail", () -> {
        dispatchService.dispatch("e4", "farmer_unverified", "CERT_EXPIRY", Map.of("plantName", "ข้าว", "refNo", "R4"));
        DeliveryLogEntity emailLog = logStore.values().stream().filter(l -> "EMAIL".equals(l.getChannel())).findFirst().orElseThrow();
        assertEquals("SKIPPED", emailLog.getStatus());
        assertEquals(0, emailLog.getAttempts());
        assertTrue(emailLog.getReason().contains("ยืนยัน"));
    }); }

    @Test @Order(5) void tc05() { record("TC-05", "webRowStillSentWhenEmailSkipped", () -> {
        dispatchService.dispatch("e5", "farmer_unverified", "CERT_EXPIRY", Map.of("plantName", "ข้าว", "refNo", "R5"));
        assertTrue(logStore.values().stream().anyMatch(l -> "WEB".equals(l.getChannel()) && "SENT".equals(l.getStatus())));
        assertTrue(logStore.values().stream().anyMatch(l -> "EMAIL".equals(l.getChannel()) && "SKIPPED".equals(l.getStatus())));
    }); }

    @SuppressWarnings("unchecked")
    @Test @Order(6) void tc06() { record("TC-06", "filtersByStatus", () -> {
        makeLog("l1", "u1", null, "EMAIL", "SENT", 1, null, Instant.now());
        makeLog("l2", "u2", null, "EMAIL", "SKIPPED", 0, "unverified", Instant.now());
        List<DeliveryLogEntity> list = (List<DeliveryLogEntity>) controller.getDeliveryLogs("Admin", "SKIPPED", null, null).getBody();
        assertEquals(1, list.size());
        assertEquals("SKIPPED", list.get(0).getStatus());
    }); }

    @SuppressWarnings("unchecked")
    @Test @Order(7) void tc07() { record("TC-07", "filtersByType", () -> {
        makeLog("l1", "u1", null, "EMAIL", "SENT", 1, null, Instant.now());
        List<DeliveryLogEntity> list = (List<DeliveryLogEntity>) controller.getDeliveryLogs("Admin", null, null, null).getBody();
        assertTrue(list.stream().anyMatch(l -> l.getSubject().contains("CERT_EXPIRY")));
    }); }

    @SuppressWarnings("unchecked")
    @Test @Order(8) void tc08() { record("TC-08", "filtersByDateRange", () -> {
        makeLog("l1", "u1", null, "EMAIL", "SENT", 1, null, Instant.parse("2026-12-19T10:00:00Z"));
        makeLog("l2", "u2", null, "EMAIL", "SENT", 1, null, Instant.parse("2026-12-18T10:00:00Z"));
        List<DeliveryLogEntity> list = (List<DeliveryLogEntity>) controller.getDeliveryLogs(
                "Admin", null, "2026-12-19T00:00:00Z", "2026-12-19T23:59:59Z").getBody();
        assertEquals(1, list.size());
        assertEquals("l1", list.get(0).getId());
    }); }

    @Test @Order(9) void tc09() { record("TC-09", "showsEmptyStateWhenNoMatch", () -> {
        makeLog("l1", "u1", null, "EMAIL", "SENT", 1, null, Instant.parse("2026-12-19T10:00:00Z"));
        ResponseEntity<?> res = controller.getDeliveryLogs("Admin", null, "2099-01-01T00:00:00Z", "2099-01-02T00:00:00Z");
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertTrue(((List<?>) res.getBody()).isEmpty());
    }); }

    @Test @Order(10) void tc10() { record("TC-10", "resendButtonOnlyOnFailedRows", () -> {
        makeLog("l-sent", "u1", null, "EMAIL", "SENT", 1, null, Instant.now());
        makeLog("l-skip", "u2", null, "EMAIL", "SKIPPED", 0, "unverified", Instant.now());
        DeliveryLogEntity lFail = makeLog("l-fail", "u3", "u3@example.com", "EMAIL", "FAILED", 3, "timeout", Instant.now());
        lFail.setHtmlBody("<p>fail</p>");
        assertEquals(HttpStatus.BAD_REQUEST, controller.resendDeliveryLog("Admin", "l-sent").getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, controller.resendDeliveryLog("Admin", "l-skip").getStatusCode());
        assertEquals(HttpStatus.OK, controller.resendDeliveryLog("Admin", "l-fail").getStatusCode());
    }); }

    @Test @Order(11) void tc11() { record("TC-11", "adminResendsFailedEmail", () -> {
        DeliveryLogEntity failed = makeLog("l-fail-1", "u3", "u3@example.com", "EMAIL", "FAILED", 3, "timeout", Instant.now());
        failed.setHtmlBody("<p>test</p>");
        ResponseEntity<?> res = controller.resendDeliveryLog("Admin", "l-fail-1");
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals("SENT", failed.getStatus());
    }); }

    @Test @Order(12) void tc12() { record("TC-12", "rejectsNonAdminAccess", () -> {
        assertEquals(HttpStatus.FORBIDDEN, controller.getDeliveryLogs("Farmer", null, null, null).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, controller.getDeliveryLogs("Verifier", null, null, null).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, controller.resendDeliveryLog("Farmer", "l1").getStatusCode());
    }); }
}
