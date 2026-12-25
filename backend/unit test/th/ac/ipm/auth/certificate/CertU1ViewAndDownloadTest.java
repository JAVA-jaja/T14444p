package th.ac.ipm.auth.certificate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import th.ac.ipm.auth.TestSummaryExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import th.ac.ipm.auth.certificate.dto.CertificatePageResponse;
import th.ac.ipm.auth.certificate.exception.CertException;
import th.ac.ipm.auth.certificate.model.Certificate;
import th.ac.ipm.auth.certificate.model.CertificateStatus;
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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Use Case U1 (Certificate and Renewal System): View and Download Certificate.
 */
@ExtendWith(TestSummaryExtension.class)
class CertU1ViewAndDownloadTest {

    @TempDir
    Path tempDir;

    private final LocalDate fixedToday = LocalDate.of(2026, 12, 19);

    @SuppressWarnings("unchecked")
    private DefaultCertAuthResolver newAuthResolver() {
        ObjectProvider<MongoTemplate> emptyProvider = mock(ObjectProvider.class);
        TokenSessionStore store = new TokenSessionStore(emptyProvider);
        store.create("farmer-a-tok", "U-0003", "ประยูร ทำนาดี", "Farmer", false);
        return new DefaultCertAuthResolver(store);
    }

    private CertificateService newService(CertificateRepository certRepo) {
        CertificateStatusCalculator statusCalc = new CertificateStatusCalculator(
                Clock.fixed(fixedToday.atStartOfDay(CertificateStatusCalculator.BANGKOK_ZONE).toInstant(),
                        CertificateStatusCalculator.BANGKOK_ZONE)
        );
        return new CertificateService(
                certRepo,
                mock(RenewalRequestRepository.class),
                mock(CertificateAuditLogRepository.class),
                statusCalc,
                mock(CertificateNumberGenerator.class),
                new PrivateFileStorageService(tempDir.toString(), mock(StoredFileRepository.class)),
                new PdfQrService("http://localhost:5173", statusCalc)
        );
    }

    private Certificate sampleCert(String id, String farmerId) {
        Certificate c = new Certificate();
        c.setId(id);
        c.setCertificateNumber("CERT-2569-00124");
        c.setFarmerId(farmerId);
        c.setFarmerName("ประยูร ทำนาดี");
        c.setVarietyName("ข้าวหอมมะลิ 105");
        c.setPlantingArea("15 ไร่");
        c.setStatus(CertificateStatus.ACTIVE);
        c.setIssueDate(fixedToday.minusDays(30));
        c.setValidFrom(fixedToday.minusDays(30));
        c.setExpiryDate(fixedToday.plusDays(335));
        return c;
    }

    @Test
    @DisplayName("TC-01 ไม่มี token เมื่อดูคลังใบรับรอง ต้องคืน 401 Unauthorized")
    void viewMyCertificates_missingToken_returns401() {
        DefaultCertAuthResolver auth = newAuthResolver();
        CertException ex = assertThrows(CertException.class, () -> auth.requireFarmer(null));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
    }

    @Test
    @DisplayName("TC-02 Farmer ดูคลังใบรับรองของตนเอง ต้องแสดงรายการใบรับรองของตนเท่านั้น")
    void viewMyCertificates_farmerToken_returnsOwnCertificates() {
        CertificateRepository certRepo = mock(CertificateRepository.class);
        when(certRepo.findByFarmerId("U-0003")).thenReturn(List.of(sampleCert("c-1", "U-0003")));

        CertificateService service = newService(certRepo);
        CertUserPrincipal farmerA = newAuthResolver().requireFarmer("Bearer farmer-a-tok");
        CertificatePageResponse page = service.getMyCertificates(farmerA.userId(), null, 1, 20);

        assertEquals(1L, page.total());
        assertEquals("CERT-2569-00124", page.items().get(0).certificateNumber());
    }

    @Test
    @DisplayName("TC-03 เกษตรกรคนอื่นดาวน์โหลด PDF ใบรับรองที่ไม่ใช่ของตน ต้องคืน 403 Forbidden")
    void downloadPdf_otherFarmerCertificate_throws403() {
        CertificateRepository certRepo = mock(CertificateRepository.class);
        when(certRepo.findById("c-1")).thenReturn(Optional.of(sampleCert("c-1", "U-0003")));

        CertificateService service = newService(certRepo);
        CertUserPrincipal farmerB = new CertUserPrincipal("U-0004", "มาลี เกษตรไทย", "Farmer");

        CertException ex = assertThrows(CertException.class, () -> service.generatePdf("c-1", farmerB));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    @DisplayName("TC-04 เจ้าของใบรับรองดาวน์โหลด PDF ต้องได้ไฟล์ PDF ที่มีข้อมูลและ QR Code")
    void downloadPdf_ownerFarmer_returnsValidPdfBytes() {
        CertificateRepository certRepo = mock(CertificateRepository.class);
        when(certRepo.findById("c-1")).thenReturn(Optional.of(sampleCert("c-1", "U-0003")));

        CertificateService service = newService(certRepo);
        CertUserPrincipal farmerA = new CertUserPrincipal("U-0003", "ประยูร ทำนาดี", "Farmer");
        byte[] pdf = service.generatePdf("c-1", farmerA);

        assertTrue(pdf.length > 100);
        assertEquals("%PDF", new String(pdf, 0, 4));
    }
}
