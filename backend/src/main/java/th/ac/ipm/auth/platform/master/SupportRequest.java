package th.ac.ipm.auth.platform.master;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Public help request submitted from the login page and reviewed by platform administrators. */
@Entity
@Table(name = "support_requests")
public class SupportRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    public String id;
    public String name;
    public String email;
    public String category;
    @Column(columnDefinition = "TEXT") public String details;
    public String status = "pending";
    @Column(columnDefinition = "TEXT") public String adminNote = "";
    public Instant createdAt = Instant.now();
    public Instant reviewedAt;
    public String reviewedBy;
}
