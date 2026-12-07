package th.ac.ipm.auth.platform.master;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Table "ProtectionType" of the combined database diagram: ProtectionType_Id (PK), TypeName, Description.
 *  The kind of record under the law (ขึ้นทะเบียนพันธุ์ / คุ้มครองพันธุ์พืชใหม่) — not whether a variety has one. Demo data (ข้อมูลสาธิต). */
@Document("protection_types")
public class ProtectionTypeRecord {
    public static final String REGISTRATION = "ขึ้นทะเบียนพันธุ์พืช", PROTECTION = "คุ้มครองพันธุ์พืชใหม่";
    @Id public String id; // ProtectionType_Id (UUID)
    public String typeName;
    public String description;
}
