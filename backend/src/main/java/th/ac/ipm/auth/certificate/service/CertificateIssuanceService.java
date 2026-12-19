package th.ac.ipm.auth.certificate.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import th.ac.ipm.auth.certificate.exception.CertException;
import th.ac.ipm.auth.certificate.model.Certificate;
import th.ac.ipm.auth.certificate.model.CertificateAuditLog;
import th.ac.ipm.auth.certificate.model.CertificateStatus;
import th.ac.ipm.auth.certificate.repository.CertificateAuditLogRepository;
import th.ac.ipm.auth.certificate.repository.CertificateRepository;
import th.ac.ipm.auth.plant.model.PlantVariety;
import th.ac.ipm.auth.plant.repository.PlantVarietyRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

/**
 * จุดเชื่อมต่อสำหรับระบบ 7 (อนุมัติคำขอ) เพื่อออกใบรับรองมาตรฐานพันธุ์พืช
 */
@Service
public class CertificateIssuanceService {

    private final CertificateRepository certificateRepository;
    private final CertificateAuditLogRepository auditLogRepository;
    private final PlantVarietyRepository plantVarietyRepository;
    private final CertificateNumberGenerator numberGenerator;
    private final CertificateStatusCalculator statusCalculator;
    private final PdfQrService pdfQrService;

    public CertificateIssuanceService(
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

    /**
     * ออกใบรับรองเมื่อระบบ 7 อนุมัติคำขอ
     * เรียกซ้ำด้วย applicationId เดิมต้องคืนใบเดิม ไม่ออกใบใหม่ (Idempotent)
     */
    public Certificate issue(
            String applicationId,
            String farmerId,
            String farmerName,
            String certificateType,
            String varietyId,
            String plantingArea,
            LocalDate validFrom,
            LocalDate expiryDate
    ) {
        if (!StringUtils.hasText(applicationId)) {
            throw new CertException(HttpStatus.BAD_REQUEST, "ต้องระบุรหัสคำขอ (applicationId)");
        }
        Optional<Certificate> existing = certificateRepository.findByApplicationId(applicationId.trim());
        if (existing.isPresent()) {
            return existing.get();
        }

        if (validFrom == null || expiryDate == null || expiryDate.isBefore(validFrom)) {
            throw new CertException(HttpStatus.BAD_REQUEST, "ช่วงวันที่รับรองไม่ถูกต้อง");
        }

        String varietyName = plantVarietyRepository.findById(varietyId)
                .map(PlantVariety::getName)
                .orElseThrow(() -> new CertException(HttpStatus.NOT_FOUND, "ไม่พบข้อมูลพันธุ์พืช"));

        String certNumber = numberGenerator.nextNumber();
        LocalDate issueDate = statusCalculator.today();
        Instant now = Instant.now();

        Certificate cert = new Certificate();
        cert.setCertificateNumber(certNumber);
        cert.setCertificateType(certificateType);
        cert.setApplicationId(applicationId.trim());
        cert.setFarmerId(farmerId);
        cert.setFarmerName(farmerName);
        cert.setVarietyId(varietyId);
        cert.setVarietyName(varietyName);
        cert.setPlantingArea(plantingArea);
        cert.setStatus(CertificateStatus.ACTIVE);
        cert.setIssueDate(issueDate);
        cert.setValidFrom(validFrom);
        cert.setExpiryDate(expiryDate);
        cert.setQrUrl(pdfQrService.buildVerifyUrl(certNumber));
        cert.setUpdatedAt(now);

        Certificate saved = certificateRepository.save(cert);
        saved.setPdfUrl("/api/v1/certificates/" + saved.getId() + "/pdf");
        saved = certificateRepository.save(saved);

        CertificateAuditLog log = new CertificateAuditLog();
        log.setCertificateId(saved.getId());
        log.setOfficerId("SYSTEM-7");
        log.setOfficerName("ระบบอนุมัติคำขอ");
        log.setAction("ISSUE");
        log.setReason("ออกใบรับรองจากคำขอ " + applicationId.trim());
        log.setTimestamp(now);
        auditLogRepository.save(log);

        return saved;
    }
}
