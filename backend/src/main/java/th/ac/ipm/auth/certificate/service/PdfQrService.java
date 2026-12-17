package th.ac.ipm.auth.certificate.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import th.ac.ipm.auth.certificate.model.Certificate;
import th.ac.ipm.auth.certificate.model.CertificateStatus;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Service
public class PdfQrService {

    private static final String[] THAI_MONTHS = {
            "มกราคม", "กุมภาพันธ์", "มีนาคม", "เมษายน", "พฤษภาคม", "มิถุนายน",
            "กรกฎาคม", "สิงหาคม", "กันยายน", "ตุลาคม", "พฤศจิกายน", "ธันวาคม"
    };

    private static final Color NAVY = new Color(13, 50, 67);
    private static final Color CREAM = new Color(255, 245, 209);
    private static final Color BORDER = new Color(226, 228, 220);
    private static final Color TEXT_DARK = new Color(39, 44, 41);
    private static final Color TEXT_MUTED = new Color(84, 92, 87);

    private final String frontendBaseUrl;
    private final CertificateStatusCalculator statusCalculator;

    public PdfQrService(
            @Value("${app.frontend-base-url:http://localhost:5173}") String frontendBaseUrl,
            CertificateStatusCalculator statusCalculator
    ) {
        this.frontendBaseUrl = frontendBaseUrl.replaceAll("/+$", "");
        this.statusCalculator = statusCalculator;
    }

    public String buildVerifyUrl(String certificateNumber) {
        return frontendBaseUrl + "/verify/" + certificateNumber;
    }

    public byte[] generateQrPng(String verifyUrl, int sizePx) {
        try {
            int safeSize = Math.max(150, sizePx);
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(
                    verifyUrl,
                    BarcodeFormat.QR_CODE,
                    safeSize,
                    safeSize,
                    Map.of(EncodeHintType.MARGIN, 1, EncodeHintType.CHARACTER_SET, "UTF-8")
            );
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new RuntimeException("ไม่สามารถสร้าง QR Code ได้", ex);
        }
    }

