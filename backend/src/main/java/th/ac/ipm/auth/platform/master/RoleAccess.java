package th.ac.ipm.auth.platform.master;

import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("role_access")
public class RoleAccess {
    @Id public String role;
    public List<String> systems = List.of();
}
