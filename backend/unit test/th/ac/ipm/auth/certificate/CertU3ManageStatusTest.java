package th.ac.ipm.auth.certificate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import th.ac.ipm.auth.TestSummaryExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import th.ac.ipm.auth.certificate.dto.RenewalDecisionRequest;
import th.ac.ipm.auth.certificate.exception.CertException;
import th.ac.ipm.auth.certificate.model.Certificate;
import th.ac.ipm.auth.certificate.model.CertificateAuditLog;
import th.ac.ipm.auth.certificate.model.CertificateStatus;
import th.ac.ipm.auth.certificate.model.RenewalRequest;
import th.ac.ipm.auth.certificate.model.StoredFile;
import th.ac.ipm.auth.certificate.repository.CertificateAuditLogRepository;
import th.ac.ipm.auth.certificate.repository.CertificateRepository;
import th.ac.ipm.auth.certificate.repository.RenewalRequestRepository;
import th.ac.ipm.auth.certificate.repository.StoredFileRepository;
import th.ac.ipm.auth.certificate.security.CertUserPrincipal;
import th.ac.ipm.auth.certificate.security.DefaultCertAuthResolver;
import th.ac.ipm.auth.certificate.service.CertificateNumberGenerator;
import th.ac.ipm.auth.certificate.service.CertificateService;
import th.ac.ipm.auth.certificate.service.CertificateStatusCalculator;
import th.ac.ipm.auth.certificate.service.PdfQrService;
import th.ac.ipm.auth.certificate.service.PrivateFileStorageService;
import th.ac.ipm.auth.service.TokenSessionStore;

import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Use Case U3 (Certificate and Renewal System): Manage Status (Suspend / Revoke / Approve Renewal).
 */
@ExtendWith(TestSummaryExtension.class)
class CertU3ManageStatusTest {

    @TempDir
    Path tempDir;

    private static final byte[] VALID_PDF = "%PDF-1.4\n%evidence\n".getBytes();
    private final LocalDate fixedToday = LocalDate.of(2026, 12, 19);

    @SuppressWarnings("unchecked")
    private DefaultCertAuthResolver newAuthResolver() {
        ObjectProvider<MongoTemplate> emptyProvider = mock(ObjectProvider.class);
        TokenSessionStore store = new TokenSessionStore(emptyProvider);
        store.create("farmer-tok", "U-0003", "ประยูร ทำนาดี", "Farmer", false);
        store.create("verifier-tok", "U-0002", "วิภา ตรวจดี", "Verifier", false);
        return new DefaultCertAuthResolver(store);
    }

    private CertificateService newService(
            CertificateRepository certRepo,
            RenewalRequestRepository renewalRepo,
            CertificateAuditLogRepository auditRepo,
            StoredFileRepository fileRepo
    ) {
        CertificateStatusCalculator statusCalc = new CertificateStatusCalculator(
                Clock.fixed(fixedToday.atStartOfDay(CertificateStatusCalculator.BANGKOK_ZONE).toInstant(),
                        CertificateStatusCalculator.BANGKOK_ZONE)
        );
        return new CertificateService(
                certRepo,
                renewalRepo,
                auditRepo,
                statusCalc,
                mock(CertificateNumberGenerator.class),
                new PrivateFileStorageService(tempDir.toString(), fileRepo),
                new PdfQrService("http://localhost:5173", statusCalc)
        );
    }

    private Certificate sampleCert(String id, CertificateStatus status) {
        Certificate c = new Certificate();
        c.setId(id);
        c.setCertificateNumber("CERT-2569-00124");
        c.setFarmerId("U-0003");
        c.setFarmerName("ประยูร ทำนาดี");
        c.setStatus(status);
        c.setValidFrom(fixedToday.minusDays(30));
        c.setExpiryDate(fixedToday.plusDays(300));
        return c;
    }

