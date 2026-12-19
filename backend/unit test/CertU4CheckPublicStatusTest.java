package th.ac.ipm.auth.certificate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import th.ac.ipm.auth.TestSummaryExtension;
import org.springframework.http.HttpStatus;
import th.ac.ipm.auth.certificate.dto.PublicCertificateDto;
import th.ac.ipm.auth.certificate.exception.CertException;
import th.ac.ipm.auth.certificate.model.Certificate;
import th.ac.ipm.auth.certificate.model.CertificateStatus;
import th.ac.ipm.auth.certificate.repository.CertificateAuditLogRepository;
import th.ac.ipm.auth.certificate.repository.CertificateRepository;
import th.ac.ipm.auth.certificate.repository.RenewalRequestRepository;
import th.ac.ipm.auth.certificate.repository.StoredFileRepository;
import th.ac.ipm.auth.certificate.service.CertificateNumberGenerator;
import th.ac.ipm.auth.certificate.service.CertificateService;
import th.ac.ipm.auth.certificate.service.CertificateStatusCalculator;
import th.ac.ipm.auth.certificate.service.PdfQrService;
import th.ac.ipm.auth.certificate.service.PrivateFileStorageService;

import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Use Case U4 (Certificate and Renewal System): Check Public Certificate Status.
 */
@ExtendWith(TestSummaryExtension.class)
class CertU4CheckPublicStatusTest {

    @TempDir
    Path tempDir;

    private final LocalDate fixedToday = LocalDate.of(2026, 12, 19);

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

    @Test
    @DisplayName("TC-15 ตรวจสอบเลขที่ใบรับรองที่ใช้งานได้ปกติ โดยไม่ต้องเข้าสู่ระบบ")
    void verifyPublic_activeCertificate_returnsPublicStatus() {
        CertificateRepository certRepo = mock(CertificateRepository.class);
        Certificate cert = new Certificate();
        cert.setCertificateNumber("CERT-2569-00124");
        cert.setFarmerName("ประยูร ทำนาดี");
        cert.setVarietyName("ข้าวหอมมะลิ 105");
        cert.setStatus(CertificateStatus.ACTIVE);
        cert.setIssueDate(fixedToday.minusDays(60));
        cert.setValidFrom(fixedToday.minusDays(60));
        cert.setExpiryDate(fixedToday.plusDays(300));
        when(certRepo.findByCertificateNumber("CERT-2569-00124")).thenReturn(Optional.of(cert));

        CertificateService service = newService(certRepo);
        PublicCertificateDto dto = service.verifyPublic("CERT-2569-00124");

        assertEquals("CERT-2569-00124", dto.certificateNumber());
        assertEquals(CertificateStatus.ACTIVE, dto.status());
        assertEquals("ใช้งานได้ปกติ", dto.statusLabel());
    }

    @Test
    @DisplayName("TC-16 ตรวจสอบใบรับรองที่เหลืออายุน้อยกว่าหรือเท่ากับ 30 วัน ต้องแสดงสถานะใกล้หมดอายุ")
    void verifyPublic_expiringWithin30Days_returnsExpiringSoon() {
        CertificateRepository certRepo = mock(CertificateRepository.class);
        Certificate cert = new Certificate();
        cert.setCertificateNumber("CERT-2569-00125");
        cert.setStatus(CertificateStatus.ACTIVE);
        cert.setValidFrom(fixedToday.minusDays(350));
        cert.setExpiryDate(fixedToday.plusDays(15));
        when(certRepo.findByCertificateNumber("CERT-2569-00125")).thenReturn(Optional.of(cert));

        CertificateService service = newService(certRepo);
        PublicCertificateDto dto = service.verifyPublic("CERT-2569-00125");

        assertEquals(CertificateStatus.EXPIRING_SOON, dto.status());
    }

    @Test
    @DisplayName("TC-17 ตรวจสอบใบรับรองที่ถูกระงับ ต้องแสดงสถานะถูกระงับชั่วคราวแม้ยังไม่หมดอายุ")
    void verifyPublic_suspendedCertificate_returnsSuspended() {
        CertificateRepository certRepo = mock(CertificateRepository.class);
        Certificate cert = new Certificate();
        cert.setCertificateNumber("CERT-2569-00130");
        cert.setStatus(CertificateStatus.SUSPENDED);
        cert.setValidFrom(fixedToday.minusDays(45));
        cert.setExpiryDate(fixedToday.plusDays(320));
        when(certRepo.findByCertificateNumber("CERT-2569-00130")).thenReturn(Optional.of(cert));

        CertificateService service = newService(certRepo);
        PublicCertificateDto dto = service.verifyPublic("CERT-2569-00130");

        assertEquals(CertificateStatus.SUSPENDED, dto.status());
    }

    @Test
    @DisplayName("TC-18 ตรวจสอบเลขที่ใบรับรองที่ไม่มีในระบบ ต้องคืน 404 Not Found")
    void verifyPublic_unknownNumber_throws404() {
        CertificateRepository certRepo = mock(CertificateRepository.class);
        when(certRepo.findByCertificateNumber("CERT-9999-99999")).thenReturn(Optional.empty());

        CertificateService service = newService(certRepo);
        CertException ex = assertThrows(CertException.class, () -> service.verifyPublic("CERT-9999-99999"));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }
}
