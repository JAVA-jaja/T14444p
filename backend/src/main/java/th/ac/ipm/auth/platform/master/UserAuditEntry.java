package th.ac.ipm.auth.platform.master;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Append-only audit record for account and access administration. */
@Document("user_audit")
public class UserAuditEntry {
    @Id public String id;
    public Instant at = Instant.now();
    public String actor;
    public String action;
    public String target;
    public String detail;
}
