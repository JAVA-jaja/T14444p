package th.ac.ipm.auth.certificate.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
        name = "certificates",
        indexes = {
                @Index(name = "idx_cert_farmer", columnList = "farmerId"),
                @Index(name = "idx_cert_previous", columnList = "previousCertificateId")
        }
)
public class Certificate {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(unique = true, nullable = false)
    private String certificateNumber;

    private String certificateType;

    @Column(unique = true)
    private String applicationId;

    private String farmerId;

    private String farmerName;
    private String varietyId;
    private String varietyName;

    @Column(columnDefinition = "TEXT")
    private String plantingArea;

    /**
     * ค่าที่เก็บในฐานข้อมูล: เฉพาะ ACTIVE, SUSPENDED, REVOCATION_PENDING, REVOKED
     * ส่วน EXPIRED, EXPIRING_SOON, NOT_YET_VALID คำนวณตอนอ่าน
     */
    @Enumerated(EnumType.STRING)
    private CertificateStatus status;

    private LocalDate issueDate;
    private LocalDate validFrom;
    private LocalDate expiryDate;

    private String previousCertificateId;

    @Column(columnDefinition = "TEXT")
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
