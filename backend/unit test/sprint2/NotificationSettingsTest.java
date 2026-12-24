package th.ac.ipm.notification;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import th.ac.ipm.notification.controller.NotificationController;
import th.ac.ipm.notification.controller.NotificationEmailController;
import th.ac.ipm.notification.dto.EmailSendResult;
import th.ac.ipm.notification.dto.TestEmailRequest;
import th.ac.ipm.notification.model.*;
import th.ac.ipm.notification.repository.*;
import th.ac.ipm.notification.service.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class NotificationSettingsTest {

    private static final List<String[]> RESULTS = new ArrayList<>();

    private NotificationPreferenceRepository prefRepo;
    private DeliveryLogRepository logRepo;
    private NotificationRepository notificationRepo;
    private EmailSender emailSender;

    private NotificationDispatchService dispatchService;
    private NotificationController notificationController;
    private NotificationEmailController emailController;

    private Map<String, NotificationPreferenceEntity> prefStore;
    private Map<String, DeliveryLogEntity> logStore;
    private Map<String, NotificationEntity> notifStore;

    @BeforeEach
    void setUp() {
        prefStore = new ConcurrentHashMap<>();
        logStore = new ConcurrentHashMap<>();
        notifStore = new ConcurrentHashMap<>();

        prefRepo = mock(NotificationPreferenceRepository.class);
        logRepo = mock(DeliveryLogRepository.class);
        notificationRepo = mock(NotificationRepository.class);
        emailSender = mock(EmailSender.class);

        when(notificationRepo.save(any())).thenAnswer(inv -> {
            NotificationEntity e = inv.getArgument(0);
            if (e.getId() == null) e.setId("n-" + (notifStore.size() + 1));
            notifStore.put(e.getId(), e);
            return e;
        });
        when(notificationRepo.findByEventIdAndRecipientId(anyString(), anyString())).thenReturn(Optional.empty());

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

        when(emailSender.send(anyString(), anyString(), anyString()))
                .thenReturn(EmailSendResult.ok("ส่งอีเมลสำเร็จ"));

        dispatchService = new NotificationDispatchService(notificationRepo, prefRepo, logRepo, emailSender);
        notificationController = new NotificationController(dispatchService, prefRepo, logRepo);
        emailController = new NotificationEmailController(emailSender);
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
        System.out.println("\n===== NotificationSettingsTest =====");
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

    @SuppressWarnings("unchecked")
    @Test @Order(1) void tc01() { record("TC-01", "showsAllNotificationTypes", () -> {
        ResponseEntity<?> res = notificationController.getPreferences("farmer_1");
        assertEquals(HttpStatus.OK, res.getStatusCode());
        List<Map<String, Object>> list = (List<Map<String, Object>>) res.getBody();
        assertEquals(6, list.size());
    }); }

    @SuppressWarnings("unchecked")
    @Test @Order(2) void tc02() { record("TC-02", "preferenceRowsIncludeChannelSettings", () -> {
        ResponseEntity<?> res = notificationController.getPreferences("farmer_1");
        assertTrue(res.getBody() instanceof List);
        List<Map<String, Object>> preferences = (List<Map<String, Object>>) res.getBody();
        assertEquals(6, preferences.size());
        assertTrue(preferences.stream().allMatch(row -> row.containsKey("webEnabled")
                && row.containsKey("emailEnabled") && row.containsKey("critical")));
    }); }

    @SuppressWarnings("unchecked")
    @Test @Order(3) void tc03() { record("TC-03", "importantTypesAreLocked", () -> {
        List<Map<String, Object>> list = (List<Map<String, Object>>) notificationController.getPreferences("farmer_1").getBody();
        long criticalCount = list.stream().filter(m -> Boolean.TRUE.equals(m.get("critical"))).count();
        assertEquals(3, criticalCount);
    }); }

    @SuppressWarnings("unchecked")
    @Test @Order(4) void tc04() { record("TC-04", "normalTypesAreEditable", () -> {
        List<Map<String, Object>> list = (List<Map<String, Object>>) notificationController.getPreferences("farmer_1").getBody();
        long normalCount = list.stream().filter(m -> Boolean.FALSE.equals(m.get("critical"))).count();
        assertEquals(3, normalCount);
    }); }

    @SuppressWarnings("unchecked")
    @Test @Order(5) void tc05() { record("TC-05", "savesEmailToggleOff", () -> {
        ResponseEntity<?> res = notificationController.updatePreference("farmer_1",
                new NotificationController.PreferenceUpdateRequest("STATUS_APPROVED", true, false));
        assertEquals(HttpStatus.OK, res.getStatusCode());
        List<Map<String, Object>> list = (List<Map<String, Object>>) notificationController.getPreferences("farmer_1").getBody();
        Map<String, Object> approved = list.stream().filter(m -> "STATUS_APPROVED".equals(m.get("type"))).findFirst().orElseThrow();
        assertEquals(false, approved.get("emailEnabled"));
    }); }

    @Test @Order(6) void tc06() { record("TC-06", "savesWebToggleOff", () -> {
        ResponseEntity<?> res = notificationController.updatePreference("farmer_1",
                new NotificationController.PreferenceUpdateRequest("APPOINTMENT_REMINDER", false, true));
        assertEquals(HttpStatus.OK, res.getStatusCode());
        NotificationPreferenceEntity saved = prefStore.get("farmer_1:APPOINTMENT_REMINDER");
        assertFalse(saved.isWebEnabled());
        assertTrue(saved.isEmailEnabled());
    }); }

    @Test @Order(7) void tc07() { record("TC-07", "sendsTestEmailToCurrentUser", () -> {
        ResponseEntity<EmailSendResult> res = emailController.sendTestEmail("Admin", new TestEmailRequest("farmer1@example.com"));
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertTrue(Boolean.TRUE.equals(res.getBody().success()));
    }); }

    @Test @Order(8) void tc08() { record("TC-08", "apiRejectsChangeToImportantType", () -> {
        ResponseEntity<?> res = notificationController.updatePreference("farmer_1",
                new NotificationController.PreferenceUpdateRequest("CERT_EXPIRY", false, false));
        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
    }); }

    @Test @Order(9) void tc09() { record("TC-09", "showsErrorWhenSaveFails", () -> {
        doThrow(new RuntimeException("DB down")).when(prefRepo).save(any());
        assertThrows(RuntimeException.class, () -> notificationController.updatePreference("farmer_1",
                new NotificationController.PreferenceUpdateRequest("STATUS_APPROVED", true, false)));
    }); }

    @Test @Order(10) void tc10() { record("TC-10", "turnedOffEmailStopsNextEmail", () -> {
        notificationController.updatePreference("farmer_1",
                new NotificationController.PreferenceUpdateRequest("STATUS_APPROVED", true, false));
        dispatchService.dispatch("e10", "farmer_1", "STATUS_APPROVED", Map.of("plantName", "ข้าว", "refNo", "R10"));
        assertTrue(logStore.values().stream().anyMatch(l -> "WEB".equals(l.getChannel()) && "SENT".equals(l.getStatus())));
        assertTrue(logStore.values().stream().anyMatch(l -> "EMAIL".equals(l.getChannel()) && "SKIPPED".equals(l.getStatus())));
        verify(emailSender, never()).send(anyString(), anyString(), anyString());
    }); }
}
