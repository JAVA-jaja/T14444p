package th.ac.ipm.auth.certificate.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "certificate_audit_logs")
public class CertificateAuditLog {

    @Id
    private String id;

    @Indexed
    private String certificateId;

    private String officerId;
    private String officerName;
    private String action; // ISSUE | SUSPEND | PROPOSE_REVOKE | REVOKE | RENEW
    private String reason;
    private String evidenceFileId;
    private Instant timestamp;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCertificateId() { return certificateId; }
    public void setCertificateId(String certificateId) { this.certificateId = certificateId; }

    public String getOfficerId() { return officerId; }
    public void setOfficerId(String officerId) { this.officerId = officerId; }

    public String getOfficerName() { return officerName; }
    public void setOfficerName(String officerName) { this.officerName = officerName; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getEvidenceFileId() { return evidenceFileId; }
    public void setEvidenceFileId(String evidenceFileId) { this.evidenceFileId = evidenceFileId; }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
}
