package th.ac.ipm.auth.certificate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import th.ac.ipm.auth.TestSummaryExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import th.ac.ipm.auth.certificate.exception.CertException;
import th.ac.ipm.auth.certificate.model.Certificate;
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

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Use Case U2 (Certificate and Renewal System): Create Renewal Request.
 */
@ExtendWith(TestSummaryExtension.class)
class CertU2CreateRenewalTest {

    @TempDir
    Path tempDir;

    private static final byte[] VALID_PDF = "%PDF-1.4\n%test\n".getBytes();
    private final LocalDate fixedToday = LocalDate.of(2026, 12, 19);

    @SuppressWarnings("unchecked")
    private DefaultCertAuthResolver newAuthResolver() {
        ObjectProvider<org.springframework.data.mongodb.core.MongoTemplate> emptyProvider = mock(ObjectProvider.class);
        TokenSessionStore store = new TokenSessionStore(emptyProvider);
        store.create("farmer-a-tok", "U-0003", "ประยูร ทำนาดี", "Farmer", false);
        store.create("verifier-tok", "U-0002", "วิภา ตรวจดี", "Verifier", false);
        return new DefaultCertAuthResolver(store);
    }

    private CertificateService newService(
            CertificateRepository certRepo,
            RenewalRequestRepository renewalRepo,
            StoredFileRepository fileRepo
    ) {
        CertificateStatusCalculator statusCalc = new CertificateStatusCalculator(
                Clock.fixed(fixedToday.atStartOfDay(CertificateStatusCalculator.BANGKOK_ZONE).toInstant(),
                        CertificateStatusCalculator.BANGKOK_ZONE)
        );
        PrivateFileStorageService fileStorage = new PrivateFileStorageService(tempDir.toString(), fileRepo);
        PdfQrService pdfQrService = new PdfQrService("http://localhost:5173", statusCalc);
        return new CertificateService(
                certRepo,
                renewalRepo,
                mock(CertificateAuditLogRepository.class),
                statusCalc,
                mock(CertificateNumberGenerator.class),
                fileStorage,
                pdfQrService
        );
    }

    private Certificate sampleCert(String id, String farmerId) {
        Certificate c = new Certificate();
        c.setId(id);
        c.setCertificateNumber("CERT-2569-00125");
        c.setFarmerId(farmerId);
        c.setFarmerName("ประยูร ทำนาดี");
        c.setVarietyId("pv-002");
        c.setVarietyName("ข้าวโพดหวานไฮบริกซ์ 3");
        c.setPlantingArea("8 ไร่ อ.ปากช่อง จ.นครราชสีมา");
        c.setStatus(CertificateStatus.ACTIVE);
        c.setValidFrom(fixedToday.minusDays(350));
        c.setExpiryDate(fixedToday.plusDays(15));
        return c;
    }

    @Test
    @DisplayName("TC-05 ไม่มี token เมื่อยื่นต่ออายุใบรับรอง ต้องคืน 401 Unauthorized")
    void submitRenewal_missingToken_returns401() {
        DefaultCertAuthResolver auth = newAuthResolver();
        CertException ex = assertThrows(CertException.class, () -> auth.requireFarmer(null));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
    }

