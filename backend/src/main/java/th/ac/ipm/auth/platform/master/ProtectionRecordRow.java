package th.ac.ipm.auth.platform.master;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Table "ProtectionRecord" of the combined database diagram: Record_Id (PK), RegistrationNumber, RegistrationStatus,
 *  RegisteredDate, ExpiryDate, Variety_Id (FK), ProtectionType_Id (FK). A variety counts as registered / protected when
 *  it has an Active record of that type that has not expired. Owner: ระบบทะเบียนพันธุ์พืช — demo data (ข้อมูลสาธิต). */
@Document("protection_records")
public class ProtectionRecordRow {
    public static final String ACTIVE = "Active";
    @Id public String id; // Record_Id (UUID)
    public String registrationNumber;
    public String registrationStatus; // Active | Expired | Revoked
    public String registeredDate;
    public String expiryDate;
    @Indexed public String varietyId;
    public String protectionTypeId;
}
