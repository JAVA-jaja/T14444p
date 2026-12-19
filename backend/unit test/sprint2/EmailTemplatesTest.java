package th.ac.ipm.notification;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import th.ac.ipm.notification.controller.EmailTemplateController;
import th.ac.ipm.notification.model.*;
import th.ac.ipm.notification.repository.*;
import th.ac.ipm.notification.service.EmailTemplateService;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class EmailTemplatesTest {

    private static final List<String[]> RESULTS = new ArrayList<>();

    private EmailTemplateRepository templateRepo;
    private EmailTemplateVersionRepository versionRepo;
    private EmailTemplateService templateService;
    private EmailTemplateController controller;

    private Map<String, EmailTemplateEntity> templateStore;
    private List<EmailTemplateVersionEntity> versionStore;

    @BeforeEach
    void setUp() {
        templateStore = new ConcurrentHashMap<>();
        versionStore = Collections.synchronizedList(new ArrayList<>());

        templateRepo = mock(EmailTemplateRepository.class);
        versionRepo = mock(EmailTemplateVersionRepository.class);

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
            return versionStore.stream()
                    .filter(v -> tp.equals(v.getType()))
                    .sorted((a, b) -> Integer.compare(b.getVersion(), a.getVersion()))
                    .toList();
        });

        templateService = new EmailTemplateService(templateRepo, versionRepo);
        templateService.seedDefaults();
        controller = new EmailTemplateController(templateService);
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
        System.out.println("\n===== EmailTemplatesTest =====");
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
    @Test @Order(1) void tc01() { record("TC-01", "LoadTemplate_ValidType", () -> {
        List<EmailTemplateEntity> list = (List<EmailTemplateEntity>) controller.listTemplates("Admin").getBody();
        assertTrue(list.stream().anyMatch(t -> "CERT_EXPIRY".equals(t.getType()) && t.getSubject() != null && t.getBodyHtml() != null));
    }); }

    @Test @Order(2) void tc02() { record("TC-02", "LoadTemplate_NotFound", () -> {
        ResponseEntity<?> res = controller.previewTemplate("Admin", "UNKNOWN_TYPE", null);
        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
    }); }

    @Test @Order(3) void tc03() { record("TC-03", "SaveTemplate_Success", () -> {
        ResponseEntity<?> res = controller.updateTemplateByPath("Admin", "admin_1", "CERT_EXPIRY",
                new EmailTemplateController.TemplateUpdateRequest("CERT_EXPIRY", "หัวเรื่อง {{certNo}}", "<p>{{farmerName}}</p>"));
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals(1, versionStore.size());
    }); }

    @Test @Order(4) void tc04() { record("TC-04", "SaveTemplate_EmptySubject", () -> {
        ResponseEntity<?> res = controller.updateTemplateByPath("Admin", "admin_1", "CERT_EXPIRY",
                new EmailTemplateController.TemplateUpdateRequest("CERT_EXPIRY", "", "<p>เนื้อหา</p>"));
        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
    }); }

    @Test @Order(5) void tc05() { record("TC-05", "SaveTemplate_EmptyBody", () -> {
        ResponseEntity<?> res = controller.updateTemplateByPath("Admin", "admin_1", "CERT_EXPIRY",
                new EmailTemplateController.TemplateUpdateRequest("CERT_EXPIRY", "หัวเรื่อง", ""));
        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
    }); }

    @Test @Order(6) void tc06() { record("TC-06", "SaveTemplate_UnknownVariable", () -> {
        ResponseEntity<?> res = controller.updateTemplateByPath("Admin", "admin_1", "CERT_EXPIRY",
                new EmailTemplateController.TemplateUpdateRequest("CERT_EXPIRY", "หัวเรื่อง", "<p>{{unknownVar}}</p>"));
        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
    }); }

    @Test @Order(7) void tc07() { record("TC-07", "SaveTemplate_UnclosedVariable", () -> {
        ResponseEntity<?> res = controller.updateTemplateByPath("Admin", "admin_1", "CERT_EXPIRY",
                new EmailTemplateController.TemplateUpdateRequest("CERT_EXPIRY", "หัวเรื่อง", "<p>{{certNo</p>"));
        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
    }); }

    @Test @Order(8) void tc08() { record("TC-08", "SaveTemplate_ScriptInjection", () -> {
        ResponseEntity<?> res = controller.updateTemplateByPath("Admin", "admin_1", "CERT_EXPIRY",
                new EmailTemplateController.TemplateUpdateRequest("CERT_EXPIRY", "หัวเรื่อง", "<p>สวัสดี</p><script>alert(1)</script>"));
        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
    }); }

    @SuppressWarnings("unchecked")
    @Test @Order(9) void tc09() { record("TC-09", "Render_AllVariables", () -> {
        ResponseEntity<?> res = controller.previewTemplate("Admin", "CERT_EXPIRY",
                new EmailTemplateController.TemplatePreviewRequest(
                        "{{certNo}}",
                        "<p>{{certNo}} {{expiryDate}} {{daysLeft}} {{farmerName}} {{actionUrl}}</p>"));
        Map<String, Object> body = (Map<String, Object>) res.getBody();
        String html = String.valueOf(body.get("html"));
        assertFalse(html.contains("{{"));
    }); }

    @SuppressWarnings("unchecked")
    @Test @Order(10) void tc10() { record("TC-10", "Render_MissingValue", () -> {
        ResponseEntity<?> res = controller.previewTemplate("Admin", "CERT_EXPIRY",
                new EmailTemplateController.TemplatePreviewRequest("หัว", "<p>{{farmerName}}</p>"));
        Map<String, Object> body = (Map<String, Object>) res.getBody();
        assertFalse(String.valueOf(body.get("html")).contains("{{farmerName}}"));
    }); }

    @Test @Order(11) void tc11() { record("TC-11", "Preview_ShowsSampleData", () -> {
        int beforeVersion = templateStore.get("CERT_EXPIRY").getVersion();
        ResponseEntity<?> res = controller.previewTemplate("Admin", "CERT_EXPIRY",
                new EmailTemplateController.TemplatePreviewRequest("ตัวอย่าง {{certNo}}", "<p>{{farmerName}}</p>"));
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals(beforeVersion, templateStore.get("CERT_EXPIRY").getVersion());
        assertTrue(versionStore.isEmpty());
    }); }

    @Test @Order(12) void tc12() { record("TC-12", "Version_IncrementOnSave", () -> {
        controller.updateTemplateByPath("Admin", "admin_1", "CERT_EXPIRY",
                new EmailTemplateController.TemplateUpdateRequest("CERT_EXPIRY", "v2 {{certNo}}", "<p>v2</p>"));
        assertEquals(2, templateStore.get("CERT_EXPIRY").getVersion());
        assertEquals(1, versionStore.size());
        assertEquals(1, versionStore.get(0).getVersion());
    }); }

    @SuppressWarnings("unchecked")
    @Test @Order(13) void tc13() { record("TC-13", "Version_History_List", () -> {
        controller.updateTemplateByPath("Admin", "admin_1", "CERT_EXPIRY",
                new EmailTemplateController.TemplateUpdateRequest("CERT_EXPIRY", "v2", "<p>v2</p>"));
        controller.updateTemplateByPath("Admin", "admin_2", "CERT_EXPIRY",
                new EmailTemplateController.TemplateUpdateRequest("CERT_EXPIRY", "v3", "<p>v3</p>"));
        List<EmailTemplateVersionEntity> list = (List<EmailTemplateVersionEntity>) controller.listVersions("Admin", "CERT_EXPIRY").getBody();
        assertEquals(2, list.size());
        assertEquals(2, list.get(0).getVersion());
        assertEquals(1, list.get(1).getVersion());
    }); }

    @Test @Order(14) void tc14() { record("TC-14", "Permission_NonAdmin", () -> {
        assertEquals(HttpStatus.FORBIDDEN, controller.listTemplates("Farmer").getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, controller.updateTemplateByPath("Farmer", "f1", "CERT_EXPIRY",
                new EmailTemplateController.TemplateUpdateRequest("CERT_EXPIRY", "s", "b")).getStatusCode());
    }); }
}
