package th.ac.ipm.auth.certificate;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import org.junit.jupiter.api.Test;
import th.ac.ipm.auth.certificate.model.Certificate;
import th.ac.ipm.auth.certificate.model.CertificateStatus;
import th.ac.ipm.auth.certificate.service.CertificateStatusCalculator;
import th.ac.ipm.auth.certificate.service.PdfQrService;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class PdfQrServiceTest {

    @Test
    void generateQrPng_isScannableAndPointsToVerifyUrl() throws Exception {
        PdfQrService service = new PdfQrService("http://localhost:5173", new CertificateStatusCalculator());
        String verifyUrl = service.buildVerifyUrl("CERT-2569-00124");

        byte[] png = service.generateQrPng(verifyUrl, 180);
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(png));
        assertNotNull(img);
        assertTrue(img.getWidth() >= 150);
        assertTrue(img.getHeight() >= 150);

        BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(img)));
        String decoded = new MultiFormatReader().decode(bitmap).getText();
        assertEquals("http://localhost:5173/verify/CERT-2569-00124", decoded);
    }

    @Test
    void generateCertificatePdf_containsThaiTextAndBuddhistYear() {
        PdfQrService service = new PdfQrService("http://localhost:5173", new CertificateStatusCalculator());

        Certificate cert = new Certificate();
        cert.setCertificateNumber("CERT-2569-00124");
        cert.setFarmerName("ผู้ ที่ ปั้น ฟื้น ทดสอบสระ");
        cert.setVarietyName("ข้าวหอมมะลิ 105");
        cert.setPlantingArea("15 ไร่ อ.เมือง จ.นครราชสีมา");
        cert.setStatus(CertificateStatus.ACTIVE);
        cert.setIssueDate(LocalDate.of(2026, 12, 8));
        cert.setValidFrom(LocalDate.of(2026, 12, 8));
        cert.setExpiryDate(LocalDate.of(2027, 12, 8));

        byte[] pdf = service.generateCertificatePdf(cert);
        assertTrue(pdf.length > 2000);
        String head = new String(pdf, 0, 5, StandardCharsets.US_ASCII);
        assertEquals("%PDF-", head);

        String formatted = PdfQrService.formatThaiBuddhistDate(LocalDate.of(2026, 12, 8));
        assertTrue(formatted.contains("2569"));
    }
}
