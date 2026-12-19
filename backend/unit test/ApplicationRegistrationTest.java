import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.ClassOrderer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestClassOrder;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.application.controller.ApplicationController;
import th.ac.ipm.application.dto.ApplicationSaveRequest;
import th.ac.ipm.application.dto.CancelApplicationRequest;
import th.ac.ipm.application.dto.UploadedFileResponse;
import th.ac.ipm.application.model.ApplicantInfo;
import th.ac.ipm.application.model.ApplicationDocumentItem;
import th.ac.ipm.application.model.ApplicationEntity;
import th.ac.ipm.application.model.ApplicationStatusLog;
import th.ac.ipm.application.model.PlantVarietyDetail;
import th.ac.ipm.application.repository.ApplicationRepository;
import th.ac.ipm.application.service.ApplicationService;
import th.ac.ipm.application.service.FileStorageService;
import th.ac.ipm.application.service.SequenceGeneratorService;
import th.ac.ipm.auth.platform.UseCaseTablePrinter;

/**
 * Unit Tests for Subsystem 1: Plant Variety Registration & Certification Application (U1-U10)
 *
 * Run this suite: .\mvnw.cmd test -Dtest=ApplicationRegistrationTest
 */
@DisplayName("Plant Variety Application Registration System (U1-U10)")
@TestClassOrder(ClassOrderer.OrderAnnotation.class)
@ExtendWith(UseCaseTablePrinter.class)
class ApplicationRegistrationTest {

    @TempDir
    Path tempUploadDir;

    final List<ApplicationEntity> appRows = new ArrayList<>();
    final ApplicationRepository repository = mock(ApplicationRepository.class);
    final SequenceGeneratorService sequences = mock(SequenceGeneratorService.class);

    ApplicationService service;
    FileStorageService fileStorageService;
    ApplicationController controller;

    @BeforeEach
    void setUp() {
        appRows.clear();
        fileStorageService = new FileStorageService(tempUploadDir.toString());
        service = new ApplicationService(repository, sequences);
        controller = new ApplicationController(service, fileStorageService);

        Map<String, AtomicInteger> counters = new LinkedHashMap<>();
        when(sequences.nextSequence(anyString())).thenAnswer(i ->
                counters.computeIfAbsent(i.getArgument(0), k -> new AtomicInteger(0)).incrementAndGet()
        );
        when(repository.findAllByOrderByUpdatedAtDesc()).thenAnswer(i ->
                appRows.stream()
                        .sorted(Comparator.comparing(ApplicationEntity::getUpdatedAt,
                                Comparator.nullsLast(Comparator.reverseOrder())))
                        .toList()
        );
        when(repository.findByApplicationId(any())).thenAnswer(i -> {
            Integer id = i.getArgument(0);
            return appRows.stream().filter(a -> id.equals(a.getApplicationId())).findFirst();
        });
        when(repository.save(any(ApplicationEntity.class))).thenAnswer(i -> {
            ApplicationEntity entity = i.getArgument(0);
            appRows.removeIf(a -> entity.getApplicationId().equals(a.getApplicationId()));
            appRows.add(entity);
            return entity;
        });
    }

    static ApplicationSaveRequest buildRequest(String type, boolean submitNow) {
        ApplicationSaveRequest req = new ApplicationSaveRequest();
        req.setApplicationType(type);
        req.setApplicantId(1001);
        req.setApplicant(new ApplicantInfo(
                1001, "  สมชาย ใจดี  ", "1450900123456", "081-234-5678", "99 หมู่ 4 จ.นนทบุรี"
        ));
        req.setPlantVarietyDetail(new PlantVarietyDetail(
                null, null, "ข้าว", "ข้าวหอมทดสอบ 69", "Hom Test 69",
                "คัดเลือกสายพันธุ์บริสุทธิ์", "ลำต้นสูง 110 ซม. เมล็ดเรียวยาว", "แปลงทดลอง ต.บางใหญ่ จ.นนทบุรี"
        ));
        req.setDocuments(List.of(new ApplicationDocumentItem(
                null, null, "pp01.pdf", "/api/applications/files/pp01.pdf",
                "แบบคำขอรับรอง/ขึ้นทะเบียน (พ.พ. 1)", null, null, Instant.now()
        )));
        req.setSubmitNow(submitNow);
        return req;
    }

