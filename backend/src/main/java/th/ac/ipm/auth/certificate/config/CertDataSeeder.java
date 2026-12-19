package th.ac.ipm.auth.certificate.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import th.ac.ipm.auth.certificate.model.Certificate;
import th.ac.ipm.auth.certificate.model.CertificateAuditLog;
import th.ac.ipm.auth.certificate.model.CertificateStatus;
import th.ac.ipm.auth.certificate.repository.CertificateAuditLogRepository;
import th.ac.ipm.auth.certificate.repository.CertificateRepository;
import th.ac.ipm.auth.certificate.service.CertificateNumberGenerator;
import th.ac.ipm.auth.certificate.service.CertificateStatusCalculator;
import th.ac.ipm.auth.certificate.service.PdfQrService;
import th.ac.ipm.auth.plant.model.PlantVariety;
import th.ac.ipm.auth.plant.repository.PlantVarietyRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@Order(20) // Run after PlantDataSeeder
@Profile({"dev", "default"})
@ConditionalOnProperty(name = "app.cert.seed.enabled", havingValue = "true", matchIfMissing = true)
public class CertDataSeeder implements CommandLineRunner {

    private final CertificateRepository certificateRepository;
    private final CertificateAuditLogRepository auditLogRepository;
    private final PlantVarietyRepository plantVarietyRepository;
    private final CertificateNumberGenerator numberGenerator;
    private final CertificateStatusCalculator statusCalculator;
    private final PdfQrService pdfQrService;

    public CertDataSeeder(
            CertificateRepository certificateRepository,
            CertificateAuditLogRepository auditLogRepository,
            PlantVarietyRepository plantVarietyRepository,
            CertificateNumberGenerator numberGenerator,
            CertificateStatusCalculator statusCalculator,
            PdfQrService pdfQrService
    ) {
        this.certificateRepository = certificateRepository;
        this.auditLogRepository = auditLogRepository;
        this.plantVarietyRepository = plantVarietyRepository;
        this.numberGenerator = numberGenerator;
        this.statusCalculator = statusCalculator;
        this.pdfQrService = pdfQrService;
    }