    @Test
    @DisplayName("TC-06 ผู้ใช้ไม่ใช่ Farmer เมื่อยื่นต่ออายุ ต้องคืน 403 Forbidden")
    void submitRenewal_nonFarmerToken_returns403() {
        DefaultCertAuthResolver auth = newAuthResolver();
        CertException ex = assertThrows(CertException.class, () -> auth.requireFarmer("Bearer verifier-tok"));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    @DisplayName("TC-07 เกษตรกรคนอื่นยื่นต่ออายุใบรับรองที่ไม่ใช่ของตน ต้องคืน 403 Forbidden")
    void submitRenewal_otherFarmerCertificate_throws403() {
        CertificateRepository certRepo = mock(CertificateRepository.class);
        when(certRepo.findById("c-1")).thenReturn(Optional.of(sampleCert("c-1", "U-0003")));

        CertificateService service = newService(certRepo, mock(RenewalRequestRepository.class), mock(StoredFileRepository.class));
        CertUserPrincipal farmerB = new CertUserPrincipal("U-0004", "มาลี เกษตรไทย", "Farmer");

        CertException ex = assertThrows(CertException.class,
                () -> service.submitRenewal("c-1", "10 ไร่", "ขอต่ออายุ", null, farmerB));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    @DisplayName("TC-08 ยื่นต่ออายุซ้ำขณะมีคำร้อง PENDING_REVIEW ค้างอยู่ ต้องคืน 409 Conflict")
    void submitRenewal_duplicatePendingRequest_throws409() {
        CertificateRepository certRepo = mock(CertificateRepository.class);
        RenewalRequestRepository renewalRepo = mock(RenewalRequestRepository.class);
        when(certRepo.findById("c-1")).thenReturn(Optional.of(sampleCert("c-1", "U-0003")));
        when(renewalRepo.existsByPreviousCertificateIdAndStatus("c-1", "PENDING_REVIEW")).thenReturn(true);

        CertificateService service = newService(certRepo, renewalRepo, mock(StoredFileRepository.class));
        CertUserPrincipal farmerA = new CertUserPrincipal("U-0003", "ประยูร ทำนาดี", "Farmer");

        CertException ex = assertThrows(CertException.class,
                () -> service.submitRenewal("c-1", "10 ไร่", "ขอต่ออายุ", null, farmerA));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    @DisplayName("TC-09 แนบไฟล์ปลอมนามสกุลหรือขนาดเกิน 10MB ต้องคืน 400 Bad Request")
    void submitRenewal_invalidOrOversizedAttachment_throws400() {
        PrivateFileStorageService storage = new PrivateFileStorageService(tempDir.toString(), mock(StoredFileRepository.class));
        MockMultipartFile spoofed = new MockMultipartFile("attachments", "fake.pdf", "application/pdf", "plain text".getBytes());
        CertException spoofEx = assertThrows(CertException.class, () -> storage.storeSingle(spoofed, "U-0003", "RENEWAL_ATTACHMENT"));
        assertEquals(HttpStatus.BAD_REQUEST, spoofEx.getStatus());

        byte[] oversizedBytes = new byte[10 * 1024 * 1024 + 10];
        System.arraycopy(VALID_PDF, 0, oversizedBytes, 0, VALID_PDF.length);
        MockMultipartFile oversized = new MockMultipartFile("attachments", "big.pdf", "application/pdf", oversizedBytes);
        CertException sizeEx = assertThrows(CertException.class, () -> storage.storeSingle(oversized, "U-0003", "RENEWAL_ATTACHMENT"));
        assertEquals(HttpStatus.BAD_REQUEST, sizeEx.getStatus());
    }

    @Test
    @DisplayName("TC-10 Farmer เจ้าของใบรับรองยื่นต่ออายุพร้อมไฟล์ PDF ถูกต้อง สำเร็จและเก็บไฟล์นอก public path")
    void submitRenewal_validRequestWithPdf_savesAttachmentOutsidePublicPathAndReturnsPending() {
        CertificateRepository certRepo = mock(CertificateRepository.class);
        RenewalRequestRepository renewalRepo = mock(RenewalRequestRepository.class);
        StoredFileRepository fileRepo = mock(StoredFileRepository.class);
        when(certRepo.findById("c-1")).thenReturn(Optional.of(sampleCert("c-1", "U-0003")));
        when(renewalRepo.existsByPreviousCertificateIdAndStatus("c-1", "PENDING_REVIEW")).thenReturn(false);
        when(fileRepo.save(any(StoredFile.class))).thenAnswer(inv -> {
            StoredFile sf = inv.getArgument(0);
            sf.setId("file-001");
            return sf;
        });
        when(renewalRepo.save(any(RenewalRequest.class))).thenAnswer(inv -> {
            RenewalRequest rr = inv.getArgument(0);
            rr.setId("ren-001");
            return rr;
        });

        CertificateService service = newService(certRepo, renewalRepo, fileRepo);
        CertUserPrincipal farmerA = newAuthResolver().requireFarmer("Bearer farmer-a-tok");
        MockMultipartFile pdf = new MockMultipartFile("attachments", "renewal.pdf", "application/pdf", VALID_PDF);

        RenewalRequest created = service.submitRenewal("c-1", "10 ไร่ อ.ปากช่อง", "ยื่นต่ออายุล่วงหน้า", new MultipartFile[]{pdf}, farmerA);

        assertEquals("PENDING_REVIEW", created.getStatus());
        assertEquals(1, created.getAttachmentFileIds().size());
        assertEquals("file-001", created.getAttachmentFileIds().get(0));
        assertTrue(Files.exists(tempDir.resolve("private")));
    }
}
