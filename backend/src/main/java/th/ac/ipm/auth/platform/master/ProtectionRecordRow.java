package th.ac.ipm.auth.platform.master;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/** Table "ProtectionRecord" of the combined database diagram. */
@Entity
@Table(
        name = "protection_records",
        indexes = @Index(name = "idx_protection_variety_id", columnList = "varietyId")
)
public class ProtectionRecordRow {
    public static final String ACTIVE = "Active";
    @Id public String id; // Record_Id (UUID)
    public String registrationNumber;
    public String registrationStatus; // Active | Expired | Revoked
    public String registeredDate;
    public String expiryDate;
    public String varietyId;
    public String protectionTypeId;
}
