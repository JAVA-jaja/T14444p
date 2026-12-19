package th.ac.ipm.auth.platform.master;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Persistent account profile used by the user administration API. */
@Document("user_accounts")
public class UserAccount {
    @Id public String id;
    public String name;
    @Indexed(unique = true) public String email;
    public String phone = "";
    public String address = "";
    public String role;
    public String status = "active";
    public String reason = "";
    /** Stable Google OpenID Connect subject, used to link logins without relying on a mutable email. */
    @Indexed public String googleSubject;
    /** BCrypt hash; null = no password set (Google sign-in or a fixed test account). Never sent to the browser. */
    @JsonIgnore public String passwordHash;
    public Instant createdAt = Instant.now();
    public Instant updatedAt = Instant.now();
}
