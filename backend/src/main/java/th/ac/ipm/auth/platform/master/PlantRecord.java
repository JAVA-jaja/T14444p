package th.ac.ipm.auth.platform.master;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Table "Plant" of the combined database diagram: Plant_Id (PK), PlantName, Description.
 *  Owner: ระบบทะเบียนพันธุ์พืช. Until that system has an API this backend keeps a demo copy (ข้อมูลสาธิต). */
@Document("plants")
public class PlantRecord {
    @Id public String id; // Plant_Id (the registry's id, e.g. PLT-000123)
    public String plantName;
    public String description;
}