    @Override
    public void run(String... args) {
        if (certificateRepository.count() > 0) {
            numberGenerator.ensureAtLeast(numberGenerator.currentBuddhistYear(), 141L);
            return;
        }

        Map<String, PlantVariety> varietyByCode = plantVarietyRepository.findAll().stream()
                .collect(Collectors.toMap(PlantVariety::getCode, v -> v, (a, b) -> a));

        LocalDate today = statusCalculator.today();
        Instant now = Instant.now();

        Certificate c1 = buildCert(
                "CERT-2569-00124", "รับรองพันธุ์พืชปลูก", "APP-2569-0088",
                "U-0003", "ประยูร ทำนาดี",
                varietyByCode.get("PV-001"), "ข้าวหอมมะลิ 105",
                "15 ไร่ อ.เมือง จ.นครราชสีมา",
                CertificateStatus.ACTIVE,
                today.minusDays(60), today.minusDays(60), today.plusDays(300),
                null, now.minus(60, ChronoUnit.DAYS)
        );

        Certificate c2 = buildCert(
                "CERT-2569-00125", "รับรองพันธุ์พืชปลูก", "APP-2569-0091",
                "U-0003", "ประยูร ทำนาดี",
                varietyByCode.get("PV-002"), "ข้าวโพดหวานไฮบริกซ์ 3",
                "8 ไร่ อ.ปากช่อง จ.นครราชสีมา",
                CertificateStatus.ACTIVE,
                today.minusDays(350), today.minusDays(350), today.plusDays(15),
                null, now.minus(15, ChronoUnit.DAYS)
        );

        Certificate c3 = buildCert(
                "CERT-2568-00089", "รับรองพันธุ์พืชปลูก", "APP-2568-0045",
                "U-0003", "ประยูร ทำนาดี",
                varietyByCode.get("PV-003"), "มันสำปะหลัง เกษตรศาสตร์ 50",
                "20 ไร่ อ.สีคิ้ว จ.นครราชสีมา",
                CertificateStatus.ACTIVE,
                today.minusDays(380), today.minusDays(380), today.minusDays(15),
                null, now.minus(30, ChronoUnit.DAYS)
        );

        Certificate c4 = buildCert(
                "CERT-2569-00130", "รับรองพันธุ์ควบคุม", "APP-2569-0102",
                "U-0003", "ประยูร ทำนาดี",
                varietyByCode.get("PV-004"), "ทุเรียนหมอนทองคัดพิเศษ",
                "12 ไร่ อ.เมือง จ.จันทบุรี",
                CertificateStatus.SUSPENDED,
                today.minusDays(45), today.minusDays(45), today.plusDays(320),
                "ตรวจพบการขยายกิ่งพันธุ์โดยไม่แสดงเอกสารแหล่งที่มาตามเกณฑ์ควบคุม",
                now.minus(5, ChronoUnit.DAYS)
        );

        Certificate c5 = buildCert(
                "CERT-2569-00140", "รับรองพันธุ์พืชปลูก", "APP-2569-0115",
                "U-0004", "มาลี เกษตรไทย",
                varietyByCode.get("PV-001"), "ข้าวหอมมะลิ 105",
                "10 ไร่ อ.พิมาย จ.นครราชสีมา",
                CertificateStatus.ACTIVE,
                today.minusDays(90), today.minusDays(90), today.plusDays(275),
                null, now.minus(90, ChronoUnit.DAYS)
        );

        Certificate c6 = buildCert(
                "CERT-2569-00141", "รับรองพันธุ์พืชปลูก", "APP-2569-0118",
                "U-0004", "มาลี เกษตรไทย",
                varietyByCode.get("PV-003"), "มันสำปะหลัง เกษตรศาสตร์ 50",
                "18 ไร่ อ.โนนสูง จ.นครราชสีมา",
                CertificateStatus.ACTIVE,
                today.minusDays(345), today.minusDays(345), today.plusDays(20),
                null, now.minus(20, ChronoUnit.DAYS)
        );

        List<Certificate> saved = certificateRepository.saveAll(List.of(c1, c2, c3, c4, c5, c6));
        for (Certificate cert : saved) {
            cert.setPdfUrl("/api/v1/certificates/" + cert.getId() + "/pdf");
        }
        certificateRepository.saveAll(saved);

        if (auditLogRepository.count() == 0) {
            Certificate savedC1 = saved.get(0);
            Certificate savedC4 = saved.get(3);

            CertificateAuditLog issueLog = new CertificateAuditLog();
            issueLog.setCertificateId(savedC1.getId());
            issueLog.setOfficerId("SYSTEM-7");
            issueLog.setOfficerName("ระบบอนุมัติคำขอ");
            issueLog.setAction("ISSUE");
            issueLog.setReason("ออกใบรับรองจากการอนุมัติคำขอ APP-2569-0088");
            issueLog.setTimestamp(now.minus(60, ChronoUnit.DAYS));

            CertificateAuditLog suspendLog = new CertificateAuditLog();
            suspendLog.setCertificateId(savedC4.getId());
            suspendLog.setOfficerId("VERIFIER-001");
            suspendLog.setOfficerName("วิภา ตรวจดี");
            suspendLog.setAction("SUSPEND");
            suspendLog.setReason(savedC4.getRevokeReason());
            suspendLog.setTimestamp(now.minus(5, ChronoUnit.DAYS));

            auditLogRepository.saveAll(List.of(issueLog, suspendLog));
        }

        numberGenerator.ensureAtLeast(numberGenerator.currentBuddhistYear(), 141L);
    }

    private Certificate buildCert(
            String certNumber,
            String certType,
            String appId,
            String farmerId,
            String farmerName,
            PlantVariety variety,
            String fallbackVarietyName,
            String plantingArea,
            CertificateStatus status,
            LocalDate issueDate,
            LocalDate validFrom,
            LocalDate expiryDate,
            String revokeReason,
            Instant updatedAt
    ) {
        Certificate c = new Certificate();
        c.setCertificateNumber(certNumber);
        c.setCertificateType(certType);
        c.setApplicationId(appId);
        c.setFarmerId(farmerId);
        c.setFarmerName(farmerName);
        c.setVarietyId(variety != null ? variety.getId() : null);
        c.setVarietyName(variety != null ? variety.getName() : fallbackVarietyName);
        c.setPlantingArea(plantingArea);
        c.setStatus(status);
        c.setIssueDate(issueDate);
        c.setValidFrom(validFrom);
        c.setExpiryDate(expiryDate);
        c.setRevokeReason(revokeReason);
        c.setQrUrl(pdfQrService.buildVerifyUrl(certNumber));
        c.setUpdatedAt(updatedAt);
        return c;
    }
}