    @Test
    @DisplayName("TC-11 เกษตรกรพยายามจัดการสถานะใบรับรอง ต้องคืน 403 Forbidden")
    void manageStatus_farmerRole_returns403() {
        DefaultCertAuthResolver auth = newAuthResolver();
        CertException ex = assertThrows(CertException.class, () -> auth.requireVerifier("Bearer farmer-tok"));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    @DisplayName("TC-12 ระงับหรือเพิกถอนโดยไม่แนบหลักฐานหรือเหตุผล ต้องคืน 400 Bad Request")
    void applyStatusAction_missingReasonOrEvidence_throws400() {
        CertificateRepository certRepo = mock(CertificateRepository.class);
        when(certRepo.findById("c-1")).thenReturn(Optional.of(sampleCert("c-1", CertificateStatus.ACTIVE)));

        CertificateService service = newService(certRepo, mock(RenewalRequestRepository.class),
                mock(CertificateAuditLogRepository.class), mock(StoredFileRepository.class));
        CertUserPrincipal verifier = new CertUserPrincipal("U-0002", "วิภา ตรวจดี", "Verifier");

        CertException ex = assertThrows(CertException.class,
                () -> service.applyStatusAction("c-1", "SUSPEND", "", null, verifier));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    @DisplayName("TC-13 Verifier ระงับชั่วคราวใบรับรอง ACTIVE พร้อมเหตุผลและหลักฐาน สำเร็จและบันทึก Audit Log")
    void applyStatusAction_suspendActiveWithEvidence_succeeds() {
        CertificateRepository certRepo = mock(CertificateRepository.class);
        CertificateAuditLogRepository auditRepo = mock(CertificateAuditLogRepository.class);
        StoredFileRepository fileRepo = mock(StoredFileRepository.class);

        when(certRepo.findById("c-1")).thenReturn(Optional.of(sampleCert("c-1", CertificateStatus.ACTIVE)));
        when(certRepo.save(any(Certificate.class))).thenAnswer(inv -> inv.getArgument(0));
        when(fileRepo.save(any(StoredFile.class))).thenAnswer(inv -> {
            StoredFile sf = inv.getArgument(0);
            sf.setId("ev-001");
            return sf;
        });

        CertificateService service = newService(certRepo, mock(RenewalRequestRepository.class), auditRepo, fileRepo);
        CertUserPrincipal verifier = newAuthResolver().requireVerifier("Bearer verifier-tok");
        MockMultipartFile evidence = new MockMultipartFile("evidence", "ev.pdf", "application/pdf", VALID_PDF);

        var updated = service.applyStatusAction("c-1", "SUSPEND", "พบการขยายพันธุ์ผิดเงื่อนไข", evidence, verifier);

        assertEquals(CertificateStatus.SUSPENDED, updated.status());
        verify(auditRepo).save(any(CertificateAuditLog.class));
    }

    @Test
    @DisplayName("TC-14 อนุมัติคำร้องต่ออายุเมื่อใบรับรองเดิมถูกระงับ ต้องคืน 409 Conflict")
    void decideRenewal_approveWhenOriginalSuspended_throws409() {
        CertificateRepository certRepo = mock(CertificateRepository.class);
        RenewalRequestRepository renewalRepo = mock(RenewalRequestRepository.class);

        RenewalRequest req = new RenewalRequest();
        req.setId("ren-1");
        req.setPreviousCertificateId("c-1");
        req.setStatus("PENDING_REVIEW");

        when(renewalRepo.findById("ren-1")).thenReturn(Optional.of(req));
        when(certRepo.findById("c-1")).thenReturn(Optional.of(sampleCert("c-1", CertificateStatus.SUSPENDED)));

        CertificateService service = newService(certRepo, renewalRepo,
                mock(CertificateAuditLogRepository.class), mock(StoredFileRepository.class));
        CertUserPrincipal verifier = new CertUserPrincipal("U-0002", "วิภา ตรวจดี", "Verifier");

        CertException ex = assertThrows(CertException.class,
                () -> service.decideRenewal("ren-1", new RenewalDecisionRequest("APPROVE", fixedToday.plusDays(365), "อนุมัติ"), verifier));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }
}
