package th.ac.ipm.auth.certificate.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalDate;

@Document(collection = "certificates")
public class Certificate {

    @Id
    private String id;

    @Indexed(unique = true)
    private String certificateNumber;

    private String certificateType;

    @Indexed(unique = true, sparse = true)
    private String applicationId;

    @Indexed
    private String farmerId;

    private String farmerName;
    private String varietyId;
    private String varietyName;
    private String plantingArea;

    /**
     * ค่าที่เก็บในฐานข้อมูล: เฉพาะ ACTIVE, SUSPENDED, REVOCATION_PENDING, REVOKED
     * ส่วน EXPIRED, EXPIRING_SOON, NOT_YET_VALID คำนวณตอนอ่าน
     */
    private CertificateStatus status;

    private LocalDate issueDate;
    private LocalDate validFrom;
    private LocalDate expiryDate;

    @Indexed
    private String previousCertificateId;

    private String revokeReason;
    private String evidenceFileId;
    private String pdfUrl;
    private String qrUrl;

    private Instant updatedAt;

    @Version
    private Long version;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCertificateNumber() { return certificateNumber; }
    public void setCertificateNumber(String certificateNumber) { this.certificateNumber = certificateNumber; }

    public String getCertificateType() { return certificateType; }
    public void setCertificateType(String certificateType) { this.certificateType = certificateType; }

    public String getApplicationId() { return applicationId; }
    public void setApplicationId(String applicationId) { this.applicationId = applicationId; }

    public String getFarmerId() { return farmerId; }
    public void setFarmerId(String farmerId) { this.farmerId = farmerId; }

    public String getFarmerName() { return farmerName; }
    public void setFarmerName(String farmerName) { this.farmerName = farmerName; }

    public String getVarietyId() { return varietyId; }
    public void setVarietyId(String varietyId) { this.varietyId = varietyId; }

    public String getVarietyName() { return varietyName; }
    public void setVarietyName(String varietyName) { this.varietyName = varietyName; }

    public String getPlantingArea() { return plantingArea; }
    public void setPlantingArea(String plantingArea) { this.plantingArea = plantingArea; }

    public CertificateStatus getStatus() { return status; }
    public void setStatus(CertificateStatus status) { this.status = status; }

    public LocalDate getIssueDate() { return issueDate; }
    public void setIssueDate(LocalDate issueDate) { this.issueDate = issueDate; }

    public LocalDate getValidFrom() { return validFrom; }
    public void setValidFrom(LocalDate validFrom) { this.validFrom = validFrom; }

    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }

    public String getPreviousCertificateId() { return previousCertificateId; }
    public void setPreviousCertificateId(String previousCertificateId) { this.previousCertificateId = previousCertificateId; }

    public String getRevokeReason() { return revokeReason; }
    public void setRevokeReason(String revokeReason) { this.revokeReason = revokeReason; }

    public String getEvidenceFileId() { return evidenceFileId; }
    public void setEvidenceFileId(String evidenceFileId) { this.evidenceFileId = evidenceFileId; }

    public String getPdfUrl() { return pdfUrl; }
    public void setPdfUrl(String pdfUrl) { this.pdfUrl = pdfUrl; }

    public String getQrUrl() { return qrUrl; }
    public void setQrUrl(String qrUrl) { this.qrUrl = qrUrl; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}
