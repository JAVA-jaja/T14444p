package th.ac.ipm.auth.platform.master;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Public help request submitted from the login page and reviewed by platform administrators. */
@Document("support_requests")
public class SupportRequest {
    @Id public String id;
    public String name;
    public String email;
    public String category;
    public String details;
    public String status = "pending";
    public String adminNote = "";
    public Instant createdAt = Instant.now();
    public Instant reviewedAt;
    public String reviewedBy;
}
