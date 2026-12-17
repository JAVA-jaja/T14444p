package th.ac.ipm.auth.platform.master;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/** Append-only audit record for account and access administration. */
@Entity
@Table(
        name = "user_audit",
        indexes = @Index(name = "idx_user_audit_at", columnList = "at")
)
public class UserAuditEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    public String id;
    public Instant at = Instant.now();
    public String actor;
    public String action;
    public String target;
    @Column(columnDefinition = "TEXT") public String detail;
}
