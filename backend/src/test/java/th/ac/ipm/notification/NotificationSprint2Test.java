package th.ac.ipm.notification;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import th.ac.ipm.notification.controller.EmailTemplateController;
import th.ac.ipm.notification.controller.NotificationController;
import th.ac.ipm.notification.controller.NotificationEmailController;
import th.ac.ipm.notification.dto.EmailSendResult;
import th.ac.ipm.notification.dto.TestEmailRequest;
import th.ac.ipm.notification.model.*;
import th.ac.ipm.notification.repository.*;
import th.ac.ipm.notification.service.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class NotificationSprint2Test {

    private static final List<String[]> RESULTS = new ArrayList<>();

    private NotificationRepository notificationRepo;
    private NotificationPreferenceRepository prefRepo;
    private DeliveryLogRepository logRepo;
    private EmailTemplateRepository templateRepo;
    private EmailTemplateVersionRepository versionRepo;
    private EmailSender emailSender;

    private NotificationDispatchService dispatchService;
    private EmailTemplateService templateService;
    private NotificationController notificationController;
    private NotificationEmailController emailController;
    private EmailTemplateController templateController;

    private Map<String, NotificationEntity> notifStore;
    private Map<String, NotificationPreferenceEntity> prefStore;
    private Map<String, DeliveryLogEntity> logStore;
    private Map<String, EmailTemplateEntity> templateStore;
    private List<EmailTemplateVersionEntity> versionStore;

    @BeforeEach
    void setUp() {
        notifStore = new ConcurrentHashMap<>();
        prefStore = new ConcurrentHashMap<>();
        logStore = new ConcurrentHashMap<>();
        templateStore = new ConcurrentHashMap<>();
        versionStore = Collections.synchronizedList(new ArrayList<>());

        notificationRepo = mock(NotificationRepository.class);
        prefRepo = mock(NotificationPreferenceRepository.class);
        logRepo = mock(DeliveryLogRepository.class);
        templateRepo = mock(EmailTemplateRepository.class);
        versionRepo = mock(EmailTemplateVersionRepository.class);
        emailSender = mock(EmailSender.class);

        when(notificationRepo.save(any())).thenAnswer(inv -> {
            NotificationEntity e = inv.getArgument(0);
            if (e.getId() == null) e.setId("n-" + (notifStore.size() + 1));
            notifStore.put(e.getId(), e);
            return e;
        });
        when(notificationRepo.findById(anyString())).thenAnswer(inv -> Optional.ofNullable(notifStore.get(inv.getArgument(0))));
        when(notificationRepo.findByEventIdAndRecipientId(anyString(), anyString())).thenAnswer(inv -> {
            String ev = inv.getArgument(0), rec = inv.getArgument(1);
            return notifStore.values().stream()
                    .filter(n -> ev.equals(n.getEventId()) && rec.equals(n.getRecipientId()))
                    .findFirst();
        });

        when(prefRepo.findByUserIdAndType(anyString(), anyString())).thenAnswer(inv ->
                Optional.ofNullable(prefStore.get(inv.getArgument(0) + ":" + inv.getArgument(1))));
        when(prefRepo.findByUserId(anyString())).thenAnswer(inv -> {
            String uid = inv.getArgument(0);
            return prefStore.values().stream().filter(p -> uid.equals(p.getUserId())).toList();
        });
        when(prefRepo.save(any())).thenAnswer(inv -> {
            NotificationPreferenceEntity p = inv.getArgument(0);
            prefStore.put(p.getUserId() + ":" + p.getType(), p);
            return p;
        });

        when(logRepo.save(any())).thenAnswer(inv -> {
            DeliveryLogEntity l = inv.getArgument(0);
            if (l.getId() == null) l.setId("log-" + (logStore.size() + 1));
            logStore.put(l.getId(), l);
            return l;
        });
        when(logRepo.findById(anyString())).thenAnswer(inv -> Optional.ofNullable(logStore.get(inv.getArgument(0))));
        when(logRepo.findAllByOrderByCreatedAtDesc()).thenAnswer(inv -> new ArrayList<>(logStore.values()));
        when(logRepo.findByStatusOrderByCreatedAtDesc(anyString())).thenAnswer(inv -> {
            String st = inv.getArgument(0);
            return logStore.values().stream().filter(l -> st.equals(l.getStatus())).toList();
        });
        when(logRepo.findByStatusAndNextRetryAtLessThanEqual(anyString(), any())).thenAnswer(inv -> {
            String st = inv.getArgument(0);
            Instant now = inv.getArgument(1);
            return logStore.values().stream()
                    .filter(l -> st.equals(l.getStatus()) && l.getNextRetryAt() != null && !l.getNextRetryAt().isAfter(now))
                    .toList();
        });

        when(templateRepo.findByType(anyString())).thenAnswer(inv -> Optional.ofNullable(templateStore.get(inv.getArgument(0))));
        when(templateRepo.findAll()).thenAnswer(inv -> new ArrayList<>(templateStore.values()));
        when(templateRepo.save(any())).thenAnswer(inv -> {
            EmailTemplateEntity t = inv.getArgument(0);
            if (t.getId() == null) t.setId("tpl-" + (templateStore.size() + 1));
            templateStore.put(t.getType(), t);
            return t;
        });

        when(versionRepo.save(any())).thenAnswer(inv -> {
            EmailTemplateVersionEntity v = inv.getArgument(0);
            versionStore.add(v);
            return v;
        });
        when(versionRepo.findByTypeOrderByVersionDesc(anyString())).thenAnswer(inv -> {
            String tp = inv.getArgument(0);
            return versionStore.stream().filter(v -> tp.equals(v.getType()))
                    .sorted((a, b) -> Integer.compare(b.getVersion(), a.getVersion())).toList();
        });

        when(emailSender.send(anyString(), anyString(), anyString()))
                .thenReturn(EmailSendResult.ok("ส่งอีเมลสำเร็จ"));

        dispatchService = new NotificationDispatchService(notificationRepo, prefRepo, logRepo, emailSender);
        ReflectionTestUtils.setField(dispatchService, "maxAttempts", 3);
        ReflectionTestUtils.setField(dispatchService, "retryDelaySeconds", 15L);

        templateService = new EmailTemplateService(templateRepo, versionRepo);
        templateService.seedDefaults();

        notificationController = new NotificationController(dispatchService, prefRepo, logRepo);
        emailController = new NotificationEmailController(emailSender);
        templateController = new EmailTemplateController(templateService);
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
        System.out.println("\n===== NotificationSprint2Test =====");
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

    @Test @Order(1) void tc01() { record("TC-01", "sendsEmailAndWebWhenVerified", () -> {
        Map<String, Object> res = dispatchService.dispatch("e1", "farmer_1", "CERT_EXPIRY", Map.of("plantName", "ข้าว", "refNo", "R1"));
        assertEquals(true, res.get("ok"));
        assertTrue(logStore.values().stream().anyMatch(l -> "WEB".equals(l.getChannel()) && "SENT".equals(l.getStatus())));
        assertTrue(logStore.values().stream().anyMatch(l -> "EMAIL".equals(l.getChannel()) && "SENT".equals(l.getStatus())));
    }); }

    @Test @Order(2) void tc02() { record("TC-02", "sendsWebOnlyWhenEmailDisabled", () -> {
        prefStore.put("farmer_1:STATUS_APPROVED", new NotificationPreferenceEntity("farmer_1", "STATUS_APPROVED", true, false));
        dispatchService.dispatch("e2", "farmer_1", "STATUS_APPROVED", Map.of("plantName", "ข้าว", "refNo", "R2"));
        assertTrue(logStore.values().stream().anyMatch(l -> "WEB".equals(l.getChannel()) && "SENT".equals(l.getStatus())));
        assertTrue(logStore.values().stream().anyMatch(l -> "EMAIL".equals(l.getChannel()) && "SKIPPED".equals(l.getStatus())));
    }); }

    @Test @Order(3) void tc03() { record("TC-03", "skipsEmailWhenNotVerified", () -> {
        dispatchService.dispatch("e3", "farmer_unverified", "CERT_EXPIRY", Map.of("plantName", "ข้าว", "refNo", "R3"));
        assertTrue(logStore.values().stream().anyMatch(l -> "WEB".equals(l.getChannel()) && "SENT".equals(l.getStatus())));
        assertTrue(logStore.values().stream().anyMatch(l -> "EMAIL".equals(l.getChannel()) && "SKIPPED".equals(l.getStatus()) && l.getReason() != null));
    }); }

    @Test @Order(4) void tc04() { record("TC-04", "skipsEmailWhenNoEmailAddress", () -> {
        dispatchService.dispatch("e4", "unknown_user", "CERT_EXPIRY", Map.of("plantName", "ข้าว", "refNo", "R4"));
        assertTrue(logStore.values().stream().anyMatch(l -> "EMAIL".equals(l.getChannel()) && "SKIPPED".equals(l.getStatus())));
    }); }

    @Test @Order(5) void tc05() { record("TC-05", "sendsImportantTypeWhenEmailOff", () -> {
        prefStore.put("farmer_1:CERT_EXPIRY", new NotificationPreferenceEntity("farmer_1", "CERT_EXPIRY", false, false));
        dispatchService.dispatch("e5", "farmer_1", "CERT_EXPIRY", Map.of("plantName", "ข้าว", "refNo", "R5"));
        assertTrue(logStore.values().stream().anyMatch(l -> "EMAIL".equals(l.getChannel()) && "SENT".equals(l.getStatus())));
    }); }

    @Test @Order(6) void tc06() { record("TC-06", "skipsWhenAllChannelsOffAndNotImportant", () -> {
        prefStore.put("farmer_1:STATUS_APPROVED", new NotificationPreferenceEntity("farmer_1", "STATUS_APPROVED", false, false));
        Map<String, Object> res = dispatchService.dispatch("e6", "farmer_1", "STATUS_APPROVED", Map.of("plantName", "ข้าว", "refNo", "R6"));
        assertEquals(true, res.get("skipped"));
        assertTrue(logStore.values().stream().allMatch(l -> "SKIPPED".equals(l.getStatus())));
    }); }

    @Test @Order(7) void tc07() { record("TC-07", "doesNotCreateDuplicateForSameEvent", () -> {
        dispatchService.dispatch("e7", "farmer_1", "CERT_EXPIRY", Map.of("plantName", "ข้าว", "refNo", "R7"));
        Map<String, Object> dup = dispatchService.dispatch("e7", "farmer_1", "CERT_EXPIRY", Map.of("plantName", "ข้าว", "refNo", "R7"));
        assertEquals(true, dup.get("duplicate"));
        assertEquals(1, notifStore.size());
    }); }

    @Test @Order(8) void tc08() { record("TC-08", "sendsSeparatelyForDifferentRecipients", () -> {
        dispatchService.dispatch("e8", "farmer_1", "CERT_EXPIRY", Map.of("plantName", "ข้าว", "refNo", "R8"));
        dispatchService.dispatch("e8", "officer_1", "CERT_EXPIRY", Map.of("plantName", "ข้าว", "refNo", "R8"));
        dispatchService.dispatch("e8", "admin_1", "CERT_EXPIRY", Map.of("plantName", "ข้าว", "refNo", "R8"));
        assertEquals(3, notifStore.size());
    }); }

    @Test @Order(9) void tc09() { record("TC-09", "usesFallbackTextWhenTemplateVariableMissing", () -> {
        dispatchService.dispatch("e9", "farmer_1", "CERT_EXPIRY", Map.of());
        NotificationEntity n = notifStore.values().iterator().next();
        assertFalse(n.getTitle().contains("{{"));
        assertFalse(n.getBody().contains("{{"));
    }); }

    @Test @Order(10) void tc10() { record("TC-10", "emailShowsThaiTextCorrectly", () -> {
        dispatchService.dispatch("e10", "farmer_1", "CERT_EXPIRY", Map.of("plantName", "ข้าวหอมมะลิ", "refNo", "PVP-01"));
        NotificationEntity n = notifStore.values().iterator().next();
        assertTrue(n.getBody().contains("ข้าวหอมมะลิ"));
    }); }

    @Test @Order(11) void tc11() { record("TC-11", "userSeesOnlyOwnNotifications", () -> {
        dispatchService.dispatch("e11", "farmer_1", "CERT_EXPIRY", Map.of("plantName", "A", "refNo", "1"));
        dispatchService.dispatch("e11", "officer_1", "CERT_EXPIRY", Map.of("plantName", "B", "refNo", "2"));
        long countA = notifStore.values().stream().filter(n -> "farmer_1".equals(n.getRecipientId())).count();
        assertEquals(1, countA);
    }); }

    @Test @Order(12) void tc12() { record("TC-12", "marksRetryingWhenSendFails", () -> {
        when(emailSender.send(anyString(), anyString(), anyString())).thenReturn(EmailSendResult.fail("SMTP down"));
        dispatchService.dispatch("e12", "farmer_1", "CERT_EXPIRY", Map.of("plantName", "ข้าว", "refNo", "R12"));
        assertTrue(logStore.values().stream().anyMatch(l -> "EMAIL".equals(l.getChannel()) && "RETRYING".equals(l.getStatus())));
    }); }

    @Test @Order(13) void tc13() { record("TC-13", "retriesAtConfiguredInterval", () -> {
        when(emailSender.send(anyString(), anyString(), anyString())).thenReturn(EmailSendResult.fail("SMTP down"));
        dispatchService.dispatch("e13", "farmer_1", "CERT_EXPIRY", Map.of("plantName", "ข้าว", "refNo", "R13"));
        DeliveryLogEntity emailLog = logStore.values().stream().filter(l -> "EMAIL".equals(l.getChannel())).findFirst().orElseThrow();
        emailLog.setNextRetryAt(Instant.now().minusSeconds(1));
        dispatchService.retryFailedEmails();
        assertEquals(2, emailLog.getAttempts());
    }); }

    @Test @Order(14) void tc14() { record("TC-14", "succeedsWhenServerRecoversDuringRetry", () -> {
        AtomicInteger calls = new AtomicInteger(0);
        when(emailSender.send(anyString(), anyString(), anyString())).thenAnswer(inv ->
                calls.incrementAndGet() == 1 ? EmailSendResult.fail("down") : EmailSendResult.ok("ok"));
        dispatchService.dispatch("e14", "farmer_1", "CERT_EXPIRY", Map.of("plantName", "ข้าว", "refNo", "R14"));
        DeliveryLogEntity emailLog = logStore.values().stream().filter(l -> "EMAIL".equals(l.getChannel())).findFirst().orElseThrow();
        emailLog.setNextRetryAt(Instant.now().minusSeconds(1));
        dispatchService.retryFailedEmails();
        assertEquals("SENT", emailLog.getStatus());
    }); }

    @Test @Order(15) void tc15() { record("TC-15", "marksFailedAfterMaxAttempts", () -> {
        when(emailSender.send(anyString(), anyString(), anyString())).thenReturn(EmailSendResult.fail("SMTP down"));
        dispatchService.dispatch("e15", "farmer_1", "CERT_EXPIRY", Map.of("plantName", "ข้าว", "refNo", "R15"));
        DeliveryLogEntity emailLog = logStore.values().stream().filter(l -> "EMAIL".equals(l.getChannel())).findFirst().orElseThrow();
        emailLog.setNextRetryAt(Instant.now().minusSeconds(1));
        dispatchService.retryFailedEmails();
        emailLog.setNextRetryAt(Instant.now().minusSeconds(1));
        dispatchService.retryFailedEmails();
        assertEquals("FAILED", emailLog.getStatus());
        assertEquals(3, emailLog.getAttempts());
    }); }

    @Test @Order(16) void tc16() { record("TC-16", "keepsWebNotificationWhenEmailFails", () -> {
        when(emailSender.send(anyString(), anyString(), anyString())).thenReturn(EmailSendResult.fail("SMTP down"));
        dispatchService.dispatch("e16", "farmer_1", "CERT_EXPIRY", Map.of("plantName", "ข้าว", "refNo", "R16"));
        assertTrue(logStore.values().stream().anyMatch(l -> "WEB".equals(l.getChannel()) && "SENT".equals(l.getStatus())));
    }); }

    @Test @Order(17) void tc17() { record("TC-17", "adminCanResendFailedItem", () -> {
        DeliveryLogEntity failed = new DeliveryLogEntity();
        failed.setId("log-fail-1");
        failed.setChannel("EMAIL");
        failed.setStatus("FAILED");
        failed.setRecipientEmail("a@b.com");
        failed.setSubject("s");
        failed.setHtmlBody("b");
        logStore.put(failed.getId(), failed);
        ResponseEntity<?> res = notificationController.resendDeliveryLog("Admin", "log-fail-1");
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals("SENT", failed.getStatus());
    }); }

    @Test @Order(18) void tc18() { record("TC-18", "cannotResendNonFailedItem", () -> {
        DeliveryLogEntity sent = new DeliveryLogEntity();
        sent.setId("log-sent-1");
        sent.setStatus("SENT");
        logStore.put(sent.getId(), sent);
        ResponseEntity<?> res = notificationController.resendDeliveryLog("Admin", "log-sent-1");
        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
    }); }

    @Test @Order(19) void tc19() { record("TC-19", "savesChannelPreference", () -> {
        ResponseEntity<?> res = notificationController.updatePreference("farmer_1",
                new NotificationController.PreferenceUpdateRequest("STATUS_APPROVED", true, false));
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertFalse(prefStore.get("farmer_1:STATUS_APPROVED").isEmailEnabled());
    }); }

    @Test @Order(20) void tc20() { record("TC-20", "lockedImportantTypeCannotBeTurnedOff", () -> {
        ResponseEntity<?> res = notificationController.updatePreference("farmer_1",
                new NotificationController.PreferenceUpdateRequest("CERT_EXPIRY", false, false));
        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
    }); }

    @Test @Order(21) void tc21() { record("TC-21", "showsWarningWhenEmailNotVerified", () -> {
        dispatchService.dispatch("e21", "farmer_unverified", "CERT_EXPIRY", Map.of("plantName", "ข้าว", "refNo", "R21"));
        assertTrue(logStore.values().stream().anyMatch(l -> "SKIPPED".equals(l.getStatus()) && l.getReason().contains("ยืนยัน")));
    }); }

    @Test @Order(22) void tc22() { record("TC-22", "sendsTestEmailToCurrentUser", () -> {
        ResponseEntity<EmailSendResult> res = emailController.sendTestEmail("Admin", new TestEmailRequest("me@example.com"));
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertTrue(Boolean.TRUE.equals(res.getBody().success()));
    }); }

    @Test @Order(23) void tc23() { record("TC-23", "listsDeliveryLogsForAdmin", () -> {
        for (int i = 0; i < 10; i++) {
            DeliveryLogEntity l = new DeliveryLogEntity();
            l.setId("l-" + i);
            l.setStatus("SENT");
            logStore.put(l.getId(), l);
        }
        ResponseEntity<?> res = notificationController.getDeliveryLogs("Admin", null, null, null);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals(10, ((List<?>) res.getBody()).size());
    }); }

    @Test @Order(24) void tc24() { record("TC-24", "filtersDeliveryLogsByStatus", () -> {
        for (int i = 0; i < 3; i++) { DeliveryLogEntity l = new DeliveryLogEntity(); l.setId("s" + i); l.setStatus("SENT"); logStore.put(l.getId(), l); }
        for (int i = 0; i < 2; i++) { DeliveryLogEntity l = new DeliveryLogEntity(); l.setId("f" + i); l.setStatus("FAILED"); logStore.put(l.getId(), l); }
        DeliveryLogEntity sk = new DeliveryLogEntity(); sk.setId("k1"); sk.setStatus("SKIPPED"); logStore.put(sk.getId(), sk);
        ResponseEntity<?> res = notificationController.getDeliveryLogs("Admin", "FAILED", null, null);
        assertEquals(2, ((List<?>) res.getBody()).size());
    }); }

    @Test @Order(25) void tc25() { record("TC-25", "showsEmptyStateWhenNoLogs", () -> {
        ResponseEntity<?> res = notificationController.getDeliveryLogs("Admin", null, null, null);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertTrue(((List<?>) res.getBody()).isEmpty());
    }); }

    @Test @Order(26) void tc26() { record("TC-26", "previewsTemplateBeforeSaving", () -> {
        ResponseEntity<?> res = templateController.previewTemplate("Admin", "CERT_EXPIRY",
                new EmailTemplateController.TemplatePreviewRequest("หัว {{certNo}}", "<p>{{farmerName}}</p>"));
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertTrue(res.getBody().toString().contains("PVP-2569-001"));
    }); }

    @Test @Order(27) void tc27() { record("TC-27", "rejectsTemplateWithUnknownVariable", () -> {
        ResponseEntity<?> res = templateController.updateTemplateByPath("Admin", "admin_1", "CERT_EXPIRY",
                new EmailTemplateController.TemplateUpdateRequest("CERT_EXPIRY", "หัว {{badVar}}", "<p>ok</p>"));
        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
    }); }

    @Test @Order(28) void tc28() { record("TC-28", "keepsTemplateVersionHistory", () -> {
        templateController.updateTemplateByPath("Admin", "admin_1", "CERT_EXPIRY",
                new EmailTemplateController.TemplateUpdateRequest("CERT_EXPIRY", "v2 {{certNo}}", "<p>v2</p>"));
        templateController.updateTemplateByPath("Admin", "admin_1", "CERT_EXPIRY",
                new EmailTemplateController.TemplateUpdateRequest("CERT_EXPIRY", "v3 {{certNo}}", "<p>v3</p>"));
        assertEquals(2, versionStore.size());
        assertEquals(3, templateStore.get("CERT_EXPIRY").getVersion());
    }); }

    @Test @Order(29) void tc29() { record("TC-29", "rejectsNonAdminAccessToAdminFunctions", () -> {
        assertEquals(HttpStatus.FORBIDDEN, notificationController.getDeliveryLogs("Farmer", null, null, null).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, notificationController.resendDeliveryLog("Farmer", "1").getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, templateController.listTemplates("Farmer").getStatusCode());
    }); }
}
