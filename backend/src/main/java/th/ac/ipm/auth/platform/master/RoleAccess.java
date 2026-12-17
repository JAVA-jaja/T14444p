package th.ac.ipm.auth.platform.master;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import th.ac.ipm.auth.platform.jpa.StringListJsonConverter;

import java.util.List;

@Entity
@Table(name = "role_access")
public class RoleAccess {
    @Id public String role;
    @Convert(converter = StringListJsonConverter.class)
    @Column(columnDefinition = "TEXT")
    public List<String> systems = List.of();
}
