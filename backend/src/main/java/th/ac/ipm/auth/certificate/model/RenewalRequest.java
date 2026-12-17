package th.ac.ipm.auth.certificate.model;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import th.ac.ipm.auth.platform.jpa.StringListJsonConverter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "renewal_requests",
        indexes = {
                @Index(name = "idx_renewal_prev_cert", columnList = "previousCertificateId"),
                @Index(name = "idx_renewal_farmer", columnList = "farmerId")
        }
)
public class RenewalRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    private String previousCertificateId;

    private String previousCertificateNumber;

    private String farmerId;

    private String farmerName;
    private String varietyId;
    private String varietyName;

    @Column(columnDefinition = "TEXT")
    private String plantingArea;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Convert(converter = StringListJsonConverter.class)
    @Column(columnDefinition = "TEXT")
    private List<String> attachmentFileIds = new ArrayList<>();

    private String status; // PENDING_REVIEW | APPROVED | REJECTED
    private Instant submittedAt;
    private String reviewedBy;
    private Instant reviewedAt;

    @Column(columnDefinition = "TEXT")
    private String reviewReason;
    private String newCertificateId;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getPreviousCertificateId() { return previousCertificateId; }
    public void setPreviousCertificateId(String previousCertificateId) { this.previousCertificateId = previousCertificateId; }

    public String getPreviousCertificateNumber() { return previousCertificateNumber; }
    public void setPreviousCertificateNumber(String previousCertificateNumber) { this.previousCertificateNumber = previousCertificateNumber; }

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

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public List<String> getAttachmentFileIds() { return attachmentFileIds; }
    public void setAttachmentFileIds(List<String> attachmentFileIds) {
        this.attachmentFileIds = attachmentFileIds != null ? new ArrayList<>(attachmentFileIds) : new ArrayList<>();
    }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }

    public String getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(String reviewedBy) { this.reviewedBy = reviewedBy; }

    public Instant getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(Instant reviewedAt) { this.reviewedAt = reviewedAt; }

    public String getReviewReason() { return reviewReason; }
    public void setReviewReason(String reviewReason) { this.reviewReason = reviewReason; }

    public String getNewCertificateId() { return newCertificateId; }
    public void setNewCertificateId(String newCertificateId) { this.newCertificateId = newCertificateId; }
}
