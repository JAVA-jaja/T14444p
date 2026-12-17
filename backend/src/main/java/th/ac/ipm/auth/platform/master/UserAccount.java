package th.ac.ipm.auth.platform.master;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/** Persistent account profile used by the user administration API. */
@Entity
@Table(
        name = "user_accounts",
        indexes = @Index(name = "idx_user_accounts_google_subject", columnList = "googleSubject")
)
public class UserAccount {
    @Id public String id;
    public String name;
    @Column(unique = true) public String email;
    public String phone = "";
    @Column(columnDefinition = "TEXT") public String address = "";
    public String role;
    public String status = "active";
    @Column(columnDefinition = "TEXT") public String reason = "";
    /** Stable Google OpenID Connect subject, used to link logins without relying on a mutable email. */
    public String googleSubject;
    public Instant createdAt = Instant.now();
    public Instant updatedAt = Instant.now();
}
