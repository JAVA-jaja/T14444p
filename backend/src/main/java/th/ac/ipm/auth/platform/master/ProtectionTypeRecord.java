package th.ac.ipm.auth.platform.master;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Table "ProtectionType" of the combined database diagram: ProtectionType_Id (PK), TypeName, Description. */
@Entity
@Table(name = "protection_types")
public class ProtectionTypeRecord {
    public static final String REGISTRATION = "ขึ้นทะเบียนพันธุ์พืช", PROTECTION = "คุ้มครองพันธุ์พืชใหม่";
    @Id public String id; // ProtectionType_Id (UUID)
    public String typeName;
    @Column(columnDefinition = "TEXT") public String description;
}