    public byte[] generateCertificatePdf(Certificate cert) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            BaseFont baseFont = BaseFont.createFont("fonts/Sarabun-Regular.ttf", BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
            Font titleFont = new Font(baseFont, 20, Font.BOLD, Color.WHITE);
            Font subTitleFont = new Font(baseFont, 12, Font.NORMAL, CREAM);
            Font labelFont = new Font(baseFont, 12, Font.BOLD, TEXT_MUTED);
            Font valueFont = new Font(baseFont, 13, Font.NORMAL, TEXT_DARK);
            Font statusFont = new Font(baseFont, 14, Font.BOLD, statusColor(statusCalculator.compute(cert)));
            Font captionFont = new Font(baseFont, 11, Font.NORMAL, TEXT_MUTED);

            Document document = new Document(PageSize.A4, 42, 42, 42, 42);
            PdfWriter.getInstance(document, out);
            document.open();

            // Header Banner
            PdfPTable header = new PdfPTable(1);
            header.setWidthPercentage(100);
            PdfPCell headerCell = new PdfPCell();
            headerCell.setBackgroundColor(NAVY);
            headerCell.setPaddingTop(18);
            headerCell.setPaddingBottom(18);
            headerCell.setPaddingLeft(20);
            headerCell.setPaddingRight(20);
            headerCell.setBorder(Rectangle.NO_BORDER);

            Paragraph hTitle = new Paragraph("ใบรับรองมาตรฐานพันธุ์พืช (ระบบเกษตรไทย)", titleFont);
            hTitle.setAlignment(Element.ALIGN_CENTER);
            Paragraph hSub = new Paragraph("แพลตฟอร์มสารสนเทศสิทธิพันธุ์พืช · เอกสารรับรองอิเล็กทรอนิกส์", subTitleFont);
            hSub.setAlignment(Element.ALIGN_CENTER);
            hSub.setSpacingBefore(4);

            headerCell.addElement(hTitle);
            headerCell.addElement(hSub);
            header.addCell(headerCell);
            header.setSpacingAfter(18);
            document.add(header);

            // Metadata table
            PdfPTable table = new PdfPTable(new float[]{34f, 66f});
            table.setWidthPercentage(100);
            table.setSpacingAfter(20);

            CertificateStatus currentStatus = statusCalculator.compute(cert);
            addRow(table, "เลขที่ใบรับรอง", safe(cert.getCertificateNumber()), labelFont, valueFont, true);
            addRow(table, "ชื่อผู้ได้รับรอง", safe(cert.getFarmerName()), labelFont, valueFont, false);
            addRow(table, "พันธุ์พืชที่รับรอง", safe(cert.getVarietyName()), labelFont, valueFont, true);
            addRow(table, "พื้นที่เพาะปลูก", safe(cert.getPlantingArea()), labelFont, valueFont, false);
            addRow(table, "วันที่ออกใบรับรอง", formatThaiBuddhistDate(cert.getIssueDate()), labelFont, valueFont, true);
            addRow(table, "วันเริ่มรับรอง", formatThaiBuddhistDate(cert.getValidFrom()), labelFont, valueFont, false);
            addRow(table, "วันหมดอายุ", formatThaiBuddhistDate(cert.getExpiryDate()), labelFont, valueFont, true);
            addRow(table, "สถานะปัจจุบัน", currentStatus.getThaiLabel(), labelFont, statusFont, false);
            addRow(table, "วันเวลาที่สร้างไฟล์", formatThaiBuddhistDateTime(Instant.now()), labelFont, valueFont, true);

            if (cert.getRevokeReason() != null && !cert.getRevokeReason().isBlank()) {
                addRow(table, "หมายเหตุสถานะ", cert.getRevokeReason(), labelFont, valueFont, false);
            }

            document.add(table);

            // QR Code verification box
            String verifyUrl = buildVerifyUrl(cert.getCertificateNumber());
            byte[] qrBytes = generateQrPng(verifyUrl, 180);
            Image qrImage = Image.getInstance(qrBytes);
            qrImage.scaleAbsolute(150, 150);
            qrImage.setAlignment(Element.ALIGN_CENTER);

            PdfPTable qrBox = new PdfPTable(1);
            qrBox.setWidthPercentage(100);
            PdfPCell qrCell = new PdfPCell();
            qrCell.setBackgroundColor(new Color(247, 248, 243));
            qrCell.setBorderColor(BORDER);
            qrCell.setPadding(16);
            qrCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            qrCell.addElement(qrImage);

            Paragraph qrCaption = new Paragraph("สแกน QR Code เพื่อตรวจสอบสถานะใบรับรอง", labelFont);
            qrCaption.setAlignment(Element.ALIGN_CENTER);
            qrCaption.setSpacingBefore(8);
            qrCell.addElement(qrCaption);

            Paragraph urlText = new Paragraph(verifyUrl, captionFont);
            urlText.setAlignment(Element.ALIGN_CENTER);
            urlText.setSpacingBefore(4);
            qrCell.addElement(urlText);

            qrBox.addCell(qrCell);
            document.add(qrBox);

            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new RuntimeException("ไม่สามารถสร้างไฟล์ PDF ใบรับรองได้: " + ex.getMessage(), ex);
        }
    }

    public static String formatThaiBuddhistDate(LocalDate date) {
        if (date == null) {
            return "-";
        }
        int beYear = date.getYear() + 543;
        String monthName = THAI_MONTHS[date.getMonthValue() - 1];
        return date.getDayOfMonth() + " " + monthName + " พ.ศ. " + beYear;
    }

    public static String formatThaiBuddhistDateTime(Instant instant) {
        if (instant == null) {
            return "-";
        }
        ZonedDateTime zdt = instant.atZone(CertificateStatusCalculator.BANGKOK_ZONE);
        String datePart = formatThaiBuddhistDate(zdt.toLocalDate());
        String timePart = zdt.format(DateTimeFormatter.ofPattern("HH:mm"));
        return datePart + " เวลา " + timePart + " น.";
    }

    private void addRow(PdfPTable table, String label, String value, Font labelFont, Font valueFont, boolean shaded) {
        PdfPCell c1 = new PdfPCell(new Phrase(label, labelFont));
        c1.setPadding(9);
        c1.setBorderColor(BORDER);
        c1.setBackgroundColor(shaded ? new Color(247, 248, 243) : Color.WHITE);

        PdfPCell c2 = new PdfPCell(new Phrase(value, valueFont));
        c2.setPadding(9);
        c2.setBorderColor(BORDER);
        c2.setBackgroundColor(shaded ? new Color(247, 248, 243) : Color.WHITE);

        table.addCell(c1);
        table.addCell(c2);
    }

    private Color statusColor(CertificateStatus status) {
        return switch (status) {
            case ACTIVE -> new Color(46, 107, 69);
            case EXPIRING_SOON, NOT_YET_VALID -> new Color(138, 90, 0);
            case EXPIRED, SUSPENDED, REVOCATION_PENDING, REVOKED -> new Color(180, 35, 24);
        };
    }

    private String safe(String val) {
        return val != null && !val.isBlank() ? val : "-";
    }
}