    static void assertRejected(HttpStatus status, String keyword, Executable action) {
        ResponseStatusException err = assertThrows(ResponseStatusException.class, action);
        assertEquals(status, err.getStatusCode());
        assertTrue(err.getReason() != null && err.getReason().contains(keyword),
                () -> "ข้อความที่ได้รับ: " + err.getReason());
    }

    static ApplicationEntity seededApp(int id, String status, String docStatus, String docUrl) {
        ApplicationEntity e = new ApplicationEntity();
        e.setApplicationId(id);
        e.setApplicationNo("APP-2569-000" + id);
        e.setApplicantId(1001);
        e.setApplicant(new ApplicantInfo(1001, "สมชาย ใจดี", "1450900123456", "081-234-5678", "99 หมู่ 4 จ.นนทบุรี"));
        e.setApplicationType("ขึ้นทะเบียนพันธุ์พืชใหม่");
        e.setCurrentStatus(status);
        e.setCreatedAt(Instant.parse("2026-11-10T08:00:00Z"));
        e.setUpdatedAt(Instant.parse("2026-11-12T08:00:00Z"));
        if (!"DRAFT".equals(status)) {
            e.setSubmittedAt(Instant.parse("2026-11-11T09:00:00Z"));
        }
        e.setPlantVarietyDetail(new PlantVarietyDetail(
                10, id, "ข้าว", "ข้าวหอมทดสอบ 69", "Hom Test 69",
                "คัดเลือกสายพันธุ์บริสุทธิ์", "ลำต้นสูง 110 ซม.", "แปลงทดลอง จ.นนทบุรี"
        ));
        e.setDocuments(new ArrayList<>(List.of(new ApplicationDocumentItem(
                10, id, "photo.jpg", docUrl, "รูปถ่าย", docStatus,
                "REJECTED".equals(docStatus) ? "ภาพไม่ชัดเจน" : "", Instant.now()
        ))));
        e.setStatusLogs(new ArrayList<>(List.of(new ApplicationStatusLog(
                1, id, "DRAFT", status, 1001, "บันทึกสถานะเริ่มต้น", Instant.now()
        ))));
        return e;
    }

    /* ================================ U1 ================================ */
    @Nested @Order(1) @TestMethodOrder(MethodOrderer.DisplayName.class)
    @DisplayName("U1 Fill Plant Variety Application Form (Form P.P. 01)")
    class U1 {
        @Test @DisplayName("Accepts valid application types, trims fields, and rejects unknown type")
        void validatesApplicationTypesAndTrimsFields() {
            List<String> types = List.of(
                    "ขึ้นทะเบียนพันธุ์พืชใหม่",
                    "ขอรับรองพันธุ์พืชพื้นเมืองเฉพาะถิ่น",
                    "ขอรับรองพันธุ์พืชป่า",
                    "ขอต่ออายุใบสำคัญการขึ้นทะเบียน"
            );
            for (String type : types) {
                ApplicationEntity saved = controller.create(buildRequest(type, false));
                assertEquals(type, saved.getApplicationType());
                assertEquals("สมชาย ใจดี", saved.getApplicant().getFullName());
            }
            assertEquals(4, appRows.size());
            assertRejected(HttpStatus.BAD_REQUEST, "ประเภทคำขอไม่ถูกต้อง",
                    () -> controller.create(buildRequest("INVALID_TYPE", false)));
        }
    }

    /* ================================ U2 ================================ */
    @Nested @Order(2) @TestMethodOrder(MethodOrderer.DisplayName.class)
    @DisplayName("U2 Upload Supporting Documents and Plant Photos")
    class U2 {
        @Test @DisplayName("Uploads valid PDF file and serves it back")
        void uploadsAndServesValidPdfFile() {
            MockMultipartFile pdf = new MockMultipartFile(
                    "file", "pp01.pdf", MediaType.APPLICATION_PDF_VALUE,
                    "%PDF-1.4\n%SeedRights".getBytes(StandardCharsets.UTF_8)
            );
            UploadedFileResponse uploaded = controller.uploadFile(pdf);

            assertEquals("pp01.pdf", uploaded.fileName());
            assertEquals("PDF", uploaded.fileType());
            assertTrue(uploaded.fileUrl().startsWith("/api/applications/files/"));

            String storedName = uploaded.fileUrl().substring("/api/applications/files/".length());
            ResponseEntity<?> served = controller.serveFile(storedName);
            assertEquals(HttpStatus.OK, served.getStatusCode());
        }

