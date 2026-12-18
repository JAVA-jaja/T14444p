package th.ac.ipm.auth.platform.master;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Read-only view of table "PlantVariety", which ระบบทะเบียนพันธุ์พืช owns and writes (plant/model/PlantVariety): only the
 *  fields the other systems need. Never save this class: it would drop the registry's other fields. */
@Document("plant_varieties")
public class PlantVarietyRecord {
    @Id public String id;
    public String code; // PV-001
    public String name;
    public String plantType; // plant name as typed in the registry form, e.g. ข้าว
    public String traits;
    public String status; // NATIVE | NEW_REGISTERED | CONTROLLED (plant/model/PlantStatus)
    @Indexed public String plantId; // Plant_Id; empty for varieties added in the registry form (see PlantDirectory)
}
