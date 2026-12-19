import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import th.ac.ipm.application.dto.ApplicationSaveRequest;
import th.ac.ipm.application.model.ApplicantInfo;
import th.ac.ipm.application.model.ApplicationDocumentItem;
import th.ac.ipm.application.model.ApplicationEntity;
import th.ac.ipm.application.model.ApplicationStatusLog;
import th.ac.ipm.application.model.PlantVarietyDetail;
import th.ac.ipm.application.repository.ApplicationRepository;
import th.ac.ipm.application.service.ApplicationService;
import th.ac.ipm.application.service.SequenceGeneratorService;

class ApplicationRegistrationTest {
    private ApplicationRepository repository;
    private SequenceGeneratorService sequences;
    private ApplicationService service;

    @BeforeEach
    void setUp() {
        repository = mock(ApplicationRepository.class);
        sequences = mock(SequenceGeneratorService.class);
        service = new ApplicationService(repository, sequences);

        AtomicInteger seq = new AtomicInteger(100);
        when(sequences.nextSequence(anyString())).thenAnswer(call -> seq.incrementAndGet());
        when(repository.save(any(ApplicationEntity.class))).thenAnswer(call -> call.getArgument(0));
    }

    private ApplicationSaveRequest validRequest(boolean submitNow, String citizenId) {
        ApplicationSaveRequest req = new ApplicationSaveRequest();
        req.setApplicationType("ขึ้นทะเบียนพันธุ์พืชใหม่");
        req.setApplicantId(1001);
        req.setApplicant(new ApplicantInfo(1001, "สมชาย ใจดี", citizenId, "081-234-5678", "99 หมู่ 4 จ.นนทบุรี"));
        req.setPlantVarietyDetail(new PlantVarietyDetail(
                null, null, "ข้าว", "ข้าวหอมทดสอบ 69", "Test Rice 69",
                "คัดเลือกสายพันธุ์บริสุทธิ์", "ต้นสูง 110 ซม.", "แปลงทดลอง จ.นนทบุรี"
        ));
        req.setDocuments(List.of(new ApplicationDocumentItem(
                null, null, "pp01.pdf", "/api/applications/files/pp01.pdf",
                "แบบคำขอรับรอง/ขึ้นทะเบียน (พ.พ. 1)", null, null, Instant.now()
        )));
        req.setSubmitNow(submitNow);
        return req;
    }

    @Test
    @DisplayName("TC-01 บันทึกร่างคำขอเป็น DRAFT (U3)")
    void savesApplicationAsDraft() {
        ApplicationEntity saved = service.create(validRequest(false, "1450900123456"));

        assertEquals("DRAFT", saved.getCurrentStatus());
        assertNull(saved.getSubmittedAt());
        assertNotNull(saved.getApplicationNo());
        assertEquals(1, saved.getStatusLogs().size());
        assertEquals("DRAFT", saved.getStatusLogs().get(0).getToStatus());
        verify(repository).save(same(saved));
    }

    @Test
    @DisplayName("TC-02 ยื่นคำขอสมบูรณ์เป็น SUBMITTED และสร้างเลขที่คำขอ (U4, U5)")
    void submitsCompleteApplication() {
        ApplicationEntity saved = service.create(validRequest(true, "1450900123456"));

        assertEquals("SUBMITTED", saved.getCurrentStatus());
        assertNotNull(saved.getSubmittedAt());
        assertTrue(saved.getApplicationNo().startsWith("APP-"));
        assertEquals(2, saved.getStatusLogs().size());
        assertEquals("SUBMITTED", saved.getStatusLogs().get(1).getToStatus());
    }

    @Test
    @DisplayName("TC-03 ปฏิเสธการยื่นเมื่อเลขบัตรประชาชนไม่ครบ 13 หลัก (U5)")
    void rejectsInvalidCitizenIdOnSubmit() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.create(validRequest(true, "12345")));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("TC-04 ส่งแก้ไขคำขอจาก NEED_REVISION เป็น RESUBMITTED (U8)")
    void resubmitsNeedRevisionApplication() {
        ApplicationEntity existing = new ApplicationEntity();
        existing.setApplicationId(1);
        existing.setApplicationNo("APP-2569-0001");
        existing.setApplicantId(1001);
        existing.setCurrentStatus("NEED_REVISION");
        existing.setDocuments(List.of(new ApplicationDocumentItem(
                10, 1, "old_blur.jpg", "/api/applications/files/old.jpg",
                "รูปถ่าย", "REJECTED", "ภาพไม่ชัด", Instant.now()
        )));
        existing.setStatusLogs(List.of(new ApplicationStatusLog(
                1, 1, "UNDER_REVIEW", "NEED_REVISION", 2001, "ขอไฟล์ใหม่", Instant.now()
        )));
        when(repository.findByApplicationId(1)).thenReturn(Optional.of(existing));

        ApplicationEntity updated = service.update(1, validRequest(true, "1450900123456"));

        assertEquals("RESUBMITTED", updated.getCurrentStatus());
        assertEquals("PENDING", updated.getDocuments().get(0).getVerifyStatus());
        assertEquals("RESUBMITTED", updated.getStatusLogs().get(updated.getStatusLogs().size() - 1).getToStatus());
    }

    @Test
    @DisplayName("TC-05 ยกเลิกคำขอที่รอตรวจพร้อมบันทึกเหตุผลและสถานะ CANCELLED (U6)")
    void cancelsPendingApplicationWithReason() {
        ApplicationEntity existing = new ApplicationEntity();
        existing.setApplicationId(2);
        existing.setApplicantId(1001);
        existing.setCurrentStatus("SUBMITTED");
        existing.setStatusLogs(List.of(new ApplicationStatusLog(
                1, 2, "DRAFT", "SUBMITTED", 1001, "ยื่นคำขอ", Instant.now()
        )));
        when(repository.findByApplicationId(2)).thenReturn(Optional.of(existing));

        ApplicationEntity cancelled = service.cancel(2, "ต้องการแก้ไขรายละเอียดพันธุ์พืชใหม่");

        assertEquals("CANCELLED", cancelled.getCurrentStatus());
        assertEquals("ต้องการแก้ไขรายละเอียดพันธุ์พืชใหม่", cancelled.getCancelReason());
        assertNotNull(cancelled.getCancelledAt());
        assertEquals("CANCELLED", cancelled.getStatusLogs().get(cancelled.getStatusLogs().size() - 1).getToStatus());
    }
}