        @Test @DisplayName("Rejects empty/.exe files, path traversal, and missing files")
        void rejectsInvalidUploadAndUnsafeOrMissingServe() {
            MockMultipartFile empty = new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]);
            MockMultipartFile exe = new MockMultipartFile("file", "virus.exe", "application/octet-stream", new byte[] {1, 2});

            assertRejected(HttpStatus.BAD_REQUEST, "กรุณาเลือกไฟล์", () -> controller.uploadFile(empty));
            assertRejected(HttpStatus.BAD_REQUEST, "ชนิดไฟล์ไม่รองรับ", () -> controller.uploadFile(exe));
            assertRejected(HttpStatus.BAD_REQUEST, "ชื่อไฟล์ไม่ถูกต้อง", () -> controller.serveFile("..secret.pdf"));
            assertRejected(HttpStatus.NOT_FOUND, "ไม่พบไฟล์", () -> controller.serveFile("missing.pdf"));
        }
    }

    /* ================================ U3 ================================ */
    @Nested @Order(3) @TestMethodOrder(MethodOrderer.DisplayName.class)
    @DisplayName("U3 Save Application as Draft")
    class U3 {
        @Test @DisplayName("Saves partial draft and updates existing draft without submitting")
        void savesAndUpdatesDraft() {
            ApplicationSaveRequest draftReq = new ApplicationSaveRequest();
            draftReq.setApplicationType("ขึ้นทะเบียนพันธุ์พืชใหม่");
            draftReq.setSubmitNow(false);

            ApplicationEntity saved = controller.create(draftReq);
            assertEquals("DRAFT", saved.getCurrentStatus());
            assertNull(saved.getSubmittedAt());
            assertEquals("DRAFT", saved.getStatusLogs().get(0).getToStatus());

            ApplicationSaveRequest editReq = buildRequest("ขึ้นทะเบียนพันธุ์พืชใหม่", false);
            editReq.getPlantVarietyDetail().setVarietyNameTH("ข้าวหอมปรับปรุงใหม่");

            ApplicationEntity updated = controller.update(saved.getApplicationId(), editReq);
            assertEquals("DRAFT", updated.getCurrentStatus());
            assertEquals("ข้าวหอมปรับปรุงใหม่", updated.getPlantVarietyDetail().getVarietyNameTH());
        }
    }

    /* ================================ U4 ================================ */
    @Nested @Order(4) @TestMethodOrder(MethodOrderer.DisplayName.class)
    @DisplayName("U4 Submit Application")
    class U4 {
        @Test @DisplayName("Submits new application and existing draft as SUBMITTED")
        void submitsNewAndDraftApplication() {
            ApplicationEntity saved = controller.create(buildRequest("ขึ้นทะเบียนพันธุ์พืชใหม่", true));
            assertEquals("SUBMITTED", saved.getCurrentStatus());
            assertNotNull(saved.getSubmittedAt());
            assertTrue(saved.getApplicationNo().startsWith("APP-"));
            assertEquals(2, saved.getStatusLogs().size());
            assertEquals("SUBMITTED", saved.getStatusLogs().get(1).getToStatus());

            appRows.add(seededApp(99, "DRAFT", "PENDING", "/api/applications/files/a.jpg"));
            ApplicationEntity submitted = controller.update(99, buildRequest("ขึ้นทะเบียนพันธุ์พืชใหม่", true));
            assertEquals("SUBMITTED", submitted.getCurrentStatus());
            assertNotNull(submitted.getSubmittedAt());
        }
    }

    /* ================================ U5 ================================ */
    @Nested @Order(5) @TestMethodOrder(MethodOrderer.DisplayName.class)
    @DisplayName("U5 Validate Application Data Completeness")
    class U5 {
        @Test @DisplayName("Rejects invalid citizen ID (not 13 digits) without saving")
        void rejectsInvalidCitizenId() {
            ApplicationSaveRequest req = buildRequest("ขึ้นทะเบียนพันธุ์พืชใหม่", true);
            req.getApplicant().setCitizenId("12345");
            assertRejected(HttpStatus.BAD_REQUEST, "13 หลัก", () -> controller.create(req));
            verify(repository, never()).save(any());
        }

        @Test @DisplayName("Rejects incomplete applicant, variety detail, or missing documents")
        void rejectsIncompleteSubmissionData() {
            ApplicationSaveRequest noName = buildRequest("ขึ้นทะเบียนพันธุ์พืชใหม่", true);
            noName.getApplicant().setFullName("");
            assertRejected(HttpStatus.BAD_REQUEST, "กรุณากรอกข้อมูลผู้ยื่นคำขอ", () -> controller.create(noName));

            ApplicationSaveRequest noVariety = buildRequest("ขึ้นทะเบียนพันธุ์พืชใหม่", true);
            noVariety.getPlantVarietyDetail().setVarietyNameTH("");
            assertRejected(HttpStatus.BAD_REQUEST, "รายละเอียดพันธุ์พืช", () -> controller.create(noVariety));

            ApplicationSaveRequest noDocs = buildRequest("ขึ้นทะเบียนพันธุ์พืชใหม่", true);
            noDocs.setDocuments(List.of());
            assertRejected(HttpStatus.BAD_REQUEST, "อย่างน้อย 1 ไฟล์", () -> controller.create(noDocs));
        }
    }

    /* ================================ U6 ================================ */
    @Nested @Order(6) @TestMethodOrder(MethodOrderer.DisplayName.class)
    @DisplayName("U6 Cancel Pending Application")
    class U6 {
        @Test @DisplayName("Cancels SUBMITTED application to CANCELLED with reason")
        void cancelsSubmittedApplicationWithReason() {
            appRows.add(seededApp(1, "SUBMITTED", "PENDING", "/api/applications/files/a.jpg"));

            ApplicationEntity cancelled = controller.cancel(1, new CancelApplicationRequest(null, "กรอกข้อมูลพันธุ์พืชผิด"));
            assertEquals("CANCELLED", cancelled.getCurrentStatus());
            assertEquals("กรอกข้อมูลพันธุ์พืชผิด", cancelled.getCancelReason());
            assertNotNull(cancelled.getCancelledAt());
        }

        @Test @DisplayName("Rejects cancellation without reason (400) or when APPROVED (409)")
        void rejectsInvalidCancellation() {
            appRows.add(seededApp(1, "SUBMITTED", "PENDING", "/api/applications/files/a.jpg"));
            assertRejected(HttpStatus.BAD_REQUEST, "เหตุผลการยกเลิก",
                    () -> controller.cancel(1, new CancelApplicationRequest("", "")));

            appRows.add(seededApp(2, "APPROVED", "PASSED", "/api/applications/files/b.jpg"));
            assertRejected(HttpStatus.CONFLICT, "ไม่สามารถยกเลิกคำขอ",
                    () -> controller.cancel(2, new CancelApplicationRequest("ขอยกเลิก", null)));
        }
    }

    /* ================================ U7 ================================ */
    @Nested @Order(7) @TestMethodOrder(MethodOrderer.DisplayName.class)
    @DisplayName("U7 Track Status and Application Timeline")
    class U7 {
        @Test @DisplayName("Filters applications by query/type/status and records StatusLogs")
        void filtersApplicationsAndRecordsStatusLogs() {
            ApplicationEntity a1 = seededApp(1, "SUBMITTED", "PENDING", "/api/applications/files/a.jpg");
            ApplicationEntity a2 = seededApp(2, "NEED_REVISION", "REJECTED", "/api/applications/files/b.jpg");
            a2.setApplicationType("ขอรับรองพันธุ์พืชป่า");
            a2.getPlantVarietyDetail().setVarietyNameTH("ยางนาป่า 01");
            appRows.addAll(List.of(a1, a2));

            List<ApplicationEntity> filtered = controller.list("ยางนา", "ขอรับรองพันธุ์พืชป่า", "NEED_REVISION");
            assertEquals(1, filtered.size());
            assertEquals(2, filtered.get(0).getApplicationId());

            ApplicationEntity created = controller.create(buildRequest("ขึ้นทะเบียนพันธุ์พืชใหม่", true));
            ApplicationEntity cancelled = controller.cancel(
                    created.getApplicationId(), new CancelApplicationRequest("ยกเลิกทดสอบ", null)
            );
            List<String> transitions = cancelled.getStatusLogs().stream().map(ApplicationStatusLog::getToStatus).toList();
            assertEquals(List.of("DRAFT", "SUBMITTED", "CANCELLED"), transitions);
        }
    }

    /* ================================ U8 ================================ */
    @Nested @Order(8) @TestMethodOrder(MethodOrderer.DisplayName.class)
    @DisplayName("U8 Resubmit Revised Documents")
    class U8 {
        @Test @DisplayName("Replaces rejected file and resubmits as RESUBMITTED")
        void resubmitsAfterReplacingRejectedDocument() {
            appRows.add(seededApp(1, "NEED_REVISION", "REJECTED", "/api/applications/files/old-blur.jpg"));

            ApplicationSaveRequest fixReq = buildRequest("ขึ้นทะเบียนพันธุ์พืชใหม่", true);
            fixReq.setDocuments(List.of(new ApplicationDocumentItem(
                    10, 1, "photo-hd.jpg", "/api/applications/files/new-hd.jpg",
                    "รูปถ่าย", null, null, Instant.now()
            )));

            ApplicationEntity resubmitted = controller.update(1, fixReq);
            assertEquals("RESUBMITTED", resubmitted.getCurrentStatus());
            assertEquals("PENDING", resubmitted.getDocuments().get(0).getVerifyStatus());
            assertEquals("", resubmitted.getDocuments().get(0).getOfficerRemark());
        }

        @Test @DisplayName("Rejects unchanged REJECTED document (400) and SUBMITTED edit (409)")
        void rejectsInvalidResubmitAndEditWhenSubmitted() {
            appRows.add(seededApp(1, "NEED_REVISION", "REJECTED", "/api/applications/files/old-blur.jpg"));
            ApplicationSaveRequest sameFileReq = buildRequest("ขึ้นทะเบียนพันธุ์พืชใหม่", true);
            sameFileReq.setDocuments(List.of(new ApplicationDocumentItem(
                    10, 1, "photo.jpg", "/api/applications/files/old-blur.jpg",
                    "รูปถ่าย", null, null, Instant.now()
            )));
            assertRejected(HttpStatus.BAD_REQUEST, "ยังมีเอกสารที่ไม่ผ่านการตรวจสอบ",
                    () -> controller.update(1, sameFileReq));

            appRows.add(seededApp(2, "SUBMITTED", "PENDING", "/api/applications/files/a.jpg"));
            assertRejected(HttpStatus.CONFLICT, "ไม่สามารถแก้ไขได้",
                    () -> controller.update(2, buildRequest("ขึ้นทะเบียนพันธุ์พืชใหม่", true)));
        }
    }

    /* ================================ U9 ================================ */
    @Nested @Order(9) @TestMethodOrder(MethodOrderer.DisplayName.class)
    @DisplayName("U9 Generate Application Receipt Summary")
    class U9 {
        @Test @DisplayName("Returns complete payload for electronic application receipt")
        void returnsCompleteReceiptSummaryPayload() {
            ApplicationEntity submitted = controller.create(buildRequest("ขึ้นทะเบียนพันธุ์พืชใหม่", true));
            ApplicationEntity receiptData = controller.getById(submitted.getApplicationId());

            assertNotNull(receiptData.getApplicationNo());
            assertNotNull(receiptData.getSubmittedAt());
            assertEquals("สมชาย ใจดี", receiptData.getApplicant().getFullName());
            assertEquals("ข้าวหอมทดสอบ 69", receiptData.getPlantVarietyDetail().getVarietyNameTH());
            assertEquals(1, receiptData.getDocuments().size());
        }
    }

    /* ================================ U10 ================================ */
    @Nested @Order(10) @TestMethodOrder(MethodOrderer.DisplayName.class)
    @DisplayName("U10 View Application Details and Attachments")
    class U10 {
        @Test @DisplayName("Views details with officer remarks and returns 404 when missing")
        void viewsDetailsAndThrowsNotFoundWhenMissing() {
            appRows.add(seededApp(1, "NEED_REVISION", "REJECTED", "/api/applications/files/old-blur.jpg"));

            ApplicationEntity detail = controller.getById(1);
            assertEquals("APP-2569-0001", detail.getApplicationNo());
            assertEquals("ภาพไม่ชัดเจน", detail.getDocuments().get(0).getOfficerRemark());

            assertRejected(HttpStatus.NOT_FOUND, "ไม่พบข้อมูลใบคำขอ", () -> controller.getById(999));
        }
    }
}
