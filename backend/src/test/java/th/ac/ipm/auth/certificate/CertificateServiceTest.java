package th.ac.ipm.auth.certificate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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
import th.ac.ipm.auth.certificate.security.CertUserPrincipal;
import th.ac.ipm.auth.certificate.service.CertificateIssuanceService;
import th.ac.ipm.auth.certificate.service.CertificateNumberGenerator;
import th.ac.ipm.auth.certificate.service.CertificateService;
import th.ac.ipm.auth.certificate.service.CertificateStatusCalculator;
import th.ac.ipm.auth.certificate.service.PdfQrService;
import th.ac.ipm.auth.certificate.service.PrivateFileStorageService;
import th.ac.ipm.auth.plant.model.PlantVariety;
import th.ac.ipm.auth.plant.repository.PlantVarietyRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CertificateServiceTest {

    @Mock private CertificateRepository certificateRepository;
    @Mock private RenewalRequestRepository renewalRepository;
    @Mock private CertificateAuditLogRepository auditLogRepository;
    @Mock private CertificateNumberGenerator numberGenerator;
    @Mock private PrivateFileStorageService fileStorageService;
    @Mock private PlantVarietyRepository plantVarietyRepository;

    private final LocalDate fixedToday = LocalDate.of(2026, 12, 8);
    private CertificateStatusCalculator statusCalculator;
    private PdfQrService pdfQrService;
    private CertificateService certService;
    private CertificateIssuanceService issuanceService;

    private CertUserPrincipal farmerA;
    private CertUserPrincipal farmerB;
    private CertUserPrincipal verifier;

    @BeforeEach
    void setUp() {
        statusCalculator = new CertificateStatusCalculator(
                Clock.fixed(fixedToday.atStartOfDay(CertificateStatusCalculator.BANGKOK_ZONE).toInstant(),
                        CertificateStatusCalculator.BANGKOK_ZONE)
        );
        pdfQrService = new PdfQrService("http://localhost:5173", statusCalculator);
        certService = new CertificateService(
                certificateRepository, renewalRepository, auditLogRepository,
                statusCalculator, numberGenerator, fileStorageService, pdfQrService
        );
        issuanceService = new CertificateIssuanceService(
                certificateRepository, auditLogRepository, plantVarietyRepository,
                numberGenerator, statusCalculator, pdfQrService
        );

        farmerA = new CertUserPrincipal("FARMER-001", "นายสมชาย ใจดี", "Farmer");
        farmerB = new CertUserPrincipal("FARMER-002", "นางมาลี รักษ์ดิน", "Farmer");
        verifier = new CertUserPrincipal("VERIFIER-001", "วิภา ตรวจดี", "Verifier");
    }

    @Test
    void issue_sameApplicationId_isIdempotentAndDoesNotDuplicate() {
        Certificate existing = sampleCert("c-1", "CERT-2569-00124", "FARMER-001", CertificateStatus.ACTIVE,
                fixedToday.minusDays(10), fixedToday.plusDays(100));
        when(certificateRepository.findByApplicationId("APP-001")).thenReturn(Optional.of(existing));

        Certificate result = issuanceService.issue(
                "APP-001", "FARMER-001", "นายสมชาย ใจดี", "รับรองพันธุ์พืชปลูก",
                "pv-001", "15 ไร่", fixedToday, fixedToday.plusDays(365)
        );

        assertSame(existing, result);
        verify(certificateRepository, never()).save(any());
        verify(numberGenerator, never()).nextNumber();
    }

    @Test
    void issue_newApplication_respectsCallerDates() {
        PlantVariety pv = new PlantVariety();
        pv.setId("pv-001");
        pv.setName("ข้าวหอมมะลิ 105");
        when(certificateRepository.findByApplicationId("APP-NEW")).thenReturn(Optional.empty());
        when(plantVarietyRepository.findById("pv-001")).thenReturn(Optional.of(pv));
        when(numberGenerator.nextNumber()).thenReturn("CERT-2569-00200");
        when(certificateRepository.save(any(Certificate.class))).thenAnswer(inv -> {
            Certificate c = inv.getArgument(0);
            if (c.getId() == null) c.setId("c-200");
            return c;
        });

        LocalDate validFrom = fixedToday.plusDays(1);
        LocalDate expiry = fixedToday.plusDays(180);
        Certificate issued = issuanceService.issue(
                "APP-NEW", "FARMER-001", "นายสมชาย ใจดี", "รับรองพันธุ์พืชปลูก",
                "pv-001", "10 ไร่", validFrom, expiry
        );

        assertEquals("CERT-2569-00200", issued.getCertificateNumber());
        assertEquals(validFrom, issued.getValidFrom());
        assertEquals(expiry, issued.getExpiryDate());
        verify(auditLogRepository).save(any(CertificateAuditLog.class));
    }

    @Test
    void farmerB_cannotAccessFarmerACertificate() {
        Certificate certA = sampleCert("c-a", "CERT-2569-00124", "FARMER-001", CertificateStatus.ACTIVE,
                fixedToday.minusDays(10), fixedToday.plusDays(100));
        when(certificateRepository.findById("c-a")).thenReturn(Optional.of(certA));

        CertException pdfEx = assertThrows(CertException.class, () -> certService.generatePdf("c-a", farmerB));
        assertEquals(HttpStatus.FORBIDDEN, pdfEx.getStatus());

        CertException prefillEx = assertThrows(CertException.class, () -> certService.getRenewalPrefill("c-a", farmerB));
        assertEquals(HttpStatus.FORBIDDEN, prefillEx.getStatus());

        CertException historyEx = assertThrows(CertException.class, () -> certService.getCertificateHistoryChain("c-a", farmerB));
        assertEquals(HttpStatus.FORBIDDEN, historyEx.getStatus());
    }

    @Test
    void submitRenewal_duplicatePendingRequest_throws409() {
        Certificate cert = sampleCert("c-1", "CERT-2569-00125", "FARMER-001", CertificateStatus.ACTIVE,
                fixedToday.minusDays(340), fixedToday.plusDays(15));
        when(certificateRepository.findById("c-1")).thenReturn(Optional.of(cert));
        when(renewalRepository.existsByPreviousCertificateIdAndStatus("c-1", "PENDING_REVIEW")).thenReturn(true);

        CertException ex = assertThrows(CertException.class,
                () -> certService.submitRenewal("c-1", "10 ไร่", "หมายเหตุ", null, farmerA));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("ใบรับรองนี้มีคำร้องต่ออายุที่รอพิจารณาแล้ว", ex.getMessage());
    }

    @Test
    void decideRenewal_approveUnexpired_startsNextDayAndLinksPrevious() {
        LocalDate oldExpiry = fixedToday.plusDays(15);
        Certificate original = sampleCert("c-1", "CERT-2569-00125", "FARMER-001", CertificateStatus.ACTIVE,
                fixedToday.minusDays(340), oldExpiry);

        RenewalRequest req = new RenewalRequest();
        req.setId("ren-1");
        req.setPreviousCertificateId("c-1");
        req.setPreviousCertificateNumber("CERT-2569-00125");
        req.setFarmerId("FARMER-001");
        req.setFarmerName("นายสมชาย ใจดี");
        req.setPlantingArea("12 ไร่");
        req.setStatus("PENDING_REVIEW");

        when(renewalRepository.findById("ren-1")).thenReturn(Optional.of(req));
        when(certificateRepository.findById("c-1")).thenReturn(Optional.of(original));
        when(certificateRepository.existsByPreviousCertificateId("c-1")).thenReturn(false);
        when(numberGenerator.nextNumber()).thenReturn("CERT-2569-00142");
        when(certificateRepository.save(any(Certificate.class))).thenAnswer(inv -> {
            Certificate c = inv.getArgument(0);
            if (c.getId() == null) c.setId("c-new");
            return c;
        });
        when(renewalRepository.save(any(RenewalRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        LocalDate nextExpiry = oldExpiry.plusYears(1);
        RenewalRequest approved = certService.decideRenewal(
                "ren-1", new RenewalDecisionRequest("APPROVE", nextExpiry, "ผ่านการตรวจแปลง"), verifier
        );

        assertEquals("APPROVED", approved.getStatus());
        assertEquals("c-new", approved.getNewCertificateId());

        ArgumentCaptor<Certificate> certCaptor = ArgumentCaptor.forClass(Certificate.class);
        verify(certificateRepository, atLeastOnce()).save(certCaptor.capture());
        Certificate created = certCaptor.getValue();
        assertNull(created.getApplicationId());
        assertEquals("c-1", created.getPreviousCertificateId());
        assertEquals(oldExpiry.plusDays(1), created.getValidFrom());
        assertEquals(nextExpiry, created.getExpiryDate());
    }

    @Test
    void decideRenewal_approveWhenOriginalSuspended_throws409() {
        Certificate suspended = sampleCert("c-1", "CERT-2569-00130", "FARMER-001", CertificateStatus.SUSPENDED,
                fixedToday.minusDays(30), fixedToday.plusDays(15));
        RenewalRequest req = new RenewalRequest();
        req.setId("ren-1");
        req.setPreviousCertificateId("c-1");
        req.setStatus("PENDING_REVIEW");

        when(renewalRepository.findById("ren-1")).thenReturn(Optional.of(req));
        when(certificateRepository.findById("c-1")).thenReturn(Optional.of(suspended));

        CertException ex = assertThrows(CertException.class, () -> certService.decideRenewal(
                "ren-1", new RenewalDecisionRequest("APPROVE", fixedToday.plusYears(1), null), verifier));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void applyStatusAction_enforcesTransitionTableAndEvidence() {
        Certificate active = sampleCert("c-1", "CERT-2569-00124", "FARMER-001", CertificateStatus.ACTIVE,
                fixedToday.minusDays(10), fixedToday.plusDays(100));
        when(certificateRepository.findById("c-1")).thenReturn(Optional.of(active));

        MockMultipartFile evidence = new MockMultipartFile("evidence", "doc.pdf", "application/pdf", "%PDF-1.4".getBytes());

        // Missing reason -> 400
        CertException missingReason = assertThrows(CertException.class,
                () -> certService.applyStatusAction("c-1", "SUSPEND", "   ", evidence, verifier));
        assertEquals(HttpStatus.BAD_REQUEST, missingReason.getStatus());

        // Invalid transition: SUSPEND on already SUSPENDED -> 409
        active.setStatus(CertificateStatus.SUSPENDED);
        CertException badTransition = assertThrows(CertException.class,
                () -> certService.applyStatusAction("c-1", "SUSPEND", "เหตุผล", evidence, verifier));
        assertEquals(HttpStatus.CONFLICT, badTransition.getStatus());

        // Valid transition: SUSPENDED -> REVOKED
        StoredFile stored = new StoredFile();
        stored.setId("ev-1");
        when(fileStorageService.storeSingle(evidence, "VERIFIER-001", "REVOKE_EVIDENCE")).thenReturn(stored);
        when(certificateRepository.save(any(Certificate.class))).thenAnswer(inv -> inv.getArgument(0));

        var updated = certService.applyStatusAction("c-1", "REVOKE", "ผิดเงื่อนไขร้ายแรง", evidence, verifier);
        assertEquals(CertificateStatus.REVOKED, updated.status());
        assertEquals("ev-1", updated.evidenceFileId());
        verify(auditLogRepository).save(any(CertificateAuditLog.class));
    }

    private Certificate sampleCert(String id, String num, String farmerId, CertificateStatus status, LocalDate validFrom, LocalDate expiry) {
        Certificate c = new Certificate();
        c.setId(id);
        c.setCertificateNumber(num);
        c.setFarmerId(farmerId);
        c.setFarmerName("นายสมชาย ใจดี");
        c.setVarietyId("pv-001");
        c.setVarietyName("ข้าวหอมมะลิ 105");
        c.setPlantingArea("15 ไร่");
        c.setStatus(status);
        c.setIssueDate(validFrom);
        c.setValidFrom(validFrom);
        c.setExpiryDate(expiry);
        return c;
    }
}
